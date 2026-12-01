#!/usr/bin/env bash
set -euo pipefail

export PATH="$HOME/.maestro/bin:$PATH"
mkdir -p maestro-artifacts

if ! command -v maestro >/dev/null 2>&1; then
  echo "Installing Maestro CLI..."
  curl -Ls "https://get.maestro.mobile.dev" | bash
fi
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK..."
adb install -r "$APK"

# Clear logcat buffer before E2E run for strict 0-crash assertion
adb logcat -c

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \))" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "::error::No .maestro/*.yaml flows found! PR #2 requires 3 Maestro E2E flows."
  MAESTRO_EXIT=1
fi

# Collect any screenshots written by takeScreenshot in current dir or debug output
cp -f *.png maestro-artifacts/ 2>/dev/null || true
adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# Capture full logcat and assert zero fatal crashes for our app package
adb logcat -d > maestro-artifacts/logcat.txt || true
CRASH_HITS=$(grep -E "FATAL EXCEPTION|Process: io.appfactory.kerfcraft|ANR in io.appfactory.kerfcraft" maestro-artifacts/logcat.txt || true)
if echo "$CRASH_HITS" | grep -q "io.appfactory.kerfcraft"; then
  echo "::error::Logcat 0-crash assertion FAILED for io.appfactory.kerfcraft!"
  grep -A 25 -E "FATAL EXCEPTION|ANR in io.appfactory.kerfcraft" maestro-artifacts/logcat.txt | head -n 80
  exit 1
fi
echo "PASS: Logcat 0-crash assertion verified for io.appfactory.kerfcraft."

exit $MAESTRO_EXIT
