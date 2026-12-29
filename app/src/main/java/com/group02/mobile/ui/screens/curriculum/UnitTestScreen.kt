package com.group02.mobile.ui.screens.curriculum

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.R
import com.group02.mobile.data.model.content.CurriculumExercise
import com.group02.mobile.data.repository.ExerciseSampler
import com.group02.mobile.ui.components.MatchPairsExerciseView
import com.group02.mobile.ui.components.SentenceBuildExerciseView
import com.group02.mobile.ui.components.SpeakingPracticeExerciseView
import com.group02.mobile.ui.components.StarOrderTemplateText
import com.group02.mobile.ui.components.TrueFalseExerciseView
import com.group02.mobile.ui.components.TypingInputExerciseView
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.CurriculumViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sin

private data class VictoryParticle(
    val xFraction: Float,
    val startY: Float,
    val speed: Float,
    val radius: Float,
    val driftAmp: Float,
    val phase: Float,
    val isSakura: Boolean
)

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
    val rewardGold by viewModel.lastBossRewardGold.collectAsState()
    val firstClear by viewModel.lastBossFirstClear.collectAsState()

    val unitOrder = unit?.unitOrder ?: 1
    val boss = remember(unitOrder) { CurriculumJourneyMeta.bossFor(unitOrder) }

    val requiredCorrect = remember(questions.size) {
        if (questions.isEmpty()) 1 else ceil(questions.size * 0.70).toInt().coerceAtLeast(1)
    }
    val maxHearts = remember(questions.size, requiredCorrect) {
        if (questions.isEmpty()) 3 else (questions.size - requiredCorrect).coerceAtLeast(0) + 1
    }

    var currentIndex by remember(unitId) { mutableIntStateOf(0) }
    var score by remember(unitId) { mutableIntStateOf(0) }
    var wrongCount by remember(unitId) { mutableIntStateOf(0) }
    var combo by remember(unitId) { mutableIntStateOf(0) }
    var bestCombo by remember(unitId) { mutableIntStateOf(0) }
    var answered by remember(unitId, currentIndex) { mutableStateOf(false) }
    var pickedOption by remember(unitId, currentIndex) { mutableStateOf<String?>(null) }
    var lastAnswerOk by remember(unitId, currentIndex) { mutableStateOf<Boolean?>(null) }
    var isFinished by remember(unitId) { mutableStateOf(false) }
    var submitted by remember(unitId) { mutableStateOf(false) }
    var bossLine by remember(unitId, boss) { mutableStateOf(boss.introLine) }
    val mistakes = remember(unitId) { mutableStateListOf<Pair<CurriculumExercise, String>>() }

    // Boss Battle Effect States
    var hitEventId by remember(unitId) { mutableIntStateOf(0) }
    var missEventId by remember(unitId) { mutableIntStateOf(0) }
    var lastHitWasCrit by remember(unitId) { mutableStateOf(false) }
    var lastDamagePct by remember(unitId) { mutableIntStateOf(10) }

    val bossShakeX = remember { Animatable(0f) }
    val bossFlashAlpha = remember { Animatable(0f) }
    val slashProgress = remember { Animatable(0f) }
    val damageFloatProgress = remember { Animatable(1f) }
    val bossLungeScale = remember { Animatable(1f) }
    val heartShakeX = remember { Animatable(0f) }
    val hudDangerFlash = remember { Animatable(0f) }

    // 1. Idle Breathing + Pulsing Aura
    val infiniteTransition = rememberInfiniteTransition(label = "bossIdle")
    val bossBreathY by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathY"
    )
    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraPulse"
    )

    // 2. Hit Shake + Flash + Slash Streak + Floating Damage
    LaunchedEffect(hitEventId) {
        if (hitEventId == 0) return@LaunchedEffect
        launch {
            bossShakeX.snapTo(0f)
            val offsets = listOf(-14f, 14f, -10f, 10f, -5f, 0f)
            for (o in offsets) {
                bossShakeX.animateTo(o, animationSpec = tween(durationMillis = 42))
            }
        }
        launch {
            bossFlashAlpha.snapTo(0.85f)
            bossFlashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 260))
        }
        launch {
            slashProgress.snapTo(0f)
            slashProgress.animateTo(1f, animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing))
        }
        launch {
            damageFloatProgress.snapTo(0f)
            damageFloatProgress.animateTo(1f, animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing))
        }
    }

    // 4. Boss Counter-Attack Lunge & Player Hearts Shake
    LaunchedEffect(missEventId) {
        if (missEventId == 0) return@LaunchedEffect
        launch {
            bossLungeScale.snapTo(1f)
            bossLungeScale.animateTo(1.16f, animationSpec = tween(durationMillis = 120))
            bossLungeScale.animateTo(1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
        launch {
            heartShakeX.snapTo(0f)
            val offsets = listOf(-10f, 10f, -8f, 8f, -4f, 0f)
            for (o in offsets) {
                heartShakeX.animateTo(o, animationSpec = tween(durationMillis = 45))
            }
        }
        launch {
            hudDangerFlash.snapTo(0.55f)
            hudDangerFlash.animateTo(0f, animationSpec = tween(durationMillis = 360))
        }
    }

    val heartsRemaining = (maxHearts - wrongCount).coerceAtLeast(0)
    // Boss HP drains across ALL questions (e.g. 15/15 -> 0% HP); 30% HP notch marks 70% victory threshold
    val rawBossHp = if (questions.isEmpty()) 1f else {
        (1f - score.toFloat() / questions.size.toFloat()).coerceIn(0f, 1f)
    }
    val isRageMode = rawBossHp in 0.001f..0.30f

    // 3. 2-Layer Action-RPG Boss HP Bar
    val animatedBossHp by animateFloatAsState(
        targetValue = rawBossHp,
        animationSpec = tween(durationMillis = 200),
        label = "bossHpFast"
    )
    val trailBossHp by animateFloatAsState(
        targetValue = rawBossHp,
        animationSpec = tween(durationMillis = 520, delayMillis = 220, easing = FastOutSlowInEasing),
        label = "bossHpTrail"
    )

    LaunchedEffect(unitId) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
        viewModel.clearBossRewardState()
        viewModel.loadUnitTest(unitId)
    }

    fun restart() {
        viewModel.clearBossRewardState()
        currentIndex = 0
        score = 0
        wrongCount = 0
        combo = 0
        bestCombo = 0
        answered = false
        pickedOption = null
        lastAnswerOk = null
        isFinished = false
        submitted = false
        bossLine = boss.introLine
        mistakes.clear()
        hitEventId = 0
        missEventId = 0
        lastHitWasCrit = false
        viewModel.loadUnitTest(unitId)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Đấu Boss · Chương $unitOrder",
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    if (combo >= 2 && !isFinished) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = InkMedium,
                            border = BorderStroke(
                                1.dp,
                                if (combo >= 3) GoldAccent.copy(alpha = 0.55f) else CardBorder
                            ),
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            Text(
                                text = "Chuỗi $combo",
                                color = if (combo >= 3) GoldAccent else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            }

            questions.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Chưa có bộ đề thử thách cho Chương này.", color = TextSecondary)
                }
            }

            isFinished -> {
                val pct = if (questions.isEmpty()) 0 else (score * 100) / questions.size
                val passed = score >= requiredCorrect

                // 5. Victory Chest Spring Entrance & Falling Particles
                val chestScale = remember(passed, submitted) { Animatable(if (passed) 0.6f else 1f) }

                val particles = remember {
                    List(18) { i ->
                        VictoryParticle(
                            xFraction = ((i * 37 + 13) % 100) / 100f,
                            startY = ((i * 53) % 100) / 100f,
                            speed = 0.25f + ((i * 17) % 10) * 0.04f,
                            radius = 4f + (i % 4) * 2.2f,
                            driftAmp = 14f + (i % 5) * 4f,
                            phase = i * 0.9f,
                            isSakura = i % 2 == 0
                        )
                    }
                }
                val particleClock by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 4800, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "victoryParticles"
                )

                LaunchedEffect(Unit) {
                    if (passed) {
                        launch {
                            chestScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                    if (!submitted) {
                        submitted = true
                        if (passed) {
                            SoundEffectManager.playCollectSound()
                        } else {
                            SoundEffectManager.playIncorrectSound()
                        }
                        viewModel.submitUnitTestResult(unitId, score, questions.size)
                    }
                }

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
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = InkDark),
                        border = BorderStroke(1.8.dp, if (passed) GoldAccent else ErrorRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        if (passed) {
                                            listOf(Color(0xFF2B1C22), InkDark)
                                        } else {
                                            listOf(Color(0xFF291418), InkDark)
                                        }
                                    )
                                )
                        ) {
                            if (passed) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    particles.forEach { p ->
                                        val progressY = (p.startY + particleClock * p.speed * 2.2f) % 1f
                                        val py = progressY * size.height
                                        val px = p.xFraction * size.width +
                                            sin((particleClock * 6.283f + p.phase).toDouble()).toFloat() * p.driftAmp
                                        val alpha = (1f - progressY * 0.65f).coerceIn(0.15f, 0.72f)
                                        drawCircle(
                                            color = if (p.isSakura) {
                                                SakuraPink.copy(alpha = alpha * 0.75f)
                                            } else {
                                                GoldAccent.copy(alpha = alpha * 0.85f)
                                            },
                                            radius = p.radius,
                                            center = Offset(px.coerceIn(0f, size.width), py)
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (passed) {
                                    Image(
                                        painter = painterResource(id = R.drawable.victory_chest_seal),
                                        contentDescription = "Rương chiến thắng",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(144.dp)
                                            .graphicsLayer(
                                                scaleX = chestScale.value,
                                                scaleY = chestScale.value
                                            )
                                            .clip(RoundedCornerShape(22.dp))
                                            .border(2.dp, GoldAccent.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
                                    )
                                    Text(
                                        text = "CHIẾN THẮNG!",
                                        color = GoldAccent,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = boss.defeatLine,
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = boss.drawableRes),
                                        contentDescription = boss.nameVi,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, ErrorRed, CircleShape)
                                    )
                                    Text(
                                        text = "CHƯA VƯỢT QUA CHƯƠNG",
                                        color = ErrorRed,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Bạn hết tim trước khi hạ ${boss.nameVi}. Cần đúng tối thiểu $requiredCorrect/${questions.size} câu (≥70%).",
                                        color = TextSecondary,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = InkMedium,
                                        border = BorderStroke(1.dp, CardBorder)
                                    ) {
                                        Text(
                                            text = "$pct% · $score/${questions.size}",
                                            color = if (passed) SuccessGreen else TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = InkMedium,
                                        border = BorderStroke(1.dp, CardBorder)
                                    ) {
                                        Text(
                                            text = "Combo max: x$bestCombo",
                                            color = GoldAccent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                if (passed && rewardGold > 0 && firstClear) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = GoldAccent.copy(alpha = 0.2f),
                                        border = BorderStroke(1.2.dp, GoldAccent)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_game_coin),
                                                contentDescription = "Xu thưởng",
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = "+$rewardGold Xu thưởng vượt Chương!",
                                                color = GoldAccent,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }

                                if (passed) {
                                    Text(
                                        text = "Đã mở khóa Chương ${unitOrder + 1}",
                                        color = SakuraPink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    if (!passed) {
                        Button(
                            onClick = { restart() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = InkDark),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Thách đấu lại", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                    Button(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (passed) SuccessGreen else InkDark,
                            contentColor = if (passed) InkDark else SakuraPink
                        ),
                        border = if (!passed) BorderStroke(1.dp, SakuraPink) else null,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (passed) "Tiếp tục hành trình" else "Quay lại ôn tập",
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
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        ex.prompt,
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP
                                    )
                                    if (ex.contextJp.isNotBlank()) {
                                        Text(ex.contextJp, color = TextSecondary, fontSize = 13.sp, fontFamily = NotoSansJP)
                                    }
                                    Text(
                                        "Bạn chọn: $userAns  ·  Đúng: ${ex.correctAnswer}",
                                        color = GoldAccent,
                                        fontSize = 12.sp
                                    )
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
                val isListening = ExerciseSampler.isListeningType(q.questionType)
                val submitAnswer: (Boolean, String) -> Unit = { ok, userChoice ->
                    if (!answered) {
                        answered = true
                        pickedOption = userChoice
                        lastAnswerOk = ok
                        if (ok) {
                            score++
                            combo++
                            if (combo > bestCombo) bestCombo = combo
                            bossLine = boss.hitLine
                            lastHitWasCrit = combo >= 3
                            lastDamagePct = (100f / questions.size.toFloat()).roundToInt().coerceAtLeast(1)
                            hitEventId++
                            SoundEffectManager.playSound(true)
                        } else {
                            combo = 0
                            wrongCount++
                            bossLine = boss.missLine
                            mistakes.add(q to userChoice)
                            missEventId++
                            SoundEffectManager.playSound(false)
                        }
                    }
                }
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
                    // ── Animated Boss Battle Arena HUD ─────────────────
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                width = if (isRageMode || hudDangerFlash.value > 0.01f) 1.6.dp else 1.1.dp,
                                color = when {
                                    hudDangerFlash.value > 0.01f -> ErrorRed.copy(alpha = 0.5f + hudDangerFlash.value * 0.5f)
                                    isRageMode -> Color(0xFFFF5252).copy(alpha = 0.5f + auraPulse * 0.5f)
                                    else -> GoldAccent.copy(alpha = 0.45f)
                                },
                                shape = RoundedCornerShape(18.dp)
                            )
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.boss_arena_bg),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        if (hudDangerFlash.value > 0.01f) {
                                            listOf(Color(0xBB3B1118), Color(0xDD220E14))
                                        } else {
                                            listOf(Color(0x99120E18), Color(0xCC120E18), Color(0xE6120E18))
                                        }
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Boss Portrait with Idle Breathing, Rage Aura, Shake, Flash, Slash & Floating Damage
                                Box(
                                    modifier = Modifier.size(66.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Pulsing outer aura
                                    Box(
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    colors = if (isRageMode) {
                                                        listOf(
                                                            Color(0xFFFF3D3D).copy(alpha = 0.48f * auraPulse),
                                                            Color.Transparent
                                                        )
                                                    } else {
                                                        listOf(
                                                            GoldAccent.copy(alpha = 0.30f * auraPulse),
                                                            Color.Transparent
                                                        )
                                                    }
                                                )
                                            )
                                    )

                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .graphicsLayer(
                                                translationX = bossShakeX.value,
                                                translationY = bossBreathY,
                                                scaleX = bossLungeScale.value,
                                                scaleY = bossLungeScale.value
                                            )
                                    ) {
                                        Image(
                                            painter = painterResource(id = boss.drawableRes),
                                            contentDescription = boss.nameVi,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .border(
                                                    width = if (isRageMode) 2.2.dp else 1.8.dp,
                                                    color = when {
                                                        bossFlashAlpha.value > 0.1f -> Color.White
                                                        isRageMode -> Color(0xFFFF5252)
                                                        answered && pickedOption == q.correctAnswer -> SuccessGreen
                                                        else -> GoldAccent
                                                    },
                                                    shape = CircleShape
                                                )
                                        )

                                        // Hit flash overlay
                                        if (bossFlashAlpha.value > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                                    .background(
                                                        (if (lastHitWasCrit) GoldAccent else Color.White)
                                                            .copy(alpha = bossFlashAlpha.value * 0.65f)
                                                    )
                                            )
                                        }

                                        // Custom Animated Sword Slash Sprite Effect
                                        if (slashProgress.value > 0.01f && slashProgress.value < 0.99f) {
                                            val p = slashProgress.value
                                            val slashAlpha = (1f - p * 0.85f).coerceIn(0f, 1f)
                                            Image(
                                                painter = painterResource(id = R.drawable.fx_slash_crit),
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer(
                                                        scaleX = 0.7f + p * 0.85f,
                                                        scaleY = 0.7f + p * 0.85f,
                                                        rotationZ = -18f + p * 28f,
                                                        alpha = slashAlpha
                                                    )
                                            )
                                            if (lastHitWasCrit) {
                                                Image(
                                                    painter = painterResource(id = R.drawable.fx_slash_crit),
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .graphicsLayer(
                                                            scaleX = -(0.7f + p * 0.85f),
                                                            scaleY = 0.7f + p * 0.85f,
                                                            rotationZ = 22f - p * 24f,
                                                            alpha = slashAlpha * 0.9f
                                                        )
                                                )
                                            }
                                        }
                                    }

                                    // Floating Damage Text
                                    if (damageFloatProgress.value < 0.98f) {
                                        val dpVal = damageFloatProgress.value
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = InkBlack.copy(alpha = 0.84f),
                                            border = BorderStroke(
                                                1.dp,
                                                if (lastHitWasCrit) GoldAccent.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.25f)
                                            ),
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .graphicsLayer(
                                                    translationY = -8f - dpVal * 28f,
                                                    alpha = (1f - dpVal).coerceIn(0f, 1f)
                                                )
                                        ) {
                                            Text(
                                                text = "-$lastDamagePct%",
                                                color = if (lastHitWasCrit) GoldAccent else TextPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "${boss.nameVi} · ${boss.titleJp}",
                                                color = if (isRageMode) Color(0xFFFF7A7A) else GoldAccent,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = NotoSansJP
                                            )
                                            if (isRageMode) {
                                                Image(
                                                    painter = painterResource(id = R.drawable.fx_rage_flame),
                                                    contentDescription = "Cuồng nộ",
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .graphicsLayer(
                                                            scaleX = 0.9f + auraPulse * 0.25f,
                                                            scaleY = 0.9f + auraPulse * 0.25f
                                                        )
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${(animatedBossHp * 100).toInt()}% HP",
                                            color = if (isRageMode) Color(0xFFFF5252) else NihonRedLight,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    // 2-Layer Action-RPG HP Bar with 30% Victory Threshold Marker (70% Pass)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(12.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White.copy(alpha = 0.15f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(trailBossHp.coerceIn(0f, 1f))
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFFFFE082).copy(alpha = 0.85f))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(animatedBossHp.coerceIn(0f, 1f))
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        if (isRageMode) {
                                                            listOf(Color(0xFFFF1744), Color(0xFFFF6E40))
                                                        } else {
                                                            listOf(NihonRed, NihonRedLight)
                                                        }
                                                    )
                                                )
                                        )
                                        // Gold victory marker at 30% HP (reached once 70% of questions are correct)
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val markX = size.width * 0.30f
                                            drawLine(
                                                color = GoldAccent,
                                                start = Offset(markX, 0f),
                                                end = Offset(markX, size.height),
                                                strokeWidth = 3f,
                                                cap = StrokeCap.Round
                                            )
                                        }
                                    }

                                    Text(
                                        text = bossLine,
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 2
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.graphicsLayer(translationX = heartShakeX.value)
                                ) {
                                    val visibleHearts = maxHearts.coerceAtMost(7)
                                    val ratio = if (maxHearts <= 7) heartsRemaining else {
                                        ceil(heartsRemaining.toFloat() / maxHearts.toFloat() * 7f).toInt()
                                    }
                                    for (i in 1..visibleHearts) {
                                        val alive = i <= ratio
                                        Image(
                                            painter = painterResource(
                                                id = if (alive) R.drawable.ic_battle_heart_full else R.drawable.ic_battle_heart_broken
                                            ),
                                            contentDescription = null,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "$heartsRemaining/$maxHearts tim",
                                        color = if (heartsRemaining <= 1) ErrorRed else TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Text(
                                    text = "Câu ${currentIndex + 1}/${questions.size}",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // ── Question & Options ─────────────────────────────
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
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
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SakuraPink.copy(alpha = 0.16f)
                                    ) {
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
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = GoldAccent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = ExerciseSampler.questionTypeLabel(q.questionType, q.section),
                                            color = GoldAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                if (isListening && !answered) {
                                    Text("Nghe và chọn đáp án đúng", color = TextSecondary, fontSize = 14.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { TtsManager.speak(context, q.speakText, "", 1.0f) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SakuraPink,
                                                contentColor = InkDark
                                            ),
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
                                        Text(
                                            q.subPrompt,
                                            color = GoldAccent,
                                            fontSize = 13.sp,
                                            textAlign = TextAlign.Center,
                                            fontFamily = NotoSansJP
                                        )
                                    }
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
                                            if (q.questionType == "star_order") {
                                                StarOrderTemplateText(
                                                    template = q.contextJp,
                                                    fontSize = 17.sp,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            } else {
                                                Text(
                                                    q.contextJp,
                                                    color = TextPrimary,
                                                    fontSize = 16.sp,
                                                    fontFamily = NotoSansJP,
                                                    lineHeight = 23.sp
                                                )
                                            }
                                            if (q.contextVi.isNotBlank()) {
                                                Text(q.contextVi, color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                                            }
                                        }
                                    }
                                }

                                if (q.speakText.isNotBlank() && (!isListening || answered) &&
                                    (answered || !ExerciseSampler.shouldHidePreAnswerAudio(q.questionType))
                                ) {
                                    TextButton(onClick = { TtsManager.speak(context, q.speakText, "", 1.0f) }) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Nghe",
                                            tint = SakuraPink,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Nghe phát âm", color = SakuraPink, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        when (q.questionType) {
                            "sentence_build" -> SentenceBuildExerciseView(
                                exercise = q,
                                isAnswered = answered,
                                onSubmit = { ok, ans -> submitAnswer(ok, ans) }
                            )
                            "match_pairs" -> MatchPairsExerciseView(
                                exercise = q,
                                isAnswered = answered,
                                onSubmit = { ok, ans -> submitAnswer(ok, ans) }
                            )
                            "speaking_practice" -> SpeakingPracticeExerciseView(
                                exercise = q,
                                isAnswered = answered,
                                onSubmit = { ok, ans -> submitAnswer(ok, ans) }
                            )
                            "typing_input" -> TypingInputExerciseView(
                                exercise = q,
                                isAnswered = answered,
                                onSubmit = { ok, ans -> submitAnswer(ok, ans) }
                            )
                            "true_false" -> TrueFalseExerciseView(
                                exercise = q,
                                selectedOption = pickedOption,
                                isAnswered = answered,
                                onSelect = { opt -> submitAnswer(opt == q.correctAnswer, opt) }
                            )
                            else -> {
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
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !answered) {
                                                submitAnswer(opt == q.correctAnswer, opt)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                opt,
                                                color = TextPrimary,
                                                fontSize = 16.sp,
                                                fontFamily = NotoSansJP,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (answered && isCorrect) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen)
                                            } else if (answered && isPicked) {
                                                Icon(Icons.Default.Close, contentDescription = null, tint = ErrorRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = answered) {
                            val ok = lastAnswerOk == true
                            val defeatedPlayer = heartsRemaining <= 0
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (ok) SuccessGreen.copy(alpha = 0.14f) else ErrorRed.copy(alpha = 0.14f)
                                ),
                                border = BorderStroke(1.dp, if (ok) SuccessGreen else ErrorRed),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = when {
                                            ok && combo >= 3 -> "Chính xác · Chuỗi $combo câu đúng liên tiếp!"
                                            ok -> "Chính xác!"
                                            defeatedPlayer -> "Hết tim rồi! Đáp án đúng: ${q.correctAnswer}"
                                            else -> "Mất 1 tim · Đáp án đúng: ${q.correctAnswer}"
                                        },
                                        color = if (ok) SuccessGreen else ErrorRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (q.explanation.isNotBlank()) {
                                        Text(
                                            q.explanation,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            fontFamily = NotoSansJP
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            if (currentIndex >= questions.lastIndex || defeatedPlayer) {
                                                isFinished = true
                                            } else {
                                                currentIndex++
                                                answered = false
                                                pickedOption = null
                                                lastAnswerOk = null
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GoldAccent,
                                            contentColor = InkDark
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = if (currentIndex >= questions.lastIndex || defeatedPlayer) {
                                                "Xem kết quả trận đấu"
                                            } else {
                                                "Ra đòn tiếp theo"
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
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
