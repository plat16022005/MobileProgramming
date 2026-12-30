package com.group02.mobile.ui.screens.reading

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.group02.mobile.data.model.reading.ReadingComparisonResult
import com.group02.mobile.data.model.reading.ReadingPractice
import com.group02.mobile.data.model.srs.SrsData
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.ReadingPracticeMode
import com.group02.mobile.viewmodel.ReadingPracticePhase
import com.group02.mobile.viewmodel.ReadingPracticeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingPracticeScreen(
    onNavigateBack: () -> Unit,
    viewModel: ReadingPracticeViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.startRecording()
        else Toast.makeText(context, "Cần quyền microphone để ghi âm", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(Unit) {
        viewModel.initSpeech(context)
    }

    fun requestRecord() {
        when (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)) {
            PackageManager.PERMISSION_GRANTED -> viewModel.startRecording()
            else -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Luyện đọc", fontWeight = FontWeight.Bold, color = TextPrimary)
                        val subtitle = when (uiState.phase) {
                            ReadingPracticePhase.MODE_SELECT -> "Chọn chế độ"
                            ReadingPracticePhase.VOCAB_SETUP -> "Từ vựng đã học"
                            ReadingPracticePhase.VOCAB_COMPLETE -> "Hoàn thành"
                            else -> when (uiState.mode) {
                                ReadingPracticeMode.VOCABULARY -> "Từ ${uiState.vocabProgressLabel}"
                                else -> "Cấp ${uiState.level}"
                            }
                        }
                        Text(subtitle, color = SakuraPink, fontSize = 12.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (uiState.phase == ReadingPracticePhase.MODE_SELECT) onNavigateBack()
                        else viewModel.backToModeSelect()
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = NihonRedLight
                        )
                    }
                },
                actions = {
                    if (uiState.mode == ReadingPracticeMode.PASSAGE &&
                        uiState.phase !in listOf(
                            ReadingPracticePhase.MODE_SELECT,
                            ReadingPracticePhase.VOCAB_SETUP,
                            ReadingPracticePhase.LOADING
                        )
                    ) {
                        IconButton(onClick = { viewModel.loadPassage() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Bài khác", tint = GoldAccent)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = InkDark)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InkBlack)
                .padding(padding)
        ) {
            when (uiState.phase) {
                ReadingPracticePhase.MODE_SELECT -> {
                    ModeSelectContent(
                        onSelectPassage = { viewModel.selectMode(ReadingPracticeMode.PASSAGE) },
                        onSelectVocabulary = { viewModel.selectMode(ReadingPracticeMode.VOCABULARY) },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                ReadingPracticePhase.VOCAB_SETUP -> {
                    VocabSetupContent(
                        wordCount = uiState.vocabWordCount,
                        onWordCountChange = { viewModel.setVocabWordCount(it) },
                        onStart = { viewModel.startVocabularyPractice() },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }

                ReadingPracticePhase.LOADING,
                ReadingPracticePhase.PROCESSING -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = NihonRedLight)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (uiState.phase == ReadingPracticePhase.PROCESSING) {
                                "Đang xử lý giọng nói..."
                            } else {
                                "Đang tải..."
                            },
                            color = TextSecondary
                        )
                    }
                }

                ReadingPracticePhase.ERROR -> {
                    ErrorContent(
                        message = uiState.errorMessage ?: "Lỗi không xác định",
                        onRetry = {
                            when (uiState.mode) {
                                ReadingPracticeMode.VOCABULARY -> viewModel.startVocabularyPractice()
                                else -> viewModel.loadPassage()
                            }
                        },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                ReadingPracticePhase.VOCAB_COMPLETE -> {
                    VocabCompleteContent(
                        totalWords = uiState.vocabularyWords.size,
                        onRestart = { viewModel.restartVocabularyWithNewWords() },
                        onBack = { viewModel.backToModeSelect() },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }

                else -> {
                    val hasContent = when (uiState.mode) {
                        ReadingPracticeMode.VOCABULARY -> uiState.currentVocabWord != null
                        ReadingPracticeMode.PASSAGE -> uiState.practice != null
                        null -> false
                    }

                    if (!hasContent) {
                        ErrorContent(
                            message = "Không có nội dung luyện tập",
                            onRetry = { viewModel.backToModeSelect() },
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(scrollState)
                            ) {
                                when (uiState.mode) {
                                    ReadingPracticeMode.VOCABULARY -> {
                                        uiState.currentVocabWord?.let { word ->
                                            VocabPracticeContent(
                                                word = word,
                                                showRomaji = uiState.showRomaji,
                                                showMeaning = uiState.showVocabMeaning,
                                                comparisonResult = uiState.comparisonResult,
                                                partialText = uiState.partialRecognized,
                                                isRecording = uiState.phase == ReadingPracticePhase.RECORDING,
                                                onToggleRomaji = { viewModel.toggleRomaji() },
                                                onToggleMeaning = { viewModel.toggleVocabMeaning() }
                                            )
                                        }
                                    }
                                    ReadingPracticeMode.PASSAGE -> {
                                        uiState.practice?.let { practice ->
                                            PassagePracticeContent(
                                                practice = practice,
                                                showRomaji = uiState.showRomaji,
                                                showTranslation = uiState.showTranslation,
                                                comparisonResult = uiState.comparisonResult,
                                                partialText = uiState.partialRecognized,
                                                isRecording = uiState.phase == ReadingPracticePhase.RECORDING,
                                                onToggleRomaji = { viewModel.toggleRomaji() },
                                                onToggleTranslation = { viewModel.toggleTranslation() }
                                            )
                                        }
                                    }
                                    null -> Unit
                                }

                                uiState.errorMessage?.let { msg ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(msg, color = ErrorRed, fontSize = 13.sp)
                                }

                                if (uiState.phase == ReadingPracticePhase.RESULT) {
                                    uiState.comparisonResult?.let { result ->
                                        Spacer(modifier = Modifier.height(16.dp))
                                        ResultSection(
                                            result = result,
                                            compact = uiState.mode == ReadingPracticeMode.VOCABULARY
                                        )
                                    }
                                }
                            }

                            RecordingControls(
                                phase = uiState.phase,
                                mode = uiState.mode,
                                onStart = { requestRecord() },
                                onStop = { viewModel.stopRecording() },
                                onRetry = { viewModel.retryCurrent() },
                                onNewPassage = { viewModel.loadPassage() },
                                onContinueVocab = { viewModel.continueVocabulary() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeSelectContent(
    onSelectPassage: () -> Unit,
    onSelectVocabulary: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Chọn hình thức luyện đọc",
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        ModeCard(
            kanji = "読む",
            title = "Đọc đoạn văn",
            description = "Luyện đọc bài ngẫu nhiên theo cấp JLPT",
            accent = GoldAccent,
            onClick = onSelectPassage
        )
        Spacer(modifier = Modifier.height(16.dp))
        ModeCard(
            kanji = "単語",
            title = "Đọc từ đã học",
            description = "Luyện phát âm từng từ trong kho từ vựng",
            accent = SakuraPink,
            onClick = onSelectVocabulary
        )
    }
}

@Composable
private fun ModeCard(
    kanji: String,
    title: String,
    description: String,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = InkDark),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(kanji, fontSize = 36.sp, color = accent, fontFamily = NotoSansJP)
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(description, color = TextSecondary, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun VocabSetupContent(
    wordCount: Int,
    onWordCountChange: (Int) -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Số từ muốn luyện",
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Hệ thống chọn ngẫu nhiên từ từ vựng bạn đã học",
            color = TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text("$wordCount từ", color = GoldAccent, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Slider(
            value = wordCount.toFloat(),
            onValueChange = { onWordCountChange(it.toInt()) },
            valueRange = 5f..50f,
            steps = 8,
            colors = SliderDefaults.colors(
                thumbColor = NihonRedLight,
                activeTrackColor = NihonRedLight
            )
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("5", color = TextSecondary, fontSize = 12.sp)
            Text("50", color = TextSecondary, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NihonRedLight)
        ) {
            Text("Bắt đầu luyện tập", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun VocabCompleteContent(
    totalWords: Int,
    onRestart: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🎉", fontSize = 48.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "Đã hoàn thành $totalWords từ!",
            color = GoldAccent,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRestart,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NihonRedLight)
        ) {
            Text("Luyện bộ từ mới")
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Chọn chế độ khác", color = SakuraPink)
        }
    }
}

@Composable
private fun VocabPracticeContent(
    word: SrsData,
    showRomaji: Boolean,
    showMeaning: Boolean,
    comparisonResult: ReadingComparisonResult?,
    partialText: String,
    isRecording: Boolean,
    onToggleRomaji: () -> Unit,
    onToggleMeaning: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AssistChip(
            onClick = onToggleRomaji,
            label = { Text(if (showRomaji) "Ẩn romaji" else "Romaji") },
            colors = AssistChipDefaults.assistChipColors(containerColor = InkLight, labelColor = TextPrimary)
        )
        AssistChip(
            onClick = onToggleMeaning,
            label = { Text(if (showMeaning) "Ẩn nghĩa" else "Nghĩa") },
            colors = AssistChipDefaults.assistChipColors(containerColor = InkLight, labelColor = TextPrimary)
        )
    }
    Spacer(modifier = Modifier.height(16.dp))
    Card(
        colors = CardDefaults.cardColors(containerColor = InkDark),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val display = word.word.ifEmpty { word.hiragana }
            val isCorrect = comparisonResult?.accuracyPercent == 100
            Text(
                text = display,
                color = when {
                    comparisonResult == null -> TextPrimary
                    isCorrect -> SuccessGreen
                    else -> ErrorRed
                },
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NotoSansJP,
                textAlign = TextAlign.Center
            )
            if (word.hiragana.isNotBlank() && word.hiragana != word.word) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(word.hiragana, color = TextSecondary, fontSize = 22.sp, fontFamily = NotoSansJP)
            }
            if (showRomaji && word.romaji.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(word.romaji, color = SakuraPink, fontSize = 16.sp)
            }
            if (showMeaning && word.meanings.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(word.meanings, color = TextSecondary, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            if (isRecording && partialText.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Đang nghe: $partialText", color = SakuraPink, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun PassagePracticeContent(
    practice: ReadingPractice,
    showRomaji: Boolean,
    showTranslation: Boolean,
    comparisonResult: ReadingComparisonResult?,
    partialText: String,
    isRecording: Boolean,
    onToggleRomaji: () -> Unit,
    onToggleTranslation: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PassageTitleHeader(title = practice.title)

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PassageToggleChip(
                label = if (showRomaji) "Ẩn romaji" else "Romaji",
                selected = showRomaji,
                onClick = onToggleRomaji
            )
            Spacer(modifier = Modifier.width(10.dp))
            PassageToggleChip(
                label = if (showTranslation) "Ẩn dịch" else "Bản dịch",
                selected = showTranslation,
                onClick = onToggleTranslation
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = InkDark),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "本文",
                    color = TextHint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.sp,
                    fontFamily = NotoSansJP
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (comparisonResult != null) {
                    HighlightedPassageText(comparisonResult)
                } else {
                    Text(
                        text = practice.text,
                        color = TextPrimary,
                        fontSize = 20.sp,
                        lineHeight = 34.sp,
                        fontFamily = NotoSansJP,
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.5.sp
                    )
                }
                if (isRecording && partialText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = CardBorder)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Đang nghe",
                        color = TextHint,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = partialText,
                        color = SakuraPink,
                        fontSize = 15.sp,
                        lineHeight = 24.sp,
                        fontFamily = NotoSansJP,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (showRomaji && practice.romaji.isNotBlank()) {
            Spacer(modifier = Modifier.height(16.dp))
            PassageRomajiSection(romaji = practice.romaji)
        }

        if (showTranslation && practice.vietnamTranslation.isNotBlank()) {
            Spacer(modifier = Modifier.height(16.dp))
            PassageTranslationSection(translation = practice.vietnamTranslation)
        }
    }
}

@Composable
private fun PassageTitleHeader(title: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            color = GoldAccent,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = NotoSansJP,
            textAlign = TextAlign.Center,
            lineHeight = 36.sp,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            InkDark,
                            GoldAccent,
                            InkDark
                        )
                    )
                )
        )
    }
}

@Composable
private fun PassageToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor = if (selected) NihonRedLight.copy(alpha = 0.2f) else InkLight
    val borderColor = if (selected) NihonRedLight else CardBorder
    val textColor = if (selected) SakuraPink else TextSecondary

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun PassageRomajiSection(romaji: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = InkMedium),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(GoldAccent)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "PHÁT ÂM",
                    color = GoldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = " / Romaji",
                    color = TextHint,
                    fontSize = 11.sp,
                    fontStyle = FontStyle.Italic
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            formatPassageLines(romaji).forEachIndexed { index, line ->
                if (index > 0) Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = line,
                    color = TextSecondary,
                    fontSize = 15.sp,
                    lineHeight = 24.sp,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 0.3.sp
                )
            }
        }
    }
}

@Composable
private fun PassageTranslationSection(translation: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = InkDark),
        border = BorderStroke(1.dp, SakuraPink.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(4.dp)
                    .background(SakuraPink.copy(alpha = 0.7f))
            )
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "BẢN DỊCH",
                    color = SakuraPink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                formatPassageLines(translation).forEachIndexed { index, line ->
                    if (index > 0) Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = line.trim(),
                        color = TextPrimary.copy(alpha = 0.92f),
                        fontSize = 15.sp,
                        lineHeight = 26.sp,
                        textAlign = TextAlign.Justify
                    )
                }
            }
        }
    }
}

