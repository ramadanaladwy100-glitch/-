package com.example.data.audio

import android.media.AudioAttributes
import android.media.MediaPlayer

/** Per-ayah reciters on everyayah.com that the page read-aloud can use. */
object AyahReciters {
    val LIST: List<Pair<String, String>> = listOf(
        "Alafasy_128kbps" to "مشاري العفاسي",
        "Husary_128kbps" to "محمود خليل الحصري",
        "Minshawy_Murattal_128kbps" to "محمد صديق المنشاوي",
        "Abdul_Basit_Murattal_192kbps" to "عبد الباسط عبد الصمد",
        "Mohammad_al_Tablaway_128kbps" to "محمد الطبلاوي",
        "Mustafa_Ismail_48kbps" to "مصطفى إسماعيل",
        "Abdurrahmaan_As-Sudais_192kbps" to "عبد الرحمن السديس",
        "Saood_ash-Shuraym_128kbps" to "سعود الشريم",
        "MaherAlMuaiqly128kbps" to "ماهر المعيقلي",
        "Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net" to "أحمد العجمي",
        "Ghamadi_40kbps" to "سعد الغامدي",
        "Nasser_Alqatami_128kbps" to "ناصر القطامي",
        "Abu_Bakr_Ash-Shaatree_128kbps" to "أبو بكر الشاطري",
        "Hudhaify_128kbps" to "علي الحذيفي"
    )

    /** app reciter id -> everayah folder (only reciters that really have per-ayah files) */
    val FROM_APP_ID = mapOf(
        "afasy" to "Alafasy_128kbps",
        "hussary" to "Husary_128kbps",
        "minshawi_murattal" to "Minshawy_Murattal_128kbps",
        "abdulbasit_murattal" to "Abdul_Basit_Murattal_192kbps",
        "tablawi" to "Mohammad_al_Tablaway_128kbps",
        "mustafa_ismail" to "Mustafa_Ismail_48kbps",
        "sudais" to "Abdurrahmaan_As-Sudais_192kbps",
        "shuraim" to "Saood_ash-Shuraym_128kbps",
        "muaiqly" to "MaherAlMuaiqly128kbps",
        "ajmy" to "Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net",
        "ghamdi" to "Ghamadi_40kbps",
        "qatami" to "Nasser_Alqatami_128kbps",
        "hudhaifi" to "Hudhaify_128kbps"
    )

    fun nameOf(folder: String) = LIST.firstOrNull { it.first == folder }?.second ?: folder

    fun url(folder: String, surah: Int, ayah: Int) =
        "https://everyayah.com/data/$folder/" + String.format(java.util.Locale.ROOT, "%03d%03d", surah, ayah) + ".mp3"
}

/** Plays a list of (surah, ayah) one after another. */
class PageAyahPlayer(
    private val onAyah: (index: Int) -> Unit,
    private val onFinished: () -> Unit,
    private val onError: () -> Unit,
    /** لو اتبعت، التشغيل بيكمّل في الخلفية مع إشعار فيه إيقاف مؤقت/تشغيل */
    private val context: android.content.Context? = null,
    /** وصف قصير يظهر في الإشعار (مثلًا "سورة البقرة — صفحة ٣") */
    private val subtitle: String = "تلاوة آية بآية"
) {
    private var mp: MediaPlayer? = null
    private var items: List<Pair<Int, Int>> = emptyList()
    private var folder = ""
    private var index = 0
    private var generation = 0
    var paused = false
        private set

    fun start(folder: String, items: List<Pair<Int, Int>>, from: Int = 0) {
        stop()
        if (items.isEmpty()) { onFinished(); return }
        this.folder = folder
        this.items = items
        this.index = from.coerceIn(0, items.size - 1)
        paused = false
        playCurrent()
        startForegroundPlayback()
    }

    private fun startForegroundPlayback() {
        val c = context ?: return
        try {
            PlaybackService.start(
                context = c,
                title = "تلاوة آية بآية — ${AyahReciters.nameOf(folder)}",
                subtitle = subtitle,
                playing = true,
                toggle = {
                    if (paused) resume() else pause()
                    PlaybackService.update(
                        c,
                        "تلاوة آية بآية — ${AyahReciters.nameOf(folder)}",
                        subtitle,
                        !paused
                    )
                },
                stop = { stop() }
            )
        } catch (_: Exception) {
        }
    }

    private fun stopForegroundPlayback() {
        val c = context ?: return
        try { PlaybackService.stop(c) } catch (_: Exception) {}
    }

    private fun playCurrent() {
        val gen = ++generation
        releasePlayer()
        val (s, a) = items[index]
        onAyah(index)
        try {
            val p = MediaPlayer()
            mp = p
            p.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            p.setDataSource(AyahReciters.url(folder, s, a))
            p.setOnPreparedListener { if (gen == generation && !paused) it.start() }
            p.setOnCompletionListener {
                if (gen != generation) return@setOnCompletionListener
                if (index < items.size - 1) {
                    index++
                    playCurrent()
                } else {
                    releasePlayer()
                    stopForegroundPlayback()
                    onFinished()
                }
            }
            p.setOnErrorListener { _, _, _ ->
                if (gen == generation) { releasePlayer(); stopForegroundPlayback(); onError() }
                true
            }
            p.prepareAsync()
        } catch (_: Exception) {
            releasePlayer(); stopForegroundPlayback(); onError()
        }
    }

    fun pause() { paused = true; try { mp?.pause() } catch (_: Exception) {} }
    fun resume() { paused = false; try { mp?.start() } catch (_: Exception) {} }

    fun stop() {
        generation++
        paused = false
        releasePlayer()
        stopForegroundPlayback()
    }

    private fun releasePlayer() {
        try { mp?.release() } catch (_: Exception) {}
        mp = null
    }
}
