package com.example.data.more

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * يفتح خرائط جوجل على مساجد قريبة من مكان المستخدم، من غير أي مفتاح API ومن غير أي حساب دفع.
 * الأول بيجرّب تطبيق الخرائط مباشرة، ولو مش موجود بيفتح لينك الخرائط في المتصفح.
 */
object NearbyMosques {

    fun open(context: Context) {
        val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode("مساجد قريبة")))
        geo.setPackage("com.google.android.apps.maps")
        if (tryOpen(context, geo)) return

        val browser = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode("mosques near me"))
        )
        if (tryOpen(context, browser)) return

        val anyMaps = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode("mosques near me")))
        tryOpen(context, anyMaps)
    }

    private fun tryOpen(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (t: Throwable) {
            false
        }
    }
}