/** Tách theo dấu câu Nhật/Việt để hiển thị từng câu trên một dòng. */
private fun formatPassageLines(text: String): List<String> {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return emptyList()
    return trimmed
        .split(Regex("(?<=[。.!?？！])\\s*"))
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .ifEmpty { listOf(trimmed) }
}

@Composable
private fun HighlightedPassageText(result: ReadingComparisonResult) {
    val annotated = buildAnnotatedString {
        result.spans.forEach { span ->
            val style = if (span.isCorrect) {
                SpanStyle(color = TextPrimary)
            } else {
                SpanStyle(color = ErrorRed, fontWeight = FontWeight.Bold)
            }
            withStyle(style) { append(span.text) }
        }
    }
    Text(
        text = annotated,
        fontSize = 20.sp,
        lineHeight = 34.sp,
        fontFamily = NotoSansJP,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ResultSection(result: ReadingComparisonResult, compact: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = InkDark),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Kết quả", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(8.dp))
            if (!compact) {
                Text(
                    text = "Độ chính xác: ${result.accuracyPercent}%",
                    color = if (result.accuracyPercent >= 80) SuccessGreen else WarningOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                Text(
                    text = if (result.accuracyPercent >= 100) "Phát âm tốt!" else "Cần luyện thêm",
                    color = if (result.accuracyPercent >= 100) SuccessGreen else WarningOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text("Hệ thống nghe được:", color = TextSecondary, fontSize = 13.sp)
            Text(
                text = result.recognizedText.ifBlank { "(trống)" },
                color = TextPrimary,
                fontSize = 15.sp,
                fontFamily = NotoSansJP
            )
            if (result.feedbackItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Nhận xét", color = SakuraPink, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                result.feedbackItems.forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .border(1.dp, CardBorder, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text("Đúng: ${item.expected}", color = SuccessGreen, fontSize = 14.sp)
                        Text("Bạn đọc: ${item.heard}", color = ErrorRed, fontSize = 14.sp)
                    }
                }
            } else if (!compact) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Tuyệt vời! Không phát hiện lỗi rõ ràng.", color = SuccessGreen)
            }
        }
    }
}

