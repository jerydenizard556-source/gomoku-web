#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p device-evidence
adb shell wm size 1080x1920 >/dev/null
adb shell wm density 440 >/dev/null
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
set +e
adb shell am instrument -w -r com.flashdengames.app.preview.test/com.flashdengames.preview.PreviewSmokeInstrumentation | tee device-evidence/device-results.txt
instrument_status=${PIPESTATUS[0]}
set -e
for f in flash-preview-screen.jpg flash-preview-login.jpg flash-preview-final.jpg flash-preview-failure.jpg; do
  if adb shell run-as com.flashdengames.app.preview test -f "files/$f"; then
    adb exec-out run-as com.flashdengames.app.preview cat "files/$f" >"device-evidence/$f"
  fi
done
test "$instrument_status" -eq 0
grep -q '^INSTRUMENTATION_RESULT: flash_validation=PASS' device-evidence/device-results.txt
