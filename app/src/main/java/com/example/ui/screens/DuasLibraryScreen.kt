package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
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
import com.example.data.dua.DuaDataProvider
import com.example.data.dua.DuaEntry
import com.example.ui.theme.Brand

private const val DUA_PREFS = "tarteeli_dua_favs"
private val Gold: Color get() = com.example.ui.theme.GoldAccent

/** مكتبة الأدعية: بحث + تصنيفات + مفضلة + نسخ، وكل دعاء بمصدره. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuasLibraryScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    var favs by remember { mutableStateOf(loadFavs(ctx)) }
    var favsOnly by remember { mutableStateOf(false) }

    val items = remember(query, category, favs, favsOnly) {
        var list = DuaDataProvider.search(query)
        if (category != null) list = list.filter { it.category == category }
        if (favsOnly) list = list.filter { favs.contains(it.id) }
        list
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val cream = com.example.ui.theme.LocalAppTheme.current.id == com.example.ui.theme.THEME_CREAM
                    Text("الدعاء", fontWeight = FontWeight.Bold, fontSize = if (cream) 22.sp else 18.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") }
                },
                actions = {
                    IconButton(onClick = { favsOnly = !favsOnly }, modifier = Modifier.testTag("duas_favs_toggle")) {
                        Icon(
                            imageVector = if (favsOnly) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "المفضلة",
                            tint = if (favsOnly) Gold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = modifier.testTag("duas_screen")
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ابحث في الأدعية...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp).testTag("duas_search")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = category == null,
                    onClick = { category = null },
                    label = { Text("الكل") },
                    modifier = Modifier.testTag("duas_cat_all")
                )
                DuaDataProvider.categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = if (category == cat) null else cat },
                        label = { Text(cat) },
                        modifier = Modifier.testTag("duas_cat_${DuaDataProvider.categories.indexOf(cat)}")
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (items.isEmpty()) {
                    item {
                        Text(
                            "مفيش دعاء مطابق. جرّب كلمة تانية.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                items(items, key = { it.id }) { dua ->
                    DuaCard(
                        dua = dua,
                        isFav = favs.contains(dua.id),
                        onCopy = {
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("دعاء", "${dua.text}\n(${dua.source})"))
                            Toast.makeText(ctx, "اتنسخ الدعاء", Toast.LENGTH_SHORT).show()
                        },
                        onFav = { favs = toggleFav(ctx, dua.id, favs) }
                    )
                }
                item {
                    Text(
                        "المصادر: القرآن الكريم، صحيح البخاري، صحيح مسلم، السنن، ومسند أحمد. النصوص منقولة بألفاظها، والمصدر مكتوب تحت كل دعاء.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DuaCard(dua: DuaEntry, isFav: Boolean, onCopy: () -> Unit, onFav: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("dua_card_${dua.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .background(Gold.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(dua.category, fontSize = 11.sp, color = Gold, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onFav, modifier = Modifier.size(34.dp).testTag("dua_fav_${dua.id}")) {
                    Icon(
                        imageVector = if (isFav) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "مفضلة",
                        tint = if (isFav) Gold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onCopy, modifier = Modifier.size(34.dp).testTag("dua_copy_${dua.id}")) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = "نسخ",
                        tint = Brand.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(dua.text, fontSize = 16.sp, lineHeight = 30.sp)
            Spacer(Modifier.height(8.dp))
            Text("المصدر: ${dua.source}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun loadFavs(ctx: Context): Set<String> {
    val prefs = ctx.getSharedPreferences(DUA_PREFS, Context.MODE_PRIVATE)
    return prefs.getStringSet("ids", emptySet())?.toSet() ?: emptySet()
}

private fun toggleFav(ctx: Context, id: String, current: Set<String>): Set<String> {
    val prefs = ctx.getSharedPreferences(DUA_PREFS, Context.MODE_PRIVATE)
    val next = if (current.contains(id)) current - id else current + id
    prefs.edit().putStringSet("ids", next).apply()
    return next
}
