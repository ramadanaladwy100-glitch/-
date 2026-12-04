package com.example.data.notifications

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * الشاشة الكاملة للأذان تحتاج إذن خاص من أندرويد 14: "الإشعارات بملء الشاشة".
 * من غيره النظام بيحوّل الشاشة الكاملة لإشعار عادي، وده اللي بيخلي الصوت بس هو اللي يظهر.
 */
object FullScreenAdhan {

    fun canUse(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 34) return true
        return try {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm?.canUseFullScreenIntent() ?: false
        } catch (t: Throwable) {
            false
        }
    }

    fun notificationsEnabled(context: Context): Boolean {
        return try {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm?.areNotificationsEnabled() ?: true
        } catch (t: Throwable) {
            true
        }
    }

    /** يفتح إعدادات النظام على صفحة السماح بالإشعارات بملء الشاشة لهذا التطبيق. */
    fun openSettings(context: Context) {
        val candidates = mutableListOf<Intent>()
        if (Build.VERSION.SDK_INT >= 34) {
            candidates.add(
                Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:${context.packageName}")
                )
            )
        }
        candidates.add(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        candidates.add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
        for (intent in candidates) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Throwable) {
            }
        }
    }
}
