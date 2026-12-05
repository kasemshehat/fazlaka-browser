'use strict';
// فذلكة — منطق الواجهة: التبويبات، شريط العنوان، الصفحة الرئيسية، ولوحة المساعد.

const $ = (s) => document.querySelector(s);
const api = window.fazlaka || {};

const stageEl = $('#stage');
const pagesEl = $('#pages');
const tabsEl = $('#tabs');
const omniEl = $('#omni');
const loadbar = $('#loadbar');
const toastEl = $('#toast');
const aiLogEl = $('#ai-log');
const aiInputEl = $('#ai-input');

/* ================= الإعدادات ================= */

const PRESETS = {
  groq: { baseUrl: 'https://api.groq.com/openai/v1', model: 'llama-3.3-70b-versatile' },
  gemini: { baseUrl: 'https://generativelanguage.googleapis.com/v1beta/openai', model: 'gemini-2.5-flash' },
  openrouter: { baseUrl: 'https://openrouter.ai/api/v1', model: '' },
  custom: { baseUrl: '', model: '' }
};
const STORE_KEY = 'fazlaka.settings.v3';
const OLD_STORE_KEYS = ['fazlaka.settings.v2', 'fazlaka.settings.v1'];

// المحركات: الترتيب الافتراضي. المحلي بس هو المفعّل من الأول، وأي خدمة أونلاين لازم المستخدم يفعّلها بنفسه.
const ENGINE_LABELS = {
  ollama: 'Ollama (على جهازك)',
  pollinations: 'Pollinations (أونلاين)',
  cloudflare: 'Cloudflare (أونلاين)',
  groq: 'Groq (أونلاين)',
  openrouter: 'OpenRouter (أونلاين)',
  github: 'GitHub Models (أونلاين)',
  custom: 'خدمة تانية بمفتاحك'
};
const DEFAULT_ORDER = ['ollama', 'pollinations', 'cloudflare', 'groq', 'openrouter', 'github', 'custom'];
const KEY_IDS = ['cloudflare', 'groq', 'openrouter', 'github', 'custom'];

// موديلات افتراضية للخدمات الجاهزة. العناوين نفسها ثابتة في main (ai.js) عشان المفتاح مايتبعتش لعنوان غلط.
const KEYED = {
  groq: { model: 'llama-3.3-70b-versatile' },
  openrouter: { model: 'openrouter/free' },
  github: { model: 'openai/gpt-4o-mini' }
};
const CF_DEFAULT_MODEL = '@cf/google/gemma-4-26b-a4b-it';

function defaultSettings() {
  return {
    mode: 'auto',
    order: DEFAULT_ORDER.slice(),
    enabled: { ollama: true, pollinations: false, cloudflare: false, groq: false, openrouter: false, github: false, custom: false },
    allowFallback: false,
    ollama: { model: 'qwen2.5:3b' },
    groq: { model: KEYED.groq.model },
    openrouter: { model: KEYED.openrouter.model },
    github: { model: KEYED.github.model },
    cloudflare: { accountId: '', model: CF_DEFAULT_MODEL },
    custom: { preset: 'custom', baseUrl: '', model: '' }
  };
}

function str(v, d) { return typeof v === 'string' ? v : d; }

function normalizeSettings(raw) {
  const d = defaultSettings();
  const s = raw && typeof raw === 'object' ? raw : {};
  const order = Array.isArray(s.order) ? s.order.filter((id, i, arr) => DEFAULT_ORDER.includes(id) && arr.indexOf(id) === i) : [];
  for (const id of DEFAULT_ORDER) if (!order.includes(id)) order.push(id);
  const en = s.enabled && typeof s.enabled === 'object' ? s.enabled : {};
  const enabled = {};
  for (const id of DEFAULT_ORDER) enabled[id] = en[id] === undefined ? d.enabled[id] : !!en[id];
  const o = s.ollama || {};
  const c = s.cloudflare || {};
  const u = s.custom || {};
  return {
    mode: s.mode === 'auto' || DEFAULT_ORDER.includes(s.mode) ? s.mode : 'auto',
    order,
    enabled,
    allowFallback: s.allowFallback === true,
    ollama: { model: str(o.model, d.ollama.model) || d.ollama.model },
    groq: { model: str((s.groq || {}).model, d.groq.model) || d.groq.model },
    openrouter: { model: str((s.openrouter || {}).model, d.openrouter.model) || d.openrouter.model },
    github: { model: str((s.github || {}).model, d.github.model) || d.github.model },
    cloudflare: { accountId: str(c.accountId, ''), model: str(c.model, CF_DEFAULT_MODEL) || CF_DEFAULT_MODEL },
    custom: {
      preset: PRESETS[u.preset] ? u.preset : 'custom',
      baseUrl: str(u.baseUrl, ''),
      model: str(u.model, '')
    }
  };
}

// مفاتيح قديمة كانت متخزنة في الواجهة (نسخة 0.2.x): بتتنقل لـ main (مشفّرة) وبتتمسح من هنا.
const legacyKeys = {};

function collectLegacyKeys(obj) {
  const take = (id, v) => { if (typeof v === 'string' && v.trim()) legacyKeys[id] = v.trim(); };
  if (!obj || typeof obj !== 'object') return;
  take('cloudflare', (obj.cloudflare || {}).token);
  for (const id of ['groq', 'openrouter', 'github']) take(id, (obj[id] || {}).apiKey);
  take('custom', (obj.custom || {}).apiKey);
}

function loadSettings() {
  try {
    const raw = localStorage.getItem(STORE_KEY);
    if (raw) return normalizeSettings(JSON.parse(raw));
    // ترحيل من النسخ القديمة: الأسماء والموديلات بتتنقل، والمفاتيح لـ main، وكل الخدمات الأونلاين بترجع مقفولة
    const v2 = localStorage.getItem(OLD_STORE_KEYS[0]);
    const v1 = localStorage.getItem(OLD_STORE_KEYS[1]);
    if (v2) {
      const old = JSON.parse(v2) || {};
      collectLegacyKeys(old);
      const next = defaultSettings();
      next.mode = old.mode;
      next.order = old.order;
      for (const id of ['ollama', 'groq', 'openrouter', 'github']) next[id].model = str((old[id] || {}).model, next[id].model) || next[id].model;
      next.cloudflare.accountId = str((old.cloudflare || {}).accountId, '');
      next.cloudflare.model = str((old.cloudflare || {}).model, CF_DEFAULT_MODEL) || CF_DEFAULT_MODEL;
      next.custom = { preset: (old.custom || {}).preset, baseUrl: (old.custom || {}).baseUrl, model: (old.custom || {}).model };
      return normalizeSettings(next);
    }
    if (v1) {
      const old = JSON.parse(v1) || {};
      const next = defaultSettings();
      if ((old.preset === 'ollama' || !old.preset) && typeof old.model === 'string' && old.model) next.ollama.model = old.model;
      if (old.preset === 'groq') { next.groq.model = str(old.model, '') || KEYED.groq.model; collectLegacyKeys({ groq: { apiKey: old.apiKey } }); }
      else if (old.preset && old.preset !== 'ollama') {
        next.custom = { preset: old.preset, baseUrl: str(old.baseUrl, ''), model: str(old.model, '') };
        collectLegacyKeys({ custom: { apiKey: old.apiKey } });
      }
      return normalizeSettings(next);
    }
  } catch (err) { /* ignore */ }
  return defaultSettings();
}

