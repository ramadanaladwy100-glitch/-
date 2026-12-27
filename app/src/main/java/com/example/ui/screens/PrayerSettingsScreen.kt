package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.TarteeliViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrayerSettingsScreen(
    viewModel: TarteeliViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // في التصميم الفاتح الجديد الهيدر بيبقى كريمي زي باقي الشاشات
    val creamHeader = com.example.ui.theme.LocalAppTheme.current.id == com.example.ui.theme.THEME_CREAM
    val settings by viewModel.prayerSettings.collectAsState()
    val prayerTimes by viewModel.prayerTimes.collectAsState()
    val isLoading by viewModel.isPrayerLoading.collectAsState()
    val statusMessage by viewModel.prayerStatusMessage.collectAsState()

    // Local UI state for selections before applying
    var selectedCountry by remember(settings) {
        mutableStateOf(
            PrayerLocationsDataProvider.findCountryByEnglishName(settings.country)
                ?: PrayerLocationsDataProvider.countries.first()
        )
    }
    var selectedCity by remember(settings, selectedCountry) {
        mutableStateOf(
            PrayerLocationsDataProvider.findCityByEnglishName(selectedCountry, settings.city)
                ?: selectedCountry.cities.first()
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var locationModeIndex by remember(settings.isAutoLocation) {
        mutableIntStateOf(if (settings.isAutoLocation) 0 else 1)
    }

    // Permission launcher for Location
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineGranted || coarseGranted) {
            viewModel.detectAndApplyLocation(context)
        } else {
            Toast.makeText(context, "يلزم منح إذن الموقع لتحديد مواقيت الصلاة تلقائياً", Toast.LENGTH_LONG).show()
        }
    }

    // Show status message snackbar / toast
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearPrayerStatusMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "إعدادات مواقيت الصلاة",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (creamHeader) MaterialTheme.colorScheme.onSurface else Color.White
                        )
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("prayer_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = if (creamHeader) MaterialTheme.colorScheme.onSurface else Color.White
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshPrayerTimes() },
                        enabled = !isLoading,
                        modifier = Modifier.testTag("prayer_settings_refresh_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = GoldAccent,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "تحديث",
                                tint = GoldAccent
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (creamHeader) MaterialTheme.colorScheme.surface else EmeraldDark
                )
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .testTag("prayer_settings_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp)
        ) {
            // 0. شكل كارت مواقيت الصلاة (الحالي / فوانيس / هلال)
            item {
                var styleId by remember { mutableIntStateOf(com.example.ui.components.PrayerStyles.get(context)) }
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("prayer_style_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "شكل مواقيت الصلاة",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "اختار الشكل اللي يريحك — الشكل الحالي موجود زي ما هو.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            com.example.ui.components.PrayerStyles.options.forEach { opt ->
                                val sel = styleId == opt.id
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .clickable {
                                            styleId = opt.id
                                            com.example.ui.components.PrayerStyles.set(context, opt.id)
                                        }
                                        .testTag("prayer_style_" + opt.id)
                                ) {
                                    Text(
                                        (if (sel) "✓ " else "") + opt.title,
                                        fontSize = 12.sp,
                                        color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        // خلفية الكارت: القديمة (افتراضي) أو سماء بتتغيّر مع الوقت
                        val skyOn by com.example.data.more.CardBackgroundPrefs.sky.collectAsState()
                        Text(
                            "خلفية كارت المواقيت",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Text(
                            if (skyOn) "سماء بتتغيّر مع الوقت: ليل ونجوم، فجر، شروق، ظهر، عصر، ومغرب."
                            else "الخلفية القديمة زي ما هي.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(false to "الخلفية القديمة", true to "سماء تتغيّر مع الوقت").forEach { (on, label) ->
                                val sel = skyOn == on
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .clickable { com.example.data.more.CardBackgroundPrefs.set(context, on) }
                                        .testTag(if (on) "prayer_card_sky_on" else "prayer_card_sky_off")
                                ) {
                                    Text(
                                        (if (sel) "✓ " else "") + label,
                                        fontSize = 12.sp,
                                        color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1. Current Active Location & Prayer Summary Banner
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("prayer_preview_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(EmeraldDark, EmeraldPrimary, EmeraldLight)
                                )
                            )
                            .border(1.dp, GoldAccent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = GoldAccent.copy(alpha = 0.25f),
                                        shape = CircleShape,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (settings.isAutoLocation) Icons.Default.GpsFixed else Icons.Default.LocationCity,
                                                contentDescription = null,
                                                tint = GoldAccent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = prayerTimes.locationName,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        )
                                        Text(
                                            text = if (prayerTimes.isLiveApi) "متصل بـ API الفلكي المباشر" else "الحساب الفلكي الدقيق (محلي)",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (prayerTimes.isLiveApi) GoldAccent else Color.White.copy(alpha = 0.8f)
                                            )
                                        )
                                    }
                                }

                                Surface(
                                    color = if (prayerTimes.isLiveApi) Color(0xFF1B5E20).copy(alpha = 0.8f) else Color(0xFF4A3E00),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (prayerTimes.isLiveApi) Icons.Default.CloudDone else Icons.Default.OfflinePin,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (prayerTimes.isLiveApi) "مباشر" else "محلي",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.15f))

                            // 6 Prayer Times Preview Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                prayerTimes.allPrayers.forEach { prayer ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 2.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (prayer.isNext) GoldAccent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f))
                                            .padding(vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = prayer.nameArabic,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (prayer.isNext) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 10.sp,
                                                color = if (prayer.isNext) GoldAccent else Color.White.copy(alpha = 0.85f)
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = prayer.timeFormatted,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (prayer.isNext) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 10.sp,
                                                color = Color.White
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Location Mode Selector (Auto GPS vs Manual Country/City)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "طريقة تحديد الموقع",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )

                        // Segmented Tab Selector
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .padding(4.dp)
                        ) {
                            // GPS Mode Tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (locationModeIndex == 0) EmeraldPrimary else Color.Transparent
                                    )
                                    .clickable {
                                        locationModeIndex = 0
                                    }
                                    .padding(vertical = 10.dp)
                                    .testTag("tab_auto_location"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MyLocation,
                                        contentDescription = null,
                                        tint = if (locationModeIndex == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "الموقع التلقائي (GPS)",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (locationModeIndex == 0) FontWeight.Bold else FontWeight.Medium,
                                            color = if (locationModeIndex == 0) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }

                            // Manual Selection Tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (locationModeIndex == 1) EmeraldPrimary else Color.Transparent
                                    )
                                    .clickable {
                                        locationModeIndex = 1
                                    }
                                    .padding(vertical = 10.dp)
                                    .testTag("tab_manual_location"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Public,
                                        contentDescription = null,
                                        tint = if (locationModeIndex == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "اختيار الدولة والمدينة",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (locationModeIndex == 1) FontWeight.Bold else FontWeight.Medium,
                                            color = if (locationModeIndex == 1) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }

                        // Auto GPS Content
                        AnimatedVisibility(visible = locationModeIndex == 0) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "يتم استخدام مستشعر الـ GPS لتحديد خطوط الطول والعرض بدقة فائقة، مما يتيح حساب دقيق لمواقيت الصلاة حسب الموقع الجغرافي الفعلي.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 18.sp
                                    )
                                )

                                Button(
                                    onClick = {
                                        val hasFine = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED
                                        val hasCoarse = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED

                                        if (hasFine || hasCoarse) {
                                            viewModel.detectAndApplyLocation(context)
                                        } else {
                                            locationPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("btn_detect_gps_location"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("جاري تحديد الموقع...")
                                    } else {
                                        Icon(imageVector = Icons.Default.GpsFixed, contentDescription = null, tint = GoldAccent)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "تحديد موقعي الحالي الآن",
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                if (settings.isAutoLocation) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text(
                                                text = if (settings.cityArabic == "موقعك الحالي" || settings.cityArabic.isBlank())
                                                    "موقعك الحالي معروف بالإحداثيات بس — اختار مدينتك من تحت عشان الاسم يظهر في كارت المواقيت"
                                                else "الموقع الحالي المعتمد: ${settings.cityArabic} (${String.format(java.util.Locale.ROOT, "%.4f", settings.latitude)}, ${String.format(java.util.Locale.ROOT, "%.4f", settings.longitude)})",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Manual Country & City Selection Content
                        AnimatedVisibility(visible = locationModeIndex == 1) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Search Country or City
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("prayer_location_search_input"),
                                    placeholder = { Text("ابحث عن الدولة أو المدينة...") },
                                    leadingIcon = {
                                        Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(imageVector = Icons.Default.Clear, contentDescription = "مسح")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )

                                // Country Selection
                                Text(
                                    text = "اختر الدولة:",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )

                                val filteredCountries = remember(searchQuery) {
                                    if (searchQuery.isBlank()) {
                                        PrayerLocationsDataProvider.countries
                                    } else {
                                        PrayerLocationsDataProvider.countries.filter { country ->
                                            country.nameArabic.contains(searchQuery, ignoreCase = true) ||
                                                    country.nameEnglish.contains(searchQuery, ignoreCase = true) ||
                                                    country.cities.any { it.nameArabic.contains(searchQuery, ignoreCase = true) || it.nameEnglish.contains(searchQuery, ignoreCase = true) }
                                        }
                                    }
                                }

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(filteredCountries) { country ->
                                        val isSelected = selectedCountry.id == country.id
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                selectedCountry = country
                                                selectedCity = country.cities.first()
                                                viewModel.selectCountryAndCity(country, country.cities.first())
                                            },
                                            label = {
                                                Text(
                                                    text = "${country.flagEmoji} ${country.nameArabic}",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = EmeraldPrimary,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("country_chip_${country.id.lowercase()}")
                                        )
                                    }
                                }

                                // City Selection
                                Text(
                                    text = "اختر المدينة في (${selectedCountry.nameArabic}):",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )

                                val filteredCities = remember(selectedCountry, searchQuery) {
                                    if (searchQuery.isBlank()) {
                                        selectedCountry.cities
                                    } else {
                                        selectedCountry.cities.filter {
                                            it.nameArabic.contains(searchQuery, ignoreCase = true) ||
                                                    it.nameEnglish.contains(searchQuery, ignoreCase = true)
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    filteredCities.forEach { city ->
                                        val isSelected = selectedCity.id == city.id
                                        SuggestionChip(
                                            onClick = {
                                                selectedCity = city
                                                viewModel.selectCountryAndCity(selectedCountry, city)
                                            },
                                            label = {
                                                Text(
                                                    text = city.nameArabic,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                )
                                            },
                                            icon = {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.LocationOn,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            },
                                            border = SuggestionChipDefaults.suggestionChipBorder(
                                                enabled = true,
                                                borderColor = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.testTag("city_chip_${city.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Calculation Method Selector
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("calculation_methods_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "طريقة الحساب الفلكية",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Text(
                            text = "تحدد زوايا انخفاض الشمس لحساب أوقات الفجر والعشاء المعتمدة رسمياً في كل دولة.",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )

                        PrayerLocationsDataProvider.calculationMethods.forEach { method ->
                            val isSelected = settings.calculationMethodId == method.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        viewModel.setCalculationMethod(method.id)
                                    }
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                color = if (isSelected) EmeraldPrimary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { viewModel.setCalculationMethod(method.id) },
                                        colors = RadioButtonDefaults.colors(selectedColor = EmeraldPrimary)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = method.nameArabic,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                        Text(
                                            text = method.description,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Juristic School for Asr
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("juristic_schools_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "المذهب الفقهي لحساب صلاة العصر",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        PrayerLocationsDataProvider.juristicSchools.forEach { school ->
                            val isSelected = settings.juristicMethodId == school.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.setJuristicMethod(school.id) }
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                color = if (isSelected) EmeraldPrimary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { viewModel.setJuristicMethod(school.id) },
                                        colors = RadioButtonDefaults.colors(selectedColor = EmeraldPrimary)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = school.nameArabic,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                        Text(
                                            text = school.description,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Manual Prayer Minute Adjustments
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("manual_adjustments_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "الضبط اليدوي للمواقيت (بالدقائق)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Text(
                            text = "يمكنك إضافة أو خصم دقائق لتطابق توقيت مسجدك المحلي بدقة.",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )

                        val prayers = listOf(
                            Triple("fajr", "الفجر", settings.fajrAdjustmentMinutes),
                            Triple("dhuhr", "الظهر", settings.dhuhrAdjustmentMinutes),
                            Triple("asr", "العصر", settings.asrAdjustmentMinutes),
                            Triple("maghrib", "المغرب", settings.maghribAdjustmentMinutes),
                            Triple("isha", "العشاء", settings.ishaAdjustmentMinutes)
                        )

                        prayers.forEach { (key, name, adj) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(
                                        onClick = { viewModel.updateManualAdjustment(key, -1) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RemoveCircleOutline,
                                            contentDescription = "إنقاص دقيقة",
                                            tint = if (adj > -30) EmeraldPrimary else MaterialTheme.colorScheme.outline
                                        )
                                    }

                                    Surface(
                                        color = if (adj != 0) EmeraldPrimary else MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.widthIn(min = 48.dp)
                                    ) {
                                        Text(
                                            text = if (adj > 0) "+$adj د" else if (adj < 0) "$adj د" else "0 د",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (adj != 0) Color.White else MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center
                                            ),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { viewModel.updateManualAdjustment(key, 1) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddCircleOutline,
                                            contentDescription = "زيادة دقيقة",
                                            tint = if (adj < 30) EmeraldPrimary else MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Notification Settings Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("adhan_notifications_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = GoldAccent.copy(alpha = 0.2f),
                                shape = CircleShape,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = GoldAccent
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = "تنبيهات الأذان ومواقيت الصلاة",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "إشعار عند دخول وقت كل صلاة مع العد التنازلي",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }
                        }

                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { viewModel.togglePrayerNotifications(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = EmeraldPrimary
                            )
                        )
                    }
                }
            }

            // 6.5 خدمة دائمة: بتخلي التطبيق صاحي عشان الأذان يشتغل في ميعاده
            item {
                var keepAlive by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(
                        com.example.data.notifications.KeepAliveService.isEnabled(context)
                    )
                }
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("keepalive_card"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "خلّي ترتيلي صاحي عشان الأذان",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "إشعار صغير ثابت في الشريط. بيضمن إن الأذان يشتغل والتطبيق مقفول، ومش بيستهلك بطارية.",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                        Switch(
                            checked = keepAlive,
                            onCheckedChange = {
                                keepAlive = it
                                com.example.data.notifications.KeepAliveService.setEnabled(context, it)
                            },
                            modifier = Modifier.testTag("keepalive_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = EmeraldPrimary
                            )
                        )
                    }
                }
            }

            // 7. Save and Apply Button
            item {
                Button(
                    onClick = {
                        viewModel.refreshPrayerTimes()
                        Toast.makeText(context, "تم حفظ وتطبيق إعدادات مواقيت الصلاة بنجاح", Toast.LENGTH_SHORT).show()
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("prayer_settings_save_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = GoldAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "حفظ وتطبيق التغييرات",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }
            }
        }
    }
}
