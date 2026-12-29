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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.download.SurahDownloadStatus
import com.example.data.model.PlayerState
import com.example.data.model.RadioStation
import com.example.data.model.Reciter
import com.example.data.model.Surah
import com.example.data.quran.QuranDataProvider
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.viewmodel.TarteeliViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioScreen(
    viewModel: TarteeliViewModel,
    modifier: Modifier = Modifier,
    radioOnly: Boolean = false,
    onBack: (() -> Unit)? = null
) {
    val playbackState by viewModel.playbackState.collectAsState()
    val selectedReciter by viewModel.selectedReciter.collectAsState()
    val favoriteTracks by viewModel.favoriteTracks.collectAsState()
    val surahDownloads by viewModel.surahDownloadStates.collectAsState()

    var selectedTab by remember { mutableStateOf(if (radioOnly) 0 else 1) } // 0: Radio, 1: Reciters (Egypt & World), 2: Favorites
    var reciterFilterEgyptian by remember { mutableStateOf<Boolean?>(null) } // null: All, true: Egyptian, false: Islamic World
    var searchSurahText by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("audio_screen")
    ) {
        // Audio Screen Header
        if (isMuslimunaTheme()) {
            MuslimunaInternalTopBar(
                title = if (radioOnly) "الإذاعات المباشرة" else "القراء والتلاوات",
                subtitle = if (radioOnly) "بث مباشر للقرآن الكريم" else "اختر القارئ والسورة، أو وضع التلفزيون",
                onBack = onBack
            )
        } else {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (radioOnly) "الإذاعات" else "القراء والتلاوات",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = if (radioOnly) "بث مباشر للقرآن الكريم" else "اختر القارئ والسورة، أو وضع التلفزيون",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    if (onBack != null) IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }

        if (!radioOnly) Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { viewModel.openMore(MoreSub.RECITERS.name) }) { Text("بحث في كل القراء") }
            TextButton(onClick = { viewModel.openMore(MoreSub.TOOLS.name) }) { Text("مؤقت النوم") }
        }
        // Segmented Tabs: Radio / Reciters / Favorites
        if (!radioOnly) TabRow(
            selectedTabIndex = selectedTab - 1,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = EmeraldPrimary
        ) {
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("المصاحف والقرّاء", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("المفضلة (${favoriteTracks.size})", fontWeight = FontWeight.Bold) }
            )
        }

        // Studio Identity Hero when idle so the audio section feels rich and purposeful
        if (playbackState.state == PlayerState.IDLE) {
            com.example.ui.components.SectionIdentityHero(
                title = if (radioOnly) "إذاعات القرآن المباشرة" else "مكتبة القراء والتلاوات",
                subtitle = if (radioOnly) "بث إذاعي متواصل لنخبة من إذاعات القرآن الكريم"
                else "اختر القارئ المفضل واستمع بجودة نقية أو افتح وضع التلفزيون الفضائي",
                icon = if (radioOnly) Icons.Default.Radio else Icons.Default.GraphicEq,
                gradientStart = Color(0xFF072821),
                gradientEnd = Color(0xFF0A1D2E),
                accent = Color(0xFFE7C878),
                badge = if (radioOnly) "مباشر" else "استماع وتنزيل",
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .testTag("active_player_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(EmeraldDark, EmeraldPrimary, EmeraldLight)
                            )
                        )
                        .border(1.dp, GoldAccent.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                        .padding(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (playbackState.state == PlayerState.PLAYING) Color.Green else GoldAccent)
                                )
                                Text(
                                    text = if (playbackState.isLiveRadio) "بث مباشر متواصل" else "تلاوة مسجلة",
                                    style = MaterialTheme.typography.labelSmall.copy(color = GoldLight, fontWeight = FontWeight.Bold)
                                )
                            }

                            IconButton(
                                onClick = { viewModel.stopAudio() }
                            ) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "إيقاف", tint = Color.White.copy(alpha = 0.85f))
                            }
                        }

                        // Title & Reciter Info
                        Column {
                            Text(
                                text = playbackState.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = playbackState.subtitle,
                                style = MaterialTheme.typography.bodyMedium.copy(color = Color.White.copy(alpha = 0.85f)),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Progress Seek Bar (if not live radio)
                        if (!playbackState.isLiveRadio && playbackState.durationMs > 0) {
                            Column {
                                Slider(
                                    value = playbackState.currentPositionMs.toFloat(),
                                    onValueChange = { viewModel.seekAudio(it.toLong()) },
                                    valueRange = 0f..playbackState.durationMs.toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = GoldAccent,
                                        activeTrackColor = GoldAccent,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                    )
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = formatMillis(playbackState.currentPositionMs),
                                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.8f))
                                    )
                                    Text(
                                        text = formatMillis(playbackState.durationMs),
                                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.8f))
                                    )
                                }
                            }
                        }

                        // Player Controls (Rewind 10, Play/Pause, Forward 10)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!playbackState.isLiveRadio) {
                                IconButton(
                                    onClick = { viewModel.audioManager.rewind10() }
                                ) {
                                    Icon(imageVector = Icons.Default.Replay10, contentDescription = "تأخير ١٠ ثوان", tint = Color.White, modifier = Modifier.size(26.dp))
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                            }

                            // Play / Pause Circle
                            IconButton(
                                onClick = { viewModel.togglePlayPause() },
                                modifier = Modifier
                                    .size(58.dp)
                                    .background(GoldAccent, CircleShape)
                                    .testTag("audio_play_pause_btn")
                            ) {
                                if (playbackState.state == PlayerState.BUFFERING) {
                                    CircularProgressIndicator(modifier = Modifier.size(26.dp), color = Color(0xFF2B1D00), strokeWidth = 3.dp)
                                } else {
                                    Icon(
                                        imageVector = if (playbackState.state == PlayerState.PLAYING) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (playbackState.state == PlayerState.PLAYING) "إيقاف مؤقت" else "تشغيل",
                                        tint = Color(0xFF2B1D00),
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }

                            if (!playbackState.isLiveRadio) {
                                Spacer(modifier = Modifier.width(14.dp))
                                IconButton(
                                    onClick = { viewModel.audioManager.forward10() }
                                ) {
                                    Icon(imageVector = Icons.Default.Forward10, contentDescription = "تقديم ١٠ ثوان", tint = Color.White, modifier = Modifier.size(26.dp))
                                }
                            }
                        }

                        // زر وضع التلفزيون: شاشة عرض قرآنية كاملة للآيات مع التلاوة
                        if (!playbackState.isLiveRadio) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(1.dp, GoldAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        viewModel.openTvMode(
                                            surah = playbackState.surahNumber ?: 1,
                                            ayah = 1,
                                            reciterId = playbackState.reciterId
                                        )
                                    }
                                    .padding(vertical = 10.dp)
                                    .testTag("open_tv_mode"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tv,
                                    contentDescription = null,
                                    tint = GoldLight,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "وضع التلفزيون",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tab Content
        when (selectedTab) {
            0 -> {
                // Radio Stations Tab
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 90.dp)
                ) {
                    item {
                        Text(
                            text = "الإذاعات الإسلامية الرسمية والبث المباشر",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        )
                    }

                    items(viewModel.audioRepo.radioStations) { station ->
                        val isPlayingThis = playbackState.isLiveRadio && playbackState.title == station.name && playbackState.state == PlayerState.PLAYING

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (isPlayingThis) viewModel.togglePlayPause() else viewModel.playRadioStation(station)
                                },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isPlayingThis) EmeraldPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(if (isPlayingThis) EmeraldPrimary else GoldAccent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Radio,
                                            contentDescription = null,
                                            tint = if (isPlayingThis) Color.White else GoldAccent,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = station.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = station.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        if (isPlayingThis) viewModel.togglePlayPause() else viewModel.playRadioStation(station)
                                    },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(if (isPlayingThis) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingThis) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlayingThis) "إيقاف" else "تشغيل",
                                        tint = if (isPlayingThis) Color.White else EmeraldPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                // Reciters & Surahs Catalog
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp)
                ) {
                    // Filter Chips: All / Egyptian Reciters / Islamic World
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = reciterFilterEgyptian == null,
                            onClick = { reciterFilterEgyptian = null },
                            label = { Text("جميع القراء") }
                        )
                        FilterChip(
                            selected = reciterFilterEgyptian == true,
                            onClick = { reciterFilterEgyptian = true },
                            label = { Text("أعلام مصر 🇪🇬") }
                        )
                        FilterChip(
                            selected = reciterFilterEgyptian == false,
                            onClick = { reciterFilterEgyptian = false },
                            label = { Text("العالم الإسلامي 🌍") }
                        )
                    }

                    // Reciters Horizontal Carousel
                    val filteredReciters = viewModel.audioRepo.recitersList.filter {
                        if (reciterFilterEgyptian == null) true
                        else it.isEgyptian == reciterFilterEgyptian
                    }

                    // لستة واحدة بالقراء: اسم القارئ، علامة على المختار، وزرار سماع قصير جنبه
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .testTag("reciters_single_list"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filteredReciters.forEach { reciter ->
                            val isSelected = reciter.id == selectedReciter.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { viewModel.selectReciter(reciter) }
                                    .testTag("reciter_row_${reciter.id}"),
                                color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) GoldAccent else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "القارئ المختار",
                                            tint = GoldAccent,
                                            modifier = Modifier.testTag("reciter_selected_mark")
                                        )
                                    } else {
                                        Icon(
                                            Icons.Default.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = reciter.name,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                        Text(
                                            text = reciter.riwayah,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 10.sp,
                                                color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val first = QuranDataProvider.surahList.firstOrNull {
                                                reciter.availableSurahs?.contains(it.number) != false
                                            }
                                            if (first != null) viewModel.playSurahRecitation(reciter, first)
                                        },
                                        modifier = Modifier.testTag("reciter_play_${reciter.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = "اسمع ${reciter.name}",
                                            tint = if (isSelected) GoldAccent else EmeraldPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Surahs List for Selected Reciter
                    Text(
                        text = "سور القرآن بصوت ${selectedReciter.name}:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.padding(top = 10.dp)
                    )
                    Text(
                        text = "اضغط على زر التنزيل بجانب أي سورة للاستماع إليها لاحقاً بدون إنترنت",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 90.dp)
                    ) {
                        val surahs = QuranDataProvider.surahList.filter { selectedReciter.availableSurahs?.contains(it.number) != false }
                        items(surahs) { surah ->
                            val isPlayingThis = !playbackState.isLiveRadio &&
                                    playbackState.reciterId == selectedReciter.id &&
                                    playbackState.surahNumber == surah.number &&
                                    playbackState.state == PlayerState.PLAYING

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (isPlayingThis) viewModel.togglePlayPause()
                                        else viewModel.playSurahRecitation(selectedReciter, surah)
                                    },
                                color = if (isPlayingThis) EmeraldPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                tonalElevation = 1.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(GoldAccent.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${surah.number}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = GoldAccent
                                                )
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "سورة ${surah.name}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "${surah.revelationType} • ${surah.versesCount} آية",
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        // Offline download button
                                        when (val dl = surahDownloads["${selectedReciter.id}_${surah.number}"] ?: SurahDownloadStatus.NotDownloaded) {
                                            is SurahDownloadStatus.Downloading -> {
                                                CircularProgressIndicator(
                                                    progress = { dl.progress },
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .padding(2.dp),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    strokeWidth = 2.5.dp
                                                )
                                            }
                                            is SurahDownloadStatus.Downloaded -> {
                                                IconButton(
                                                    onClick = { viewModel.deleteSurahDownload(selectedReciter.id, surah.number) }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = "تم التنزيل - اضغط للحذف",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            is SurahDownloadStatus.Failed -> {
                                                IconButton(
                                                    onClick = { viewModel.downloadSurah(selectedReciter, surah) }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Refresh,
                                                        contentDescription = "فشل التنزيل - إعادة المحاولة",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                            else -> {
                                                IconButton(
                                                    onClick = { viewModel.downloadSurah(selectedReciter, surah) }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Download,
                                                        contentDescription = "تنزيل للاستماع بدون إنترنت",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        IconButton(
                                            onClick = { viewModel.toggleFavoriteTrack(selectedReciter, surah) }
                                        ) {
                                            val isFav = favoriteTracks.any { it.reciterId == selectedReciter.id && it.surahNumber == surah.number }
                                            Icon(
                                                imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                contentDescription = "المفضلة",
                                                tint = if (isFav) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                if (isPlayingThis) viewModel.togglePlayPause()
                                                else viewModel.playSurahRecitation(selectedReciter, surah)
                                            },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .background(if (isPlayingThis) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = if (isPlayingThis) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = "تشغيل",
                                                tint = if (isPlayingThis) Color.White else EmeraldPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                // Favorites Tab
                if (favoriteTracks.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(54.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "قائمة التلاوات المفضلة فارغة حالياً",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "انقر على رمز القلب بجانب أي سورة لإضافتها هنا",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(top = 10.dp, bottom = 90.dp)
                    ) {
                        items(favoriteTracks) { fav ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        viewModel.audioManager.playStream(
                                            url = fav.audioUrl,
                                            title = "سورة ${fav.surahName}",
                                            subtitle = fav.reciterName,
                                            isLiveRadio = false,
                                            reciterId = fav.reciterId,
                                            surahNumber = fav.surahNumber
                                        )
                                    },
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Favorite, contentDescription = null, tint = Color.Red)
                                        Column {
                                            Text(
                                                text = "سورة ${fav.surahName}",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = fav.reciterName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            viewModel.audioManager.playStream(
                                                url = fav.audioUrl,
                                                title = "سورة ${fav.surahName}",
                                                subtitle = fav.reciterName,
                                                isLiveRadio = false,
                                                reciterId = fav.reciterId,
                                                surahNumber = fav.surahNumber
                                            )
                                        },
                                        modifier = Modifier.size(36.dp).background(EmeraldPrimary, CircleShape)
                                    ) {
                                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "تشغيل", tint = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMillis(millis: Long): String {
    val totalSec = millis / 1000
    val m = totalSec / 60
    val s = totalSec % 60
    val sStr = if (s < 10) "0$s" else "$s"
    return "$m:$sStr"
}