function saveSettings() {
  try { localStorage.setItem(STORE_KEY, JSON.stringify(settings)); } catch (err) { /* ignore */ }
}

let settings = loadSettings();

// حالة المفاتيح عند main (موجود ولا لأ، من غير ما نشوف المفتاح نفسه)
let keyState = { has: {}, persisted: true, consent: [] };

async function refreshKeyState() {
  if (!api.aiKeysStatus) return keyState;
  try { keyState = await api.aiKeysStatus(); } catch (err) { /* ignore */ }
  return keyState;
}

async function migrateLegacyKeys() {
  const ids = Object.keys(legacyKeys);
  if (ids.length && api.aiKeysSet) {
    for (const id of ids) {
      try { await api.aiKeysSet({ id, value: legacyKeys[id] }); } catch (err) { /* ignore */ }
      delete legacyKeys[id];
    }
  }
  // بعد الترحيل (أو لو مفيش مفاتيح): امسح أي نسخة قديمة فيها مفاتيح من الواجهة
  try {
    if (localStorage.getItem(STORE_KEY) === null) saveSettings();
    for (const k of OLD_STORE_KEYS) localStorage.removeItem(k);
  } catch (err) { /* ignore */ }
}

/* ================= إشعار ================= */

let toastTimer = null;
function toast(text) {
  toastEl.textContent = text;
  toastEl.classList.add('show');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastEl.classList.remove('show'), 3200);
}

/* ================= التبويبات ================= */

const tabs = [];
let activeTab = null;
let tabSeq = 0;

function newTab(url) {
  const tab = { id: ++tabSeq, url: 'newtab', title: 'تبويب جديد', webview: null };
  const wv = document.createElement('webview');
  wv.className = 'page';
  wv.setAttribute('allowpopups', '');
  wv.setAttribute('partition', 'persist:fazlaka');
  pagesEl.appendChild(wv);
  tab.webview = wv;
  bindTab(tab);
  tabs.push(tab);
  activate(tab);
  if (url && url !== 'newtab') navigate(tab, url);
  renderTabs();
  return tab;
}

function bindTab(tab) {
  const wv = tab.webview;

  wv.addEventListener('did-start-loading', () => {
    if (tab === activeTab) setLoading(true);
  });

  wv.addEventListener('did-stop-loading', () => {
    if (tab === activeTab) { setLoading(false); updateNav(); refreshAdBlock(); }
  });

  wv.addEventListener('page-title-updated', (event) => {
    tab.title = (event && event.title) ? event.title : tab.title;
    renderTabs();
  });

  wv.addEventListener('did-navigate', (event) => {
    tab.url = (event && event.url) || tab.url;
    if (tab === activeTab) { syncOmni(); refreshViews(); }
    renderTabs();
    updateNav();
    // تحذير من الصفحات غير المشفّرة (localhost والشبكة المحلية مستثناة)
    if (/^http:\/\//i.test(tab.url) && !/^http:\/\/(localhost|127\.0\.0\.1|\[?::1\]?|10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)/i.test(tab.url)) {
      toast('تحذير: الصفحة دي مش مشفّرة (HTTP). متحطش فيها بيانات حساسة.');
    }
  });

  wv.addEventListener('did-navigate-in-page', (event) => {
    tab.url = (event && event.url) || tab.url;
    if (tab === activeTab) syncOmni();
  });

  wv.addEventListener('did-fail-load', (event) => {
    if (!event || event.errorCode === -3) return; // -3 = المستخدم وقف التحميل
    if (tab === activeTab) {
      setLoading(false);
      toast('الصفحة مش راجعة. اتأكد من الإنترنت أو من عنوان الموقع.');
    }
  });
}

function activate(tab) {
  activeTab = tab;
  refreshViews();
  syncOmni();
  renderTabs();
  updateNav();
  refreshAdBlock();
}

function closeTab(tab) {
  const index = tabs.indexOf(tab);
  if (index === -1) return;
  tabs.splice(index, 1);
  if (tab.webview && tab.webview.parentNode) tab.webview.parentNode.removeChild(tab.webview);
  if (tab === activeTab) {
    const next = tabs[Math.min(index, tabs.length - 1)];
    if (next) activate(next);
    else newTab();
  }
  renderTabs();
}

function refreshViews() {
  const onSite = !!(activeTab && activeTab.url !== 'newtab');
  for (const t of tabs) {
    const visible = onSite && t === activeTab;
    t.webview.classList.toggle('hidden', !visible);
  }
  document.body.dataset.view = onSite ? 'site' : 'newtab';
}

function syncOmni() {
  let value = '';
  if (activeTab && activeTab.url !== 'newtab') {
    value = activeTab.url;
    try { value = decodeURI(value); } catch (err) { /* سيب العنوان زي ما هو */ }
  }
  omniEl.value = value;
}

function renderTabs() {
  tabsEl.textContent = '';
  for (const tab of tabs) {
    const el = document.createElement('div');
    el.className = 'tab' + (tab === activeTab ? ' active' : '');
    el.dataset.id = String(tab.id);
    el.title = tab.title;

    const title = document.createElement('span');
    title.className = 't-title';
    title.textContent = tab.title || 'تبويب جديد';

    const close = document.createElement('button');
    close.className = 't-close';
    close.dataset.close = String(tab.id);
    close.textContent = '×';
    close.title = 'اقفل التبويب';
    close.setAttribute('aria-label', 'اقفل التبويب');

    el.appendChild(title);
    el.appendChild(close);
    tabsEl.appendChild(el);
  }
}

tabsEl.addEventListener('click', (event) => {
  const closeId = event.target.closest('[data-close]');
  if (closeId) {
    const tab = tabs.find((t) => String(t.id) === closeId.dataset.close);
    if (tab) closeTab(tab);
    return;
  }
  const tabEl = event.target.closest('.tab');
  if (tabEl) {
    const tab = tabs.find((t) => String(t.id) === tabEl.dataset.id);
    if (tab) activate(tab);
  }
});

function navigate(tab, url) {
  if (!tab || !url) return;
  tab.url = url;
  try {
    tab.webview.src = url;
  } catch (err) {
    toast('مش قادر أفتح العنوان ده.');
  }
  if (tab === activeTab) { refreshViews(); syncOmni(); }
}

