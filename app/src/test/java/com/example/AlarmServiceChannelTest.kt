package com.example

import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.notifications.AdhanPlayerService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * قناة إشعار الخدمة لازم تكون موجودة ومش مقفولة، وإلا startForeground بيرمي
 * Bad notification for startForeground — وده اللي كان بيسيب الأذان من غير صوت.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = AlarmTestApp::class)
class AlarmServiceChannelTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val nm = context.getSystemService(NotificationManager::class.java)
    // لازم خدمة مربوطة بالسياق، مش كائن جديد — getSystemService بيرمي NPE على كائن مش متعمله attach
    private val service: AdhanPlayerService get() = org.robolectric.Robolectric.buildService(AdhanPlayerService::class.java).create().get()

    @Test
    fun channel_is_created_and_usable() {
        val id = service.fgsChannel()
        val ch = nm.getNotificationChannel(id)
        assertNotNull("القناة لازم تكون متعملة فعلاً", ch)
        assertTrue("القناة مقفولة", ch!!.importance != NotificationManager.IMPORTANCE_NONE)
    }

    @Test
    fun blocked_channel_is_skipped() {
        // نقفل القناة الأولى بنفس الطريقة اللي المستخدم أو النظام بيقفلها بيها
        nm.createNotificationChannel(
            NotificationChannel("tarteeli_fgs_v1", "مقفولة", NotificationManager.IMPORTANCE_NONE)
        )
        val id = service.fgsChannel()
        val ch = nm.getNotificationChannel(id)
        assertNotNull(ch)
        assertTrue("اختار قناة مقفولة", ch!!.importance != NotificationManager.IMPORTANCE_NONE)
        assertTrue("لازم يختار قناة بديلة", id != "tarteeli_fgs_v1")
    }

    @Test
    fun repeated_calls_are_stable() {
        val first = service.fgsChannel()
        val second = service.fgsChannel()
        assertEquals("القناة بتتغير كل مرة", first, second)
    }
}
