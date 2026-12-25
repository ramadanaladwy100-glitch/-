package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.notifications.KeepAliveService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** الخدمة الدائمة: مفتاح الإعدادات + إن التشغيل بيوصل للنظام فعلاً. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = AlarmTestApp::class)
class KeepAliveServiceTest {

    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val ctx: Context get() = app

    @Test
    fun enabled_by_default() {
        assertTrue("الافتراضي لازم يكون شغال", KeepAliveService.isEnabled(ctx))
    }

    @Test
    fun toggle_off_persists() {
        KeepAliveService.setEnabled(ctx, false)
        assertFalse(KeepAliveService.isEnabled(ctx))
        KeepAliveService.setEnabled(ctx, true)
        assertTrue(KeepAliveService.isEnabled(ctx))
    }

    @Test
    fun start_requests_the_service_from_the_system() {
        KeepAliveService.setEnabled(ctx, true)
        assertTrue(KeepAliveService.start(ctx))
        val started = shadowOf(app).nextStartedService
        assertEquals(KeepAliveService::class.java.name, started?.component?.className)
    }
}
