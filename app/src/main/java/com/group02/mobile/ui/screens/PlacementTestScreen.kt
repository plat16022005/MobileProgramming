package com.group02.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.group02.mobile.data.model.content.PlacementResult
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.PlacementTestViewModel

private fun bandDisplayLabel(band: String): String = when (band.uppercase()) {
    "KANA" -> "Bảng chữ cái"
    else -> band.uppercase()
}

private fun skillDisplayLabel(skill: String): String = when (skill.lowercase()) {
    "kana" -> "Chữ cái"
    "word" -> "Từ vựng"
    "kanji" -> "Kanji"
    "conjugation" -> "Chia thể"
    "grammar" -> "Ngữ pháp"
    else -> skill
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacementTestScreen(
    isRetake: Boolean,
    isSaving: Boolean,
    saveError: String?,
    onConfirmLevel: (String) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: PlacementTestViewModel = viewModel()
) {
    val context = LocalContext.current
    val questions by viewModel.questions.collectAsState()
    val currentIndex by viewModel.currentIndex.collectAsState()
    val selectedOption by viewModel.selectedOption.collectAsState()
    val hasAnswered by viewModel.hasAnsweredCurrent.collectAsState()
    val skippedCurrent by viewModel.skippedCurrent.collectAsState()
    val isStarted by viewModel.isStarted.collectAsState()
    val isFinished by viewModel.isFinished.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val result by viewModel.result.collectAsState()

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
        viewModel.loadNewExam()
    }

    Scaffold(
        topBar = {
            NihonStyleTopBar(
                title = "Kiểm tra trình độ",
                jpCaption = "試験",
                onNavigateBack = if (isRetake) onNavigateBack else null
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = GoldAccent)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Đang chuẩn bị đề kiểm tra...",
                                color = TextSecondary,
                                fontSize = 14.sp,
                                fontFamily = NotoSansJP
                            )
                        }
                    }
                }

                isFinished && result != null -> {
                    PlacementResultView(
                        result = result!!,
                        isRetake = isRetake,
                        isSaving = isSaving,
                        saveError = saveError,
                        onConfirm = { chosenLevel -> onConfirmLevel(chosenLevel) },
                        onRetake = {
                            viewModel.loadNewExam()
                            viewModel.startExam()
                        }
                    )
                }

                !isStarted -> {
                    PlacementIntroView(
                        questionCount = questions.size.takeIf { it > 0 } ?: 40,
                        isRetake = isRetake,
                        onStart = { viewModel.startExam() },
                        onSkipBeginner = { viewModel.skipToBeginnerN5() }
                    )
                }

                questions.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Chưa thể tạo đề kiểm tra lúc này.", color = TextSecondary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.loadNewExam() },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent)
                            ) {
                                Text("Thử lại", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                else -> {
                    val q = questions[currentIndex]
                    Column(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            color = InkDarkSolid.copy(alpha = 0.92f),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                LinearProgressIndicator(
                                    progress = { ((currentIndex + if (hasAnswered) 1 else 0).toFloat() / questions.size.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = GoldAccent,
                                    trackColor = InkLight,
                                    gapSize = 0.dp,
                                    drawStopIndicator = {}
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Câu ${currentIndex + 1} / ${questions.size}",
                                        color = TextSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        JlptBadge(bandDisplayLabel(q.band))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = SakuraPink.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = skillDisplayLabel(q.skill),
                                                color = SakuraPink,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = InkDark),
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = q.prompt,
                                        fontSize = if (q.prompt.length <= 5) 42.sp else if (q.prompt.length <= 14) 26.sp else 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        fontFamily = NotoSansJP,
                                        textAlign = TextAlign.Center,
                                        lineHeight = if (q.prompt.length <= 5) 48.sp else 26.sp
                                    )
                                    if (q.subPrompt.isNotBlank()) {
                                        Text(
                                            text = q.subPrompt,
                                            color = GoldAccent,
                                            fontSize = 13.sp,
                                            fontFamily = NotoSansJP,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    if (q.contextJp.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = InkMedium,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = q.contextJp,
                                                    color = TextPrimary,
                                                    fontSize = 16.sp,
                                                    fontFamily = NotoSansJP,
                                                    lineHeight = 23.sp
                                                )
                                                if (q.contextVi.isNotBlank()) {
                                                    Text(
                                                        text = q.contextVi,
                                                        color = TextSecondary,
                                                        fontSize = 13.sp,
                                                        lineHeight = 19.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (q.speakText.isNotBlank() && hasAnswered) {
                                        TextButton(onClick = { TtsManager.speak(context, q.speakText, "", 1.0f) }) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Nghe",
                                                tint = SakuraPink,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Nghe phát âm", color = SakuraPink, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }

                            q.options.forEach { opt ->
                                val isPicked = selectedOption == opt
                                val isCorrect = opt == q.correctAnswer
                                val bg = when {
                                    !hasAnswered -> InkDark
                                    isCorrect -> SuccessGreen.copy(alpha = 0.25f)
                                    isPicked -> ErrorRed.copy(alpha = 0.25f)
                                    else -> InkDark
                                }
                                val border = when {
                                    !hasAnswered -> CardBorder
                                    isCorrect -> SuccessGreen
                                    isPicked -> ErrorRed
                                    else -> CardBorder
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = bg,
                                    border = BorderStroke(1.2.dp, border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !hasAnswered) {
                                            viewModel.submitAnswer(opt)
                                        }
                                ) {
                                    Text(
                                        text = opt,
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontFamily = NotoSansJP,
                                        lineHeight = 21.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                                    )
                                }
                            }

                            if (!hasAnswered) {
                                TextButton(
                                    onClick = { viewModel.submitAnswer(null) },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HelpOutline,
                                        contentDescription = null,
                                        tint = TextHint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Tôi chưa biết câu này", color = TextSecondary, fontSize = 13.sp)
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selectedOption == q.correctAnswer) {
                                        SuccessGreen.copy(alpha = 0.14f)
                                    } else if (skippedCurrent) {
                                        GoldAccent.copy(alpha = 0.12f)
                                    } else {
                                        ErrorRed.copy(alpha = 0.14f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            selectedOption == q.correctAnswer -> SuccessGreen.copy(alpha = 0.5f)
                                            skippedCurrent -> GoldAccent.copy(alpha = 0.5f)
                                            else -> ErrorRed.copy(alpha = 0.5f)
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = when {
                                                selectedOption == q.correctAnswer -> "Chính xác!"
                                                skippedCurrent -> "Đáp án đúng: ${q.correctAnswer}"
                                                else -> "Chưa đúng · Đáp án: ${q.correctAnswer}"
                                            },
                                            color = when {
                                                selectedOption == q.correctAnswer -> SuccessGreen
                                                skippedCurrent -> GoldAccent
                                                else -> ErrorRed
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (q.explanation.isNotBlank()) {
                                            Text(
                                                text = q.explanation,
                                                color = TextSecondary,
                                                fontSize = 12.sp,
                                                lineHeight = 18.sp,
                                                fontFamily = NotoSansJP
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (hasAnswered) {
                            Surface(color = InkDark, tonalElevation = 8.dp) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.nextQuestion() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GoldAccent,
                                            contentColor = OnAccent
                                        )
                                    ) {
                                        Text(
                                            text = if (currentIndex == questions.lastIndex) "Xem kết quả xếp lớp" else "Câu tiếp theo",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlacementIntroView(
    questionCount: Int,
    isRetake: Boolean,
    onStart: () -> Unit,
    onSkipBeginner: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NihonStyleCard(
            containerColor = InkDarkSolid.copy(alpha = 0.92f),
            borderColor = GoldAccent.copy(alpha = 0.55f),
            accentStripeColor = GoldAccent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(GoldAccent.copy(alpha = 0.28f), InkDarkSolid)
                            )
                        )
                        .border(2.dp, GoldAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Quiz,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Text(
                    text = if (isRetake) "Đánh giá lại trình độ tiếng Nhật" else "Xếp lộ trình học phù hợp",
                    color = TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Bài kiểm tra chuẩn JLPT tối đa $questionCount câu với độ khó tăng dần từ Bảng chữ cái đến N1. Mỗi mốc cần đạt tối thiểu 6/8 câu để đi tiếp, hệ thống sẽ tự dừng sớm khi xác định đúng trình độ của bạn.",
                    color = TextSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        NihonStyleCard(
            containerColor = InkDarkSolid.copy(alpha = 0.92f),
            borderColor = CardBorder,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IntroRow("Câu 1 – 8", "Bảng chữ cái & N5 (Chữ cái, từ vựng, đọc Kanji, chia thể, ngữ pháp)")
                HorizontalDivider(color = CardBorder, thickness = 0.6.dp)
                IntroRow("Câu 9 – 16", "JLPT N4 (Từ vựng, bẫy đọc Kanji, chia thể, ngữ pháp & điền câu)")
                HorizontalDivider(color = CardBorder, thickness = 0.6.dp)
                IntroRow("Câu 17 – 24", "JLPT N3 (Từ vựng, Kanji dễ nhầm, chia thể, ngữ pháp & câu thực tế)")
                HorizontalDivider(color = CardBorder, thickness = 0.6.dp)
                IntroRow("Câu 25 – 32", "JLPT N2 (Đọc Kanji, sắc thái ngữ pháp & từ vựng trung cao cấp)")
                HorizontalDivider(color = CardBorder, thickness = 0.6.dp)
                IntroRow("Câu 33 – 40", "JLPT N1 (Từ vựng học thuật, Kanji & ngữ pháp cao cấp)")
            }
        }

        NihonStyleCard(
            containerColor = InkDarkSolid.copy(alpha = 0.92f),
            borderColor = GoldAccent.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Mẹo: Bạn có thể bấm \"Tôi chưa biết câu này\" bất cứ lúc nào để hệ thống xếp trình độ chính xác nhất.",
                color = TextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        NihonStyleButton(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
            containerColor = GoldAccent,
            contentColor = OnAccent,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Bắt đầu kiểm tra trình độ",
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp
            )
        }

        if (!isRetake) {
            NihonStyleOutlinedButton(
                onClick = onSkipBeginner,
                modifier = Modifier.fillMaxWidth(),
                borderColor = SakuraPink.copy(alpha = 0.75f),
                contentColor = SakuraPink,
                containerColor = InkDarkSolid.copy(alpha = 0.92f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Tôi mới bắt đầu từ đầu (Học từ N5)",
                    color = SakuraPink,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun IntroRow(range: String, desc: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = GoldAccent.copy(alpha = 0.14f)
        ) {
            Text(
                text = range,
                color = GoldAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Text(
            text = desc,
            color = TextPrimary,
            fontSize = 13.sp,
            fontFamily = NotoSansJP
        )
    }
}

@Composable
private fun PlacementResultView(
    result: PlacementResult,
    isRetake: Boolean,
    isSaving: Boolean,
    saveError: String?,
    onConfirm: (String) -> Unit,
    onRetake: () -> Unit
) {
    val orderedLevels = remember { listOf("N5", "N4", "N3", "N2", "N1") }
    val assignedIdx = orderedLevels.indexOf(result.assignedLevel.uppercase()).coerceAtLeast(0)
    val selectableLevels = orderedLevels.take(assignedIdx + 1)
    var selectedLevel by remember(result.assignedLevel) { mutableStateOf(orderedLevels[assignedIdx]) }

    LaunchedEffect(result.assignedLevel, result.totalAnswered) {
        if (result.totalAnswered > 0) {
            SoundEffectManager.playCollectSound()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        NihonStyleCard(
            containerColor = InkDarkSolid.copy(alpha = 0.92f),
            borderColor = GoldAccent.copy(alpha = 0.6f),
            accentStripeColor = GoldAccent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(SuccessGreen.copy(alpha = 0.25f), InkDarkSolid)
                            )
                        )
                        .border(2.5.dp, GoldAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = result.assignedLevel,
                        color = GoldAccent,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = NotoSansJP
                    )
                }

                Text(
                    text = "Trình độ đề xuất: JLPT ${result.assignedLevel}",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = when {
                        result.totalAnswered == 0 ->
                            "Bạn sẽ bắt đầu từ nền tảng Bảng chữ cái & JLPT N5 để xây gốc vững chắc."
                        result.stoppedEarly ->
                            "Bạn đúng ${result.totalCorrect}/${result.totalAnswered} câu đã làm. Hệ thống đã dừng sớm để xếp bạn đúng cấp độ phù hợp."
                        else ->
                            "Bạn trả lời đúng ${result.totalCorrect}/${result.totalQuestions} câu theo lộ trình tăng dần N5 → N1."
                    },
                    color = TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = InkDark),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Phân tích theo cấp độ",
                    color = SakuraPink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
                result.bandScores.forEach { bs ->
                    val ratio = if (bs.total == 0) 0f else (bs.correct.toFloat() / bs.total.toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = bs.label,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${bs.correct}/${bs.total}" + if (bs.passed) " · Đạt" else "",
                                color = if (bs.passed) SuccessGreen else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (bs.passed) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (bs.passed) SuccessGreen else GoldAccent,
                            trackColor = InkMedium,
                            gapSize = 0.dp,
                            drawStopIndicator = {}
                        )
                    }
                }
            }
        }

        if (selectableLevels.size > 1) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = InkDark),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Chọn cấp độ bắt đầu",
                        color = GoldAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                    Text(
                        text = "Bạn có thể giữ mức đề xuất (${result.assignedLevel}) hoặc chọn cấp thấp hơn để ôn vững kiến thức nền.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selectableLevels.forEach { level ->
                            val isSelected = level == selectedLevel
                            val isRecommended = level == result.assignedLevel
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) GoldAccent.copy(alpha = 0.2f) else InkMedium,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) GoldAccent else CardBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = !isSaving) {
                                        selectedLevel = level
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = level,
                                        color = if (isSelected) GoldAccent else TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP
                                    )
                                    if (isRecommended) {
                                        Text(
                                            text = "Đề xuất",
                                            color = if (isSelected) GoldAccent else SuccessGreen,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (selectedLevel != result.assignedLevel) {
                        Text(
                            text = "Bạn đang chọn bắt đầu từ JLPT $selectedLevel để củng cố kiến thức.",
                            color = SakuraPink,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }

        if (saveError != null) {
            Text(
                text = saveError,
                color = ErrorRed,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }

        Button(
            onClick = { onConfirm(selectedLevel) },
            enabled = !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isRetake) GoldAccent else SuccessGreen,
                contentColor = OnAccent
            )
        ) {
            if (isSaving) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = InkDark)
            } else {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRetake) {
                        "Cập nhật trình độ $selectedLevel"
                    } else {
                        "Bắt đầu học với lộ trình $selectedLevel"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }

        OutlinedButton(
            onClick = onRetake,
            enabled = !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f))
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Làm đề khác",
                color = GoldAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}
