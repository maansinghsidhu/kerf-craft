#!/usr/bin/env bash
set -euo pipefail

export PATH="$HOME/.maestro/bin:$PATH"
mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n maestro-artifacts/raw maestro-artifacts/i18n-raw

if ! command -v maestro >/dev/null 2>&1; then
  echo "Installing Maestro CLI..."
  curl -Ls "https://get.maestro.mobile.dev" | bash
fi
maestro --version

APP_ID="io.appfactory.kerfcraft"
APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
echo "Installing $APK..."
adb install -r "$APK"

# Suppress background crash/ANR dialogs and dismiss any Pixel Launcher ANR popup before Maestro starts
adb shell settings put secure show_first_crash_dialog 0 || true
adb shell settings put global anr_show_background 0 || true
adb shell am start -W -n "$APP_ID/.MainActivity" || true
sleep 4
adb shell uiautomator dump /sdcard/uidump.xml >/dev/null 2>&1 || true
if adb shell cat /sdcard/uidump.xml 2>/dev/null | grep -qi "isn't responding"; then
  echo "Dismissing OS ANR dialog before Maestro..."
  COORDS=$(adb shell cat /sdcard/uidump.xml | python3 -c '
import re, sys
xml = sys.stdin.read()
m = re.search(r"text=\"Close app\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", xml)
if m:
    x1, y1, x2, y2 = map(int, m.groups())
    print(f"{(x1+x2)//2} {(y1+y2)//2}")
' || true)
  if [ -n "$COORDS" ]; then
    adb shell input tap $COORDS
    sleep 2
  fi
fi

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
    --test-output-dir maestro-artifacts/raw \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
else
  echo "::error::No .maestro/*.yaml flows found!"
  MAESTRO_EXIT=1
fi

adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# Collect button E2E screenshots wherever Maestro wrote them into maestro-artifacts/buttons/
while IFS= read -r -d '' f; do
  [ -e "$f" ] || continue
  fname=$(basename "$f")
  mv -f "$f" "maestro-artifacts/buttons/${fname#btn_}"
done < <(find maestro-artifacts/raw -type f -name "btn_*.png" -print0 2>/dev/null || true)

# 13-Language Real Emulator Screenshot Sweep
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)
I18N_EXIT=0
if [ "$MAESTRO_EXIT" -eq 0 ]; then
  echo "Starting 13-language visual screenshot sweep..."
  adb shell pm clear "$APP_ID" || true
  for LOCALE in "${LOCALES[@]}"; do
    echo "=== Capturing locale: $LOCALE ==="
    adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
    adb shell am force-stop "$APP_ID"
    maestro test -e "LOCALE=$LOCALE" --test-output-dir maestro-artifacts/i18n-raw .github/scripts/i18n-capture.yaml || {
      echo "::error::i18n capture failed for locale $LOCALE"
      I18N_EXIT=1
    }
    while IFS= read -r -d '' f; do
      [ -e "$f" ] || continue
      fname=$(basename "$f")
      mv -f "$f" "maestro-artifacts/i18n/${fname#i18n_}"
    done < <(find maestro-artifacts/i18n-raw -type f -name "i18n_${LOCALE}_*.png" -print0 2>/dev/null || true)
    LOCALE_CRASH=$(adb logcat -d | grep -E "FATAL EXCEPTION|Process: $APP_ID|ANR in $APP_ID" || true)
    if echo "$LOCALE_CRASH" | grep -q "$APP_ID"; then
      echo "::error::Crash detected in logcat during locale $LOCALE"
      I18N_EXIT=1
    fi
  done
  # Restore default system locale
  adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true
fi

rm -rf maestro-artifacts/raw maestro-artifacts/i18n-raw

# Collect any fallback PNGs and capture final screen
cp -f *.png maestro-artifacts/ 2>/dev/null || true
adb exec-out screencap -p > maestro-artifacts/final-screen.png || true

# Generate contact sheets using Pillow
python3 -c "import PIL" 2>/dev/null || python3 -m pip install --quiet pillow
python3 .github/scripts/make_contact_sheets.py || true

echo "Collected artifacts:"
find maestro-artifacts -maxdepth 3 -type f | sort

# Capture full logcat and assert zero fatal crashes for our app package
adb logcat -d > maestro-artifacts/logcat.txt || true
CRASH_HITS=$(grep -E "FATAL EXCEPTION|Process: $APP_ID|ANR in $APP_ID" maestro-artifacts/logcat.txt || true)
if echo "$CRASH_HITS" | grep -q "$APP_ID"; then
  echo "::error::Logcat 0-crash assertion FAILED for $APP_ID!"
  grep -A 25 -E "FATAL EXCEPTION|ANR in $APP_ID" maestro-artifacts/logcat.txt | head -n 80
  exit 1
fi
echo "PASS: Logcat 0-crash assertion verified for $APP_ID."

if [ "$MAESTRO_EXIT" -ne 0 ] || [ "$I18N_EXIT" -ne 0 ]; then
  exit 1
fi
exit 0