function updateNav() {
  const wv = activeTab && activeTab.webview;
  let canBack = false;
  let canForward = false;
  try {
    canBack = !!(wv && wv.canGoBack && wv.canGoBack());
    canForward = !!(wv && wv.canGoForward && wv.canGoForward());
  } catch (err) { /* التبويب لسه بيحمّل */ }
  $('#back').disabled = !canBack;
  $('#forward').disabled = !canForward;
}

function setLoading(on) {
  loadbar.classList.toggle('on', on);
  if (!on) {
    loadbar.classList.remove('on');
    loadbar.classList.add('done');
    setTimeout(() => loadbar.classList.remove('done'), 320);
  }
}

/* ================= شريط العنوان ================= */

function normalizeInput(value) {
  const v = String(value || '').trim();
  if (!v) return null;
  if (/^https?:\/\//i.test(v)) return v;
  // أي بروتوكول تاني صراحةً (file: javascript: data: ...) ممنوع لأسباب أمنية
  if (/^[a-z][a-z0-9+.-]*:/i.test(v)) return false;
  if (/^localhost(:\d+)?(\/.*)?$/i.test(v)) return 'http://' + v;
  if (/^[\w-]+(\.[\w-]+)+(:\d+)?(\/\S*)?$/.test(v) && !v.includes(' ')) return 'https://' + v;
  return 'https://www.google.com/search?q=' + encodeURIComponent(v);
}

function go(value) {
  const url = normalizeInput(value);
  if (!url) {
    if (url === false) toast('العنوان ده مش مسموح بيه. التصفح بـ http و https بس.');
    return;
  }
  if (!activeTab) newTab();
  navigate(activeTab, url);
}

omniEl.addEventListener('keydown', (event) => {
  if (event.key === 'Enter') {
    event.preventDefault();
    go(omniEl.value);
    omniEl.blur();
  }
  if (event.key === 'Escape') {
    syncOmni();
    omniEl.blur();
  }
});

$('#back').addEventListener('click', () => {
  try { if (activeTab && activeTab.webview.canGoBack()) activeTab.webview.goBack(); } catch (err) { /* */ }
});
$('#forward').addEventListener('click', () => {
  try { if (activeTab && activeTab.webview.canGoForward()) activeTab.webview.goForward(); } catch (err) { /* */ }
});
$('#reload').addEventListener('click', () => {
  if (!activeTab) return;
  if (activeTab.url === 'newtab') { location.reload(); return; }
  try { activeTab.webview.reload(); } catch (err) { /* */ }
});
$('#newtab-btn').addEventListener('click', () => newTab());

/* ================= الصفحة الرئيسية ================= */

const SHORTCUTS = [
  { label: 'يوتيوب', icon: 'icons/youtube.svg', url: 'https://www.youtube.com' },
  { label: 'إنستجرام', icon: 'icons/instagram.svg', url: 'https://www.instagram.com' },
  { label: 'فيسبوك', icon: 'icons/facebook.svg', url: 'https://www.facebook.com' },
  { label: 'واتساب', icon: 'icons/whatsapp.svg', url: 'https://web.whatsapp.com' },
  { label: 'ويكيبيديا', icon: 'icons/wikipedia.svg', url: 'https://ar.wikipedia.org' },
  { label: 'إكس', icon: 'icons/x.svg', url: 'https://x.com' }
];

function renderShortcuts() {
  const host = $('#shortcuts');
  host.textContent = '';
  for (const item of SHORTCUTS) {
    const btn = document.createElement('button');
    btn.className = 'shortcut';
    btn.type = 'button';
    btn.title = item.url;

    const badge = document.createElement('img');
    badge.className = 'sc-badge';
    badge.src = item.icon;
    badge.setAttribute('aria-hidden', 'true');
    badge.draggable = false;

    const label = document.createElement('span');
    label.className = 'sc-label';
    label.textContent = item.label;

    btn.appendChild(badge);
    btn.appendChild(label);
    btn.addEventListener('click', () => go(item.url));
    host.appendChild(btn);
  }
}

$('#nt-search').addEventListener('submit', (event) => {
  event.preventDefault();
  go($('#nt-input').value);
});

for (const chip of document.querySelectorAll('.nt-chips .chip')) {
  chip.addEventListener('click', () => go(chip.dataset.search || chip.textContent));
}

function tickClock() {
  const now = new Date();
  const hour = now.getHours();
  $('#nt-greet').textContent = hour < 12 ? 'صباح الخير' : 'مساء الخير';
  try {
    $('#nt-date').textContent = now.toLocaleDateString('ar-EG', {
      weekday: 'long', day: 'numeric', month: 'long', year: 'numeric'
    });
    $('#nt-clock').textContent = now.toLocaleTimeString('ar-EG', { hour: '2-digit', minute: '2-digit' });
  } catch (err) {
    $('#nt-date').textContent = now.toDateString();
    $('#nt-clock').textContent = now.toTimeString().slice(0, 5);
  }
}

/* ================= المساعد الذكي ================= */

const SYSTEM_PROMPT = 'انت "المساعد" جوه متصفح مصري اسمه فذلكة. بتتكلم عربي مصري بسيط ومحترم. ' +
  'ردودك مختصرة ومرتبة، وبتستخدم نقاط لو الكلام طويل. لو اتبعتلك محتوى صفحة، اعتمد عليه في الإجابة ' +
  'وقول بصراحة لو حاجة مش موجودة فيه. متخترعش معلومات.';

const history = [];
let busy = false;

function setStatus(state, via) {
  const dot = $('#ai-dot');
  const label = $('#ai-status');
  dot.className = 'dot' + (state === 'ok' ? ' ok' : state === 'bad' ? ' bad' : '');
  label.textContent = state === 'ok' ? ('متوصل' + (via ? ' · ' + via : '')) : state === 'bad' ? 'مش راد' : 'لسه مش متوصل';
}

function emptyStateHtml() {
  return '<div class="empty">' +
    '<h3>المساعد جاهز</h3>' +
    '<p>الأساس هو <b>Ollama</b> على جهازك: كل حاجة بتتحلل عندك ومفيش حاجة بتسيب الجهاز. نزّله من ollama.com وشغّل <code>ollama run qwen2.5:3b</code>.</p>' +
    '<p>لو عايز خدمة أونلاين (Pollinations من غير مفتاح، أو Groq وOpenRouter وGitHub Models وCloudflare بمفتاحك)، فعّلها من ⚙️. وقبل أي إرسال أونلاين هتظهرلك نافذة بتقولك مين هيستلم وإيه اللي هيتبعت، ومفيش حاجة بتتبعت من غير موافقتك.</p>' +
    '<p class="hint">السطر اللي فوق خانة الكتابة بيقولك الرسالة هتروح فين قبل ما تبعت. وكل رد بيبان تحته مين جاوب.</p>' +
    '</div>';
}

function renderLog() {
  aiLogEl.textContent = '';
  if (history.length === 0) {
    const box = document.createElement('div');
    box.innerHTML = emptyStateHtml();
    aiLogEl.appendChild(box);
    return;
  }
  for (const item of history) {
    const el = document.createElement('div');
    el.className = 'msg ' + (item.role === 'user' ? 'user' : item.role === 'note' ? 'note' : 'bot');
    el.textContent = item.content;
    if (item.via) {
      const via = document.createElement('div');
      via.className = 'via';
      via.textContent = item.via;
      el.appendChild(via);
    }
    aiLogEl.appendChild(el);
  }
  if (busy) {
    const el = document.createElement('div');
    el.className = 'msg bot pending';
    el.textContent = 'بيفكر…';
    aiLogEl.appendChild(el);
  }
  aiLogEl.scrollTop = aiLogEl.scrollHeight;
}

function pushMessage(role, content, via) {
  history.push({ role, content, via: via || '' });
  renderLog();
}

async function grabPageText() {
  const tab = activeTab;
  if (!tab || tab.url === 'newtab' || !tab.webview) return null;
  try {
    const text = await tab.webview.executeJavaScript(
      "(() => { const n = document.querySelector('article, main') || document.body; " +
      "return n ? (n.innerText || '').replace(/\\s+/g, ' ').trim().slice(0, 6000) : ''; })()",
      true
    );
    return { title: tab.title || '', url: tab.url, text: String(text || '') };
  } catch (err) {
    return { title: tab.title || '', url: tab.url, text: '' };
  }
}

function explainError(res) {
  const code = (res && res.code) || '';
  if (code === 'network') {
    return 'مش قادر أوصل للخدمة. لو بتستخدم Ollama: اتأكد إنه شغال على جهازك. لو خدمة أونلاين: اتأكد من النت.';
  }
  if (code === 'no-base-url') return 'مفيش عنوان خدمة محفوظ. افتح ⚙️ واكتب العنوان.';
  if (code === 'bad-base-url') return 'عنوان الخدمة مش صحيح. لازم يبدأ بـ https:// أو http://.';
  if (code === 'too-large') return 'الطلب كبير أوي. الصفحة دي طويلة جداً، جرب صفحة أقصر.';
  if (code === 'no-model') return 'مفيش اسم موديل محفوظ. افتح ⚙️ واكتب اسم الموديل.';
  if (code === 'http-401' || code === 'http-403') return 'المفتاح مرفوض. راجع المفتاح في ⚙️.';
  if (code === 'http-404') return 'العنوان أو اسم الموديل مش موجود. راجع الإعدادات في ⚙️.';
  if (code === 'http-429') return 'الخدمة رفضت الطلب (حد الاستخدام). استنى شوية وجرب تاني.';
  if (code === 'empty') return 'الخدمة ردّت برد فاضي. جرب تاني أو غيّر الموديل.';
  return 'حصل خطأ (' + (code || 'غير معروف') + '). جرب تاني أو راجع الإعدادات.';
}

function cleanCfAccount(v) {
  const id = String(v || '').trim();
  return /^[a-f0-9]{32}$/i.test(id) ? id : '';
}

// وصف محرك واحد للإرسال لـ main. مفيش مفاتيح هنا: main بيحط المفتاح بنفسه. null لو لسه مش مظبوط.
function buildEngine(id) {
  if (id === 'ollama') {
    const model = settings.ollama.model.trim();
    return model ? { id, model } : null;
  }
  if (id === 'pollinations') return { id, model: 'openai' };
  if (id === 'cloudflare') {
    const acc = cleanCfAccount(settings.cloudflare.accountId);
    if (!acc || !keyState.has.cloudflare) return null;
    return { id, accountId: acc, model: settings.cloudflare.model.trim() || CF_DEFAULT_MODEL };
  }
  if (KEYED[id]) {
    if (!keyState.has[id]) return null;
    return { id, model: settings[id].model.trim() || KEYED[id].model };
  }
  if (id === 'custom') {
    const c = settings.custom;
    if (!c.baseUrl.trim() || !c.model.trim()) return null;
    return { id, baseUrl: c.baseUrl.trim(), model: c.model.trim() };
  }
  return null;
}

function isLocalEngine(eng) {
  if (!eng) return false;
  if (eng.id === 'ollama') return true;
  if (eng.id === 'custom') {
    try {
      const h = new URL(eng.baseUrl).hostname.replace(/^\[|\]$/g, '').toLowerCase();
      return h === 'localhost' || h === '127.0.0.1' || h === '::1';
    } catch (err) { return false; }
  }
  return false;
}

// القائمة اللي هتتجرب فعلاً: تلقائي = بالترتيب (المفعّل والمظبوط بس)، أو محرك واحد بس لو اتحدد يدوي
function activeEngines() {
  if (settings.mode !== 'auto') {
    const one = buildEngine(settings.mode);
    return one ? [one] : [];
  }
  const list = [];
  for (const id of settings.order) {
    if (!settings.enabled[id]) continue;
    const eng = buildEngine(id);
    if (eng) list.push(eng);
  }
  return list;
}

function attemptReason(code) {
  if (code === 'network') return 'مش شغال';
  if (code === 'timeout') return 'اتأخر';
  if (code === 'http-429' || code === 'http-402') return 'وصل حد الاستخدام';
  if (code === 'http-401' || code === 'http-403') return 'المفتاح مرفوض';
  if (code === 'http-404') return 'العنوان أو الموديل غلط';
  if (code === 'empty') return 'رد فاضي';
  if (code === 'no-key') return 'مفيش مفتاح';
  if (code === 'not-configured') return 'مش مظبوط';
  if (code === 'declined') return 'اتلغى منك';
  if (code === 'insecure-url') return 'العنوان مش HTTPS';
  if (code === 'bad-base-url') return 'عنوان غلط';
  if (code === 'redirect') return 'حوّل لعنوان تاني (اترفض)';
  if (/^http-5/.test(code || '')) return 'الخدمة واقعة';
  return 'فشل';
}

function describeAttempts(attempts) {
  return (attempts || []).map((a) => (ENGINE_LABELS[a.id] || a.id) + ': ' + attemptReason(a.code)).join('، ');
}

async function callModel(messages, meta) {
  if (!api.aiChain) return { ok: false, code: 'no-bridge' };
  return api.aiChain({ engines: activeEngines(), messages, meta, allowFallback: settings.allowFallback });
}

/* ---- سطر "هيتبعت لفين" قبل الإرسال ---- */

let localUp = null;
let localCheckedAt = 0;

async function checkLocal(force) {
  if (!api.aiLocalStatus) return false;
  if (!force && Date.now() - localCheckedAt < 8000 && localUp !== null) return localUp;
  try { const r = await api.aiLocalStatus(); localUp = !!(r && r.ok); } catch (err) { localUp = false; }
  localCheckedAt = Date.now();
  return localUp;
}

function routeText() {
  const engines = activeEngines();
  if (engines.length === 0) return { cls: 'warn', text: 'مفيش محرك مفعّل ومظبوط. افتح ⚙️.' };
  const first = engines[0];
  const remote = engines.filter((e) => !isLocalEngine(e));
  const consented = (id) => (keyState.consent || []).includes(id === 'custom' ? 'custom:' : id);
  if (isLocalEngine(first)) {
    let s = 'هيتبعت لـ ' + ENGINE_LABELS[first.id] + (localUp === false ? ' (مش شغال دلوقتي)' : '') + '. ';
    if (localUp === false && remote.length) {
      s += 'لو فضل واقف، هيسألك قبل ما يبعت أي حاجة لـ ' + ENGINE_LABELS[remote[0].id] + '.';
      return { cls: 'warn', text: s };
    }
    s += remote.length ? 'مفيش حاجة بتسيب جهازك إلا بموافقتك.' : 'مفيش حاجة بتسيب جهازك.';
    return { cls: localUp === false ? 'warn' : 'local', text: s };
  }
  const name = ENGINE_LABELS[first.id];
  return {
    cls: 'cloud',
    text: 'هيتبعت أونلاين لـ ' + name + '. ' + (consented(first.id) ? 'وافقت عليه قبل كده.' : 'هيسألك قبل الإرسال.') +
      (remote.length > 1 ? (settings.allowFallback ? ' التحويل لخدمة أونلاين تانية مفعّل.' : ' مفيش تحويل تلقائي لخدمة تانية.') : '')
  };
}

async function updateRoute() {
  const el = $('#ai-route');
  if (!el) return;
  const first = activeEngines()[0];
  if (first && isLocalEngine(first)) await checkLocal(false);
  const r = routeText();
  el.className = 'route ' + r.cls;
  el.textContent = r.text;
}

async function ask(userText, opts) {
  const options = opts || {};
  const text = String(userText || '').trim();
  if (!text || busy) return;

  if (activeEngines().length === 0) {
    toast('مفيش محرك مفعّل ومظبوط. افتح ⚙️ وظبط واحد.');
    openSettings(true);
    return;
  }

  if (options.withPage && (!activeTab || activeTab.url === 'newtab')) {
    toast('افتح صفحة الأول وبعدين أطلب التلخيص.');
    return;
  }

  pushMessage('user', text);
  busy = true;
  renderLog();

  let page = null;
  if (options.withPage) {
    page = await grabPageText();
    if (!page || !page.text) {
      pushMessage('note', 'مش عارف أقرا محتوى الصفحة دي (ممكن تكون صفحة محمية أو لسه بتحمّل). هجاوب من غير محتواها.');
    }
  }

  const messages = [{ role: 'system', content: SYSTEM_PROMPT }];
  if (page && page.text) {
    messages.push({
      role: 'system',
      page: true,
      content: 'محتوى الصفحة المفتوحة دلوقتي:\nالعنوان: ' + page.title +
        '\nاللينك: ' + page.url + '\nالنص:\n' + page.text
    });
  }
  for (const item of history.slice(-8)) {
    if (item.role === 'user' || item.role === 'assistant') messages.push({ role: item.role, content: item.content });
  }

  const meta = {
    pageUrl: page && page.text ? page.url : '',
    pageTitle: page && page.text ? page.title : '',
    pageChars: page && page.text ? page.text.length : 0,
    historyCount: history.slice(-8).filter((m) => m.role === 'user' || m.role === 'assistant').length
  };
  const res = await callModel(messages, meta);
  busy = false;

  if (res && res.ok) {
    const label = ENGINE_LABELS[res.engine] || res.engine || '';
    setStatus('ok', label);
    let via = 'جاوب: ' + label + (res.local ? ' · مفيش حاجة خرجت من جهازك' : ' · اتبعت أونلاين بموافقتك');
    if (res.attempts && res.attempts.length) via += ' (بعد ما ' + describeAttempts(res.attempts) + ')';
    pushMessage('assistant', res.text, via);
  } else {
    setStatus('bad');
    if (res && res.code === 'declined') {
      pushMessage('note', 'اتلغى. مفيش حاجة اتبعتت لأي خدمة أونلاين.');
    } else if (res && res.code === 'fallback-blocked') {
      pushMessage('note', 'الخدمة الأونلاين اللي اتجربت وقفت (' + describeAttempts(res.attempts) + '). ما بعتّش حاجة لـ ' +
        (ENGINE_LABELS[res.next] || res.next) + ' لأن التحويل التلقائي بين الخدمات الأونلاين مقفول. فعّله من ⚙️، أو اختار الخدمة بإيدك.');
    } else if (res && res.code === 'all-failed' && settings.mode === 'auto') {
      const anyCloud = activeEngines().some((e) => !isLocalEngine(e));
      pushMessage('note', 'المحركات المفعّلة وقفت دلوقتي (' + describeAttempts(res.attempts) + '). ' +
        (anyCloud ? 'راجع الإعدادات في ⚙️ أو جرب بعد شوية.' : 'مفيش حاجة اتبعتت أونلاين. لو عايز تستخدم خدمة أونلاين، فعّلها من ⚙️ (مجانية بمفتاح، أو Pollinations من غير مفتاح).'));
    } else if (res && res.code === 'all-failed') {
      const only = res.attempts && res.attempts[0];
      pushMessage('note', explainError({ code: only ? only.code : 'network' }));
    } else {
      pushMessage('note', explainError(res || {}));
    }
    renderLog();
  }
  updateRoute();
}

$('#ai-form').addEventListener('submit', (event) => {
  event.preventDefault();
  const value = aiInputEl.value;
  aiInputEl.value = '';
  autoGrow();
  ask(value, { withPage: false });
});

aiInputEl.addEventListener('keydown', (event) => {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault();
    $('#ai-form').requestSubmit();
  }
});

