/**
 * Bugün de Doyduk — Sunucu-Tarafı App Check Korumalı Ses Sentezi Proxy'si (Cloud Functions v2)
 *
 * Güvenlik Mimarisi:
 * - AI33_API_KEY ve AI33_VOICE_ID ASLA Android APK'sında veya Git deposunda bulunmaz.
 * - Anahtarlar yalnızca Google Cloud Secret Manager'da saklanır:
 *     firebase functions:secrets:set AI33_API_KEY
 *     firebase functions:secrets:set AI33_VOICE_ID
 * - `enforceAppCheck: true` sayesinde yalnızca Google Play Integrity doğrulamasından geçen
 *   orijinal imzalı Bugün de Doyduk uygulaması bu uç noktayı çağırabilir.
 */
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");

const AI33_API_KEY = defineSecret("AI33_API_KEY");
const AI33_VOICE_ID = defineSecret("AI33_VOICE_ID");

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
    const rawText = typeof request.data?.text === "string" ? request.data.text.trim() : "";
    if (!rawText || rawText.length > 600) {
      throw new HttpsError("invalid-argument", "Metin 1-600 karakter arasında olmalıdır.");
    }

    const rawSpeed = Number(request.data?.speed ?? 1.0);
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
    });

    if (!createRes.ok) {
      throw new HttpsError("unavailable", "Ses sentezi servisi yanıt vermedi.");
    }
    const createJson = await createRes.json();
    const taskId = createJson?.task_id;
    if (!taskId) {
      throw new HttpsError("internal", "Ses görevi başlatılamadı.");
    }

    for (let attempt = 0; attempt < 20; attempt++) {
      await new Promise((r) => setTimeout(r, 800));
      const pollRes = await fetch(`https://api.ai33.pro/v1/task/${encodeURIComponent(taskId)}`, {
        headers: { "xi-api-key": apiKey },
      });
      if (!pollRes.ok) continue;
      const pollJson = await pollRes.json();
      const status = String(pollJson?.status || "").toLowerCase();
      if (status === "done" && pollJson?.metadata?.audio_url) {
        return { audioUrl: String(pollJson.metadata.audio_url) };
      }
      if (status === "error" || status === "failed") {
        throw new HttpsError("internal", "Ses sentezi görevi başarısız oldu.");
      }
    }

    throw new HttpsError("deadline-exceeded", "Ses sentezi zaman aşımına uğradı.");
  }
);
