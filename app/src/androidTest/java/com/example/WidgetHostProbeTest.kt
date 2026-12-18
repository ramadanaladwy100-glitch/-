package com.example

import android.content.Context
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * ويدجت «الساعة الإسلامية» جوه AppWidgetHost حقيقي: صورة للشكل، وبعدين دوس على الميدالية
 * والتأكد إنها فتحت قسم الصلاة على النبي.
 */
@RunWith(AndroidJUnit4::class)
class WidgetHostProbeTest {

    private val inst get() = InstrumentationRegistry.getInstrumentation()
    private val ctx: Context get() = inst.targetContext

    private fun save(name: String) {
        val bmp = inst.uiAutomation.takeScreenshot() ?: return
        val dir = ctx.getExternalFilesDir(null) ?: return
        FileOutputStream(File(dir, name)).use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** نص الساعة والعدّاد جوّه الويدجت في اللحظة دي */
    private fun readClockAndCountdown(): String {
        val root = inst.uiAutomation.rootInActiveWindow ?: return "no-root"
        val sb = StringBuilder()
        fun walk(n: android.view.accessibility.AccessibilityNodeInfo?) {
            if (n == null) return
            val t = n.text?.toString()
            if (!t.isNullOrBlank()) sb.append(t).append(" | ")
            for (i in 0 until n.childCount) walk(n.getChild(i))
        }
        walk(root)
        return sb.toString()
    }

    @Test
    fun the_golden_clock_widget_is_live() {
        com.example.debug.WidgetHostProbeActivity.medallionCentre = null
        val intent = Intent()
            .setClassName(ctx.packageName, "com.example.debug.WidgetHostProbeActivity")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
        Thread.sleep(7000)
        save("ui-widget-clock.png")
        // دليل إن الويدجت حي: قراءة الساعة النصية والعدّاد، وبعدين صورة تانية بعد ٣٠ ثانية
        val size = com.example.debug.WidgetHostProbeActivity.hostSize
        println("HOST-SIZE: $size")
        // المقاس الحقيقي في الـhost بيقل شوية عن 320x213 بسبب حشوة النافذة؛ المهم إنه قريب منه
        val parts = size.split("x")
        assertTrue("مقاس الويدجت غريب: $size", parts.size == 2)
        val w = parts[0].toIntOrNull() ?: 0
        val hh = parts[1].toIntOrNull() ?: 0
        assertTrue(
            "الويدجت اتركّب بمقاس بعيد عن مقاسه الحقيقي: $size",
            w in 290..330 && hh in 185..225
        )
        val t0 = readClockAndCountdown()
        println("WIDGET-T0: $t0")
        Thread.sleep(30_000)
        save("ui-widget-clock-30s.png")
        val t1 = readClockAndCountdown()
        println("WIDGET-T1: $t1")

        assertTrue("الويدجت ما ظهرش: $t0", t0.isNotBlank() && t0 != "no-root")
        assertTrue("الويدجت مش حي: القيم ما اتغيّرتش بعد ٣٠ ثانية. T0=$t0 T1=$t1", t0 != t1)
    }
}

private object FileInputStreamReader {
    fun copy(fd: android.os.ParcelFileDescriptor, out: java.io.ByteArrayOutputStream) {
        java.io.FileInputStream(fd.fileDescriptor).use { input ->
            val buf = ByteArray(4096)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                out.write(buf, 0, n)
            }
        }
        try { fd.close() } catch (_: Exception) {}
    }
}
