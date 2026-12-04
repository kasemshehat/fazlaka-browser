'use strict';
// فذلكة — التحديث التلقائي
// الفكرة: التطبيق بيسأل ملف صغير (latest.json) على استضافة مجانية (زي GitHub).
// لو فيه نسخة أحدث: بينزّل الحزمة، ويتأكد من بصمتها (SHA-256) ومن توقيعها (Ed25519)
// بالمفتاح العام الموجود جوه التطبيق. أي حاجة مش مطابقة بتترفض وماتتطبقش.
// مفيش أي تحديث بيتثبت من غير ما المستخدم يدوس "حدّث الآن".

const crypto = require('node:crypto');
const zlib = require('node:zlib');
const fs = require('node:fs');
const path = require('node:path');

const MAX_BUNDLE_BYTES = 60 * 1024 * 1024;
const MAX_MANIFEST_BYTES = 64 * 1024;
// الملفات المسموح للتحديث يغيّرها. update-config.json وtools/ وnode_modules مش مسموحين أبدًا،
// عشان تحديث ما يقدرش يغيّر المفتاح العام أو مكان التحديثات.
const ALLOWED_TOP = new Set(['main.js', 'preload.js', 'updater.js', 'package.json', 'README.md', 'خارطة-الطريق.md']);
const ALLOWED_DIR = 'src/';

function parseVersion(v) {
  const m = /^(\d+)\.(\d+)\.(\d+)$/.exec(String(v || '').trim());
  return m ? [Number(m[1]), Number(m[2]), Number(m[3])] : null;
}
function isNewer(candidate, current) {
  const a = parseVersion(candidate);
  const b = parseVersion(current);
  if (!a || !b) return false;
  for (let i = 0; i < 3; i++) {
    if (a[i] !== b[i]) return a[i] > b[i];
  }
  return false;
}

// النص اللي بيتوقّع عليه: النسخة + بصمة الحزمة + حجمها
function signedPayload(version, sha256, size) {
  return 'fazlaka-update\n' + version + '\n' + sha256 + '\n' + size;
}

function verifySignature(publicKeyPem, payload, signatureB64) {
  try {
    const key = crypto.createPublicKey(publicKeyPem);
    return crypto.verify(null, Buffer.from(payload, 'utf8'), key, Buffer.from(signatureB64, 'base64'));
  } catch (err) {
    return false;
  }
}

function safeRelPath(p) {
  if (typeof p !== 'string' || !p || p.length > 200) return null;
  if (p.includes('\\') || p.includes('\0') || p.startsWith('/') || /^[a-zA-Z]:/.test(p)) return null;
  const parts = p.split('/');
  if (parts.some((s) => s === '' || s === '.' || s === '..')) return null;
  if (parts.length === 1) return ALLOWED_TOP.has(p) ? p : null;
  return p.startsWith(ALLOWED_DIR) ? p : null;
}

async function readLimited(res, limit) {
  const len = Number(res.headers.get('content-length') || 0);
  if (len && len > limit) throw new Error('too-large');
  const buf = Buffer.from(await res.arrayBuffer());
  if (buf.length > limit) throw new Error('too-large');
  return buf;
}

