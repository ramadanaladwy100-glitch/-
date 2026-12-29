package com.example.data.notifications

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.util.concurrent.atomic.AtomicLong

/**
 * رفع مؤقت وآمن لمستوى صوت النظام (قناة المنبه أو الوسائط) أثناء تشغيل
 * الأذان أو الإقامة أو تنبيه قبل الصلاة، ثم إعادة المستوى الأصلي فور الانتهاء
 * أو الإيقاف أو حدوث خطأ.
 *
 * يحترم وضع «عدم الإزعاج» (DND) ولا يتجاوزه إطلاقاً بدون إذن النظام/المستخدم.
 * كما يحفظ القيمة الأصلية في SharedPreferences قبل أي تعديل حتى تُستعاد
 * تلقائياً عند إعادة تشغيل التطبيق أو الخدمة في حال أُغلقت العملية فجأة.
 */
object VolumeBoostManager {

    private const val PREFS = "tarteeli_volume_boost"
    private const val K_ACTIVE = "active"
    private const val K_STREAM = "stream"
    private const val K_PREV_INDEX = "prev_index"
    private const val K_APPLIED_AT = "applied_at"
    private const val K_OWNER = "owner"
    private const val MAX_STALE_MS = 10 * 60 * 1000L

    private val lock = Any()
    private val tokenGen = AtomicLong(1L)
    @Volatile private var activeToken: Long = 0L

    data class StreamStatus(
        val useAlarmStream: Boolean,
        val alarmPct: Int,
        val mediaPct: Int,
        val ringerMode: Int,
        val dndFilter: Int,
        val canModifyDndPolicy: Boolean
    ) {
        val isSilentOrVibrate: Boolean
            get() = ringerMode != AudioManager.RINGER_MODE_NORMAL

        val isDndBlocking: Boolean
            get() = Build.VERSION.SDK_INT >= 23 &&
                (dndFilter == NotificationManager.INTERRUPTION_FILTER_NONE ||
                    dndFilter == NotificationManager.INTERRUPTION_FILTER_PRIORITY ||
                    dndFilter == NotificationManager.INTERRUPTION_FILTER_ALARMS)

        val dndLabel: String
            get() = if (Build.VERSION.SDK_INT < 23) "غير مدعوم" else when (dndFilter) {
                NotificationManager.INTERRUPTION_FILTER_NONE -> "صمت كامل (عدم الإزعاج)"
                NotificationManager.INTERRUPTION_FILTER_ALARMS -> "المنبهات فقط (عدم الإزعاج)"
                NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "الأولوية فقط (عدم الإزعاج)"
                NotificationManager.INTERRUPTION_FILTER_ALL -> "مسموح بكل الإشعارات"
                else -> "عادي"
            }

        val ringerLabel: String
            get() = when (ringerMode) {
                AudioManager.RINGER_MODE_SILENT -> "صامت"
                AudioManager.RINGER_MODE_VIBRATE -> "اهتزاز"
                else -> "عادي"
            }

        fun warningText(): String? = buildList {
            if (Build.VERSION.SDK_INT >= 23 && dndFilter == NotificationManager.INTERRUPTION_FILTER_NONE) {
                add("وضع «عدم الإزعاج: صمت كامل» مفعّل — قد يمنع النظام سماع الصوت.")
            } else if (Build.VERSION.SDK_INT >= 23 && dndFilter == NotificationManager.INTERRUPTION_FILTER_PRIORITY) {
                add("وضع «عدم الإزعاج» مفعّل — يُفضّل استخدام قناة المنبه والسماح للتطبيق.")
            }
            if (!useAlarmStream && isSilentOrVibrate) {
                add("الهاتف على وضع $ringerLabel — قناة المنبه أنسب لضمان سماع الأذان.")
            }
            if (useAlarmStream && alarmPct == 0) {
                add("مستوى صوت المنبه في النظام 0%.")
            } else if (!useAlarmStream && mediaPct == 0) {
                add("مستوى صوت الوسائط في النظام 0%.")
            }
        }.joinToString(" • ").ifBlank { null }
    }

    data class BoostResult(
        val token: Long,
        val applied: Boolean,
        val streamName: String,
        val previousPct: Int,
        val activePct: Int,
        val warning: String? = null
    )

    data class TestResult(
        val ok: Boolean,
        val streamName: String,
        val beforePct: Int,
        val duringPct: Int,
        val afterPct: Int,
        val message: String
    )

    fun inspectStatus(context: Context): StreamStatus {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val alarmPct = am?.let { streamPercent(it, AudioManager.STREAM_ALARM) } ?: 100
        val mediaPct = am?.let { streamPercent(it, AudioManager.STREAM_MUSIC) } ?: 100
        val ringer = am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        val dnd = if (Build.VERSION.SDK_INT >= 23) {
            nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }
        val canPolicy = if (Build.VERSION.SDK_INT >= 23) {
            nm?.isNotificationPolicyAccessGranted == true
        } else true
        return StreamStatus(
            useAlarmStream = NotificationPrefs.useAlarmStream(context),
            alarmPct = alarmPct,
            mediaPct = mediaPct,
            ringerMode = ringer,
            dndFilter = dnd,
            canModifyDndPolicy = canPolicy
        )
    }

