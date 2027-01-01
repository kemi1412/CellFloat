#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
umask 077
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
bt=${BUILD_TOOLS_DIR:-"$sdk/build-tools/34.0.0"}
export ANDROID_JAR=${ANDROID_JAR:-"$sdk/platforms/android-34/android.jar"}
export PATH="$bt:$PATH"
for cmd in java keytool python3 aapt aapt2 zipalign apksigner; do command -v "$cmd" >/dev/null || { echo "Missing $cmd"; exit 1; }; done
[ -s "$ANDROID_JAR" ] || { echo 'Set ANDROID_HOME or ANDROID_JAR (API 34)'; exit 1; }
export TOOLS=${TOOLS:-"$HOME/.cache/cellfloat/r8-8.3.37"}
if [[ ! -s "$TOOLS/r8.jar" ]]; then
  mkdir -p "$TOOLS"
  tmp=$(mktemp "$TOOLS/r8.XXXXXX")
  trap 'unlink "$tmp" 2>/dev/null || true' EXIT
  curl -fLSs --retry 2 https://storage.googleapis.com/r8-releases/raw/8.3.37/r8.jar -o "$tmp"
  echo "900dfbc649519969fc5a4c7520d6b7355338e565fa1249874e0190b8d61b1199  $tmp" | sha256sum -c -
  mv "$tmp" "$TOOLS/r8.jar"
  trap - EXIT
fi
unset SIDE_BY_SIDE STUDIO PREVIEW_SLOT
case "${1:-test4}" in
  test4) export SIDE_BY_SIDE=1 PREVIEW_SLOT=4;;
  diy) export STUDIO=1;;
  *) echo "Usage: bash migrate-build.sh [test4|diy]"; exit 1;;
esac
if [[ -z "${KEYDIR:-}" ]]; then
 export KEYDIR="$HOME/.cellfloat-dev-signing"
 echo "Development signing only. Do not overwrite an installation signed by a different key."
else
 export REQUIRE_EXISTING_KEY=1
fi
bash build.sh
