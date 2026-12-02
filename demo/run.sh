set +e
mkdir -p demo-out
APK=$(ls app/build/outputs/apk/debug/*.apk | head -1)
adb install -r "$APK"
adb shell pm grant com.aistudio.tarteeli.quran android.permission.ACCESS_FINE_LOCATION
adb shell pm grant com.aistudio.tarteeli.quran android.permission.ACCESS_COARSE_LOCATION
adb shell monkey -p com.aistudio.tarteeli.quran -c android.intent.category.LAUNCHER 1
sleep 8
adb shell "screenrecord --size 540x1200 --bit-rate 2500000 --time-limit 170 /sdcard/demo.mp4" &
sleep 2
python3 demo/driver.py 2>&1 | tee demo-out/driver.log
sleep 2
adb shell pkill -2 screenrecord
sleep 3
adb pull /sdcard/demo.mp4 demo-out/demo.mp4
mv shots demo-out/shots 2>/dev/null
adb shell uiautomator dump /sdcard/ui.xml; adb pull /sdcard/ui.xml demo-out/last-ui.xml
adb shell dumpsys appwidget | grep -i -A6 "tarteeli" | head -60 > demo-out/appwidget.txt
adb shell pm query-receivers -a android.appwidget.action.APPWIDGET_UPDATE | grep -i tarteeli >> demo-out/appwidget.txt
exit 0
