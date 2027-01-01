#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p device-evidence
adb shell wm size 1080x1920
adb shell wm density 440
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r com.flashdengames.app.test/com.flashdengames.app.PlaySmokeInstrumentation | tee device-evidence/device-results.txt
for f in flash-preview-screen.jpg flash-preview-login.jpg flash-preview-final.jpg flash-preview-premium.jpg flash-preview-failure.jpg; do
 if adb shell run-as com.flashdengames.app test -f "files/$f"; then
  adb exec-out run-as com.flashdengames.app cat "files/$f" >"device-evidence/$f"
 fi
done
grep -q '^INSTRUMENTATION_RESULT: flash_validation=PASS' device-evidence/device-results.txt
