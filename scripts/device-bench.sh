#!/usr/bin/env bash
# B-57: the device pass on the attached phone (docs/backlog/B-57-device-pass.md).
#
#   scripts/device-bench.sh install                      build the release, install it, compile speed-profile
#   scripts/device-bench.sh run <out dir> [rounds] [s] [scenes]
#                                                        the frame benchmark's scenes (all eight, or a comma-separated
#                                                        subset); logs pulled into <out dir>
#   scripts/device-bench.sh kit [section] [dark|light]   the whole sample on the phone, to walk by finger
#   scripts/device-bench.sh shot <file.png>              the phone's screen, as it is
#   scripts/device-bench.sh show <scene>                 one bench scene on screen, for a look
#   scripts/device-bench.sh stop                         takes the activity down
set -euo pipefail

PKG=io.github.youndie.field.bench
ACT="$PKG/io.github.youndie.field.bench.android.BenchActivity"
ADB="${ADB:-$HOME/Library/Android/sdk/platform-tools/adb}"
FILES="/sdcard/Android/data/$PKG/files"

wait_done() {
  local deadline=$(($(date +%s) + $1))
  while [ "$(date +%s)" -lt "$deadline" ]; do
    if "$ADB" logcat -d -s FieldBench:I | grep -q DONE; then return 0; fi
    sleep 5
  done
  echo "no DONE within $1 s" >&2
  return 1
}

start() {
  "$ADB" logcat -c
  "$ADB" shell input keyevent KEYCODE_WAKEUP
  "$ADB" shell am force-stop "$PKG"
  "$ADB" shell am start -n "$ACT" "$@"
}

commit() {
  local c
  c="$(git rev-parse --short HEAD)"
  [ -z "$(git status --short)" ] || c="$c-dirty"
  echo "$c"
}

case "${1:-}" in
  install)
    ./gradlew :bench-android:assembleRelease -q
    "$ADB" install -r bench-android/build/outputs/apk/release/bench-android-release.apk
    "$ADB" shell cmd package compile -m speed-profile -f "$PKG"
    ;;
  run)
    out="$2"
    rounds="${3:-5}"
    seconds="${4:-10}"
    mkdir -p "$out"
    scenes="${5:-}"
    if [ -n "$scenes" ]; then
      start --es mode bench --es commit "$(commit)" --ei rounds "$rounds" --ei seconds "$seconds" --es scenes "$scenes"
      n=$(tr ',' '\n' <<<"$scenes" | wc -l)
    else
      start --es mode bench --es commit "$(commit)" --ei rounds "$rounds" --ei seconds "$seconds"
      n=8
    fi
    # A second of settling each.
    wait_done $((rounds * n * (seconds + 2) + 120))
    for f in scenes.csv metrics.csv; do "$ADB" pull "$FILES/$f" "$out/$f"; done
    ;;
  kit)
    start --es mode kit --es section "${2:-Actions}" --es theme "${3:-dark}"
    ;;
  shot)
    "$ADB" exec-out screencap -p > "$2"
    ;;
  show)
    start --es mode show --es scene "$2"
    ;;
  stop)
    "$ADB" shell am force-stop "$PKG"
    ;;
  *)
    sed -n 2,10p "$0"
    exit 2
    ;;
esac
