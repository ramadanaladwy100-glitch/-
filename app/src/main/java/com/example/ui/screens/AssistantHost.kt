package com.example.ui.screens

import androidx.compose.runtime.Composable

/**
 * النسخة العامة: المساعد الذكي مش موجود خالص — مفيش شاشة ولا مدخل ولا كود اتصال.
 * الملف ده هو الـstub اللي بيتحط مكان النسخة الشخصية وقت البناء العام.
 */
internal fun assistantGridEntries(onOpen: () -> Unit): List<Feature> = emptyList()

@Composable
fun AssistantHost(onBack: () -> Unit) {
    // لا شيء: المساعد غير موجود في النسخة العامة.
}
