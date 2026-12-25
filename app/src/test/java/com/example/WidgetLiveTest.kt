package com.example

import android.app.Activity
import android.app.Application
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.TextClock
import androidx.test.core.app.ApplicationProvider
import com.example.data.more.MoreStore
import com.example.data.more.TarteeliClockWidgetProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * ويدجت «ساعة ترتيلي» بعد إصلاح التجمّد: الوقت والعدّاد لازم يبقوا عناصر حقيقية
 * (TextClock/Chronometer) بيتحدّثوا من النظام، مش أرقام مرسومة في صورة بتستنى منبّه.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-xhdpi")
class WidgetLiveTest {

    private val times = listOf(
        Triple("الفجر", 4, 55), Triple("الظهر", 11, 58), Triple("العصر", 14, 50),
        Triple("المغرب", 17, 7), Triple("العشاء", 18, 31)
    )

    @Before fun setup() {
        System.setProperty("roborazzi.test.record", "true")
        File("build/visual").mkdirs()
        val app = ApplicationProvider.getApplicationContext<Application>()
        MoreStore.savePrayerTimes(
            app,
            times.map { it.first }, times.map { it.second }, times.map { it.third }
        )
        MoreStore.saveLocationLabel(app, "طنطا")
    }

    private fun build(name: String, wDp: Int, hDp: Int, crimson: Boolean = false): View {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val d = app.resources.displayMetrics.density
        val wPx = (wDp * d).toInt()
        val hPx = (hDp * d).toInt()
        val rv = TarteeliClockWidgetProvider.buildViews(app, wDp, hDp, wPx, hPx, crimson)
        val ctrl = Robolectric.buildActivity(Activity::class.java).setup()
        val act = ctrl.get()
        val parent = FrameLayout(act)
        act.setContentView(parent, ViewGroup.LayoutParams(wPx, hPx))
        val v = rv.apply(act, parent)
        parent.addView(v, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        parent.measure(
            View.MeasureSpec.makeMeasureSpec(wPx, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(hPx, View.MeasureSpec.EXACTLY)
        )
        parent.layout(0, 0, wPx, hPx)
        parent.captureRoboImage("build/visual/$name.png")
        return v
    }

    @Test fun time_is_a_real_live_clock_not_a_drawn_bitmap() {
        val v = build("widget-live-4x2", 320, 180)
        val time = v.findViewById<TextClock>(R.id.tw_time)
        assertNotNull("لازم يكون فيه TextClock حقيقي للوقت", time)
        assertTrue("الوقت لازم يطلع نص مش فاضي", time.text.isNotBlank())
        assertTrue("صيغة الوقت ١٢ ساعة بالثواني h:mm:ss", time.format12Hour == "h:mm:ss")
        val ampm = v.findViewById<TextClock>(R.id.tw_ampm)
        assertNotNull("مؤشر ص/م لازم يكون عنصر حقيقي كمان", ampm)
        assertTrue(ampm.text.isNotBlank())
        // المربع اللي فيه الوقت لازم يبقى جوه الويدجت
        assertTrue(time.right <= (320 * v.resources.displayMetrics.density).toInt() + 1)
    }

    @Test fun countdown_is_a_real_chronometer_counting_down() {
        val v = build("widget-live-countdown", 320, 180)
        val count = v.findViewById<Chronometer>(R.id.tw_count)
        assertNotNull("العدّاد لازم يكون Chronometer حقيقي", count)
        assertTrue("العدّاد لازم يكون تنازلي", count.isCountDown)
        val target = TarteeliClockWidgetProvider.nextPrayerAt(
            ApplicationProvider.getApplicationContext<Application>()
        )
        assertNotNull("لازم تكون فيه صلاة جاية محسوبة", target)
        val remaining = count.base - android.os.SystemClock.elapsedRealtime()
        val expected = target!! - System.currentTimeMillis()
        assertTrue(
            "العدّاد لازم يعدّ للصلاة الجاية (متوقع ~$expected، لقينا $remaining)",
            kotlin.math.abs(remaining - expected) < 5_000
        )
    }

    @Test fun widget_renders_at_a_taller_cell_too() {
        // ٤×٣: نسبة خانة تانية — الصورة لازم تتظبط من غير قص ولا فراغ
        val v = build("widget-live-4x3", 320, 250)
        assertNotNull(v.findViewById<View>(R.id.tw_image))
        assertNotNull(v.findViewById<View>(R.id.tw_time) as? TextClock)
    }

    @Test fun small_widget_still_renders() {
        val v = build("widget-live-small", 250, 80)
        assertNotNull(v.findViewById<View>(R.id.tw_image))
    }

    /**
     * الوقت الرقمي في الويدجت الحيّ: لازم TextClock يعرض الوقت الحقيقي (بالثواني)
     * ولازم يقع جوه حدود الويدجت — مش بره الكارت زي ما كان بيحصل في RTL.
     */
    /**
     * الوقت في الويدجت الحيّ لازم يقع جوه الكارت (ده اللي كان بيتكسر مع RTL ويرمي الوقت
     * بره الويدجت على الشمال)، ولازم يكون اتجاهه LTR عشان ما يتقلبش تاني.
     * ملاحظة: Robolectric مش بيشغّل تكة TextClock، فالنص في اللقطة بيبان 12:00:00 AM —
     * القيمة الحقيقية بتتأكد على الجهاز، وهنا بنتأكد من المكان والصيغة.
     */
    @Test
    fun live_clock_sits_inside_the_widget() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val v = build("widget-live-clock", 250, 130)
        val clock = v.findViewById<android.widget.TextClock>(com.example.R.id.tw_time)
        org.junit.Assert.assertNotNull("مفيش TextClock في اللياوت الحيّ", clock)
        org.junit.Assert.assertEquals("صيغة الوقت بالثواني", "h:mm:ss", clock.format12Hour)
        org.junit.Assert.assertEquals(
            "اتجاه الوقت لازم LTR عشان RTL ما يقلبوش",
            android.view.View.LAYOUT_DIRECTION_LTR, clock.layoutDirection
        )

        val w = v.width
        val loc = IntArray(2)
        clock.getLocationInWindow(loc)
        org.junit.Assert.assertTrue(
            "الوقت خارج الويدجت (x=${loc[0]} عرض=$w)",
            loc[0] >= 0 && loc[0] + clock.width <= w + 2
        )
        // لازم يكون في نص الكارت التاني (اليمين في RTL) — مش على الحرف الشمال
        org.junit.Assert.assertTrue(
            "الوقت واقف على الشمال (x=${loc[0]} عرض=$w)",
            loc[0] + clock.width / 2 >= w / 2
        )
    }

    /** لقطة الويدجت بالقرمزي — نفس التصميم بخلفية الثيمة النبيتي-ذهبي */
    @Test
    fun crimson_widget_shot() {
        build("widget-crimson", 250, 130, crimson = true)
    }
}
