package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.ui.theme.TarteelyDisplayFont
import com.example.ui.theme.TarteelySerifFont
import com.example.ui.viewmodel.AppNavTab
import com.example.ui.viewmodel.TarteeliViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * الشاشة الرئيسية الأصلية لتطبيق ترتيلي:
 * هادئة، فاخرة، منظّمة، بدون حشو أو تمرير طويل.
 * هوية بصرية خاصة بترتيلي (زمردي عميق + ذهبي عتيق + كريمي دافئ) مع دعم كامل للوضع الليلي.
 */
@Composable
fun TarteelyHomeScreen(
    viewModel: TarteeliViewModel,
    onOpenSub: (MoreSub) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prayerTimes by viewModel.prayerTimes.collectAsState()
    val appDark by viewModel.appDarkMode.collectAsState()
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val teal = if (isDark) Color(0xFF7AD6C5) else Color(0xFF146F68)

    val userName = remember {
        context.getSharedPreferences("tarteeli_profile", android.content.Context.MODE_PRIVATE)
            .getString("name", "")?.trim().orEmpty()
    }
    val greeting = if (userName.isNotEmpty()) "السلام عليكم، $userName" else "السلام عليكم ورحمة الله"

    val mainSections = listOf(
        TarteelyHubItem(
            title = "القرآن الكريم",
            subtitle = "المصحف، التفسير، أسباب النزول، الإعراب، الاستماع، التحفيظ",
            icon = Icons.Default.MenuBook,
            badge = "٩",
            accent = primary,
            testTag = "home_card_quran",
            onClick = { onOpenSub(MoreSub.QURAN_HUB) }
        ),
        TarteelyHubItem(
            title = "الصلاة",
            subtitle = "المواقيت، الأذان، المؤذنين، الإقامة، التنبيه، القبلة",
            icon = Icons.Default.Mosque,
            badge = "٧",
            accent = gold,
            testTag = "home_card_prayer",
            onClick = { onOpenSub(MoreSub.PRAYER_HUB) }
        ),
        TarteelyHubItem(
            title = "الأذكار",
            subtitle = "الصباح، المساء، بعد الصلاة، النوم، المنزل، السبحة",
            icon = Icons.Default.Spa,
            badge = "٦",
            accent = teal,
            testTag = "home_card_azkar",
            onClick = { onOpenSub(MoreSub.AZKAR_HUB) }
        ),
        TarteelyHubItem(
            title = "السنة النبوية",
            subtitle = "البخاري، مسلم، السنن، رياض الصالحين، الأربعون",
            icon = Icons.Default.AutoStories,
            badge = "٨ كتب",
            accent = primary,
            testTag = "home_card_sunnah",
            onClick = { onOpenSub(MoreSub.SUNNAH_HUB) }
        ),
        TarteelyHubItem(
            title = "الرقية الشرعية",
            subtitle = "الرقية الكاملة، الآيات، الأدعية، أذكار التحصين",
            icon = Icons.Default.Shield,
            badge = "٤",
            accent = teal,
            testTag = "home_card_ruqyah",
            onClick = { onOpenSub(MoreSub.RUQYAH_HUB) }
        ),
        TarteelyHubItem(
            title = "قصص الأنبياء",
            subtitle = "٢٥ نبيًا كل قصة في صفحة مستقلة + الصحابة",
            icon = Icons.Default.HistoryEdu,
            badge = "٢٥",
            accent = gold,
            testTag = "home_card_prophets",
            onClick = { onOpenSub(MoreSub.PROPHETS_HUB) }
        )
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("tarteely_home_screen"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 0.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Refined sanctuary top header with greeting, Hijri date & quick actions
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 10.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ترتيلي",
                        fontFamily = TarteelyDisplayFont,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        // على الخلفية الغامقة الـprimary غامق أوي وبيختفي، فالذهبي هو المقروء
                        color = if (isDark) gold else primary
                    )
                    Text(
                        text = "$greeting  •  ${prayerTimes.hijriDateFormatted}",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = { onOpenSub(MoreSub.SEARCH) },
                        modifier = Modifier.testTag("home_search_btn")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "بحث شامل", tint = primary)
                    }
                    IconButton(
                        onClick = { onOpenSub(MoreSub.FAVORITES) },
                        modifier = Modifier.testTag("home_favorites_btn")
                    ) {
                        Icon(Icons.Default.Bookmarks, contentDescription = "المفضلة", tint = gold)
                    }
                    IconButton(
                        onClick = {
                            val nextDark = !(appDark ?: isDark)
                            viewModel.setAppDarkMode(nextDark)
                        },
                        modifier = Modifier.testTag("home_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "تبديل المظهر",
                            tint = primary
                        )
                    }
                }
            }
        }

        // Compact Next Prayer Card with subtle original geometry
        item {
            Surface(
                onClick = { onOpenSub(MoreSub.PRAYER_TIMES) },
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, gold.copy(alpha = if (isDark) 0.40f else 0.48f)),
                shadowElevation = if (isDark) 0.dp else 4.dp,
                modifier = Modifier.fillMaxWidth().testTag("home_next_prayer_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                if (isDark) listOf(Color(0xFF0C2E24), Color(0xFF144B3A))
                                else listOf(Color(0xFF084736), Color(0xFF0F6B51))
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val stroke = Stroke(width = 1.dp.toPx())
                        val center = Offset(size.width * 0.10f, size.height * 0.50f)
                        val r = size.height * 0.62f
                        for (rot in listOf(0.0, 45.0)) {
                            val p = Path()
                            for (i in 0 until 4) {
                                val a = (rot + i * 90.0) * PI / 180.0
                                val x = center.x + (r * cos(a)).toFloat()
                                val y = center.y + (r * sin(a)).toFloat()
                                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                            }
                            p.close()
                            drawPath(p, gold.copy(alpha = 0.15f), style = stroke)
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "الصلاة القادمة",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFFFFECBB).copy(alpha = 0.88f)
                                )
                                Text(
                                    text = prayerTimes.nextPrayerName,
                                    fontFamily = TarteelySerifFont,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFFBF2)
                                )
                                Text(
                                    text = "${prayerTimes.timeRemainingFormatted}  •  ${prayerTimes.locationName}",
                                    fontSize = 12.sp,
                                    color = Color(0xFFE7F0EC).copy(alpha = 0.90f)
                                )
                            }
                            Surface(
                                onClick = { viewModel.openQibla() },
                                shape = RoundedCornerShape(14.dp),
                                color = gold.copy(alpha = 0.22f),
                                border = BorderStroke(0.8.dp, gold.copy(alpha = 0.55f)),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("home_qibla_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Explore, contentDescription = "القبلة", tint = Color(0xFFFFECBB), modifier = Modifier.size(18.dp))
                                    Text("القبلة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFFBF2))
                                }
                            }
                        }

                        // Compact 5-prayer time strip
                        val five = listOf(prayerTimes.fajr, prayerTimes.dhuhr, prayerTimes.asr, prayerTimes.maghrib, prayerTimes.isha)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            five.forEach { p ->
                                val isNext = p.isNext || p.nameArabic == prayerTimes.nextPrayerName
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = p.nameArabic,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.Normal,
                                        color = if (isNext) Color(0xFFFFECBB) else Color.White.copy(alpha = 0.78f)
                                    )
                                    Text(
                                        text = p.timeFormatted,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isNext) Color(0xFFFFFBF2) else Color.White.copy(alpha = 0.92f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Main Sections Header
        item {
            TarteelySectionLabel(
                title = "الأقسام الرئيسية",
                trailing = "اختر قسماً للدخول"
            )
        }

        // 6 balanced primary cards
        item { TarteelyHubGrid(items = mainSections) }

        // 7th Primary Section: Islamiyat (prominent wide card)
        item {
            TarteelyListCard(
                title = "الإسلاميات",
                subtitle = "أسماء الله الحسنى، رمضان، التقويم الهجري، المناسبات الإسلامية، مواسم الطاعات والمزيد",
                icon = Icons.Default.Star,
                badge = "شامل",
                accent = gold,
                testTag = "home_card_islamiyat",
                onClick = { onOpenSub(MoreSub.ISLAMIYAT_HUB) }
            )
        }

        // Compact bottom quick links row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("متابعة", Icons.Default.Analytics) { viewModel.setTab(AppNavTab.STATS) },
                    Triple("البحث", Icons.Default.Search) { onOpenSub(MoreSub.SEARCH) },
                    Triple("المفضلة", Icons.Default.Bookmarks) { onOpenSub(MoreSub.FAVORITES) },
                    Triple("التخصيص", Icons.Default.Tune) { onOpenSub(MoreSub.CUSTOMIZE) }
                ).forEach { (label, icon, action) ->
                    Surface(
                        onClick = action,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f).heightIn(min = 58.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(icon, contentDescription = label, tint = primary, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.height(3.dp))
                            Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        }
                    }
                }
            }
        }

        // One-tap switcher to the old classic design as an alternative
        item {
            Surface(
                onClick = {
                    com.example.data.more.DashboardPrefs.setHomeStyle(context, com.example.data.more.DashboardPrefs.HOME_CLASSIC)
                    viewModel.setAppTheme(com.example.ui.theme.THEME_EMERALD)
                },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(0.8.dp, gold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("home_switch_classic_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.History, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                        Text(
                            "التبديل إلى التصميم القديم (البديل الكلاسيكي)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(Icons.Default.SwapHoriz, contentDescription = "تبديل", tint = gold, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
