package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AzkarItem
import com.example.ui.components.InteractiveTasbeehWidget
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.components.ReadingSizeBar
import com.example.ui.components.rsp
import com.example.ui.viewmodel.TarteeliViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzkarScreen(
    viewModel: TarteeliViewModel,
    modifier: Modifier = Modifier
) {
    val azkarCategories by viewModel.azkarCategories.collectAsState()
    val activeCategoryIndex by viewModel.activeAzkarCategoryIndex.collectAsState()
    val activePreset by viewModel.activeTasbeehPreset.collectAsState()
    val tasbeehCount by viewModel.currentTasbeehCount.collectAsState()

    var showTasbeehDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("azkar_screen")
    ) {
        // Top Bar
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "الأذكار وحصن المسلم",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Text(
                        text = "أذكار الصباح والمساء وأذكار اليوم",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            actions = {
                IconButton(onClick = { viewModel.openAsma() }) {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "أسماء الله الحسنى", tint = GoldAccent)
                }
                IconButton(onClick = { showTasbeehDialog = true }) {
                    Icon(imageVector = Icons.Default.TouchApp, contentDescription = "المسبحة", tint = MaterialTheme.colorScheme.primary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        // شبكة أيقونات الأقسام بدل الشريط الطويل
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("azkar_icon_grid"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            azkarCategories.chunked(4).forEach { rowCats ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowCats.forEach { category ->
                        val index = azkarCategories.indexOf(category)
                        val selected = activeCategoryIndex == index
                        Surface(
                            onClick = { viewModel.setActiveAzkarCategoryIndex(index) },
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) EmeraldPrimary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selected) EmeraldPrimary else GoldAccent.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.weight(1f).testTag("azkar_cat_$index")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                            ) {
                                Text(azkarCategoryEmoji(category.iconName), fontSize = 18.sp)
                                Text(
                                    category.title,
                                    fontSize = 10.sp,
                                    maxLines = 2,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    repeat(4 - rowCats.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        ReadingSizeBar(modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp))

        // Active Category Content
        val currentCategory = azkarCategories.getOrNull(activeCategoryIndex) ?: azkarCategories.first()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp)
        ) {
            item {
                val ctxA = androidx.compose.ui.platform.LocalContext.current
                val mOn = remember { mutableStateOf(com.example.data.more.MoreStore.remEnabled(ctxA, com.example.data.more.MoreStore.K_MORNING)) }
                val eOn = remember { mutableStateOf(com.example.data.more.MoreStore.remEnabled(ctxA, com.example.data.more.MoreStore.K_EVENING)) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("azkar_reminders")) {
                    Text("تنبيهات الأذكار", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    ReminderRow("🌅 أذكار الصباح", com.example.data.more.MoreStore.K_MORNING, mOn)
                    ReminderRow("🌇 أذكار المساء", com.example.data.more.MoreStore.K_EVENING, eOn)
                }
            }
            // Category Header Banner
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = currentCategory.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            Text(
                                text = currentCategory.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Button(
                            onClick = { viewModel.resetCategoryAzkar(currentCategory.id) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.outlinedButtonColors()
                        ) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إعادة ضبط", fontSize = 11.sp)
                        }
                    }
                }
            }

            // Azkar Items
            items(currentCategory.items) { item ->
                AzkarCardItem(
                    item = item,
                    onCountClick = {
                        viewModel.incrementZikrCount(currentCategory.id, item.id)
                    }
                )
            }

            // Interactive Tasbeeh Inline Card
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "المسبحة الإلكترونية الحرة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                )

                // Presets Carousel
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(viewModel.azkarRepo.tasbeehPresets) { preset ->
                        val isSelected = preset.id == activePreset.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.selectTasbeehPreset(preset) },
                            label = { Text(preset.text, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                        )
                    }
                }

                InteractiveTasbeehWidget(
                    currentCount = tasbeehCount,
                    preset = activePreset,
                    onTap = { viewModel.tapTasbeeh() },
                    onReset = { viewModel.resetTasbeeh() },
                    presets = viewModel.azkarRepo.tasbeehPresets,
                    onSelectPreset = { viewModel.selectTasbeehPreset(it) }
                )
            }
        }
    }
}

@Composable
private fun AzkarCardItem(
    item: AzkarItem,
    onCountClick: () -> Unit
) {
    val isCompleted = item.currentCount >= item.targetCount

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) EmeraldPrimary.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isCompleted) 1.5.dp else 1.dp,
            color = if (isCompleted) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().testTag("azkar_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Zikr Text
            Text(
                text = "« ${item.zikr} »",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = rsp(17f),
                    lineHeight = rsp(30f),
                    textAlign = TextAlign.Start,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )

            // Reward & Reference
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "الفضل: ${item.reward}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = rsp(12f), lineHeight = rsp(18f), fontWeight = FontWeight.Medium, color = EmeraldDark)
                    )
                    Text(
                        text = "[${item.reference}]",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    )
                }
            }

            // Counter Button Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )

                Button(
                    onClick = onCountClick,
                    enabled = !isCompleted,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCompleted) EmeraldDark else EmeraldPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("azkar_count_btn_${item.id}")
                ) {
                    if (isCompleted) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = "تم", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تم الإنجاز", fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text = "\u2066${item.currentCount} / ${item.targetCount}\u2069",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

/** أيقونة القسم: إيموجي مفهوم بدل اسم أيقونة ماتيريال الإنجليزي */
private fun azkarCategoryEmoji(iconName: String): String = when (iconName.trim()) {
    "wb_sunny" -> "🌅"
    "nights_stay" -> "🌇"
    "mosque" -> "🕌"
    "bedtime" -> "🌙"
    "imsak" -> "🌙"
    "midnight" -> "🌙"
    else -> "📖"
}
