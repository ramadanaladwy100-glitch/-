package com.example.debug

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.util.Log
import android.widget.FrameLayout
import android.widget.TextView
import com.example.data.more.TarteeliClockWidgetProvider

/**
 * شاشة تشخيص في البناء التجريبي بس: بتعمل AppWidgetHost حقيقي وتركّب ويدجت «ساعة ترتيلي»
 * جواه، عشان نتأكد إن الـRemoteViews بيترسم ويتحدّث. دي **مش** شاشة رئيسية ومش بديل عنها.
 */
class WidgetHostProbeActivity : Activity() {

    private var host: AppWidgetHost? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this)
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
            val tv = TextView(this)
            tv.text = "bind refused (id=$id)"
            root.addView(tv)
            return
        }
        val info = mgr.getAppWidgetInfo(id)
        val view: AppWidgetHostView = h.createView(this, id, info)
        val density = resources.displayMetrics.density
        val w = (resources.displayMetrics.widthPixels * 0.94f).toInt()
        val hh = (w * 0.62f).toInt()
        root.addView(view, FrameLayout.LayoutParams(w, hh))
        val opts = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, (w / density).toInt())
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, (w / density).toInt())
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, (hh / density).toInt())
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, (hh / density).toInt())
        }
        view.updateAppWidgetOptions(opts)
        mgr.updateAppWidgetOptions(id, opts)
        Log.i("WidgetProbe", "host view added ${w}x$hh id=$id")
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
    }
}
