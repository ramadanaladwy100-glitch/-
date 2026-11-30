package com.example.data.notifications

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.R
import java.util.Calendar

class SalawatReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val test = intent.getBooleanExtra(SalawatScheduler.EXTRA_TEST, false)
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
            val clip = (0 until SalawatScheduler.CLIP_RES.size).random()
            val channelId = if (mode == SalawatPrefs.SOUND_DEFAULT) SalawatScheduler.clipChannel(clip) else SalawatScheduler.channelFor(mode)
            val b = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(phrase)
                .setContentText(rich)
                .setStyle(NotificationCompat.BigTextStyle().bigText(rich))
                .setAutoCancel(true)
                .setContentIntent(contentPi)
            when (mode) {
                SalawatPrefs.SOUND_DEFAULT -> b.setPriority(NotificationCompat.PRIORITY_DEFAULT).setSound(SalawatScheduler.clipUri(context, clip))
                SalawatPrefs.SOUND_VIBRATE -> b.setPriority(NotificationCompat.PRIORITY_LOW)
                    .setVibrate(longArrayOf(0, 250, 150, 250)).setSilent(false)
                else -> b.setPriority(NotificationCompat.PRIORITY_LOW).setSilent(true)
            }
            try {
                NotificationManagerCompat.from(context).notify(301, b.build())
            } catch (_: SecurityException) {
            }
        }
        if (!test) SalawatScheduler.reschedule(context)
    }
}
