/**
 * Bugün de Doyduk — Sunucu-Tarafı App Check Korumalı Ses Sentezi Proxy'si (Cloud Functions v2)
 *
 * Güvenlik Mimarisi:
 * - AI33_API_KEY ve AI33_VOICE_ID ASLA Android APK'sında veya Git deposunda bulunmaz.
 * - Anahtarlar yalnızca Google Cloud Secret Manager'da saklanır.
 * - `enforceAppCheck: true` sayesinde yalnızca Google Play Integrity doğrulamasından geçen
 *   orijinal imzalı Bugün de Doyduk uygulaması bu uç noktayı çağırabilir.
 * - Red-Team Sertleştirmesi (v0.18.0):
 *   1) İstemci başına (UID + SHA-256 IP karması) kayan pencereli hız sınırı (15 istek/dk, 120 istek/saat) — kredi sömürüsü engeli.
 *   2) Yalnızca izinli alanlar (`text`, `speed`) kabul edilir; kontrol karakter temizliği uygulanır.
 *   3) Upstream fetch zaman aşımı (10 sn), taskId beyaz liste doğrulaması ve dönen audioUrl için katı HTTPS *.ai33.pro SSRF kilidi.
 */
const crypto = require("node:crypto");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");

const AI33_API_KEY = defineSecret("AI33_API_KEY");
const AI33_VOICE_ID = defineSecret("AI33_VOICE_ID");
const TASK_ID_REGEX = /^[A-Za-z0-9_-]{1,128}$/;
const ALLOWED_KEYS = new Set(["text", "speed"]);

const RATE_WINDOW_MINUTE_MS = 60_000;
const RATE_WINDOW_HOUR_MS = 3_600_000;
const MAX_REQ_PER_MINUTE = 15;
const MAX_REQ_PER_HOUR = 120;
const callerBuckets = new Map();

function enforceRateLimit(request) {
  const uidPart = request.auth?.uid ? `u:${request.auth.uid}` : "anon";
  const rawIp =
    request.rawRequest?.headers?.["x-forwarded-for"]?.toString().split(",")[0]?.trim() ||
    request.rawRequest?.ip ||
    "unknown";
  const ipHash = crypto.createHash("sha256").update(rawIp).digest("hex").slice(0, 16);
  const key = `${uidPart}|ip:${ipHash}`;
  const now = Date.now();

  if (callerBuckets.size > 2048) {
    for (const [k, timestamps] of callerBuckets.entries()) {
      const fresh = timestamps.filter((t) => now - t < RATE_WINDOW_HOUR_MS);
      if (fresh.length === 0) callerBuckets.delete(k);
      else callerBuckets.set(k, fresh);
    }
  }

  const history = (callerBuckets.get(key) || []).filter((t) => now - t < RATE_WINDOW_HOUR_MS);
  const lastMinuteCount = history.filter((t) => now - t < RATE_WINDOW_MINUTE_MS).length;
  if (lastMinuteCount >= MAX_REQ_PER_MINUTE || history.length >= MAX_REQ_PER_HOUR) {
    throw new HttpsError("resource-exhausted", "Çok sık ses isteği gönderildi; lütfen kısa süre bekleyin.");
  }
  history.push(now);
  callerBuckets.set(key, history);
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
    enforceRateLimit(request);

    if (!request.data || typeof request.data !== "object" || Array.isArray(request.data)) {
      throw new HttpsError("invalid-argument", "Geçersiz istek gövdesi.");
    }
    for (const k of Object.keys(request.data)) {
      if (!ALLOWED_KEYS.has(k)) {
        throw new HttpsError("invalid-argument", "İzin verilmeyen parametre reddedildi.");
      }
    }

    const rawInput = typeof request.data.text === "string" ? request.data.text : "";
    const rawText = rawInput.replace(/[\u0000-\u001F\u007F]/g, " ").replace(/\s+/g, " ").trim();
    if (!rawText || rawText.length > 600) {
      throw new HttpsError("invalid-argument", "Metin 1-600 karakter arasında olmalıdır.");
    }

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
