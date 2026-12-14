package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome

/** نسخة شخصية: المساعد الذكي متاح. */
internal fun assistantGridEntries(onOpen: () -> Unit): List<Feature> = listOf(
    Feature("مساعد ترتيلي", Icons.Default.AutoAwesome) { onOpen() }
)

@Composable
fun AssistantHost(onBack: () -> Unit) {
    DeepSeekAssistantScreen(onBack = onBack)
}
