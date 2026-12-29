package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.more.DashboardPrefs
import com.example.data.more.WidgetThemeHelper
import com.example.ui.theme.AppThemes
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.TarteeliViewModel
import kotlin.math.roundToInt

/**
 * مركز تخصيص التطبيق بالكامل:
 * - التبديل بين تصميم «أنا مسلم ومسلمونا» والواجهة العصرية والواجهة الكلاسيكية (مع بقاء الثلاث كاملة دون حذف).
 * - الوضع الفاتح / الداكن / التلقائي حسب النظام.
 * - ألوان الواجهة (6 ثيمات من بينها ثيم أنا مسلم ومسلمونا الداخلي).
 * - شكل الويدجت (4 أنماط تطبق مباشرة على ويدجت الشاشة الرئيسية).
 * - حجم خط التطبيق والخطوط والخلفيات.
 * - شاشة البداية، إظهار/إخفاء أقسام الرئيسية، وإعادة ترتيب الاختصارات السريعة.
 */
@Composable
fun CustomizationCenterScreen(
    viewModel: TarteeliViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val homeStyle by DashboardPrefs.homeStyle.collectAsState()
    val widgetTheme by DashboardPrefs.widgetTheme.collectAsState()
    val uiFontScale by DashboardPrefs.uiFontScale.collectAsState()
    val showSplash by DashboardPrefs.showSplash.collectAsState()
    val hiddenSections by DashboardPrefs.hiddenSections.collectAsState()
    val shortcutOrder by DashboardPrefs.shortcutOrder.collectAsState()

    val appDark by viewModel.appDarkMode.collectAsState()
    val appThemeId by viewModel.appTheme.collectAsState()
    val primary = MaterialTheme.colorScheme.primary

    SubScaffold("مركز التخصيص والإعدادات", onBack) {
        // 1. نمط الصفحة الرئيسية (ترتيلي الجديد + التصميم القديم الكلاسيكي + العصرية + أنا مسلم دون حذف أي تصميم)
        CustomizeSectionHeader("نمط التطبيق والتصميم البديل", Icons.Default.Dashboard)
        HomeStyleCard(
            title = "ترتيلي الجديد (الأقسام والبطاقات المستقلة)",
            subtitle = "هوية زمردية وذهبية وكريمية هادئة مع تنظيم كل قسم في بطاقات وصفحات مستقلة",
            selected = homeStyle == DashboardPrefs.HOME_TARTEELY,
            icon = Icons.Default.AutoAwesome,
            tag = "style_tarteely_card",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                DashboardPrefs.setHomeStyle(context, DashboardPrefs.HOME_TARTEELY)
                viewModel.setAppTheme(com.example.ui.theme.THEME_TARTEELY)
            }
        )
        HomeStyleCard(
            title = "التصميم القديم (الواجهة الكلاسيكية)",
            subtitle = "استعادة الشكل القديم الكامل: الرئيسية الكلاسيكية، شريط التنقل السابق، والألوان الزمردية السابقة دون حذف الجديد",
            selected = homeStyle == DashboardPrefs.HOME_CLASSIC,
            icon = Icons.Default.History,
            tag = "style_classic_card",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                DashboardPrefs.setHomeStyle(context, DashboardPrefs.HOME_CLASSIC)
                if (appThemeId == com.example.ui.theme.THEME_TARTEELY || appThemeId == com.example.ui.theme.THEME_MUSLIMUNA) {
                    viewModel.setAppTheme(com.example.ui.theme.THEME_EMERALD)
                }
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeStyleCard(
                title = "الواجهة العصرية",
                subtitle = "لوحة تحكم شاملة وتخصيص كامل",
                selected = homeStyle == DashboardPrefs.HOME_MODERN,
                icon = Icons.Default.SpaceDashboard,
                tag = "style_modern_card",
                modifier = Modifier.weight(1f),
                onClick = {
                    DashboardPrefs.setHomeStyle(context, DashboardPrefs.HOME_MODERN)
                    if (appThemeId == com.example.ui.theme.THEME_TARTEELY || appThemeId == com.example.ui.theme.THEME_MUSLIMUNA) {
                        viewModel.setAppTheme(com.example.ui.theme.THEME_CREAM)
                    }
                }
            )
            HomeStyleCard(
                title = "أنا مسلم ومسلمونا",
                subtitle = "التصميم الروحاني الخارجي والداخلي",
                selected = homeStyle == DashboardPrefs.HOME_MUSLIM,
                icon = Icons.Default.Mosque,
                tag = "style_muslim_card",
                modifier = Modifier.weight(1f),
                onClick = {
                    DashboardPrefs.setHomeStyle(context, DashboardPrefs.HOME_MUSLIM)
                    viewModel.setAppTheme(com.example.ui.theme.THEME_MUSLIMUNA)
                }
            )
        }

        // 2. الوضع الفاتح والداكن والتلقائي
        CustomizeSectionHeader("المظهر (فاتح / داكن)", Icons.Default.Contrast)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeChoiceChip(
                    label = "تلقائي",
                    selected = appDark == null,
                    icon = Icons.Default.BrightnessAuto,
                    tag = "theme_mode_auto",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.clearAppDarkMode() }
                )
                ModeChoiceChip(
                    label = "فاتح",
                    selected = appDark == false,
                    icon = Icons.Default.LightMode,
                    tag = "theme_mode_light",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.setAppDarkMode(false) }
                )
                ModeChoiceChip(
                    label = "داكن",
                    selected = appDark == true,
                    icon = Icons.Default.DarkMode,
                    tag = "theme_mode_dark",
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.setAppDarkMode(true) }
                )
            }
        }

        // 3. ألوان الواجهة (5 ثيمات)
        CustomizeSectionHeader("ألوان الواجهة", Icons.Default.Palette)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppThemes.forEach { spec ->
                val selected = appThemeId == spec.id
                Card(
                    onClick = { viewModel.setAppTheme(spec.id) },
                    shape = RoundedCornerShape(14.dp),
                    border = if (selected) BorderStroke(2.dp, primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_theme_${spec.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                            Box(Modifier.size(28.dp).clip(CircleShape).background(spec.light.primary).border(1.5.dp, Color.White, CircleShape))
                            Box(Modifier.size(28.dp).clip(CircleShape).background(spec.light.secondary).border(1.5.dp, Color.White, CircleShape))
                            Box(Modifier.size(28.dp).clip(CircleShape).background(spec.light.background).border(1.dp, spec.light.outline, CircleShape))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            spec.title,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "محدد", tint = primary)
                        }
                    }
                }
            }
        }

        // 4. شكل الويدجت (يطبق مباشرة على جميع ويدجت الشاشة الرئيسية)
        CustomizeSectionHeader("شكل الويدجت على الشاشة الرئيسية", Icons.Default.Widgets)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetThemeHelper.ALL.take(2).forEach { pal ->
                WidgetPaletteCard(
                    palette = pal,
                    selected = widgetTheme == pal.id,
                    modifier = Modifier.weight(1f),
                    onClick = { DashboardPrefs.setWidgetTheme(context, pal.id) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetThemeHelper.ALL.drop(2).forEach { pal ->
                WidgetPaletteCard(
                    palette = pal,
                    selected = widgetTheme == pal.id,
                    modifier = Modifier.weight(1f),
                    onClick = { DashboardPrefs.setWidgetTheme(context, pal.id) }
                )
            }
        }
        TextButton(
            onClick = { viewModel.openMore(MoreSub.WIDGET.name) },
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Icon(Icons.Default.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("معاينة وإضافة الويدجت للشاشة الرئيسية")
        }

        // 5. حجم خط التطبيق وروابط الخطوط والخلفيات
        CustomizeSectionHeader("حجم الخط والخطوط والخلفيات", Icons.Default.TextFields)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("حجم خط الواجهة", fontWeight = FontWeight.Bold)
                    Text(
                        "${(uiFontScale * 100).roundToInt()}٪",
                        color = primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Slider(
                    value = uiFontScale,
                    onValueChange = { DashboardPrefs.setUiFontScale(context, it) },
                    valueRange = 0.85f..1.35f,
                    steps = 9,
                    modifier = Modifier.testTag("ui_font_scale_slider")
                )
                Text(
                    "معاينة النص: ﴿ إِنَّ مَعَ الْعُسْرِ يُسْرًا ﴾",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.openMore(MoreSub.FONTS.name) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("الخطوط", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { viewModel.openMore(MoreSub.WALLPAPERS.name) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("الخلفيات", maxLines = 1)
                    }
                }
            }
        }

        // 6. شاشة البداية والإشعارات
        CustomizeSectionHeader("التجربة والإشعارات", Icons.Default.Tune)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("شاشة البداية (Splash Screen)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("عرض شعار ترتيلي لمدة ثانية عند فتح التطبيق", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = showSplash,
                        onCheckedChange = { DashboardPrefs.setShowSplash(context, it) },
                        modifier = Modifier.testTag("toggle_splash_screen")
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TextButton(
                    onClick = { viewModel.openMore(MoreSub.NOTIFICATIONS.name) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("فتح مركز إعدادات الإشعارات والأذان", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 7. إظهار / إخفاء أقسام الصفحة الرئيسية العصرية
        CustomizeSectionHeader("أقسام الواجهة العصرية", Icons.Default.Visibility)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(vertical = 4.dp)) {
                DashboardPrefs.ALL_SECTIONS.forEachIndexed { idx, (id, label) ->
                    val visible = id !in hiddenSections
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Switch(
                            checked = visible,
                            onCheckedChange = { DashboardPrefs.setSectionVisible(context, id, it) }
                        )
                    }
                    if (idx != DashboardPrefs.ALL_SECTIONS.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        }

        // 8. ترتيب الاختصارات السريعة
        CustomizeSectionHeader("ترتيب الاختصارات السريعة", Icons.Default.SwapVert)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(vertical = 4.dp)) {
                shortcutOrder.forEachIndexed { idx, id ->
                    val label = DashboardPrefs.SHORTCUT_LABELS[id] ?: id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${idx + 1}.",
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(28.dp)
                        )
                        Text(label, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = { DashboardPrefs.moveShortcut(context, id, -1) },
                            enabled = idx > 0
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "تحريك لأعلى")
                        }
                        IconButton(
                            onClick = { DashboardPrefs.moveShortcut(context, id, 1) },
                            enabled = idx < shortcutOrder.lastIndex
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "تحريك لأسفل")
                        }
                    }
                    if (idx != shortcutOrder.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { DashboardPrefs.resetShortcutsAndSections(context) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("customize_reset_btn")
        ) {
            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("استعادة الترتيب والأقسام الافتراضية")
        }
    }
}

@Composable
private fun CustomizeSectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = primary
        )
    }
}

@Composable
private fun HomeStyleCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = if (selected) BorderStroke(2.dp, primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
        ),
        modifier = modifier.testTag(tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant)
                if (selected) Icon(Icons.Default.CheckCircle, contentDescription = "مفعّل", tint = primary, modifier = Modifier.size(20.dp))
            }
            Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun ModeChoiceChip(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
        }
    }
}

@Composable
private fun WidgetPaletteCard(
    palette: com.example.data.more.WidgetPalette,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val bg = Color(palette.bgColor)
    val accent = Color(palette.accentColor)
    val textP = Color(palette.textPrimary)
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = if (selected) BorderStroke(2.dp, primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.testTag("widget_theme_${palette.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bg)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(accent))
                if (selected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "مختار", tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Text(palette.title, color = textP, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
            Text("معاينة الويدجت", color = accent, fontSize = 10.sp)
        }
    }
}
