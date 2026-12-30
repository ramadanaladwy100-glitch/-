package com.example

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.quran.QuranSurahTextProvider
import com.example.ui.screens.MoreSub
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w360dp-h800dp-xxhdpi")
class NavigationBackTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * الرئيسية بقت بتترسم بواحدة من نسختين حسب DashboardPrefs: القديمة (home_screen)
     * أو الداشبورد العصري (modern_home_dashboard). التأكيد زي ما هو: لازم نرجع لشاشة
     * رئيسية واحدة بالظبط — مش بنشيل الـassert، بنقبله على النسختين.
     */
    private fun assertOnHomeScreen() {
        val counts = listOf("home_screen", "modern_home_dashboard", "ana_muslim_home_screen", "tarteely_home_screen")
            .associateWith { compose.onAllNodesWithTag(it).fetchSemanticsNodes().size }
        assertEquals(
            "لازم نرجع لشاشة رئيسية واحدة بالظبط (classic/modern/muslim=$counts)",
            1,
            counts.values.sum()
        )
    }

    @Test fun system_back_leaves_section_without_finishing_activity() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("tarteeli_profile", 0).edit().putString("name", "اختبار").apply()
        app.getSharedPreferences("tarteeli_mushaf", 0).edit().putBoolean("download_prompt_seen", true).apply()
        QuranSurahTextProvider.init(app)
        val vm = TarteeliViewModel(app)
        compose.setContent { MyApplicationTheme { TarteeliMainApp(vm) } }

        fun back() = compose.runOnIdle {
            compose.activity.onBackPressedDispatcher.onBackPressed()
            assertFalse(compose.activity.isFinishing)
            assertFalse(compose.activity.isDestroyed)
        }

        // الشكل الجديد (hub chrome) بيفتح QuranHub من شريط التنقل، فبندخل التاب من الـviewmodel
        // عشان التست يفضل بيقيس سلوك زر الرجوع نفسه.
        compose.runOnIdle { vm.setTab(AppNavTab.QURAN) }
        compose.onNodeWithTag("quran_screen").assertExists()
        back()
        assertOnHomeScreen()

        // الفتح من مركز «المزيد» (pushMore) هو المسار الحقيقي: الرجوع بيرجع للمركز.
        // openMore معناه «افتح من الجذر» والرجوع منه بيروح للرئيسية عن قصد.
        compose.runOnIdle {
            vm.setTab(AppNavTab.MORE)
            vm.pushMore(MoreSub.FIQH.name)
        }
        compose.onNodeWithTag("fiqh_screen").assertExists()
        back()
        compose.onNodeWithTag("more_hub").assertExists()
        assertEquals(AppNavTab.MORE, vm.currentTab.value)
        assertNull(vm.moreDestination.value)

        compose.runOnIdle { vm.setTab(AppNavTab.HADITH) }
        compose.onNodeWithTag("hadith_screen").assertExists()
        back()
        compose.onNodeWithTag("more_hub").assertExists()
        back()
        assertOnHomeScreen()
        compose.runOnIdle { assertFalse(compose.activity.onBackPressedDispatcher.hasEnabledCallbacks()) }
    }
}