@Composable
private fun RecordingControls(
    phase: ReadingPracticePhase,
    mode: ReadingPracticeMode?,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    onNewPassage: () -> Unit,
    onContinueVocab: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (phase) {
            ReadingPracticePhase.READY -> {
                Text(
                    if (mode == ReadingPracticeMode.VOCABULARY) {
                        "Nhấn mic và đọc từ trên"
                    } else {
                        "Nhấn mic và đọc đoạn văn"
                    },
                    color = TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                IconButton(
                    onClick = onStart,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(NihonRedLight)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Ghi âm", tint = TextPrimary, modifier = Modifier.size(36.dp))
                }
            }

            ReadingPracticePhase.RECORDING -> {
                Text("Đang nghe...", color = NihonRedLight, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Có thể bấm Dừng sau khi đọc — đợi vài giây để xử lý",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(ErrorRed)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = "Dừng", tint = TextPrimary, modifier = Modifier.size(36.dp))
                }
            }

            ReadingPracticePhase.RESULT -> {
                if (mode == ReadingPracticeMode.VOCABULARY) {
                    Button(
                        onClick = onContinueVocab,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent)
                    ) {
                        Text("Tiếp tục", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                        Text("Đọc lại từ này", color = SakuraPink)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SakuraPink)
                        ) {
                            Text("Đọc lại")
                        }
                        Button(
                            onClick = onNewPassage,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent)
                        ) {
                            Text("Bài khác")
                        }
                    }
                }
            }

            else -> Unit
        }
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, color = ErrorRed, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = NihonRedLight)
        ) {
            Text("Thử lại")
        }
    }
}
