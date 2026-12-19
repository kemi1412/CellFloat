#!/usr/bin/env bash
# Build only the separate instrumentation APK against an already compiled preview2 build.
set -euo pipefail
umask 077
project=$(pwd)
app=${1:?Supply the output directory of the preview2 build}
tools=${TOOLS:-"$project/../.speedtools"}
android=${ANDROID_JAR:-"$tools/android34.jar"}
dir=${KEYDIR:?KEYDIR must match the preview2 test package}
test -s "$dir/app.p12" && test -s "$dir/pass" || exit 2
out=$(mktemp -d "$project/../uicheck.XXXXXXXX")
echo "Output: $out"
mkdir -p "$out"/{classes,dex}
aapt2 link -o "$out/res.apk" -I "$android" --manifest tests/android/AndroidManifest.xml
if command -v javac >/dev/null; then compiler=(javac --release 8); else compiler=(java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -Xlint:-options); fi
"${compiler[@]}" -encoding UTF-8 -classpath "$android:$app/classes" -d "$out/classes" tests/android/*.java
java -m jdk.jartool/sun.tools.jar.Main cf "$out/test.jar" -C "$out/classes" .
java -cp "$tools/r8.jar" com.android.tools.r8.D8 --release --min-api 26 --lib "$android" --classpath "$app/app.jar" --output "$out/dex" "$out/test.jar"
(cd "$out/dex" && zip -q "$out/res.apk" classes.dex)
zipalign -f 4 "$out/res.apk" "$out/aligned.apk"
apksigner sign --ks "$dir/app.p12" --ks-pass "file:$dir/pass" --out "$out/check.apk" "$out/aligned.apk"
apksigner verify "$out/check.apk"
