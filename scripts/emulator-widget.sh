#!/usr/bin/env bash
# إضافة ويدجت الساعة على شاشة المحاكي الرئيسية (Pixel Launcher) بالسحب.
# كل خطوة بتتصوّر، والفشل مش بيفشّل التشغيل — الهدف نعرف إيه اللي حصل بالظبط.
set -uo pipefail
PKG=com.aistudio.tarteeli.quran
OUT=emulator-out
SHOT() { adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null || true; echo "shot $1"; }
BOUND() { adb shell dumpsys appwidget 2>/dev/null | grep -c "appWidgetId=" | tr -d '\r'; }

tap_text() {
  local xy
  xy=$(python3 scripts/ui_dump.py find "$1" 2>/dev/null) || return 1
  [ -z "$xy" ] && return 1
  adb shell input tap $xy
  echo "tapped '$1' at $xy"
}

# اللانشر بيعرض اسم التطبيق عربي
find_app() {
  local n
  for n in "ترتيلي" "Tarteeli"; do
    if python3 scripts/ui_dump.py find "$n" 2>/dev/null; then return 0; fi
  done
  return 1
}

echo "== phase 3: launcher widget (best effort) =="
adb shell wm size | tee "$OUT/widget-screen-size.txt"
SIZE=$(adb shell wm size | tr -d '\r' | grep -o '[0-9]*x[0-9]*' | tail -1)
SW=${SIZE%x*}; SH=${SIZE#*x}
CX=$(( SW / 2 )); CY=$(( SH / 2 ))
echo "screen ${SW}x${SH} center $CX,$CY" | tee -a "$OUT/widget-screen-size.txt"

adb shell am force-stop "$PKG" >/dev/null 2>&1 || true
adb shell input keyevent KEYCODE_HOME; sleep 3
python3 scripts/ui_dump.py save "$OUT/widget-home-tree.xml" 2>/dev/null || true

# 1) ضغطة طويلة على مكان فاضي في الشاشة الرئيسية → قائمة
adb shell input swipe "$CX" "$CY" "$CX" "$CY" 900; sleep 2
SHOT widget-1-longpress
python3 scripts/ui_dump.py list > "$OUT/widget-1-tree.txt" 2>/dev/null || true
head -20 "$OUT/widget-1-tree.txt"

# 2) قائمة الشاشة الرئيسية → Widgets
if tap_text "Widgets"; then
  sleep 3; SHOT widget-2-picker
  python3 scripts/ui_dump.py list > "$OUT/widget-2-tree.txt" 2>/dev/null || true
  for i in 1 2 3 4 5 6; do
    if find_app >/dev/null 2>&1; then break; fi
    adb shell input swipe "$CX" "$(( SH * 8 / 10 ))" "$CX" "$(( SH / 4 ))" 300; sleep 2
  done
  # 3) فتح قائمة ويدجت التطبيق
  xy=$(find_app 2>/dev/null) || xy=""
  if [ -n "$xy" ]; then
    adb shell input tap $xy; echo "opened app widgets at $xy"
    sleep 3; SHOT widget-3-app
    python3 scripts/ui_dump.py list > "$OUT/widget-3-tree.txt" 2>/dev/null || true
    head -30 "$OUT/widget-3-tree.txt"
    # 4) سحب كرت «ساعة ترتيلي» على الشاشة الرئيسية
    wy=$(python3 scripts/ui_dump.py find "ساعة ترتيلي" 2>/dev/null) || wy=""
    if [ -n "$wy" ]; then
      set -- $wy
      SX=$1; SY=$(( $2 - 150 ))
      echo "dragging from $SX,$SY to $CX,$(( SH * 45 / 100 ))"
      adb shell input draganddrop "$SX" "$SY" "$CX" "$(( SH * 45 / 100 ))" 1500 2>/dev/null \
        || adb shell input swipe "$SX" "$SY" "$CX" "$(( SH * 45 / 100 ))" 1500
      sleep 5; SHOT widget-4-drop
      adb shell input keyevent KEYCODE_HOME; sleep 3; SHOT widget-5-home
      # لو مفيش نسخة، جرّب نقطة نزول تانية
      if [ "$(BOUND)" = "0" ]; then
        adb shell input keyevent KEYCODE_HOME; sleep 2
        adb shell input swipe "$CX" "$CY" "$CX" "$CY" 900; sleep 2
        tap_text "Widgets" >/dev/null 2>&1
        sleep 3
        for i in 1 2 3 4 5 6; do
          if find_app >/dev/null 2>&1; then break; fi
          adb shell input swipe "$CX" "$(( SH * 8 / 10 ))" "$CX" "$(( SH / 4 ))" 300; sleep 2
        done
        xy=$(find_app 2>/dev/null) || xy=""
        [ -n "$xy" ] && adb shell input tap $xy && sleep 3
        wy=$(python3 scripts/ui_dump.py find "ساعة ترتيلي" 2>/dev/null) || wy=""
        if [ -n "$wy" ]; then
          set -- $wy
          adb shell input swipe "$1" "$(( $2 - 150 ))" "$CX" "$(( SH * 70 / 100 ))" 1800
          sleep 5; SHOT widget-6-drop2
          adb shell input keyevent KEYCODE_HOME; sleep 3; SHOT widget-6-home
        fi
      fi
    fi
  fi
fi

# 5) الدليل الموضوعي: عدد نسخ الويدجت المضافة فعلًا
adb shell dumpsys appwidget > "$OUT/widget-appwidget.txt" 2>/dev/null || true
echo "bound widget instances: $(BOUND)" | tee "$OUT/widget-bound-count.txt"
grep -E "widgets.size=|appWidgetId=" "$OUT/widget-appwidget.txt" | head -10 | tee "$OUT/widget-bound.txt"
grep -i -B2 -A4 "tarteeli" "$OUT/widget-appwidget.txt" | head -20 | tee -a "$OUT/widget-bound.txt"
SHOT widget-7-final
echo "phase 3 done (best effort)"
