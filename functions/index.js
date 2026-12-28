/**
 * Bugün de Doyduk — Sunucu-Tarafı Güvenlik, Anahtar Dağıtımı ve Bot Savunması (Cloud Functions v2)
 *
 * İnanç Hoca Güvenlik Direktifleri (v0.18.2):
 * 1) Sunucu Taraflı Yetkilendirme (`adminSecurityAction`): İstemci Root/Frida kontrolleri aşılsa bile
 *    kritik yönetim işlemleri yalnızca sunucuda doğrulanmış admin UID + App Check ile yürütülür ve
 *    değiştirilemez `security_audit_logs` koleksiyonuna kaydedilir.
 * 2) Sunucu Yönetimli Anahtar Dağıtımı (`requestVaultKey`): Kasa türetim sırrı (`VAULT_SERVER_PEPPER`)
 *    APK içinde bulunmaz (0 byte); yalnızca Google Play Integrity doğrulamasından geçen cihazlara
 *    sunucudan oturum/cihaz anahtarı verilir ve istemci bunu donanım `AndroidKeyStore`'a mühürler.
 * 3) Sunucu Taraflı Bot & Davranış Analizi (`evaluateServerBotDefense`): `tdmrep.json`'a ek olarak
 *    UID + IP ikili hız sınırı, robotik seri ritim (<450 ms), tekrarlı kazıma parmak izi ve şüpheli
 *    scraper User-Agent analiziyle 0–100 risk puanı hesaplanır; >=70 puan otomatik geçici engellenir.
 */
const crypto = require("node:crypto");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");

initializeApp();
const db = getFirestore();

const AI33_API_KEY = defineSecret("AI33_API_KEY");
const AI33_VOICE_ID = defineSecret("AI33_VOICE_ID");
const VAULT_SERVER_PEPPER = defineSecret("VAULT_SERVER_PEPPER");

const ADMIN_UIDS = new Set(["matcyMaTLSSeCQZEQlPBy1JEyef2"]);
const TASK_ID_REGEX = /^[A-Za-z0-9_-]{1,128}$/;
const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const ALLOWED_TTS_KEYS = new Set(["text", "speed"]);

const RATE_WINDOW_MINUTE_MS = 60_000;
const RATE_WINDOW_HOUR_MS = 3_600_000;
const TEMP_BLOCK_DURATION_MS = 15 * 60_000;
const ROBOTIC_CADENCE_MS = 450;
const MAX_REQ_PER_MINUTE = 15;
const MAX_REQ_PER_HOUR = 120;
const BOT_UA_TOKENS = [
  "curl/", "python-requests", "python-urllib", "scrapy", "puppeteer",
  "playwright", "selenium", "headlesschrome", "httpclient", "go-http-client",
  "gptbot", "claudebot", "bytespider", "ccbot",
];

const FORBIDDEN_PROTO_KEYS = new Set(["__proto__", "constructor", "prototype"]);

function assertSafePayload(value, maxBytes = 32_768) {
  let serialized;
  try {
    serialized = JSON.stringify(value ?? {});
  } catch {
    throw new HttpsError("invalid-argument", "Geçersiz veri formatı.");
  }
  if (Buffer.byteLength(serialized, "utf8") > maxBytes) {
    throw new HttpsError("invalid-argument", "İstek boyutu güvenlik sınırını aştı.");
  }
  const stack = [value];
  let visited = 0;
  while (stack.length > 0) {
    const cur = stack.pop();
    if (!cur || typeof cur !== "object") continue;
    if (++visited > 500) {
      throw new HttpsError("invalid-argument", "İstek derinliği güvenlik sınırını aştı.");
    }
    for (const k of Object.keys(cur)) {
      if (FORBIDDEN_PROTO_KEYS.has(k)) {
        throw new HttpsError("invalid-argument", "Güvenilmeyen nesne anahtarı reddedildi.");
      }
      if (cur[k] && typeof cur[k] === "object") {
        stack.push(cur[k]);
      }
    }
  }
}

// Bellek içi davranış profili (her çağırıcı için zaman damgaları + son yük karmaları + geçici blok bitişi)
const callerProfiles = new Map();

