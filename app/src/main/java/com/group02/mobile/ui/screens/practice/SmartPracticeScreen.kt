package com.group02.mobile.ui.screens.practice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.group02.mobile.data.model.practice.SmartPracticeMode
import com.group02.mobile.data.model.practice.SmartQuestion
import com.group02.mobile.data.model.practice.SmartQuestionType
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.RomajiUtils
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.SmartPracticeViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartPracticeScreen(
    modeName: String,
    level: String,
    count: Int,
    onNavigateBack: () -> Unit,
    viewModel: SmartPracticeViewModel = viewModel()
) {
    val context = LocalContext.current
    val mode = remember(modeName) {
        runCatching { SmartPracticeMode.valueOf(modeName) }.getOrDefault(SmartPracticeMode.MIXED)
    }

    val questions by viewModel.questions.collectAsState()
    val currentIndex by viewModel.currentIndex.collectAsState()
    val score by viewModel.score.collectAsState()
    val combo by viewModel.combo.collectAsState()
    val bestCombo by viewModel.bestCombo.collectAsState()
    val totalAnswered by viewModel.totalAnswered.collectAsState()
    val mistakes by viewModel.mistakes.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isFinished by viewModel.isFinished.collectAsState()
    val error by viewModel.error.collectAsState()
    val isLearnedTooSmall by viewModel.isLearnedPoolTooSmall.collectAsState()
    val typingMode by viewModel.typingMode.collectAsState()
    val currentLevel by viewModel.currentLevel.collectAsState()

    LaunchedEffect(mode, level, count) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
        viewModel.startSession(mode, level, count)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = mode.titleVi,
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 17.sp,
                            maxLines = 1
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = GoldAccent.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = if (currentLevel == "LEARNED") "Đã học" else currentLevel,
                                color = GoldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = TextPrimary)
                    }
                },
                actions = {
                    if (combo >= 2 && !isFinished) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NihonRedLight.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, NihonRedLight),
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "x$combo",
                                    color = GoldAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = InkDark)
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                isLoading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = GoldAccent)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Đang chuẩn bị bộ câu hỏi...", color = TextSecondary, fontFamily = NotoSansJP)
                    }
                }
                error != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(error!!, color = TextPrimary, textAlign = TextAlign.Center, fontFamily = NotoSansJP)
                        if (isLearnedTooSmall) {
                            Button(
                                onClick = { viewModel.startSession(mode, "N5", count) },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent)
                            ) {
                                Text("Luyện tạm bộ N5", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(onClick = onNavigateBack) {
                            Text("Quay lại", color = SakuraPink)
                        }
                    }
                }
                isFinished -> {
                    PracticeSummaryView(
                        score = score,
                        totalAnswered = totalAnswered,
                        bestCombo = bestCombo,
                        mistakes = mistakes,
                        onRetryMistakes = { viewModel.retryMistakes() },
                        onNewSession = { viewModel.startSession(mode, currentLevel, count) },
                        onBack = onNavigateBack
                    )
                }
                questions.isNotEmpty() -> {
                    val q = questions.getOrNull(currentIndex) ?: return@Box
                    Column(modifier = Modifier.fillMaxSize()) {
                        val progress = (currentIndex + 1).toFloat() / questions.size
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp),
                            color = GoldAccent,
                            trackColor = InkLight
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Câu ${currentIndex + 1} / ${questions.size}",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Điểm: $score",
                                color = GoldAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (q.type == SmartQuestionType.SPEED_MATCH_ROUND) {
                            SpeedMatchRoundView(
                                question = q,
                                onRoundCompleted = { matched, wrongs ->
                                    viewModel.recordSpeedMatchRound(matched, wrongs)
                                    viewModel.advanceQuestion()
                                }
                            )
                        } else {
                            StandardQuestionView(
                                question = q,
                                typingMode = typingMode && q.allowTypingToggle,
                                onToggleTyping = { viewModel.toggleTypingMode() },
                                onSubmit = { isCorrect, userAns ->
                                    SoundEffectManager.playSound(isCorrect)
                                    viewModel.submitAnswer(q, isCorrect, userAns)
                                },
                                onNext = { viewModel.advanceQuestion() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StandardQuestionView(
    question: SmartQuestion,
    typingMode: Boolean,
    onToggleTyping: () -> Unit,
    onSubmit: (Boolean, String) -> Unit,
    onNext: () -> Unit
) {
    val context = LocalContext.current
    var answered by remember(question.id) { mutableStateOf(false) }
    var pickedOption by remember(question.id) { mutableStateOf<String?>(null) }
    var typedInput by remember(question.id) { mutableStateOf("") }
    var wasCorrect by remember(question.id) { mutableStateOf(false) }

    // Auto-play audio for listening drills
    LaunchedEffect(question.id) {
        if (question.hidePromptUntilAnswered && question.speakText.isNotBlank()) {
            delay(250)
            TtsManager.speak(context, question.speakText, "", 1.0f)
        }
    }

    fun checkTyped() {
        val raw = typedInput.trim()
        if (raw.isEmpty() || answered) return
        val asHira = if (raw.all { it.code < 128 && (it.isLetter() || it == '-' || it == ' ') }) {
            RomajiUtils.toHiragana(raw.replace(" ", ""))
        } else raw
        val ok = question.acceptedAnswers.any { ans ->
            ans.equals(raw, ignoreCase = true) || ans.equals(asHira, ignoreCase = true)
        }
        answered = true
        wasCorrect = ok
        pickedOption = raw
        onSubmit(ok, raw)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Question card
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SakuraPink.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = question.categoryLabel,
                            color = SakuraPink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (question.allowTypingToggle && !answered) {
                        AssistChip(
                            onClick = onToggleTyping,
                            label = {
                                Text(
                                    text = if (typingMode) "Trắc nghiệm" else "Gõ đáp án",
                                    fontSize = 11.sp,
                                    color = GoldAccent
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (typingMode) Icons.Default.List else Icons.Default.Keyboard,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        )
                    }
                }

                if (question.hidePromptUntilAnswered && !answered) {
                    Text(
                        text = "Nghe và chọn nghĩa đúng",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { TtsManager.speak(context, question.speakText, "", 1.0f) },
                            colors = ButtonDefaults.buttonColors(containerColor = SakuraPink, contentColor = OnAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Nghe 1.0x", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { TtsManager.speak(context, question.speakText, "", 0.65f) },
                            border = BorderStroke(1.dp, GoldAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.SlowMotionVideo, contentDescription = null, tint = GoldAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Chậm 0.65x", color = GoldAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Text(
                        text = question.prompt,
                        fontSize = if (question.prompt.length <= 6) 44.sp else 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontFamily = NotoSansJP,
                        textAlign = TextAlign.Center,
                        lineHeight = if (question.prompt.length <= 6) 50.sp else 28.sp
                    )
                    if (question.subPrompt.isNotBlank()) {
                        Text(
                            text = question.subPrompt,
                            color = GoldAccent,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            fontFamily = NotoSansJP,
                            lineHeight = 20.sp
                        )
                    }
                }

                if (question.contextJp.isNotBlank()) {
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
                                text = question.contextJp,
                                color = TextPrimary,
                                fontSize = 17.sp,
                                fontFamily = NotoSansJP,
                                lineHeight = 24.sp
                            )
                            if (question.contextVi.isNotBlank()) {
                                Text(
                                    text = question.contextVi,
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }

                if (question.speakText.isNotBlank() && (!question.hidePromptUntilAnswered || answered)) {
                    TextButton(onClick = { TtsManager.speak(context, question.speakText, "", 1.0f) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Nghe",
                            tint = SakuraPink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Nghe phát âm", color = SakuraPink, fontSize = 13.sp)
                    }
                }
            }
        }

        // Answer input area
        if (typingMode) {
            OutlinedTextField(
                value = typedInput,
                onValueChange = { if (!answered) typedInput = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Nhập Kanji, Hiragana hoặc Romaji...", color = TextHint) },
                enabled = !answered,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { checkTyped() }),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = GoldAccent,
                    unfocusedBorderColor = CardBorder,
                    focusedContainerColor = InkDark,
                    unfocusedContainerColor = InkDark
                )
            )
            if (!answered) {
                Button(
                    onClick = { checkTyped() },
                    enabled = typedInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Kiểm tra đáp án", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                question.options.forEach { opt ->
                    val isPicked = pickedOption == opt
                    val isCorrectOpt = opt == question.correctAnswer
                    val bg = when {
                        !answered -> InkDark
                        isCorrectOpt -> SuccessGreen.copy(alpha = 0.25f)
                        isPicked -> ErrorRed.copy(alpha = 0.25f)
                        else -> InkDark
                    }
                    val border = when {
                        !answered -> CardBorder
                        isCorrectOpt -> SuccessGreen
                        isPicked -> ErrorRed
                        else -> CardBorder
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(1.2.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !answered) {
                                answered = true
                                pickedOption = opt
                                val ok = opt == question.correctAnswer
                                wasCorrect = ok
                                onSubmit(ok, opt)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = opt,
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontFamily = NotoSansJP,
                                fontWeight = if (answered && isCorrectOpt) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (answered && isCorrectOpt) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                            } else if (answered && isPicked && !isCorrectOpt) {
                                Icon(Icons.Default.Close, contentDescription = null, tint = ErrorRed)
                            }
                        }
                    }
                }
            }
        }

        // Immediate Feedback & Next CTA
        AnimatedVisibility(visible = answered) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (wasCorrect) SuccessGreen.copy(alpha = 0.14f) else ErrorRed.copy(alpha = 0.14f)
                ),
                border = BorderStroke(1.dp, if (wasCorrect) SuccessGreen else ErrorRed),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (wasCorrect) "Chính xác!" else "Chưa đúng · Đáp án: ${question.correctAnswer}",
                        color = if (wasCorrect) SuccessGreen else ErrorRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    if (question.explanation.isNotBlank()) {
                        Text(
                            text = question.explanation,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontFamily = NotoSansJP,
                            lineHeight = 19.sp
                        )
                    }
                    Button(
                        onClick = onNext,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Tiếp tục", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SpeedMatchRoundView(
    question: SmartQuestion,
    onRoundCompleted: (matched: Int, wrongAttempts: Int) -> Unit
) {
    val context = LocalContext.current
    val leftItems = remember(question.id) { question.matchPairs.map { it.first }.shuffled() }
    val rightItems = remember(question.id) { question.matchPairs.map { it.second }.shuffled() }
    val pairMap = remember(question.id) { question.matchPairs.toMap() }

    var selectedLeft by remember(question.id) { mutableStateOf<String?>(null) }
    var selectedRight by remember(question.id) { mutableStateOf<String?>(null) }
    var matchedLefts by remember(question.id) { mutableStateOf<Set<String>>(emptySet()) }
    var matchedRights by remember(question.id) { mutableStateOf<Set<String>>(emptySet()) }
    var wrongCount by remember(question.id) { mutableIntStateOf(0) }
    var errorFlash by remember(question.id) { mutableStateOf(false) }

    LaunchedEffect(selectedLeft, selectedRight) {
        val l = selectedLeft
        val r = selectedRight
        if (l != null && r != null) {
            if (pairMap[l] == r) {
                SoundEffectManager.playSound(true)
                matchedLefts = matchedLefts + l
                matchedRights = matchedRights + r
                selectedLeft = null
                selectedRight = null
                if (matchedLefts.size >= question.matchPairs.size) {
                    delay(350)
                    onRoundCompleted(matchedLefts.size, wrongCount)
                }
            } else {
                SoundEffectManager.playSound(false)
                wrongCount++
                errorFlash = true
                delay(350)
                errorFlash = false
                selectedLeft = null
                selectedRight = null
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = InkDark),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(question.categoryLabel, color = SakuraPink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(question.prompt, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Đã ghép: ${matchedLefts.size}/${question.matchPairs.size} · Sai: $wrongCount",
                    color = GoldAccent,
                    fontSize = 12.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                leftItems.forEach { text ->
                    val isMatched = text in matchedLefts
                    val isSel = selectedLeft == text
                    val border = when {
                        isMatched -> SuccessGreen.copy(alpha = 0.4f)
                        isSel && errorFlash -> ErrorRed
                        isSel -> GoldAccent
                        else -> CardBorder
                    }
                    val bg = when {
                        isMatched -> SuccessGreen.copy(alpha = 0.12f)
                        isSel && errorFlash -> ErrorRed.copy(alpha = 0.25f)
                        isSel -> GoldAccent.copy(alpha = 0.2f)
                        else -> InkDark
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        border = BorderStroke(1.5.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .alpha(if (isMatched) 0.45f else 1f)
                            .clickable(enabled = !isMatched && !errorFlash) {
                                if (selectedRight == null) {
                                    SoundEffectManager.playSelectSound()
                                }
                                selectedLeft = text
                                question.matchSpeakMap[text]?.let { sp ->
                                    if (sp.isNotBlank()) TtsManager.speak(context, sp, "", 1.0f)
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = text,
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rightItems.forEach { text ->
                    val isMatched = text in matchedRights
                    val isSel = selectedRight == text
                    val border = when {
                        isMatched -> SuccessGreen.copy(alpha = 0.4f)
                        isSel && errorFlash -> ErrorRed
                        isSel -> SakuraPink
                        else -> CardBorder
                    }
                    val bg = when {
                        isMatched -> SuccessGreen.copy(alpha = 0.12f)
                        isSel && errorFlash -> ErrorRed.copy(alpha = 0.25f)
                        isSel -> SakuraPink.copy(alpha = 0.2f)
                        else -> InkDark
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        border = BorderStroke(1.5.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .alpha(if (isMatched) 0.45f else 1f)
                            .clickable(enabled = !isMatched && !errorFlash) {
                                if (selectedLeft == null) {
                                    SoundEffectManager.playSelectSound()
                                }
                                selectedRight = text
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = text,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontFamily = NotoSansJP,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeSummaryView(
    score: Int,
    totalAnswered: Int,
    bestCombo: Int,
    mistakes: List<com.group02.mobile.data.model.practice.PracticeMistake>,
    onRetryMistakes: () -> Unit,
    onNewSession: () -> Unit,
    onBack: () -> Unit
) {
    val pct = if (totalAnswered <= 0) 0 else ((score.coerceAtLeast(0) * 100f) / totalAnswered).toInt()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = InkDark),
            border = BorderStroke(1.5.dp, GoldAccent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Hoàn thành!",
                    color = SakuraPink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$pct%",
                    color = GoldAccent,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Đúng $score / $totalAnswered · Combo cao nhất: x$bestCombo",
                    color = TextPrimary,
                    fontSize = 14.sp
                )
                LinearProgressIndicator(
                    progress = { (pct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (pct >= 70) SuccessGreen else GoldAccent,
                    trackColor = InkLight
                )
            }
        }

        if (mistakes.isNotEmpty()) {
            Button(
                onClick = onRetryMistakes,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NihonRedLight, contentColor = OnAccentLight),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ôn lại ${mistakes.size} câu sai", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }

        Button(
            onClick = onNewSession,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Luyện bộ câu hỏi mới", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Text("Về Trung tâm Luyện tập", color = SakuraPink, fontWeight = FontWeight.Bold)
        }

        if (mistakes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Xem lại các câu cần chú ý (${mistakes.size})",
                color = SakuraPink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Start)
            )
            mistakes.forEach { m ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = InkDark),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(m.question.categoryLabel, color = ErrorRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(m.question.prompt, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = NotoSansJP)
                        Text("Bạn chọn: ${m.userAnswer}  ·  Đúng: ${m.question.correctAnswer}", color = GoldAccent, fontSize = 12.sp)
                        if (m.question.explanation.isNotBlank()) {
                            Text(m.question.explanation, color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                        }
                    }
                }
            }
        }
    }
}
