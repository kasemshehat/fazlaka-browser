#!/usr/bin/env node
'use strict';
// أداة صاحب المشروع (مش بتتوزع للمستخدمين). بتعمل مفتاح التوقيع وتجهّز كل إصدار جديد.
//   node tools/make-release.js keygen
//   node tools/make-release.js build <رابط-تحميل-الحزمة-https>
// المفتاح السري بيتحفظ في ../fazlaka-keys/private.pem (برا فولدر المشروع). ما تبعتوش لحد ولا ترفعوش.

const crypto = require('node:crypto');
const zlib = require('node:zlib');
const fs = require('node:fs');
const path = require('node:path');
const { signedPayload } = require('../updater');

const root = path.resolve(__dirname, '..');
const keyDir = path.resolve(root, '..', 'fazlaka-keys');
const privPath = path.join(keyDir, 'private.pem');
const cfgPath = path.join(root, 'update-config.json');

function keygen() {
  if (fs.existsSync(privPath)) { console.error('المفتاح موجود بالفعل:', privPath, '(مش هنكتب فوقه)'); process.exit(1); }
  const { publicKey, privateKey } = crypto.generateKeyPairSync('ed25519');
  fs.mkdirSync(keyDir, { recursive: true });
  fs.writeFileSync(privPath, privateKey.export({ type: 'pkcs8', format: 'pem' }), { mode: 0o600 });
  const cfg = JSON.parse(fs.readFileSync(cfgPath, 'utf8'));
  cfg.publicKey = publicKey.export({ type: 'spki', format: 'pem' });
  fs.writeFileSync(cfgPath, JSON.stringify(cfg, null, 2) + '\n');
  console.log('تمام. المفتاح السري اتحفظ في:', privPath);
  console.log('المفتاح العام اتكتب في update-config.json. افتحه وحط manifestUrl (رابط latest.json) قبل ما توزع النسخة.');
  console.log('خد نسخة احتياطية من المفتاح السري. لو ضاع مش هتقدر تصدر تحديثات لنفس النسخ.');
}

function listFiles(dir, base) {
  const out = [];
  for (const name of fs.readdirSync(dir)) {
    const abs = path.join(dir, name);
    const rel = base ? base + '/' + name : name;
    if (fs.statSync(abs).isDirectory()) out.push(...listFiles(abs, rel)); else out.push(rel);
  }
  return out;
}

function build(bundleUrl) {
  if (!/^https:\/\//i.test(bundleUrl || '')) { console.error('لازم رابط https لتحميل الحزمة (رابط ملف الإصدار على GitHub).'); process.exit(1); }
  if (!fs.existsSync(privPath)) { console.error('مفيش مفتاح توقيع. شغّل الأول: node tools/make-release.js keygen'); process.exit(1); }
  const pkg = JSON.parse(fs.readFileSync(path.join(root, 'package.json'), 'utf8'));
  const version = pkg.version;
  const names = ['main.js', 'preload.js', 'updater.js', 'package.json', 'README.md', 'خارطة-الطريق.md'];
  const rels = names.filter((n) => fs.existsSync(path.join(root, n))).concat(listFiles(path.join(root, 'src'), 'src'));
  const files = rels.map((rel) => ({ path: rel, data: fs.readFileSync(path.join(root, ...rel.split('/'))).toString('base64') }));
  const gz = zlib.gzipSync(Buffer.from(JSON.stringify({ version, files }), 'utf8'));
  const sha256 = crypto.createHash('sha256').update(gz).digest('hex');
  const priv = crypto.createPrivateKey(fs.readFileSync(privPath));
  const signature = crypto.sign(null, Buffer.from(signedPayload(version, sha256, gz.length), 'utf8'), priv).toString('base64');
  const outDir = path.join(root, 'release-out');
  fs.mkdirSync(outDir, { recursive: true });
  const bundleName = 'fazlaka-update-' + version + '.bin';
  fs.writeFileSync(path.join(outDir, bundleName), gz);
  const notes = process.env.NOTES || '';
  fs.writeFileSync(path.join(outDir, 'latest.json'), JSON.stringify({ version, bundleUrl, sha256, size: gz.length, signature, notes }, null, 2) + '\n');
  console.log('جاهز في فولدر release-out: ' + bundleName + ' و latest.json (النسخة ' + version + ').');
  console.log('ارفع الاتنين على GitHub Releases (latest.json لازم يفضل على نفس الرابط الثابت).');
}

const [cmd, arg] = process.argv.slice(2);
if (cmd === 'keygen') keygen(); else if (cmd === 'build') build(arg);
else console.log('الاستخدام:\n  node tools/make-release.js keygen\n  node tools/make-release.js build <رابط-الحزمة>');
