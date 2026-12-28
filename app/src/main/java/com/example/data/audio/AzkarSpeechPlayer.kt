package com.example.data.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * قارئ صوتي محلي (بدون إنترنت) للأذكار والأدعية باستخدام محرك TextToSpeech العربي في أندرويد.
 */
class AzkarSpeechPlayer(context: Context) {
    private val appCtx = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pendingSpeak: Pair<String, String>? = null

    private val _speakingId = MutableStateFlow<String?>(null)
    val speakingId: StateFlow<String?> = _speakingId.asStateFlow()

    private val _unavailableMessage = MutableStateFlow<String?>(null)
    val unavailableMessage: StateFlow<String?> = _unavailableMessage.asStateFlow()

    private fun ensureInit() {
        if (tts != null) return
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale("ar"))
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    ready = false
                    _unavailableMessage.value = "صوت القراءة العربية غير مثبت على هذا الجهاز. يمكنك تثبيته من إعدادات تحويل النص إلى كلام."
                } else {
                    ready = true
                    tts?.setSpeechRate(0.92f)
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _speakingId.value = utteranceId
                        }

                        override fun onDone(utteranceId: String?) {
                            if (_speakingId.value == utteranceId) _speakingId.value = null
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (_speakingId.value == utteranceId) _speakingId.value = null
                        }
                    })
                    pendingSpeak?.let { (id, text) ->
                        pendingSpeak = null
                        speakNow(id, text)
                    }
                }
            } else {
                ready = false
                _unavailableMessage.value = "تعذّر تهيئة القارئ الصوتي على الجهاز."
            }
        }
    }

    private fun speakNow(id: String, text: String) {
        val clean = text.replace("«", "").replace("»", "").replace("ﷺ", "صلى الله عليه وسلم")
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, id)
        _speakingId.value = id
    }

    fun toggle(id: String, text: String) {
        if (_speakingId.value == id) {
            stop()
            return
        }
        _unavailableMessage.value = null
        ensureInit()
        if (ready) {
            speakNow(id, text)
        } else {
            pendingSpeak = id to text
        }
    }

    fun stop() {
        pendingSpeak = null
        runCatching { tts?.stop() }
        _speakingId.value = null
    }

    fun clearMessage() {
        _unavailableMessage.value = null
    }

    fun release() {
        stop()
        runCatching {
            tts?.shutdown()
        }
        tts = null
        ready = false
    }
}
