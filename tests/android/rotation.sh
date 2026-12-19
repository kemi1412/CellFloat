#!/usr/bin/env bash
# Only run against a fresh, disposable preview2 emulator with overlay permission.
set -euo pipefail
serial=${1:?Supply the Android Emulator serial}
device=(adb -s "$serial")
[[ "$serial" == emulator-* && "$("${device[@]}" shell getprop ro.hardware | tr -d '\r')" == ranchu ]] || exit 2
upright=0:9.77631:0.812349
turn() { "${device[@]}" emu sensor set acceleration "$1" </dev/null; }
trap 'turn "$upright" >/dev/null || true' EXIT
turn "$upright"
"${device[@]}" shell am instrument -w -e rotation 1 cn.cellfloat.monitor.preview2.uitest/cn.cellfloat.monitor.ScenesCheck |
(
  passed=0
  while IFS= read -r line || [[ -n "$line" ]]; do
    line=${line%$'\r'}
    printf '%s\n' "$line"
    case "$line" in
      TURN_LEFT) turn 9.77631:0:0.812349 ;;
      TURN_RIGHT) turn -9.77631:0:0.812349 ;;
      TURN_UP|TURN_BACK) turn "$upright" ;;
      *"Android 0.8 scene checks passed"*) passed=1 ;;
      *"INSTRUMENTATION_CODE:"*) [[ "$line" == *"-1" ]] || exit 1 ;;
    esac
  done
  [[ $passed == 1 ]]
)
