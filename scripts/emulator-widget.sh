#!/usr/bin/env bash
# محاولة إضافة ويدجت الساعة على شاشة المحاكي الرئيسية (launcher).
# كل خطوة بتتصوّر، والفشل مش بيفشّل التشغيل — الهدف نعرف إيه اللي حصل بالظبط.
set -uo pipefail
PKG=com.aistudio.tarteeli.quran
OUT=emulator-out
SHOT() { adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null || true; echo "shot $1"; }

tap_text() {  # tap_text "Widgets"
  local xy
  xy=$(python3 scripts/ui_dump.py find "$1" 2>/dev/null) || return 1
  [ -z "$xy" ] && return 1
  adb shell input tap $xy
  echo "tapped '$1' at $xy"
}

# اللانشر بيعرض اسم التطبيق عربي، فبندور على أكتر من اسم
find_app() {
  local n
  for n in "ترتيلي" "Tarteeli" "ساعة ترتيلي" "ساعة"; do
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

# 1) ضغطة طويلة على مكان فاضي في الشاشة الرئيسية
adb shell input swipe "$CX" "$CY" "$CX" "$CY" 900; sleep 2
SHOT widget-1-longpress
python3 scripts/ui_dump.py list > "$OUT/widget-1-tree.txt" 2>/dev/null || true
cat "$OUT/widget-1-tree.txt" | head -20

# 2) قائمة الشاشة الرئيسية → Widgets
if tap_text "Widgets"; then
  sleep 3; SHOT widget-2-picker
  python3 scripts/ui_dump.py list > "$OUT/widget-2-tree.txt" 2>/dev/null || true
  head -40 "$OUT/widget-2-tree.txt"
  # دور على التطبيق في القائمة
  for i in 1 2 3 4 5 6; do
    if find_app >/dev/null 2>&1; then break; fi
    adb shell input swipe "$CX" "$(( SH * 8 / 10 ))" "$CX" "$(( SH / 4 ))" 300; sleep 2
  done
  SHOT widget-3-app
  python3 scripts/ui_dump.py list > "$OUT/widget-3-tree.txt" 2>/dev/null || true
  head -40 "$OUT/widget-3-tree.txt"
  # 3) الضغط على معاينة الويدجت (لو ظهرت) — بعض اللانشرات بتضيفها بالضغط
  xy=$(find_app 2>/dev/null) || xy=""
  if [ -n "$xy" ]; then
    adb shell input tap $xy; echo "tapped widget entry at $xy"
    sleep 4; SHOT widget-4-after-tap
    adb shell input keyevent KEYCODE_HOME; sleep 3; SHOT widget-5-home
    # 4) لو لسه مفيش، جرّب سحب المعاينة على الشاشة
    if ! adb shell dumpsys appwidget | grep -qi "tarteeli"; then
      adb shell input keyevent KEYCODE_HOME; sleep 2
      adb shell input swipe "$CX" "$CY" "$CX" "$CY" 900; sleep 2
      if tap_text "Widgets"; then
        sleep 3
        for i in 1 2 3 4 5 6; do
          if find_app >/dev/null 2>&1; then break; fi
          adb shell input swipe "$CX" "$(( SH * 8 / 10 ))" "$CX" "$(( SH / 4 ))" 300; sleep 2
        done
        xy=$(find_app 2>/dev/null) || xy=""
        if [ -n "$xy" ]; then
          set -- $xy
          adb shell input draganddrop "$1" "$2" "$CX" "$CY" 1500 2>/dev/null || adb shell input swipe "$1" "$2" "$CX" "$CY" 1500
          sleep 4; adb shell input keyevent KEYCODE_HOME; sleep 3; SHOT widget-6-drag
        fi
      fi
    fi
  fi
fi

# 5) الدليل الموضوعي: هل اللانشر عمل bind لويدجت التطبيق؟
adb shell dumpsys appwidget > "$OUT/widget-appwidget.txt" 2>/dev/null || true
grep -i -A3 "tarteeli" "$OUT/widget-appwidget.txt" | head -30 | tee "$OUT/widget-bound.txt"
SHOT widget-7-final
echo "phase 3 done (best effort)"
