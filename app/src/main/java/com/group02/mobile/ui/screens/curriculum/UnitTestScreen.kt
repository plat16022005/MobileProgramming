package com.group02.mobile.ui.screens.curriculum

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.content.CurriculumExercise
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.CurriculumViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitTestScreen(
    unitId: String,
    viewModel: CurriculumViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val unit by viewModel.unitTestUnit.collectAsState()
    val questions by viewModel.unitTestQuestions.collectAsState()
    val isLoading by viewModel.isUnitTestLoading.collectAsState()

    var currentIndex by remember(unitId) { mutableIntStateOf(0) }
    var score by remember(unitId) { mutableIntStateOf(0) }
    var combo by remember(unitId) { mutableIntStateOf(0) }
    var bestCombo by remember(unitId) { mutableIntStateOf(0) }
    var answered by remember(unitId, currentIndex) { mutableStateOf(false) }
    var pickedOption by remember(unitId, currentIndex) { mutableStateOf<String?>(null) }
    var isFinished by remember(unitId) { mutableStateOf(false) }
    var submitted by remember(unitId) { mutableStateOf(false) }
    val mistakes = remember(unitId) { mutableStateListOf<Pair<CurriculumExercise, String>>() }

    LaunchedEffect(unitId) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
        viewModel.loadUnitTest(unitId)
    }

    fun restart() {
        currentIndex = 0
        score = 0
        combo = 0
        bestCombo = 0
        answered = false
        pickedOption = null
        isFinished = false
        submitted = false
        mistakes.clear()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = unit?.let { "Kiểm tra Chương ${it.unitOrder}" } ?: "Kiểm tra tổng",
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 18.sp
                    )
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
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                                Text("x$combo", color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = InkDark)
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            }
            questions.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    Text("Chưa có bộ đề kiểm tra cho Chương này.", color = TextSecondary)
                }
            }
            isFinished -> {
                LaunchedEffect(Unit) {
                    if (!submitted) {
                        submitted = true
                        viewModel.submitUnitTestResult(unitId, score, questions.size)
                    }
                }
                val pct = if (questions.isEmpty()) 0 else (score * 100) / questions.size
                val passed = pct >= 70
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = InkDark),
                        border = BorderStroke(1.5.dp, if (passed) SuccessGreen else ErrorRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (passed) "ĐẠT YÊU CẦU!" else "CHƯA ĐẠT (CẦN ≥ 70%)",
                                color = if (passed) SuccessGreen else ErrorRed,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "$pct%",
                                color = if (passed) GoldAccent else TextPrimary,
                                fontSize = 48.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Đúng $score / ${questions.size} câu · Combo cao nhất: x$bestCombo",
                                color = TextPrimary,
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (passed) {
                                    "Chúc mừng! Bạn đã mở khóa Chương ${((unit?.unitOrder ?: 1) + 1)}."
                                } else {
                                    "Hãy xem lại các câu sai bên dưới rồi thi lại nhé!"
                                },
                                color = TextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (!passed) {
                        Button(
                            onClick = { restart() },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = InkDark),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Thi lại ngay", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                    Button(
                        onClick = onNavigateBack,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (passed) SuccessGreen else InkDark,
                            contentColor = if (passed) InkDark else SakuraPink
                        ),
                        border = if (!passed) BorderStroke(1.dp, SakuraPink) else null,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (passed) "Về lộ trình học Chương tiếp theo" else "Về lộ trình ôn lại",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    if (mistakes.isNotEmpty()) {
                        Text(
                            text = "Các câu cần chú ý (${mistakes.size})",
                            color = SakuraPink,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        mistakes.forEach { (ex, userAns) ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = InkDark),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(ex.prompt, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = NotoSansJP)
                                    if (ex.contextJp.isNotBlank()) {
                                        Text(ex.contextJp, color = TextSecondary, fontSize = 13.sp, fontFamily = NotoSansJP)
                                    }
                                    Text("Bạn chọn: $userAns  ·  Đúng: ${ex.correctAnswer}", color = GoldAccent, fontSize = 12.sp)
                                    if (ex.explanation.isNotBlank()) {
                                        Text(ex.explanation, color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                val q = questions[currentIndex]
                val isListening = q.questionType == "listening"
                LaunchedEffect(q.id) {
                    if (isListening && q.speakText.isNotBlank()) {
                        delay(250)
                        TtsManager.speak(context, q.speakText, "", 1.0f)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    LinearProgressIndicator(
                        progress = { (currentIndex + 1).toFloat() / questions.size },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = GoldAccent,
                        trackColor = InkLight
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Câu ${currentIndex + 1} / ${questions.size}", color = TextSecondary, fontSize = 13.sp)
                        Text("Điểm: $score · Cần ≥ 70%", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = InkDark),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(shape = RoundedCornerShape(8.dp), color = SakuraPink.copy(alpha = 0.16f)) {
                                    val secLabel = when (q.section) {
                                        "kana" -> "Bảng chữ cái"
                                        "word" -> "Từ vựng"
                                        "kanji" -> "Kanji"
                                        "grammar" -> "Ngữ pháp"
                                        else -> q.section
                                    }
                                    Text(
                                        text = secLabel,
                                        color = SakuraPink,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                if (isListening && !answered) {
                                    Text("Nghe và chọn đáp án đúng", color = TextSecondary, fontSize = 14.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { TtsManager.speak(context, q.speakText, "", 1.0f) },
                                            colors = ButtonDefaults.buttonColors(containerColor = SakuraPink, contentColor = InkDark),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("1.0x", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { TtsManager.speak(context, q.speakText, "", 0.65f) },
                                            border = BorderStroke(1.dp, GoldAccent),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Default.SlowMotionVideo, contentDescription = null, tint = GoldAccent)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("0.65x", color = GoldAccent, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    Text(
                                        text = q.prompt,
                                        fontSize = if (q.prompt.length <= 6) 40.sp else 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        fontFamily = NotoSansJP,
                                        textAlign = TextAlign.Center
                                    )
                                    if (q.subPrompt.isNotBlank()) {
                                        Text(q.subPrompt, color = GoldAccent, fontSize = 13.sp, textAlign = TextAlign.Center, fontFamily = NotoSansJP)
                                    }
                                }

                                if (q.contextJp.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(12.dp), color = InkMedium, modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(q.contextJp, color = TextPrimary, fontSize = 16.sp, fontFamily = NotoSansJP, lineHeight = 23.sp)
                                            if (q.contextVi.isNotBlank()) {
                                                Text(q.contextVi, color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                            }
                                        }
                                    }
                                }

                                if (q.speakText.isNotBlank() && (!isListening || answered)) {
                                    TextButton(onClick = { TtsManager.speak(context, q.speakText, "", 1.0f) }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Nghe", tint = SakuraPink, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Nghe phát âm", color = SakuraPink, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        q.options.forEach { opt ->
                            val isPicked = pickedOption == opt
                            val isCorrect = opt == q.correctAnswer
                            val bg = when {
                                !answered -> InkDark
                                isCorrect -> SuccessGreen.copy(alpha = 0.25f)
                                isPicked -> ErrorRed.copy(alpha = 0.25f)
                                else -> InkDark
                            }
                            val border = when {
                                !answered -> CardBorder
                                isCorrect -> SuccessGreen
                                isPicked -> ErrorRed
                                else -> CardBorder
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                border = BorderStroke(1.2.dp, border),
                                modifier = Modifier.fillMaxWidth().clickable(enabled = !answered) {
                                    answered = true
                                    pickedOption = opt
                                    val ok = opt == q.correctAnswer
                                    SoundEffectManager.playSound(ok)
                                    if (ok) {
                                        score++
                                        combo++
                                        if (combo > bestCombo) bestCombo = combo
                                    } else {
                                        combo = 0
                                        mistakes.add(q to opt)
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(opt, color = TextPrimary, fontSize = 16.sp, fontFamily = NotoSansJP, modifier = Modifier.weight(1f))
                                    if (answered && isCorrect) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                                    else if (answered && isPicked) Icon(Icons.Default.Close, contentDescription = null, tint = ErrorRed)
                                }
                            }
                        }

                        AnimatedVisibility(visible = answered) {
                            val ok = pickedOption == q.correctAnswer
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (ok) SuccessGreen.copy(alpha = 0.14f) else ErrorRed.copy(alpha = 0.14f)
                                ),
                                border = BorderStroke(1.dp, if (ok) SuccessGreen else ErrorRed),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = if (ok) "Chính xác!" else "Chưa đúng · Đáp án: ${q.correctAnswer}",
                                        color = if (ok) SuccessGreen else ErrorRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (q.explanation.isNotBlank()) {
                                        Text(q.explanation, color = TextPrimary, fontSize = 13.sp, lineHeight = 19.sp, fontFamily = NotoSansJP)
                                    }
                                    Button(
                                        onClick = {
                                            if (currentIndex >= questions.lastIndex) isFinished = true
                                            else {
                                                currentIndex++
                                                answered = false
                                                pickedOption = null
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(46.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = InkDark),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(if (currentIndex >= questions.lastIndex) "Xem kết quả" else "Câu tiếp theo", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}
