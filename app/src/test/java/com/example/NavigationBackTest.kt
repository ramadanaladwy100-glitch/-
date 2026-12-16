package com.example

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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

        compose.onNodeWithTag("nav_tab_quran").performClick()
        compose.onNodeWithTag("quran_screen").assertExists()
        back()
        compose.onNodeWithTag("home_screen").assertExists()

        compose.runOnIdle { vm.openMore(MoreSub.FIQH.name) }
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
        compose.onNodeWithTag("home_screen").assertExists()
        compose.runOnIdle { assertFalse(compose.activity.onBackPressedDispatcher.hasEnabledCallbacks()) }
    }
}