function autoGrow() {
  aiInputEl.style.height = 'auto';
  aiInputEl.style.height = Math.min(aiInputEl.scrollHeight, 110) + 'px';
}
aiInputEl.addEventListener('input', autoGrow);

$('#ai-summarize').addEventListener('click', () => ask('لخّص لي الصفحة دي بالعربي في 5 نقط مختصرة.', { withPage: true }));
$('#ai-translate').addEventListener('click', () => ask('ترجم أهم محتوى الصفحة دي للعربي.', { withPage: true }));
$('#ai-points').addEventListener('click', () => ask('إيه أهم النقط اللي في الصفحة دي؟', { withPage: true }));

/* ---- فتح وقفل اللوحة ---- */

function setPanel(open) {
  stageEl.classList.toggle('panel-open', open);
  $('#ai-btn').classList.toggle('on', open);
  if (open) {
    renderLog();
    refreshKeyState().then(updateRoute);
    setTimeout(() => { try { aiInputEl.focus(); } catch (err) { /* */ } }, 80);
  }
}

$('#ai-btn').addEventListener('click', () => setPanel(!stageEl.classList.contains('panel-open')));
$('#ai-close').addEventListener('click', () => setPanel(false));

/* ---- إعدادات المساعد ---- */

let draftOrder = settings.order.slice();
let draftEnabled = Object.assign({}, settings.enabled);

