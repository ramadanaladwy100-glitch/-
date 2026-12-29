package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.example.data.audio.AzkarSpeechPlayer
import com.example.data.model.AzkarItem
import com.example.data.more.MoreStore
import com.example.ui.components.InteractiveTasbeehWidget
import com.example.ui.components.ReadingSizeBar
import com.example.ui.components.SectionIdentityHero
import com.example.ui.components.SectionMetaBadge
import com.example.ui.components.rsp
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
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

    val currentCategory = azkarCategories.getOrNull(activeCategoryIndex) ?: azkarCategories.first()
    val completedItems = currentCategory.items.count { it.currentCount >= it.targetCount }
    val totalItems = currentCategory.items.size.coerceAtLeast(1)
    val categoryProgress = completedItems.toFloat() / totalItems.toFloat()

    val screenCtx = LocalContext.current
    val speechPlayer = remember { AzkarSpeechPlayer(screenCtx) }
    val speakingId by speechPlayer.speakingId.collectAsState()
    val speechMessage by speechPlayer.unavailableMessage.collectAsState()

    LaunchedEffect(speechMessage) {
        speechMessage?.let { msg ->
            Toast.makeText(screenCtx, msg, Toast.LENGTH_LONG).show()
            speechPlayer.clearMessage()
        }
    }

    LaunchedEffect(activeCategoryIndex) {
        speechPlayer.stop()
    }

    DisposableEffect(Unit) {
        onDispose { speechPlayer.release() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("azkar_screen")
    ) {
        if (isMuslimunaTheme()) {
            MuslimunaInternalTopBar(
                title = "الأذكار وحصن المسلم",
                subtitle = "أذكار الصباح والمساء وأذكار اليوم والليلة",
                actions = {
                    IconButton(onClick = { viewModel.openAsma() }) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "أسماء الله الحسنى",
                            tint = Color(0xFFE8C670)
                        )
                    }
                }
            )
        } else {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "الأذكار وحصن المسلم",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "أذكار الصباح والمساء وأذكار اليوم والليلة",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.openAsma() }) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "أسماء الله الحسنى",
                            tint = GoldAccent
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
        ) {
            // Calm teal-emerald dhikr sanctuary hero
            item {
                SectionIdentityHero(
                    title = "واحة الأذكار اليومية",
                    subtitle = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ — أذكار مأثورة بمصادرها وعداد مريح",
                    icon = Icons.Default.Spa,
                    gradientStart = Color(0xFF0A3A35),
                    gradientEnd = Color(0xFF072326),
                    accent = Color(0xFF7DE0C7),
                    badge = "$completedItems/$totalItems منجز"
                )
            }

            // Category icon grid with crisp Material icons (no raw emojis)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("azkar_icon_grid"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    azkarCategories.chunked(4).forEach { rowCats ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowCats.forEach { category ->
                                val index = azkarCategories.indexOf(category)
                                val selected = activeCategoryIndex == index
                                val accent = if (selected) MaterialTheme.colorScheme.primary else GoldAccent
                                Surface(
                                    onClick = { viewModel.setActiveAzkarCategoryIndex(index) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 0.8.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 76.dp)
                                        .testTag("azkar_cat_$index")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = azkarCategoryIcon(category.iconName),
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = category.title,
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            lineHeight = 13.sp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            repeat(4 - rowCats.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            item { ReadingSizeBar() }

            // Category header with live completion progress bar
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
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
                            OutlinedButton(
                                onClick = { viewModel.resetCategoryAzkar(currentCategory.id) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إعادة ضبط", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { categoryProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            )
                            Text(
                                text = if (completedItems >= totalItems) "أتممت جميع أذكار هذا القسم بحمد الله"
                                       else "أنجزت $completedItems من $totalItems ذكر",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Reminders card
            item {
                val ctxA = LocalContext.current
                val mOn = remember { mutableStateOf(MoreStore.remEnabled(ctxA, MoreStore.K_MORNING)) }
                val eOn = remember { mutableStateOf(MoreStore.remEnabled(ctxA, MoreStore.K_EVENING)) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("azkar_reminders")) {
                    Text("تنبيهات الأذكار", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    ReminderRow("أذكار الصباح", MoreStore.K_MORNING, mOn)
                    ReminderRow("أذكار المساء", MoreStore.K_EVENING, eOn)
                }
            }

            // Azkar Items
            items(currentCategory.items, key = { "${currentCategory.id}_${it.id}" }) { item ->
                val itemKey = "${currentCategory.id}_${item.id}"
                AzkarCardItem(
                    item = item,
                    isSpeaking = speakingId == itemKey,
                    onSpeakClick = { speechPlayer.toggle(itemKey, item.zikr) },
                    onCountClick = {
                        viewModel.incrementZikrCount(currentCategory.id, item.id)
                    }
                )
            }

            // Interactive Tasbeeh Inline Card
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "المسبحة الإلكترونية الحرة",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )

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
                            label = {
                                Text(
                                    preset.text,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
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
    isSpeaking: Boolean,
    onSpeakClick: () -> Unit,
    onCountClick: () -> Unit
) {
    val isCompleted = item.currentCount >= item.targetCount
    val progress = if (item.targetCount > 0) (item.currentCount.toFloat() / item.targetCount).coerceIn(0f, 1f) else 0f

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) EmeraldPrimary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isCompleted) 1.5.dp else 0.8.dp,
            color = if (isCompleted) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCompleted) 0.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("azkar_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Subtle progress hairline along top when in progress
            if (!isCompleted && item.currentCount > 0) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                )
            }

            // Zikr Text
            Text(
                text = "« ${item.zikr} »",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = rsp(17.5f),
                    lineHeight = rsp(31f),
                    textAlign = TextAlign.Start,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )

            // Reward & Reference (dark-mode safe!)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "الفضل: ${item.reward}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = rsp(12.5f),
                            lineHeight = rsp(19f),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    Text(
                        text = item.reference,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.5.sp
                        )
                    )
                }
            }

            // Counter & Offline Audio Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionMetaBadge(
                    text = item.description.ifBlank { "تكرار ${item.targetCount} مرات" },
                    accent = if (isCompleted) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onSpeakClick,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("azkar_listen_btn_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                            contentDescription = if (isSpeaking) "إيقاف القراءة" else "استماع للذكر",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isSpeaking) "إيقاف" else "استماع",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = onCountClick,
                        enabled = !isCompleted,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCompleted) EmeraldDark else EmeraldPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("azkar_count_btn_${item.id}")
                    ) {
                        if (isCompleted) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "تم", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تم", fontWeight = FontWeight.Bold)
                        } else {
                            Text(
                                text = "\u2066${item.currentCount} / ${item.targetCount}\u2069",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun azkarCategoryIcon(iconName: String): ImageVector = when (iconName.trim()) {
    "wb_sunny" -> Icons.Default.WbSunny
    "nights_stay" -> Icons.Default.NightsStay
    "mosque" -> Icons.Default.Mosque
    "bedtime" -> Icons.Default.Bedtime
    "home" -> Icons.Default.Home
    "restaurant" -> Icons.Default.Restaurant
    "imsak", "midnight" -> Icons.Default.DarkMode
    else -> Icons.Default.MenuBook
}
