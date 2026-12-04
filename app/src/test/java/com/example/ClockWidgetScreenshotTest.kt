package com.example

import android.app.Application
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import com.example.data.more.ClockWidgetProvider
import com.example.data.more.MoreStore
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.test.onRoot
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ClockWidgetScreenshotTest {
    private val times = listOf(Triple("الفجر", 4, 55), Triple("الظهر", 11, 58), Triple("العصر", 14, 50), Triple("المغرب", 17, 7), Triple("العشاء", 18, 31))

    @Test fun next_prayer_logic() {
        val c = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 15); set(Calendar.MINUTE, 0) }
        val n = ClockWidgetProvider.nextPrayer(times, c)!!
        assertEquals(3, n.first); assertEquals(127, n.second)
        val late = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 0) }
        assertEquals(0, ClockWidgetProvider.nextPrayer(times, late)!!.first)
        assertNull(ClockWidgetProvider.nextPrayer(emptyList(), c))
    }

    private fun render(small: Boolean, file: String, wDp: Int, hDp: Int) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        MoreStore.savePrayerTimes(app, times.map { it.first }, times.map { it.second }, times.map { it.third })
        val rv = ClockWidgetProvider.build(app, small)
        val d = app.resources.displayMetrics.density
        val ctrl = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).setup()
        val act = ctrl.get()
        val parent = FrameLayout(act)
        act.setContentView(parent, ViewGroup.LayoutParams((wDp * d).toInt(), (hDp * d).toInt()))
        val v = rv.apply(act, parent)
        parent.addView(v, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        parent.measure(View.MeasureSpec.makeMeasureSpec((wDp * d).toInt(), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec((hDp * d).toInt(), View.MeasureSpec.EXACTLY))
        parent.layout(0, 0, parent.measuredWidth, parent.measuredHeight)
        java.io.File("build/visual").mkdirs()
        System.setProperty("roborazzi.test.record", "true")
        parent.captureRoboImage(filePath = "build/visual/$file")
    }

    @Test fun clock_widget_large() = render(false, "clock-widget.png", 320, 180)
    @Test fun clock_widget_small() = render(true, "clock-widget-small.png", 250, 80)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrePrayerAlarmTest {
    @Test fun pre_prayer_prefs_default_on_and_toggle() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        for (i in 0..4) assertTrue(com.example.data.notifications.NotificationPrefs.prePrayerEnabled(app, i))
        com.example.data.notifications.NotificationPrefs.setPrePrayerEnabled(app, 2, false)
        assertFalse(com.example.data.notifications.NotificationPrefs.prePrayerEnabled(app, 2))
        assertTrue(com.example.data.notifications.NotificationPrefs.prePrayerEnabled(app, 1))
    }
    @Test fun pre_minutes_prefs() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val n = com.example.data.notifications.NotificationPrefs
        assertEquals(10, n.preMinutes(app, 0))
        n.setPreMinutes(app, 2, 25 - 5)
        assertEquals(20, n.preMinutes(app, 2))
        assertEquals(10, n.preMinutes(app, 1))
    }
    @Test fun iqama_prefs() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val n = com.example.data.notifications.NotificationPrefs
        assertEquals(5, n.iqamaDelay(app)); assertTrue(n.iqamaEnabled(app, 0))
        n.setIqamaDelay(app, 10); assertEquals(10, n.iqamaDelay(app))
        assertTrue(app.resources.getIdentifier("iqama_makkah", "raw", app.packageName) != 0)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = com.github.takahirom.roborazzi.RobolectricDeviceQualifiers.Pixel8)
class AssistantTest {
    @get:org.junit.Rule val rule = androidx.compose.ui.test.junit4.createComposeRule()

    @Test fun retrieval_finds_relevant_texts() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        com.example.data.assistant.KnowledgeIndex.build(app)
        val hits = com.example.data.assistant.KnowledgeIndex.search("فضل الصبر", 6)
        assertTrue(hits.isNotEmpty())
        assertTrue(hits.any { it.doc.text.contains("صبر") || (it.doc.extra ?: "").contains("صبر") })
        val q2 = com.example.data.assistant.KnowledgeIndex.search("بر الوالدين", 6)
        assertTrue(q2.isNotEmpty())
        assertTrue(com.example.data.assistant.KnowledgeIndex.search("", 5).isEmpty())
        assertTrue(com.example.data.assistant.KnowledgeIndex.search("سعر الدولار اليوم في البورصة", 5).isEmpty())
        assertTrue(com.example.data.assistant.KnowledgeIndex.search("نصيحة في اختيار لابتوب للبرمجة", 5).isEmpty())
        val none = com.example.ui.screens.answerFor("نصيحة في اختيار لابتوب للبرمجة")
        assertTrue(none.hits.isEmpty() && none.text.contains("مفيش نتيجة موثوقة"))
        val ok = com.example.ui.screens.answerFor("فضل الصبر")
        assertTrue(ok.hits.isNotEmpty() && ok.hits.all { it.doc.source.isNotBlank() && it.doc.text.isNotBlank() })
        assertTrue(com.example.data.assistant.KnowledgeIndex.looksLikeRuling("هل يجوز كذا"))
    }

    @Test fun assistant_screenshot() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        com.example.data.assistant.KnowledgeIndex.build(app)
        val msgs = listOf(
            com.example.ui.screens.ChatMsg(false, "السلام عليكم! اسألني عن أي موضوع وهجيبلك آيات وأحاديث من التطبيق بمصدرها."),
            com.example.ui.screens.ChatMsg(true, "فضل الصبر"),
            com.example.ui.screens.answerFor("فضل الصبر")
        )
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
                com.example.ui.theme.MyApplicationTheme { com.example.ui.screens.AssistantContent(msgs, "", true, {}, {}, {}) }
            }
        }
        java.io.File("build/visual").mkdirs()
        System.setProperty("roborazzi.test.record", "true")
        rule.onRoot().captureRoboImage(filePath = "build/visual/assistant.png")
    }
}
