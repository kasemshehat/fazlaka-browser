'use strict';
// فذلكة — متصفح مصري بالذكاء الاصطناعي (نسخة تجريبية)
// العمليات الأساسية: إنشاء النافذة، طلبات المساعد الذكي، وفتح اللينكات.

const { app, BrowserWindow, ipcMain, shell, session } = require('electron');
const path = require('node:path');
const fs = require('node:fs');
const { createUpdater } = require('./updater');

let mainWindow = null;

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1380,
    height: 880,
    minWidth: 960,
    minHeight: 600,
    backgroundColor: '#08111c',
    show: false,
    icon: path.join(__dirname, 'src', 'logo.png'),
    autoHideMenuBar: true,
    title: 'فذلكة — متصفح مصري بالذكاء الاصطناعي',
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
      webSecurity: true,
      allowRunningInsecureContent: false,
      webviewTag: true,
      spellcheck: false
    }
  });

  if (mainWindow.removeMenu) mainWindow.removeMenu();

  const query = {};
  if (process.env.FAZLAKA_SHOT_STATE) query.state = process.env.FAZLAKA_SHOT_STATE;
  mainWindow.loadFile(path.join(__dirname, 'src', 'index.html'), { query });

  mainWindow.once('ready-to-show', () => mainWindow.show());
  mainWindow.on('closed', () => { mainWindow = null; });

  // أداة تطوير بس: تصوير النافذة وحفظها كصورة (مش جزء من تجربة المستخدم)
  if (process.env.FAZLAKA_SHOT_PATH) {
    mainWindow.webContents.once('did-finish-load', () => {
      setTimeout(async () => {
        try {
          const image = await mainWindow.webContents.capturePage();
          fs.writeFileSync(process.env.FAZLAKA_SHOT_PATH, image.toPNG());
          console.log('screenshot saved:', process.env.FAZLAKA_SHOT_PATH);
        } catch (err) {
          console.error('screenshot failed:', err);
        }
        app.quit();
      }, Number(process.env.FAZLAKA_SHOT_DELAY || 3000));
    });
  }
}

// ---------- سياسة الأمان لصفحات الويب ----------
// مسموح بروتوكول http/https بس. أي حاجة تانية (file:, javascript:, data: ...) ممنوعة.
function isHttpUrl(url) {
  return typeof url === 'string' && /^https?:\/\//i.test(url);
}

// الصلاحيات: الكل ممنوع افتراضياً. ملء الشاشة مسموح عشان الفيديوهات.
// الكاميرا والمايك والموقع والإشعارات والحافظة: مرفوضة دايماً.
const ALLOWED_PERMISSIONS = new Set(['fullscreen']);

function denySensitivePermissions(ses) {
  const policy = (permission) => ALLOWED_PERMISSIONS.has(permission);
  ses.setPermissionRequestHandler((_wc, permission, callback) => callback(policy(permission)));
  if (ses.setPermissionCheckHandler) {
    ses.setPermissionCheckHandler((_wc, permission) => policy(permission));
  }
}

// صفحات الويب جوه التبويبات: اللينكات اللي بتفتح نافذة جديدة تفتح في تاب جديد
app.on('web-contents-created', (_event, contents) => {
  if (contents.getType() !== 'webview') return;

  contents.on('destroyed', () => { adCounts.delete(contents.id); });

  contents.setWindowOpenHandler(({ url }) => {
    if (isHttpUrl(url) && mainWindow && !mainWindow.isDestroyed()) {
      mainWindow.webContents.send('fazlaka:open-in-new-tab', url);
    }
    return { action: 'deny' };
  });

  // منع التنقل لأي بروتوكول غير http/https (بيمنع file: وjavascript: وdata:)
  contents.on('will-navigate', (event) => {
    if (!isHttpUrl(event.url)) event.preventDefault();
  });

  denySensitivePermissions(contents.session);
});

// أخطاء الشهادات: السلوك الافتراضي في Electron هو الرفض، وبنأكده هنا صراحةً.
// الصفحة اللي شهادتها مش سليمة مش بتتفتح خالص (مفيش تجاوز صامت).
app.on('certificate-error', (event, _wc, _url, _error, _cert, callback) => {
  event.preventDefault();
  callback(false);
});

