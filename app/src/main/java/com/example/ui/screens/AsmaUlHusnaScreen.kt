package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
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
import com.example.ui.components.SectionEmptyState
import com.example.ui.components.SectionIdentityHero
import com.example.ui.components.SectionMetaBadge
import com.example.ui.theme.GoldAccent
import org.json.JSONArray

/** اسم من أسماء الله الحسنى مع معناه. */
data class AsmaName(val id: Int, val name: String, val meaning: String, val root: String)

/** قائمة الأسماء الـ٩٩ ومعانيها، محمّلة من assets (بدون إنترنت). */
object AsmaNamesData {
    const val ATTRIBUTION =
        "المعاني: منصة حُسنى (husna.islamtab.com) بترخيص CC BY 4.0، ومصادرها: شرح الأسماء الحسنى للسعدي، وتفسير الطبري وابن كثير والسعدي."

    private var cache: List<AsmaName>? = null

    fun load(context: Context): List<AsmaName> {
        cache?.let { return it }
        val list = ArrayList<AsmaName>(100)
        try {
            val raw = context.assets.open("asma_names.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    AsmaName(
                        id = o.optInt("id", i + 1),
                        name = o.optString("name", ""),
                        meaning = o.optString("meaning", ""),
                        root = o.optString("root", "")
                    )
                )
            }
        } catch (_: Exception) {
        }
        cache = list
        return list
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsmaUlHusnaScreen(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val allNames = remember { AsmaNamesData.load(ctx) }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<AsmaName?>(null) }

    val filtered = remember(allNames, query) {
        val q = query.trim()
        if (q.isEmpty()) allNames
        else allNames.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.meaning.contains(q, ignoreCase = true) ||
                it.root.contains(q, ignoreCase = true)
        }
    }

    val muslimuna = isMuslimunaTheme()
    Scaffold(
        containerColor = if (muslimuna) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            if (muslimuna) {
                MuslimunaInternalTopBar(
                    title = "أسماء الله الحسنى",
                    subtitle = "٩٩ اسمًا بمعانيها وتأملاتها الإيمانية",
                    onBack = onClose,
                    includeStatusBars = true
                )
            } else {
                TopAppBar(
                    title = { Text("أسماء الله الحسنى", fontWeight = FontWeight.ExtraBold, fontSize = creamTitleSize()) },
                    navigationIcon = {
                        IconButton(onClick = onClose, modifier = Modifier.testTag("asma_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
            }
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("asma_grid"),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Contemplative Gallery Hero Header
            item(span = { GridItemSpan(2) }) {
                SectionIdentityHero(
                    title = "ولله الأسماء الحسنى",
                    subtitle = "تأمّل معاني الأسماء التسعة والتسعين وجذورها اللغوية دون إنترنت",
                    icon = Icons.Default.AutoAwesome,
                    gradientStart = Color(0xFF0E3E36),
                    gradientEnd = Color(0xFF28200D),
                    accent = Color(0xFFF0C85C),
                    badge = "${allNames.size} اسمًا"
                )
            }

            // Instant Search Field
            item(span = { GridItemSpan(2) }) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث بالاسم أو المعنى أو الجذر...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "مسح")
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("asma_search_input")
                )
            }

            if (filtered.isEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    SectionEmptyState(
                        icon = Icons.Default.Search,
                        title = "لا توجد أسماء مطابقة",
                        subtitle = "جرّب البحث بكلمة أخرى من الاسم أو المعنى."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.30f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { selected = item }
                            .testTag("asma_card_${item.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Subtle gold numbered medallion
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(GoldAccent.copy(alpha = 0.14f))
                                    .border(0.6.dp, GoldAccent.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${item.id}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Text(
                                item.name,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                            Text(
                                item.meaning,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item(span = { GridItemSpan(2) }) {
                Text(
                    AsmaNamesData.ATTRIBUTION,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }
        }
    }

    // Contemplative Detail Bottom Sheet with Prev/Next navigation, Copy & Share
    val current = selected
    if (current != null) {
        val currentIndex = allNames.indexOfFirst { it.id == current.id }
        ModalBottomSheet(
            onDismissRequest = { selected = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionMetaBadge(text = "الاسم رقم ${current.id}", accent = MaterialTheme.colorScheme.secondary)
                    IconButton(onClick = { selected = null }, modifier = Modifier.testTag("asma_dialog_close")) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                        .border(1.dp, GoldAccent.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(vertical = 20.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = current.name,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        if (current.root.isNotBlank()) {
                            SectionMetaBadge(text = "الجذر اللغوي: ${current.root}", accent = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                Text(
                    text = current.meaning,
                    fontSize = 15.sp,
                    lineHeight = 25.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Copy & Share Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cb = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("اسم من أسماء الله", "${current.name}\n${current.meaning}\n- ترتيلي"))
                            Toast.makeText(ctx, "تم نسخ المعنى", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("نسخ")
                    }
                    Button(
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "من أسماء الله الحسنى: ${current.name}\n\n${current.meaning}\n\nتطبيق ترتيلي")
                            }
                            ctx.startActivity(Intent.createChooser(send, "مشاركة"))
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مشاركة")
                    }
                }

                // Prev / Next browsing
                if (currentIndex >= 0 && allNames.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = {
                                val prev = if (currentIndex > 0) currentIndex - 1 else allNames.lastIndex
                                selected = allNames[prev]
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("السابق")
                        }
                        TextButton(
                            onClick = {
                                val next = (currentIndex + 1) % allNames.size
                                selected = allNames[next]
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("التالي")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Text(
                    AsmaNamesData.ATTRIBUTION,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
