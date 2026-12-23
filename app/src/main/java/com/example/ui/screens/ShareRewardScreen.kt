package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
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
import com.example.data.reward.RewardShareData
import com.example.ui.theme.Brand

private const val REWARD_PREFS = "tarteeli_reward_share"
private val Gold: Color get() = com.example.ui.theme.GoldAccent

/** مشاركة الأجر: نصوص قصيرة بمصادرها، مشاركة بضغطة، وعدّاد مشاركاتك. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareRewardScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences(REWARD_PREFS, Context.MODE_PRIVATE) }
    var count by remember { mutableIntStateOf(prefs.getInt("count", 0)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("مشاركة الأجر", fontWeight = FontWeight.Bold, fontSize = com.example.ui.screens.creamTitleSize()) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "رجوع") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        modifier = modifier.testTag("share_reward_screen")
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = Gold.copy(alpha = 0.10f), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text("شاركت الأجر ${count} مرة", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Gold, modifier = Modifier.testTag("reward_count"))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "كل نص تشاركه فيه تذكيرًا للناس، وأجرك عند الله. العدّاد على تليفونك بس.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(RewardShareData.items, key = { it.id }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("reward_card_${item.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.background(Gold.copy(alpha = 0.15f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp)
                            ) { Text(item.title, fontSize = 11.sp, color = Gold, fontWeight = FontWeight.Bold) }
                            Spacer(Modifier.weight(1f))
                            FilledTonalButton(
                                onClick = {
                                    val body = "${item.text}\n\n(${item.source})\n— من تطبيق ترتيلي"
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, body)
                                    }
                                    ctx.startActivity(Intent.createChooser(send, "شارك الأجر"))
                                    count += 1
                                    prefs.edit().putInt("count", count).apply()
                                },
                                modifier = Modifier.testTag("reward_share_${item.id}")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("شارك", fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(item.text, fontSize = 15.sp, lineHeight = 28.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("المصدر: ${item.source}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                Text(
                    "النصوص كلها من القرآن والصحيحين والسنن بألفاظها ومصادرها، ومفيش أي نص بغير مصدر.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
