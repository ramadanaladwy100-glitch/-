package com.example.data.model

data class AzkarCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconName: String,
    val totalCount: Int,
    val items: List<AzkarItem>
)

data class AzkarItem(
    val id: Int,
    val zikr: String,
    val description: String,
    val targetCount: Int,
    val currentCount: Int = 0,
    val reward: String = "",
    val reference: String = ""
) {
    val isCompleted: Boolean
        get() = currentCount >= targetCount
}

data class TasbeehPreset(
    val id: String,
    val text: String,
    val virtue: String,
    val defaultTarget: Int = 33
)
