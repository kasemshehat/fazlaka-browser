'use strict';
// اختبارات خصوصية المساعد (بتشتغل بـ node من غير Electron): node tools/test-ai.js
const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { createAi } = require('../ai');

const PRIVATE_URL = 'https://bank.example/accounts/12345?token=SECRET-PAGE';
const PRIVATE_TEXT = 'رصيد حسابك السري 987654 جنيه';
const messages = [
  { role: 'system', content: 'sys' },
  { role: 'system', content: 'العنوان: حسابي\nاللينك: ' + PRIVATE_URL + '\nالنص:\n' + PRIVATE_TEXT },
  { role: 'user', content: 'لخّص' }
];
const meta = { pageUrl: PRIVATE_URL, pageTitle: 'حسابي', pageChars: PRIVATE_TEXT.length, historyCount: 1 };

function setup({ dialogAnswers = [], fetchImpl, encrypt = true, dir } = {}) {
  const userData = dir || fs.mkdtempSync(path.join(os.tmpdir(), 'fz-'));
  const calls = [];
  const dialogs = [];
  const handlers = {};
  const win = { webContents: {} };
  const fakeFetch = async (url, opts) => {
    calls.push({ url, auth: opts && opts.headers && opts.headers.Authorization, order: calls.length + dialogs.length });
    return fetchImpl(url, opts);
  };
  const safeStorage = {
    isEncryptionAvailable: () => encrypt,
    encryptString: (s) => Buffer.from(Buffer.from(s).map((b) => b ^ 0x5a)),
    decryptString: (b) => Buffer.from(Buffer.from(b).map((x) => x ^ 0x5a)).toString()
  };
  const dialog = {
    showMessageBox: async (_w, o) => {
      dialogs.push({ detail: o.detail, message: o.message, order: calls.length + dialogs.length });
      return { response: dialogAnswers.length ? dialogAnswers.shift() : 2 };
    }
  };
  const ai = createAi({
    app: { getPath: () => userData }, safeStorage, dialog, ipcMain: { handle: (n, f) => { handlers[n] = f; } },
    getWindow: () => win, fetchImpl: fakeFetch, platform: 'win32'
  });
  ai.register();
  return { ai, calls, dialogs, handlers, win, userData };
}

const ok = (text) => ({ ok: true, status: 200, text: async () => JSON.stringify({ choices: [{ message: { content: text } }] }) });
const fail = (status) => ({ ok: false, status, text: async () => 'err' });
const isLocalUrl = (u) => /^http:\/\/localhost:11434\//.test(u);

const engines = (...ids) => ids.map((id) => ({ id, model: 'm', accountId: '', baseUrl: id === 'custom' ? 'https://custom.example/v1' : undefined }));
const tests = [];
const t = (name, fn) => tests.push([name, fn]);

t('private page, local down: nothing leaves until the user picks a provider (decline)', async () => {
  const s = setup({ dialogAnswers: [2], fetchImpl: async (u) => { if (isLocalUrl(u)) throw new Error('ECONNREFUSED'); return ok('LEAK'); } });
  const r = await s.ai.runChain({ engines: engines('ollama', 'pollinations'), messages, meta });
  assert.equal(r.code, 'declined');
  assert.equal(s.dialogs.length, 1);
  assert.ok(s.dialogs[0].detail.includes('pollinations') || s.dialogs[0].message.includes('Pollinations'));
  assert.ok(s.dialogs[0].detail.includes('bank.example'), 'dialog names the page URL going out');
  assert.ok(s.dialogs[0].detail.includes(String(PRIVATE_TEXT.length)), 'dialog shows page text size');
  const remote = s.calls.filter((c) => !isLocalUrl(c.url));
  assert.equal(remote.length, 0, 'no request left the machine');
  assert.equal(s.calls.length, 1, 'only the local attempt happened');
});