// ---------- المساعد الذكي ----------
// الطلب بيتم من هنا (مش من صفحة الواجهة) عشان مفيش مشاكل CORS
// والمفتاح يفضل جوه التطبيق. أي خدمة متوافقة مع OpenAI بتشتغل:
// Ollama / LM Studio / Groq / OpenRouter / OpenAI ...
// مسارات مسموحة بس (Pollinations بيستخدم /openai، والباقي /chat/completions)
const AI_PATHS = new Set(['/chat/completions', '/openai']);

// نداء واحد لخدمة متوافقة مع OpenAI. بيرجّع { ok, text } أو { ok:false, code, error }
async function callOpenAI(cfg, messages, temperature) {
  const { baseUrl, apiKey, model } = cfg || {};
  if (!baseUrl) return { ok: false, code: 'no-base-url' };
  if (!model) return { ok: false, code: 'no-model' };
  if (!Array.isArray(messages) || messages.length === 0) {
    return { ok: false, code: 'no-messages' };
  }

  // عنوان الخدمة لازم يكون http/https بس (منع بروتوكولات زي file:)
  let endpoint;
  try {
    endpoint = new URL(String(baseUrl));
    if (endpoint.protocol !== 'https:' && endpoint.protocol !== 'http:') {
      return { ok: false, code: 'bad-base-url' };
    }
  } catch (err) {
    return { ok: false, code: 'bad-base-url' };
  }

  // حد أقصى لحجم الطلب (200KB) عشان مفيش صفحة تبعت بيانات ضخمة بالغلط
  let messagesJson;
  try {
    messagesJson = JSON.stringify(messages);
  } catch (err) {
    return { ok: false, code: 'no-messages' };
  }
  if (messagesJson.length > 200000) return { ok: false, code: 'too-large' };

  const path = AI_PATHS.has(cfg.path) ? cfg.path : '/chat/completions';
  const url = endpoint.href.replace(/\/+$/, '') + path;
  const headers = { 'Content-Type': 'application/json' };
  if (apiKey) headers.Authorization = 'Bearer ' + apiKey;
  const timeoutMs = Math.min(Math.max(Number(cfg.timeoutMs) || 120000, 5000), 120000);

  try {
    const res = await fetch(url, {
      method: 'POST',
      headers,
      body: JSON.stringify({
        model,
        messages,
        temperature: typeof temperature === 'number' ? temperature : 0.4,
        stream: false
      }),
      signal: AbortSignal.timeout(timeoutMs)
    });
    const raw = await res.text();
    if (!res.ok) {
      return { ok: false, code: 'http-' + res.status, error: raw.slice(0, 600) };
    }
    let data;
    try {
      data = JSON.parse(raw);
    } catch {
      return { ok: false, code: 'bad-json', error: raw.slice(0, 300) };
    }
    const text = (data && data.choices && data.choices[0] && data.choices[0].message && data.choices[0].message.content) || '';
    if (!String(text).trim()) return { ok: false, code: 'empty', error: raw.slice(0, 300) };
    return { ok: true, text: String(text) };
  } catch (err) {
    const timedOut = err && (err.name === 'TimeoutError' || err.name === 'AbortError');
    return { ok: false, code: timedOut ? 'timeout' : 'network', error: String((err && err.message) || err) };
  }
}

// نداء محرك واحد (نفس السلوك القديم)
ipcMain.handle('fazlaka:ai-chat', async (_event, payload) => {
  const p = payload || {};
  return callOpenAI(p, p.messages, p.temperature);
});

// سلسلة محركات: بيجرب بالترتيب، وأول محرك يرد بنجاح هو اللي يتعرض.
// أي فشل (مش شغال، حد استخدام، مفتاح مرفوض، رد فاضي، مهلة) بيوديه للمحرك اللي بعده.
ipcMain.handle('fazlaka:ai-chain', async (_event, payload) => {
  const p = payload || {};
  const engines = Array.isArray(p.engines) ? p.engines.slice(0, 6) : [];
  if (engines.length === 0) return { ok: false, code: 'no-engines', attempts: [] };
  const attempts = [];
  for (const eng of engines) {
    const id = String((eng && eng.id) || '').slice(0, 24);
    const res = await callOpenAI(eng, p.messages, p.temperature);
    if (res.ok) return { ok: true, text: res.text, engine: id, attempts };
    attempts.push({ id, code: res.code });
    if (res.code === 'no-messages' || res.code === 'too-large') break;
  }
  return { ok: false, code: 'all-failed', attempts };
});

