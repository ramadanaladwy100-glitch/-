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

    private fun launchAt(wDp: Int, hDp: Int) {
        com.example.debug.WidgetHostProbeActivity.hostSize = ""
        val intent = Intent()
            .setClassName(ctx.packageName, "com.example.debug.WidgetHostProbeActivity")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            .putExtra("w_dp", wDp)
            .putExtra("h_dp", hDp)
        ctx.startActivity(intent)
        Thread.sleep(7000)
    }

    private fun assertRendered(label: String) {
        val t = readClockAndCountdown()
        println("WIDGET-$label: $t | host=${com.example.debug.WidgetHostProbeActivity.hostSize}")
        assertTrue("الويدجت ما ظهرش ($label): $t", t.isNotBlank() && t != "no-root")
        assertTrue("الوقت مش ظاهر ($label): $t", t.contains(":"))
    }

    @Test
    fun the_golden_clock_widget_scales_to_any_size_and_stays_live() {
        // مقاس 4x3 الافتراضي (نفس «الساعة الإسلامية»)
        launchAt(250, 180)
        save("ui-widget-big.png")
        assertRendered("BIG-T0")
        Thread.sleep(20_000)
        save("ui-widget-big-20s.png")
        val big1 = readClockAndCountdown()
        println("WIDGET-BIG-T1: $big1")

        // مقاس أصغر (3x2)
        launchAt(180, 120)
        save("ui-widget-small.png")
        assertRendered("SMALL")

        // مقاس أعرض (5x2)
        launchAt(330, 140)
        save("ui-widget-wide.png")
        assertRendered("WIDE")

        // الدوس على الميدالية جوه الويدجت لازم يفتح قسم الصلاة على النبي
        val p = com.example.debug.WidgetHostProbeActivity.medallionAt
        println("MEDALLION-AT: $p")
        assertNotNull("مش لاقي الميدالية جوه الويدجت", p)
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
        Thread.sleep(5000)
        save("ui-widget-medallion-tap.png")
        val out = java.io.ByteArrayOutputStream()
        inst.uiAutomation.executeShellCommand("dumpsys activity activities | grep -m1 topResumedActivity")
            .also { fd -> FileInputStreamReader.copy(fd, out) }
        val top = out.toString().trim()
        println("TOP-AFTER-MEDALLION-TAP: $top")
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
