#!/usr/bin/env bash
set -euo pipefail
umask 077
root=$(pwd)
tools=${TOOLS:-"$root/../.speedtools"}
android=${ANDROID_JAR:-"$tools/android34.jar"}
keydir=${KEYDIR:-"$root/../.cellfloat-signing"}
if [[ "${REQUIRE_EXISTING_KEY:-0}" == 1 ]] && [[ ! -s "$keydir/app.p12" || ! -s "$keydir/pass" ]]; then
 echo "Original signing files unavailable. Check KEYDIR." >&2
 exit 2
fi
mkdir -p "$keydir"
out=$(mktemp -d "$root/../cellbuild.XXXXXXXX")
echo "Output: $out"
mkdir -p "$out/classes" "$out/gen" "$out/dex"
aapt2 compile --dir res -o "$out/res.zip"
manifest=AndroidManifest.xml
extra=()
suffix=""
if [[ "${SIDE_BY_SIDE:-0}" == 1 ]]; then
  manifest="$out/AndroidManifest.xml"
  if [[ "${PREVIEW_SLOT:-1}" == 3 ]]; then
    sed 's/android:label="BMS Float"/android:label="BMS Float Test 3"/' AndroidManifest.xml > "$manifest"
    extra=(--rename-manifest-package cn.cellfloat.monitor.preview3)
  elif [[ "${PREVIEW_SLOT:-1}" == 2 ]]; then
    sed 's/android:label="BMS Float"/android:label="BMS Float Test 2"/' AndroidManifest.xml > "$manifest"
    extra=(--rename-manifest-package cn.cellfloat.monitor.preview2)
  else
    sed 's/android:label="BMS Float"/android:label="BMS Float Test"/' AndroidManifest.xml > "$manifest"
    extra=(--rename-manifest-package cn.cellfloat.monitor.preview)
  fi
  suffix="-test"
fi
aapt2 link -o "$out/resources.apk" -I "$android" --manifest "$manifest" "${extra[@]}" --java "$out/gen" "$out/res.zip"
if command -v javac >/dev/null; then compiler=(javac --release 8); else compiler=(java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -Xlint:-options); fi
"${compiler[@]}" -encoding UTF-8 -classpath "$android" -d "$out/classes" src/*.java "$out/gen/cn/cellfloat/monitor/R.java"
if command -v jar >/dev/null; then jar cf "$out/app.jar" -C "$out/classes" .; else
  java -m jdk.jartool/sun.tools.jar.Main cf "$out/app.jar" -C "$out/classes" .
fi
java -Xmx512m -cp "$tools/r8.jar" com.android.tools.r8.D8 --release --min-api 26 --lib "$android" --output "$out/dex" "$out/app.jar"
python3 - "$out" <<'PY'
from pathlib import Path
import sys,zipfile
p=Path(sys.argv[1])
with zipfile.ZipFile(p/'resources.apk','a') as z:z.write(p/'dex/classes.dex','classes.dex',compress_type=zipfile.ZIP_DEFLATED)
PY
zipalign -f 4 "$out/resources.apk" "$out/aligned.apk"
if [[ ! -f "$keydir/app.p12" ]];then
 python3 -c 'import secrets;print(secrets.token_hex(24))' > "$keydir/pass"
 keytool -genkeypair -storetype PKCS12 -keystore "$keydir/app.p12" -storepass:file "$keydir/pass" -alias cellfloat -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=CellFloat Local'
fi
apk="$out/BMS-Float-0.8.3${suffix}.apk"
apksigner sign --ks "$keydir/app.p12" --ks-pass "file:$keydir/pass" --out "$apk" "$out/aligned.apk"
apksigner verify --verbose --print-certs "$apk"
zipalign -c 4 "$apk"
aapt dump badging "$apk"
sha256sum "$apk"
