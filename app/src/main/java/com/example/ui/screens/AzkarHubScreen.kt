package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.audio.AzkarSpeechPlayer
import com.example.data.model.AzkarItem
import com.example.ui.components.*
import com.example.ui.theme.TarteelySerifFont
import com.example.ui.viewmodel.TarteeliViewModel

/**
 * مركز قسم الأذكار:
 * بطاقات مستقلة لكل باب من الأذكار والسبحة الإلكترونية، دون عرض الكل مكدساً في صفحة واحدة.
 */
@Composable
fun AzkarHubScreen(
    onBack: () -> Unit,
    onOpenSub: (MoreSub) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val teal = if (isDark) Color(0xFF7AD6C5) else Color(0xFF146F68)

    val items = listOf(
        TarteelyHubItem(
            title = "أذكار الصباح",
            subtitle = "حصن المسلم وبركة بداية النهار",
            icon = Icons.Default.WbSunny,
            accent = gold,
            testTag = "azkar_hub_morning",
            onClick = { onOpenSub(MoreSub.AZKAR_MORNING) }
        ),
        TarteelyHubItem(
            title = "أذكار المساء",
            subtitle = "حفظ وسكينة وطمأنينة عند المساء",
            icon = Icons.Default.NightsStay,
            accent = teal,
            testTag = "azkar_hub_evening",
            onClick = { onOpenSub(MoreSub.AZKAR_EVENING) }
        ),
        TarteelyHubItem(
            title = "أذكار بعد الصلاة",
            subtitle = "الاستغفار والتسبيحات دبر الصلوات",
            icon = Icons.Default.Mosque,
            accent = primary,
            testTag = "azkar_hub_post_prayer",
            onClick = { onOpenSub(MoreSub.AZKAR_POST_PRAYER) }
        ),
        TarteelyHubItem(
            title = "أذكار النوم",
            subtitle = "أذكار السكينة وحفظ المنام المأثورة",
            icon = Icons.Default.Bedtime,
            accent = teal,
            testTag = "azkar_hub_sleep",
            onClick = { onOpenSub(MoreSub.AZKAR_SLEEP) }
        ),
        TarteelyHubItem(
            title = "دخول وخروج المنزل",
            subtitle = "أذكار البيت بمصادرها الصحيحة",
            icon = Icons.Default.Home,
            accent = gold,
            testTag = "azkar_hub_home",
            onClick = { onOpenSub(MoreSub.AZKAR_HOME) }
        ),
        TarteelyHubItem(
            title = "السبحة الإلكترونية",
            subtitle = "عداد تسبيح مريح بأذكار متنوعة",
            icon = Icons.Default.RadioButtonChecked,
            accent = primary,
            testTag = "azkar_hub_tasbeeh",
            onClick = { onOpenSub(MoreSub.TASBEEH) }
        )
    )

    Column(modifier = modifier.fillMaxSize()) {
        TarteelyTopHeader(
            title = "الأذكار",
            subtitle = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
            onBack = onBack,
            onSearch = { onOpenSub(MoreSub.SEARCH) },
            onFavorites = { onOpenSub(MoreSub.FAVORITES) }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TarteelyCompactBanner(
                    title = "واحة الأذكار وحصن المسلم",
                    subtitle = "كل باب في صفحة قراءة مستقلة وهادئة مع عداد تكرار وتوثيق المصدر",
                    badge = "٦ أقسام",
                    icon = Icons.Default.Spa
                )
            }
            item { TarteelyHubGrid(items = items) }
            item {
                TarteelySectionLabel(title = "أذكار أخرى")
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TarteelyHubCard(
                        item = TarteelyHubItem(
                            title = "أذكار المسجد",
                            subtitle = "دخول المسجد والخروج منه",
                            icon = Icons.Default.AccountBalance,
                            accent = primary,
                            testTag = "azkar_hub_mosque",
                            onClick = { onOpenSub(MoreSub.AZKAR_MOSQUE) }
                        ),
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    TarteelyHubCard(
                        item = TarteelyHubItem(
                            title = "الوضوء والطعام",
                            subtitle = "الأذكار المأثورة اليومية",
                            icon = Icons.Default.Restaurant,
                            accent = gold,
                            testTag = "azkar_hub_wudu_food",
                            onClick = { onOpenSub(MoreSub.AZKAR_WUDU_FOOD) }
                        ),
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * شاشة قراءة مستقلة لفئة واحدة فقط من الأذكار:
 * تجربة قراءة هادئة بمساحات مريحة وعداد تفاعلي وصوت وتوثيق للمصدر.
 */
@Composable
fun AzkarCategoryReaderScreen(
    categoryId: String,
    viewModel: TarteeliViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categories by viewModel.azkarCategories.collectAsState()
    val categoryIndex = categories.indexOfFirst { it.id == categoryId }.coerceAtLeast(0)
    val category = categories.getOrNull(categoryIndex) ?: return

    val context = LocalContext.current
    val speechPlayer = remember { AzkarSpeechPlayer(context) }
    val speakingId by speechPlayer.speakingId.collectAsState()
    val speechMessage by speechPlayer.unavailableMessage.collectAsState()

    LaunchedEffect(speechMessage) {
        speechMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            speechPlayer.clearMessage()
        }
    }
    DisposableEffect(Unit) { onDispose { speechPlayer.release() } }

    val doneCount = category.items.count { it.currentCount >= it.targetCount }
    val totalCount = category.items.size.coerceAtLeast(1)
    val progress = doneCount.toFloat() / totalCount.toFloat()

    Column(modifier = modifier.fillMaxSize().testTag("azkar_reader_$categoryId")) {
        TarteelyTopHeader(
            title = category.title,
            subtitle = "$doneCount من $totalCount منجز",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = {
                        viewModel.resetCategoryAzkar(category.id)
                        speechPlayer.stop()
                    },
                    modifier = Modifier.testTag("azkar_reader_reset")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "إعادة العداد", tint = Color(0xFFFFFBF2))
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(category.subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text(
                                "${(progress * 100).toInt()}%",
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        )
                        ReadingSizeBar(label = "حجم خط القراءة")
                    }
                }
            }

            items(category.items, key = { it.id }) { item ->
                val itemKey = "${category.id}_${item.id}"
                TarteelyZikrReaderCard(
                    item = item,
                    isSpeaking = speakingId == itemKey,
                    onIncrement = { viewModel.incrementZikrCount(category.id, item.id) },
                    onSpeak = { speechPlayer.toggle(itemKey, item.zikr) },
                    onCopy = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("ذكر", "${item.zikr}\n\nالمصدر: ${item.reference}"))
                        Toast.makeText(context, "تم نسخ الذكر", Toast.LENGTH_SHORT).show()
                    },
                    onShare = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${item.zikr}\n\nالفضل: ${item.reward}\nالمصدر: ${item.reference}")
                        }
                        context.startActivity(Intent.createChooser(send, "مشاركة الذكر"))
                    }
                )
            }
        }
    }
}

