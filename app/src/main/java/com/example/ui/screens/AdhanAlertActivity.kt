package com.example.ui.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.widget.Toast
import com.example.data.notifications.AdhanPlayerService
import com.example.data.notifications.FsDiag
import com.example.ui.theme.MyApplicationTheme
import kotlin.random.Random

/**
 * شاشة الأذان الكاملة: تظهر فوق شاشة القفل عند دخول وقت الصلاة.
 * الخلفية رسم أصلي بالكود (سماء ليلية ومسجد) بدون أي أصول خارجية.
 */
class AdhanAlertActivity : ComponentActivity() {

    private val openedAtMs = SystemClock.elapsedRealtime()
    @Volatile private var playingSeen = false
    private val diagText = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        try {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            // نسخة قديمة من علم "اتظهر فوق شاشة القفل" للأجهزة القديمة
            @Suppress("DEPRECATION")
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        } catch (_: Exception) {}
        try {
            window.decorView.isFocusableInTouchMode = true
            window.decorView.requestFocus()
        } catch (_: Exception) {}
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                val km = getSystemService(KEYGUARD_SERVICE) as android.app.KeyguardManager
                km.requestDismissKeyguard(this, null)
            } else {
                @Suppress("DEPRECATION")
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)
            }
        } catch (_: Exception) {}

        // لما الأذان يخلص: نشيل "خلّي الشاشة شغالة" ونقفل الشاشة بعد ثواني
        try {
            androidx.core.content.ContextCompat.registerReceiver(
                this, alertReceiver,
                android.content.IntentFilter().apply {
                    addAction(AdhanPlayerService.ACTION_ADHAN_ENDED)
                    addAction(AdhanPlayerService.ACTION_ADHAN_PLAYING)
                    addAction(AdhanPlayerService.ACTION_ADHAN_FAILED)
                },
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistered = true
        } catch (_: Exception) {}
        // احتياطي: لو الإشعار ما وصلش، بعد ١٠ دقايق الشاشة تتحرر
        handler.postDelayed({ releaseScreen() }, 10 * 60_000L)

        // نتحقق فورًا من حالة الخدمة الفعلية لتفادي سباق استقبال البث الذي كان يشغّل إشعاراً صوتياً ثانياً بعد ٦ ثوانٍ
        if (AdhanPlayerService.isPlayingNow || AdhanPlayerService.isPreparingOrPlaying) {
            playingSeen = AdhanPlayerService.isPlayingNow
        }

        // لو الخدمة ما اشتغلتش من الريسيفر ولا تجهّز الصوت حالياً، الشاشة نفسها (وهي في المقدمة) تشغلها
        val audioFromService = intent.getBooleanExtra(EXTRA_AUDIO_IN_SERVICE, false)
        if (!audioFromService && !AdhanPlayerService.isPreparingOrPlaying && !AdhanPlayerService.isPlayingNow) {
            val started = AdhanPlayerService.start(
                this,
                iqama = false,
                prayerIndex = intent.getIntExtra(EXTRA_PRAYER_INDEX, -1),
                trial = intent.getBooleanExtra(com.example.data.notifications.AdhanNotificationScheduler.EXTRA_TRIAL, false)
            )
            FsDiag.record(this, "service", if (started) "الشاشة طلبت تشغيل الخدمة" else "الشاشة فشلت تطلب الخدمة")
        }
        // لو الصوت ما اشتغلش فعلياً في أول ١٠ ثوانٍ: نعرض التشخيص ونطلع إشعار احتياطي بدون تداخل
        handler.postDelayed({
            if (!playingSeen && !AdhanPlayerService.isPlayingNow && !AdhanPlayerService.isPreparingOrPlaying) {
                showDiagnosis("الصوت ما اشتغلش خلال ١٠ ثواني")
            }
        }, 10_000L)

        val prayerName = resolvePrayerName(intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "")
        val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME) ?: ""
        FsDiag.record(this, "adhan_screen", "اتفتحت: $prayerName")

        // لو الصوت شغال من الخدمة، نشيل إشعار الأذان عشان ما يطلعش كارت فوق الشاشة الكاملة.
        // لو الصوت نفسه جاي من الإشعار، بنسيبه في حاله.
        if (intent.getBooleanExtra(EXTRA_AUDIO_IN_SERVICE, false)) {
            try {
                val nm = androidx.core.app.NotificationManagerCompat.from(this)
                for (id in 100..104) nm.cancel(id)
            } catch (_: Exception) {}
        }

        setContent {
            MyApplicationTheme(darkTheme = true) {
                var prayedLabel by remember { mutableStateOf<String?>(null) }
                var prayedBusy by remember { mutableStateOf(false) }
                AdhanAlertContent(
                    prayerName = prayerName,
                    prayerTime = prayerTime,
                    prayedLabel = prayedLabel,
                    onStop = { closeWithoutRecording() },
                    onMute = {
                        FsDiag.record(this, "pray", "كتم الصوت")
                        stopAdhan()
                        cancelAdhanNotifications()
                    },
                    onPrayedNow = {
                        if (!prayedBusy) {
                            prayedBusy = true
                            // أول حاجة: أثر فوري إن الضغطة وصلت، وبعدها الشغل كله بره المين ثريد
                            prayedLabel = "بنسجل الصلاة..."
                            FsDiag.record(this, "pray", "ضغط صل الآن: $prayerName")
                            Thread {
                                val ok = markPrayer(prayerName)
                                try { cancelAdhanNotifications() } catch (_: Exception) {}
                                try { stopAdhan() } catch (_: Exception) {}
                                FsDiag.record(this, "pray", "النتيجة=$ok")
                                handler.post {
                                    prayedLabel = if (ok) "✓ اتسجلت صلاة $prayerName" else "مقدرتش أسجل، سجلها من متابعة الصلاة"
                                    try { Toast.makeText(this, prayedLabel, Toast.LENGTH_SHORT).show() } catch (_: Exception) {}
                                    handler.postDelayed({ hardClose() }, 1800)
                                }
                            }.start()
                        }
                    },
                    onOpenQibla = { openMain("qibla") },
                    onOpenQuran = { openMain("quran") },
                    onOpenSettings = { openMain("adhan_settings") }
                )
                diagText.value?.let { text ->
                    AlertDialog(
                        onDismissRequest = {},
                        title = { Text("الأذان مشتغلش — تشخيص") },
                        text = {
                            Column(
                                Modifier
                                    .heightIn(max = 420.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(text, fontSize = 12.sp)
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { retryPlayback() }) { Text("جرّب تاني") }
                        },
                        dismissButton = {
                            TextButton(onClick = { hardClose() }) { Text("إغلاق") }
                        }
                    )
                }
            }
        }
    }

    /** يعرض التشخيص بدل ما الشاشة تختفي، ويطلع إشعار بصوت كخطة بديلة فقط لو الخدمة غير شغالة فعلاً */
    private fun showDiagnosis(reason: String) {
        if (diagText.value != null || AdhanPlayerService.isPlayingNow) return
        releaseScreen()
        val body = buildString {
            appendLine("السبب: $reason")
            appendLine()
            appendLine(FsDiag.report(this@AdhanAlertActivity))
        }
        diagText.value = body
        FsDiag.record(this@AdhanAlertActivity, "diag", reason)
        if (!AdhanPlayerService.isPlayingNow && !AdhanPlayerService.isPreparingOrPlaying) {
            postLoudFallback()
        }
    }

    private fun postLoudFallback() {
        if (AdhanPlayerService.isPlayingNow || AdhanPlayerService.isPreparingOrPlaying) return
        try {
            com.example.data.notifications.AdhanNotificationScheduler.ensureChannels(this)
            val channel = com.example.data.notifications.NotificationPrefs.voiceChannelFor(
                this,
                intent.getIntExtra(EXTRA_PRAYER_INDEX, -1)
            )
            val n = androidx.core.app.NotificationCompat.Builder(this, channel)
                .setSmallIcon(com.example.R.mipmap.ic_launcher)
                .setContentTitle("حان الآن وقت الصلاة")
                .setContentText("اضغط لسماع الأذان")
                .setAutoCancel(true)
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                .build()
            androidx.core.app.NotificationManagerCompat.from(this).notify(90, n)
            FsDiag.record(this, "fallback", "إشعار بصوت")
        } catch (e: Exception) {
            FsDiag.record(this, "fallback", "فشل: ${e.javaClass.simpleName}")
        }
    }

    private fun retryPlayback() {
        diagText.value = null
        playingSeen = false
        cancelAdhanNotifications()
        val started = AdhanPlayerService.start(
            this,
            iqama = false,
            prayerIndex = intent.getIntExtra(EXTRA_PRAYER_INDEX, -1)
        )
        FsDiag.record(this, "service", "إعادة محاولة: $started")
        handler.postDelayed({
            if (!playingSeen && !AdhanPlayerService.isPlayingNow && !AdhanPlayerService.isPreparingOrPlaying) {
                showDiagnosis("إعادة المحاولة ما اشتغلتش")
            }
        }, 10_000L)
    }

    private val handler = Handler(Looper.getMainLooper())
    private var receiverRegistered = false
    private val alertReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: android.content.Context?, i: android.content.Intent?) {
            when (i?.action) {
                AdhanPlayerService.ACTION_ADHAN_PLAYING -> {
                    playingSeen = true
                    runCatching {
                        val nm = androidx.core.app.NotificationManagerCompat.from(this@AdhanAlertActivity)
                        nm.cancel(AdhanPlayerService.FALLBACK_NOTIF_ID_ACTIVITY)
                        nm.cancel(AdhanPlayerService.NOTIF_ID + 1)
                    }
                    FsDiag.record(this@AdhanAlertActivity, "player", "الصوت شغال")
                }
                AdhanPlayerService.ACTION_ADHAN_FAILED -> {
                    val reason = i.getStringExtra(AdhanPlayerService.EXTRA_FAILURE) ?: "فشل غير معروف"
                    showDiagnosis("الخدمة ما قدرتش تشغل الصوت ($reason)")
                }
                AdhanPlayerService.ACTION_ADHAN_ENDED -> {
                    FsDiag.record(this@AdhanAlertActivity, "pray", "الأذان خلص: تحرير الشاشة")
                    val age = SystemClock.elapsedRealtime() - openedAtMs
                    if (age < 8000 && !playingSeen && !AdhanPlayerService.isPlayingNow) {
                        // وقف فورًا من غير ما يشتغل: دي مش نهاية أذان، دي مشكلة
                        showDiagnosis("الخدمة وقفت بعد ${age / 1000} ثانية")
                    } else {
                        releaseScreen()
                        handler.postDelayed({ hardClose() }, 4000)
                    }
                }
            }
        }
    }

    /** يشيل علم إبقاء الشاشة شغالة فتنطفي زي أي شاشة */
    private fun releaseScreen() {
        try { window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } catch (_: Exception) {}
    }

    override fun onDestroy() {
        try { if (receiverRegistered) unregisterReceiver(alertReceiver) } catch (_: Exception) {}
        receiverRegistered = false
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
    @Volatile private var touchLogged = false

    /** تشخيص: هل اللمسة وصلت للشاشة أصلاً؟ */
    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev?.action == MotionEvent.ACTION_DOWN && !touchLogged) {
            touchLogged = true
            FsDiag.record(this, "tap", "لمسة وصلت للشاشة")
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun resolvePrayerName(raw: String): String {
        val clean = raw.replace("حان الآن وقت", "").replace("صلاة", "").trim()
        if (clean.isBlank()) {
            val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            return when {
                h < 6 -> "الفجر"
                h < 12 -> "الظهر"
                h < 16 -> "العصر"
                h < 19 -> "المغرب"
                else -> "العشاء"
            }
        }
        return clean
    }

    /** يسجّل الصلاة في متابعة الصلاة ويحدّث الودجت. بيرجع false لو مقدرش. */
    private fun markPrayer(name: String): Boolean {
        return try {
            val clean = name.replace("صلاة", "").trim()
            var idx = com.example.data.more.MoreStore.PRAYERS.indexOfFirst { clean.contains(it) }
            if (idx < 0) idx = com.example.data.more.MoreStore.PRAYERS.indexOfFirst { clean.contains(it.removePrefix("ال")) }
            if (idx < 0) {
                false
            } else {
                com.example.data.more.MoreStore.markPrayer(this, com.example.data.more.MoreStore.dayKey(0), idx)
                try { com.example.data.more.PrayerWidgetProvider.refresh(this) } catch (_: Exception) {}
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    /** يشيل إشعار الأذان وإشعارات الاحتياط (ومعه الشاشة الكاملة المرتبطة به) */
    private fun cancelAdhanNotifications() {
        try {
            val nm = androidx.core.app.NotificationManagerCompat.from(this)
            for (id in 100..110) nm.cancel(id)
            nm.cancel(AdhanPlayerService.FALLBACK_NOTIF_ID_ACTIVITY)
            nm.cancel(AdhanPlayerService.NOTIF_ID + 1)
        } catch (_: Exception) {}
    }

    /** إغلاق بدون تسجيل (زرار X) */
    private fun closeWithoutRecording() {
        FsDiag.record(this, "pray", "إغلاق بدون تسجيل")
        stopAdhan()
        cancelAdhanNotifications()
        hardClose()
    }

    private fun hardClose() {
        try {
            finishAndRemoveTask()
        } catch (_: Exception) {
            finish()
        }
    }

    private fun stopAdhan() {
        try {
            startService(
                android.content.Intent(this, AdhanPlayerService::class.java)
                    .setAction(AdhanPlayerService.ACTION_STOP)
            )
        } catch (_: Exception) {}
    }

    private fun openMain(target: String) {
        stopAdhan()
        try {
            val launch = (packageManager.getLaunchIntentForPackage(packageName)
                ?: android.content.Intent(this, com.example.MainActivity::class.java))
            launch.putExtra("navigate_to", target)
            launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
            startActivity(launch)
        } catch (_: Exception) {}
        finish()
    }

    companion object {
        const val EXTRA_PRAYER_NAME = "prayer_name"
        const val EXTRA_PRAYER_TIME = "prayer_time"

        /** الصوت شغال من الخدمة، فممكن نشيل إشعار الأذان من غير ما نقطع الصوت */
        const val EXTRA_AUDIO_IN_SERVICE = "audio_in_service"

        /** رقم الصلاة (0..4) عشان الشاشة تشغل نفس صوت الأذان */
        const val EXTRA_PRAYER_INDEX = "prayer_index"
    }
}

@Composable
fun AdhanAlertContent(
    prayerName: String,
    prayerTime: String,
    onStop: () -> Unit,
    onPrayedNow: () -> Unit,
    prayedLabel: String? = null,
    onMute: () -> Unit = onStop,
    onOpenQibla: () -> Unit,
    onOpenQuran: () -> Unit,
    onOpenSettings: () -> Unit
) {
    // الساعة بس هي اللي تتعرض كبيرة: نص قصير فيه أرقام. أي نص تاني (زي كلمات الأذان)
    // مينفعش يتحط بخط 72، لأنه بيلتف على كذا سطر ويبقى ملخبط.
    val clockText = prayerTime.trim()
    val showClock = clockText.isNotEmpty() && clockText.length <= 8 && clockText.any { it.isDigit() }
    val prayerLine = prayerName.trim().let { if (it.startsWith("حان")) it else "حان الآن وقت صلاة $it" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("adhan_alert_screen")
    ) {
        MosqueNightBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // top icons: settings, volume, close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AlertIcon(icon = { Icon(Icons.Default.Settings, null, tint = Color.White) }, tag = "alert_settings_btn") { onOpenSettings() }
                    AlertIcon(icon = { Icon(Icons.Default.VolumeOff, null, tint = Color.White) }, tag = "alert_mute_btn") { onMute() }
                }
                AlertIcon(icon = { Icon(Icons.Default.Close, null, tint = Color.White) }, tag = "alert_close_btn") { onStop() }
            }

            Spacer(modifier = Modifier.weight(1f))

            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(260.dp)) {
                    drawCircle(Color.White.copy(alpha = 0.05f))
                    drawCircle(
                        color = Color(0xFFFFD97A).copy(alpha = 0.22f),
                        radius = size.minDimension * 0.40f,
                        style = Stroke(width = 2f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f),
                        radius = size.minDimension * 0.47f,
                        style = Stroke(width = 1f)
                    )
                }
                if (showClock) {
                    Text(
                        text = clockText,
                        fontSize = 72.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.testTag("alert_time")
                    )
                }
            }
            Text(
                text = prayerLine,
                fontSize = 22.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = Color(0xFFFFD97A),
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alert_prayer_name")
            )

            Spacer(modifier = Modifier.weight(1.6f))

            if (prayedLabel != null) {
                // تأكيد واضح إن الصلاة اتسجلت
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1E9E5A),
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("alert_prayed_confirm")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(prayedLabel, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                    }
                }
            } else {
                Button(
                    onClick = onPrayedNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("alert_prayed_btn"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E9E5A))
                ) {
                    Text("صل الآن", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AlertShortcut(
                    label = "القبلة",
                    icon = { Icon(Icons.Default.Explore, null, tint = Color.White) },
                    tag = "alert_qibla_btn",
                    modifier = Modifier.weight(1f)
                ) { onOpenQibla() }
                AlertShortcut(
                    label = "القرآن",
                    icon = { Icon(Icons.Default.MenuBook, null, tint = Color.White) },
                    tag = "alert_quran_btn",
                    modifier = Modifier.weight(1f)
                ) { onOpenQuran() }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun AlertIcon(icon: @Composable () -> Unit, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .clickable { onClick() }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) { icon() }
}

@Composable
private fun AlertShortcut(
    label: String,
    icon: @Composable () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .clickable { onClick() }
            .padding(vertical = 12.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

/** خلفية ليلية أصلية: سماء متدرجة ونجوم ومسجد بقبة ومئذنتين، مرسومة بالكود. */
@Composable
fun MosqueNightBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // night sky
        drawRect(
            Brush.verticalGradient(
                listOf(Color(0xFF07182E), Color(0xFF0E2F45), Color(0xFF14425A))
            )
        )

        // stars
        val rnd = Random(7)
        repeat(70) {
            val x = rnd.nextFloat() * w
            val y = rnd.nextFloat() * h * 0.55f
            val r = 1.5f + rnd.nextFloat() * 2.5f
            drawCircle(Color.White.copy(alpha = 0.25f + rnd.nextFloat() * 0.5f), r, Offset(x, y))
        }

        // crescent moon
        val moonCenter = Offset(w * 0.78f, h * 0.14f)
        val moonR = w * 0.07f
        drawCircle(Color(0xFFFFD97A), moonR, moonCenter)
        drawCircle(Color(0xFF07182E), moonR * 0.85f, Offset(moonCenter.x + moonR * 0.35f, moonCenter.y - moonR * 0.15f))

        // glow behind the mosque
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFF2E6B8A).copy(alpha = 0.8f), Color.Transparent),
                center = Offset(w / 2f, h * 0.62f),
                radius = w * 0.7f
            ),
            radius = w * 0.7f,
            center = Offset(w / 2f, h * 0.62f)
        )

        drawMosque(w, h)
    }
}

