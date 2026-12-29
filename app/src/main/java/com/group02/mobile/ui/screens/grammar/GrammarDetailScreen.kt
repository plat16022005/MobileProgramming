package com.group02.mobile.ui.screens.grammar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.content.CurriculumExercise
import com.group02.mobile.data.model.content.SentenceItem
import com.group02.mobile.data.model.content.WordSummary
import com.group02.mobile.data.model.grammar.Grammar
import com.group02.mobile.data.model.grammar.GrammarExample
import com.group02.mobile.data.repository.ExerciseSampler
import com.group02.mobile.ui.components.CurriculumExerciseDialog
import com.group02.mobile.ui.components.JlptBadge
import com.group02.mobile.ui.components.SentenceWithVocabCard
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.TtsManager

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GrammarDetailScreen(
    grammar: Grammar,
    relatedGrammar: List<Grammar> = emptyList(),
    relatedWords: List<WordSummary> = emptyList(),
    corpusSentences: List<SentenceItem> = emptyList(),
    exercises: List<CurriculumExercise> = emptyList(),
    onExerciseCompleted: (score: Int, total: Int) -> Unit = { _, _ -> },
    onNavigateBack: () -> Unit,
    onNavigateToGrammar: (Grammar) -> Unit = {},
    onNavigateToWord: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var showExerciseDialog by remember(grammar.id) { mutableStateOf(false) }
    var activeSession by remember(grammar.id) { mutableStateOf<List<CurriculumExercise>>(emptyList()) }
    var bestScore by remember(grammar.id) { mutableStateOf<Int?>(null) }
    val sessionSize = minOf(ExerciseSampler.GRAMMAR_POINT_SESSION_SIZE, exercises.size)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Chi tiết ngữ pháp",
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = InkDark)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header card with badges
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = InkDark),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val lvl = grammar.level.ifBlank { grammar.pTag }
                            if (lvl.isNotBlank()) JlptBadge(lvl)
                            val form = grammar.formality.ifBlank { grammar.sTag }
                            if (form.isNotBlank()) {
                                val formLabel = when (form.lowercase()) {
                                    "formal" -> "Trang trọng / Lịch sự"
                                    "polite" -> "Lịch sự"
                                    "casual", "informal" -> "Thân mật / Đời thường"
                                    "neutral" -> "Trung tính"
                                    "written" -> "Văn viết"
                                    else -> form
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = InkLight
                                ) {
                                    Text(
                                        text = formLabel,
                                        color = GoldAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = grammar.title,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = SakuraPink,
                            fontFamily = NotoSansJP
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = grammar.shortExplanation,
                            fontSize = 16.sp,
                            color = TextPrimary,
                            lineHeight = 22.sp
                        )
                    }
                }

                // Dedicated exercise pack card
                if (exercises.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = InkDark),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    Icon(
                                        imageVector = Icons.Default.Quiz,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Bộ bài tập riêng",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldAccent,
                                        fontFamily = NotoSansJP
                                    )
                                }
                                bestScore?.let { scoreVal ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SuccessGreen.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = "Cao nhất: $scoreVal/$sessionSize",
                                            color = SuccessGreen,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Ghép câu · Dấu ★ · Nối cặp · Phát âm · Đúng/Sai · Điền câu · Nghe hiểu",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                            Button(
                                onClick = {
                                    activeSession = ExerciseSampler.sampleDiverse(exercises, sessionSize)
                                    showExerciseDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldAccent,
                                    contentColor = InkDark
                                )
                            ) {
                                Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (bestScore != null) "Luyện tập lại ngay" else "Làm bài tập ngay",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }

                // Explanation
                if (grammar.longExplanation.isNotBlank()) {
                    Column {
                        SectionTitle("Giải thích chi tiết")
                        Text(
                            text = grammar.longExplanation,
                            fontSize = 15.sp,
                            color = TextSecondary,
                            lineHeight = 22.sp
                        )
                    }
                }

                // Formation & notes
                if (grammar.formation.isNotBlank() || grammar.formationNotes.isNotBlank()) {
                    Column {
                        SectionTitle("Cấu trúc & lưu ý")
                        Surface(
                            color = InkDark,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (grammar.formation.isNotBlank()) {
                                    Text(
                                        text = grammar.formation,
                                        fontSize = 16.sp,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP
                                    )
                                }
                                if (grammar.formationNotes.isNotBlank()) {
                                    Text(
                                        text = grammar.formationNotes,
                                        fontSize = 14.sp,
                                        color = TextSecondary,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Related grammar chips
                if (relatedGrammar.isNotEmpty()) {
                    Column {
                        SectionTitle("Ngữ pháp liên quan")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            relatedGrammar.forEach { rel ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = InkDark,
                                    border = BorderStroke(1.dp, SakuraPink.copy(alpha = 0.5f)),
                                    modifier = Modifier.clickable { onNavigateToGrammar(rel) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (rel.level.isNotBlank()) JlptBadge(rel.level)
                                        Text(
                                            text = rel.title,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontFamily = NotoSansJP
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Related words (from grammar_words)
                if (relatedWords.isNotEmpty()) {
                    Column {
                        SectionTitle("Từ vựng hay đi kèm (${relatedWords.size})")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            relatedWords.forEach { ws ->
                                val shortMeaning = ws.meaningsVi.substringBefore(";").trim()
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = InkDark,
                                    border = BorderStroke(1.dp, CardBorder),
                                    modifier = Modifier.clickable {
                                        if (ws.id.isNotBlank()) onNavigateToWord(ws.id)
                                    }
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = ws.displayText,
                                                color = GoldAccent,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NotoSansJP
                                            )
                                            ws.jlpt?.let { JlptBadge(it) }
                                        }
                                        if (shortMeaning.isNotBlank()) {
                                            Text(
                                                text = shortMeaning,
                                                color = TextSecondary,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = 150.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Examples
                if (grammar.examples.isNotEmpty()) {
                    Column {
                        SectionTitle("Ví dụ (${grammar.examples.size})")
                        grammar.examples.forEach { example ->
                            ExampleItem(example)
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }

                // Extended corpus sentences (from grammar_sentences)
                if (corpusSentences.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitle("Câu ví dụ mở rộng (${corpusSentences.size})")
                        corpusSentences.forEach { s ->
                            SentenceWithVocabCard(
                                sentence = s,
                                onSpeak = { TtsManager.speak(context, s.japanese, "") },
                                onWordClick = onNavigateToWord,
                                containerColor = InkDark
                            )
                        }
                    }
                }
            }

            if (exercises.isNotEmpty()) {
                Surface(color = InkDark, tonalElevation = 8.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = {
                                activeSession = ExerciseSampler.sampleDiverse(exercises, sessionSize)
                                showExerciseDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SakuraPink,
                                contentColor = InkDark
                            )
                        ) {
                            Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Làm bài tập ngữ pháp",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showExerciseDialog && activeSession.isNotEmpty()) {
        CurriculumExerciseDialog(
            title = grammar.title,
            exercises = activeSession,
            onDismiss = { showExerciseDialog = false },
            onRetryNewSet = {
                ExerciseSampler.sampleDiverse(exercises, sessionSize)
            },
            onComplete = { score, total ->
                bestScore = maxOf(bestScore ?: 0, score)
                onExerciseCompleted(score, total)
            }
        )
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        color = SakuraPink,
        fontFamily = NotoSansJP,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
fun ExampleItem(example: GrammarExample) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = InkDark),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = example.jp,
                    fontSize = 17.sp,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    fontFamily = NotoSansJP,
                    lineHeight = 24.sp
                )
                IconButton(onClick = { TtsManager.speak(context, example.jp, example.romaji) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Nghe",
                        tint = SakuraPink
                    )
                }
            }
            if (example.romaji.isNotBlank()) {
                Text(
                    text = example.romaji,
                    fontSize = 13.sp,
                    color = TextHint,
                    fontStyle = FontStyle.Italic
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = example.en,
                fontSize = 15.sp,
                color = TextSecondary,
                lineHeight = 21.sp
            )
        }
    }
}