function getCallerKey(request) {
  const uidPart = request.auth?.uid ? `u:${request.auth.uid}` : "anon";
  // Cloud Run / GFE istemci IP'sini X-Forwarded-For sonuna ekler; [0] saldırgan tarafından sahtelenebilir.
  // Öncelikle güvenilir rawRequest.ip, yoksa GFE'nin eklediği son gerçek IP kullanılır.
  const xffParts = (request.rawRequest?.headers?.["x-forwarded-for"] || "")
    .toString()
    .split(",")
    .map((s) => s.trim())
    .filter(Boolean);
  const rawIp =
    request.rawRequest?.ip ||
    (xffParts.length > 0 ? xffParts[xffParts.length - 1] : "unknown");
  const ipHash = crypto.createHash("sha256").update(rawIp).digest("hex").slice(0, 16);
  return { key: `${uidPart}|ip:${ipHash}`, ipHash };
}

async function writeServerAuditLog(eventType, details) {
  try {
    await db.collection("security_audit_logs").add({
      eventType,
      ...details,
      createdAt: FieldValue.serverTimestamp(),
    });
  } catch {
    // Denetim kaydı hatası güvenlik engelini düşürmez
  }
}

async function evaluateServerBotDefense(request, payloadFingerprint, endpointName) {
  const { key, ipHash } = getCallerKey(request);
  const now = Date.now();

  if (callerProfiles.size > 2048) {
    for (const [k, prof] of callerProfiles.entries()) {
      const fresh = prof.timestamps.filter((t) => now - t < RATE_WINDOW_HOUR_MS);
      if (fresh.length === 0 && prof.blockedUntil <= now) callerProfiles.delete(k);
      else prof.timestamps = fresh;
    }
  }

  const profile = callerProfiles.get(key) || {
    timestamps: [],
    payloadHashes: [],
    blockedUntil: 0,
  };

  if (profile.blockedUntil > now) {
    throw new HttpsError(
      "resource-exhausted",
      "Şüpheli otomatik istek örüntüsü nedeniyle erişim geçici olarak sınırlandırıldı."
    );
  }

  profile.timestamps = profile.timestamps.filter((t) => now - t < RATE_WINDOW_HOUR_MS);
  const lastMinute = profile.timestamps.filter((t) => now - t < RATE_WINDOW_MINUTE_MS);

  let riskScore = 0;
  const reasons = [];

  if (!request.app) {
    riskScore += 65;
    reasons.push("MISSING_APP_CHECK");
  }
  if (lastMinute.length >= MAX_REQ_PER_MINUTE) {
    riskScore += 50;
    reasons.push("MINUTE_RATE_EXCEEDED");
  }
  if (profile.timestamps.length >= MAX_REQ_PER_HOUR) {
    riskScore += 55;
    reasons.push("HOUR_RATE_EXCEEDED");
  }

  // Robotik seri istek ritmi (<450 ms aralıklı ardışık 3+ boşluk)
  if (lastMinute.length >= 3) {
    let rapidGaps = 0;
    for (let i = 1; i < lastMinute.length; i++) {
      if (lastMinute[i] - lastMinute[i - 1] < ROBOTIC_CADENCE_MS) rapidGaps++;
    }
    if (rapidGaps >= 3) {
      riskScore += 35;
      reasons.push("ROBOTIC_CADENCE");
    }
  }

  // Aynı yük parmak iziyle tekrarlı kazıma / fuzzing denemesi
  if (payloadFingerprint) {
    const dupCount = profile.payloadHashes.filter((h) => h === payloadFingerprint).length;
    if (dupCount >= 5) {
      riskScore += 30;
      reasons.push("REPETITIVE_PROBE");
    }
  }

  const ua = String(request.rawRequest?.headers?.["user-agent"] || "").trim().toLowerCase();
  if (!ua || BOT_UA_TOKENS.some((tok) => ua.includes(tok))) {
    riskScore += 30;
    reasons.push("SUSPICIOUS_BOT_UA");
  }

  profile.timestamps.push(now);
  if (payloadFingerprint) {
    profile.payloadHashes.push(payloadFingerprint);
    if (profile.payloadHashes.length > 30) profile.payloadHashes.shift();
  }

  if (riskScore >= 70) {
    profile.blockedUntil = now + TEMP_BLOCK_DURATION_MS;
    callerProfiles.set(key, profile);
    await writeServerAuditLog("BOT_DEFENSE_TEMP_BLOCK", {
      endpoint: endpointName,
      uid: request.auth?.uid || "anonymous",
      ipHash,
      riskScore,
      reasons,
    });
    throw new HttpsError(
      "resource-exhausted",
      "Çok sık veya şüpheli istek tespit edildi; lütfen kısa süre bekleyin."
    );
  }

  callerProfiles.set(key, profile);
}

