"use strict";
/**
 * AI33 proxy'sinin saf yardımcıları (Firebase'den bağımsız, `node --test` ile sınanır).
 */

const AI33_BASE = "https://api.ai33.pro";
const MAX_TEXT_CHARS = 1200;
const MAX_AUDIO_BYTES = 4 * 1024 * 1024;
const POLL_ATTEMPTS = 25;
const POLL_DELAY_MS = 1100;

/** İstemci girdisini doğrular; hatalıysa null döner. */
function validateInput(data) {
  if (!data || typeof data !== "object") return null;
  const text = typeof data.text === "string" ? data.text.trim() : "";
  if (text.length < 1 || text.length > MAX_TEXT_CHARS) return null;
  const speedRaw = Number(data.speed);
  const speed = Number.isFinite(speedRaw) ? Math.min(1.5, Math.max(0.5, speedRaw)) : 1.0;
  return { text, speed: speed.toFixed(2) };
}

/** Yalnızca HTTPS ve *.ai33.pro adreslerinden ses indirilmesine izin verir (SSRF engeli). */
function isAllowedAudioUrl(raw) {
  let u;
  try { u = new URL(raw); } catch { return false; }
  if (u.protocol !== "https:") return false;
  if (u.username || u.password) return false;
  if (u.port && u.port !== "443") return false;
  const host = u.hostname.toLowerCase();
  return host === "ai33.pro" || host.endsWith(".ai33.pro");
}

function extractAudioUrl(obj) {
  if (!obj || typeof obj !== "object") return null;
  const c = [
    obj.metadata && obj.metadata.audio_url,
    obj.audio_url,
    obj.data && obj.data.audio_url,
    obj.result && obj.result.audio_url,
    obj.url,
  ];
  return c.find((v) => typeof v === "string" && v.startsWith("https://")) || null;
}

function extractTaskId(obj) {
  if (!obj || typeof obj !== "object") return null;
  const c = [obj.task_id, obj.data && obj.data.task_id, obj.id];
  const id = c.find((v) => typeof v === "string" && v.length > 0);
  // Yol enjeksiyonunu engellemek için yalnızca güvenli karakterler
  return id && /^[A-Za-z0-9_-]{1,128}$/.test(id) ? id : null;
}

/** Yanıt gövdesini üst sınırla okur (bellek/disk DoS engeli). */
async function readBounded(res, maxBytes = MAX_AUDIO_BYTES) {
  const len = Number(res.headers.get("content-length") || 0);
  if (len > maxBytes) throw new Error("audio-too-large");
  const reader = res.body.getReader();
  const chunks = [];
  let total = 0;
  for (;;) {
    const { done, value } = await reader.read();
    if (done) break;
    total += value.byteLength;
    if (total > maxBytes) {
      await reader.cancel();
      throw new Error("audio-too-large");
    }
    chunks.push(Buffer.from(value));
  }
  return Buffer.concat(chunks);
}

class QuotaError extends Error {}
class UpstreamError extends Error {}

/**
 * AI33'ten ses üretir ve MP3 baytlarını döndürür.
 * fetchImpl ve sleep test için enjekte edilebilir.
 */
async function synthesize({ apiKey, voiceId, text, speed }, fetchImpl = fetch, sleep = (ms) => new Promise((r) => setTimeout(r, ms))) {
  const form = new FormData();
  form.append("voice_id", voiceId);
  form.append("text", text);
  form.append("speed", speed);
  form.append("with_transcript", "false");

  const headers = { "xi-api-key": apiKey, "Accept": "application/json, audio/mpeg" };
  const res = await fetchImpl(`${AI33_BASE}/v3/text-to-speech`, { method: "POST", headers, body: form, redirect: "error" });
  if (res.status === 402 || res.status === 429) throw new QuotaError("upstream-quota");
  if (!res.ok) throw new UpstreamError(`upstream-${res.status}`);

  const ctype = (res.headers.get("content-type") || "").toLowerCase();
  if (ctype.includes("audio") || ctype.includes("octet-stream")) {
    return readBounded(res);
  }
  const obj = await res.json().catch(() => null);
  let audioUrl = extractAudioUrl(obj);
  if (!audioUrl) {
    const taskId = extractTaskId(obj);
    if (!taskId) throw new UpstreamError("no-audio");
    for (let i = 0; i < POLL_ATTEMPTS && !audioUrl; i++) {
      await sleep(POLL_DELAY_MS);
      const p = await fetchImpl(`${AI33_BASE}/v1/task/${encodeURIComponent(taskId)}`, { headers: { "xi-api-key": apiKey, "Accept": "application/json" }, redirect: "error" });
      if (!p.ok) continue;
      const t = await p.json().catch(() => null);
      const status = String((t && t.status) || "").toLowerCase();
      if (status === "error" || status === "failed") throw new UpstreamError("task-failed");
      if (["done", "completed", "success"].includes(status)) audioUrl = extractAudioUrl(t);
    }
    if (!audioUrl) throw new UpstreamError("task-timeout");
  }
  if (!isAllowedAudioUrl(audioUrl)) throw new UpstreamError("audio-host-not-allowed");
  // Ses CDN'ine API anahtarı GÖNDERİLMEZ
  const a = await fetchImpl(audioUrl, { headers: { "Accept": "audio/mpeg" }, redirect: "error" });
  if (!a.ok) throw new UpstreamError(`audio-${a.status}`);
  const buf = await readBounded(a);
  if (buf.length <= 512) throw new UpstreamError("audio-empty");
  return buf;
}

module.exports = {
  MAX_TEXT_CHARS, MAX_AUDIO_BYTES,
  validateInput, isAllowedAudioUrl, extractAudioUrl, extractTaskId, readBounded, synthesize,
  QuotaError, UpstreamError,
};