    /**
     * يرفع صوت القناة المستهدفة مؤقتاً إذا كان الخيار مفعّلاً ومستوى النظام أقل من المطلوب.
     * يحتفظ بالقيمة الأصلية الأولى في حال بدأ تشغيل آخر قبل انتهاء الأول.
     */
    fun boostFor(
        context: Context,
        useAlarmStream: Boolean,
        targetFraction: Float,
        enabled: Boolean = NotificationPrefs.autoBoostVolume(context)
    ): BoostResult {
        val appCtx = context.applicationContext
        val stream = if (useAlarmStream) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC
        val streamName = if (useAlarmStream) "قناة المنبه" else "قناة الوسائط"
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return BoostResult(0L, false, streamName, 0, 0, "تعذر الوصول إلى نظام الصوت.")
        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

        val maxIdx = am.getStreamMaxVolume(stream).coerceAtLeast(1)
        val currentIdx = am.getStreamVolume(stream).coerceIn(0, maxIdx)
        val currentPct = (currentIdx * 100 / maxIdx).coerceIn(0, 100)

        if (!enabled) {
            val warn = if (currentIdx == 0) "$streamName مكتومة (0%) وخيار الرفع التلقائي متوقف." else null
            return BoostResult(0L, false, streamName, currentPct, currentPct, warn)
        }

        // احترام وضع عدم الإزعاج الكامل وعدم محاولة تجاوزه بصمت
        if (Build.VERSION.SDK_INT >= 23 &&
            nm?.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE
        ) {
            return BoostResult(
                token = 0L,
                applied = false,
                streamName = streamName,
                previousPct = currentPct,
                activePct = currentPct,
                warning = "وضع «عدم الإزعاج: صمت كامل» مفعّل — لم يتم رفع الصوت احتراماً لإعدادات النظام."
            )
        }

        val targetIdx = (targetFraction.coerceIn(0f, 1f) * maxIdx).toInt().coerceIn(0, maxIdx)
        val targetPct = (targetIdx * 100 / maxIdx).coerceIn(0, 100)

        synchronized(lock) {
            val sp = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val alreadyActive = sp.getBoolean(K_ACTIVE, false)
            val savedStream = sp.getInt(K_STREAM, stream)

            // لو هناك رفع سابق لنفس القناة ما زال جارياً نُبقي على القيمة الأصلية الأولى
            if (!alreadyActive || savedStream != stream) {
                if (alreadyActive && savedStream != stream) {
                    restoreLocked(appCtx, am)
                }
                if (currentIdx >= targetIdx) {
                    return BoostResult(0L, false, streamName, currentPct, currentPct, null)
                }
                val token = tokenGen.incrementAndGet()
                // نحفظ النسخة الاحتياطية أولاً قبل تغيير صوت النظام
                sp.edit()
                    .putBoolean(K_ACTIVE, true)
                    .putInt(K_STREAM, stream)
                    .putInt(K_PREV_INDEX, currentIdx)
                    .putLong(K_APPLIED_AT, System.currentTimeMillis())
                    .putLong(K_OWNER, token)
                    .commit()
                activeToken = token

                return try {
                    am.setStreamVolume(stream, targetIdx, 0)
                    val actualIdx = am.getStreamVolume(stream).coerceIn(0, maxIdx)
                    val actualPct = (actualIdx * 100 / maxIdx).coerceIn(0, 100)
                    if (actualIdx <= currentIdx && currentIdx < targetIdx) {
                        clearBackup(sp)
                        activeToken = 0L
                        BoostResult(
                            0L, false, streamName, currentPct, actualPct,
                            "لم يسمح النظام برفع $streamName (قد يكون بسبب وضع عدم الإزعاج أو قيود الجهاز)."
                        )
                    } else {
                        BoostResult(token, true, streamName, currentPct, actualPct, null)
                    }
                } catch (_: SecurityException) {
                    clearBackup(sp)
                    activeToken = 0L
                    BoostResult(
                        0L, false, streamName, currentPct, currentPct,
                        "منع النظام تعديل مستوى $streamName (وضع عدم الإزعاج)."
                    )
                } catch (_: Exception) {
                    clearBackup(sp)
                    activeToken = 0L
                    BoostResult(
                        0L, false, streamName, currentPct, currentPct,
                        "تعذّر رفع مستوى $streamName مؤقتاً."
                    )
                }
            } else {
                // هناك رفع نشط لنفس القناة — نرفع فقط لو كان الهدف الجديد أعلى وننقل الملكية للأحدث
                val prevBackupIdx = sp.getInt(K_PREV_INDEX, currentIdx)
                val token = tokenGen.incrementAndGet()
                sp.edit().putLong(K_OWNER, token).putLong(K_APPLIED_AT, System.currentTimeMillis()).apply()
                activeToken = token
                if (currentIdx < targetIdx) {
                    runCatching { am.setStreamVolume(stream, targetIdx, 0) }
                }
                val actualPct = streamPercent(am, stream)
                val prevPct = (prevBackupIdx * 100 / maxIdx).coerceIn(0, 100)
                return BoostResult(token, true, streamName, prevPct, actualPct, null)
            }
        }
    }

