package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.KhatmaEntity
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.TarteeliViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    viewModel: TarteeliViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userStats by viewModel.userStats.collectAsState()
    val khatmat by viewModel.khatmat.collectAsState()

    var showCreateKhatmaDialog by remember { mutableStateOf(false) }
    var selectedKhatmaForUpdate by remember { mutableStateOf<KhatmaEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "الإحصائيات والختمات القرآنية",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateKhatmaDialog = true },
                containerColor = EmeraldPrimary,
                contentColor = Color.White,
                modifier = Modifier
                    .padding(bottom = 70.dp)
                    .testTag("add_khatma_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Text("بدء ختمة جديدة", fontWeight = FontWeight.Bold)
                }
            }
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("stats_screen")
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 120.dp)
        ) {
            // Lifetime Stats Banner
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(EmeraldDark, EmeraldPrimary, EmeraldLight)
                                )
                            )
                            .border(1.dp, GoldAccent.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "إنجازاتك المباركة",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )

                                Surface(
                                    color = GoldAccent.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "${userStats?.streakDays ?: 12} يوماً متتالياً 🔥",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = GoldAccent
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatCounterItem(
                                    label = "صفحات مقروءة",
                                    value = "${userStats?.totalPagesRead ?: 148}",
                                    modifier = Modifier.weight(1f)
                                )
                                StatCounterItem(
                                    label = "مجموع التسبيحات",
                                    value = "${userStats?.totalTasbeehCount ?: 1250}",
                                    modifier = Modifier.weight(1f)
                                )
                                StatCounterItem(
                                    label = "استماع للإذاعة",
                                    value = "${(userStats?.totalRadioListeningMinutes ?: 240) / 60} س",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Active Khatmat Section
            item {
                Text(
                    text = "متابعة الختمات القرآنية (${khatmat.size}):",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                )
            }

            items(khatmat) { khatma ->
                val progress = (khatma.currentPagesRead.toFloat() / khatma.totalPages.toFloat()).coerceIn(0f, 1f)
                val isCompleted = khatma.isCompleted || khatma.currentPagesRead >= khatma.totalPages

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { selectedKhatmaForUpdate = khatma }
                        .testTag("khatma_card_${khatma.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = khatma.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "المدة المخططة: ${khatma.targetDays} يوماً",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isCompleted) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "تمت الختمة بنجاح 🌿",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }

                        if (!isCompleted) {
                            val plan = com.example.data.more.KhatmaPlan.compute(khatma)
                            val df = java.text.SimpleDateFormat("d/M/yyyy", java.util.Locale.US).format(java.util.Date(plan.finishDateMillis))
                            Surface(color = GoldAccent.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().testTag("khatma_plan_${khatma.id}")) {
                                Column(Modifier.padding(10.dp)) {
                                    Text("ورد اليوم: ${plan.pagesToday} صفحة", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(
                                        "باقي ${plan.remaining} صفحة في ${plan.daysLeft} يوم • تنتهي $df" +
                                            (if (plan.diffPages > 0) " • متقدم ${plan.diffPages} صفحة 👏" else if (plan.diffPages < 0) " • متأخر ${-plan.diffPages} صفحة" else " • في الميعاد"),
                                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        // Progress Bar
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = EmeraldPrimary.copy(alpha = 0.15f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "أنجزت ${khatma.currentPagesRead} من أصل ٦٠٤ صفحة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = { selectedKhatmaForUpdate = khatma },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                colors = ButtonDefaults.outlinedButtonColors()
                            ) {
                                Text("تحديث الإنجاز", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    // Create Khatma Dialog
    if (showCreateKhatmaDialog) {
        var khatmaTitle by remember { mutableStateOf("") }
        var selectedDays by remember { mutableStateOf(30) }

        Dialog(onDismissRequest = { showCreateKhatmaDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_khatma_dialog"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "بدء ختمة قرآنية مباركة",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )

                    OutlinedTextField(
                        value = khatmaTitle,
                        onValueChange = { khatmaTitle = it },
                        label = { Text("اسم أو نية الختمة (مثلاً: ختمة رمضان)") },
                        modifier = Modifier.fillMaxWidth().testTag("khatma_title_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Text(text = "المدة المستهدفة للختمة:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 30, 60).forEach { days ->
                            FilterChip(
                                selected = selectedDays == days,
                                onClick = { selectedDays = days },
                                label = { Text("$days يوماً") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCreateKhatmaDialog = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("إلغاء")
                        }

                        Button(
                            onClick = {
                                val title = if (khatmaTitle.isNotBlank()) khatmaTitle.trim() else "ختمة شهر مباركة"
                                viewModel.createKhatma(title, selectedDays)
                                showCreateKhatmaDialog = false
                                Toast.makeText(context, "تم إنشاء الختمة بنجاح، تقبل الله 🌿", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f).testTag("confirm_create_khatma_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("بدء الختمة")
                        }
                    }
                }
            }
        }
    }

    // Update Khatma Pages Dialog
    if (selectedKhatmaForUpdate != null) {
        val khatma = selectedKhatmaForUpdate!!
        var pagesReadInput by remember { mutableStateOf("${khatma.currentPagesRead}") }

        Dialog(onDismissRequest = { selectedKhatmaForUpdate = null }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("update_khatma_dialog"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "تحديث إنجاز ${khatma.title}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )

                    OutlinedTextField(
                        value = pagesReadInput,
                        onValueChange = { pagesReadInput = it },
                        label = { Text("عدد الصفحات المقروءة حتى الآن (من ٦٠٤)") },
                        modifier = Modifier.fillMaxWidth().testTag("pages_read_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { selectedKhatmaForUpdate = null },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("إلغاء")
                        }

                        Button(
                            onClick = {
                                val pages = pagesReadInput.toIntOrNull() ?: khatma.currentPagesRead
                                viewModel.updateKhatmaPages(khatma, pages.coerceIn(0, 604))
                                selectedKhatmaForUpdate = null
                                Toast.makeText(context, "تم تحديث الإنجاز بنجاح 🌿", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f).testTag("save_khatma_update_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("حفظ التحديث")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCounterItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = GoldAccent.copy(alpha = 0.9f),
                fontSize = 11.sp
            )
        )
    }
}
