#!/usr/bin/env bash
# اختبار تشغيل حقيقي على المحاكي: الأذان (فوري + منبّه مجدول) والتنقّل للخلفيات والساعة.
set -uo pipefail
PKG=com.aistudio.tarteeli.quran
OUT=emulator-out
mkdir -p "$OUT"

echo "== instrumentation on API $(adb shell getprop ro.build.version.sdk | tr -d '\r') =="
gradle :app:connectedPersonalDistAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.AdhanRuntimeTest,com.example.ClockUiDeviceTest \
  --no-daemon --no-configuration-cache 2>&1 | tail -60 | tee "$OUT/connected.txt"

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
echo done
