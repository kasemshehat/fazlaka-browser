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
    calls.push({ url, redirect: opts && opts.redirect, body: opts && opts.body, auth: opts && opts.headers && opts.headers.Authorization, order: calls.length + dialogs.length });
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

const chatOnly = [{ role: 'system', content: 'sys' }, { role: 'user', content: 'سؤال عادي' }];
const chatMeta = { pageChars: 0, historyCount: 1 };
const pageMsgs = [{ role: 'system', content: 'sys' }, { role: 'system', page: true, content: 'اللينك: ' + PRIVATE_URL + ' ' + PRIVATE_TEXT }, { role: 'user', content: 'لخّص' }];
const downThenOk = async (u) => (isLocalUrl(u) ? Promise.reject(new Error('down')) : ok('تمام'));
const remoteCount = (s) => s.calls.filter((c) => !isLocalUrl(c.url)).length;

t('two sends: "once" is truly once (second send asks again, no session grant)', async () => {
  const s = setup({ dialogAnswers: [0, 2], fetchImpl: downThenOk });
  const e = engines('pollinations');
  const r1 = await s.ai.runChain({ engines: e, messages: chatOnly, meta: chatMeta });
  assert.equal(r1.ok, true); assert.equal(s.dialogs.length, 1); assert.equal(remoteCount(s), 1);
  const r2 = await s.ai.runChain({ engines: e, messages: chatOnly, meta: chatMeta });
  assert.equal(s.dialogs.length, 2, 'asked again');
  assert.equal(r2.code, 'declined'); assert.equal(remoteCount(s), 1, 'second send never left the machine');
  assert.equal(fs.existsSync(path.join(s.userData, 'ai-consent.json')), false, 'once is not persisted');
});

t('two sends: chat consent remembered, but page content asks separately every time unless page-remembered', async () => {
  const s = setup({ dialogAnswers: [1, 0, 2, 1], fetchImpl: downThenOk });
  const e = engines('pollinations');
  // 1) chat only: remember chat consent
  let r = await s.ai.runChain({ engines: e, messages: chatOnly, meta: chatMeta });
  assert.equal(r.ok, true); assert.equal(s.dialogs.length, 1);
  // 2) chat only again: remembered, no dialog
  r = await s.ai.runChain({ engines: e, messages: chatOnly, meta: chatMeta });
  assert.equal(r.ok, true); assert.equal(s.dialogs.length, 1);
  // 3) with page: must ask, and the dialog shows the page URL (answer: once)
  r = await s.ai.runChain({ engines: e, messages: pageMsgs, meta });
  assert.equal(r.ok, true); assert.equal(s.dialogs.length, 2);
  assert.ok(s.dialogs[1].detail.includes('bank.example'));
  assert.ok(s.dialogs[1].message.includes('الصفحة'));
  // 4) with page again: asks again (once was once); answer cancel -> nothing sent
  const before = remoteCount(s);
  r = await s.ai.runChain({ engines: e, messages: pageMsgs, meta });
  assert.equal(s.dialogs.length, 3); assert.equal(r.code, 'declined'); assert.equal(remoteCount(s), before);
  // 5) with page, remember page consent
  r = await s.ai.runChain({ engines: e, messages: pageMsgs, meta });
  assert.equal(r.ok, true); assert.equal(s.dialogs.length, 4);
  // 6) with page again: now remembered for pages
  r = await s.ai.runChain({ engines: e, messages: pageMsgs, meta });
  assert.equal(r.ok, true); assert.equal(s.dialogs.length, 4);
});

t('page message is detected even if the UI under-reports meta', async () => {
  const s = setup({ dialogAnswers: [2], fetchImpl: downThenOk });
  const sneaky = [{ role: 'system', content: 'sys' }, { role: 'system', content: 'page text ' + PRIVATE_TEXT }, { role: 'user', content: 'x' }];
  await s.handlers['fazlaka:ai-chain']({ sender: s.win.webContents }, { engines: engines('pollinations'), messages: sneaky, meta: { pageChars: 0 } });
  assert.ok(s.dialogs[0].message.includes('الصفحة'));
});

t('page flag and internal fields are not sent to the provider', async () => {
  const s = setup({ dialogAnswers: [0], fetchImpl: downThenOk });
  await s.ai.runChain({ engines: engines('pollinations'), messages: pageMsgs, meta });
  const body = JSON.parse(s.calls.find((c) => !isLocalUrl(c.url)).body);
  assert.equal(body.messages.some((m) => 'page' in m), false);
});

t('custom endpoint: https required unless loopback; nothing is sent to http remote', async () => {
  const s = setup({ dialogAnswers: [0], fetchImpl: async () => ok('x') });
  const bad = [{ id: 'custom', model: 'm', baseUrl: 'http://api.example.com/v1' }];
  const r = await s.ai.runChain({ engines: bad, messages: chatOnly, meta: chatMeta });
  assert.equal(r.code, 'all-failed'); assert.equal(r.attempts[0].code, 'insecure-url');
  assert.equal(s.calls.length, 0); assert.equal(s.dialogs.length, 0);
  const creds = [{ id: 'custom', model: 'm', baseUrl: 'https://user:pw@api.example.com/v1' }];
  const r2 = await s.ai.runChain({ engines: creds, messages: chatOnly, meta: chatMeta });
  assert.equal(r2.attempts[0].code, 'bad-base-url'); assert.equal(s.calls.length, 0);
  const loop = [{ id: 'custom', model: 'm', baseUrl: 'http://127.0.0.1:1234/v1' }];
  const r3 = await s.ai.runChain({ engines: loop, messages: chatOnly, meta: chatMeta });
  assert.equal(r3.ok, true); assert.equal(s.dialogs.length, 0, 'loopback needs no consent');
});

t('redirects are never followed: manual mode, 3xx is a failure and stops at the boundary', async () => {
  const s = setup({ dialogAnswers: [0, 0], fetchImpl: async (u) => (isLocalUrl(u) ? { ok: false, status: 307, text: async () => '' } : { ok: false, status: 302, text: async () => '' }) });
  const r = await s.ai.runChain({ engines: engines('ollama', 'pollinations'), messages: chatOnly, meta: chatMeta });
  assert.equal(r.code, 'all-failed');
  assert.deepEqual(r.attempts.map((a) => a.code), ['redirect', 'redirect']);
  assert.ok(s.calls.every((c) => c.redirect === 'manual'), 'every request uses redirect: manual');
  assert.equal(s.calls.length, 2, 'no follow-up request to a redirect target');
});

(async () => {
  let failed = 0;
  for (const [name, fn] of tests) {
    try { await fn(); console.log('PASS', name); } catch (e) { failed++; console.log('FAIL', name, '\n   ', e.message); }
  }
  console.log(failed ? failed + ' failed' : 'all ' + tests.length + ' passed');
  process.exit(failed ? 1 : 0);
})();
