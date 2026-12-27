package com.example.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.media.AudioManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.audio.AyahReciters
import com.example.data.more.HijriUtils
import com.example.data.notifications.AdhanPlayerService
import com.example.data.quran.QuranDataProvider
import com.example.data.quran.QuranRub
import com.example.data.quran.QuranSurahTextProvider
import com.example.data.tv.TvAyahPlayer
import com.example.data.tv.TvBackground
import com.example.data.tv.TvDisplayMode
import com.example.data.tv.TvPrefs
import com.example.data.tv.TvSettings
import com.example.ui.viewmodel.TarteeliViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * وصّلة وضع التلفزيون: بتمسك المشغّل الحقيقي (ملفات آية-آية)، الاتجاه الأفقي،
 * ملء الشاشة، إبقاء الشاشة صاحية، الساعة، وحفظ الإعدادات — والشاشة نفسها [TvModeScreen]
 * بتبقى عرض صافي.
 */
@Composable
fun TvModeHost(
    viewModel: TarteeliViewModel,
    surahNumber: Int,
    startAyah: Int,
    reciterId: String?,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }

    // السورة الحالية بقت حالة: وضع التلفزيون بيكمّل أوتوماتيك على اللي بعدها زي قناة شغالة
    var currentSurahNumber by remember(surahNumber) { mutableIntStateOf(surahNumber) }
    val surah = remember(currentSurahNumber) {
        QuranDataProvider.surahList.firstOrNull { it.number == currentSurahNumber } ?: QuranDataProvider.surahList.first()
    }
    val ayahs = remember(surah.number) { QuranSurahTextProvider.getAyahsForSurah(surah.number) }
    val total = ayahs.size.coerceAtLeast(surah.versesCount)

    // القارئ: اللي كان شغّال، وإلا آخر واحد محفوظ، وإلا العفاسي
    val reciter = remember(reciterId) {
        val saved = TvPrefs.lastPosition(context).third
        val id = reciterId ?: saved
        viewModel.audioRepo.recitersList.firstOrNull { it.id == id }
            ?: viewModel.audioRepo.recitersList.firstOrNull { it.id == "afasy" }
            ?: viewModel.audioRepo.recitersList.first()
    }
    val folder = AyahReciters.FROM_APP_ID[reciter.id]
    val supported = folder != null

    val cache = remember { com.example.data.tv.TvAyahCache(context) }
    val player = remember { TvAyahPlayer(context, cache) }
    val playback by player.state.collectAsState()

    var settings by remember { mutableStateOf(TvPrefs.load(context)) }
    var controlsVisible by remember { mutableStateOf(true) }
    var index by remember { mutableIntStateOf((startAyah - 1).coerceIn(0, (total - 1).coerceAtLeast(0))) }

    // بانر الأذان: بيبدأ من وقت الصلاة نفسه (نفس مواقيت التطبيق) ويفضل لحد ما الأذان يخلص
    var soundTitle by remember { mutableStateOf<String?>(null) }
    var soundActive by remember { mutableStateOf(false) }
    var windowTitle by remember { mutableStateOf<String?>(null) }
    var pausedForAdhan by remember { mutableStateOf(false) }
    var dismissedTitle by remember { mutableStateOf<String?>(null) }
    val bannerTitle = (if (soundActive) soundTitle else windowTitle)?.takeIf { it != dismissedTitle }

    /** اسم الصلاة اللي وقتها الآن من نفس مواقيت التطبيق (الشروق مش أذان) */
    fun prayerTitleAt(cal: Calendar): String? {
        val times = viewModel.prayerTimes.value
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val prayers = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha)
        for (p in prayers) {
            val diff = nowMinutes - (p.hour24 * 60 + p.minute)
            if (diff in 0 until ADHAN_WINDOW_MINUTES) return "أذان ${p.nameArabic}"
        }
        return null
    }

    // استقبال الأذان الفعلي من خدمة الأذان: توقيف التلاوة مؤقتًا والرجوع بعد الأذان
    DisposableEffect(Unit) {
        val filter = IntentFilter(AdhanPlayerService.ACTION_ADHAN_PLAYING).apply {
            addAction(AdhanPlayerService.ACTION_ADHAN_ENDED)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                when (intent?.action) {
                    AdhanPlayerService.ACTION_ADHAN_PLAYING -> {
                        soundActive = true
                        soundTitle = prayerTitleAt(Calendar.getInstance()) ?: "الأذان"
                        dismissedTitle = null
                        if (player.state.value.playing) {
                            player.pause()
                            pausedForAdhan = true
                        }
                    }
                    AdhanPlayerService.ACTION_ADHAN_ENDED -> {
                        soundActive = false
                        soundTitle = null
                        if (pausedForAdhan) {
                            player.resume()
                            pausedForAdhan = false
                        }
                    }
                }
            }
        }
        try {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        } catch (_: Exception) {
        }
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    // بنوقف صوت المشغل العادي عشان ما يبقاش فيه صوتين
    DisposableEffect(Unit) {
        try { viewModel.audioManager.stop() } catch (_: Exception) {}
        onDispose { }
    }

    // تشغيل الآيات (أو إعلان إن القارئ مش مدعوم)
    LaunchedEffect(surah.number, reciter.id) {
        // الأولوية للسورة المحمّلة على الجهاز: ملف واحد كامل + أوقات الآيات = تشغيل أوفلاين
        // من غير أي إنترنت. لو الملف مش موجود أو الأوقات مش مطابقة، بنرجع لملفات الآية-آية.
        val downloads = com.example.data.download.SurahDownloadManager.get(context)
        val timings = com.example.data.audio.OfflineAyahTimings.get(context)
        val localFile = if (supported && downloads.isDownloaded(reciter.id, surah.number))
            downloads.localFile(reciter.id, surah.number) else null

        // لما السورة تخلص فعلًا (الصوت، مش مؤقت): نكمّل على اللي بعدها لو محمّلة،
        // وإلا نقف ونكتب سطر واضح، وآخر سورة (١١٤) نقف بهدوء.
        val advance = {
            when (val d = com.example.data.tv.tvAdvanceDecision(surah.number) { next ->
                supported && downloads.isDownloaded(reciter.id, next) && timings.hasReciter(reciter.id)
            }) {
                is com.example.data.tv.TvAdvance.Next -> { index = 0; currentSurahNumber = d.surah }
                is com.example.data.tv.TvAdvance.NotDownloaded -> player.notice("السورة الجاية مش محمّلة")
                com.example.data.tv.TvAdvance.End -> Unit
            }
        }

        if (localFile != null && timings.hasReciter(reciter.id)) {
            player.startLocal(
                file = localFile,
                timings = timings,
                reciterId = reciter.id,
                surah = surah.number,
                ayahCount = total,
                fromIndex = index,
                onFallback = {
                    // الأوقات مش مطابقة للملف المحمّل: منسيبش الشاشة فاضية، نرجع لملفات الآيات
                    if (supported) player.start(folder!!, surah.number, total, index, advance) else player.stop()
                },
                onSurahFinished = advance
            )
        } else if (supported) {
            player.start(folder!!, surah.number, total, index, advance)
        } else {
            player.stop()
        }
    }

    // الشاشة تفضل صاحية طول ما الوضع مفتوح، وترجع طبيعية أول ما يخرج
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // ملء الشاشة + الاتجاه الأفقي، والرجوع طبيعي عند الخروج
    DisposableEffect(view) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        val previousOrientation = activity?.requestedOrientation
        try {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } catch (_: Exception) {
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            try {
                activity?.requestedOrientation = previousOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            } catch (_: Exception) {
            }
        }
    }

    // الساعة والتاريخ
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            if (!soundActive) windowTitle = prayerTitleAt(Calendar.getInstance())
            delay(1000)
        }
    }
    val clock = remember(now) {
        // زي التطبيق: ١٢ ساعة مع ص/م، والدقايق بخانتين
        val cal = Calendar.getInstance().apply { time = now }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val hour12 = if (hour24 % 12 == 0) 12 else hour24 % 12
        val minute = cal.get(Calendar.MINUTE)
        val mm = com.example.ui.screens.arabicNumber(minute / 10) + com.example.ui.screens.arabicNumber(minute % 10)
        val suffix = if (hour24 < 12) "ص" else "م"
        com.example.ui.screens.arabicNumber(hour12) + ":" + mm + " " + suffix
    }
    val hijri = remember(now) {
        val h = HijriUtils.of(now.time)
        "${com.example.ui.screens.arabicNumber(h.day)} ${HijriUtils.MONTHS_AR.getOrElse(h.month) { "" }} ${com.example.ui.screens.arabicNumber(h.year)} هـ"
    }
    val gregorian = remember(now) {
        // نفس صيغة القالب: 2026-12-23 فوق، واليوم تحته
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
        val wd = SimpleDateFormat("EEEE", Locale("ar")).format(now)
        "$d\n$wd"
    }
    val nextPrayerInfo = remember(now, viewModel.prayerTimes.value) {
        val times = viewModel.prayerTimes.value
        val cal = Calendar.getInstance().apply { time = now }
        val nowSeconds = cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)
        val prayers = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha)
        val next = prayers.firstOrNull { (it.hour24 * 3600 + it.minute * 60) > nowSeconds } ?: prayers.first()
        var diffSec = (next.hour24 * 3600 + next.minute * 60) - nowSeconds
        if (diffSec < 0) diffSec += 24 * 3600
        val h = diffSec / 3600
        val m = (diffSec % 3600) / 60
        val s = diffSec % 60
        val hh = com.example.ui.screens.arabicNumber(h / 10) + com.example.ui.screens.arabicNumber(h % 10)
        val mm = com.example.ui.screens.arabicNumber(m / 10) + com.example.ui.screens.arabicNumber(m % 10)
        val ss = com.example.ui.screens.arabicNumber(s / 10) + com.example.ui.screens.arabicNumber(s % 10)
        next.nameArabic to "$hh:$mm:$ss"
    }

    // الصوت
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    var volume by remember { mutableIntStateOf(audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0) }
    val maxVolume = remember { audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15 }

    // حفظ آخر موضع
    LaunchedEffect(index, surah.number, reciter.id) {
        TvPrefs.savePosition(context, surah.number, index + 1, reciter.id)
    }

    // تتبّع الآية الحالية من المشغّل
    LaunchedEffect(playback.index) {
        if (playback.index != index) index = playback.index
    }

    val currentAyah = ayahs.getOrNull(index)?.text ?: ""
    val nextAyahs = if (settings.mode == TvDisplayMode.MULTI) {
        (1..2).mapNotNull { step -> ayahs.getOrNull(index + step)?.text }
    } else emptyList()

    TvModeScreen(
        state = TvModeState(
            surahName = surah.name,
            surahNumber = surah.number,
            ayahNumber = index + 1,
            totalAyahs = total,
            reciterName = reciter.name,
            currentAyah = currentAyah,
            nextAyahs = nextAyahs,
            settings = settings,
            playback = playback,
            clock = clock,
            hijriDate = hijri,
            gregorianDate = gregorian,
            juz = ayahs.getOrNull(index)?.juz ?: surah.juz,
            hizb = ayahs.getOrNull(index)?.hizb ?: 1,
            page = ayahs.getOrNull(index)?.page ?: 0,
            volume = volume,
            maxVolume = maxVolume,
            noSync = !supported,
            controlsVisible = controlsVisible,
            adhanTitle = bannerTitle,
            nextPrayerLabel = nextPrayerInfo.first,
            nextPrayerCountdown = nextPrayerInfo.second
        ),
        onToggleControls = { controlsVisible = !controlsVisible },
        onPlayPause = { if (supported) player.toggle() },
        onNext = { if (supported) player.next() },
        onPrevious = { if (supported) player.previous() },
        onExit = { onExit() },
        onVolume = { v ->
            volume = v.coerceIn(0, maxVolume)
            try {
                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
            } catch (_: Exception) {
            }
        },
        onFontScale = { scale ->
            settings = settings.copy(fontScale = scale.coerceIn(0.7f, 1.6f))
            TvPrefs.save(context, settings)
        },
        onMode = {
            settings = settings.copy(mode = if (settings.mode == TvDisplayMode.SINGLE) TvDisplayMode.MULTI else TvDisplayMode.SINGLE)
            TvPrefs.save(context, settings)
        },
        onBackground = {
            val all = TvBackground.entries
            val next = all[(all.indexOf(settings.background) + 1) % all.size]
            settings = settings.copy(background = next)
            TvPrefs.save(context, settings)
        },
        onNight = {
            settings = settings.copy(night = !settings.night)
            TvPrefs.save(context, settings)
        },
        onClockToggle = {
            settings = settings.copy(showClock = !settings.showClock)
            TvPrefs.save(context, settings)
        },
        onDownloadSurah = { if (supported) player.downloadWholeSurah() },
        onDismissAdhan = { dismissedTitle = bannerTitle }
    )

    DisposableEffect(player) {
        onDispose { player.release() }
    }
}

/** مدة ظهور البانر لو صوت الأذان مقفول في الإعدادات (لو شغّال، البانر بيفضل لحد ما الأذان يخلص) */
private const val ADHAN_WINDOW_MINUTES = 4