function isAllowedAudioUrl(rawUrl) {
  try {
    const parsed = new URL(String(rawUrl));
    if (parsed.protocol !== "https:") return false;
    if (parsed.username || parsed.password) return false;
    if (parsed.port && parsed.port !== "443") return false;
    const host = parsed.hostname.toLowerCase();
    return host === "cdn.ai33.pro" || host === "api.ai33.pro" || host.endsWith(".ai33.pro");
  } catch {
    return false;
  }
}

/**
 * 1) App Check + Davranışsal Bot Savunmalı Ses Sentezi Proxy'si
 */
exports.ttsProxy = onCall(
  {
    region: "europe-west3",
    enforceAppCheck: true,
    secrets: [AI33_API_KEY, AI33_VOICE_ID],
    maxInstances: 5,
    timeoutSeconds: 30,
    memory: "256MiB",
  },
  async (request) => {
    if (!request.data || typeof request.data !== "object" || Array.isArray(request.data)) {
      throw new HttpsError("invalid-argument", "Geçersiz istek gövdesi.");
    }
    for (const k of Object.keys(request.data)) {
      if (!ALLOWED_TTS_KEYS.has(k)) {
        throw new HttpsError("invalid-argument", "İzin verilmeyen parametre reddedildi.");
      }
    }

    const rawInput = typeof request.data.text === "string" ? request.data.text : "";
    const rawText = rawInput.replace(/[\u0000-\u001F\u007F]/g, " ").replace(/\s+/g, " ").trim();
    if (!rawText || rawText.length > 600) {
      throw new HttpsError("invalid-argument", "Metin 1-600 karakter arasında olmalıdır.");
    }

    const payloadFp = crypto.createHash("sha256").update(rawText).digest("hex").slice(0, 16);
    await evaluateServerBotDefense(request, payloadFp, "ttsProxy");

    const rawSpeed = Number(request.data.speed ?? 1.0);
    const speed = Number.isFinite(rawSpeed) ? Math.min(1.3, Math.max(0.7, rawSpeed)) : 1.0;

    const apiKey = AI33_API_KEY.value();
    const voiceId = AI33_VOICE_ID.value();
    if (!apiKey || !voiceId) {
      throw new HttpsError("failed-precondition", "Sunucu ses sırrı yapılandırılmamış.");
    }

    const form = new FormData();
    form.append("voice_id", voiceId);
    form.append("text", rawText);
    form.append("speed", speed.toFixed(2));
    form.append("with_transcript", "false");

    const createRes = await fetch("https://api.ai33.pro/v3/text-to-speech", {
      method: "POST",
      headers: { "xi-api-key": apiKey },
      body: form,
      signal: AbortSignal.timeout(10_000),
    });

    if (!createRes.ok) {
      throw new HttpsError("unavailable", "Ses sentezi servisi yanıt vermedi.");
    }
    const createJson = await createRes.json();
    const taskId = String(createJson?.task_id ?? "").trim();
    if (!TASK_ID_REGEX.test(taskId)) {
      throw new HttpsError("internal", "Ses görevi başlatılamadı.");
    }

    for (let attempt = 0; attempt < 20; attempt++) {
      await new Promise((r) => setTimeout(r, 800));
      const pollRes = await fetch(`https://api.ai33.pro/v1/task/${encodeURIComponent(taskId)}`, {
        headers: { "xi-api-key": apiKey },
        signal: AbortSignal.timeout(8_000),
      });
      if (!pollRes.ok) continue;
      const pollJson = await pollRes.json();
      const status = String(pollJson?.status || "").toLowerCase();
      if (status === "done" && pollJson?.metadata?.audio_url) {
        const candidateUrl = String(pollJson.metadata.audio_url).trim();
        if (!isAllowedAudioUrl(candidateUrl)) {
          throw new HttpsError("permission-denied", "Güvenilmeyen ses adresi reddedildi.");
        }
        return { audioUrl: candidateUrl };
      }
      if (status === "error" || status === "failed") {
        throw new HttpsError("internal", "Ses sentezi görevi başarısız oldu.");
      }
    }

    throw new HttpsError("deadline-exceeded", "Ses sentezi zaman aşımına uğradı.");
  }
);

/**
 * 2) Sunucu Yönetimli Kasa Anahtarı Dağıtımı (İnanç Hoca Direktifi #2)
 *    - APK içinde statik anahtar bulundurmadan yalnızca Play Integrity App Check onaylı
 *      cihazlara 24 saatlik oturum anahtarı türetir; istemci bu anahtarı donanım `AndroidKeyStore`'a mühürler.
 */
