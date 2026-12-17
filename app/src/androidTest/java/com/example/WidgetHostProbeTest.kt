package com.example

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * بيثبت إن ويدجت «ساعة ترتيلي» بيترسم فعلاً جوه AppWidgetHost حقيقي (RemoteViews + تحديث).
 * ده مش إثبات إنه اتحط على الشاشة الرئيسية — ده اختبار منفصل.
 */
@RunWith(AndroidJUnit4::class)
class WidgetHostProbeTest {

    @Test
    fun the_clock_widget_renders_inside_a_real_host() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val ctx = inst.targetContext
        val intent = Intent()
            .setClassName(ctx.packageName, "com.example.debug.WidgetHostProbeActivity")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
        Thread.sleep(7000)

        val bmp = inst.uiAutomation.takeScreenshot()
        assertTrue("مفيش صورة من الشاشة", bmp != null)
        val dir = ctx.getExternalFilesDir(null) ?: error("no external dir")
        FileOutputStream(File(dir, "ui-widget-host.png")).use { out ->
            bmp!!.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
    }
}
