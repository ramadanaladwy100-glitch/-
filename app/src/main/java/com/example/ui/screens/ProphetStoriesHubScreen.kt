package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.qisas.ProphetStories
import com.example.data.qisas.ProphetStory
import com.example.data.qisas.Qissa
import com.example.data.qisas.QissaGroup
import com.example.data.qisas.QisasDataProvider
import com.example.ui.components.*
import com.example.ui.theme.TarteelySerifFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * مركز قصص الأنبياء والصحابة بتصميم ترتيلي الجديد:
 * كل نبي في بطاقة مستقلة يفتح في صفحة قراءة كاملة مستقلة (فصول + آيات + أحاديث + دروس).
 */
@Composable
fun ProphetStoriesHubScreen(
    onBack: () -> Unit,
    onSearchGlobal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current.applicationContext
    var stories by remember { mutableStateOf<List<ProphetStory>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selectedProphet by remember { mutableStateOf<ProphetStory?>(null) }
    var selectedSahabi by remember { mutableStateOf<Qissa?>(null) }
    var group by remember { mutableStateOf(QissaGroup.ANBIYA) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        stories = withContext(Dispatchers.IO) { ProphetStories.all(ctx) }
        loading = false
    }

    selectedProphet?.let { p ->
        BackHandler { selectedProphet = null }
        ProphetStoryReader(story = p, onBack = { selectedProphet = null })
        return
    }
    selectedSahabi?.let { s ->
        BackHandler { selectedSahabi = null }
        QissaDetailScreen(qissa = s, onBack = { selectedSahabi = null })
        return
    }

    val filteredProphets = remember(stories, query) {
        val q = query.trim()
        if (q.isEmpty()) stories
        else stories.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.summaryLine.contains(q, ignoreCase = true) ||
                it.factsLine.contains(q, ignoreCase = true)
        }
    }
    val sahaba = remember(query) {
        val q = query.trim()
        QisasDataProvider.byGroup(QissaGroup.SAHABA).filter {
            q.isEmpty() || it.title.contains(q, ignoreCase = true) || it.tagline.contains(q, ignoreCase = true)
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val isDark = MaterialTheme.colorScheme.background.red < 0.25f

    Column(modifier = modifier.fillMaxSize().testTag("prophets_hub_screen")) {
        TarteelyTopHeader(
            title = "قصص الأنبياء",
            subtitle = "كل نبي في صفحة مستقلة بالترتيب الزمني",
            onBack = onBack,
            onSearch = onSearchGlobal
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                TarteelyCompactBanner(
                    title = "سلسلة الوحي والنبوة",
                    subtitle = "٢٥ نبياً بفصولها وآياتها وأحاديثها الموثقة ودروسها العملية",
                    badge = if (stories.isNotEmpty()) "${stories.size} نبياً" else null,
                    icon = Icons.Default.HistoryEdu
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = group == QissaGroup.ANBIYA,
                        onClick = { group = QissaGroup.ANBIYA },
                        label = { Text("الأنبياء (${stories.size})", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("prophets_tab_anbiya")
                    )
                    FilterChip(
                        selected = group == QissaGroup.SAHABA,
                        onClick = { group = QissaGroup.SAHABA },
                        label = { Text("الصحابة (${sahaba.size})", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("prophets_tab_sahaba")
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(if (group == QissaGroup.ANBIYA) "ابحث عن نبي..." else "ابحث عن صحابي...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = primary) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("prophets_hub_search")
                )
            }

            if (group == QissaGroup.ANBIYA) {
                if (loading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = primary)
                        }
                    }
                } else {
                    items(filteredProphets.chunked(2), key = { it.first().id }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { story ->
                                val orderNum = stories.indexOf(story) + 1
                                Surface(
                                    onClick = { selectedProphet = story },
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        0.9.dp,
                                        if (isDark) gold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 110.dp)
                                        .testTag("prophet_card_${story.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(gold.copy(alpha = if (isDark) 0.22f else 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    "$orderNum",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isDark) gold else Color(0xFF7A5A12)
                                                )
                                            }
                                            Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            story.name,
                                            fontFamily = TarteelySerifFont,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            story.summaryLine,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(sahaba, key = { it.id }) { s ->
                    TarteelyListCard(
                        title = s.title,
                        subtitle = s.tagline,
                        icon = Icons.Default.Groups,
                        accent = gold,
                        testTag = "sahabi_card_${s.id}",
                        onClick = { selectedSahabi = s }
                    )
                }
            }

            item {
                Text(
                    "المصادر: القرآن الكريم، وصحيح البخاري وصحيح مسلم، والكتب المسندة. المادة محفوظة محليًا بدون إنترنت.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}
