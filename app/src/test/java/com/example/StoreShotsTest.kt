package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.more.DashboardPrefs
import com.example.data.more.MoreStore
import com.example.data.more.WidgetConfig
import com.example.data.more.WidgetConfigStore
import com.example.data.quran.QuranSurahTextProvider
import com.example.ui.theme.THEME_EMERALD
import org.robolectric.util.ReflectionHelpers
import android.media.AudioManager
import com.example.data.notifications.SystemAlarm
import com.example.ui.screens.AdhanScreen
import com.example.ui.screens.AzkarScreen
import com.example.ui.screens.QisasScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.TarteelyHomeScreen
import com.example.ui.screens.WidgetLivePreviewCard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.TarteeliViewModel
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager

/**
 * لقطات متجر نظيفة: بدون كارت صلاحيات، بدون حوار «نزّل المصحف كامل»، بدون بانر أول تشغيل.
 * المقاس 1080×2400 (w360dp-h800dp-xxhdpi). كل لقطة في تست لوحدها.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-xxhdpi", application = AlarmTestApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoreShotsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    /** حالة نظيفة: صلاحيات ممنوحة + منبه مسجّل فعلاً + كل حوارات أول تشغيل متخطّاة. */
    private fun seedCleanState() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val nm = app.getSystemService(NotificationManager::class.java)
        shadowOf(nm).setNotificationsEnabled(true)
        // Robolectric عندنا مش فيه setter مباشر لاستثناء البطارية، فبنجرّب بالانعكاس.
        val spm: Any = shadowOf(app.getSystemService(PowerManager::class.java))
        runCatching {
            spm.javaClass.methods.firstOrNull {
                it.name in setOf("setIsIgnoringBatteryOptimizations", "setIgnoringBatteryOptimizations") &&
                    it.parameterTypes.size == 2
            }?.invoke(spm, app.packageName, true)
        }
        DashboardPrefs.setHomeStyle(app, DashboardPrefs.HOME_TARTEELY)
        QuranSurahTextProvider.init(app)
        // بيئة الاختبار بتظهر كجهاز اسمه robolectric وده بيدخّل كارت «إعدادات الخلفية» في شاشة الأذان
        runCatching { ReflectionHelpers.setStaticField(android.os.Build::class.java, "MANUFACTURER", "samsung") }
        runCatching { ReflectionHelpers.setStaticField(android.os.Build::class.java, "BRAND", "samsung") }
        runCatching { ReflectionHelpers.setStaticField(android.os.Build::class.java, "MODEL", "Galaxy A54") }
        runCatching {
            val am = app.getSystemService(AudioManager::class.java)
            shadowOf(am).setStreamVolume(AudioManager.STREAM_ALARM, 7, 0)
        }
        app.getSharedPreferences("tarteeli_profile", 0).edit().putString("name", "أحمد").apply()
        app.getSharedPreferences("tarteeli_mushaf", 0).edit().putBoolean("download_prompt_seen", true).apply()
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

    private fun capture(name: String) {
        System.setProperty("roborazzi.test.record", "true")
        compose.onRoot().captureRoboImage("build/visual/$name.png")
    }

    @Test fun shot_home() {
        seedCleanState()
        val vm = TarteeliViewModel(app)
        compose.setContent {
            MyApplicationTheme { TarteelyHomeScreen(viewModel = vm, onOpenSub = { }) }
        }
        capture("store-1-home")
    }

    @Test fun shot_adhan() {
        seedCleanState()
        val vm = TarteeliViewModel(app)
        vm.setAppTheme(THEME_EMERALD)
        compose.setContent { MyApplicationTheme { AdhanScreen(viewModel = vm) } }
        capture("store-2-adhan")
    }

    @Test fun shot_mushaf() {
        seedCleanState()
        val vm = TarteeliViewModel(app)
        vm.setAppTheme(THEME_EMERALD)
        compose.setContent { MyApplicationTheme { QuranScreen(viewModel = vm) } }
        capture("store-3-mushaf")
    }

    @Test fun shot_azkar() {
        seedCleanState()
        val vm = TarteeliViewModel(app)
        vm.setAppTheme(THEME_EMERALD)
        compose.setContent { MyApplicationTheme { AzkarScreen(viewModel = vm) } }
        capture("store-4-azkar")
    }

    @Test fun shot_prophets() {
        seedCleanState()
        compose.setContent { MyApplicationTheme { QisasScreen(onBack = { }) } }
        capture("store-5-prophets")
    }

    /** معاينة الويدجت الكبير (نفس الكومبوزبل اللي بيترسم في استوديو الويدجت) على خلفية داكنة. */
    @Test fun shot_widget() {
        seedCleanState()
        val cfg = WidgetConfigStore.load(app, 0, WidgetConfigStore.TYPE_PRAYER_LARGE)
        compose.setContent {
            MyApplicationTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF0E4D3A), Color(0xFF05231A))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.size(width = 340.dp, height = 230.dp).padding(6.dp)) {
                        WidgetLivePreviewCard(
                            typeKey = WidgetConfigStore.TYPE_PRAYER_LARGE,
                            cfg = WidgetConfig()
                        )
                    }
                }
            }
        }
        capture("store-6-widget")
    }
}
