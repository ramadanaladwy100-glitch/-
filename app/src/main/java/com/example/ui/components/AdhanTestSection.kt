package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.notifications.AdhanEventLog
import com.example.data.notifications.AdhanNotificationScheduler
import com.example.data.notifications.NotificationPrefs
import com.example.data.notifications.OemPowerHelper
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * قسم «اختبار الأذان» الحقيقي:
 * يستخدم نفس AlarmManager + AdhanReceiver + AdhanPlayerService المستخدم للصلوات الفعلية
 * ويعمل بعد إغلاق التطبيق وقفل الشاشة، مع عدّاد تنازلي وسجل تشخيص كامل.
 */
@Composable
fun AdhanTestSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    var activeTest by remember { mutableStateOf(AdhanNotificationScheduler.getActiveAdhanTest(context)) }
    var lastError by remember { mutableStateOf(AdhanNotificationScheduler.lastTestError(context)) }
    var readiness by remember { mutableStateOf(OemPowerHelper.inspect(context)) }
    var events by remember { mutableStateOf(AdhanEventLog.recent(context, 12)) }
    var showLog by remember { mutableStateOf(false) }
    var showOemSteps by remember { mutableStateOf(OemPowerHelper.isTranssionDevice()) }
    var useAlarmStream by remember { mutableStateOf(NotificationPrefs.useAlarmStream(context)) }
    var tick by remember { mutableStateOf(0) }

    fun refreshAll() {
        activeTest = AdhanNotificationScheduler.getActiveAdhanTest(context)
        lastError = AdhanNotificationScheduler.lastTestError(context)
        readiness = OemPowerHelper.inspect(context)
        events = AdhanEventLog.recent(context, 12)
    }

    DisposableEffect(lifecycle, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshAll()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(activeTest != null, tick) {
        if (activeTest != null) {
            delay(1000L)
            refreshAll()
            tick++
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("adhan_test_section"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // العنوان
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AlarmOn, contentDescription = null, tint = primary)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "اختبار الأذان",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "يستخدم نفس AlarmManager والمؤذن الفعلي، ويعمل بعد إغلاق التطبيق وقفل الشاشة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // قناة الصوت: قناة المنبه تتجاوز كتم الوسائط
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "تشغيل الأذان على قناة المنبه",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (useAlarmStream) "مفعّل — مستوى المنبه في الجهاز: ${readiness.alarmVolumePct}%"
                            else "قناة الوسائط — مستوى الوسائط في الجهاز: ${readiness.mediaVolumePct}%",
                            fontSize = 11.sp,
                            color = if (readiness.volumeWarning != null) errorColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = useAlarmStream,
                        onCheckedChange = {
                            useAlarmStream = it
                            NotificationPrefs.setUseAlarmStream(context, it)
                            refreshAll()
                        },
                        modifier = Modifier.testTag("adhan_alarm_stream_switch")
                    )
                }
            }

            // أزرار الجدولة (1 / 5 / 10 دقائق)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1 to "بعد دقيقة", 5 to "بعد 5 دقائق", 10 to "بعد 10 دقائق").forEach { (mins, label) ->
                    Button(
                        onClick = {
                            val result = AdhanNotificationScheduler.scheduleAdhanTest(context, mins)
                            lastError = result.warningOrError
                            refreshAll()
                            tick++
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("adhan_test_${mins}m_btn"),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }

            // بطاقة العدّاد التنازلي للاختبار النشط
            activeTest?.let { test ->
                val remSec = (test.remainingMs / 1000L).coerceAtLeast(0L)
                val mm = remSec / 60L
                val ss = remSec % 60L
                val targetTime = SimpleDateFormat("hh:mm:ss a", Locale("ar")).format(Date(test.triggerAtMs))
                val modeLabel = when (test.mode) {
                    "alarmclock" -> "AlarmClock (الأقوى ضد السكون)"
                    "exact_idle" -> "Exact & AllowWhileIdle"
                    "inexact" -> "غير دقيق (إذن المنبهات مقفول)"
                    else -> test.mode
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = primary.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adhan_test_active_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الاختبار مجدول ويعمل في الخلفية",
                                fontWeight = FontWeight.Bold,
                                color = primary,
                                fontSize = 13.sp
                            )
                            Text(
                                text = String.format(Locale.US, "%02d:%02d", mm, ss),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = primary,
                                modifier = Modifier.testTag("adhan_test_countdown")
                            )
                        }
                        Text(
                            text = "الموعد: $targetTime • المؤذن: ${test.voiceTitle}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "آلية الجدولة: $modeLabel",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "يمكنك الآن إغلاق التطبيق وقفل الشاشة وانتظار انطلاق الأذان.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                AdhanNotificationScheduler.cancelAdhanTest(context)
                                lastError = null
                                refreshAll()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("adhan_test_cancel_btn"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = errorColor),
                            border = BorderStroke(1.dp, errorColor.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إلغاء الاختبار", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // رسالة خطأ أو تحذير إن وجد
            lastError?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = errorColor.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, errorColor.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adhan_test_warning")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = errorColor, modifier = Modifier.size(18.dp))
                        Text(msg, fontSize = 12.sp, color = errorColor)
                    }
                }
            }

            // حالة الأذونات والبطارية (مختصرة وواضحة)
            ReadinessRow(
                label = "المنبهات الدقيقة",
                ok = readiness.exactAlarmAllowed,
                actionLabel = "تفعيل",
                onAction = { OemPowerHelper.openExactAlarmSettings(context) }
            )
            ReadinessRow(
                label = "الإشعارات",
                ok = readiness.notificationsEnabled,
                actionLabel = "تفعيل",
                onAction = { OemPowerHelper.openNotificationSettings(context) }
            )
            ReadinessRow(
                label = "استثناء البطارية (بدون قيود)",
                ok = readiness.batteryExempt,
                actionLabel = "إعداد",
                onAction = { OemPowerHelper.openBatteryOptimization(context) }
            )

            // إرشادات خاصة بهاتف itel / Transsion وغيرها
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "إعدادات الخلفية لجهاز ${readiness.oemLabel}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { showOemSteps = !showOemSteps },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (showOemSteps) "إخفاء" else "عرض", fontSize = 12.sp)
                        }
                    }
                    if (showOemSteps) {
                        OemPowerHelper.instructions().forEachIndexed { i, step ->
                            Text("${i + 1}. $step", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { OemPowerHelper.openAutoStartSettings(context) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("adhan_oem_autostart_btn"),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text("التشغيل التلقائي", fontSize = 11.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { OemPowerHelper.openAppDetails(context) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("adhan_oem_appdetails_btn"),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text("إعدادات التطبيق", fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // سجل مراحل الأذان (الجدولة / الاستقبال / الصوت / الاكتمال / الأخطاء)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        refreshAll()
                        showLog = !showLog
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("adhan_test_log_toggle")
                ) {
                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showLog) "إخفاء سجل الأذان" else "عرض سجل الأذان (${events.size})", fontSize = 12.sp)
                }
                if (showLog && events.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            AdhanEventLog.clear(context)
                            refreshAll()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("adhan_test_log_clear")
                    ) {
                        Text("مسح", fontSize = 12.sp, color = errorColor)
                    }
                }
            }

            if (showLog) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adhan_test_log_box")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (events.isEmpty()) {
                            Text("لا توجد أحداث مسجلة بعد.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            events.forEach { ev ->
                                val tone = when (ev.stage) {
                                    AdhanEventLog.STAGE_AUDIO_COMPLETED, AdhanEventLog.STAGE_AUDIO_STARTED -> primary
                                    AdhanEventLog.STAGE_FAILED, AdhanEventLog.STAGE_MISSED -> errorColor
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                Text(
                                    text = "${ev.timeText()} • ${ev.stageArabic()}: ${ev.detail}",
                                    fontSize = 11.sp,
                                    color = tone,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadinessRow(
    label: String,
    ok: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (ok) FontWeight.Normal else FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (!ok) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(actionLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            Text(
                text = "مفعّل",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