function renderOrderList() {
  const ul = $('#set-order');
  ul.textContent = '';
  draftOrder.forEach((id, i) => {
    const li = document.createElement('li');
    const cb = document.createElement('input');
    cb.type = 'checkbox';
    cb.checked = !!draftEnabled[id];
    cb.setAttribute('aria-label', ENGINE_LABELS[id]);
    cb.addEventListener('change', () => { draftEnabled[id] = cb.checked; });
    const name = document.createElement('span');
    name.className = 'eng-name';
    name.textContent = (i + 1) + '. ' + ENGINE_LABELS[id];
    const up = document.createElement('button');
    up.type = 'button';
    up.className = 'mini';
    up.textContent = '▲';
    up.title = 'قدّم';
    up.disabled = i === 0;
    up.addEventListener('click', () => { [draftOrder[i - 1], draftOrder[i]] = [draftOrder[i], draftOrder[i - 1]]; renderOrderList(); });
    const down = document.createElement('button');
    down.type = 'button';
    down.className = 'mini';
    down.textContent = '▼';
    down.title = 'أخّر';
    down.disabled = i === draftOrder.length - 1;
    down.addEventListener('click', () => { [draftOrder[i + 1], draftOrder[i]] = [draftOrder[i], draftOrder[i + 1]]; renderOrderList(); });
    li.append(cb, name, up, down);
    ul.appendChild(li);
  });
}

