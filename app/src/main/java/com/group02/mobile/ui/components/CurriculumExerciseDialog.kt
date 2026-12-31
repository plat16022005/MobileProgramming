package com.group02.mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.group02.mobile.data.model.content.CurriculumExercise
import com.group02.mobile.data.repository.ExerciseDraft
import com.group02.mobile.data.repository.ExerciseDraftStore
import com.group02.mobile.data.repository.ExerciseSampler
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import kotlinx.coroutines.delay

@Composable
fun CurriculumExerciseDialog(
    title: String,
    exercises: List<CurriculumExercise>,
    onDismiss: () -> Unit,
    onComplete: (score: Int, total: Int) -> Unit = { _, _ -> },
    onRetryNewSet: (() -> List<CurriculumExercise>)? = null,
    sessionKey: String? = null,
    initialIndex: Int = 0,
    initialScore: Int = 0,
    initialMistakes: List<CurriculumExercise> = emptyList(),
    initialRetryMode: Boolean = false
) {
    val context = LocalContext.current
    var activeList by remember(exercises, sessionKey) { mutableStateOf(exercises) }
    var isRetryMode by remember(exercises, sessionKey) { mutableStateOf(initialRetryMode) }
    var idx by remember(exercises, sessionKey) { mutableIntStateOf(initialIndex.coerceIn(0, exercises.size)) }
    var score by remember(exercises, sessionKey) { mutableIntStateOf(initialScore.coerceAtLeast(0)) }
    var selected by remember(activeList, idx) { mutableStateOf<String?>(null) }
    var lastAnswerOk by remember(activeList, idx) { mutableStateOf<Boolean?>(null) }
    val mistakes = remember(exercises, sessionKey) {
        mutableStateListOf<CurriculumExercise>().apply { addAll(initialMistakes) }
    }
    var reportedRun by remember(exercises, sessionKey) { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
    }

    val isFinished = idx >= activeList.size

    fun saveProgressNow() {
        val key = sessionKey?.takeIf { it.isNotBlank() } ?: return
        if (activeList.isEmpty()) return
        if (isFinished) {
            ExerciseDraftStore.clear(context, key)
            return
        }
        val resumeIdx = if (selected != null) idx + 1 else idx
        if (resumeIdx in 1 until activeList.size) {
            ExerciseDraftStore.save(
                context,
                key,
                ExerciseDraft(
                    exerciseIds = activeList.map { it.id },
                    nextIndex = resumeIdx,
                    score = score,
                    mistakeIds = mistakes.map { it.id },
                    isRetryMode = isRetryMode
                )
            )
        } else if (resumeIdx >= activeList.size) {
            ExerciseDraftStore.clear(context, key)
        }
    }

    fun requestDismiss() {
        if (!isFinished && (idx > 0 || selected != null)) {
            if (selected != null && idx == activeList.lastIndex) {
                idx++
            } else {
                saveProgressNow()
                showExitConfirm = true
            }
        } else {
            onDismiss()
        }
    }

    LaunchedEffect(activeList, idx, selected, score, isFinished) {
        val key = sessionKey?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        if (isFinished) {
            ExerciseDraftStore.clear(context, key)
        } else if (idx > 0 || selected != null) {
            saveProgressNow()
        }
    }

    LaunchedEffect(isFinished) {
        if (isFinished && activeList.isNotEmpty() && !reportedRun) {
            reportedRun = true
            sessionKey?.takeIf { it.isNotBlank() }?.let { ExerciseDraftStore.clear(context, it) }
            val pct = (score * 100) / activeList.size
            if (pct >= 60) {
                SoundEffectManager.playCorrectSound()
            } else {
                SoundEffectManager.playIncorrectSound()
            }
            onComplete(score, activeList.size)
        }
    }

    AlertDialog(
        onDismissRequest = { requestDismiss() },
        properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
        shape = nihonStyleShape(true),
        containerColor = InkDarkSolid,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        color = SakuraPink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isFinished) {
                        val q = activeList[idx]
                        NihonStyleBadge(
                            text = ExerciseSampler.questionTypeLabel(q.questionType, q.section),
                            accent = GoldAccent
                        )
                    }
                }
                Text(
                    text = if (!isFinished) {
                        "Câu ${idx + 1} / ${activeList.size}"
                    } else if (isRetryMode) {
                        "Kết quả ôn lại câu sai"
                    } else {
                        "Kết quả bài tập"
                    },
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    fontSize = 18.sp
                )
                if (!isFinished && activeList.isNotEmpty()) {
                    NihonStyleProgressBar(
                        progress = ((idx + if (selected != null) 1 else 0).toFloat() / activeList.size.toFloat()).coerceIn(0f, 1f),
                        color = GoldAccent,
                        trackColor = InkMedium
                    )
                }
            }
        },
        text = {
            if (isFinished) {
                val total = activeList.size
                val pct = if (total == 0) 0 else (score * 100) / total
                val grade = resolveNihonResultGrade(pct)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NihonStyleBadge(
                        text = if (isRetryMode) "復習 · ÔN CÂU SAI" else "完了 · ${grade.labelVi.uppercase()}",
                        accent = grade.accent
                    )
                    NihonAccuracyRing(
                        pct = pct,
                        subtitle = "$score / $total câu",
                        ringSize = 104.dp
                    )
                    Text(
                        text = when {
                            pct == 100 -> "Xuất sắc! Bạn nắm bài rất chắc!"
                            pct >= 70 -> "Làm tốt lắm! Tiếp tục phát huy nhé."
                            else -> "Ôn lại phần này thêm chút nữa nhé!"
                        },
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        fontSize = 13.5.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = nihonStyleShape(false),
                            color = InkMedium,
                            border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.7f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Câu đúng", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Text("$score/$total", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = nihonStyleShape(false),
                            color = InkMedium,
                            border = BorderStroke(
                                1.dp,
                                if (pct >= 60) SuccessGreen.copy(alpha = 0.45f) else WarningOrange.copy(alpha = 0.45f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Kết quả", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (pct >= 60) "Đạt ≥60%" else "Chưa đạt",
                                    color = if (pct >= 60) SuccessGreen else WarningOrange,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                    if (mistakes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        NihonStyleButton(
                            onClick = {
                                val missed = mistakes.toList()
                                sessionKey?.takeIf { it.isNotBlank() }?.let { ExerciseDraftStore.clear(context, it) }
                                isRetryMode = true
                                activeList = missed
                                idx = 0
                                score = 0
                                selected = null
                                lastAnswerOk = null
                                mistakes.clear()
                                reportedRun = false
                            },
                            containerColor = NihonRedLight,
                            contentColor = OnAccentLight,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Ôn lại câu sai (${mistakes.size})",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    NihonStyleOutlinedButton(
                        onClick = {
                            sessionKey?.takeIf { it.isNotBlank() }?.let { ExerciseDraftStore.clear(context, it) }
                            isRetryMode = false
                            val nextSet = onRetryNewSet?.invoke()?.takeIf { it.isNotEmpty() }
                                ?: exercises.map { it.copy(options = it.options.shuffled()) }.shuffled()
                            activeList = nextSet
                            idx = 0
                            score = 0
                            selected = null
                            lastAnswerOk = null
                            mistakes.clear()
                            reportedRun = false
                        },
                        borderColor = GoldAccent.copy(alpha = 0.75f),
                        contentColor = GoldAccent,
                        containerColor = InkMedium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (onRetryNewSet != null) "Làm đề mới" else "Làm lại",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                val q = activeList[idx]
                val isListening = ExerciseSampler.isListeningType(q.questionType)
                val showSpeakerIcon = q.speakText.isNotBlank() &&
                    (selected != null || !ExerciseSampler.shouldHidePreAnswerAudio(q.questionType))
                val finishAnswer: (Boolean, String) -> Unit = { ok, userChoice ->
                    if (selected == null) {
                        selected = userChoice
                        lastAnswerOk = ok
                        if (ok) {
                            score++
                        } else if (mistakes.none { it.id == q.id }) {
                            mistakes.add(q)
                        }
                        SoundEffectManager.playSound(ok)
                    }
                }
                LaunchedEffect(q.id) {
                    if (isListening && q.speakText.isNotBlank()) {
                        delay(200)
                        TtsManager.speak(context, q.speakText, "", 1.0f)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isListening && selected == null) {
                        Text(
                            text = "Nhấn nghe và chọn đáp án đúng",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { TtsManager.speak(context, q.speakText, "", 1.0f) },
                                colors = ButtonDefaults.buttonColors(containerColor = SakuraPink, contentColor = OnAccent),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("1.0x", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { TtsManager.speak(context, q.speakText, "", 0.65f) },
                                border = BorderStroke(1.dp, GoldAccent),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.SlowMotionVideo, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("0.65x", fontSize = 12.sp, color = GoldAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Text(
                                text = q.prompt,
                                fontSize = if (q.prompt.length <= 6) 30.sp else 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontFamily = NotoSansJP,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (showSpeakerIcon) {
                                IconButton(onClick = { TtsManager.speak(context, q.speakText, "", 1.0f) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Nghe", tint = SakuraPink)
                                }
                            }
                        }
                    }
                    if (q.subPrompt.isNotBlank()) {
                        Text(
                            text = q.subPrompt,
                            fontSize = 13.sp,
                            color = if (q.questionType == "sentence_match") GoldAccent else SakuraPink,
                            fontWeight = if (q.questionType == "sentence_match") FontWeight.Medium else FontWeight.Normal,
                            fontFamily = NotoSansJP,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )
                    }
                    if (q.contextJp.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = InkMedium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (q.questionType == "star_order") {
                                    StarOrderTemplateText(template = q.contextJp, fontSize = 15.sp, modifier = Modifier.fillMaxWidth())
                                } else {
                                    Text(q.contextJp, color = TextPrimary, fontSize = 15.sp, fontFamily = NotoSansJP, lineHeight = 22.sp)
                                }
                                if (q.contextVi.isNotBlank()) {
                                    Text(q.contextVi, color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    when (q.questionType) {
                        "sentence_build" -> SentenceBuildExerciseView(
                            exercise = q,
                            isAnswered = selected != null,
                            onSubmit = { ok, ans -> finishAnswer(ok, ans) }
                        )
                        "match_pairs" -> MatchPairsExerciseView(
                            exercise = q,
                            isAnswered = selected != null,
                            onSubmit = { ok, ans -> finishAnswer(ok, ans) }
                        )
                        "speaking_practice" -> SpeakingPracticeExerciseView(
                            exercise = q,
                            isAnswered = selected != null,
                            onSubmit = { ok, ans -> finishAnswer(ok, ans) }
                        )
                        "typing_input" -> TypingInputExerciseView(
                            exercise = q,
                            isAnswered = selected != null,
                            onSubmit = { ok, ans -> finishAnswer(ok, ans) }
                        )
                        "true_false" -> TrueFalseExerciseView(
                            exercise = q,
                            selectedOption = selected,
                            isAnswered = selected != null,
                            onSelect = { opt -> finishAnswer(opt == q.correctAnswer, opt) }
                        )
                        else -> {
                            q.options.forEach { opt ->
                                val isPicked = selected == opt
                                val isCorrect = opt == q.correctAnswer
                                val bg = when {
                                    selected == null -> InkMedium
                                    isCorrect -> SuccessGreen.copy(alpha = 0.28f)
                                    isPicked -> ErrorRed.copy(alpha = 0.28f)
                                    else -> InkMedium
                                }
                                val border = when {
                                    selected == null -> CardBorder
                                    isCorrect -> SuccessGreen
                                    isPicked -> ErrorRed
                                    else -> CardBorder
                                }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = selected == null) {
                                            finishAnswer(opt == q.correctAnswer, opt)
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = bg,
                                    border = BorderStroke(1.dp, border)
                                ) {
                                    Text(
                                        text = opt,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontFamily = NotoSansJP,
                                        lineHeight = 20.sp,
                                        modifier = Modifier.padding(11.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                    if (selected != null) {
                        val isOk = lastAnswerOk == true
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isOk) SuccessGreen.copy(alpha = 0.12f) else ErrorRed.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, if (isOk) SuccessGreen.copy(alpha = 0.6f) else ErrorRed.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = if (isOk) "Chính xác!" else "Chưa đúng!",
                                    color = if (isOk) SuccessGreen else ErrorRed,
                                    fontSize = 12.sp,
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
                }
            }
        },
        confirmButton = {
            if (!isFinished && selected != null) {
                NihonStyleButton(
                    onClick = {
                        idx++
                        selected = null
                    },
                    containerColor = GoldAccent,
                    contentColor = OnAccent,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = if (idx == activeList.lastIndex) "Xem điểm" else "Câu tiếp",
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (!isFinished) {
                NihonStyleOutlinedButton(
                    onClick = { requestDismiss() },
                    borderColor = SakuraPink.copy(alpha = 0.65f),
                    contentColor = SakuraPink,
                    containerColor = InkMedium,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (idx > 0) "Tạm dừng" else "Đóng",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                NihonStyleOutlinedButton(
                    onClick = onDismiss,
                    borderColor = SakuraPink.copy(alpha = 0.65f),
                    contentColor = SakuraPink,
                    containerColor = InkMedium,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("Đóng", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = if (!isFinished && selected != null) {
            {
                NihonStyleOutlinedButton(
                    onClick = { requestDismiss() },
                    borderColor = CardBorder,
                    contentColor = SakuraPink,
                    containerColor = InkMedium,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Tạm dừng", fontWeight = FontWeight.Medium)
                }
            }
        } else {
            null
        }
    )

    if (showExitConfirm) {
        val currentProgressNum = minOf((if (selected != null) idx + 1 else idx) + 1, activeList.size)
        val hasDraftKey = !sessionKey.isNullOrBlank()
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = true),
            shape = nihonStyleShape(true),
            containerColor = InkDarkSolid,
            title = {
                Text(
                    text = "Tạm dừng bài tập?",
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
            },
            text = {
                Text(
                    text = if (hasDraftKey) {
                        "Bạn đang làm tới câu $currentProgressNum/${activeList.size}. Tiến độ đã được lưu lại để bạn quay lại làm tiếp."
                    } else {
                        "Bạn đang làm tới câu ${idx + 1}/${activeList.size}. Nếu thoát lúc này bạn sẽ cần làm lại từ đầu."
                    },
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                NihonStyleButton(
                    onClick = { showExitConfirm = false },
                    containerColor = GoldAccent,
                    contentColor = OnAccent,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text("Tiếp tục làm", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                NihonStyleOutlinedButton(
                    onClick = {
                        saveProgressNow()
                        showExitConfirm = false
                        onDismiss()
                    },
                    borderColor = CardBorder,
                    contentColor = SakuraPink,
                    containerColor = InkMedium,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (hasDraftKey) "Lưu & thoát" else "Thoát",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }
}
