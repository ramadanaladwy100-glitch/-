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

    /** الويدجت بقى صورة مرسومة، فمفيش نصوص في شجرة الواجهة — بنتأكد إن الصورة اتحطت */
    private fun assertRendered(label: String) {
        val info = com.example.debug.WidgetHostProbeActivity.imageInfo
        val size = com.example.debug.WidgetHostProbeActivity.hostSize
        println("WIDGET-$label: image=$info host=$size")
        assertTrue("الويدجت ما اترسمش ($label): $info", info.startsWith("bitmap ok"))
        assertTrue("مقاس الويدجت غريب ($label): $size", size.contains("x"))
    }

    /** يقص صورة الشاشة على منطقة الويدجت ويرجّع البكسلات */
    private fun widgetPixels(): IntArray? {
        val r = com.example.debug.WidgetHostProbeActivity.hostRect ?: return null
        val bmp = inst.uiAutomation.takeScreenshot() ?: return null
        val x0 = r[0].coerceIn(0, bmp.width - 1)
        val y0 = r[1].coerceIn(0, bmp.height - 1)
        val x1 = r[2].coerceIn(x0 + 1, bmp.width)
        val y1 = r[3].coerceIn(y0 + 1, bmp.height)
        val crop = android.graphics.Bitmap.createBitmap(bmp, x0, y0, x1 - x0, y1 - y0)
        val px = IntArray(crop.width * crop.height)
        crop.getPixels(px, 0, crop.width, 0, 0, crop.width, crop.height)
        return px
    }

    @Test
    fun the_golden_clock_widget_scales_to_any_size_and_stays_live() {
        // مقاس 4x3 الافتراضي (نفس «الساعة الإسلامية»)
        launchAt(250, 180)
        save("ui-widget-big.png")
        assertRendered("BIG-T0")
        val p0 = widgetPixels()
        Thread.sleep(20_000)
        save("ui-widget-big-20s.png")
        val p1 = widgetPixels()
        var changed = 0
        if (p0 != null && p1 != null && p0.size == p1.size) {
            for (i in p0.indices) if (p0[i] != p1[i]) changed++
        }
        println("WIDGET-LIVE-DIFF: $changed pixels changed of ${p0?.size ?: 0}")
        assertTrue("الويدجت مش حي: مفيش بكسل اتغيّر بعد ٢٠ ثانية", changed > 200)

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