const KEY_INPUTS = {
  cloudflare: '#set-cf-token',
  groq: '#set-groq-key',
  openrouter: '#set-openrouter-key',
  github: '#set-github-key',
  custom: '#set-key'
};

function fillSettingsForm() {
  draftOrder = settings.order.slice();
  draftEnabled = Object.assign({}, settings.enabled);
  $('#set-mode').value = settings.mode;
  $('#set-fallback').checked = !!settings.allowFallback;
  $('#set-ollama-model').value = settings.ollama.model;
  $('#set-cf-account').value = settings.cloudflare.accountId;
  $('#set-cf-model').value = settings.cloudflare.model;
  for (const id of Object.keys(KEYED)) $('#set-' + id + '-model').value = settings[id].model;
  $('#set-preset').value = settings.custom.preset;
  $('#set-base').value = settings.custom.baseUrl;
  $('#set-model').value = settings.custom.model;
  refreshKeyInputs();
  renderOrderList();
}

// المفاتيح مبتترجعش للواجهة أبداً: الخانة بتفضل فاضية، وبنعرض بس إن في مفتاح محفوظ ولا لأ
function refreshKeyInputs() {
  for (const id of KEY_IDS) {
    const el = $(KEY_INPUTS[id]);
    el.value = '';
    el.placeholder = keyState.has[id] ? 'محفوظ ✓ (اكتب مفتاح جديد عشان تغيّره)' : (id === 'custom' ? 'اختياري' : 'الصق المفتاح هنا');
  }
  $('#set-key-note').textContent = keyState.persisted
    ? 'المفاتيح بتتخزن مشفّرة بنظام ويندوز على جهازك، والواجهة مبتشوفهاش تاني بعد الحفظ.'
    : 'التشفير مش متاح على جهازك، فالمفاتيح هتفضل في الذاكرة بس لحد ما تقفل التطبيق (مبتتكتبش على القرص).';
}

async function pushTypedKeys() {
  if (!api.aiKeysSet) return;
  for (const id of KEY_IDS) {
    const el = $(KEY_INPUTS[id]);
    const v = el.value.trim();
    if (v) {
      try { await api.aiKeysSet({ id, value: v }); } catch (err) { /* ignore */ }
      el.value = '';
    }
  }
  await refreshKeyState();
}

function readSettingsForm() {
  return normalizeSettings({
    mode: $('#set-mode').value,
    order: draftOrder,
    enabled: draftEnabled,
    allowFallback: $('#set-fallback').checked,
    ollama: { model: $('#set-ollama-model').value.trim() },
    cloudflare: {
      accountId: $('#set-cf-account').value.trim(),
      model: $('#set-cf-model').value.trim()
    },
    groq: { model: $('#set-groq-model').value.trim() },
    openrouter: { model: $('#set-openrouter-model').value.trim() },
    github: { model: $('#set-github-model').value.trim() },
    custom: {
      preset: $('#set-preset').value,
      baseUrl: $('#set-base').value.trim(),
      model: $('#set-model').value.trim()
    }
  });
}

function openSettings(force) {
  const box = $('#ai-settings');
  const willOpen = typeof force === 'boolean' ? force : box.classList.contains('hidden');
  box.classList.toggle('hidden', !willOpen);
  if (willOpen) fillSettingsForm();
}

$('#ai-settings-btn').addEventListener('click', () => openSettings());

$('#set-preset').addEventListener('change', (event) => {
  const preset = PRESETS[event.target.value] || PRESETS.custom;
  $('#set-base').value = preset.baseUrl;
  $('#set-model').value = preset.model;
});

$('#set-save').addEventListener('click', async () => {
  await pushTypedKeys();
  settings = readSettingsForm();
  saveSettings();
  setStatus('unknown');
  openSettings(false);
  toast('تم حفظ إعدادات المساعد.');
  updateRoute();
});

$('#set-clear-keys').addEventListener('click', async () => {
  if (!api.aiKeysSet) return;
  await api.aiKeysSet({ clearAll: true });
  await refreshKeyState();
  refreshKeyInputs();
  toast('اتمسحت كل المفاتيح والموافقات المحفوظة.');
  updateRoute();
});