function createUpdater({ appDir, currentVersion, config, fetchImpl, canWrite = true }) {
  const doFetch = fetchImpl || fetch;
  const cfg = config || {};
  const enabled = !!(cfg.manifestUrl && cfg.publicKey && /^https:\/\//i.test(cfg.manifestUrl));
  let pending = null; // معلومات التحديث المتاح بعد التحقق من توقيع الـ manifest

  async function get(url, limit) {
    if (!/^https:\/\//i.test(url)) throw new Error('not-https');
    const res = await doFetch(url, { signal: AbortSignal.timeout(60000), redirect: 'follow', headers: { 'User-Agent': 'Fazlaka-Updater' } });
    if (!res.ok) throw new Error('http-' + res.status);
    if (res.url && !/^https:\/\//i.test(res.url)) throw new Error('not-https');
    return readLimited(res, limit);
  }

  async function check() {
    if (!enabled) return { status: 'disabled', current: currentVersion };
    let manifest;
    try {
      manifest = JSON.parse((await get(cfg.manifestUrl, MAX_MANIFEST_BYTES)).toString('utf8'));
    } catch (err) {
      return { status: 'error', code: 'manifest-' + (err.message || 'failed'), current: currentVersion };
    }
    const { version, sha256, size, signature, bundleUrl, notes } = manifest || {};
    if (!parseVersion(version) || !/^[0-9a-f]{64}$/.test(String(sha256)) || !Number.isInteger(size) ||
        size <= 0 || size > MAX_BUNDLE_BYTES || typeof signature !== 'string' || typeof bundleUrl !== 'string' ||
        !/^https:\/\//i.test(bundleUrl)) {
      return { status: 'error', code: 'bad-manifest', current: currentVersion };
    }
    if (!verifySignature(cfg.publicKey, signedPayload(version, sha256, size), signature)) {
      return { status: 'error', code: 'bad-signature', current: currentVersion };
    }
    if (!isNewer(version, currentVersion)) return { status: 'up-to-date', current: currentVersion };
    pending = { version, sha256, size, bundleUrl };
    return {
      status: 'available',
      current: currentVersion,
      version,
      notes: typeof notes === 'string' ? notes.slice(0, 600) : '',
      canInstall: !!canWrite,
      pageUrl: typeof cfg.releasesPage === 'string' ? cfg.releasesPage : ''
    };
  }

  async function install() {
    if (!pending) return { status: 'error', code: 'nothing-pending' };
    if (!canWrite) return { status: 'error', code: 'read-only' };
    const p = pending;
    let raw;
    try {
      raw = await get(p.bundleUrl, MAX_BUNDLE_BYTES);
    } catch (err) {
      return { status: 'error', code: 'download-' + (err.message || 'failed') };
    }
    if (raw.length !== p.size) return { status: 'error', code: 'bad-size' };
    const digest = crypto.createHash('sha256').update(raw).digest('hex');
    if (digest !== p.sha256) return { status: 'error', code: 'bad-hash' };

    let bundle;
    try {
      bundle = JSON.parse(zlib.gunzipSync(raw, { maxOutputLength: 200 * 1024 * 1024 }).toString('utf8'));
    } catch (err) {
      return { status: 'error', code: 'bad-bundle' };
    }
    if (!bundle || bundle.version !== p.version || !Array.isArray(bundle.files) || bundle.files.length === 0) {
      return { status: 'error', code: 'bad-bundle' };
    }
    // تحقق من كل الملفات قبل ما نكتب أي حاجة
    const files = [];
    for (const f of bundle.files) {
      const rel = safeRelPath(f && f.path);
      if (!rel || typeof f.data !== 'string') return { status: 'error', code: 'bad-path' };
      files.push({ rel, buf: Buffer.from(f.data, 'base64') });
    }
    const newPkg = files.find((f) => f.rel === 'package.json');
    if (newPkg) {
      try {
        if (JSON.parse(newPkg.buf.toString('utf8')).version !== p.version) return { status: 'error', code: 'version-mismatch' };
      } catch (err) {
        return { status: 'error', code: 'bad-bundle' };
      }
    }

    // نسخة احتياطية من الملفات اللي هتتغير، وبعدين كتابة ذرية (ملف مؤقت ثم إعادة تسمية)
    const backupDir = path.join(appDir, '.update-backup', currentVersion);
    const written = [];
    try {
      for (const f of files) {
        const target = path.join(appDir, ...f.rel.split('/'));
        if (!target.startsWith(appDir + path.sep)) throw new Error('bad-path');
        fs.mkdirSync(path.dirname(target), { recursive: true });
        if (fs.existsSync(target)) {
          const b = path.join(backupDir, ...f.rel.split('/'));
          fs.mkdirSync(path.dirname(b), { recursive: true });
          fs.copyFileSync(target, b);
        }
        const tmp = target + '.fzl-new';
        fs.writeFileSync(tmp, f.buf);
        fs.renameSync(tmp, target);
        written.push(f.rel);
      }
    } catch (err) {
      // رجوع للنسخة القديمة لو حصل أي خطأ في النص
      for (const rel of written) {
        const b = path.join(backupDir, ...rel.split('/'));
        try { if (fs.existsSync(b)) fs.copyFileSync(b, path.join(appDir, ...rel.split('/'))); } catch (e) { /* ignore */ }
      }
      return { status: 'error', code: 'write-failed' };
    }
    pending = null;
    return { status: 'ready', version: p.version, files: written.length };
  }

  return { check, install, enabled };
}

module.exports = { createUpdater, isNewer, parseVersion, signedPayload, verifySignature, safeRelPath };
