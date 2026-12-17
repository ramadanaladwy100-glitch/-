#!/usr/bin/env bash
# نسخة بتستخدم أزرار التطبيق نفسه: «اختبار الأذان الآن» و«اختبار الأذان بعد ٢٠ ثانية (اقفل الشاشة)»
set -uo pipefail
PKG=com.aistudio.tarteeli.quran
OUT=emulator-out
mkdir -p "$OUT"

tap_text() {
  local needle="$1"
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1 || true
  local coords
  coords=$(python3 - "$needle" <<'PY'
import sys, re
needle = sys.argv[1]
try:
    xml = open('/tmp/ui.xml', encoding='utf-8').read()
except Exception:
    sys.exit(0)
for m in re.finditer(r'<node[^>]*>', xml):
    tag = m.group(0)
    t = re.search(r'text="([^"]*)"', tag)
    if t and needle in t.group(1):
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        if b:
            x1, y1, x2, y2 = map(int, b.groups())
            print((x1 + x2) // 2, (y1 + y2) // 2)
            break
PY
)
  if [ -n "${coords:-}" ]; then
    adb shell input tap $coords
    echo "TAPPED '$needle' at $coords"
  else
    echo "NOT FOUND: '$needle'"
  fi
}

echo "== install =="
APK=$(ls app/build/outputs/apk/personal/dist/*.apk | head -1)
echo "APK=$APK" | tee "$OUT/artifact.txt"
sha256sum "$APK" | tee -a "$OUT/artifact.txt"
git rev-parse HEAD | tee -a "$OUT/artifact.txt"
adb install -r -g "$APK" 2>&1 | tee "$OUT/install.txt"
adb shell dumpsys package "$PKG" | grep -E "versionCode|versionName" | head -3 | tee -a "$OUT/artifact.txt"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS || true
# إذن المنبهات الدقيقة (SCHEDULE_EXACT_ALARM) افتراضيًا مرفوض على أندرويد ١٤ لحد ما المستخدم يسمح
adb shell appops set "$PKG" SCHEDULE_EXACT_ALARM allow || true
adb shell appops get "$PKG" SCHEDULE_EXACT_ALARM | tee "$OUT/exact-alarm-perm.txt"
# شاشة الدليل أول فتح بتمنع الوصول للواجهة؛ بنعلّمها إنها اتشافت بدل ما نضغط خطوات
adb root >/dev/null 2>&1 || true
sleep 2
adb shell "mkdir -p /data/data/$PKG/shared_prefs" 2>/dev/null || true
adb shell "printf '%s' '<?xml version=\"1.0\" encoding=\"utf-8\" standalone=\"yes\" ?><map><boolean name=\"guide_seen\" value=\"true\" /></map>' > /data/data/$PKG/shared_prefs/tarteeli_guide.xml" 2>/dev/null || true
adb shell "cat /data/data/$PKG/shared_prefs/tarteeli_guide.xml" | tee "$OUT/guide-pref.txt"
adb logcat -c

echo "== first-run name dialog =="
adb shell uiautomator dump /sdcard/ui0.xml >/dev/null 2>&1 || true
adb pull /sdcard/ui0.xml "$OUT/ui-first.xml" >/dev/null 2>&1 || true
if grep -q "اسمك" "$OUT/ui-first.xml" 2>/dev/null; then
  echo "name dialog present, filling it"
  tap_text "اسمك" | tee "$OUT/tap-name.txt"
  adb shell input text "Ramadan"
  sleep 1
  tap_text "ابدأ" | tee -a "$OUT/tap-name.txt"
  sleep 4
  adb exec-out screencap -p > "$OUT/08-after-name.png"
fi

echo "== more grid (entry points) =="
adb shell am start -n "$PKG/com.example.MainActivity" --es open_tab MORE >/dev/null 2>&1
sleep 6
# نقفل شاشة الدليل وإنذار التحديث قبل أي اختبار
for t in "تخطي" "لاحقًا" "التالي"; do tap_text "$t"; sleep 2; done
tap_text "لاحقًا"; sleep 1
adb exec-out screencap -p > "$OUT/09-after-overlays.png"
adb shell input swipe 540 1600 540 500 300; sleep 1
adb shell input swipe 540 1600 540 500 300; sleep 2
adb exec-out screencap -p > "$OUT/10-more-grid.png"

echo "== clock screen from the app =="
adb shell am start -n "$PKG/com.example.MainActivity" --es open_more CLOCK >/dev/null 2>&1
sleep 6
adb exec-out screencap -p > "$OUT/11-clock-screen.png"

echo "== adhan now via the app button =="
adb shell am start -n "$PKG/com.example.MainActivity" --es open_tab ADHAN >/dev/null 2>&1
sleep 6
adb shell input swipe 540 1700 540 400 300; sleep 1
adb shell input swipe 540 1700 540 400 300; sleep 1
adb shell input swipe 540 1700 540 400 300; sleep 2
adb exec-out screencap -p > "$OUT/12-adhan-tab.png"
adb shell uiautomator dump /sdcard/ui1.xml >/dev/null 2>&1; adb pull /sdcard/ui1.xml "$OUT/ui-adhan.xml" >/dev/null 2>&1 || true
tap_text "اختبار الأذان الآن" | tee "$OUT/tap1.txt"
sleep 12
adb exec-out screencap -p > "$OUT/13-adhan-now.png"
adb shell dumpsys activity services "$PKG" > "$OUT/services-now.txt"
adb shell dumpsys audio > "$OUT/audio-now.txt"
adb shell dumpsys media.audio_flinger > "$OUT/audio_flinger-now.txt" 2>/dev/null || true
adb logcat -d > "$OUT/logcat-now.txt"

echo "== scheduled adhan in 20s with the screen off (app button) =="
adb shell input keyevent 4; sleep 1
adb shell am start -n "$PKG/com.example.MainActivity" --es open_tab ADHAN >/dev/null 2>&1
sleep 5
adb shell input swipe 540 1700 540 400 300; sleep 1
adb shell input swipe 540 1700 540 400 300; sleep 1
adb shell input swipe 540 1700 540 400 300; sleep 2
tap_text "اختبار الأذان بعد" | tee "$OUT/tap2.txt"
adb shell dumpsys alarm > "$OUT/alarm-before.txt"
adb shell dumpsys alarm | grep -iE "tarteeli|PRAYER_ALARM" | head -10 | tee "$OUT/pending-alarm.txt"
echo "scheduled at $(date -u +%H:%M:%S)Z, screen goes off now" | tee "$OUT/timing.txt"
sleep 2
adb shell input keyevent 26   # screen off
sleep 35
echo "checked at $(date -u +%H:%M:%S)Z (waited 35s for the 20s alarm + margin)" | tee -a "$OUT/timing.txt"
sleep 6
adb shell dumpsys media.audio_flinger > "$OUT/audio_flinger-locked-a.txt" 2>/dev/null || true
sleep 8
adb shell dumpsys media.audio_flinger > "$OUT/audio_flinger-locked-b.txt" 2>/dev/null || true
adb exec-out screencap -p > "$OUT/14-locked-after-20s.png"
adb shell dumpsys activity services "$PKG" > "$OUT/services-locked.txt"
adb shell dumpsys media.audio_flinger > "$OUT/audio_flinger-locked.txt" 2>/dev/null || true
adb shell dumpsys activity activities > "$OUT/activities-locked.txt"
adb logcat -d > "$OUT/logcat-locked.txt"
adb shell input keyevent 26; sleep 1
adb shell input keyevent 82; sleep 2
adb exec-out screencap -p > "$OUT/15-after-unlock.png"

echo "== fatal check =="
grep -iE "FATAL EXCEPTION|Process: $PKG" "$OUT"/logcat-*.txt > "$OUT/fatal.txt" || true
cat "$OUT/fatal.txt"
echo done