exports.requestVaultKey = onCall(
  {
    region: "europe-west3",
    enforceAppCheck: true,
    consumeAppCheckToken: true,
    secrets: [VAULT_SERVER_PEPPER],
    maxInstances: 5,
    timeoutSeconds: 15,
    memory: "256MiB",
  },
  async (request) => {
    const appId = String(request.app?.appId || "unknown");
    await evaluateServerBotDefense(request, appId, "requestVaultKey");

    const pepper = VAULT_SERVER_PEPPER.value();
    if (!pepper || pepper.length < 16) {
      throw new HttpsError("failed-precondition", "Sunucu kasa anahtar sırrı yapılandırılmamış.");
    }

    const issuedAt = Date.now();
    const dayBucket = Math.floor(issuedAt / (24 * 60 * 60 * 1000));
    const sessionKey = crypto
      .createHmac("sha256", pepper)
      .update(`BDD_VAULT_SESSION_V1|${appId}|${dayBucket}`)
      .digest("base64");

    return {
      vaultSessionKey: sessionKey,
      issuedAt,
      expiresAt: issuedAt + 24 * 60 * 60 * 1000,
    };
  }
);

/**
 * 3) Sunucu Taraflı Yetkilendirilmiş Yönetim İşlemleri (İnanç Hoca Direktifi #1)
 *    - İstemci tarafındaki Root/Frida kontrolleri aşılsa bile kritik yönetim kararları
 *      (genel ekran görüntüsü izni, e-posta engelleme/kaldırma) yalnızca sunucu tarafında
 *      doğrulanır ve değiştirilemez `security_audit_logs` koleksiyonuna yazılır.
 */
exports.adminSecurityAction = onCall(
  {
    region: "europe-west3",
    enforceAppCheck: true,
    consumeAppCheckToken: true,
    maxInstances: 3,
    timeoutSeconds: 15,
    memory: "256MiB",
  },
  async (request) => {
    assertSafePayload(request.data, 8_192);
    if (!request.auth || !ADMIN_UIDS.has(request.auth.uid)) {
      await writeServerAuditLog("UNAUTHORIZED_ADMIN_ATTEMPT", {
        uid: request.auth?.uid || "anonymous",
      });
      throw new HttpsError("permission-denied", "Bu işlem için sunucu yönetici yetkisi gereklidir.");
    }

    const action = String(request.data?.action || "").trim();
    await evaluateServerBotDefense(request, `admin:${action}`, "adminSecurityAction");

    if (action === "SET_PUBLIC_SCREENSHOTS") {
      const allowed = Boolean(request.data?.allowed);
      await db.collection("app_config").doc("security").set(
        {
          allowPublicScreenshots: allowed,
          updatedAt: Date.now(),
        },
        { merge: true }
      );
      await writeServerAuditLog("ADMIN_SET_PUBLIC_SCREENSHOTS", {
        uid: request.auth.uid,
        allowed,
      });
      return { ok: true, allowPublicScreenshots: allowed };
    }

    if (action === "BAN_EMAIL" || action === "UNBAN_EMAIL") {
      const email = String(request.data?.email || "").trim().toLowerCase();
      if (!EMAIL_REGEX.test(email) || email.length > 120) {
        throw new HttpsError("invalid-argument", "Geçersiz e-posta adresi.");
      }
      const ref = db.collection("banned_emails").doc(email);
      if (action === "BAN_EMAIL") {
        const reason = String(request.data?.reason || "Yönetici kararı").trim().slice(0, 200);
        await ref.set({ email, reason, createdAt: Date.now() });
      } else {
        await ref.delete();
      }
      await writeServerAuditLog(`ADMIN_${action}`, {
        uid: request.auth.uid,
        targetEmailHash: crypto.createHash("sha256").update(email).digest("hex").slice(0, 16),
      });
      return { ok: true };
    }

    throw new HttpsError("invalid-argument", "Bilinmeyen yönetim işlemi.");
  }
);

/**
 * 4) Ticari IP Korumalı Sunucu Taraflı Sepet Optimizasyonu (`evaluateCommercialBasket`)
 *    - 20 süpermarket kombinasyonel tek market, en uygun 2 market (yol maliyeti dahil) ve karma sepet
 *      hesaplamasını sunucu tarafında yürütür; APK tersine mühendisliğiyle ticari motor kopyalanamaz.
 *    - Yalnızca Google Play Integrity (App Check) onaylı orijinal istemcilere yanıt verir.
 */