// ---------- حجب الإعلانات والتتبع ----------
// قائمة دومينات مبدئية (مش محرك EasyList كامل). سهلة التوسيع: زوّد دومين هنا.
const AD_HOSTS = [
  'doubleclick.net', 'googlesyndication.com', 'googleadservices.com', 'adservice.google.com',
  'google-analytics.com', 'googletagservices.com', 'adnxs.com', 'rubiconproject.com',
  'pubmatic.com', 'openx.net', 'casalemedia.com', 'criteo.com', 'criteo.net', 'taboola.com',
  'outbrain.com', 'scorecardresearch.com', 'quantserve.com', 'amazon-adsystem.com',
  'adsrvr.org', 'smartadserver.com', '3lift.com', 'moatads.com', 'adsafeprotected.com',
  'doubleverify.com', 'teads.tv', 'bidswitch.net', 'adroll.com', 'mgid.com', 'revcontent.com',
  'propellerads.com', 'popads.net', 'exoclick.com', 'juicyads.com', 'trafficjunky.net',
  'zedo.com', 'yieldmo.com', 'sharethrough.com', 'spotxchange.com', 'im-apps.net', 'hotjar.com'
];

let adBlockEnabled = true;
const adCounts = new Map();

function isAdHost(host) {
  for (const bad of AD_HOSTS) {
    if (host === bad || host.endsWith('.' + bad)) return true;
  }
  return false;
}

function setupWebSecurity() {
  const ses = session.fromPartition('persist:fazlaka');
  denySensitivePermissions(ses);
  ses.webRequest.onBeforeRequest({ urls: ['*://*/*'] }, (details, callback) => {
    // ترقية الصفحات من HTTP لـ HTTPS تلقائياً (زي وضع HTTPS-First في كروم).
    // localhost والشبكة المحلية مستثناة عشان التطوير وخدمات زي Ollama.
    if (details.resourceType === 'mainFrame' && details.url.startsWith('http://')) {
      let u;
      try {
        u = new URL(details.url);
      } catch (err) {
        return callback({ cancel: true });
      }
      const h = u.hostname.toLowerCase();
      const local = h === 'localhost' || h === '127.0.0.1' || h === '::1' ||
        h.endsWith('.local') || /^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)/.test(h);
      if (!local) {
        return callback({ redirectURL: 'https://' + u.host + u.pathname + u.search + u.hash });
      }
      return callback({ cancel: false });
    }
    if (!adBlockEnabled) return callback({ cancel: false });
    let host = '';
    try {
      host = new URL(details.url).hostname.toLowerCase();
    } catch (err) {
      return callback({ cancel: false });
    }
    if (!isAdHost(host)) return callback({ cancel: false });
    const id = details.webContentsId;
    if (typeof id === 'number' && id > 0) adCounts.set(id, (adCounts.get(id) || 0) + 1);
    callback({ cancel: true });
  });
}

ipcMain.handle('fazlaka:adblock', async (_event, payload) => {
  const { action, webContentsId } = payload || {};
  if (action === 'toggle') adBlockEnabled = !adBlockEnabled;
  const count = typeof webContentsId === 'number' ? (adCounts.get(webContentsId) || 0) : 0;
  return { enabled: adBlockEnabled, count };
});

// ---------- مواقيت الصلاة (Aladhan: مجاني ومن غير مفتاح) ----------
ipcMain.handle('fazlaka:prayer-times', async (_event, payload) => {
  const city = (payload && payload.city) || 'Cairo';
  const country = (payload && payload.country) || 'Egypt';
  const url = 'https://api.aladhan.com/v1/timingsByCity?city=' + encodeURIComponent(city) +
    '&country=' + encodeURIComponent(country) + '&method=5';
  try {
    const res = await fetch(url, { signal: AbortSignal.timeout(20000) });
    if (!res.ok) return { ok: false, code: 'http-' + res.status };
    const data = await res.json();
    const t = data && data.data && data.data.timings;
    if (!t) return { ok: false, code: 'no-timings' };
    const cut = (v) => String(v || '').slice(0, 5);
    const hijri = (data.data.date && data.data.date.hijri) || null;
    return {
      ok: true,
      city,
      timings: {
        fajr: cut(t.Fajr),
        sunrise: cut(t.Sunrise),
        dhuhr: cut(t.Dhuhr),
        asr: cut(t.Asr),
        maghrib: cut(t.Maghrib),
        isha: cut(t.Isha)
      },
      hijri: hijri ? (hijri.day + ' ' + ((hijri.month && hijri.month.ar) || '') + ' ' + hijri.year + ' هـ') : ''
    };
  } catch (err) {
    return { ok: false, code: 'network', error: String((err && err.message) || err) };
  }
});

