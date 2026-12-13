package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Ayah
import com.example.data.model.QuranPage
import com.example.ui.theme.*

@Composable
fun QuranBookPageView(
    page: QuranPage,
    readingMode: QuranReadingMode,
    fontSizeSp: Float,
    onAyahClick: (Ayah) -> Unit,
    modifier: Modifier = Modifier,
    highlightAyahGlobal: Int? = null
) {
    val bgColor by animateColorAsState(
        targetValue = when (readingMode) {
            QuranReadingMode.LIGHT -> ParchmentBg
            QuranReadingMode.SEPIA -> SepiaBg
            QuranReadingMode.DARK -> NightBg
        },
        label = "bgColor"
    )

    val surfaceColor by animateColorAsState(
        targetValue = when (readingMode) {
            QuranReadingMode.LIGHT -> ParchmentSurface
            QuranReadingMode.SEPIA -> SepiaSurface
            QuranReadingMode.DARK -> NightSurface
        },
        label = "surfaceColor"
    )

    val textColor by animateColorAsState(
        targetValue = when (readingMode) {
            QuranReadingMode.LIGHT -> Color(0xFF1A1A1A)
            QuranReadingMode.SEPIA -> SepiaText
            QuranReadingMode.DARK -> NightTextPrimary
        },
        label = "textColor"
    )

    val borderColor by animateColorAsState(
        targetValue = when (readingMode) {
            QuranReadingMode.LIGHT -> ParchmentBorder
            QuranReadingMode.SEPIA -> Color(0xFFD4C1A5)
            QuranReadingMode.DARK -> NightBorder
        },
        label = "borderColor"
    )

    // Soft yellow highlight for the current/tapped verse
    val highlightColor = when (readingMode) {
        QuranReadingMode.DARK -> Color(0xFF5C4D1F)
        else -> Color(0xFFFFF3BF)
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("quran_book_page_view"),
        color = bgColor
    ) {
        // Physical Book Border Frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(surfaceColor)
                .border(2.dp, GoldAccent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .border(6.dp, borderColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Page Header: Juz & Surah & Page
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الجزء ${page.juzNumber}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent
                        )
                    )

                    Surface(
                        color = GoldAccent.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "سورة ${page.surahName}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                        )
                    }

                    Text(
                        text = "الصفحة ${page.pageNumber}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent
                        )
                    )
                }

                // Surah Banner Frame (if page contains start of surah)
                if (page.pageNumber == 1 || page.ayahs.any { it.numberInSurah == 1 }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldPrimary)
                            .border(1.dp, GoldAccent, RoundedCornerShape(10.dp))
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "سُورَةُ ${page.surahName}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = GoldLight
                            )
                        )
                    }

                    // Bismillah
                    if (page.surahName != "التوبة") {
                        Text(
                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        )
                    }
                }

                // Page Verses Flow (Continuous Reading in Uthmanic format)
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(page.ayahs) { ayah ->
                        val isHighlighted = ayah.globalNumber == highlightAyahGlobal
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isHighlighted) highlightColor else Color.Transparent)
                                .clickable { onAyahClick(ayah) }
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                        ) {
                            val markerId = "verse_marker"
                            val annotatedString = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = textColor,
                                        fontSize = fontSizeSp.sp,
                                        fontWeight = FontWeight.Normal,
                                        fontFamily = com.example.ui.theme.LocalQuranFont.current
                                    )
                                ) {
                                    append(ayah.text)
                                }
                                append("  ")
                                appendInlineContent(markerId, "﴿${ayah.numberInSurah}﴾")
                            }

                            // Round gold-circled verse number marker, drawn inline with the text
                            val inlineContent = mapOf(
                                markerId to InlineTextContent(
                                    Placeholder(
                                        width = (fontSizeSp * 1.25f).sp,
                                        height = (fontSizeSp * 1.25f).sp,
                                        placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .border(1.5.dp, GoldAccent, CircleShape)
                                            .background(
                                                if (isHighlighted) Color(0xFFE8C766)
                                                else GoldAccent.copy(alpha = 0.12f),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${ayah.numberInSurah}",
                                            fontSize = (fontSizeSp * 0.55f).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isHighlighted) Color(0xFF5C4A12) else GoldAccent
                                        )
                                    }
                                }
                            )

                            Text(
                                text = annotatedString,
                                inlineContent = inlineContent,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    lineHeight = (fontSizeSp * 1.8f).sp,
                                    textAlign = TextAlign.Justify
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Page Footer (tap hint & hizb)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "اضغط على أي آية للتفسير والمشاركة",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = textColor.copy(alpha = 0.5f),
                            fontSize = 10.sp
                        )
                    )

                    Surface(
                        color = GoldAccent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = com.example.data.quran.QuranRub.quarterNameAtPage(page.pageNumber),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
