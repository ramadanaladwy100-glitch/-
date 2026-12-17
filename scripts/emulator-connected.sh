#!/usr/bin/env bash
# اختبار تشغيل حقيقي على المحاكي: بنثبّت الـAPK وAPK الاختبار بإيدينا وبعدين نشغّل
# am instrument. كده التطبيق بيفضل متثبّت بعد الاختبار، فنقدر نشيل سجلاته الداخلية
# (الأعطال والتشخيص) قبل أي تنظيف.
set -uo pipefail
PKG=com.aistudio.tarteeli.quran
RUNNER=$PKG.test/androidx.test.runner.AndroidJUnitRunner
OUT=emulator-out
mkdir -p "$OUT"
STATUS=0

capture() {
  local tag="$1"
  for f in tarteeli_crash_log tarteeli_fs_diag tarteeli_alarm_errors; do
    adb shell "run-as $PKG cat shared_prefs/$f.xml" > "$OUT/prefs-$tag-$f.xml" 2>/dev/null || true
  done
  adb shell dumpsys media.audio_flinger > "$OUT/audio_flinger-$tag.txt" 2>/dev/null || true
  adb shell dumpsys alarm > "$OUT/alarm-$tag.txt" 2>/dev/null || true
  adb logcat -d > "$OUT/logcat-$tag.txt" 2>/dev/null || true
  echo "captured $tag"
}

echo "== build app + test apk =="
gradle :app:assemblePersonalDebug :app:assemblePersonalDebugAndroidTest --no-daemon --no-configuration-cache 2>&1 | tail -8 | tee "$OUT/build.txt"
APP=$(ls app/build/outputs/apk/personal/debug/*.apk | head -1)
TEST=$(ls app/build/outputs/apk/androidTest/personal/debug/*.apk | head -1)
echo "APP=$APP" | tee "$OUT/artifact.txt"
sha256sum "$APP" | tee -a "$OUT/artifact.txt"
git rev-parse HEAD | tee -a "$OUT/artifact.txt"
adb install -r -g "$APP" | tee -a "$OUT/install.txt"
adb install -r -g "$TEST" | tee -a "$OUT/install.txt"
adb shell dumpsys package "$PKG" | grep -E "versionCode" | head -1 | tee -a "$OUT/artifact.txt"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS || true
adb shell appops set "$PKG" SCHEDULE_EXACT_ALARM allow || true
adb logcat -c

echo "== phase 1: navigation + clock (screen on) =="
adb shell am instrument -w -e class com.example.ClockUiDeviceTest "$RUNNER" 2>&1 | tee "$OUT/instrument-ui.txt"
STATUS=$(( STATUS + ${PIPESTATUS[0]} ))
capture ui

echo "== phase 2: adhan with the screen OFF =="
adb shell input keyevent 26
sleep 3
adb shell dumpsys power | grep -m1 'mWakefulness=' | tr -d '\r' | tee "$OUT/screen-state.txt"
adb shell am instrument -w -e class com.example.AdhanRuntimeTest "$RUNNER" 2>&1 | tee "$OUT/instrument-adhan.txt"
STATUS=$(( STATUS + ${PIPESTATUS[0]} ))
capture adhan

echo "== pull screenshots =="
adb pull "/sdcard/Android/data/$PKG/files" "$OUT/files" 2>&1 | tail -2 || true
ls -la "$OUT/files" 2>/dev/null || true

grep -iE "FATAL EXCEPTION|Process: $PKG" "$OUT"/logcat-*.txt > "$OUT/fatal.txt" || true
echo "status total: $STATUS"
exit $STATUS
