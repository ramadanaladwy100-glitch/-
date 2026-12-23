package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ReadingSizeBar
import com.example.ui.components.rsp
import com.example.ui.theme.TughraDivider
import com.example.ui.theme.arabesqueCorners

private data class SheikhLinks(val name: String, val about: String, val links: List<Pair<String, String>>)

private val SHEIKHS = listOf(
    SheikhLinks(
        "الشيخ سمير مصطفى", "دروس وخطب ومحاضرات",
        listOf(
            "الموقع الرسمي" to "https://samirmoustafa.com/",
            "قناة يوتيوب" to "https://www.youtube.com/@samirmoustafa",
            "تيليجرام" to "https://t.me/sh_samirmostafa"
        )
    ),
    SheikhLinks(
        "الشيخ أمجد سمير", "مكتبة محاضرات وخطب",
        listOf(
            "الموقع الرسمي" to "https://www.amgadsamir.com/",
            "تيليجرام" to "https://t.me/amgadsamir"
        )
    ),
    SheikhLinks(
        "الشيخ محمد الغليظ", "كلمات ودروس",
        listOf("قناة يوتيوب" to "https://www.youtube.com/@mohelghaleez")
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LecturesScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("محاضرات وخطب", fontWeight = FontWeight.Bold, fontSize = com.example.ui.screens.creamTitleSize()) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )
        LazyColumn(
            modifier = Modifier.testTag("lectures_screen"),
            contentPadding = PaddingValues(6.dp, 4.dp, 6.dp, 90.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    "الصوتيات دي ملك أصحابها، وبتفتح من المصدر الرسمي لكل شيخ. ترتيلي مبيحمّلش ولا بيعيد نشر أي محاضرة.",
                    fontSize = rsp(13f), lineHeight = rsp(20f), color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ReadingSizeBar()
                TughraDivider()
            }
            SHEIKHS.forEach { s ->
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(2.dp),
                        modifier = Modifier.fillMaxWidth().arabesqueCorners()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(s.name, fontWeight = FontWeight.Bold, fontSize = rsp(19f), color = MaterialTheme.colorScheme.primary)
                            Text(s.about, fontSize = rsp(13f), lineHeight = rsp(20f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            s.links.forEach { (label, url) ->
                                Button(
                                    onClick = {
                                        try {
                                            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                        } catch (_: Exception) {}
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("lecture_link"),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text(label) }
                            }
                        }
                    }
                }
            }
        }
    }
}