// بيجرب السلسلة بالإعدادات اللي على الشاشة (من غير ما يحفظها) ويقولك مين رد
$('#set-test').addEventListener('click', async () => {
  await pushTypedKeys();
  const saved = settings;
  settings = readSettingsForm();
  const engines = activeEngines();
  const fallbackOk = settings.allowFallback;
  settings = saved;
  const btn = $('#set-test');
  if (engines.length === 0) {
    toast('مفيش محرك مفعّل ومظبوط.');
    return;
  }
  btn.disabled = true;
  btn.textContent = 'بيجرب…';
  const res = api.aiChain
    ? await api.aiChain({ engines, allowFallback: fallbackOk, meta: { historyCount: 0, pageChars: 0 }, messages: [{ role: 'user', content: 'قول كلمة: تمام' }] })
    : { ok: false, code: 'no-bridge' };
  btn.disabled = false;
  btn.textContent = 'اختبر الاتصال';
  if (res && res.ok) {
    setStatus('ok', ENGINE_LABELS[res.engine] || res.engine);
    let msg = 'تمام ✅ المحرك اللي رد: ' + (ENGINE_LABELS[res.engine] || res.engine);
    if (res.attempts && res.attempts.length) msg += ' (بعد ما ' + describeAttempts(res.attempts) + ')';
    toast(msg);
  } else {
    setStatus('bad');
    toast(res && res.code === 'declined' ? 'اتلغى. مفيش حاجة اتبعتت.'
      : res && res.code === 'fallback-blocked' ? 'الخدمة وقفت، والتحويل لخدمة أونلاين تانية مقفول.'
      : res && res.attempts && res.attempts.length ? 'كلهم وقفوا: ' + describeAttempts(res.attempts) : explainError(res || {}));
  }
});

migrateLegacyKeys().then(refreshKeyState).then(updateRoute);

/* ---- لينكات تفتح في تاب جديد (من الصفحات) ---- */

