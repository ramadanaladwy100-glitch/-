package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CommunityAnswer
import com.example.data.model.CommunityQuestion
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.viewmodel.TarteeliViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
    viewModel: TarteeliViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val questions by viewModel.communityQuestions.collectAsState()
    val sortByMostActive by viewModel.communitySortByMostActive.collectAsState()
    val selectedQuestion by viewModel.selectedCommunityQuestion.collectAsState()
    val islamQaResult by viewModel.islamQaResult.collectAsState()
    val islamQaLoading by viewModel.islamQaLoading.collectAsState()
    val answers by viewModel.questionAnswers.collectAsState()

    var showAskDialog by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var newAnswerText by remember { mutableStateOf("") }

    val categories = listOf("الكل", "تفسير", "فقه وعبادات", "تدبر قرآني", "حديث شريف", "تجويد وقراءات")

    if (selectedQuestion != null) {
        // Question Detail Screen
        val q = selectedQuestion!!
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("تفاصيل السؤال والمناقشة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
                    navigationIcon = {
                        IconButton(onClick = { viewModel.selectCommunityQuestion(null) }) {
                            Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "رجوع")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
            },
            bottomBar = {
                // Reply Input Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 60.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newAnswerText,
                            onValueChange = { newAnswerText = it },
                            placeholder = { Text("اكتب إجابتك أو فائدتك مع ذكر الدليل...") },
                            modifier = Modifier.weight(1f).testTag("answer_input_field"),
                            shape = RoundedCornerShape(20.dp),
                            maxLines = 3
                        )

                        IconButton(
                            onClick = {
                                if (newAnswerText.isNotBlank()) {
                                    viewModel.postAnswer(
                                        questionId = q.id,
                                        content = newAnswerText.trim(),
                                        authorName = "مستخدم ترتيلي",
                                        authorTitle = "طالب علم"
                                    )
                                    newAnswerText = ""
                                    Toast.makeText(context, "تم نشر إجابتك المباركة 🌿", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .background(EmeraldPrimary, CircleShape)
                                .testTag("send_answer_btn")
                        ) {
                            Icon(imageVector = Icons.Default.Send, contentDescription = "إرسال", tint = Color.White)
                        }
                    }
                }
            },
            modifier = modifier.fillMaxSize().testTag("question_detail_screen")
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 10.dp, bottom = 40.dp)
            ) {
                // Question Header Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(GoldAccent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = q.authorName.take(1),
                                            fontWeight = FontWeight.Bold,
                                            color = GoldAccent
                                        )
                                    }
                                    Column {
                                        Text(text = q.authorName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(text = q.category, style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary))
                                    }
                                }

                                if (q.isSolved) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "مجاب عليها ✓",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            ),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = q.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )

                            Text(
                                text = q.content,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // Like Question Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { viewModel.toggleQuestionLike(q.id) }
                                ) {
                                    Icon(
                                        imageVector = if (q.isLikedByMe) Icons.Default.ThumbUp else Icons.Default.ThumbUpOffAlt,
                                        contentDescription = null,
                                        tint = if (q.isLikedByMe) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${q.likesCount} إعجاب وتأييد",
                                        color = if (q.isLikedByMe) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Islam Q&A card
                item {
                    IslamQaCard(
                        loading = islamQaLoading,
                        result = islamQaResult,
                        onRetry = { viewModel.retryIslamQa() }
                    )
                }

                // Answers Section
                item {
                    Text(
                        text = "الإجابات والمشاركات (${answers.size}):",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    )
                }

                if (answers.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "كن أول من يشارك بإجابة أو فائدة موثقة بالدليل",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(answers) { answer ->
                        AnswerCardItem(
                            answer = answer,
                            onLike = { viewModel.toggleAnswerLike(answer) },
                            onMarkBest = { viewModel.markBestAnswer(q.id, answer.id, answer.isBestAnswer) }
                        )
                    }
                }
            }
        }
    } else {
        // Main Questions List
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "منتدى الأسئلة والتدبر الديني",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.setCommunitySort(!sortByMostActive) },
                            modifier = Modifier.testTag("sort_community_btn")
                        ) {
                            Icon(
                                imageVector = if (sortByMostActive) Icons.Default.Whatshot else Icons.Default.AccessTime,
                                contentDescription = "ترتيب",
                                tint = if (sortByMostActive) GoldAccent else EmeraldPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showAskDialog = true },
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White,
                    modifier = Modifier
                        .padding(bottom = 70.dp)
                        .testTag("ask_question_fab")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Text("اسأل سؤالاً", fontWeight = FontWeight.Bold)
                    }
                }
            },
            modifier = modifier.fillMaxSize().testTag("community_screen")
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Category Chips Row
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { cat ->
                        val isSelected = (selectedCategoryFilter == null && cat == "الكل") || (selectedCategoryFilter == cat)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedCategoryFilter = if (cat == "الكل") null else cat
                            },
                            label = { Text(cat, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                        )
                    }
                }

                // Filtered Questions List
                val filteredList = questions.filter {
                    if (selectedCategoryFilter == null) true
                    else it.category == selectedCategoryFilter
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp)
                ) {
                    items(filteredList) { question ->
                        QuestionCardItem(
                            question = question,
                            onClick = { viewModel.selectCommunityQuestion(question) },
                            onLike = { viewModel.toggleQuestionLike(question.id) }
                        )
                    }
                }
            }
        }
    }

    // Ask Question Dialog
    if (showAskDialog) {
        var questionTitle by remember { mutableStateOf("") }
        var questionBody by remember { mutableStateOf("") }
        var selectedCat by remember { mutableStateOf(categories[1]) }
        var authorNameInput by remember { mutableStateOf("عبد الله") }

        Dialog(onDismissRequest = { showAskDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ask_question_dialog"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "طرح سؤال ديني جديد",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )

                    OutlinedTextField(
                        value = questionTitle,
                        onValueChange = { questionTitle = it },
                        label = { Text("عنوان السؤال (باختصار)") },
                        modifier = Modifier.fillMaxWidth().testTag("question_title_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = questionBody,
                        onValueChange = { questionBody = it },
                        label = { Text("تفاصيل السؤال وسياقه...") },
                        modifier = Modifier.fillMaxWidth().height(120.dp).testTag("question_body_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Category Selection
                    Text(text = "اختر القسم:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories.filter { it != "الكل" }) { c ->
                            FilterChip(
                                selected = selectedCat == c,
                                onClick = { selectedCat = c },
                                label = { Text(c, fontSize = 11.sp) }
                            )
                        }
                    }

                    // Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAskDialog = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("إلغاء")
                        }

                        Button(
                            onClick = {
                                if (questionTitle.isNotBlank() && questionBody.isNotBlank()) {
                                    viewModel.askQuestion(
                                        title = questionTitle.trim(),
                                        content = questionBody.trim(),
                                        category = selectedCat,
                                        authorName = authorNameInput
                                    )
                                    showAskDialog = false
                                    Toast.makeText(context, "تم نشر سؤالك بنجاح 🌿", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("submit_question_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("نشر السؤال")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionCardItem(
    question: CommunityQuestion,
    onClick: () -> Unit,
    onLike: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag("question_card_${question.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Category & Solved status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = question.category,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (question.isSolved) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "إجابة موثقة",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            // Title
            Text(
                text = question.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            // Preview Snippet
            Text(
                text = question.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )

            // Footer: Author & Likes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "سأل بواسطة: ${question.authorName}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onLike, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (question.isLikedByMe) Icons.Default.ThumbUp else Icons.Default.ThumbUpOffAlt,
                            contentDescription = "تأييد",
                            tint = if (question.isLikedByMe) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "${question.likesCount}",
                        style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            }
        }
    }
}

@Composable
private fun AnswerCardItem(
    answer: CommunityAnswer,
    onLike: () -> Unit,
    onMarkBest: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (answer.isBestAnswer) EmeraldPrimary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = if (answer.isBestAnswer) 1.5.dp else 1.dp,
            color = if (answer.isBestAnswer) GoldAccent else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header with Best Answer Badge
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
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = answer.authorName.take(1),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column {
                        Text(text = answer.authorName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(text = answer.authorTitle, style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                }

                if (answer.isBestAnswer) {
                    Surface(
                        color = GoldAccent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "★ الإجابة المعتمدة",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Answer Content
            Text(
                text = answer.content,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Actions (Like & Mark as Best)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onMarkBest) {
                    Text(
                        text = if (answer.isBestAnswer) "إلغاء التمييز" else "اعتماد كأفضل إجابة",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onLike, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (answer.isLikedByMe) Icons.Default.ThumbUp else Icons.Default.ThumbUpOffAlt,
                            contentDescription = "تأييد",
                            tint = if (answer.isLikedByMe) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "${answer.likesCount}",
                        style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }
            }
        }
    }
}

@Composable
private fun IslamQaCard(
    loading: Boolean,
    result: com.example.data.network.IslamQaResult?,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldPrimary.copy(alpha = 0.07f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("islamqa_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = Icons.Default.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "إجابة من الإسلام سؤال وجواب",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            when {
                loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                        Text(
                            "جاري البحث عن إجابة مطابقة...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                result is com.example.data.network.IslamQaResult.Success -> {
                    Text(
                        text = result.answer.questionTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    val full = result.answer.answerText
                    val shown = if (full.length > 1200) full.take(1200).trimEnd() + "…" else full
                    Text(
                        text = shown,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp)
                    )
                    TextButton(
                        onClick = {
                            try {
                                context.startActivity(
                                    android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse(result.answer.sourceUrl)
                                    )
                                )
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier.testTag("islamqa_source_link")
                    ) {
                        Icon(imageVector = Icons.Default.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "المصدر: الإسلام سؤال وجواب (islamqa.info)",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                result is com.example.data.network.IslamQaResult.NoMatch -> {
                    Text(
                        "لم نجد إجابة مطابقة لهذا السؤال على موقع الإسلام سؤال وجواب.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                result is com.example.data.network.IslamQaResult.NetworkError -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "تعذر الاتصال بالإنترنت لجلب الإجابة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRetry, modifier = Modifier.testTag("islamqa_retry_btn")) {
                            Text("إعادة المحاولة", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
