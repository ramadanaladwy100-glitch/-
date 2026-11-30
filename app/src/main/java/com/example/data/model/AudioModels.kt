package com.example.data.model

data class Reciter(
    val id: String,
    val name: String,
    val nationality: String, // "مصر" or "العالم الإسلامي"
    val riwayah: String = "حفص عن عاصم",
    val photoUrl: String = "",
    val isEgyptian: Boolean = true,
    val serverUrl: String, // Base MP3 CDN URL
    val availableSurahs: Set<Int>? = null // null = all 114
)

data class AudioSurahItem(
    val surahNumber: Int,
    val surahName: String,
    val reciterName: String,
    val audioUrl: String,
    val durationText: String = "",
    val isFavorite: Boolean = false
)

data class RadioStation(
    val id: String,
    val name: String,
    val subtitle: String,
    val streamUrl: String,
    val country: String = "مصر",
    val logoDrawable: String = "radio"
)

enum class PlayerState {
    IDLE, BUFFERING, PLAYING, PAUSED, ERROR
}

data class CurrentPlayback(
    val title: String,
    val subtitle: String,
    val isLiveRadio: Boolean,
    val currentPositionMs: Long = 0,
    val durationMs: Long = 0,
    val state: PlayerState = PlayerState.IDLE,
    val audioUrl: String = "",
    val reciterId: String? = null,
    val surahNumber: Int? = null
)
