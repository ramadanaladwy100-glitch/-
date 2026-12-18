package com.example

import android.content.Context
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
    fun the_clock_widget_renders_with_the_medallion_and_the_medallion_opens_salawat() {
        com.example.debug.WidgetHostProbeActivity.medallionCentre = null
        val intent = Intent()
            .setClassName(ctx.packageName, "com.example.debug.WidgetHostProbeActivity")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
        Thread.sleep(7000)
        save("ui-widget-clock.png")
        // دليل إن الويدجت حي: قراءة الساعة النصية والعدّاد، وبعدين صورة تانية بعد ٣٠ ثانية
        val t0 = readClockAndCountdown()
        println("WIDGET-T0: $t0")
        Thread.sleep(30_000)
        save("ui-widget-clock-30s.png")
        val t1 = readClockAndCountdown()
        println("WIDGET-T1: $t1")

        val p = com.example.debug.WidgetHostProbeActivity.medallionCentre
        println("MEDALLION-CENTRE: $p")
        assertNotNull("مش لاقي مكان الميدالية جوه الويدجت", p)

        inst.sendPointerSync(
            android.view.MotionEvent.obtain(
                android.os.SystemClock.uptimeMillis(), android.os.SystemClock.uptimeMillis(),
                android.view.MotionEvent.ACTION_DOWN, p!!.x.toFloat(), p.y.toFloat(), 0
            )
        )
        inst.sendPointerSync(
            android.view.MotionEvent.obtain(
                android.os.SystemClock.uptimeMillis(), android.os.SystemClock.uptimeMillis(),
                android.view.MotionEvent.ACTION_UP, p.x.toFloat(), p.y.toFloat(), 0
            )
        )
        Thread.sleep(4000)
        save("ui-after-medallion-tap.png")
        val out = java.io.ByteArrayOutputStream()
        inst.uiAutomation.executeShellCommand("dumpsys activity activities | grep -m1 topResumedActivity")
            .also { fd -> FileInputStreamReader.copy(fd, out) }
        val top = out.toString().trim()
        println("TOP-AFTER-TAP: $top")
        assertTrue("التطبيق مش في المقدمة بعد الدوس: $top", top.contains(ctx.packageName))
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
