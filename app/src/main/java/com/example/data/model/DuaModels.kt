package com.example.data.model

/** دعاء اليوم — بيتعرض في الرئيسية. */
data class DuaItem(
    val id: Int,
    val title: String,
    val arabicText: String,
    val source: String,
    val dayOfWeek: String
)
