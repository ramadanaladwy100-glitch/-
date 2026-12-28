package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Ayah
import com.example.data.quran.QuranAyahInsights
import com.example.ui.theme.GoldAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirBottomSheet(
    ayah: Ayah?,
    onDismiss: () -> Unit,
    onBookmark: (Ayah) -> Unit,
    onShareAyah: (Ayah) -> Unit,
    onPlayFromHere: ((Ayah) -> Unit)? = null
) {
    if (ayah == null) return
    val context = LocalContext.current
    val hasSecond = ayah.tafsir2.isNotBlank()
    val insight = remember(ayah.surahNumber, ayah.numberInSurah) {
        QuranAyahInsights.forAyah(ayah.surahNumber, ayah.numberInSurah)
    }
    // 0: التفسير، 1: أسباب النزول، 2: الإعراب، 3: معاني المفردات
    var activeTab by remember(ayah.globalNumber) { mutableIntStateOf(0) }

    val isDark = isSystemInDarkTheme()
    val verseCardBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    } else {
        Color(0xFFFCF7EB)
    }
    val verseTextColor = MaterialTheme.colorScheme.onSurface
    val gold = MaterialTheme.colorScheme.secondary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        modifier = Modifier.testTag("tafsir_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Scholarly Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "تفسير سورة ${ayah.surahName}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                        Text(
                            text = "آية ${ayah.numberInSurah}  •  الجزء ${ayah.juz}  •  صفحة ${ayah.page}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tafsir_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "إغلاق",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Scrollable Reading Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ReadingSizeBar()

                // Serene Verse Frame (adapts to light & dark theme)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GoldAccent.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    color = verseCardBg
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "﴿ ${ayah.text} ﴾",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = rsp(22f),
                                lineHeight = rsp(38f),
                                textAlign = TextAlign.Center,
                                color = verseTextColor
                            )
                        )
                        SectionMetaBadge(
                            text = "${ayah.surahName} : ${ayah.numberInSurah}",
                            accent = gold
                        )
                    }
                }

                // Scholarly tabs: التفسير | أسباب النزول | الإعراب | معاني المفردات
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "التفسير",
                        "أسباب النزول",
                        "الإعراب",
                        "معاني المفردات"
                    ).forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        FilterChip(
                            selected = selected,
                            onClick = { activeTab = idx },
                            label = {
                                Text(
                                    label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("ayah_tab_$idx")
                        )
                    }
                }

                when (activeTab) {
                    0 -> {
                        TafsirContentBlock(
                            sourceTitle = "التفسير الميسّر (مجمع الملك فهد)",
                            body = ayah.tafsir,
                            accent = MaterialTheme.colorScheme.primary
                        )
                        if (hasSecond) {
                            TafsirContentBlock(
                                sourceTitle = "المختصر في التفسير",
                                body = ayah.tafsir2,
                                accent = gold,
                                textModifier = Modifier.testTag("tafsir_mokhtasar_text")
                            )
                        }
                    }
                    1 -> {
                        val asbab = insight?.asbabAlNuzul
                        val src = insight?.asbabSource
                        if (!asbab.isNullOrBlank()) {
                            TafsirContentBlock(
                                sourceTitle = "أسباب النزول",
                                body = "$asbab\n\nالمرجع: ${src.orEmpty()}",
                                accent = MaterialTheme.colorScheme.primary,
                                textModifier = Modifier.testTag("ayah_asbab_text")
                            )
                        } else {
                            TafsirContentBlock(
                                sourceTitle = "أسباب النزول",
                                body = "لا تتوفر رواية خاصة موثقة لسبب نزول هذه الآية في القاعدة المدمجة؛ إذ إن كثيرًا من آيات القرآن نزلت ابتداءً للبيان والتشريع دون سبب خاص.",
                                accent = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    2 -> {
                        val irab = insight?.irab
                        if (!irab.isNullOrBlank()) {
                            TafsirContentBlock(
                                sourceTitle = "إعراب الآية",
                                body = "$irab\n\nالمرجع: ${insight.irabSource}",
                                accent = gold,
                                textModifier = Modifier.testTag("ayah_irab_text")
                            )
                        } else {
                            TafsirContentBlock(
                                sourceTitle = "إعراب الآية",
                                body = "إعراب هذه الآية غير مضاف بعد في النسخة المحلية المدمجة، وتستطيع الاطلاع على التفسير الميسّر والمختصر مباشرةً بدون إنترنت.",
                                accent = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    3 -> {
                        val words = insight?.vocab.orEmpty()
                        if (words.isNotEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth().testTag("ayah_vocab_card"),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "معاني المفردات وغريب القرآن",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                    words.forEach { w ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "• ${w.word}:",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = rsp(15f),
                                                color = gold
                                            )
                                            Text(
                                                text = w.meaning,
                                                fontSize = rsp(15f),
                                                lineHeight = rsp(24f),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "المرجع: ${insight?.vocabSource.orEmpty()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            TafsirContentBlock(
                                sourceTitle = "معاني المفردات",
                                body = "لا توجد مفردات غريبة مسجلة محليًا لهذه الآية في النسخة الحالية.",
                                accent = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Clean 2×2 Action Grid — zero text truncation on any screen width!
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText(
                                "آية وتفسير",
                                "﴿ ${ayah.text} ﴾ [سورة ${ayah.surahName}: ${ayah.numberInSurah}]\nالتفسير الميسر: ${ayah.tafsir}${if (hasSecond) "\nالمختصر في التفسير: ${ayah.tafsir2}" else ""}\n- عبر تطبيق ترتيلي"
                            )
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "تم نسخ الآية والتفسير بنجاح", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("copy_tafsir_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("نسخ التفسير", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = {
                            onBookmark(ayah)
                            Toast.makeText(context, "تم حفظ العلامة المرجعية", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("bookmark_tafsir_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ علامة", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onPlayFromHere != null) {
                        FilledTonalButton(
                            onClick = { onPlayFromHere(ayah) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("play_from_here_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("استمع من هنا", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Button(
                        onClick = { onShareAyah(ayah) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("share_tafsir_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مشاركة بطاقة", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TafsirContentBlock(
    sourceTitle: String,
    body: String,
    accent: Color,
    textModifier: Modifier = Modifier
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = sourceTitle,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                )
            }
            Text(
                text = body,
                modifier = textModifier,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = rsp(16f),
                    lineHeight = rsp(29f),
                    textAlign = TextAlign.Start,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}
