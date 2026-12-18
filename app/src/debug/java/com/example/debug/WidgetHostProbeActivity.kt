package com.example.debug

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Point
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import com.example.R
import com.example.data.more.ClockWidgetProvider

/**
 * شاشة تشخيص في البناء التجريبي بس: بتحط ويدجت «الساعة الإسلامية» جوه AppWidgetHost حقيقي،
 * عشان نتأكد إن الشكل (والميدالية اللي جواه) بيترسموا فعلًا. مش بديل عن الشاشة الرئيسية.
 */
class WidgetHostProbeActivity : Activity() {

    private var host: AppWidgetHost? = null
    private var hostView: AppWidgetHostView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this)
        root.setBackgroundColor(0xFF06110D.toInt())
        setContentView(root)

        val mgr = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, ClockWidgetProvider::class.java)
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
        val w = (resources.displayMetrics.widthPixels * 0.96f).toInt()
        val hh = (w * 0.60f).toInt()
        root.addView(view, FrameLayout.LayoutParams(w, hh))
        val opts = Bundle().apply {
            val d = resources.displayMetrics.density
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, (w / d).toInt())
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, (w / d).toInt())
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, (hh / d).toInt())
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, (hh / d).toInt())
        }
        view.updateAppWidgetOptions(opts)
        mgr.updateAppWidgetOptions(id, opts)

        view.postDelayed({ recordMedallionCentre(view) }, 2500)
    }

    private fun recordMedallionCentre(v: AppWidgetHostView) {
        try {
            val m = v.findViewById<View>(R.id.c_medallion) ?: return
            val loc = IntArray(2)
            m.getLocationOnScreen(loc)
            medallionCentre = Point(loc[0] + m.width / 2, loc[1] + m.height / 2)
            Log.i("WidgetProbe", "medallion at ${loc[0]},${loc[1]} size ${m.width}x${m.height} -> $medallionCentre")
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
    }
}