    /** يعيد مستوى صوت النظام السابق إذا كان هذا الرمز هو المالك الحالي أو عند فرض الإعادة. */
    fun restore(context: Context, token: Long, force: Boolean = false): Boolean {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        synchronized(lock) {
            val sp = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (!sp.getBoolean(K_ACTIVE, false)) return false
            val owner = sp.getLong(K_OWNER, 0L)
            if (!force && token != 0L && owner != 0L && owner != token) {
                return false
            }
            return restoreLocked(appCtx, am)
        }
    }

    /** يُستدعى عند فتح التطبيق أو بدء الخدمة لاستعادة أي مستوى صوت لم يُستعَد بعد إغلاق مفاجئ. */
    fun restorePendingIfAny(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        synchronized(lock) {
            val sp = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (!sp.getBoolean(K_ACTIVE, false)) return
            val appliedAt = sp.getLong(K_APPLIED_AT, 0L)
            // إذا مر وقت طويل أو لم تعد العملية الحالية تملك القفل، نعيد الصوت الأصلي فوراً
            if (activeToken == 0L || System.currentTimeMillis() - appliedAt > MAX_STALE_MS) {
                restoreLocked(appCtx, am)
            }
        }
    }

    private fun restoreLocked(context: Context, am: AudioManager): Boolean {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stream = sp.getInt(K_STREAM, AudioManager.STREAM_ALARM)
        val prevIdx = sp.getInt(K_PREV_INDEX, -1)
        val restored = if (prevIdx >= 0) {
            val maxIdx = am.getStreamMaxVolume(stream).coerceAtLeast(1)
            val safeIdx = prevIdx.coerceIn(0, maxIdx)
            runCatching {
                am.setStreamVolume(stream, safeIdx, 0)
                true
            }.getOrDefault(false)
        } else {
            false
        }
        clearBackup(sp)
        activeToken = 0L
        return restored
    }

    private fun clearBackup(sp: android.content.SharedPreferences) {
        sp.edit()
            .putBoolean(K_ACTIVE, false)
            .remove(K_STREAM)
            .remove(K_PREV_INDEX)
            .remove(K_APPLIED_AT)
            .remove(K_OWNER)
            .commit()
    }

    private fun streamPercent(am: AudioManager, stream: Int): Int {
        val max = am.getStreamMaxVolume(stream).coerceAtLeast(1)
        return (am.getStreamVolume(stream) * 100 / max).coerceIn(0, 100)
    }

    /**
     * اختبار سريع لرفع مستوى الصوت وإعادته تلقائياً بعد ثانية دون تغيير أي إعداد دائم.
     */
    fun runQuickTest(
        context: Context,
        useAlarmStream: Boolean,
        targetFraction: Float,
        onComplete: (TestResult) -> Unit
    ) {
        val appCtx = context.applicationContext
        val stream = if (useAlarmStream) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC
        val streamName = if (useAlarmStream) "قناة المنبه" else "قناة الوسائط"
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (am == null) {
            onComplete(TestResult(false, streamName, 0, 0, 0, "تعذر الوصول إلى مدير الصوت."))
            return
        }
        val beforePct = streamPercent(am, stream)
        val boost = boostFor(appCtx, useAlarmStream, targetFraction, enabled = true)
        val duringPct = streamPercent(am, stream)
        if (!boost.applied) {
            val msg = boost.warning
                ?: "مستوى $streamName حالياً ($beforePct%) وهو أعلى من أو يساوي المستوى المطلوب (${(targetFraction * 100).toInt()}%)."
            onComplete(TestResult(true, streamName, beforePct, duringPct, beforePct, msg))
            return
        }
        Handler(Looper.getMainLooper()).postDelayed({
            restore(appCtx, boost.token, force = true)
            val afterPct = streamPercent(am, stream)
            val ok = afterPct == beforePct
            val msg = if (ok) {
                "نجح الاختبار: $streamName ارتفع من $beforePct% إلى $duringPct% ثم عاد إلى $afterPct% تلقائياً."
            } else {
                "تم الاختبار: ارتفع من $beforePct% إلى $duringPct% وعاد إلى $afterPct%."
            }
            onComplete(TestResult(ok, streamName, beforePct, duringPct, afterPct, msg))
        }, 1200L)
    }
}