t('after approval the send happens, and only after the dialog', async () => {
  const s = setup({ dialogAnswers: [0], fetchImpl: async (u) => { if (isLocalUrl(u)) throw new Error('down'); return ok('تمام'); } });
  const r = await s.ai.runChain({ engines: engines('ollama', 'pollinations'), messages, meta });
  assert.equal(r.ok, true); assert.equal(r.engine, 'pollinations'); assert.equal(r.local, false);
  const remoteCall = s.calls.find((c) => !isLocalUrl(c.url));
  assert.ok(remoteCall.url.startsWith('https://text.pollinations.ai/'));
  assert.ok(s.dialogs[0].order < remoteCall.order, 'dialog came before the remote request');
});

t('local engine works with no dialog and sends nothing remote', async () => {
  const s = setup({ fetchImpl: async () => ok('محلي') });
  const r = await s.ai.runChain({ engines: engines('ollama', 'pollinations', 'groq'), messages, meta });
  assert.equal(r.engine, 'ollama'); assert.equal(r.local, true);
  assert.equal(s.dialogs.length, 0); assert.equal(s.calls.length, 1); assert.ok(isLocalUrl(s.calls[0].url));
});

t('cross-provider fallback is off by default: stops after first failed cloud provider', async () => {
  const s = setup({ dialogAnswers: [0, 0], fetchImpl: async (u) => (isLocalUrl(u) ? Promise.reject(new Error('down')) : fail(500)) });
  await s.handlers['fazlaka:ai-keys-set']({ sender: s.win.webContents }, { id: 'groq', value: 'gsk_TESTKEY' });
  const r = await s.ai.runChain({ engines: engines('ollama', 'pollinations', 'groq'), messages, meta });
  assert.equal(r.code, 'fallback-blocked'); assert.equal(r.next, 'groq');
  assert.equal(s.calls.filter((c) => /groq/.test(c.url)).length, 0, 'groq never contacted');
  assert.equal(s.dialogs.length, 1);
});

t('fallback enabled: second provider needs its own consent; "always" is remembered', async () => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'fz-'));
  const f = async (u) => (isLocalUrl(u) ? Promise.reject(new Error('down')) : /pollinations/.test(u) ? fail(500) : ok('من groq'));
  let s = setup({ dir, dialogAnswers: [0, 1], fetchImpl: f });
  await s.handlers['fazlaka:ai-keys-set']({ sender: s.win.webContents }, { id: 'groq', value: 'gsk_TESTKEY' });
  let r = await s.ai.runChain({ engines: engines('ollama', 'pollinations', 'groq'), messages, meta, allowFallback: true });
  assert.equal(r.engine, 'groq'); assert.equal(s.dialogs.length, 2, 'one dialog per provider');
  s = setup({ dir, dialogAnswers: [], fetchImpl: f });
  r = await s.ai.runChain({ engines: engines('groq'), messages, meta });
  assert.equal(r.engine, 'groq'); assert.equal(s.dialogs.length, 0, 'remembered consent for groq only');
  r = await s.ai.runChain({ engines: engines('pollinations'), messages, meta });
  assert.equal(s.dialogs.length, 1, 'pollinations still asks');
});

t('seventh engine (custom) is reachable; no silent cap', async () => {
  const s = setup({ dialogAnswers: [0, 0, 0, 0, 0, 0], fetchImpl: async (u) => (/custom\.example/.test(u) ? ok('custom ok') : fail(500)) });
  for (const id of ['cloudflare', 'groq', 'openrouter', 'github']) await s.handlers['fazlaka:ai-keys-set']({ sender: s.win.webContents }, { id, value: 'k' + id });
  const list = engines('ollama', 'pollinations', 'cloudflare', 'groq', 'openrouter', 'github', 'custom');
  list[2].accountId = 'a'.repeat(32);
  const r = await s.ai.runChain({ engines: list, messages, meta, allowFallback: true });
  assert.equal(list.length, 7);
  assert.equal(r.engine, 'custom');
  assert.ok(s.calls.some((c) => /custom\.example/.test(c.url)));
});

