package com.example

import android.Manifest
import android.app.Activity
import android.app.Application
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.PowerManager
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.example.data.more.ClockWidgetProvider
import com.example.data.more.DashboardPrefs
import com.example.data.more.MoreStore
import com.example.data.notifications.SystemAlarm
import com.example.ui.screens.MoreSub
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager

/**
 * لقطات نظيفة للمتجر: بدون كارت صلاحيات، بدون بانر أول تشغيل، 1080×2400.
 * كل لقطة في تست لوحدها عشان فشل واحدة ما يوقفش الباقي.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-xxhdpi", application = AlarmTestApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoreShotsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    /** حالة نظيفة: صلاحيات ممنوحة + منبه مسجّل فعلاً، فكارت «إعدادات تشغيل التنبيهات» ما يظهرش. */
    private fun prepareCleanState() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val nm = app.getSystemService(NotificationManager::class.java)
        shadowOf(nm).setNotificationsEnabled(true)
        // نسخة Robolectric عندنا مش فيها Setter مباشر لاستثناء البطارية، فبنجرّبه بالانعكاس
        // على أسماء/توقيعات محتملة؛ لو مفيش، الكارت هيفضل ظاهر وده هيبان في اللقطة.
        val pm = app.getSystemService(PowerManager::class.java)
        val spm: Any = shadowOf(pm)
        runCatching {
            val m = spm.javaClass.methods.firstOrNull {
                it.name in setOf("setIsIgnoringBatteryOptimizations", "setIgnoringBatteryOptimizations") &&
                    it.parameterTypes.size == 2
            }
            m?.invoke(spm, app.packageName, true)
        }
        DashboardPrefs.setHomeStyle(app, DashboardPrefs.HOME_TARTEELY)
        MoreStore.savePrayerTimes(
            app,
            listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء"),
            listOf(4, 11, 14, 17, 18),
            listOf(55, 58, 50, 7, 31)
        )
        val pi = PendingIntent.getBroadcast(
            app, 4242,
            Intent("test.store.SHOT").setPackage(app.packageName),
            PendingIntent.FLAG_IMMUTABLE
        )
        SystemAlarm.arm(app, "adhan_0", System.currentTimeMillis() + 3 * 60 * 60_000L, pi)
    }

    private fun appShots(tab: AppNavTab, file: String) {
        prepareCleanState()
        val vm = TarteeliViewModel(app)
        compose.setContent { MyApplicationTheme { TarteeliMainApp(vm) } }
        compose.waitForIdle()
        if (tab != AppNavTab.HOME) {
            compose.runOnIdle { vm.setTab(tab) }
            compose.waitForIdle()
        }
        System.setProperty("roborazzi.test.record", "true")
        compose.onRoot().captureRoboImage("build/visual/$file.png")
    }

    @Test fun shot_home() = appShots(AppNavTab.HOME, "store-1-home")

    @Test fun shot_adhan() = appShots(AppNavTab.ADHAN, "store-2-adhan")

    @Test fun shot_quran() = appShots(AppNavTab.QURAN, "store-3-mushaf")

    @Test fun shot_azkar() = appShots(AppNavTab.AZKAR, "store-4-azkar")

    @Test fun shot_prophets() {
        prepareCleanState()
        val vm = TarteeliViewModel(app)
        compose.setContent { MyApplicationTheme { TarteeliMainApp(vm) } }
        compose.waitForIdle()
        compose.runOnIdle {
            vm.setTab(AppNavTab.MORE)
            vm.pushMore(MoreSub.PROPHETS_HUB.name)
        }
        compose.waitForIdle()
        System.setProperty("roborazzi.test.record", "true")
        compose.onRoot().captureRoboImage("build/visual/store-5-prophets.png")
    }

    /** الويدجت على خلفية زي شاشة رئيسية، بنفس حجمه الحقيقي مكبّر. */
    @Test fun shot_widget() {
        prepareCleanState()
        val rv = ClockWidgetProvider.build(app, false)
        val d = app.resources.displayMetrics.density
        val act = Robolectric.buildActivity(Activity::class.java).setup().get()
        val parent = FrameLayout(act)
        parent.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xFF0E4D3A.toInt(), 0xFF062B21.toInt())
        )
        act.setContentView(parent, ViewGroup.LayoutParams((360 * d).toInt(), (800 * d).toInt()))
        val widget = rv.apply(act, parent)
        val lp = FrameLayout.LayoutParams((320 * d).toInt(), (170 * d).toInt())
        lp.gravity = Gravity.CENTER_HORIZONTAL
        lp.topMargin = (150 * d).toInt()
        parent.addView(widget, lp)
        parent.measure(
            View.MeasureSpec.makeMeasureSpec((360 * d).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((800 * d).toInt(), View.MeasureSpec.EXACTLY)
        )
        parent.layout(0, 0, parent.measuredWidth, parent.measuredHeight)
        java.io.File("build/visual").mkdirs()
        System.setProperty("roborazzi.test.record", "true")
        parent.captureRoboImage("build/visual/store-6-widget.png")
    }
}
