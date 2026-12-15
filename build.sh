#!/usr/bin/env bash
set -euo pipefail
umask 077
root=$(pwd)
tools=${TOOLS:-"$root/../.speedtools"}
android="$tools/android34.jar"
keydir=${KEYDIR:-"$root/../.cellfloat-signing"}
mkdir -p "$keydir"
out=$(mktemp -d "$root/../cellbuild.XXXXXXXX")
echo "Output: $out"
mkdir -p "$out/classes" "$out/gen" "$out/dex"
aapt2 compile --dir res -o "$out/res.zip"
aapt2 link -o "$out/resources.apk" -I "$android" --manifest AndroidManifest.xml --java "$out/gen" "$out/res.zip"
javac -encoding UTF-8 --release 8 -classpath "$android" -d "$out/classes" src/*.java "$out/gen/cn/cellfloat/monitor/R.java"
jar cf "$out/app.jar" -C "$out/classes" .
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
apk="$out/CellFloat-0.3.0.apk"
apksigner sign --ks "$keydir/app.p12" --ks-pass "file:$keydir/pass" --out "$apk" "$out/aligned.apk"
apksigner verify --verbose "$apk"
zipalign -c 4 "$apk"
aapt dump badging "$apk"
sha256sum "$apk"