ipcMain.handle('fazlaka:open-external', async (_event, url) => {
  if (typeof url !== 'string' || !/^https?:\/\//i.test(url)) return { ok: false };
  await shell.openExternal(url);
  return { ok: true };
});

// ---------- التحديث التلقائي ----------
// الإعدادات في update-config.json. لو فاضية، التحديث بيفضل مقفول وما بيتصل بأي حاجة.
let updater = null;
let updateState = { status: 'idle' };
let updateTimer = null;

function setupUpdater() {
  let config = {};
  try {
    config = JSON.parse(fs.readFileSync(path.join(__dirname, 'update-config.json'), 'utf8'));
  } catch (err) { /* مفيش إعدادات */ }
  const current = require('./package.json').version;
  // لو التطبيق متقفل جوه حزمة للقراءة بس (asar) ما نقدرش نكتب فيه: نخبر المستخدم بس
  const canWrite = !__dirname.includes('.asar');
  updater = createUpdater({ appDir: __dirname, currentVersion: current, config, canWrite });
  updateState = { status: updater.enabled ? 'idle' : 'disabled', current };
  const hours = Math.max(1, Number(config.checkEveryHours) || 6);
  if (updater.enabled && !process.env.FAZLAKA_SHOT_PATH) {
    setTimeout(() => runUpdateCheck(false), 15000);
    updateTimer = setInterval(() => runUpdateCheck(false), hours * 3600 * 1000);
  }
}

function pushUpdateState(state) {
  updateState = Object.assign({ current: updateState.current }, state);
  if (mainWindow && !mainWindow.isDestroyed()) {
    mainWindow.webContents.send('fazlaka:update-state', updateState);
  }
  return updateState;
}

async function runUpdateCheck(manual) {
  if (!updater || !updater.enabled) return pushUpdateState({ status: 'disabled' });
  // ما نقاطعش تنزيل شغال أو تحديث جاهز
  if (updateState.status === 'installing' || updateState.status === 'ready') return updateState;
  if (manual) pushUpdateState({ status: 'checking' });
  const res = await updater.check();
  // فحص تلقائي: لو فشل نسكت (من غير إزعاج). الفحص اليدوي بيعرض النتيجة.
  if (!manual && res.status !== 'available') {
    return pushUpdateState(res.status === 'error' ? { status: 'idle' } : { status: 'idle', upToDate: res.status === 'up-to-date' });
  }
  return pushUpdateState(res);
}

ipcMain.handle('fazlaka:update-state', async () => updateState);
ipcMain.handle('fazlaka:update-check', async () => runUpdateCheck(true));
ipcMain.handle('fazlaka:update-install', async () => {
  if (!updater || updateState.status !== 'available' || !updateState.canInstall) return updateState;
  pushUpdateState({ status: 'installing', version: updateState.version });
  const res = await updater.install();
  return pushUpdateState(res);
});
ipcMain.handle('fazlaka:update-restart', async () => {
  if (updateState.status !== 'ready') return { ok: false };
  app.relaunch();
  app.quit();
  return { ok: true };
});
ipcMain.handle('fazlaka:update-open-page', async () => {
  const url = updateState.pageUrl;
  if (typeof url === 'string' && /^https:\/\//i.test(url)) await shell.openExternal(url);
  return { ok: true };
});

app.whenReady().then(() => {
  setupWebSecurity();
  setupUpdater();
  createWindow();
});

app.on('window-all-closed', () => app.quit());
app.on('activate', () => {
  if (BrowserWindow.getAllWindows().length === 0) createWindow();
});