exports.evaluateCommercialBasket = onCall(
  {
    region: "europe-west3",
    enforceAppCheck: true,
    maxInstances: 5,
    timeoutSeconds: 15,
    memory: "256MiB",
  },
  async (request) => {
    assertSafePayload(request.data, 32_768);
    const body = request.data;
    if (!body || typeof body !== "object" || !Array.isArray(body.items)) {
      throw new HttpsError("invalid-argument", "Geçersiz sepet verisi.");
    }
    if (body.items.length === 0 || body.items.length > 40) {
      throw new HttpsError("invalid-argument", "Sepet 1 ile 40 ürün arasında olmalıdır.");
    }

    const travelCostTl = Number.isFinite(Number(body.travelCostTl))
      ? Math.min(500, Math.max(0, Number(body.travelCostTl)))
      : 0;

    const fp = crypto
      .createHash("sha256")
      .update(`basket:${body.items.length}:${travelCostTl}`)
      .digest("hex")
      .slice(0, 16);
    await evaluateServerBotDefense(request, fp, "evaluateCommercialBasket");

    const markets = new Set();
    const cleanItems = body.items.map((item, idx) => {
      if (!item || typeof item !== "object" || !item.prices || typeof item.prices !== "object") {
        throw new HttpsError("invalid-argument", `Geçersiz ürün girdisi (#${idx}).`);
      }
      const id = String(item.id || `item_${idx}`).slice(0, 64);
      const qty = Number.isFinite(Number(item.qty)) ? Math.min(50, Math.max(1, Math.floor(Number(item.qty)))) : 1;
      const prices = {};
      for (const [m, p] of Object.entries(item.prices)) {
        const key = String(m).trim().toUpperCase().slice(0, 32);
        const val = Number(p);
        if (key && Number.isFinite(val) && val > 0 && val <= 100_000) {
          prices[key] = val;
          markets.add(key);
        }
      }
      if (Object.keys(prices).length === 0) {
        throw new HttpsError("invalid-argument", `Ürün fiyat teklifi bulunamadı (${id}).`);
      }
      return { id, qty, prices };
    });

    const marketList = Array.from(markets).slice(0, 25);

    // 1. Karma sepet (her ürün en ucuz marketinden)
    let mixedTotal = 0;
    const mixedAssignments = {};
    for (const item of cleanItems) {
      let bestM = null;
      let bestP = Infinity;
      for (const [m, p] of Object.entries(item.prices)) {
        if (p < bestP) {
          bestP = p;
          bestM = m;
        }
      }
      mixedTotal += bestP * item.qty;
      mixedAssignments[item.id] = { market: bestM, unitPrice: bestP };
    }

    // 2. En ucuz tek market
    let bestSingle = null;
    for (const m of marketList) {
      let total = 0;
      let valid = true;
      for (const item of cleanItems) {
        if (item.prices[m] == null) {
          valid = false;
          break;
        }
        total += item.prices[m] * item.qty;
      }
      if (valid && (!bestSingle || total < bestSingle.total)) {
        bestSingle = { market: m, total: Number(total.toFixed(2)) };
      }
    }

    // 3. En uygun 2 market kombinasyonu (yol maliyeti dahil)
    let bestPair = null;
    for (let i = 0; i < marketList.length; i++) {
      for (let j = i + 1; j < marketList.length; j++) {
        const m1 = marketList[i];
        const m2 = marketList[j];
        let total = travelCostTl;
        let valid = true;
        for (const item of cleanItems) {
          const p1 = item.prices[m1];
          const p2 = item.prices[m2];
          if (p1 == null && p2 == null) {
            valid = false;
            break;
          }
          total += Math.min(p1 ?? Infinity, p2 ?? Infinity) * item.qty;
        }
        if (valid && (!bestPair || total < bestPair.total)) {
          bestPair = { markets: [m1, m2], total: Number(total.toFixed(2)) };
        }
      }
    }

    const roundedMixed = Number(mixedTotal.toFixed(2));
    const singleSavings = bestSingle ? Number(Math.max(0, bestSingle.total - roundedMixed).toFixed(2)) : 0;

    return {
      ok: true,
      serverComputed: true,
      mixedBasket: { total: roundedMixed, assignments: mixedAssignments },
      bestSingleMarket: bestSingle,
      bestTwoMarkets: bestPair,
      potentialSavingsTl: singleSavings,
    };
  }
);

