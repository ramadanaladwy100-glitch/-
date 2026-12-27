package com.example.data.notifications

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.R

/**
 * زرار «اختبار الأذان بعد ٢٠ ثانية» كان بيعتمد على منبّه دقيق. لو إذن المنبهات الدقيقة مقفول،
 * أندرويد بيحوّله لمنبّه غير دقيق وممكن يتأخر دقايق — فالمستخدم يحس إن التجربة مش شغالة.
 *
 * الخدمة دي بتستنى المدة جوه التطبيق نفسه (خدمة في المقدمة فمش بيتقتل) وبعدها بتشغّل نفس
 * مسار الأذان الحقيقي. جدولة الأذان العادي في معاده ما اتلمستش.
 */
class TestAdhanDelayService : Service() {

    @Volatile private var worker: Thread? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return try {
            val seconds = intent?.getIntExtra(EXTRA_SECONDS, 20) ?: 20
            if (intent?.action == ACTION_CANCEL) {
                FsDiag.record(this, "test_delay", "المستخدم ألغى التجربة")
                finish()
                return START_NOT_STICKY
            }
            AdhanNotificationScheduler.ensureChannels(this)
            val cancelIntent = PendingIntent.getService(
                this, 1,
                Intent(this, TestAdhanDelayService::class.java).setAction(ACTION_CANCEL),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification: Notification = NotificationCompat.Builder(this, AdhanNotificationScheduler.CHANNEL_PRE)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("تجربة الأذان")
                .setContentText("هيشتغل خلال $seconds ثانية")
                .setSilent(true)
                .setOngoing(true)
                .addAction(0, "إلغاء التجربة", cancelIntent)
                .build()
            try {
                if (Build.VERSION.SDK_INT >= 29) {
                    ServiceCompat.startForeground(this, NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                } else {
                    startForeground(NOTIF_ID, notification)
                }
            } catch (e: Exception) {
                if (Build.VERSION.SDK_INT >= 26) {
                    FsDiag.record(this, "test_delay", "تعذر بدء خدمة المقدمة: ${e.javaClass.simpleName}")
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
            FsDiag.record(this, "test_delay", "العد التنازلي بدأ: $seconds ثانية")
            worker = Thread {
                try {
                    Thread.sleep(seconds * 1000L)
                    FsDiag.record(this, "test_delay", "الوقت خلص — بنشغّل مسار الأذان")
                    AdhanNotificationScheduler.testNow(this)
                } catch (_: Throwable) {
                } finally {
                    finish()
                }
            }.also { it.start() }
            START_NOT_STICKY
        } catch (t: Throwable) {
            CrashLog.record(this, "service/test_delay", t)
            stopSelf()
            START_NOT_STICKY
        }
    }

    /** يقفل الإشعار المؤقت ويوقف الخدمة نفسها، سواء اشتغلت أو اتلغت */
    private fun finish() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        try { stopSelf() } catch (_: Exception) {}
    }

    override fun onDestroy() {
        worker?.interrupt()
        worker = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_SECONDS = "seconds"
        const val ACTION_CANCEL = "com.example.action.CANCEL_TEST_ADHAN"
        private const val NOTIF_ID = 9101

        fun start(context: Context, seconds: Int = 20): Boolean = try {
            val i = Intent(context, TestAdhanDelayService::class.java).putExtra(EXTRA_SECONDS, seconds)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
