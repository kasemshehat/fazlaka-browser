'use strict';
// فذلكة — المساعد: كل اللي يخص الخصوصية والمفاتيح بيحصل هنا (العملية الرئيسية)، مش في الواجهة.
//
// القواعد:
//  1. المحرك المحلي (Ollama على جهازك) بيشتغل من غير أي موافقة، لأن مفيش حاجة بتسيب جهازك.
//  2. أي محرك أونلاين: مفيش حاجة بتتبعت قبل ما المستخدم يوافق في نافذة من النظام (مش من الصفحة)،
//     بتقوله مين هيستلم وإيه البيانات. الموافقة إما "المرة دي بس" أو "دايماً لخدمة دي".
//  3. التحويل التلقائي من خدمة أونلاين لخدمة أونلاين تانية مقفول إلا لو المستخدم فعّله صراحة،
//     وحتى وقتها كل خدمة جديدة ليها موافقتها.
//  4. المفاتيح بتتخزن مشفّرة بـ Electron safeStorage هنا بس، وواجهة المتصفح مبتشوفهاش تاني.
//     لو التشفير مش متاح على الجهاز، المفاتيح بتفضل في الذاكرة لحد ما التطبيق يتقفل.
//  5. عناوين الخدمات الجاهزة ثابتة هنا، فالمفتاح مبيتبعتش غير للعنوان اللي بتاعه.

const path = require('node:path');
const fs = require('node:fs');

const AI_PATHS = new Set(['/chat/completions', '/openai']);
const SECRET_IDS = ['cloudflare', 'groq', 'openrouter', 'github', 'custom'];
const NEEDS_KEY = new Set(['cloudflare', 'groq', 'openrouter', 'github']);
const MAX_ENGINES = 12;

const LABELS = {
  ollama: 'Ollama (على جهازك)',
  pollinations: 'Pollinations',
  cloudflare: 'Cloudflare Workers AI',
  groq: 'Groq',
  openrouter: 'OpenRouter',
  github: 'GitHub Models',
  custom: 'الخدمة التانية'
};

const FIXED = {
  ollama: { baseUrl: 'http://localhost:11434/v1', timeoutMs: 120000 },
  pollinations: { baseUrl: 'https://text.pollinations.ai', path: '/openai', timeoutMs: 60000 },
  groq: { baseUrl: 'https://api.groq.com/openai/v1', timeoutMs: 60000 },
  openrouter: { baseUrl: 'https://openrouter.ai/api/v1', timeoutMs: 60000 },
  github: { baseUrl: 'https://models.github.ai/inference', timeoutMs: 60000 }
};

function isLoopbackHost(host) {
  const h = String(host || '').replace(/^\[|\]$/g, '').toLowerCase();
  return h === 'localhost' || h === '127.0.0.1' || h === '::1';
}

function hostOf(baseUrl) {
  try { return new URL(String(baseUrl)).hostname; } catch (err) { return ''; }
}

function cleanStr(v, max) {
  return typeof v === 'string' ? v.trim().slice(0, max) : '';
}

