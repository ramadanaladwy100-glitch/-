package com.example

import android.app.Application
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import com.example.data.more.MoreStore
import com.example.data.more.TarteeliClockWidgetProvider
import com.example.ui.clock.TarteeliClockDesign
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

/**
 * يرسم تصميم ساعة الصلاة (نفس اللي بيترسم في الويدجت وجوه التطبيق) عشان نشوف الشكل الحقيقي
 * في صورة، مش نتخيله.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ClockDesignShotTest {

    private fun model(): TarteeliClockDesign.Model {
        val now = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 38); set(Calendar.SECOND, 52)
        }
        val five = listOf(
            Triple("الفجر", 5, 6), Triple("الظهر", 11, 50), Triple("العصر", 14, 36),
            Triple("المغرب", 16, 54), Triple("العشاء", 18, 18)
        )
        val next = TarteeliClockDesign.nextPrayer(five, now)
        return TarteeliClockDesign.Model(
            hour24 = now.get(Calendar.HOUR_OF_DAY),
            minute = now.get(Calendar.MINUTE),
            second = now.get(Calendar.SECOND),
            gregorian = TarteeliClockDesign.gregorian(now),
            hijri = run {
                val h = com.example.data.more.HijriUtils.of(now)
                "${h.day} ${com.example.data.more.HijriUtils.MONTHS_AR[h.month]} ${h.year}هـ"
            },
            nextName = next?.first ?: "",
            countdown = TarteeliClockDesign.countdownText(next, now),
            times = five.map {
                TarteeliClockDesign.formatTime(it.second, it.third) to TarteeliClockDesign.amPm(it.second)
            },
            city = "القاهرة"
        )
    }

    @Test
    fun clock_design_renders() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val bmp = TarteeliClockDesign.render(app, 900, model())
        assertNotNull("الرسم رجع null", bmp)
        assertTrue("عرض الصورة غلط", bmp!!.width == 900)
        java.io.File("build/visual").mkdirs()
        // نحفظ الصورة بمقاسها الكامل (مش مقصوصة على مقاس شاشة الاختبار)
        java.io.FileOutputStream(java.io.File("build/visual/clock-design-full.png")).use { out ->
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
        System.setProperty("roborazzi.test.record", "true")
        val ctrl = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).setup()
        val act = ctrl.get()
        val img = android.widget.ImageView(act).apply { setImageBitmap(bmp) }
        val parent = FrameLayout(act)
        act.setContentView(parent)
        parent.addView(img, ViewGroup.LayoutParams(bmp.width, bmp.height))
        parent.measure(
            View.MeasureSpec.makeMeasureSpec(bmp.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(bmp.height, View.MeasureSpec.EXACTLY)
        )
        parent.layout(0, 0, bmp.width, bmp.height)
        parent.captureRoboImage(filePath = "build/visual/clock-design.png")
    }

    @Test
    fun widget_model_reads_saved_prayer_times() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        MoreStore.savePrayerTimes(
            app,
            listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء"),
            listOf(5, 11, 14, 16, 18),
            listOf(6, 50, 36, 54, 18)
        )
        val m = TarteeliClockWidgetProvider.model(app)
        assertTrue("المواقيت مش ظاهرة في موديل الويدجت", m.times.size == 5)
        assertTrue("اسم الصلاة القادمة فاضي", m.nextName.isNotBlank())
    }
}
