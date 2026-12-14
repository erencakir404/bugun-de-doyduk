"use strict";
const test = require("node:test");
const assert = require("node:assert");
const lib = require("../lib");

test("validateInput sınırları", () => {
  assert.strictEqual(lib.validateInput(null), null);
  assert.strictEqual(lib.validateInput({ text: "" }), null);
  assert.strictEqual(lib.validateInput({ text: "a".repeat(1201) }), null);
  assert.deepStrictEqual(lib.validateInput({ text: " merhaba ", speed: 9 }), { text: "merhaba", speed: "1.50" });
  assert.deepStrictEqual(lib.validateInput({ text: "x", speed: "abc" }), { text: "x", speed: "1.00" });
});

test("ses URL izin listesi", () => {
  assert.ok(lib.isAllowedAudioUrl("https://cdn.ai33.pro/a.mp3"));
  assert.ok(!lib.isAllowedAudioUrl("http://cdn.ai33.pro/a.mp3"));
  assert.ok(!lib.isAllowedAudioUrl("https://ai33.pro.evil.com/a.mp3"));
  assert.ok(!lib.isAllowedAudioUrl("https://evilai33.pro/a.mp3"));
  assert.ok(!lib.isAllowedAudioUrl("https://user:pw@cdn.ai33.pro/a.mp3"));
  assert.ok(!lib.isAllowedAudioUrl("https://cdn.ai33.pro:8443/a.mp3"));
  assert.ok(!lib.isAllowedAudioUrl("https://169.254.169.254/latest"));
});

test("task id yol enjeksiyonu reddedilir", () => {
  assert.strictEqual(lib.extractTaskId({ task_id: "../../v1/credits" }), null);
  assert.strictEqual(lib.extractTaskId({ task_id: "abc_123-X" }), "abc_123-X");
});

function resp(status, body, ctype) {
  return new Response(body, { status, headers: { "content-type": ctype } });
}

test("görev akışı: anahtar CDN'e gitmez, ses döner", async () => {
  const calls = [];
  const mp3 = Buffer.alloc(2048, 7);
  const fake = async (url, opts) => {
    calls.push({ url, key: opts && opts.headers && opts.headers["xi-api-key"] });
    if (url.endsWith("/v3/text-to-speech")) return resp(200, JSON.stringify({ task_id: "t1" }), "application/json");
    if (url.includes("/v1/task/t1")) return resp(200, JSON.stringify({ status: "done", metadata: { audio_url: "https://cdn.ai33.pro/x.mp3" } }), "application/json");
    if (url === "https://cdn.ai33.pro/x.mp3") return resp(200, mp3, "audio/mpeg");
    throw new Error("unexpected " + url);
  };
  const out = await lib.synthesize({ apiKey: "K", voiceId: "v", text: "t", speed: "1.00" }, fake, async () => {});
  assert.strictEqual(out.length, 2048);
  assert.strictEqual(calls.find((c) => c.url.startsWith("https://cdn")).key, undefined);
});

test("izin dışı ses adresi reddedilir", async () => {
  const fake = async () => resp(200, JSON.stringify({ audio_url: "https://attacker.example/x.mp3" }), "application/json");
  await assert.rejects(lib.synthesize({ apiKey: "K", voiceId: "v", text: "t", speed: "1.00" }, fake), /audio-host-not-allowed/);
});

test("4 MB üstü ses reddedilir", async () => {
  const big = Buffer.alloc(lib.MAX_AUDIO_BYTES + 10);
  const fake = async () => resp(200, big, "audio/mpeg");
  await assert.rejects(lib.synthesize({ apiKey: "K", voiceId: "v", text: "t", speed: "1.00" }, fake), /audio-too-large/);
});

test("402 kota hatasına çevrilir", async () => {
  const fake = async () => resp(402, "{}", "application/json");
  await assert.rejects(lib.synthesize({ apiKey: "K", voiceId: "v", text: "t", speed: "1.00" }, fake), lib.QuotaError);
});
