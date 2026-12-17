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
  # 3) فتح قائمة ويدجت التطبيق: بنضغط نص الصف، ولو الشاشة ما اتغيّرتش بنضغط نص الصف نفسه (x = نص العرض)
  xy=$(find_app 2>/dev/null) || xy=""
  if [ -n "$xy" ]; then
    set -- $xy
    adb shell input tap "$CX" "$2"; echo "opened app widgets at $CX,$2"
    sleep 6; SHOT widget-3-app
    if python3 scripts/ui_dump.py find "ترتيلي" >/dev/null 2>&1; then
      # لسه في قائمة التطبيقات — نضغط تاني على مركز الصف
      adb shell input tap "$CX" "$2"; echo "retried tap at $CX,$2"; sleep 6; SHOT widget-3b-app
    fi
    python3 scripts/ui_dump.py list > "$OUT/widget-3-tree.txt" 2>/dev/null || true
    head -30 "$OUT/widget-3-tree.txt"
    # 4) سحب كرت «ساعة ترتيلي» على الشاشة الرئيسية.
    # نصوص كروت المعاينة مش موجودة في شجرة الواجهة، فبنسحب من مكان الكرت التاني بالهندسة
    # (الأول = «الساعة الإسلامية»، التاني = «ساعة ترتيلي») ونسجّل الشجرة كلها للتشخيص.
    python3 scripts/ui_dump.py all > "$OUT/widget-4-all.txt" 2>/dev/null || true
    head -40 "$OUT/widget-4-all.txt"
    python3 scripts/ui_dump.py cards > "$OUT/widget-cards.txt" 2>/dev/null || true
    cat "$OUT/widget-cards.txt"
    read -r CIDX CX2 CY2 CDIM < <(awk '$1==1 {print $1, $2, $3, $4; exit}' "$OUT/widget-cards.txt")
    DX=${CX2:-$CX}; DY=${CY2:-$(( SH * 90 / 100 ))}
    echo "dragging from $DX,$DY (card #${CIDX:-none} $CDIM) to $CX,$(( SH * 45 / 100 ))"
    adb shell input draganddrop "$DX" "$DY" "$CX" "$(( SH * 45 / 100 ))" 1800 2>/dev/null \
      || adb shell input swipe "$DX" "$DY" "$CX" "$(( SH * 45 / 100 ))" 1800
    sleep 6; SHOT widget-4-drop
    adb shell input keyevent KEYCODE_BACK > /dev/null 2>&1 || true
    sleep 1; adb shell input keyevent KEYCODE_HOME; sleep 4; SHOT widget-5-home
    echo "bound after drag: $(BOUND)" | tee "$OUT/widget-bound-after-drag.txt"
  fi
fi

# 5) الدليل الموضوعي: عدد نسخ الويدجت المضافة فعلًا
adb shell dumpsys appwidget > "$OUT/widget-appwidget.txt" 2>/dev/null || true
echo "bound widget instances: $(BOUND)" | tee "$OUT/widget-bound-count.txt"
grep -E "widgets.size=|appWidgetId=" "$OUT/widget-appwidget.txt" | head -10 | tee "$OUT/widget-bound.txt"
grep -i -B2 -A4 "tarteeli" "$OUT/widget-appwidget.txt" | head -20 | tee -a "$OUT/widget-bound.txt"
SHOT widget-7-final
echo "phase 3 done (best effort)"
