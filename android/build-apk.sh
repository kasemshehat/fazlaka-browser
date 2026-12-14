#!/usr/bin/env bash
# Builds the Fazlaka Browser Android APK with the Android SDK command-line tools only.
# No Gradle, no third-party dependencies.
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$SDK" ] || [ ! -d "$SDK" ]; then
  echo "ANDROID_HOME/ANDROID_SDK_ROOT is not set or does not exist" >&2
  exit 1
fi

BT="$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1)"
PLAT="$(ls -d "$SDK"/platforms/android-* 2>/dev/null | sort -V | tail -1)"
if [ -z "$BT" ] || [ -z "$PLAT" ]; then
  echo "No build-tools or platform found under $SDK" >&2
  exit 1
fi
ANDROID_JAR="$PLAT/android.jar"
echo "build-tools: $BT"
echo "platform:    $PLAT"

OUT=build
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "== deps"
LIBS="$OUT/libs"
mkdir -p "$LIBS"
ZX="$LIBS/core-3.5.3.jar"
if [ ! -s "$ZX" ]; then
  ok=0
  for i in 1 2 3; do
    if curl -sSL --max-time 120 -o "$ZX" "https://repo1.maven.org/maven2/com/google/zxing/core/3.5.3/core-3.5.3.jar"; then
      if [ -s "$ZX" ]; then ok=1; break; fi
    fi
    echo "zxing download attempt $i failed, retrying"
    sleep 3
  done
  if [ "$ok" != "1" ]; then
    echo "ERROR: could not download zxing core (needed for the QR scanner)" >&2
    exit 1
  fi
fi
if ! unzip -l "$ZX" 2>/dev/null | grep -q "qrcode/QRCodeReader.class"; then
  echo "ERROR: zxing jar looks invalid (no QRCodeReader class)" >&2
  head -c 200 "$ZX" >&2 || true
  exit 1
fi
ls -la "$ZX"

echo "== icons"
if [ -f icon_launcher.b64 ] && [ -f icon_foreground.b64 ]; then
  mkdir -p res/mipmap-nodpi res/drawable-nodpi
  base64 -d icon_launcher.b64 > res/mipmap-nodpi/ic_launcher.png
  base64 -d icon_foreground.b64 > res/drawable-nodpi/ic_launcher_fg.png
  ls -la res/mipmap-nodpi res/drawable-nodpi
fi

echo "== aapt2 compile/link"
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link \
  -o "$OUT/base.apk" \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  -R "$OUT/res.zip" \
  --java "$OUT/gen" \
  --auto-add-overlay \
  --min-sdk-version 24 \
  --target-sdk-version 35

echo "== javac"
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options \
  -bootclasspath "$ANDROID_JAR" -classpath "$ZX" \
  -d "$OUT/classes" \
  $(find "$OUT/gen" -name '*.java') \
  MainActivity.java

echo "== d8"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 24 --output "$OUT/dex" $(cat "$OUT/classes.txt") "$ZX"

echo "== package"
python3 - "$OUT" <<'PY'
import sys, zipfile, shutil
out = sys.argv[1]
shutil.copyfile(out + '/base.apk', out + '/app-unsigned.apk')
with zipfile.ZipFile(out + '/app-unsigned.apk', 'a', zipfile.ZIP_DEFLATED) as z:
    z.write(out + '/dex/classes.dex', 'classes.dex')
PY

echo "== zipalign"
"$BT/zipalign" -f 4 "$OUT/app-unsigned.apk" "$OUT/app-aligned.apk"

echo "== sign"
if [ -n "${ANDROID_KEYSTORE_B64:-}" ] && [ -n "${ANDROID_KEYSTORE_PASS:-}" ]; then
  echo "$ANDROID_KEYSTORE_B64" | base64 -d > "$OUT/release.jks"
  KS="$OUT/release.jks"
  KS_PASS="$ANDROID_KEYSTORE_PASS"
  KEY_ALIAS="${ANDROID_KEY_ALIAS:-fazlaka}"
  echo "signing with the repository keystore (alias $KEY_ALIAS)"
else
  KS="$OUT/fazlaka-test.jks"
  KS_PASS="fazlaka"
  KEY_ALIAS="fazlaka"
  if [ ! -f "$KS" ]; then
    keytool -genkeypair -keystore "$KS" -storepass "$KS_PASS" -keypass "$KS_PASS" \
      -alias "$KEY_ALIAS" -keyalg RSA -keysize 2048 -validity 10000 \
      -dname "CN=Fazlaka Browser, O=Pixel Nile, C=EG" >/dev/null 2>&1
  fi
  echo "signing with a throwaway local key (repository secrets not set)"
fi
"$BT/apksigner" sign \
  --ks "$KS" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" --ks-key-alias "$KEY_ALIAS" \
  --out "$OUT/fazlaka-browser-android.apk" \
  "$OUT/app-aligned.apk"
"$BT/apksigner" verify --print-certs "$OUT/fazlaka-browser-android.apk" | head -4

echo "== done"
ls -la "$OUT/fazlaka-browser-android.apk"
