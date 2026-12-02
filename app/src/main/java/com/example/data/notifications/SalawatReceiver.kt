package com.example.data.notifications

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.R
import com.example.data.salawat.SalawatClipManager
import java.util.Calendar

class SalawatReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val test = intent.getBooleanExtra(SalawatScheduler.EXTRA_TEST, false)
        SalawatDiag.record(context, "receiver", if (test) "وصل (تجربة)" else "وصل (دوري)")
        if (!test && !SalawatPrefs.isEnabled(context)) return

        // never notify during quiet hours (settings may have changed since scheduling)
        if (test || !SalawatScheduler.isQuiet(context, Calendar.getInstance())) {
            SalawatScheduler.ensureChannels(context)
            val mode = SalawatPrefs.soundMode(context)
            val phrase = SalawatPrefs.selectedPhrases(context).toList().random().let { SalawatPrefs.PHRASES[it] }
            val rich = SalawatPrefs.RICH.random()
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val contentPi = PendingIntent.getActivity(
                context, 301, launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // التسجيل المختار: عشوائي، أو تسجيل مدمج محدد، أو ملف من الموبايل/الإنترنت
            val selection = SalawatPrefs.clipId(context)
            val customClip = if (selection.startsWith("file:")) {
                SalawatClipManager.loadClips(context).firstOrNull { it.id == selection }
            } else null
            val clip = when {
                selection.startsWith("builtin:") ->
                    selection.removePrefix("builtin:").toIntOrNull()?.takeIf { it in SalawatScheduler.CLIP_RES.indices } ?: (0 until SalawatScheduler.CLIP_RES.size).random()
                else -> (0 until SalawatScheduler.CLIP_RES.size).random()
            }
            val playAudio = mode == SalawatPrefs.SOUND_DEFAULT
            SalawatDiag.record(context, "clip", "المختار=$selection، " + (if (customClip != null) "ملف: ${customClip.path} (${java.io.File(customClip.path).length()} بايت)" else "مدمج رقم $clip"))
            // الصوت دايماً من خدمة مقدمة على قناة المنبه؛ الإشعار نفسه صامت حتى لا يتكرر الصوت
            val channelId = when (mode) {
                SalawatPrefs.SOUND_VIBRATE -> SalawatScheduler.CH_VIBRATE
                SalawatPrefs.SOUND_SILENT -> SalawatScheduler.CH_SILENT
                else -> SalawatScheduler.CH_CUSTOM
            }
            val b = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(phrase)
                .setContentText(rich)
                .setStyle(NotificationCompat.BigTextStyle().bigText(rich))
                .setAutoCancel(true)
                .setContentIntent(contentPi)
            when (mode) {
                SalawatPrefs.SOUND_VIBRATE -> b.setPriority(NotificationCompat.PRIORITY_LOW)
                    .setVibrate(longArrayOf(0, 250, 150, 250)).setSilent(false)
                else -> b.setPriority(NotificationCompat.PRIORITY_LOW).setSilent(true)
            }
            val showIt = mode != SalawatPrefs.SOUND_DEFAULT || SalawatPrefs.showNotification(context)
            try {
                if (showIt) NotificationManagerCompat.from(context).notify(301, b.build())
                SalawatDiag.record(context, "notify", "تم")
            } catch (_: SecurityException) {
                SalawatDiag.record(context, "notify", "مرفوض: صلاحية الإشعارات ناقصة")
            }
            if (playAudio) {
                val started = if (customClip != null) SalawatPlayerService.start(context, phrase, path = customClip.path)
                else SalawatPlayerService.start(context, phrase, res = SalawatScheduler.CLIP_RES[clip])
                SalawatDiag.record(context, "service_start", if (started) "تم الطلب" else "فشل: النظام منع تشغيل الخدمة")
            } else {
                SalawatDiag.record(context, "service_start", "لم يُطلب (وضع بدون صوت)")
            }
        }
        if (!test) SalawatScheduler.reschedule(context)
    }
}