if (api.onOpenInNewTab) {
  api.onOpenInNewTab((url) => {
    if (!/^https?:\/\//i.test(url || '')) return;
    newTab(url);
  });
}

/* ================= اختصارات الكيبورد ================= */

document.addEventListener('keydown', (event) => {
  const ctrl = event.ctrlKey || event.metaKey;
  if (ctrl && event.key.toLowerCase() === 't') { event.preventDefault(); newTab(); return; }
  if (ctrl && event.key.toLowerCase() === 'w') { event.preventDefault(); if (activeTab) closeTab(activeTab); return; }
  if (ctrl && event.key.toLowerCase() === 'l') { event.preventDefault(); omniEl.focus(); omniEl.select(); return; }
  if (ctrl && event.key.toLowerCase() === 'j') { event.preventDefault(); setPanel(!stageEl.classList.contains('panel-open')); return; }
  if (event.key === 'F5') { event.preventDefault(); $('#reload').click(); return; }
  if (event.altKey && event.key === 'ArrowLeft') { event.preventDefault(); $('#back').click(); return; }
  if (event.altKey && event.key === 'ArrowRight') { event.preventDefault(); $('#forward').click(); return; }
});

/* ================= حاجب الإعلانات ================= */

const adBtn = $('#adblock-btn');
const adCountEl = $('#adblock-count');
let adBlockOn = true;

function activeWebContentsId() {
  const wv = activeTab && activeTab.webview;
  try {
    return wv && wv.getWebContentsId ? wv.getWebContentsId() : -1;
  } catch (err) {
    return -1;
  }
}

async function refreshAdBlock() {
  if (!api.adblock) return;
  const res = await api.adblock({ action: 'stats', webContentsId: activeWebContentsId() });
  if (!res) return;
  adBlockOn = !!res.enabled;
  adBtn.classList.toggle('off', !adBlockOn);
  adBtn.title = adBlockOn ? 'حجب الإعلانات شغال' : 'حجب الإعلانات مقفول';
  const count = Number(res.count) || 0;
  adCountEl.textContent = String(count);
  adCountEl.style.display = (adBlockOn && count > 0) ? 'grid' : 'none';
}

adBtn.addEventListener('click', async () => {
  if (!api.adblock) return;
  const res = await api.adblock({ action: 'toggle' });
  adBlockOn = !!(res && res.enabled);
  adBtn.classList.toggle('off', !adBlockOn);
  toast(adBlockOn
    ? 'حاجب الإعلانات شغال. اعمل تحديث للصفحة عشان يشتغل عليها.'
    : 'حاجب الإعلانات اتقفل.');
  refreshAdBlock();
});

/* ================= مواقيت الصلاة ================= */

const PRAYER_KEY = 'fazlaka.prayers.v1';
const PRAYER_ORDER = [
  { key: 'fajr', name: 'الفجر' },
  { key: 'sunrise', name: 'الشروق' },
  { key: 'dhuhr', name: 'الظهر' },
  { key: 'asr', name: 'العصر' },
  { key: 'maghrib', name: 'المغرب' },
  { key: 'isha', name: 'العشاء' }
];
const NEXT_ORDER = ['fajr', 'dhuhr', 'asr', 'maghrib', 'isha'];
const CITY_LABELS = {
  cairo: 'القاهرة', alexandria: 'الإسكندرية', giza: 'الجيزة', 'port said': 'بورسعيد',
  suez: 'السويس', luxor: 'الأقصر', aswan: 'أسوان', mansoura: 'المنصورة', tanta: 'طنطا',
  ismailia: 'الإسماعيلية', faiyum: 'الفيوم', zagazig: 'الزقازيق', asyut: 'أسيوط',
  damietta: 'دمياط', hurghada: 'الغردقة', 'sharm el sheikh': 'شرم الشيخ'
};

let prayerState = { city: 'Cairo', country: 'Egypt', date: '', timings: null, hijri: '' };

function loadPrayerState() {
  try {
    const raw = localStorage.getItem(PRAYER_KEY);
    if (!raw) return;
    const saved = JSON.parse(raw);
    if (saved && typeof saved === 'object') {
      prayerState = {
        city: saved.city || prayerState.city,
        country: saved.country || prayerState.country,
        date: saved.date || '',
        timings: saved.timings || null,
        hijri: saved.hijri || ''
      };
    }
  } catch (err) { /* ignore */ }
}

function todayKey() {
  const d = new Date();
  return d.getFullYear() + '-' + (d.getMonth() + 1) + '-' + d.getDate();
}

function cityLabel() {
  const key = String(prayerState.city || '').toLowerCase();
  return CITY_LABELS[key] || prayerState.city || 'القاهرة';
}

function minutesOf(hhmm) {
  const parts = String(hhmm || '').split(':');
  const h = Number(parts[0]);
  const m = Number(parts[1]);
  if (isNaN(h) || isNaN(m)) return -1;
  return h * 60 + m;
}

function fmtPrayerTime(hhmm) {
  const total = minutesOf(hhmm);
  if (total < 0) return hhmm;
  const d = new Date();
  d.setHours(Math.floor(total / 60), total % 60, 0, 0);
  try {
    return d.toLocaleTimeString('ar-EG', { hour: '2-digit', minute: '2-digit' });
  } catch (err) {
    return hhmm;
  }
}

function nextPrayerKey() {
  if (!prayerState.timings) return null;
  const now = new Date();
  const nowMin = now.getHours() * 60 + now.getMinutes();
  for (const key of NEXT_ORDER) {
    const t = prayerState.timings[key];
    if (t && minutesOf(t) > nowMin) return key;
  }
  return 'fajr';
}

function renderPrayers(loading, failed) {
  const row = $('#pr-row');
  const note = $('#pr-note');
  $('#pr-city-btn').textContent = cityLabel();
  $('#pr-hijri').textContent = prayerState.hijri || '';
  row.textContent = '';

  if (!prayerState.timings) {
    note.textContent = loading ? 'بنجيب مواقيت الصلاة…'
      : (failed ? 'مواقيت الصلاة مش متاحة دلوقتي (محتاجة إنترنت).' : '');
    return;
  }

  const next = nextPrayerKey();
  for (const item of PRAYER_ORDER) {
    const value = prayerState.timings[item.key];
    if (!value) continue;
    const pill = document.createElement('div');
    pill.className = 'pr-pill' + (item.key === next ? ' next' : '');
    const name = document.createElement('span');
    name.className = 'pr-name';
    name.textContent = item.name;
    const time = document.createElement('span');
    time.className = 'pr-time';
    time.textContent = fmtPrayerTime(value);
    pill.appendChild(name);
    pill.appendChild(time);
    row.appendChild(pill);
  }
  const nextName = (PRAYER_ORDER.find((p) => p.key === next) || {}).name || '';
  note.textContent = nextName ? 'الصلاة الجاية: ' + nextName : '';
}

async function ensurePrayers(force) {
  if (!api.prayerTimes) return;
  const fresh = prayerState.timings && prayerState.date === todayKey();
  if (fresh && !force) { renderPrayers(false, false); return; }
  renderPrayers(true, false);
  const res = await api.prayerTimes({ city: prayerState.city, country: prayerState.country });
  if (res && res.ok) {
    prayerState.date = todayKey();
    prayerState.timings = res.timings;
    prayerState.hijri = res.hijri || '';
    try { localStorage.setItem(PRAYER_KEY, JSON.stringify(prayerState)); } catch (err) { /* ignore */ }
    renderPrayers(false, false);
  } else {
    prayerState.timings = null;
    renderPrayers(false, true);
  }
}

$('#pr-city-btn').addEventListener('click', () => {
  const form = $('#pr-edit');
  form.classList.toggle('hidden');
  if (!form.classList.contains('hidden')) $('#pr-city-input').focus();
});

$('#pr-edit').addEventListener('submit', async (event) => {
  event.preventDefault();
  const raw = $('#pr-city-input').value.trim();
  if (!raw) return;
  const parts = raw.split(',').map((x) => x.trim()).filter(Boolean);
  prayerState.city = parts[0];
  prayerState.country = parts[1] || 'Egypt';
  prayerState.date = '';
  $('#pr-edit').classList.add('hidden');
  $('#pr-city-input').value = '';
  await ensurePrayers(true);
});

/* ================= بدء التشغيل ================= */

function boot() {
  renderShortcuts();
  tickClock();
  setInterval(tickClock, 20000);
  setStatus('unknown');
  newTab();
  renderLog();
  loadPrayerState();
  ensurePrayers(false);
  refreshAdBlock();

  // حالات بتتستخدم لتصوير الشاشة وقت التطوير بس
  const state = new URLSearchParams(location.search).get('state');
  if (state === 'panel') setPanel(true);
  if (state === 'site') {
    setPanel(true);
    navigate(activeTab, 'https://ar.wikipedia.org/wiki/%D9%85%D8%B5%D8%B1');
  }
  if (state === 'update') {
    setTimeout(() => showUpdate({ status: 'available', current: '0.2.0', version: '0.3.0', notes: 'ميزة جديدة وإصلاحات', canInstall: true }), 800);
  }
  if (state === 'settings') {
    setPanel(true);
    openSettings(true);
  }
}

/* ================= التحديث التلقائي ================= */

const updBar = $('#update-bar');
const updMsg = $('#update-msg');
const updGo = $('#update-go');
const updLater = $('#update-later');
const updCheck = $('#update-check');
let updDismissed = '';

function showUpdate(s) {
  if (!s) return;
  if (s.current) $('#ver-badge').textContent = 'v' + s.current;
  const bar = (msg, btn, act) => {
    updMsg.textContent = msg;
    updGo.textContent = btn || '';
    updGo.hidden = !btn;
    updGo.dataset.act = act || '';
    updLater.hidden = act === 'busy';
    updBar.dataset.kind = s.status;
    updBar.hidden = false;
  };
  if (s.status === 'available') {
    if (updDismissed === s.version && !s.manual) { updBar.hidden = true; return; }
    const notes = s.notes ? ' — ' + s.notes : '';
    if (s.canInstall) bar('فيه نسخة جديدة من فذلكة: ' + s.version + notes, 'حدّث الآن', 'install');
    else bar('فيه نسخة جديدة من فذلكة: ' + s.version + '. النسخة دي بتتحدّث يدوي.', 'افتح صفحة التحميل', 'page');
  } else if (s.status === 'installing') {
    bar('بنحمّل النسخة ' + (s.version || '') + ' ونتأكد إنها سليمة…', '', 'busy');
  } else if (s.status === 'ready') {
    bar('اتحدّثت لنسخة ' + s.version + '. أعد التشغيل عشان تبدأ بيها.', 'أعد التشغيل الآن', 'restart');
  } else if (s.status === 'checking') {
    bar('بنشوف لو فيه تحديث…', '', 'busy');
  } else if (s.status === 'error') {
    bar('التحديث ماتمش وماتغيّرش حاجة عندك. جرّب تاني بعدين.', '', 'busy');
    updLater.hidden = false;
  } else {
    updBar.hidden = true;
  }
}

updGo.addEventListener('click', async () => {
  const act = updGo.dataset.act;
  if (act === 'install') showUpdate(await api.update.install());
  else if (act === 'restart') api.update.restart();
  else if (act === 'page') api.update.openPage();
});
updLater.addEventListener('click', () => {
  const v = updBar.dataset.version;
  if (v) updDismissed = v;
  updBar.hidden = true;
});
updCheck.addEventListener('click', async () => {
  const s = await api.update.check();
  if (s.status === 'disabled') toast('التحديث التلقائي لسه مش متفعّل في النسخة دي');
  else if (s.status === 'up-to-date' || s.status === 'idle' || s.upToDate) toast('انت على آخر نسخة');
  else if (s.status === 'error') toast('ماقدرناش نتأكد من التحديثات. جرّب تاني بعدين');
  if (s.status === 'available') { s.manual = true; updBar.dataset.version = s.version; }
  showUpdate(s);
});
if (api.update) {
  api.update.onState((s) => { if (s.status === 'available') updBar.dataset.version = s.version; showUpdate(s); });
  api.update.state().then(showUpdate);
} else {
  updCheck.hidden = true;
}


boot();