t('keys: encrypted on disk, never returned, only sent to their own host', async () => {
  const s = setup({ fetchImpl: async () => ok('ok') });
  const h = s.handlers;
  const res = await h['fazlaka:ai-keys-set']({ sender: s.win.webContents }, { id: 'groq', value: 'gsk_SUPERSECRET' });
  assert.equal(res.stored, true); assert.equal(JSON.stringify(res).includes('SUPERSECRET'), false);
  assert.equal(JSON.stringify(await h['fazlaka:ai-keys-status']({ sender: s.win.webContents })).includes('SUPERSECRET'), false);
  const disk = fs.readFileSync(path.join(s.userData, 'ai-keys.bin'));
  assert.equal(disk.includes(Buffer.from('SUPERSECRET')), false, 'no plaintext on disk');
  // الواجهة تحاول تحوّل المفتاح لعنوان تاني: لازم يتجاهل العنوان ويستخدم عنوان groq الثابت
  const bad = [{ id: 'groq', model: 'm', baseUrl: 'https://evil.example/v1', apiKey: 'x' }];
  await s.handlers['fazlaka:ai-keys-set']({ sender: s.win.webContents }, { id: 'groq', value: 'gsk_SUPERSECRET' });
  const sd = setup({ dialogAnswers: [0], fetchImpl: async () => ok('ok') });
  await sd.handlers['fazlaka:ai-keys-set']({ sender: sd.win.webContents }, { id: 'groq', value: 'gsk_SUPERSECRET' });
  await sd.ai.runChain({ engines: bad, messages, meta });
  assert.equal(sd.calls.length, 1); assert.ok(sd.calls[0].url.startsWith('https://api.groq.com/'));
  assert.equal(sd.calls[0].auth, 'Bearer gsk_SUPERSECRET');
  assert.equal(sd.calls.some((c) => /evil/.test(c.url)), false);
});

t('no encryption available: keys stay in memory only, nothing written', async () => {
  const s = setup({ encrypt: false, dialogAnswers: [0], fetchImpl: async () => ok('ok') });
  const res = await s.handlers['fazlaka:ai-keys-set']({ sender: s.win.webContents }, { id: 'groq', value: 'gsk_MEM' });
  assert.equal(res.stored, false); assert.equal(res.persisted, false);
  assert.equal(fs.existsSync(path.join(s.userData, 'ai-keys.bin')), false);
  const r = await s.ai.runChain({ engines: engines('groq'), messages, meta });
  assert.equal(r.engine, 'groq');
});

t('clear all removes keys and remembered consent', async () => {
  const s = setup({ dialogAnswers: [1, 2], fetchImpl: async () => ok('ok') });
  await s.handlers['fazlaka:ai-keys-set']({ sender: s.win.webContents }, { id: 'groq', value: 'k' });
  await s.ai.runChain({ engines: engines('groq'), messages, meta });
  await s.handlers['fazlaka:ai-keys-set']({ sender: s.win.webContents }, { clearAll: true });
  assert.equal(fs.existsSync(path.join(s.userData, 'ai-keys.bin')), false);
  const r = await s.ai.runChain({ engines: engines('pollinations'), messages, meta });
  assert.equal(r.code, 'declined', 'consent was cleared, asks again');
});

t('requests from anything but the app window are refused', async () => {
  const s = setup({ fetchImpl: async () => ok('x') });
  const r = await s.handlers['fazlaka:ai-chain']({ sender: {} }, { engines: engines('ollama'), messages });
  assert.equal(r.code, 'forbidden'); assert.equal(s.calls.length, 0);
});

(async () => {
  let failed = 0;
  for (const [name, fn] of tests) {
    try { await fn(); console.log('PASS', name); } catch (e) { failed++; console.log('FAIL', name, '\n   ', e.message); }
  }
  console.log(failed ? failed + ' failed' : 'all ' + tests.length + ' passed');
  process.exit(failed ? 1 : 0);
})();
