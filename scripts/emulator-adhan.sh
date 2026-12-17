#!/usr/bin/env bash
# يشغّل الأذان على محاكي أندرويد 14 بنفس المسار الحقيقي ويجمع الدليل.
set -uo pipefail
PKG=com.aistudio.tarteeli.quran
OUT=emulator-out
mkdir -p "$OUT"

echo "== install =="
APK=$(ls app/build/outputs/apk/personal/dist/*.apk | head -1)
echo "APK=$APK"
adb install -r -g "$APK" 2>&1 | tee "$OUT/install.txt"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS || true
adb shell pm list packages | grep -i tarteeli | tee -a "$OUT/install.txt"
adb logcat -c

echo "== launch app =="
adb shell am start -n "$PKG/com.example.MainActivity" 2>&1 | tee "$OUT/launch.txt"
sleep 10
adb exec-out screencap -p > "$OUT/01-app.png"

echo "== adhan now (real receiver path) =="
adb shell am broadcast -n "$PKG/com.example.data.notifications.AdhanReceiver" \
  -a com.example.action.PRAYER_ALARM \
  --es kind adhan --ei req 199 \
  --es title "حان الآن وقت صلاة العصر" --es body "3:30" \
  --es clock "3:30" --es prayer "العصر" 2>&1 | tee "$OUT/broadcast1.txt"
sleep 12
adb exec-out screencap -p > "$OUT/02-adhan-now.png"
adb shell dumpsys activity services "$PKG" > "$OUT/services.txt"
adb shell dumpsys audio > "$OUT/audio.txt"
adb logcat -d > "$OUT/logcat-after-adhan.txt"

echo "== adhan with the phone locked =="
adb shell input keyevent 26
sleep 3
adb shell am broadcast -n "$PKG/com.example.data.notifications.AdhanReceiver" \
  -a com.example.action.PRAYER_ALARM \
  --es kind adhan --ei req 199 \
  --es title "حان الآن وقت صلاة المغرب" --es body "4:54" \
  --es clock "4:54" --es prayer "المغرب" 2>&1 | tee "$OUT/broadcast2.txt"
sleep 14
adb exec-out screencap -p > "$OUT/03-adhan-locked.png"
adb shell dumpsys activity activities > "$OUT/activities.txt"
adb logcat -d > "$OUT/logcat-locked.txt"

echo "== crash check =="
grep -iE "FATAL EXCEPTION|AndroidRuntime.*tarteeli|Process: $PKG" "$OUT/logcat-after-adhan.txt" > "$OUT/fatal.txt" || true
cat "$OUT/fatal.txt"

echo "== clock design screenshot via the app's own screen =="
adb shell am start -n "$PKG/com.example.MainActivity" --es open_more CLOCK 2>&1 | tee -a "$OUT/launch.txt"
sleep 6
adb exec-out screencap -p > "$OUT/04-clock-screen.png"
echo "done"
