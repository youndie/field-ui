#!/usr/bin/env bash
# The sample on the iOS simulator (B-57), oldge-ui's B-41 script adapted: Kotlin/Native links a Mach-O, and a `.app` for
# the simulator is a directory holding it, an `Info.plist` and the kit's fonts. No Xcode project.
#
#   scripts/ios-sample-app.sh install [debug|release]       build, assemble, install (release by default)
#   scripts/ios-sample-app.sh kit [section] [dark|light]    the sample, at a section, in a theme
#   scripts/ios-sample-app.sh show <scene>                  one bench scene
#   scripts/ios-sample-app.sh bench <out dir> <scenes> [rounds] [seconds]
#                                                           the bench, its frames.csv pulled into <out dir>
#   scripts/ios-sample-app.sh shot <file.png>               the simulator's screen
#
# FIELD_SIMULATOR names the device (a name or a UDID); by default the booted one.
set -euo pipefail

cd "$(dirname "$0")/.."

BUNDLE_ID="io.github.youndie.field.sample"
DEVICE="${FIELD_SIMULATOR:-booted}"

install() {
  local kind="${1:-release}" task bin
  case "$kind" in
    release) task=linkReleaseExecutableIosSimulatorArm64; bin=releaseExecutable ;;
    debug) task=linkDebugExecutableIosSimulatorArm64; bin=debugExecutable ;;
    *) echo "install: debug or release" >&2; exit 2 ;;
  esac
  LOCAL=1 ./gradlew -q ":sample:$task" ":field-core:iosSimulatorArm64ProcessResources"
  local exe="sample/build/bin/iosSimulatorArm64/$bin/sample.kexe"
  [ -f "$exe" ] || { echo "no executable at $exe" >&2; exit 1; }
  local app
  app="$(mktemp -d)/FieldSample.app"
  mkdir -p "$app"
  cp "$exe" "$app/FieldSample"
  # The fonts: compose-resources on iOS reads `compose-resources/composeResources/…` out of the bundle; without them the
  # app dies on its first frame naming a font. The assembled directory, so a resource the build lost is missing here too.
  local resources="field-core/build/processedResources/iosSimulatorArm64/main/composeResources"
  [ -d "$resources" ] || { echo "no assembled resources at $resources" >&2; exit 1; }
  mkdir -p "$app/compose-resources"
  cp -R "$resources" "$app/compose-resources/"
  cat > "$app/Info.plist" <<PLIST
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
  <key>CFBundleExecutable</key><string>FieldSample</string>
  <key>CFBundleIdentifier</key><string>$BUNDLE_ID</string>
  <key>CFBundleName</key><string>field-ui</string>
  <key>CFBundlePackageType</key><string>APPL</string>
  <key>CFBundleShortVersionString</key><string>1.0</string>
  <key>CFBundleVersion</key><string>1</string>
  <key>LSRequiresIPhoneOS</key><true/>
  <key>UIDeviceFamily</key><array><integer>1</integer></array>
  <key>MinimumOSVersion</key><string>15.0</string>
  <!-- Compose Multiplatform refuses to start without it (a sanity check on the main queue, no window). -->
  <key>CADisableMinimumFrameDurationOnPhone</key><true/>
  <!-- Without a launch screen iOS runs the app letterboxed, in a legacy screen's canvas. -->
  <key>UILaunchScreen</key><dict/>
</dict>
</plist>
PLIST
  xcrun simctl install "$DEVICE" "$app"
  rm -rf "$(dirname "$app")"
  echo "installed $kind"
}

launch() {
  xcrun simctl launch --terminate-running-process "$DEVICE" "$BUNDLE_ID" "$@" >/dev/null
}

case "${1:-}" in
  install) install "${2:-release}" ;;
  kit) launch -section "${2:-Actions}" -theme "${3:-dark}" ;;
  show) launch -show "${2:?scene}" ;;
  bench)
    out="${2:?out dir}"; scenes="${3:?scenes}"; rounds="${4:-5}"; seconds="${5:-10}"
    mkdir -p "$out"
    data="$(xcrun simctl get_app_container "$DEVICE" "$BUNDLE_ID" data)"
    rm -f "$data/Documents/DONE" "$data/Documents/frames.csv" "$data/Documents/waits.csv"
    launch -bench "$scenes" -rounds "$rounds" -seconds "$seconds"
    n=$(($(tr ',' '\n' <<<"$scenes" | wc -l) * rounds * (seconds + 2) + 60))
    for _ in $(seq "$n"); do [ -f "$data/Documents/DONE" ] && break; sleep 1; done
    [ -f "$data/Documents/DONE" ] || { echo "no DONE within $n s" >&2; exit 1; }
    cp "$data/Documents/frames.csv" "$out/frames.csv"
    cp "$data/Documents/waits.csv" "$out/waits.csv"
    xcrun simctl terminate "$DEVICE" "$BUNDLE_ID" || true
    echo "frames.csv into $out"
    ;;
  shot) xcrun simctl io "$DEVICE" screenshot "${2:?file.png}" >/dev/null ;;
  *) sed -n '2,13p' "$0"; exit 2 ;;
esac
