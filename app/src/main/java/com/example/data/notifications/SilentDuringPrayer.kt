package com.example.data.notifications

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * الوضع الصامت أثناء وقت الصلاة: بيسكت إشعارات الموبايل وقت الأذان ويرجّعها بعده.
 * محتاج صلاحية «الوصول لعدم الإزعاج» من النظام؛ من غيرها المفتاح بيبان بس مش بيشتغل.
 */
object SilentDuringPrayer {
    private const val PREFS = "tarteeli_silent_prayer"
    private const val KEY_PREVIOUS = "previous_filter"

    private fun nm(c: Context) = c.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun canUse(c: Context): Boolean = try {
        nm(c)?.isNotificationPolicyAccessGranted == true
    } catch (_: Throwable) {
        false
    }

    fun enabled(c: Context): Boolean = c.getSharedPreferences(NotificationPrefs.PREFS, Context.MODE_PRIVATE)
        .getBoolean("silent_during_prayer", false)

    fun setEnabled(c: Context, on: Boolean) {
        c.getSharedPreferences(NotificationPrefs.PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("silent_during_prayer", on).apply()
    }

    fun openSettings(c: Context) {
        try {
            c.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
        }
    }

    /** بيسكت الإشعارات ويسجّل الحالة القديمة عشان نرجّعها. */
    fun engage(c: Context) {
        if (!enabled(c) || !canUse(c)) return
        val manager = nm(c) ?: return
        try {
            prefs(c).edit().putInt(KEY_PREVIOUS, manager.currentInterruptionFilter).apply()
            manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
            FsDiag.record(c, "silent", "الوضع الصامت اتفعّل")
        } catch (_: Exception) {
        }
    }

    /** يرجّع الإشعارات زي ما كانت. */
    fun release(c: Context) {
        val manager = nm(c) ?: return
        val previous = prefs(c).getInt(KEY_PREVIOUS, -1)
        if (previous < 0) return
        try {
            if (canUse(c)) manager.setInterruptionFilter(previous)
            FsDiag.record(c, "silent", "الوضع الصامت اتفك")
        } catch (_: Exception) {
        } finally {
            prefs(c).edit().remove(KEY_PREVIOUS).apply()
        }
    }
}
