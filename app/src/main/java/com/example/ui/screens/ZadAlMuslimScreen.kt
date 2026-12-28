package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.zad.*
import com.example.ui.components.ReadingSizeBar
import com.example.ui.components.SectionIdentityHero
import com.example.ui.components.rsp
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZadAlMuslimScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var activeSection by remember { mutableStateOf(ZadSection.DAILY_PLAN) }
    var completedPlanIds by remember { mutableStateOf(ZadDailyPlanPrefs.completedIds(ctx)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("zad_al_muslim_screen")
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "زاد المسلم",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Text(
                        text = "يعمل بالكامل بدون إنترنت — مصادر موثقة",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("zad_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp)
        ) {
            item {
                SectionIdentityHero(
                    title = "زاد المسلم اليومي",
                    subtitle = "خطة عبادات تفاعلية، فتاوى موثقة، أحكام الطهارة والصلاة والجنائز — متاحة أوفلاين",
                    icon = Icons.Default.AutoAwesome,
                    gradientStart = Color(0xFF0E3E30),
                    gradientEnd = Color(0xFF08221E),
                    accent = Color(0xFFE9C97C),
                    badge = "بدون إنترنت ✓"
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ZadSection.entries.forEach { section ->
                        FilterChip(
                            selected = activeSection == section,
                            onClick = { activeSection = section },
                            label = {
                                Text(
                                    text = section.title,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (activeSection == section) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("zad_tab_${section.id}")
                        )
                    }
                }
            }

            item { ReadingSizeBar() }

            when (activeSection) {
                ZadSection.DAILY_PLAN -> {
                    val total = ZadAlMuslimData.dailyPlanItems.size
                    val done = completedPlanIds.size.coerceAtMost(total)
                    val progress = if (total > 0) done.toFloat() / total.toFloat() else 0f
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "إنجاز خطة اليوم: $done من $total",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 14.sp
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            ZadDailyPlanPrefs.resetToday(ctx)
                                            completedPlanIds = emptySet()
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("تصفير اليوم", fontSize = 11.sp)
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { progress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = EmeraldPrimary,
                                    trackColor = EmeraldPrimary.copy(alpha = 0.14f)
                                )
                                Text(
                                    text = "تُحفظ خطتك محليًا وتُعاد تلقائيًا مع بداية كل يوم جديد.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    items(ZadAlMuslimData.dailyPlanItems, key = { it.id }) { item ->
                        val checked = completedPlanIds.contains(item.id)
                        Card(
                            onClick = { completedPlanIds = ZadDailyPlanPrefs.toggle(ctx, item.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (checked) EmeraldPrimary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                width = if (checked) 1.4.dp else 0.8.dp,
                                color = if (checked) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("zad_plan_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { completedPlanIds = ZadDailyPlanPrefs.toggle(ctx, item.id) }
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = rsp(14.5f),
                                        color = if (checked) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.subtitle,
                                        fontSize = rsp(12f),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = item.rewardNote,
                                        fontSize = 10.5.sp,
                                        color = GoldAccent
                                    )
                                }
                            }
                        }
                    }
                }

                ZadSection.FATWAS -> {
                    items(ZadAlMuslimData.fatwas, key = { it.id }) { fatwa ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = fatwa.category,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "س: ${fatwa.question}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = rsp(15f),
                                    lineHeight = rsp(24f),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "ج: ${fatwa.answer}",
                                    fontSize = rsp(14f),
                                    lineHeight = rsp(24f),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "المفتي / العالم: ${fatwa.scholar}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "المصدر: ${fatwa.reference}",
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ZadSection.TAHARAH -> {
                    items(ZadAlMuslimData.taharahItems, key = { it.id }) { card ->
                        ZadInfoCardView(card)
                    }
                }

                ZadSection.SALAH_GUIDE -> {
                    items(ZadAlMuslimData.salahSteps, key = { it.order }) { step ->
                        val badgeColor = when (step.ruling) {
                            "ركن" -> Color(0xFFB3261E)
                            "واجب" -> GoldAccent
                            "شرط" -> Color(0xFF1565C0)
                            else -> EmeraldPrimary
                        }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${step.order}. ${step.title}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = rsp(15f),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = badgeColor.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = step.ruling,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            color = badgeColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Text(
                                    text = step.detail,
                                    fontSize = rsp(14f),
                                    lineHeight = rsp(23f),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = step.dhikrOrNote,
                                            fontSize = rsp(12.5f),
                                            lineHeight = rsp(20f),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "الدليل: ${step.source}",
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ZadSection.JANAZAH -> {
                    items(ZadAlMuslimData.janazahItems, key = { it.id }) { card ->
                        ZadInfoCardView(card)
                    }
                }

                ZadSection.DAILY_GEMS -> {
                    items(ZadAlMuslimData.dailyGems, key = { it.id }) { card ->
                        ZadInfoCardView(card)
                    }
                }
            }
        }
    }
}

@Composable
private fun ZadInfoCardView(card: ZadInfoCard) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = card.badge,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = card.title,
                fontWeight = FontWeight.Bold,
                fontSize = rsp(15.5f),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = card.body,
                fontSize = rsp(14f),
                lineHeight = rsp(24f),
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "المصدر: ${card.source}",
                    modifier = Modifier.padding(10.dp),
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
