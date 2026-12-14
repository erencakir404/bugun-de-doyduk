"use strict";
/**
 * Bugün de Doyduk — sunucu tarafı AI33 ses proxy'si.
 *
 * Güvenlik:
 *  - AI33 API anahtarı yalnızca Secret Manager'da (AI33_API_KEY). Depoda ve APK'da yoktur.
 *  - enforceAppCheck + consumeAppCheckToken: yalnızca Play Integrity'den geçen resmi uygulama,
 *    her belirteci bir kez kullanarak çağırabilir (curl/script/klon/tekrar oynatma reddedilir).
 *  - Oturum zorunlu; kullanıcı başına ve global günlük kota (kredi yakma saldırısına karşı).
 *  - Ses yalnızca https://*.ai33.pro adresinden, 4 MB sınırıyla indirilir.
 */
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret, defineString, defineInt } = require("firebase-functions/params");
const logger = require("firebase-functions/logger");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { validateInput, synthesize, QuotaError } = require("./lib");

initializeApp();

const AI33_API_KEY = defineSecret("AI33_API_KEY");
const AI33_VOICE_ID = defineString("AI33_VOICE_ID", { default: "fishaudio_a205cf310c7245aa894b092c067aadb2" });
const PER_USER_DAILY = defineInt("AI33_PER_USER_DAILY", { default: 120 });
const GLOBAL_DAILY = defineInt("AI33_GLOBAL_DAILY", { default: 2000 });

function dayKey() {
  return new Date().toISOString().slice(0, 10).replace(/-/g, "");
}

async function consumeQuota(uid) {
  const db = getFirestore();
  const day = dayKey();
  const userRef = db.doc(`ai33_quota/u_${uid}_${day}`);
  const globalRef = db.doc(`ai33_quota/global_${day}`);
  await db.runTransaction(async (tx) => {
    const [u, g] = await Promise.all([tx.get(userRef), tx.get(globalRef)]);
    const uc = u.exists ? u.get("count") || 0 : 0;
    const gc = g.exists ? g.get("count") || 0 : 0;
    if (uc >= PER_USER_DAILY.value() || gc >= GLOBAL_DAILY.value()) {
      throw new HttpsError("resource-exhausted", "Günlük ses kotası doldu.");
    }
    const expireAt = new Date(Date.now() + 3 * 24 * 3600 * 1000);
    tx.set(userRef, { count: FieldValue.increment(1), expireAt }, { merge: true });
    tx.set(globalRef, { count: FieldValue.increment(1), expireAt }, { merge: true });
  });
}

exports.ai33Tts = onCall(
  {
    region: "europe-west1",
    secrets: [AI33_API_KEY],
    enforceAppCheck: true,
    consumeAppCheckToken: true,
    timeoutSeconds: 75,
    memory: "256MiB",
    maxInstances: 5,
    concurrency: 20,
  },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Oturum gerekli.");
    }
    const input = validateInput(request.data);
    if (!input) {
      throw new HttpsError("invalid-argument", "Geçersiz istek.");
    }
    await consumeQuota(request.auth.uid);
    try {
      const audio = await synthesize({
        apiKey: AI33_API_KEY.value(),
        voiceId: AI33_VOICE_ID.value(),
        text: input.text,
        speed: input.speed,
      });
      return { audioBase64: audio.toString("base64"), mime: "audio/mpeg" };
    } catch (err) {
      if (err instanceof QuotaError) {
        throw new HttpsError("resource-exhausted", "Ses servisi kotası doldu.");
      }
      // Ayrıntı yalnızca sunucu günlüğüne; istemciye genel hata
      logger.warn("ai33Tts upstream failure", { reason: String(err && err.message) });
      throw new HttpsError("unavailable", "Ses servisi şu an kullanılamıyor.");
    }
  }
);