function createAi(deps) {
  const { app, safeStorage, dialog, ipcMain, getWindow } = deps;
  const doFetch = deps.fetchImpl || ((...a) => fetch(...a));
  const platform = deps.platform || process.platform;

  let secrets = null;
  let persistedConsent = null;

  const keysFile = () => path.join(app.getPath('userData'), 'ai-keys.bin');
  const consentFile = () => path.join(app.getPath('userData'), 'ai-consent.json');

  function canEncrypt() {
    try {
      if (!safeStorage || !safeStorage.isEncryptionAvailable()) return false;
      if (platform === 'linux' && safeStorage.getSelectedStorageBackend &&
          safeStorage.getSelectedStorageBackend() === 'basic_text') return false;
      return true;
    } catch (err) {
      return false;
    }
  }

  function loadSecrets() {
    if (secrets) return secrets;
    secrets = {};
    try {
      const f = keysFile();
      if (canEncrypt() && fs.existsSync(f)) {
        const obj = JSON.parse(safeStorage.decryptString(fs.readFileSync(f)));
        for (const id of SECRET_IDS) if (typeof obj[id] === 'string' && obj[id]) secrets[id] = obj[id];
      }
    } catch (err) { /* ملف تالف أو من جهاز تاني: بنبدأ فاضي */ }
    return secrets;
  }

  function saveSecrets() {
    const f = keysFile();
    try {
      if (Object.keys(secrets).length === 0) {
        if (fs.existsSync(f)) fs.unlinkSync(f);
        return true;
      }
      if (!canEncrypt()) return false;
      fs.mkdirSync(path.dirname(f), { recursive: true });
      fs.writeFileSync(f, safeStorage.encryptString(JSON.stringify(secrets)), { mode: 0o600 });
      return true;
    } catch (err) {
      return false;
    }
  }

  function loadConsent() {
    if (persistedConsent) return persistedConsent;
    persistedConsent = {};
    try {
      const f = consentFile();
      if (fs.existsSync(f)) {
        const obj = JSON.parse(fs.readFileSync(f, 'utf8'));
        if (obj && typeof obj.always === 'object') {
          for (const k of Object.keys(obj.always)) if (obj.always[k] === true) persistedConsent[k] = true;
        }
      }
    } catch (err) { /* ignore */ }
    return persistedConsent;
  }

  function saveConsent() {
    try {
      fs.mkdirSync(path.dirname(consentFile()), { recursive: true });
      fs.writeFileSync(consentFile(), JSON.stringify({ always: persistedConsent }), { mode: 0o600 });
    } catch (err) { /* ignore */ }
  }

  // مفتاح الموافقة الدايمة: كل خدمة ليها موافقة للمحادثة (chat) وموافقة منفصلة لمحتوى الصفحة (page).
  // موافقة الصفحة بتغطي المحادثة كمان، لكن موافقة المحادثة مبتغطيش الصفحة.
  function consentKey(kind, id, cfg) {
    return kind + ':' + (id === 'custom' ? 'custom:' + hostOf(cfg.baseUrl) : id);
  }

  function includesPage(messages, meta) {
    const m = meta && typeof meta === 'object' ? meta : {};
    if (Number(m.pageChars) > 0) return true;
    if (messages.some((x) => x && x.page === true)) return true;
    // أي رسالة نظام زيادة عن الأولى بتتعامل كإنها محتوى صفحة (احتياط)
    return messages.filter((x) => x && x.role === 'system').length > 1;
  }

  // نافذة موافقة من النظام لإرسال واحد. "المرة دي بس" بتسمح بالإرسال ده بس ومبتتخزنش في أي مكان.
  // بترجّع true لو المستخدم وافق على الإرسال ده.
  async function ensureConsent(id, cfg, messages, meta) {
    const page = includesPage(messages, meta);
    const store = loadConsent();
    const chatKey = consentKey('chat', id, cfg);
    const pageKey = consentKey('page', id, cfg);
    if (page ? store[pageKey] : (store[chatKey] || store[pageKey])) return true;
    const win = getWindow && getWindow();
    if (!win) return false;
    const m = meta && typeof meta === 'object' ? meta : {};
    let chars = 0;
    for (const x of messages) chars += String((x && x.content) || '').length;
    const label = LABELS[id] || id;
    const lines = [];
    lines.push('الجهة اللي هتستلم: ' + label + ' (' + hostOf(cfg.baseUrl) + ')');
    lines.push('');
    lines.push('البيانات اللي هتتبعت:');
    lines.push('• سؤالك');
    if (page) {
      lines.push('• محتوى الصفحة المفتوحة: العنوان واللينك (' + cleanStr(m.pageUrl, 110) + ') ونص بطول ' + Number(m.pageChars || 0) + ' حرف');
    }
    if (m.historyCount > 1) lines.push('• آخر ' + Number(m.historyCount) + ' رسايل من المحادثة');
    lines.push('• الإجمالي: حوالي ' + chars + ' حرف في ' + messages.length + ' رسالة');
    lines.push('');
    lines.push('مفيش حاجة اتبعتت لحد دلوقتي. لو رفضت مش هيتبعت أي حاجة لأي خدمة.');
    const res = await dialog.showMessageBox(win, {
      type: 'question',
      title: page ? 'فذلكة: إرسال محتوى الصفحة لخدمة أونلاين؟' : 'فذلكة: إرسال لخدمة أونلاين؟',
      message: (page ? 'هتبعت محتوى الصفحة المفتوحة لخدمة أونلاين: ' : 'هتبعت محتوى لخدمة أونلاين: ') + label,
      detail: lines.join('\n'),
      buttons: [
        'إرسال المرة دي بس',
        page ? 'إرسال، وافتكر موافقتي على محتوى الصفحات لـ ' + label : 'إرسال، وافتكر موافقتي على المحادثة لـ ' + label,
        'إلغاء'
      ],
      defaultId: 2,
      cancelId: 2,
      noLink: true
    });
    if (res.response === 0) return true;
    if (res.response === 1) {
      store[page ? pageKey : chatKey] = true;
      saveConsent();
      return true;
    }
    return false;
  }

  // نداء واحد لخدمة متوافقة مع OpenAI
  async function callOpenAI(cfg, messages, temperature) {
    const { baseUrl, apiKey, model } = cfg || {};
    if (!baseUrl) return { ok: false, code: 'no-base-url' };
    if (!model) return { ok: false, code: 'no-model' };
    if (!Array.isArray(messages) || messages.length === 0) return { ok: false, code: 'no-messages' };
    let endpoint;
    try {
      endpoint = new URL(String(baseUrl));
      if (endpoint.protocol !== 'https:' && endpoint.protocol !== 'http:') return { ok: false, code: 'bad-base-url' };
    } catch (err) {
      return { ok: false, code: 'bad-base-url' };
    }
    // بنبعت role/content بس (من غير أي علامات داخلية)
    messages = messages.map((x) => ({ role: String((x && x.role) || 'user'), content: String((x && x.content) || '') }));
    let messagesJson;
    try { messagesJson = JSON.stringify(messages); } catch (err) { return { ok: false, code: 'no-messages' }; }
    if (messagesJson.length > 200000) return { ok: false, code: 'too-large' };

    const pth = AI_PATHS.has(cfg.path) ? cfg.path : '/chat/completions';
    const url = endpoint.href.replace(/\/+$/, '') + pth;
    const headers = { 'Content-Type': 'application/json' };
    if (apiKey) headers.Authorization = 'Bearer ' + apiKey;
    const timeoutMs = Math.min(Math.max(Number(cfg.timeoutMs) || 120000, 5000), 120000);
    try {
      const res = await doFetch(url, {
        method: 'POST',
        headers,
        body: JSON.stringify({
          model,
          messages,
          temperature: typeof temperature === 'number' ? temperature : 0.4,
          stream: false
        }),
        // مبنتبعش أي تحويل (redirect): ده كان ممكن يودّي المحتوى أو المفتاح لجهة المستخدم موافقش عليها
        redirect: 'manual',
        signal: AbortSignal.timeout(timeoutMs)
      });
      if (res.type === 'opaqueredirect' || (res.status >= 300 && res.status < 400)) {
        return { ok: false, code: 'redirect' };
      }
      const raw = await res.text();
      if (!res.ok) return { ok: false, code: 'http-' + res.status, error: raw.slice(0, 600) };
      let data;
      try { data = JSON.parse(raw); } catch { return { ok: false, code: 'bad-json', error: raw.slice(0, 300) }; }
      const text = (data && data.choices && data.choices[0] && data.choices[0].message && data.choices[0].message.content) || '';
      if (!String(text).trim()) return { ok: false, code: 'empty', error: raw.slice(0, 300) };
      return { ok: true, text: String(text) };
    } catch (err) {
      const timedOut = err && (err.name === 'TimeoutError' || err.name === 'AbortError');
      return { ok: false, code: timedOut ? 'timeout' : 'network', error: String((err && err.message) || err) };
    }
  }

  // بيبني إعداد المحرك من وصف الواجهة (من غير مفاتيح). عناوين الجاهز ثابتة.
  function resolveEngine(raw) {
    const id = cleanStr(raw && raw.id, 24);
    const model = cleanStr(raw && raw.model, 120);
    const keys = loadSecrets();
    if (id === 'cloudflare') {
      const acc = cleanStr(raw.accountId, 40);
      if (!/^[a-f0-9]{32}$/i.test(acc)) return { id, skip: 'not-configured' };
      return { id, baseUrl: 'https://api.cloudflare.com/client/v4/accounts/' + acc + '/ai/v1', model, apiKey: keys.cloudflare || '', timeoutMs: 60000, local: false };
    }
    if (FIXED[id]) {
      const f = FIXED[id];
      return { id, baseUrl: f.baseUrl, path: f.path, model: id === 'pollinations' ? 'openai' : model, apiKey: keys[id] || '', timeoutMs: f.timeoutMs, local: id === 'ollama' };
    }
    if (id === 'custom') {
      const baseUrl = cleanStr(raw.baseUrl, 300);
      let u;
      try { u = new URL(baseUrl); } catch (err) { return { id, skip: 'bad-base-url' }; }
      const local = isLoopbackHost(u.hostname);
      if (u.username || u.password) return { id, skip: 'bad-base-url' };
      if (u.protocol !== 'https:' && !(local && u.protocol === 'http:')) return { id, skip: 'insecure-url' };
      return { id, baseUrl, model, apiKey: keys.custom || '', timeoutMs: 90000, local };
    }
    return { id, skip: 'unknown-engine' };
  }

  async function runChain(payload) {
    const p = payload || {};
    const messages = p.messages;
    const raws = Array.isArray(p.engines) ? p.engines.slice(0, MAX_ENGINES) : [];
    if (raws.length === 0) return { ok: false, code: 'no-engines', attempts: [] };
    const allowFallback = p.allowFallback === true;
    const attempts = [];
    let remoteTried = 0;
    for (const raw of raws) {
      const eng = resolveEngine(raw);
      const id = eng.id;
      if (eng.skip) { attempts.push({ id, code: eng.skip, skipped: true }); continue; }
      if (NEEDS_KEY.has(id) && !eng.apiKey) { attempts.push({ id, code: 'no-key', skipped: true }); continue; }
      if (!eng.local) {
        if (remoteTried > 0 && !allowFallback) {
          // فشلت خدمة أونلاين، والتحويل لخدمة أونلاين تانية مش مفعّل: نقف من غير ما نبعت حاجة.
          return { ok: false, code: 'fallback-blocked', next: id, attempts };
        }
        if (!Array.isArray(messages) || messages.length === 0) return { ok: false, code: 'no-messages', attempts };
        const approved = await ensureConsent(id, eng, messages, p.meta);
        if (!approved) { attempts.push({ id, code: 'declined' }); return { ok: false, code: 'declined', attempts }; }
        remoteTried += 1;
      }
      const res = await callOpenAI(eng, messages, p.temperature);
      if (res.ok) return { ok: true, text: res.text, engine: id, local: !!eng.local, attempts };
      attempts.push({ id, code: res.code });
      if (res.code === 'no-messages' || res.code === 'too-large') break;
    }
    return { ok: false, code: 'all-failed', attempts };
  }

  async function localStatus() {
    try {
      const res = await doFetch('http://localhost:11434/api/tags', { signal: AbortSignal.timeout(1500) });
      return { ok: !!res.ok };
    } catch (err) {
      return { ok: false };
    }
  }

  function keysStatus() {
    const keys = loadSecrets();
    const has = {};
    for (const id of SECRET_IDS) has[id] = !!keys[id];
    return { has, persisted: canEncrypt() };
  }

  function fromUi(event) {
    const win = getWindow && getWindow();
    return !!(win && event && event.sender === win.webContents);
  }

  function register() {
    ipcMain.handle('fazlaka:ai-chain', (event, payload) => (fromUi(event) ? runChain(payload) : { ok: false, code: 'forbidden', attempts: [] }));
    ipcMain.handle('fazlaka:ai-local-status', (event) => (fromUi(event) ? localStatus() : { ok: false }));
    ipcMain.handle('fazlaka:ai-keys-status', (event) => (fromUi(event) ? keysStatus() : { has: {}, persisted: false }));
    ipcMain.handle('fazlaka:ai-keys-set', (event, payload) => {
      if (!fromUi(event)) return { ok: false };
      const p = payload || {};
      const keys = loadSecrets();
      if (p.clearAll === true) {
        for (const id of Object.keys(keys)) delete keys[id];
        persistedConsent = {};
        saveConsent();
      } else {
        const id = String(p.id || '');
        if (!SECRET_IDS.includes(id)) return { ok: false };
        const value = cleanStr(p.value, 600);
        if (value) keys[id] = value; else delete keys[id];
      }
      const stored = saveSecrets();
      return Object.assign({ ok: true, stored }, keysStatus());
    });
  }

  return { register, runChain, resolveEngine, keysStatus, localStatus };
}

module.exports = { createAi, SECRET_IDS, LABELS };