private fun DrawScope.drawMosque(w: Float, h: Float) {
    val silhouette = Color(0xFF04121F)
    val groundY = h

    // main building
    drawRect(silhouette, topLeft = Offset(w * 0.18f, h * 0.72f), size = Size(w * 0.64f, h * 0.28f))

    // dome
    val domePath = Path().apply {
        moveTo(w * 0.30f, h * 0.72f)
        cubicTo(w * 0.30f, h * 0.55f, w * 0.70f, h * 0.55f, w * 0.70f, h * 0.72f)
        close()
    }
    drawPath(domePath, silhouette)

    // dome finial
    drawRect(silhouette, topLeft = Offset(w * 0.492f, h * 0.50f), size = Size(w * 0.016f, h * 0.075f))
    drawCircle(silhouette, w * 0.016f, Offset(w * 0.5f, h * 0.50f))

    // minarets
    listOf(w * 0.10f, w * 0.86f).forEach { x ->
        drawRect(silhouette, topLeft = Offset(x, h * 0.42f), size = Size(w * 0.045f, h * 0.58f))
        // balcony
        drawRect(silhouette, topLeft = Offset(x - w * 0.012f, h * 0.55f), size = Size(w * 0.069f, h * 0.018f))
        // cap
        val cap = Path().apply {
            moveTo(x - w * 0.008f, h * 0.42f)
            lineTo(x + w * 0.0225f, h * 0.36f)
            lineTo(x + w * 0.053f, h * 0.42f)
            close()
        }
        drawPath(cap, silhouette)
    }

    // arched door with warm light
    val doorPath = Path().apply {
        moveTo(w * 0.44f, groundY)
        lineTo(w * 0.44f, h * 0.86f)
        cubicTo(w * 0.44f, h * 0.80f, w * 0.56f, h * 0.80f, w * 0.56f, h * 0.86f)
        lineTo(w * 0.56f, groundY)
        close()
    }
    drawPath(doorPath, Color(0xFFFFD97A).copy(alpha = 0.9f))

    // small windows
    listOf(0.24f, 0.34f, 0.62f, 0.72f).forEach { fx ->
        drawRect(
            Color(0xFFFFD97A).copy(alpha = 0.55f),
            topLeft = Offset(w * fx, h * 0.80f),
            size = Size(w * 0.035f, h * 0.05f)
        )
    }
}
