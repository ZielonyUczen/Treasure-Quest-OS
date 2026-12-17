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
      adb_cmd shell dumpsys window >qa-evidence/window-after-tests.txt 2>&1
      adb_cmd shell dumpsys activity activities >qa-evidence/activity-after-tests.txt 2>&1
      adb_cmd shell dumpsys power >qa-evidence/power-after-tests.txt 2>&1
      adb_cmd shell dumpsys window policy >qa-evidence/window-policy-after-tests.txt 2>&1
      adb_cmd exec-out screencap -p >qa-evidence/screen-after-tests.png 2>qa-evidence/screen-after-tests.log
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
# Compile instrumentation APK before launching the emulator: concurrent Gradle
# compilation and first-boot SystemUI work caused CPU starvation and a system ANR.
echo "Prebuilding app and instrumentation APKs without an emulator"
timeout --kill-after=15s 600s gradle --no-daemon --max-workers=2 :app:assembleDebug :app:assembleDebugAndroidTest
# Reduce software-rendered pixel count while keeping the phone's logical dp size.
config="$ANDROID_AVD_HOME/$name.avd/config.ini"
test -f "$config"
sed -i -E '/^hw\.lcd\.(width|height|density)[[:space:]]*=/d' "$config"
printf '\nhw.lcd.width=720\nhw.lcd.height=1560\nhw.lcd.density=293\n' >> "$config"
cores=2
if (( $(nproc) >= 6 )); then cores=4; fi
echo "Starting emulator $serial with $cores cores"
"$emu" -avd "$name" -port 5554 -cores "$cores" -memory 3072 -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -accel on >qa-evidence/emulator.log 2>&1 &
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
echo "Android boot completed; waiting for package manager and boot animation"
deadline=$((SECONDS+90))
ready=0
while (( SECONDS < deadline )); do
  if ! kill -0 "$emu_pid" 2>/dev/null; then echo "Emulator exited during readiness checks" >&2; exit 1; fi
  bootanim="$(adb_cmd shell getprop init.svc.bootanim 2>/dev/null | tr -d '\r' || true)"
  package="$(adb_cmd shell pm path android 2>/dev/null | tr -d '\r' || true)"
  if [[ "$bootanim" != "running" && "$bootanim" != "starting" && "$package" == package:* ]]; then ready=1; break; fi
  sleep 3
done
if [[ "$ready" != 1 ]]; then echo "Android services not ready" >&2; exit 1; fi
# Dedicated disposable CI AVD only. Wake it and dismiss the non-secure keyguard.
adb_cmd shell svc power stayon true
adb_cmd shell settings put system screen_off_timeout 1800000
adb_cmd shell input keyevent KEYCODE_WAKEUP
adb_cmd shell wm dismiss-keyguard
adb_cmd shell input keyevent 82
adb_cmd shell settings put global window_animation_scale 0
adb_cmd shell settings put global transition_animation_scale 0
adb_cmd shell settings put global animator_duration_scale 0
adb_cmd shell dumpsys window policy >qa-evidence/window-policy-before-tests.txt
adb_cmd shell dumpsys power >qa-evidence/power-before-tests.txt

# Explicit smoke launch of the APK built in the preceding workflow step.
# A boot property alone does not guarantee that Espresso can interact with the app.
apk=app/build/outputs/apk/debug/app-debug.apk
test -f "$apk"
timeout --kill-after=5s 120s adb -s "$serial" install -r "$apk" | tee qa-evidence/preflight-install.txt
timeout --kill-after=5s 60s adb -s "$serial" shell am start -W -n pl.treasurequest.player/.MainActivity | tee qa-evidence/preflight-launch.txt
deadline=$((SECONDS+60))
focused=0
consecutive=0
while (( SECONDS < deadline )); do
  if ! kill -0 "$emu_pid" 2>/dev/null; then echo "Emulator exited before UI tests" >&2; exit 1; fi
  adb_cmd shell dumpsys window >qa-evidence/window-preflight.txt 2>&1 || true
  grep 'mCurrentFocus=' qa-evidence/window-preflight.txt | tee -a qa-evidence/focus-history.txt || true
  if grep -Eq 'mCurrentFocus=.*pl\.treasurequest\.player/.*MainActivity' qa-evidence/window-preflight.txt; then
    consecutive=$((consecutive+1))
    if (( consecutive >= 5 )); then focused=1; break; fi
  else
    consecutive=0
    adb_cmd shell input keyevent KEYCODE_WAKEUP
    adb_cmd shell wm dismiss-keyguard
  fi
  sleep 2
done
adb_cmd exec-out screencap -p >qa-evidence/screen-preflight.png
if [[ "$focused" != 1 ]]; then echo "::error::Application never acquired window focus in emulator preflight"; exit 1; fi
echo "Application window focus confirmed; starting unchanged integration scenarios"
# Preflight APK and the Gradle instrumentation installer can use different debug
# certificates. Remove only the preflight app from this disposable CI emulator.
adb_cmd shell am force-stop pl.treasurequest.player
timeout --kill-after=5s 60s adb -s "$serial" uninstall pl.treasurequest.player | tee qa-evidence/preflight-uninstall.txt
grep -Fxq Success qa-evidence/preflight-uninstall.txt
# Fail closed if the package still exists; never suppress an uninstall failure.
adb_cmd shell pm list packages pl.treasurequest.player | tr -d '\r' >qa-evidence/packages-after-preflight.txt
if grep -Fxq 'package:pl.treasurequest.player' qa-evidence/packages-after-preflight.txt; then
  echo "::error::Preflight package still installed; refusing conflicting Gradle installation"
  exit 1
fi
timeout --kill-after=15s 600s gradle --no-daemon --max-workers=1 :app:connectedDebugAndroidTest
