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
rm -f app/build/outputs/apk/androidTest/personal/debug/*.apk 2>/dev/null || true
VERSION_CODE_OVERRIDE= gradle :app:assemblePersonalDebug :app:assemblePersonalDebugAndroidTest --no-daemon --no-configuration-cache > "$OUT/build-full.txt" 2>&1
BUILD_RC=$?
tail -12 "$OUT/build-full.txt" | tee "$OUT/build.txt"
if [ $BUILD_RC -ne 0 ]; then
  echo "== BUILD FAILED, errors =="
  grep -E "^e: |error:|Unresolved|FAILED" "$OUT/build-full.txt" | head -20 | tee "$OUT/build-errors.txt"
  echo "status total: build failed"
  exit 1
fi
APP=$(ls app/build/outputs/apk/personal/debug/*.apk | head -1)
TEST=$(ls app/build/outputs/apk/androidTest/personal/debug/*.apk | head -1)
if [ -z "${TEST:-}" ]; then echo "no test apk"; exit 1; fi
echo "APP=$APP" | tee "$OUT/artifact.txt"
sha256sum "$APP" | tee -a "$OUT/artifact.txt"
git rev-parse HEAD | tee -a "$OUT/artifact.txt"
adb install -r -g "$APP" | tee -a "$OUT/install.txt"
adb install -r -g "$TEST" | tee -a "$OUT/install.txt"
adb shell dumpsys package "$PKG" | grep -E "versionCode" | head -1 | tee -a "$OUT/artifact.txt"
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS || true

# أول تشغيل بيعرض شاشة دليل وحوار اسم بيغطّوا الواجهة ويمنعوا أي تنقّل في الاختبار.
# بنعلّمهم إنهم اتشافوا قبل ما نفتح التطبيق.
cat > /tmp/tarteeli_guide.xml <<'X'
<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><boolean name="guide_seen" value="true" /></map>
X
cat > /tmp/tarteeli_profile.xml <<'X'
<?xml version="1.0" encoding="utf-8" standalone="yes" ?><map><string name="name">Ramadan</string></map>
X
adb push /tmp/tarteeli_guide.xml /data/local/tmp/tarteeli_guide.xml >/dev/null
adb push /tmp/tarteeli_profile.xml /data/local/tmp/tarteeli_profile.xml >/dev/null
adb shell "run-as $PKG mkdir -p shared_prefs" || true
adb shell "run-as $PKG cp /data/local/tmp/tarteeli_guide.xml shared_prefs/tarteeli_guide.xml" || true
adb shell "run-as $PKG cp /data/local/tmp/tarteeli_profile.xml shared_prefs/tarteeli_profile.xml" || true
adb shell "run-as $PKG ls shared_prefs" | tee "$OUT/onboarding-prefs.txt"
adb shell appops set "$PKG" SCHEDULE_EXACT_ALARM allow || true
adb logcat -c

echo "== phase 1: navigation + clock (screen on) =="
adb shell am instrument -w -e class com.example.ClockUiDeviceTest "$RUNNER" 2>&1 | tee "$OUT/instrument-ui.txt"
grep -q "OK (" "$OUT/instrument-ui.txt" || STATUS=$(( STATUS + 1 ))
capture ui

echo "== phase 1b: round three screens (home countdown, azkar, qibla, khatma) =="
adb shell am instrument -w -e class com.example.RoundThreeDeviceTest "$RUNNER" 2>&1 | tee "$OUT/instrument-roundthree.txt"
grep -q "OK (" "$OUT/instrument-roundthree.txt" || STATUS=$(( STATUS + 1 ))
grep -E "HOME-COUNTDOWN|AZKAR-COUNT|QIBLA-TEXT|KHATMA-TAGS" "$OUT/instrument-roundthree.txt" | tee "$OUT/roundthree-diag.txt" || true
capture roundthree

echo "== phase 1c: qiyam reminder, share ayah as image, qada counter =="
adb shell am instrument -w -e class com.example.RoundFourDeviceTest "$RUNNER" 2>&1 | tee "$OUT/instrument-roundfour.txt"
grep -q "OK (" "$OUT/instrument-roundfour.txt" || STATUS=$(( STATUS + 1 ))
grep -E "QIYAM-|SHARE-IMAGE|QADA " "$OUT/instrument-roundfour.txt" | tee "$OUT/roundfour-diag.txt" || true
capture roundfour

echo "== phase 2: adhan with the screen OFF =="
adb shell input keyevent 26
sleep 3
adb shell dumpsys power | grep -m1 'mWakefulness=' | tr -d '\r' | tee "$OUT/screen-state.txt"

echo "-- scheduled prayer alarms before the trial --"
adb shell dumpsys alarm | grep -c "PRAYER_ALARM" | tee "$OUT/prayer-alarms-before.txt"

echo "-- 2a: trial with exact alarms ALLOWED --"
adb shell appops set "$PKG" SCHEDULE_EXACT_ALARM allow
adb shell am instrument -w -e class com.example.AdhanRuntimeTest#scheduled_alarm_plays_the_adhan "$RUNNER" 2>&1 | tee "$OUT/instrument-trial-exact.txt"
grep -q "OK (" "$OUT/instrument-trial-exact.txt" || STATUS=$(( STATUS + 1 ))
capture trial-exact

echo "-- scheduled prayer alarms after the trial --"
adb shell dumpsys alarm | grep -c "PRAYER_ALARM" | tee "$OUT/prayer-alarms-after.txt"

echo "-- 2a3: real prayer alarm (AlarmManager -> receiver -> service) --"
adb shell am instrument -w -e class com.example.AdhanRuntimeTest#the_real_prayer_alarm_plays_through_the_same_path "$RUNNER" 2>&1 | tee "$OUT/instrument-real-path.txt"
grep -q "OK (" "$OUT/instrument-real-path.txt" || STATUS=$(( STATUS + 1 ))
grep -E "REAL-CLIP" "$OUT/instrument-real-path.txt" | tee "$OUT/clip-real.txt" || true
capture real-path

echo "-- 2a3b: a trial before Dhuhr must not touch the real Dhuhr alarm --"
adb shell am instrument -w -e class com.example.AdhanRuntimeTest#a_trial_before_dhuhr_does_not_touch_the_real_dhuhr_alarm "$RUNNER" 2>&1 | tee "$OUT/instrument-trial-before-dhuhr.txt"
grep -q "OK (" "$OUT/instrument-trial-before-dhuhr.txt" || STATUS=$(( STATUS + 1 ))
grep -E "STATE-BEFORE|STATE-AFTER" "$OUT/instrument-trial-before-dhuhr.txt" | tee "$OUT/dhuhr-state.txt" || true
capture trial-before-dhuhr

echo "-- 2a3c: the real Dhuhr alarm still fires after a trial --"
adb shell am instrument -w -e class com.example.AdhanRuntimeTest#the_real_dhuhr_alarm_still_fires_after_a_trial "$RUNNER" 2>&1 | tee "$OUT/instrument-dhuhr-after-trial.txt"
grep -q "OK (" "$OUT/instrument-dhuhr-after-trial.txt" || STATUS=$(( STATUS + 1 ))
grep -E "DHUHR-AFTER-TRIAL-CLIP" "$OUT/instrument-dhuhr-after-trial.txt" | tee "$OUT/dhuhr-after-trial-clip.txt" || true
capture dhuhr-after-trial

echo "-- 2a4: the trial uses the same voice as the real prayer --"
adb shell am instrument -w -e class com.example.AdhanRuntimeTest#the_trial_uses_the_same_voice_as_the_real_prayer "$RUNNER" 2>&1 | tee "$OUT/instrument-same-voice.txt"
grep -q "OK (" "$OUT/instrument-same-voice.txt" || STATUS=$(( STATUS + 1 ))
grep -E "TRIAL-CLIP|REAL-CLIP" "$OUT/instrument-same-voice.txt" | tee "$OUT/clip-compare.txt" || true
capture same-voice

echo "-- 2a2: immediate button (test now) with the screen OFF --"
adb shell am instrument -w -e class com.example.AdhanRuntimeTest#test_now_starts_the_adhan_audio "$RUNNER" 2>&1 | tee "$OUT/instrument-now.txt"
grep -q "OK (" "$OUT/instrument-now.txt" || STATUS=$(( STATUS + 1 ))
capture now
adb shell am force-stop "$PKG"; sleep 1

echo "-- 2b: trial with exact alarms DENIED (set while the app is stopped) --"
adb shell am force-stop "$PKG"
sleep 2
adb shell appops set "$PKG" SCHEDULE_EXACT_ALARM ignore
adb shell appops get "$PKG" SCHEDULE_EXACT_ALARM | tee "$OUT/exact-alarm-perm-denied.txt"
adb shell am instrument -w -e class com.example.AdhanRuntimeTest#scheduled_trial_works_without_exact_alarm_permission "$RUNNER" 2>&1 | tee "$OUT/instrument-trial-denied.txt"
grep -q "OK (" "$OUT/instrument-trial-denied.txt" || STATUS=$(( STATUS + 1 ))
capture trial-denied
adb shell am force-stop "$PKG"; sleep 1
adb shell appops set "$PKG" SCHEDULE_EXACT_ALARM allow

echo "== phase 5: clock widget inside a real AppWidgetHost (debug build only) =="
adb shell appwidget grantbind --package "$PKG" --user 0 2>&1 | tee "$OUT/appwidget-grantbind.txt"
# نفس مقاس ودقة موبايل المستخدم (720x1600 @ 320dpi) قبل ما نصوّر الويدجت
adb shell wm size 720x1600 | tee "$OUT/wm-size.txt"
adb shell wm density 320 | tee "$OUT/wm-density.txt"
echo "-- home at the user width (720x1600 @320dpi = 360dp) --"
adb shell am instrument -w -e class com.example.RoundThreeDeviceTest#the_home_stays_on_one_line_at_the_user_width "$RUNNER" 2>&1 | tee "$OUT/instrument-home-user-width.txt"
grep -q "OK (" "$OUT/instrument-home-user-width.txt" || STATUS=$(( STATUS + 1 ))
grep -E "HOME-WIDTH|LINE-HEIGHT" "$OUT/instrument-home-user-width.txt" | tee "$OUT/home-user-width-diag.txt" || true
adb logcat -d | grep -E "HOME-WIDTH|LINE-HEIGHT" | tail -6 | tr -d '\r' | tee -a "$OUT/home-user-width-diag.txt"
adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
sleep 2
adb shell am instrument -w -e class com.example.WidgetHostProbeTest "$RUNNER" 2>&1 | tee "$OUT/instrument-widget-host.txt"
grep -q "OK (" "$OUT/instrument-widget-host.txt" || STATUS=$(( STATUS + 1 ))
grep -E "WIDGET-TAP-AT|TOP-AFTER-TAP" "$OUT/instrument-widget-host.txt" | tee "$OUT/widget-host-diag.txt" || true
adb logcat -d | grep -i "WidgetProbe" | tail -8 | tr -d '\r' | tee "$OUT/widget-probe-log.txt"
capture widget-host
adb logcat -d | grep -E "WIDGET-(BIG|SMALL|WIDE)" | tail -8 | tr -d '\r' | tee "$OUT/widget-sizes-diag.txt" || true
echo "== phase 5b: clock widget on the real launcher, real prayer times =="
adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
sleep 1
adb shell am instrument -w -e class com.example.LauncherWidgetTest "$RUNNER" 2>&1 | tee "$OUT/instrument-launcher-widget.txt"
grep -q "OK (" "$OUT/instrument-launcher-widget.txt" || STATUS=$(( STATUS + 1 ))
grep -E "PIN-|LAUNCHER-|SHOT:" "$OUT/instrument-launcher-widget.txt" | tee "$OUT/launcher-widget-diag.txt" || true
adb shell uiautomator dump /sdcard/launcher-ui.xml >/dev/null 2>&1 && adb shell cat /sdcard/launcher-ui.xml | tr -d '\r' > "$OUT/launcher-ui.xml" || true
adb exec-out screencap -p > "$OUT/launcher-widget.png" 2>/dev/null || true
adb shell dumpsys appwidget | grep -E "tarteeli|TarteeliClock|appWidgetId" | head -12 | tr -d '\r' | tee "$OUT/launcher-appwidget.txt" || true
capture launcher
echo "== phase 5c: screen recording of the live widget on the launcher =="
# الويدجت بيتحط على الصفحة الأولى، واللانشر بيرجع لصفحته الافتراضية بعد التست،
# فبنرجّع الصفحة الأولى الأول وبعدين نسجّل
adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
sleep 1
adb shell am instrument -w -e class com.example.LauncherWidgetTest "$RUNNER" > "$OUT/instrument-launcher-widget-recording.txt" 2>&1 || true
sleep 2
adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
sleep 2
adb shell am start -a android.intent.action.MAIN -c android.intent.category.HOME >/dev/null 2>&1 || true
sleep 3
adb shell input keyevent KEYCODE_HOME >/dev/null 2>&1 || true
sleep 2
for _ in 1 2 3; do
  adb shell input swipe 60 900 680 900 >/dev/null 2>&1 || true
  sleep 1
done
adb exec-out screencap -p > "$OUT/launcher-before-recording.png" 2>/dev/null || true
REC_ABS="$(pwd)/$OUT/widget-live.webm"
rm -f "$REC_ABS" 2>/dev/null || true
adb emu screenrecord start --time-limit 15 --bitrate 2000000 "$REC_ABS" 2>&1 | tee -a "$OUT/widget-recording-diag.txt" || true
sleep 9
# دوسة على خط «صلى الله عليه» في ركن الويدجت فوق يمين (محسوب من لقطة الرئيسية بنفس المقاس)
echo "SALAWAT-TAP-AT 480 196" | tee -a "$OUT/widget-recording-diag.txt"
adb shell input tap 480 196 2>&1 | tee -a "$OUT/widget-recording-diag.txt"
sleep 8
adb emu screenrecord stop 2>&1 | tee -a "$OUT/widget-recording-diag.txt" || true
sleep 2
ls -l "$REC_ABS" 2>/dev/null | tee -a "$OUT/widget-recording-diag.txt" || true
if true; then
  echo "fallback: frame sequence" | tee -a "$OUT/widget-recording-diag.txt"
  mkdir -p "$OUT/widget-frames"
  for i in $(seq -w 1 24); do
    adb exec-out screencap -p > "$OUT/widget-frames/f$i.png" 2>/dev/null || true
    if [ "$i" = "09" ]; then adb shell input tap 480 196 >/dev/null 2>&1 || true; fi
  done
fi
capture salawat-after-tap
adb shell wm size reset >/dev/null 2>&1 || true
adb shell wm density reset >/dev/null 2>&1 || true

echo "== phase 5e: cream theme screens at 720x1600 (Itel A50 size) =="
adb shell wm size 720x1600 | tee "$OUT/cream-wm-size.txt"
adb shell wm density 280 | tee "$OUT/cream-wm-density.txt"
adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
sleep 2
adb shell am instrument -w -e class com.example.CreamScreensDeviceTest "$RUNNER" 2>&1 | tee "$OUT/instrument-cream-shots.txt"
adb logcat -d | grep -E "CREAM-SHOT" | tail -12 | tr -d '\r' | tee "$OUT/cream-shots-diag.txt" || true

echo "== phase 5e-2: the same home in landscape =="
# الدوران لوحده مش بيشتغل مع wm size override (اللقطة بتفضل 720x1600)، فبنقلب المقاس نفسه:
# شاشة 1600x720 = نفس اللي المستخدم بيشوفه لما يلف الموبايل بالظبط.
adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
adb shell wm size 1600x720 2>&1 | tee "$OUT/cream-landscape-wm.txt"
adb shell wm density 280 2>&1 | tee -a "$OUT/cream-landscape-wm.txt"
sleep 2
adb shell am start -n "$PKG/com.example.MainActivity" >/dev/null 2>&1 || true
sleep 8
adb exec-out screencap -p > "$OUT/cream-home-landscape.png" 2>/dev/null || true
adb shell dumpsys window displays 2>/dev/null | grep -E "init=|cur=" | head -3 | tr -d '\r' | tee -a "$OUT/cream-landscape-wm.txt" || true
adb shell wm size reset >/dev/null 2>&1 || true
adb shell wm density reset >/dev/null 2>&1 || true

echo "== phase 6: Ramadan iftar/fajr cannon =="
adb shell am instrument -w -e class com.example.RamadanCannonDeviceTest "$RUNNER" 2>&1 | tee "$OUT/instrument-cannon.txt"
grep -q "OK (" "$OUT/instrument-cannon.txt" || STATUS=$(( STATUS + 1 ))
grep -E "CANNON-DIAG" "$OUT/instrument-cannon.txt" | tee "$OUT/cannon-diag.txt" || true
adb shell dumpsys alarm | grep -E "ramadan_cannon" | head -4 | tr -d '\r' | tee "$OUT/cannon-alarms.txt" || true
capture cannon

echo "== phase 7: khatma completion says barak allahu feek =="
adb shell am instrument -w -e class com.example.KhatmaCompletionDeviceTest "$RUNNER" 2>&1 | tee "$OUT/instrument-khatma.txt"
grep -q "OK (" "$OUT/instrument-khatma.txt" || STATUS=$(( STATUS + 1 ))
grep -E "KHATMA-DIAG" "$OUT/instrument-khatma.txt" | tee "$OUT/khatma-diag.txt" || true
capture khatma

echo "== phase 5c: alarm reliability (setAlarmClock, safety alarm, keep-alive) =="
adb shell am instrument -w -e class com.example.AlarmReliabilityDeviceTest "$RUNNER" 2>&1 | tee "$OUT/instrument-alarm-reliability.txt"
grep -q "OK (" "$OUT/instrument-alarm-reliability.txt" || STATUS=$(( STATUS + 1 ))
adb logcat -d | grep -E "ARM-MODES|ARM-COUNT|SAFETY-GUARD|REARM" | tail -12 | tr -d '\r' | tee "$OUT/alarm-reliability-diag.txt" || true
adb shell dumpsys alarm > "$OUT/alarm-dump-before-reboot.txt" 2>/dev/null || true
grep -iE "Alarm Clock|com.aistudio.tarteeli" "$OUT/alarm-dump-before-reboot.txt" | head -25 | tee "$OUT/alarm-clock-proof.txt" || true
echo "-- tarteeli alarms before reboot: $(grep -c 'com.aistudio.tarteeli' "$OUT/alarm-dump-before-reboot.txt")" | tee "$OUT/alarm-after-reboot.txt"
echo "-- reboot: the alarms must come back by themselves, without opening the app --"
adb reboot || true
adb wait-for-device
for i in $(seq 1 60); do
  [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && break
  sleep 3
done
sleep 45
adb shell dumpsys alarm > "$OUT/alarm-dump-after-reboot.txt" 2>/dev/null || true
echo "-- tarteeli alarms after reboot: $(grep -c 'com.aistudio.tarteeli' "$OUT/alarm-dump-after-reboot.txt")" | tee -a "$OUT/alarm-after-reboot.txt"
adb shell "run-as $PKG cat shared_prefs/tarteeli_alarm_api.xml" 2>/dev/null | tr -d '\r' | tee "$OUT/alarm-api-after-reboot.xml" || true

echo "== phase 5d: real store screenshots at 1080x2160 =="
adb shell wm size 1080x2160 | tee "$OUT/store-wm-size.txt"
adb shell wm density 420 | tee "$OUT/store-wm-density.txt"
adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
sleep 2
adb shell am instrument -w -e class com.example.StoreShotDeviceTest "$RUNNER" 2>&1 | tee "$OUT/instrument-store-shots.txt"
adb logcat -d | grep -E "STORE-SHOT" | tail -12 | tr -d '\r' | tee "$OUT/store-shots-diag.txt" || true
adb shell wm size reset >/dev/null 2>&1 || true
adb shell wm density reset >/dev/null 2>&1 || true

echo "== phase 4: install the dist review APK over the installed build =="
DIST=$(ls app/build/outputs/apk/personal/dist/*.apk 2>/dev/null | head -1)
if [ -n "${DIST:-}" ]; then
  echo "DIST=$DIST" | tee "$OUT/dist-info.txt"
  sha256sum "$DIST" | tee -a "$OUT/dist-info.txt"
  # الأساس اللي بيتحدّث فوقه: النسخة + البصمة + التوقيع، قبل أي تثبيت
  adb shell dumpsys package "$PKG" | grep -E "versionCode=|versionName=|signatures=|firstInstallTime|lastUpdateTime" | head -8 | tr -d '\r' | tee "$OUT/version-before-dist.txt"
  adb shell pm path "$PKG" | tr -d '\r' | tee -a "$OUT/version-before-dist.txt"
  adb install -r "$DIST" | tee -a "$OUT/dist-info.txt"
  adb shell dumpsys package "$PKG" | grep -E "versionCode=|versionName=|signatures=|lastUpdateTime" | head -6 | tr -d '\r' | tee "$OUT/version-after-dist.txt"
  adb shell am start -n "$PKG/com.example.MainActivity" > /dev/null 2>&1 || true
  sleep 7
  adb exec-out screencap -p > "$OUT/dist-launch.png" 2>/dev/null || true
  adb shell dumpsys activity activities | grep -m2 -E "topResumedActivity|mResumedActivity" | tr -d '\r' | tee "$OUT/dist-activity.txt"
else
  echo "no dist apk found" | tee "$OUT/dist-info.txt"
fi

echo "== pull screenshots =="
adb pull "/sdcard/Android/data/$PKG/files" "$OUT/files" 2>&1 | tail -2 || true
ls -la "$OUT/files" 2>/dev/null || true

grep -iE "FATAL EXCEPTION|Process: $PKG" "$OUT"/logcat-*.txt > "$OUT/fatal.txt" || true
echo "status total: $STATUS"
exit $STATUS
