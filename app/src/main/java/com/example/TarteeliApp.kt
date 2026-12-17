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
        // لو التطبيق اتقفل فجأة وقت ما الصوت كان مرفوع، نرجّع صوت الموبايل زي ما كان
        try {
            com.example.data.notifications.LoudPlayback.restoreIfStuck(this)
        } catch (_: Throwable) {
        }
    }
}