@Composable
private fun TarteelyZikrReaderCard(
    item: AzkarItem,
    isSpeaking: Boolean,
    onIncrement: () -> Unit,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val completed = item.currentCount >= item.targetCount
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (completed) primary.copy(alpha = if (isDark) 0.16f else 0.07f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (completed) 1.4.dp else 0.9.dp,
            color = if (completed) primary else if (isDark) gold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = if (isDark) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = gold.copy(alpha = if (isDark) 0.22f else 0.16f)
                ) {
                    Text(
                        text = item.reference,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) gold else Color(0xFF7A5A12),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row {
                    IconButton(onClick = onSpeak) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                            contentDescription = "استماع",
                            tint = primary
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Text(
                text = item.zikr,
                fontFamily = TarteelySerifFont,
                fontSize = rsp(20f),
                lineHeight = rsp(35f),
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (item.description.isNotBlank()) {
                Text(
                    text = item.description,
                    fontSize = 12.sp,
                    color = primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (item.reward.isNotBlank()) {
                Text(
                    text = "الفضل: ${item.reward}",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onIncrement,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (completed) primary.copy(alpha = 0.2f) else primary,
                    contentColor = if (completed) primary else Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("zikr_count_${item.id}")
            ) {
                Icon(
                    imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.TouchApp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (completed) "اكتمل الذكر (${item.currentCount}/${item.targetCount})"
                    else "اضغط للعد (${item.currentCount} / ${item.targetCount})",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
