package com.example

import android.app.Application
import com.example.data.notifications.CrashLog

/**
 * بيثبّت مسجّل الأعطال من أول لحظة تشغيل العملية، مش بعد ما المستخدم يفتح الشاشة.
 * من غيره، لو العملية اشتغلت عشان منبّه أو ويدجت وقفلت، مكنش بيتسجل أي أثر للسبب.
 */
class TarteeliApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            CrashLog.install(this)
        } catch (_: Throwable) {
        }
        // حارس المنبهات: WorkManager كل ١٥ دقيقة + إعادة جدولة فور فتح التطبيق
        com.example.data.notifications.AlarmKeepAlive.schedule(this)
        com.example.data.notifications.AlarmKeepAlive.rearmSoon(this)
        // الخدمة الدائمة: بتخلي العملية حية عشان المنبه يلاقي حاجة تشغّله
        try {
            if (com.example.data.notifications.KeepAliveService.isEnabled(this)) {
                com.example.data.notifications.KeepAliveService.start(this)
            }
        } catch (_: Throwable) {
        }

    }
}
