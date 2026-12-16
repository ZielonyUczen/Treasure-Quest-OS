#!/usr/bin/env bash
set -euo pipefail
mkdir -p qa-evidence
sdkmanager --install "emulator" "system-images;android-34;google_apis;x86_64"
if [[ -e /dev/kvm ]]; then
  sudo chmod a+rw /dev/kvm
else
  echo "KVM unavailable; emulator gate cannot pass" >&2
  exit 1
fi
echo no | avdmanager create avd --force --name tq-ci --package "system-images;android-34;google_apis;x86_64" --device pixel_5
"$ANDROID_HOME/emulator/emulator" -avd tq-ci -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect >qa-evidence/emulator.log 2>&1 &
emu_pid=$!
cleanup() {
  adb logcat -d >qa-evidence/logcat.txt 2>&1 || true
  adb pull /sdcard/Android/data/pl.treasurequest.player/files/qa qa-evidence/screenshots >qa-evidence/screenshot-pull.log 2>&1 || true
  adb emu kill >/dev/null 2>&1 || true
  kill "$emu_pid" 2>/dev/null || true
}
trap cleanup EXIT
timeout 240 adb wait-for-device
booted=0
for i in $(seq 1 120); do
  if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; then booted=1; break; fi
  sleep 2
done
if [[ "$booted" != 1 ]]; then echo "Emulator boot timeout" >&2; exit 1; fi
adb shell input keyevent 82
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
gradle --no-daemon :app:connectedDebugAndroidTest
