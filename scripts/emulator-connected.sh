#!/usr/bin/env bash
# اختبار تشغيل حقيقي على المحاكي: الأذان (فوري + منبّه مجدول) والتنقّل للخلفيات والساعة.
set -uo pipefail
# أي فشل في الاختبارات لازم يفشّل التشغيل نفسه، مش يعدي بالسكوت
STATUS=0
PKG=com.aistudio.tarteeli.quran
OUT=emulator-out
mkdir -p "$OUT"

capture_app_state() {
  local tag="$1"
  for f in tarteeli_crash_log tarteeli_fs_diag tarteeli_alarm_errors tarteeli_loud_playback; do
    adb shell "run-as $PKG cat shared_prefs/$f.xml" > "$OUT/prefs-$tag-$f.xml" 2>/dev/null || true
  done
  cp -r app/build/reports/androidTests "$OUT/reports-$tag" 2>/dev/null || true
  find app/build/outputs/androidTest-results -name "*.xml" -exec cp {} "$OUT/$tag-" \; 2>/dev/null || true
  adb logcat -d > "$OUT/logcat-$tag.txt" 2>/dev/null || true
  echo "captured $tag"
}


echo "== instrumentation on API $(adb shell getprop ro.build.version.sdk | tr -d '\r') =="
echo "screen state before: $(adb shell dumpsys power | grep -m1 'mWakefulness=' | tr -d '\r')"

echo "-- phase 1: navigation + clock screen (screen on) --"
gradle :app:connectedPersonalDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.ClockUiDeviceTest \
  --no-daemon --no-configuration-cache 2>&1 | tail -40 | tee "$OUT/connected-ui.txt"
STATUS=$(( STATUS + ${PIPESTATUS[0]} ))

capture_app_state ui

echo "-- phase 2: adhan with the screen OFF --"
adb shell input keyevent 26
sleep 3
adb shell dumpsys power | grep -m1 'mWakefulness=' | tr -d '\r' | tee "$OUT/screen-state.txt"
gradle :app:connectedPersonalDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.AdhanRuntimeTest \
  --no-daemon --no-configuration-cache 2>&1 | tail -60 | tee "$OUT/connected-adhan.txt"
STATUS=$(( STATUS + ${PIPESTATUS[0]} ))
capture_app_state adhan
adb shell dumpsys media.audio_flinger > "$OUT/audio_flinger-1.txt" 2>/dev/null || true
sleep 6
adb shell dumpsys media.audio_flinger > "$OUT/audio_flinger-2.txt" 2>/dev/null || true
adb shell dumpsys audio > "$OUT/audio.txt" 2>/dev/null || true

echo "== pull screenshots the tests saved =="
adb pull "/sdcard/Android/data/$PKG/files" "$OUT/files" 2>&1 | tail -3 || true
ls -la "$OUT/files" 2>/dev/null || true

echo "== reports =="
cp -r app/build/reports/androidTests "$OUT/reports" 2>/dev/null || true
find app/build/outputs/androidTest-results -name "*.xml" -exec cp {} "$OUT/" \; 2>/dev/null || true

echo "== logcat =="
adb logcat -d > "$OUT/logcat.txt"
grep -iE "FATAL EXCEPTION|Process: $PKG" "$OUT/logcat.txt" > "$OUT/fatal.txt" || true
cat "$OUT/fatal.txt"
echo "gradle status total: $STATUS"
exit $STATUS