/**
 * 5) Ticari IP Korumalı Sunucu Taraflı Günlük Bütçe & Menü Planlayıcı (`planCommercialDailyBudget`)
 *    - "Cebimde X ₺ Var" bütçe ve protein/maliyet yoğunluğu optimizasyonunu sunucuda yürütür.
 *    - Yalnızca Google Play Integrity (App Check) onaylı orijinal istemcilere yanıt verir.
 */
exports.planCommercialDailyBudget = onCall(
  {
    region: "europe-west3",
    enforceAppCheck: true,
    maxInstances: 5,
    timeoutSeconds: 15,
    memory: "256MiB",
  },
  async (request) => {
    assertSafePayload(request.data, 49_152);
    const body = request.data;
    if (!body || typeof body !== "object" || !Array.isArray(body.candidates)) {
      throw new HttpsError("invalid-argument", "Geçersiz bütçe planlama verisi.");
    }
    if (body.candidates.length === 0 || body.candidates.length > 100) {
      throw new HttpsError("invalid-argument", "Aday tarif listesi 1-100 arasında olmalıdır.");
    }

    const budgetTl = Number(body.budgetTl);
    if (!Number.isFinite(budgetTl) || budgetTl < 10 || budgetTl > 25_000) {
      throw new HttpsError("invalid-argument", "Geçersiz günlük bütçe tutarı.");
    }
    const mealSlots = Array.isArray(body.slots) && body.slots.length >= 1 && body.slots.length <= 3
      ? body.slots.map((s) => String(s).trim().toUpperCase().slice(0, 24))
      : ["KAHVALTI", "YEMEK"];

    const fp = crypto
      .createHash("sha256")
      .update(`budget:${budgetTl.toFixed(0)}:${mealSlots.join(",")}:${body.candidates.length}`)
      .digest("hex")
      .slice(0, 16);
    await evaluateServerBotDefense(request, fp, "planCommercialDailyBudget");

    const clean = body.candidates
      .map((c, idx) => {
        if (!c || typeof c !== "object") return null;
        const id = String(c.id || `r_${idx}`).slice(0, 64);
        const category = String(c.category || "YEMEK").trim().toUpperCase().slice(0, 24);
        const costTl = Number(c.costTl);
        const proteinG = Math.max(0, Math.min(500, Number(c.proteinG) || 0));
        const kcal = Math.max(0, Math.min(10000, Number(c.kcal) || 0));
        if (!Number.isFinite(costTl) || costTl <= 0 || costTl > 25_000) return null;
        // Ticari değer puanı: bütçe verimliliği + yüksek protein yoğunluğu
        const valueScore = (proteinG * 2.15 + Math.min(kcal, 900) * 0.04) / Math.max(costTl, 5);
        return { id, category, costTl, proteinG, kcal, valueScore };
      })
      .filter(Boolean);

    if (clean.length === 0) {
      throw new HttpsError("invalid-argument", "Geçerli maliyetli tarif bulunamadı.");
    }

    const picked = [];
    const usedIds = new Set();
    let remaining = budgetTl;

    for (let sIdx = 0; sIdx < mealSlots.length; sIdx++) {
      const slot = mealSlots[sIdx];
      const slotsLeft = mealSlots.length - sIdx;
      const slotCap = sIdx === mealSlots.length - 1 ? remaining : remaining * (0.62 / Math.max(1, slotsLeft - 0.35));
      const pool = clean
        .filter((c) => !usedIds.has(c.id) && (c.category === slot || slot === "ANY") && c.costTl <= remaining)
        .sort((a, b) => {
          const aFits = a.costTl <= slotCap ? 1 : 0;
          const bFits = b.costTl <= slotCap ? 1 : 0;
          if (aFits !== bFits) return bFits - aFits;
          return b.valueScore - a.valueScore;
        });

      const fallbackPool = pool.length > 0
        ? pool
        : clean.filter((c) => !usedIds.has(c.id) && c.costTl <= remaining).sort((a, b) => a.costTl - b.costTl);

      if (fallbackPool.length > 0) {
        const chosen = fallbackPool[0];
        picked.push({ slot, recipeId: chosen.id, costTl: Number(chosen.costTl.toFixed(2)) });
        usedIds.add(chosen.id);
        remaining = Math.max(0, remaining - chosen.costTl);
      }
    }

    const totalCost = Number((budgetTl - remaining).toFixed(2));
    return {
      ok: true,
      serverComputed: true,
      selectedMeals: picked,
      totalCostTl: totalCost,
      remainingTl: Number(remaining.toFixed(2)),
    };
  }
);
