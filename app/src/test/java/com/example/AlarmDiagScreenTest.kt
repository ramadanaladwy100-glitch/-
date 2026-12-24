package com.example

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.data.more.MoreStore
import com.example.data.more.ReminderScheduler
import com.example.data.notifications.AlarmClock
import com.example.ui.screens.AlarmDiagScreen
import com.example.ui.theme.MyApplicationTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * شاشة «تشخيص التنبيهات» لازم تفتح وتعرض التقرير، والتقرير لازم يكون فيه سبب الفوات.
 * (الأم طلب دليل إن الزرار/الشاشة بتفتح فعلًا مش بس موجودة في الكود.)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = AlarmTestApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlarmDiagScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Test fun the_diagnostics_screen_opens_and_the_report_carries_a_reason() {
        // نجهّز تنبيه فايت حقيقي عشان التقرير يبقى فيه سطر «السبب:»
        val key = AlarmClock.remKey(MoreStore.K_MORNING)
        AlarmClock.clearLog(app)
        AlarmClock.set(app, key, System.currentTimeMillis() - 60 * 60_000L)
        MoreStore.setRemEnabled(app, MoreStore.K_MORNING, true)
        ReminderScheduler.rescheduleAll(app)

        compose.setContent { MyApplicationTheme { AlarmDiagScreen(onBack = {}) } }
        compose.waitForIdle()

        compose.onNodeWithTag("alarm_diag_screen").assertExists()
        compose.onNodeWithTag("alarm_diag_report").assertExists()
        compose.onNodeWithTag("alarm_diag_report").assertTextContains("السبب:", substring = true)
        compose.onNodeWithTag("alarm_diag_copy").assertExists()
    }
}
