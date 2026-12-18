package com.example.debug

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Point
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import com.example.R
import com.example.data.more.TarteeliClockWidgetProvider

/**
 * شاشة تشخيص في البناء التجريبي بس: بتحط ويدجت «الساعة الإسلامية» جوه AppWidgetHost حقيقي،
 * عشان نتأكد إن الشكل (والميدالية اللي جواه) بيترسموا فعلًا. مش بديل عن الشاشة الرئيسية.
 */
class WidgetHostProbeActivity : Activity() {

    private var host: AppWidgetHost? = null
    private var hostView: AppWidgetHostView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // نشيل حشوة النافذة الافتراضية عشان الويدجت ياخد مقاسه الحقيقي بالظبط (320x213dp)
        try {
            window.setFlags(
                android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            )
            window.decorView.setPadding(0, 0, 0, 0)
        } catch (_: Throwable) {
        }
        val root = FrameLayout(this)
        root.setPadding(0, 0, 0, 0)
        root.setBackgroundColor(0xFF06110D.toInt())
        setContentView(root)

        val mgr = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, TarteeliClockWidgetProvider::class.java)
        val h = AppWidgetHost(this, HOST_ID)
        host = h
        h.startListening()
        val id = h.allocateAppWidgetId()
        val allowed = try {
            mgr.bindAppWidgetIdIfAllowed(id, provider)
        } catch (t: Throwable) {
            Log.e("WidgetProbe", "bind threw", t)
            false
        }
        Log.i("WidgetProbe", "appWidgetId=$id bound=$allowed provider=$provider")
        if (!allowed) {
            root.addView(TextView(this).apply { text = "bind refused (id=$id)" })
            return
        }
        val info = mgr.getAppWidgetInfo(id)
        val view = h.createView(this, id, info)
        hostView = view
        val d = resources.displayMetrics.density
        val wDp = intent.getIntExtra("w_dp", 320)
        val hDp = intent.getIntExtra("h_dp", 213)
        val w = (wDp * d).toInt()
        val hh = (hDp * d).toInt()
        root.addView(view, FrameLayout.LayoutParams(w, hh))
        val opts = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, wDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, wDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, hDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, hDp)
        }
        view.updateAppWidgetOptions(opts)
        mgr.updateAppWidgetOptions(id, opts)

        try {
            sendBroadcast(
                Intent(this, TarteeliClockWidgetProvider::class.java)
                    .setAction(TarteeliClockWidgetProvider.ACTION_REFRESH)
            )
        } catch (_: Throwable) {
        }
        view.postDelayed({ recordMedallionCentre(view) }, 2500)
    }

    private fun recordMedallionCentre(v: AppWidgetHostView) {
        try {
            val m = v.findViewById<View>(R.id.tw_root) ?: return
            val loc = IntArray(2)
            m.getLocationOnScreen(loc)
            medallionCentre = Point(loc[0] + m.width / 2, loc[1] + m.height / 2)
            hostSize = "${m.width}x${m.height}"
            // مركز الميدالية: مثبتة على الركن أسفل يمين الويدجت بنسبة ٢٠٪ من العرض من اليمين
            val host = IntArray(2)
            v.getLocationOnScreen(host)
            val d2 = resources.displayMetrics.density
            // نص عمود الميدالية على اليمين، في نفس ارتفاع صف الشرائح
            val cx = host[0] + v.width - (22 * d2).toInt()
            val cy = host[1] + (v.height * 0.775f).toInt()
            medallionAt = Point(cx, cy)
            hostRect = intArrayOf(host[0], host[1], host[0] + v.width, host[1] + v.height)
            val img = v.findViewById<android.widget.ImageView>(com.example.R.id.tw_image)
            imageInfo = if (img?.drawable != null) "bitmap ok ${img.width}x${img.height}" else "no bitmap"
            Log.i("WidgetProbe", "medallion tap point $cx,$cy host=${v.width}x${v.height} at ${host[0]},${host[1]}")
            Log.i("WidgetProbe", "root at ${loc[0]},${loc[1]} size ${m.width}x${m.height}")
        } catch (t: Throwable) {
            Log.e("WidgetProbe", "medallion lookup failed", t)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            host?.stopListening()
        } catch (_: Throwable) {
        }
    }

    companion object {
        const val HOST_ID = 1026
        @Volatile
        var medallionCentre: Point? = null
        @Volatile
        var hostSize: String = ""
        @Volatile
        var medallionAt: Point? = null
        @Volatile
        var hostRect: IntArray? = null
        @Volatile
        var imageInfo: String = ""
    }
}
