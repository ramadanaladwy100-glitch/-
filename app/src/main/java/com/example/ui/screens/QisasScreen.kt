package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.qisas.ProphetStories
import com.example.data.qisas.ProphetStory
import com.example.data.qisas.Qissa
import com.example.data.qisas.QissaGroup
import com.example.data.qisas.QisasDataProvider
import com.example.ui.theme.Brand
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Gold: Color get() = com.example.ui.theme.GoldAccent

/**
 * «قصص الأنبياء والصحابة»:
 * — الأنبياء: الـ٢٥ قصة المعتمدة بفصولها وآياتها وأحاديثها ودروسها (القارئ المشترك).
 * — الصحابة: نفس القصص المختصرة اللي كانت موجودة، من غير أي تغيير.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QisasScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    var tab by remember { mutableStateOf(QissaGroup.ANBIYA) }
    var prophet by remember { mutableStateOf<ProphetStory?>(null) }
    var sahabi by remember { mutableStateOf<Qissa?>(null) }
    val ctx = LocalContext.current.applicationContext
    var prophets by remember { mutableStateOf<List<ProphetStory>>(emptyList()) }

    LaunchedEffect(Unit) {
        prophets = withContext(Dispatchers.IO) { ProphetStories.all(ctx) }
    }

    prophet?.let { p ->
        androidx.activity.compose.BackHandler { prophet = null }
        ProphetStoryReader(story = p, onBack = { prophet = null })
        return
    }
    sahabi?.let { s ->
        androidx.activity.compose.BackHandler { sahabi = null }
        QissaDetailScreen(qissa = s, onBack = { sahabi = null })
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val cream = com.example.ui.theme.LocalAppTheme.current.id == com.example.ui.theme.THEME_CREAM
                    Text("قصص الأنبياء والصحابة", fontWeight = FontWeight.Bold, fontSize = if (cream) 22.sp else 18.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = Modifier.testTag("qisas_screen")
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = tab == QissaGroup.ANBIYA,
                    onClick = { tab = QissaGroup.ANBIYA },
                    label = { Text("الأنبياء (${prophets.size})") },
                    modifier = Modifier.testTag("qisas_filter_anbiya")
                )
                FilterChip(
                    selected = tab == QissaGroup.SAHABA,
                    onClick = { tab = QissaGroup.SAHABA },
                    label = { Text("الصحابة") },
                    modifier = Modifier.testTag("qisas_filter_sahaba")
                )
            }
            if (tab == QissaGroup.ANBIYA) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("qisas_prophet_list"),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        SectionHeaderBanner(
                            title = "قصص الأنبياء",
                            subtitle = "٢٥ نبيًا بالترتيب الزمني — آياتها وأحاديثها ودروسها",
                            image = R.drawable.header_prophets,
                            testTag = "qisas_header"
                        )
                    }
                    items(prophets, key = { it.id }) { s ->
                        ProphetCard(story = s, onClick = { prophet = s })
                    }
                    item {
                        Text(
                            "المصادر: القرآن الكريم، وصحيح البخاري ومسلم، والكتب المسندة. المادة محفوظة جوه التطبيق.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                .testTag("qisas_prophet_sources")
                        )
                    }
                }
            } else {
                var sahabaQuery by remember { mutableStateOf("") }
                val sahabaFiltered = remember(sahabaQuery) {
                    val q = sahabaQuery.trim()
                    QisasDataProvider.byGroup(QissaGroup.SAHABA).filter {
                        q.isEmpty() || it.title.contains(q) || it.tagline.contains(q)
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("qisas_sahaba_list"),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = sahabaQuery,
                            onValueChange = { sahabaQuery = it },
                            singleLine = true,
                            placeholder = { Text("ابحث في قصص الصحابة...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (sahabaQuery.isNotEmpty()) {
                                    IconButton(onClick = { sahabaQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "مسح")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(sahabaFiltered, key = { it.id }) { q ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { sahabi = q }.testTag("qissa_card_${q.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp)
                                        .background(Brand.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = Brand.primary)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(q.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        q.tagline,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    Icons.Default.ChevronLeft,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            "المصادر: القرآن الكريم، وصحيح البخاري ومسلم، وسير أعلام النبلاء للذهبي (كتب تراثية ملك عام). الصياغة بصياغة التطبيق.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp).testTag("qisas_sources_note")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QissaDetailScreen(qissa: Qissa, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        qissa.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = com.example.ui.screens.creamTitleSize(16.sp)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = Modifier.testTag("qissa_detail")
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (qissa.group == QissaGroup.ANBIYA) Icons.Default.AutoStories else Icons.Default.Person,
                    contentDescription = null,
                    tint = Gold
                )
                Spacer(Modifier.width(8.dp))
                Text(qissa.group.title, fontSize = 12.sp, color = Gold, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Text(qissa.title, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(qissa.tagline, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            com.example.ui.components.ReadingSizeBar(label = "حجم الخط")
            Spacer(Modifier.height(12.dp))
            qissa.body.forEach { para ->
                Text(
                    para,
                    fontSize = com.example.ui.components.rsp(15f),
                    lineHeight = com.example.ui.components.rsp(26f)
                )
                Spacer(Modifier.height(12.dp))
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Gold.copy(alpha = 0.10f),
                modifier = Modifier.fillMaxWidth().testTag("qissa_source")
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("المصدر", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Gold)
                    Spacer(Modifier.height(4.dp))
                    Text(qissa.source, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
