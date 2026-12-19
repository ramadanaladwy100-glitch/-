package com.example

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.more.MoreStore
import com.example.data.more.TarteeliClockWidgetProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * بنحط ويدجت الساعة على لانشر المحاكي نفسه (مش جوّه تطبيق الاختبار)، بمواقيت ومكان حقيقيين،
 * ونصوّر الشاشة الرئيسية. كده الصورة اللي بنبعتها هي الويدجت وهو مضاف فعلاً.
 */
@RunWith(AndroidJUnit4::class)
class LauncherWidgetTest {

    private val inst get() = InstrumentationRegistry.getInstrumentation()
    private val ctx: Context get() = inst.targetContext

    private fun shot(name: String) {
        val bmp = inst.uiAutomation.takeScreenshot() ?: return
        val dir = ctx.getExternalFilesDir(null) ?: return
        FileOutputStream(File(dir, name)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT: $name ${bmp.width}x${bmp.height}")
    }

    private fun nodes(): List<Pair<String, Rect>> {
        val out = ArrayList<Pair<String, Rect>>()
        fun walk(n: android.view.accessibility.AccessibilityNodeInfo?) {
            if (n == null) return
            val t = n.text?.toString() ?: n.contentDescription?.toString()
            if (!t.isNullOrBlank()) {
                val r = Rect()
                n.getBoundsInScreen(r)
                out.add(t.trim() to r)
            }
            for (i in 0 until n.childCount) walk(n.getChild(i))
        }
        walk(inst.uiAutomation.rootInActiveWindow)
        return out
    }

    private fun tap(x: Int, y: Int) {
        inst.uiAutomation.executeShellCommand("input tap $x $y").close()
    }

    @Test
    fun the_clock_widget_sits_on_the_real_launcher_with_real_data() {
        // نفس بيانات موبايله: مواقيت اليوم ومكانه
        MoreStore.savePrayerTimes(
            ctx,
            listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"),
            listOf(5, 6, 11, 14, 16, 18),
            listOf(13, 46, 52, 40, 59, 22)
        )
        MoreStore.saveLocationLabel(ctx, "طنطا")

        val mgr = AppWidgetManager.getInstance(ctx)
        val comp = ComponentName(ctx, TarteeliClockWidgetProvider::class.java)
        val before = mgr.getAppWidgetIds(comp).size
        val requested = mgr.requestPinAppWidget(comp, null, null)
        println("PIN-REQUESTED: $requested")
        Thread.sleep(2500)
        shot("launcher-pin-dialog.png")

        // نافذة اللانشر بتقول «Add to home screen» / «إضافة إلى الشاشة الرئيسية»
        val wants = listOf("Add to home screen", "إضافة إلى الشاشة الرئيسية", "إضافة", "Add")
        var tapped = "none"
        for (attempt in 0 until 12) {
            val list = nodes()
            for (w in wants) {
                val hit = list.firstOrNull { it.first.contains(w) }
                if (hit != null) {
                    tap(hit.second.centerX(), hit.second.centerY())
                    tapped = hit.first
                    break
                }
            }
            if (tapped != "none") break
            Thread.sleep(1000)
        }
        println("PIN-TAPPED: $tapped")
        Thread.sleep(4000)

        inst.uiAutomation.executeShellCommand("input keyevent KEYCODE_HOME").close()
        Thread.sleep(8000)
        // الويدجت ممكن ينزل على صفحة تانية، فبنصوّر أول تلات صفحات
        for (page in 0 until 3) {
            shot("launcher-widget-page$page.png")
            println("LAUNCHER-PAGE$page-TEXTS: " + nodes().joinToString(" | ") { it.first }.take(300))
            inst.uiAutomation.executeShellCommand("input swipe 650 800 60 800 300").close()
            Thread.sleep(2500)
        }
        shot("launcher-widget.png")
        val after = AppWidgetManager.getInstance(ctx).getAppWidgetIds(comp).size
        println("WIDGET-IDS: $before -> $after")
        println("LAUNCHER-TEXTS: " + nodes().joinToString(" | ") { it.first }.take(400))
        assertTrue("الويدجت ما اتضافش على اللانشر (زرار الإضافة: $tapped)", after > before)
    }
}
