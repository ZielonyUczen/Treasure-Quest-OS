#!/usr/bin/env bash
set -euo pipefail
mkdir -p qa-evidence
# avdmanager and emulator must resolve the same absolute AVD home.
export ANDROID_AVD_HOME="$RUNNER_TEMP/tq-avds"
export ANDROID_USER_HOME="$RUNNER_TEMP/tq-android-user"
mkdir -p "$ANDROID_AVD_HOME" "$ANDROID_USER_HOME"
name=tq-ci
serial=emulator-5554
export ANDROID_SERIAL="$serial"
emu="$ANDROID_HOME/emulator/emulator"
emu_pid=""
adb_cmd() { timeout --kill-after=3s 15s adb -s "$serial" "$@"; }
cleanup() {
  local rc=$?
  trap - EXIT
  set +e
  if [[ -n "$emu_pid" ]]; then
    if adb_cmd get-state >qa-evidence/adb-state.txt 2>&1; then
      adb_cmd logcat -d >qa-evidence/logcat.txt 2>&1
      adb_cmd pull /sdcard/Android/data/pl.treasurequest.player/files/qa qa-evidence/screenshots >qa-evidence/screenshot-pull.log 2>&1
      adb_cmd emu kill >/dev/null 2>&1
    fi
    kill "$emu_pid" 2>/dev/null
  fi
  if (( rc != 0 )); then
    echo "::error::Emulator QA failed (exit $rc); see QA reports."
    if [[ -f qa-evidence/emulator.log ]]; then tail -n 100 qa-evidence/emulator.log; fi
  fi
  exit "$rc"
}
trap cleanup EXIT
echo "Installing emulator and API 34 image"
timeout --kill-after=10s 600s sdkmanager --install "emulator" "system-images;android-34;google_apis;x86_64"
if [[ ! -e /dev/kvm ]]; then
  echo "KVM unavailable; emulator gate cannot pass" >&2
  exit 1
fi
sudo chmod a+rw /dev/kvm
"$emu" -accel-check
echo "Creating AVD in $ANDROID_AVD_HOME"
printf 'no\n' | timeout --kill-after=5s 120s avdmanager create avd --force --name "$name" --path "$ANDROID_AVD_HOME/$name.avd" --package "system-images;android-34;google_apis;x86_64" --device pixel_5
ls -la "$ANDROID_AVD_HOME" | tee qa-evidence/avd-directory.txt
"$emu" -list-avds | tee qa-evidence/avd-list.txt
test -f "$ANDROID_AVD_HOME/$name.ini"
grep -Fxq "$name" qa-evidence/avd-list.txt || { echo "AVD not visible to emulator" >&2; exit 1; }
echo "Starting emulator $serial"
"$emu" -avd "$name" -port 5554 -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -accel on >qa-evidence/emulator.log 2>&1 &
emu_pid=$!
timeout --kill-after=3s 20s adb start-server
deadline=$((SECONDS+300))
booted=0
while (( SECONDS < deadline )); do
  if ! kill -0 "$emu_pid" 2>/dev/null; then echo "Emulator exited before boot" >&2; exit 1; fi
  state="$(timeout --kill-after=2s 5s adb -s "$serial" get-state 2>/dev/null || true)"
  if [[ "$state" == "device" ]]; then
    boot="$(timeout --kill-after=2s 5s adb -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
    if [[ "$boot" == "1" ]]; then booted=1; break; fi
  fi
  echo "Boot progress: $SECONDS seconds elapsed; adb=$state"
  sleep 5
done
if [[ "$booted" != 1 ]]; then echo "Emulator boot timeout" >&2; exit 1; fi
echo "Android boot completed"
adb_cmd shell input keyevent 82
adb_cmd shell settings put global window_animation_scale 0
adb_cmd shell settings put global transition_animation_scale 0
adb_cmd shell settings put global animator_duration_scale 0
timeout --kill-after=15s 600s gradle --no-daemon :app:connectedDebugAndroidTest
