package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.quran.QuranRub

/**
 * فهرس الأجزاء والأحزاب وأرباعها بأرقام الصفحات، بشكل صفحة المصحف المطبوعة.
 * كل رقم صفحة بيتدوس عليه فينطّ لصفحته.
 */
@Composable
fun MushafIndexTable(
    currentPage: Int,
    onJump: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cream = Color(0xFFFBF7EC)
    val ink = Color(0xFF1F1F1F)
    val line = Color(0xFFB9A46A)
    val currentJuz = QuranRub.juzAtPage(currentPage)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(cream)
            .testTag("mushaf_index_table"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(QuranRub.juzBlocks()) { block ->
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (block.juz == currentJuz) Color(0xFF1F7A4D) else line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    // رأس الجزء
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF3EAD2))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = QuranRub.juzName(block.juz),
                            color = ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("index_juz_${block.juz}")
                        )
                        PageChip(block.startPage, ink, onJump, "index_juz_page_${block.juz}")
                    }

                    // صفوف الأحزاب
                    block.hizbs.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.width(76.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "الحزب ${QuranRub.ar(row.hizb)}",
                                    color = ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                PageChip(row.startPage, ink, onJump, "index_hizb_page_${row.hizb}")
                            }
                            row.quarters.forEach { q ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = q.label.substringBefore(" الحزب"),
                                        color = ink.copy(alpha = 0.75f),
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    PageChip(q.page, ink, onJump, "index_q_page_${q.page}")
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                                .background(line.copy(alpha = 0.35f))
                                .size(width = 0.dp, height = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PageChip(page: Int, ink: Color, onJump: (Int) -> Unit, tag: String) {
    Surface(
        color = Color(0xFF1F7A4D).copy(alpha = 0.08f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .padding(top = 2.dp)
            .clickable { onJump(page) }
            .testTag(tag)
    ) {
        Text(
            text = QuranRub.ar(page),
            color = Color(0xFF1F7A4D),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

/** الشاشة الكاملة للفهرس. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafIndexScreen(
    currentPage: Int,
    onJump: (Int) -> Unit,
    onClose: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("فهرس الأجزاء والأحزاب", fontWeight = FontWeight.Bold, fontSize = com.example.ui.screens.creamTitleSize()) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = Color(0xFF1F7A4D))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFFBF7EC))
            )
        }
    ) { pad ->
        Box(modifier = Modifier.fillMaxSize().padding(pad)) {
            MushafIndexTable(currentPage = currentPage, onJump = onJump)
        }
    }
}
