package com.example

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import com.example.data.more.OurApp
import com.example.data.more.OurAppsCatalog
import com.example.ui.screens.OurAppsScreen
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel8)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OurAppsCatalogTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun trust_and_availability_filter() {
        val source = """[
            {"id":"tarteeli","name":"Self","desc":"Own app","status":"available","apkUrl":"https://ramadanaladwy100-glitch.github.io/apps/apk/test.apk"},
            {"id":"other","name":"Other","tag":"Short description","status":"available","apkUrl":"https://ramadanaladwy100-glitch.github.io/apps/apk/test.apk"},
            {"id":"gone","name":"Archived","desc":"Missing","status":"unavailable","apkUrl":"https://ramadanaladwy100-glitch.github.io/apps/apk/test.apk"},
            {"id":"cartoon-voice","name":"Voice","desc":"TTS","status":"available","apkUrl":"https://gofile.io/d/z5A4VstT"},
            {"id":"aido","name":"Cold storage","desc":"Recorder","status":"available","apkUrl":"https://gofile.io/d/bxH2YV2v"},
            {"id":"wrong-host","name":"Spoof","desc":"Unsafe","status":"available","apkUrl":"https://ramadanaladwy100-glitch.github.io.example.com/apps/apk/test.apk"}
        ]"""
        val parsed = OurAppsCatalog.parse(source)
        assertEquals(listOf("other", "cartoon-voice"), parsed.map { it.id })
        assertEquals(listOf(true, false), parsed.map { it.direct })
        assertEquals("Short description", parsed.first().description)
    }

    @Test fun catalog_screen_shows_download_and_external_links() {
        System.setProperty("roborazzi.test.record", "true")
        java.io.File("build/visual").mkdirs()
        val rows = listOf(
            OurApp("alsfa", "الصفا والإيمان", "إدارة محل جملة", "https://example.com/alsfa.apk", true),
            OurApp("cartoon-voice", "Aladwy Aido", "نص إلى صوت كرتون", "https://example.com/voice", false),
            OurApp("python-zero", "بايثون من الصفر", "تعلّم البرمجة بالعربي", "https://example.com/python", false)
        )
        compose.setContent { MyApplicationTheme { androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) { OurAppsScreen(onBack = {}, load = { rows }) } } }
        rows.forEach { compose.onNodeWithTag("our_app_${it.id}").assertExists() }
        compose.onRoot().captureRoboImage(filePath = "build/visual/our-apps.png")
    }
}
