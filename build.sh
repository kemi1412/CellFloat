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
if [[ "${STUDIO:-0}" == 1 ]]; then
  manifest=StudioManifest.xml
  extra=(--rename-manifest-package cn.cellfloat.studio)
  suffix="-studio"
elif [[ "${SIDE_BY_SIDE:-0}" == 1 ]]; then
  manifest="$out/AndroidManifest.xml"
  cp AndroidManifest.xml "$manifest"
  if [[ "${PREVIEW_SLOT:-1}" == nav ]]; then
    extra=(--rename-manifest-package cn.cellfloat.monitor.navlab)
  elif [[ "${PREVIEW_SLOT:-1}" == 4 ]]; then
    extra=(--rename-manifest-package cn.cellfloat.monitor.preview4)
  elif [[ "${PREVIEW_SLOT:-1}" == 3 ]]; then
    extra=(--rename-manifest-package cn.cellfloat.monitor.preview3)
  elif [[ "${PREVIEW_SLOT:-1}" == 2 ]]; then
    extra=(--rename-manifest-package cn.cellfloat.monitor.preview2)
  else
    extra=(--rename-manifest-package cn.cellfloat.monitor.preview)
  fi
  suffix="-test"
fi
if [[ -n "$suffix" && "$suffix" == "-test" ]]; then
  sed -i "s/cn.cellfloat.monitor.shizuku/${extra[1]}.shizuku/" "$manifest"
fi
mkdir -p "$out/assets/whale"
cp -r assets/notices "$out/assets/"
cp assets/wechat-donation.webp "$out/assets/"
cp assets/whale/{LICENSE.txt,list.txt,51.webp} "$out/assets/whale/"
aapt2 link -A "$out/assets" -o "$out/resources.apk" -I "$android" --manifest "$manifest" "${extra[@]}" --java "$out/gen" "$out/res.zip"
shizu=$(printf ":%s" vendor/shizuku/*.jar)
if command -v javac >/dev/null; then compiler=(javac --release 8); else compiler=(java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -Xlint:-options); fi
source kotlin-env.sh
core_kotlin "$out/classes"
"${compiler[@]}" -encoding UTF-8 -classpath "$out/classes:$stdlib:$android$shizu" -d "$out/classes" src/*.java lite/*.java vendor/opal/*.java "$out/gen/cn/cellfloat/monitor/R.java"
if command -v jar >/dev/null; then jar cf "$out/app.jar" -C "$out/classes" .; else
  java -m jdk.jartool/sun.tools.jar.Main cf "$out/app.jar" -C "$out/classes" .
fi
java -Xmx768m -cp "$tools/r8.jar" com.android.tools.r8.D8 --release --min-api 26 --lib "$android" --output "$out/dex" "$out/app.jar" "$stdlib" vendor/shizuku/*.jar
python3 - "$out" <<'PY'
from pathlib import Path
import sys,zipfile
p=Path(sys.argv[1])
with zipfile.ZipFile(p/'resources.apk','a') as z:
 for dex in sorted((p/'dex').glob('classes*.dex')):z.write(dex,dex.name,compress_type=zipfile.ZIP_DEFLATED)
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
