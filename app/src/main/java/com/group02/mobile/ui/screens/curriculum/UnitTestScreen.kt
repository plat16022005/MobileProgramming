package com.group02.mobile.ui.screens.curriculum

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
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
    playerName: String = "",
    playerAvatarUrl: String = "",
    playerLevel: String = "N5",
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
    var isEndingCinematic by remember(unitId) { mutableStateOf(false) }
    var submitted by remember(unitId) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var bossLine by remember(unitId, boss) { mutableStateOf(boss.introLine) }
    val mistakes = remember(unitId) { mutableStateListOf<Pair<CurriculumExercise, String>>() }
    var skillState by remember(unitId, boss) {
        mutableStateOf(BossSkillEngine.initialBossSkillState(boss, BossSkillEngine.DEFAULT_PLAYER_MAX_HP))
    }
    var showSkillDetail by remember(unitId) { mutableStateOf(false) }
    var showBossInfoDialog by remember(unitId) { mutableStateOf(false) }
    var bossDefeatedPromptShown by remember(unitId) { mutableStateOf(false) }
    var showBossDefeatedChoiceDialog by remember(unitId) { mutableStateOf(false) }
    var battlePhase by remember(unitId) { mutableStateOf(BattlePhase.INTRO) }
    var bossAnimState by remember(unitId) { mutableStateOf(BossAnimState.IDLE) }
    var animEventId by remember(unitId) { mutableIntStateOf(0) }
    var peekStage by remember(unitId) { mutableStateOf(false) }

    fun bossHpPercent(hp: Float, maxHp: Float): Int =
        if (maxHp <= 0f) 100 else ((hp / maxHp) * 100f).roundToInt().coerceIn(0, 100)

    fun restingBossAnim(hp: Float, maxHp: Float): BossAnimState = when {
        hp <= 0.001f -> BossAnimState.DIE
        bossHpPercent(hp, maxHp) <= 30 -> BossAnimState.HURT_IDLE
        else -> BossAnimState.IDLE
    }

    fun finishWithBossClosingSpeech() {
        if (isEndingCinematic || isFinished) return
        isEndingCinematic = true
        battlePhase = BattlePhase.ACTION_CINEMATIC
        // Preserve Boss's exact remaining HP & resting state (never force-kill if HP > 0)
        val remainPct = bossHpPercent(skillState.currentHp, skillState.maxHp)
        bossAnimState = restingBossAnim(skillState.currentHp, skillState.maxHp)
        animEventId++
        bossLine = when {
            skillState.playerHp <= 0 -> "Hết sức rồi sao? Nghỉ một chút rồi quay lại phục thù ta nhé!"
            remainPct <= 30 -> boss.defeatLine
            else -> "Ta vẫn còn $remainPct% HP — hạ máu ta xuống ≤30% để chiến thắng nhé!"
        }
        scope.launch {
            delay(2400L)
            if (isEndingCinematic && !isFinished) {
                isFinished = true
                isEndingCinematic = false
            }
        }
    }

    // Boss Battle Effect States
    var hitEventId by remember(unitId) { mutableIntStateOf(0) }
    var missEventId by remember(unitId) { mutableIntStateOf(0) }
    var vfxEventId by remember(unitId) { mutableIntStateOf(0) }
    var activeVfx by remember(unitId) { mutableStateOf(BattleVfxType.NONE) }
    var playerFeedbackEventId by remember(unitId) { mutableIntStateOf(0) }
    var playerPopupText by remember(unitId) { mutableStateOf("") }
    var playerPopupColor by remember(unitId) { mutableStateOf(ErrorRed) }
    var playerFlashColor by remember(unitId) { mutableStateOf(ErrorRed) }
    var lastHitWasCrit by remember(unitId) { mutableStateOf(false) }
    var lastDamagePct by remember(unitId) { mutableIntStateOf(10) }

    val bossShakeX = remember { Animatable(0f) }
    val bossFlashAlpha = remember { Animatable(0f) }
    val slashProgress = remember { Animatable(0f) }
    val damageFloatProgress = remember { Animatable(1f) }
    val playerShakeX = remember { Animatable(0f) }
    val playerFlashAlpha = remember { Animatable(0f) }
    val playerPopupProgress = remember { Animatable(1f) }
    val vfxProgress = remember { Animatable(1f) }
    val hudDangerFlash = remember { Animatable(0f) }

    // 1. Idle Breathing + Pulsing Aura + Ambient VFX Clock
    val infiniteTransition = rememberInfiniteTransition(label = "bossIdle")
    val ambientClock by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambientClock"
    )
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

    // 4. Boss Counter-Attack Lunge & Player Shake
    LaunchedEffect(missEventId) {
        if (missEventId == 0) return@LaunchedEffect
        launch {
            playerShakeX.snapTo(0f)
            val offsets = listOf(-10f, 10f, -8f, 8f, -4f, 0f)
            for (o in offsets) {
                playerShakeX.animateTo(o, animationSpec = tween(durationMillis = 45))
            }
        }
        launch {
            hudDangerFlash.snapTo(0.55f)
            hudDangerFlash.animateTo(0f, animationSpec = tween(durationMillis = 360))
        }
    }

    // 4b. Skill Burst VFX Overlay Clock
    LaunchedEffect(vfxEventId) {
        if (vfxEventId == 0 || activeVfx == BattleVfxType.NONE) return@LaunchedEffect
        vfxProgress.snapTo(0f)
        vfxProgress.animateTo(1f, animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing))
    }

    // 4c. Player Avatar Flash & Floating Damage/Heal/Shield Popup
    LaunchedEffect(playerFeedbackEventId) {
        if (playerFeedbackEventId == 0) return@LaunchedEffect
        launch {
            playerFlashAlpha.snapTo(0.85f)
            playerFlashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 360))
        }
        launch {
            playerPopupProgress.snapTo(0f)
            playerPopupProgress.animateTo(1f, animationSpec = tween(durationMillis = 880, easing = FastOutSlowInEasing))
        }
    }

    // Boss HP is driven by the BossSkillEngine state (skills affect damage, shields, heals & counter-attacks)
    val rawBossHp = if (questions.isEmpty() || skillState.maxHp <= 0f) 1f else {
        (skillState.currentHp / skillState.maxHp).coerceIn(0f, 1f)
    }
    val isRageMode = rawBossHp in 0.001f..0.30f
    val isBossDead = questions.isNotEmpty() && skillState.currentHp <= 0.001f
    val isBossExhausted = isBossDead && !isFinished

    // Tengu per-question Wind timer (never fails the question or costs a heart when expired)
    val windTotalMs = remember(currentIndex, questions, boss.skillId) {
        if (questions.isNotEmpty() && boss.skillId == BossSkillId.TENGU_WIND_PRESSURE) {
            BossSkillEngine.tenguWindSeconds(questions[currentIndex].questionType) * 1000L
        } else {
            0L
        }
    }
    var windRemainingMs by remember(unitId, currentIndex, windTotalMs) { mutableLongStateOf(windTotalMs) }
    LaunchedEffect(unitId, currentIndex, answered, isFinished, windTotalMs, battlePhase, peekStage, showBossInfoDialog, isBossDead, showBossDefeatedChoiceDialog) {
        if (boss.skillId != BossSkillId.TENGU_WIND_PRESSURE ||
            answered || isFinished || windTotalMs <= 0L ||
            battlePhase != BattlePhase.QUESTION_OPEN || peekStage ||
            showBossInfoDialog || isBossDead || showBossDefeatedChoiceDialog
        ) {
            return@LaunchedEffect
        }
        while (windRemainingMs > 0L) {
            delay(100L)
            windRemainingMs = (windRemainingMs - 100L).coerceAtLeast(0L)
        }
    }

    // Intro & Q1 field-skill choreography (shows full center Boss before opening Question Form)
    LaunchedEffect(unitId, questions.size, boss.skillId) {
        if (questions.isNotEmpty() && !isFinished && battlePhase == BattlePhase.INTRO) {
            bossAnimState = BossAnimState.IDLE
            animEventId++
            bossLine = boss.introLine
            delay(850L)
            if (boss.skillId == BossSkillId.KAPPA_TIDE_CYCLE) {
                battlePhase = BattlePhase.SKILL_INTRO
                bossAnimState = BossAnimState.SKILL_ACTIVATE
                animEventId++
                bossLine = "Thủy Triều Lên · Kappa giảm 18% sát thương!"
                delay(700L)
                bossAnimState = restingBossAnim(skillState.currentHp, skillState.maxHp)
                animEventId++
            }
            if (battlePhase == BattlePhase.INTRO || battlePhase == BattlePhase.SKILL_INTRO) {
                battlePhase = BattlePhase.QUESTION_OPEN
            }
        }
    }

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
        isEndingCinematic = false
        submitted = false
        bossLine = boss.introLine
        mistakes.clear()
        skillState = BossSkillEngine.initialBossSkillState(boss, BossSkillEngine.DEFAULT_PLAYER_MAX_HP)
        showSkillDetail = false
        showBossInfoDialog = false
        bossDefeatedPromptShown = false
        showBossDefeatedChoiceDialog = false
        battlePhase = BattlePhase.INTRO
        bossAnimState = BossAnimState.IDLE
        animEventId++
        peekStage = false
        hitEventId = 0
        missEventId = 0
        vfxEventId = 0
        activeVfx = BattleVfxType.NONE
        playerFeedbackEventId = 0
        playerPopupText = ""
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
                            modifier = Modifier.padding(end = 4.dp)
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
                    if (!isFinished) {
                        IconButton(onClick = { showBossInfoDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Thông tin Boss",
                                tint = GoldAccent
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
                val bossRemainPct = if (questions.isEmpty()) 100 else bossHpPercent(skillState.currentHp, skillState.maxHp)
                val passed = skillState.playerHp > 0 && bossRemainPct <= 30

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
                        viewModel.submitUnitTestResult(
                            unitId = unitId,
                            score = score,
                            total = questions.size,
                            bossRemainingHpPct = bossRemainPct,
                            playerRemainingHp = skillState.playerHp
                        )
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
                                            listOf(HeroGradientStart, InkDark)
                                        } else {
                                            listOf(HeroGradientMid, InkDark)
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
                                        text = if (skillState.playerHp <= 0) {
                                            "Bạn đã cạn HP trước khi kết thúc trận đấu với ${boss.nameVi}. Giữ HP > 0 và hạ máu Boss xuống ≤30% để chiến thắng."
                                        } else {
                                            "${boss.nameVi} vẫn còn $bossRemainPct% HP. Hãy hạ máu Boss xuống ≤30% (vạch vàng) và giữ HP > 0 để chiến thắng!"
                                        },
                                        color = TextSecondary,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = InkMedium,
                                        border = BorderStroke(
                                            1.dp,
                                            if (bossRemainPct <= 30) GoldAccent.copy(alpha = 0.7f) else CardBorder
                                        )
                                    ) {
                                        Text(
                                            text = "Boss còn $bossRemainPct%",
                                            color = if (bossRemainPct <= 30) GoldAccent else NihonRedLight,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = InkMedium,
                                        border = BorderStroke(1.dp, CardBorder)
                                    ) {
                                        Text(
                                            text = "${skillState.playerHp}/${skillState.playerMaxHp} HP",
                                            color = if (skillState.playerHp > 0) SuccessGreen else ErrorRed,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = InkMedium,
                                        border = BorderStroke(1.dp, CardBorder)
                                    ) {
                                        Text(
                                            text = "Combo x$bestCombo",
                                            color = GoldAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent),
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
                    if (!answered && battlePhase == BattlePhase.QUESTION_OPEN) {
                        answered = true
                        pickedOption = userChoice
                        lastAnswerOk = ok
                        peekStage = false
                        // Immediately hide Question Form so full-body Boss & VFX play unobstructed
                        battlePhase = BattlePhase.ACTION_CINEMATIC
                        val prevComboVal = combo
                        val nextCombo = if (ok) combo + 1 else 0
                        val wasBossDeadBeforeTurn = skillState.currentHp <= 0.001f
                        val updated = BossSkillEngine.resolveTurn(
                            boss = boss,
                            state = skillState,
                            questionIndex = currentIndex,
                            totalQuestions = questions.size,
                            ok = ok,
                            prevCombo = prevComboVal,
                            newCombo = nextCombo,
                            answeredInWind = windRemainingMs > 0L
                        )

                        scope.launch {
                            // Dead Boss lock: never play HIT / ATTACK / SKILL animations after Boss died
                            if (wasBossDeadBeforeTurn) {
                                skillState = updated
                                if (ok) {
                                    score++
                                    combo = nextCombo
                                    if (combo > bestCombo) bestCombo = combo
                                    bossLine = updated.lastSkillNote.ifBlank { boss.defeatLine }
                                    SoundEffectManager.playSound(true)
                                } else {
                                    combo = 0
                                    mistakes.add(q to userChoice)
                                    bossLine = updated.lastSkillNote.ifBlank { boss.defeatLine }
                                    if (updated.lastPlayerDamageTaken > 0) wrongCount++
                                    if (updated.lastVfx != BattleVfxType.NONE) {
                                        activeVfx = updated.lastVfx
                                        vfxEventId++
                                    }
                                    if (updated.lastPlayerDamageTaken == 0 && updated.lastShieldAbsorbed > 0) {
                                        playerPopupText = "Giáp đỡ ${updated.lastShieldAbsorbed}"
                                        playerPopupColor = Color(0xFF4FC3F7)
                                        playerFlashColor = Color(0xFF4FC3F7)
                                        playerFeedbackEventId++
                                        SoundEffectManager.playSelectSound()
                                    } else {
                                        playerPopupText = "-${updated.lastPlayerDamageTaken} HP"
                                        playerPopupColor = ErrorRed
                                        playerFlashColor = ErrorRed
                                        playerFeedbackEventId++
                                        missEventId++
                                        SoundEffectManager.playSound(false)
                                    }
                                }
                                bossAnimState = BossAnimState.DIE
                                delay(420L)
                                battlePhase = BattlePhase.RESULT_SHEET
                                return@launch
                            }

                            if (ok) {
                                skillState = updated
                                score++
                                combo = nextCombo
                                if (combo > bestCombo) bestCombo = combo
                                bossLine = updated.lastSkillNote.ifBlank { boss.hitLine }
                                lastHitWasCrit = updated.lastHitWasCrit || combo >= 3
                                lastDamagePct = updated.lastHitDamagePct
                                if (updated.lastVfx != BattleVfxType.NONE) {
                                    activeVfx = updated.lastVfx
                                    vfxEventId++
                                }
                                hitEventId++
                                bossAnimState = BossAnimState.HIT
                                animEventId++

                                if (updated.lastPlayerHealedHp > 0) {
                                    playerPopupText = "+${updated.lastPlayerHealedHp} HP"
                                    playerPopupColor = SuccessGreen
                                    playerFlashColor = SuccessGreen
                                    playerFeedbackEventId++
                                    SoundEffectManager.playCollectSound()
                                } else if (updated.lastVfx == BattleVfxType.SHIBA_SHIELD_GAIN) {
                                    playerPopupText = "+${BossSkillEngine.SHIBA_SHIELD_AMOUNT} Giáp"
                                    playerPopupColor = Color(0xFF4FC3F7)
                                    playerFlashColor = Color(0xFF4FC3F7)
                                    playerFeedbackEventId++
                                    SoundEffectManager.playCollectSound()
                                } else if (updated.lastVfx == BattleVfxType.MANEKI_GOLD_RAIN ||
                                    updated.lastVfx == BattleVfxType.DARUMA_SHIELD_SHATTER
                                ) {
                                    SoundEffectManager.playCollectSound()
                                } else {
                                    SoundEffectManager.playSound(true)
                                }

                                if (updated.currentHp <= 0.001f) {
                                    delay(340L)
                                    bossAnimState = BossAnimState.DIE
                                    animEventId++
                                    bossLine = boss.defeatLine
                                    SoundEffectManager.playCollectSound()
                                    delay(880L)
                                    if (currentIndex < questions.lastIndex && updated.playerHp > 0 && !bossDefeatedPromptShown) {
                                        bossDefeatedPromptShown = true
                                        showBossDefeatedChoiceDialog = true
                                        return@launch
                                    }
                                } else if (updated.lastVfx == BattleVfxType.DARUMA_SHIELD_RAISE) {
                                    delay(420L)
                                    bossAnimState = BossAnimState.SKILL_ACTIVATE
                                    animEventId++
                                    delay(620L)
                                } else if (bossHpPercent(updated.currentHp, updated.maxHp) <= 30) {
                                    delay(420L)
                                    bossAnimState = BossAnimState.HURT_IDLE
                                    animEventId++
                                    delay(520L)
                                } else {
                                    delay(860L)
                                }
                            } else {
                                combo = 0
                                mistakes.add(q to userChoice)
                                bossLine = updated.lastSkillNote.ifBlank { boss.missLine }
                                val isSpecial = updated.lastBossBonusDamage > 0
                                bossAnimState = if (isSpecial) BossAnimState.ATTACK_SPECIAL else BossAnimState.ATTACK_NORMAL
                                animEventId++

                                // Sync impact flash/damage/VFX with Boss forward lunge
                                delay(240L)
                                skillState = updated
                                if (updated.lastPlayerDamageTaken > 0) {
                                    wrongCount++
                                }
                                if (updated.lastVfx != BattleVfxType.NONE) {
                                    activeVfx = updated.lastVfx
                                    vfxEventId++
                                }
                                if (updated.lastPlayerDamageTaken == 0 && updated.lastShieldAbsorbed > 0) {
                                    playerPopupText = "Giáp đỡ ${updated.lastShieldAbsorbed}"
                                    playerPopupColor = Color(0xFF4FC3F7)
                                    playerFlashColor = Color(0xFF4FC3F7)
                                    playerFeedbackEventId++
                                    SoundEffectManager.playSelectSound()
                                } else {
                                    playerPopupText = "-${updated.lastPlayerDamageTaken} HP"
                                    playerPopupColor = ErrorRed
                                    playerFlashColor = ErrorRed
                                    playerFeedbackEventId++
                                    missEventId++
                                    SoundEffectManager.playSound(false)
                                }
                                delay(if (isSpecial) 820L else 640L)
                            }

                            bossAnimState = restingBossAnim(updated.currentHp, updated.maxHp)
                            animEventId++
                            // Always show Result Sheet first so learner reads explanation & sees closing speech
                            battlePhase = BattlePhase.RESULT_SHEET
                        }
                    }
                }
                LaunchedEffect(q.id, battlePhase) {
                    if (battlePhase == BattlePhase.QUESTION_OPEN && isListening && q.speakText.isNotBlank()) {
                        delay(250)
                        TtsManager.speak(context, q.speakText, "", 1.0f)
                    }
                }

                // ── FULL-STAGE JRPG BOSS ARENA ─────────────────────────────
                var arenaOriginInRoot by remember { mutableStateOf(Offset.Zero) }
                var bossCenterInArena by remember { mutableStateOf<Offset?>(null) }
                var bossRadiusPx by remember { mutableFloatStateOf(0f) }
                var playerCenterInArena by remember { mutableStateOf<Offset?>(null) }
                val density = LocalDensity.current

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            if ((pos - arenaOriginInRoot).getDistance() > 0.5f) {
                                arenaOriginInRoot = pos
                            }
                        }
                ) {
                    val arenaW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val arenaH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                    val bgScale = maxOf(arenaW / 720f, arenaH / 1280f)
                    val renderedBgH = 1280f * bgScale
                    val bgTopPx = (arenaH - renderedBgH) / 2f
                    val fixedSpriteSize = minOf(236.dp, (maxHeight * 0.34f).coerceAtLeast(184.dp))
                    val spriteSizePx = with(density) { fixedSpriteSize.toPx() }
                    val footInsetPx = with(density) { 14.dp.toPx() }
                    val minTopPx = with(density) { 118.dp.toPx() }
                    val maxTopPx = (arenaH - with(density) { 94.dp.toPx() } - spriteSizePx).coerceAtLeast(minTopPx)
                    val bossTopPx = (bgTopPx + boss.groundYFraction * renderedBgH - (spriteSizePx - footInsetPx))
                        .coerceIn(minTopPx, maxTopPx)

                    // 1. Full-bleed Stage Background + Ambient Skill VFX
                    Image(
                        painter = painterResource(id = boss.arenaBgRes),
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
                                        listOf(Color(0xAA3B1118), Color(0x99220E14), Color(0xEE100B12))
                                    } else if (NihonlishThemeState.isDarkMode) {
                                        listOf(Color(0x4D120E18), Color(0x14120E18), Color(0x7A100B12))
                                    } else {
                                        listOf(Color(0x33F6F1E7), Color(0x0DF6F1E7), Color(0x55F6F1E7))
                                    }
                                )
                            )
                    )
                    BossAmbientArenaVfx(
                        boss = boss,
                        state = skillState,
                        questionIndex = currentIndex,
                        combo = combo,
                        windRemainingMs = windRemainingMs,
                        clock = ambientClock,
                        bossCenter = bossCenterInArena,
                        bossRadiusPx = bossRadiusPx,
                        playerCenter = playerCenterInArena,
                        modifier = Modifier.matchParentSize()
                    )

                    // 1b. Independent Ground-Anchored Boss Layer (never shifted by HUD/banners/notifications)
                    BossCenterStageSprite(
                        boss = boss,
                        animState = bossAnimState,
                        animEventId = animEventId,
                        bossHpFraction = rawBossHp,
                        isRageMode = isRageMode,
                        auraPulse = auraPulse,
                        breathY = bossBreathY,
                        shakeX = bossShakeX.value,
                        flashAlpha = bossFlashAlpha.value,
                        slashProgress = slashProgress.value,
                        lastHitWasCrit = lastHitWasCrit,
                        damageFloatProgress = damageFloatProgress.value,
                        lastDamagePct = lastDamagePct,
                        bannerText = "",
                        showBanner = false,
                        spriteSize = fixedSpriteSize,
                        onSpriteBoundsInRoot = { centerInRoot, radius ->
                            val rel = centerInRoot - arenaOriginInRoot
                            val prev = bossCenterInArena
                            if (prev == null || (rel - prev).getDistance() > 0.5f) {
                                bossCenterInArena = rel
                            }
                            if (kotlin.math.abs(radius - bossRadiusPx) > 0.5f) {
                                bossRadiusPx = radius
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset { IntOffset(0, bossTopPx.roundToInt()) }
                            .zIndex(2f)
                            .clickable(enabled = battlePhase == BattlePhase.INTRO || isEndingCinematic) {
                                if (isEndingCinematic) {
                                    isEndingCinematic = false
                                    isFinished = true
                                } else {
                                    battlePhase = BattlePhase.QUESTION_OPEN
                                }
                            }
                    )

                    // 2. STRICT NON-OVERLAPPING 3-ROW COLUMN (Top Boss HUD · Overlay Stage · Bottom Player HUD)
                    Column(modifier = Modifier.fillMaxSize().zIndex(5f)) {
                        // 2A. Compact Top Boss HUD (with Circular Boss Avatar + HP + Skill Strip)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = InkBlack.copy(alpha = 0.80f),
                            border = BorderStroke(
                                width = if (isRageMode || hudDangerFlash.value > 0.01f) 1.5.dp else 1.dp,
                                color = when {
                                    hudDangerFlash.value > 0.01f -> ErrorRed.copy(alpha = 0.7f)
                                    isRageMode -> Color(0xFFFF5252).copy(alpha = 0.55f + auraPulse * 0.4f)
                                    else -> GoldAccent.copy(alpha = 0.45f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    // Boss Circular Avatar (tap to open full Boss Dossier)
                                    Image(
                                        painter = painterResource(id = boss.drawableRes),
                                        contentDescription = "Xem thông tin ${boss.nameVi}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (isRageMode) 2.dp else 1.6.dp,
                                                color = if (isRageMode) Color(0xFFFF5252) else GoldAccent,
                                                shape = CircleShape
                                            )
                                            .clickable { showBossInfoDialog = true }
                                    )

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
                                                    fontFamily = NotoSansJP,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (isRageMode) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.fx_rage_flame),
                                                        contentDescription = "Cuồng nộ",
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .graphicsLayer(
                                                                scaleX = 0.9f + auraPulse * 0.25f,
                                                                scaleY = 0.9f + auraPulse * 0.25f
                                                            )
                                                    )
                                                }
                                                Text(
                                                    text = "· Hồ sơ",
                                                    color = SakuraPink.copy(alpha = 0.9f),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    modifier = Modifier.clickable { showBossInfoDialog = true }
                                                )
                                            }
                                            Text(
                                                text = if (isBossExhausted) "0 / 100 HP · Đã hạ gục" else "${(animatedBossHp * 100f).roundToInt()} / 100 HP",
                                                color = when {
                                                    isBossExhausted -> GoldAccent
                                                    isRageMode -> Color(0xFFFF5252)
                                                    else -> NihonRedLight
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        // 2-Layer Action-RPG Boss HP Bar with 30% Victory Marker
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(InkLight)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .fillMaxWidth(trailBossHp.coerceIn(0f, 1f))
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(Color(0xFFFFE082).copy(alpha = 0.85f))
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .fillMaxWidth(animatedBossHp.coerceIn(0f, 1f))
                                                    .clip(RoundedCornerShape(5.dp))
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
                                    }
                                }

                                BossSkillStatusStrip(
                                    boss = boss,
                                    state = skillState,
                                    combo = combo,
                                    questionIndex = currentIndex,
                                    windRemainingMs = windRemainingMs,
                                    windTotalMs = windTotalMs,
                                    expanded = showSkillDetail,
                                    onToggleExpand = { showSkillDetail = !showSkillDetail }
                                )
                            }
                        }

                        // 2B. Middle Overlay Stage (independent banners & Result Sheet strictly ABOVE Bottom Player HUD)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            val bannerAuraColor = when {
                                bossAnimState == BossAnimState.ATTACK_SPECIAL -> Color(0xFFFF3D00)
                                bossAnimState == BossAnimState.SKILL_ACTIVATE -> Color(0xFF4FC3F7)
                                isRageMode || rawBossHp <= 0.30f -> Color(0xFFFF3D3D)
                                else -> GoldAccent
                            }

                            // Floating JRPG speech / action banner anchored near bottom (never pushes Boss up!)
                            androidx.compose.animation.AnimatedVisibility(
                                visible = (battlePhase == BattlePhase.INTRO ||
                                    battlePhase == BattlePhase.SKILL_INTRO ||
                                    battlePhase == BattlePhase.ACTION_CINEMATIC) &&
                                    bossLine.isNotBlank(),
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = if (isEndingCinematic) 36.dp else 14.dp)
                            ) {
                                BossSpeechBanner(
                                    text = bossLine,
                                    auraColor = bannerAuraColor
                                )
                            }

                            // Unobtrusive skip hint during closing Boss speech pause
                            androidx.compose.animation.AnimatedVisibility(
                                visible = isEndingCinematic,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp)
                            ) {
                                Text(
                                    text = "Chạm vào Boss để xem tổng kết",
                                    color = TextSecondary.copy(alpha = 0.85f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            // Floating "Hiện câu hỏi" button when user peeks at the Boss
                            androidx.compose.animation.AnimatedVisibility(
                                visible = battlePhase == BattlePhase.QUESTION_OPEN && peekStage,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp)
                            ) {
                                Button(
                                    onClick = { peekStage = false },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GoldAccent,
                                        contentColor = OnAccent
                                    ),
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp)
                                ) {
                                    Text("Hiện câu hỏi", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                }
                            }

                            // Compact Result Sheet strictly inside Middle Stage — NEVER overlaps Bottom Player HUD
                            androidx.compose.animation.AnimatedVisibility(
                                visible = battlePhase == BattlePhase.RESULT_SHEET,
                                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                                exit = fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                val ok = lastAnswerOk == true
                                val defeatedPlayer = skillState.playerHp <= 0
                                val fullyBlocked = !ok && skillState.lastPlayerDamageTaken == 0 && skillState.lastShieldAbsorbed > 0
                                val cardAccent = when {
                                    ok -> SuccessGreen
                                    fullyBlocked -> Color(0xFF4FC3F7)
                                    else -> ErrorRed
                                }
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = InkDark.copy(alpha = 0.96f)),
                                    border = BorderStroke(1.3.dp, cardAccent),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = when {
                                                ok && combo >= 3 -> "Chính xác · Chuỗi $combo câu đúng!"
                                                ok -> "Chính xác!"
                                                fullyBlocked -> "Giáp đỡ trọn đòn! Đáp án: ${q.correctAnswer}"
                                                defeatedPlayer -> "Cạn HP rồi! Đáp án: ${q.correctAnswer}"
                                                skillState.lastBossBonusDamage > 0 ->
                                                    "Mất ${skillState.lastPlayerDamageTaken} HP (+${skillState.lastBossBonusDamage} chiêu Boss) · Đáp án: ${q.correctAnswer}"
                                                else ->
                                                    "Mất ${skillState.lastPlayerDamageTaken} HP · Đáp án: ${q.correctAnswer}"
                                            },
                                            color = cardAccent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (skillState.lastSkillNote.isNotBlank()) {
                                            Text(
                                                text = skillState.lastSkillNote,
                                                color = GoldAccent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = NotoSansJP
                                            )
                                        }
                                        if (q.explanation.isNotBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 76.dp)
                                                    .verticalScroll(rememberScrollState())
                                            ) {
                                                Text(
                                                    text = q.explanation,
                                                    color = TextPrimary,
                                                    fontSize = 12.sp,
                                                    lineHeight = 17.sp,
                                                    fontFamily = NotoSansJP
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                if (currentIndex >= questions.lastIndex || defeatedPlayer) {
                                                    finishWithBossClosingSpeech()
                                                } else {
                                                    val nextIdx = currentIndex + 1
                                                    currentIndex = nextIdx
                                                    answered = false
                                                    pickedOption = null
                                                    lastAnswerOk = null
                                                    peekStage = false
                                                    val tanukiFlip = boss.skillId == BossSkillId.TANUKI_LEAF_GUARD &&
                                                        BossSkillEngine.isTanukiLeafTurn(nextIdx)
                                                    val kappaFlip = boss.skillId == BossSkillId.KAPPA_TIDE_CYCLE &&
                                                        BossSkillEngine.isKappaHighTide(nextIdx) != BossSkillEngine.isKappaHighTide(nextIdx - 1)
                                                    if (!isBossDead && (tanukiFlip || kappaFlip)) {
                                                        scope.launch {
                                                            battlePhase = BattlePhase.SKILL_INTRO
                                                            bossAnimState = BossAnimState.SKILL_ACTIVATE
                                                            animEventId++
                                                            bossLine = if (tanukiFlip) {
                                                                "Tanuki dựng Lá Phép Hộ Thân!"
                                                            } else if (BossSkillEngine.isKappaHighTide(nextIdx)) {
                                                                "Thủy Triều Lên · Kappa giảm 15% sát thương!"
                                                            } else {
                                                                "Thủy Triều Rút · Lộ điểm yếu (132% ST)!"
                                                            }
                                                            delay(700L)
                                                            bossAnimState = restingBossAnim(skillState.currentHp, skillState.maxHp)
                                                            animEventId++
                                                            battlePhase = BattlePhase.QUESTION_OPEN
                                                        }
                                                    } else {
                                                        battlePhase = BattlePhase.QUESTION_OPEN
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = GoldAccent,
                                                contentColor = OnAccent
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
                        }

                        // 2C. Bottom-Pinned Player HUD (no redundant navigationBarsPadding — Scaffold innerPadding handles it!)
                        Surface(
                            color = InkDark.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.36f)),
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    val rel = coords.boundsInRoot().center - arenaOriginInRoot
                                    val prev = playerCenterInArena
                                    if (prev == null || (rel - prev).getDistance() > 0.5f) {
                                        playerCenterInArena = rel
                                    }
                                }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                PlayerBattleStatusRow(
                                    playerName = playerName,
                                    playerAvatarUrl = playerAvatarUrl,
                                    playerLevel = playerLevel,
                                    playerHp = skillState.playerHp,
                                    playerMaxHp = skillState.playerMaxHp,
                                    playerShield = skillState.playerShield,
                                    questionNumber = currentIndex + 1,
                                    totalQuestions = questions.size,
                                    shakeX = playerShakeX.value,
                                    flashAlpha = playerFlashAlpha.value,
                                    flashColor = playerFlashColor,
                                    popupText = "",
                                    popupColor = playerPopupColor,
                                    popupProgress = 1f,
                                    auraPulse = auraPulse
                                )
                            }
                        }
                    }

                    // 3. Full-Stage Skill Burst VFX Overlay
                    BossBurstVfxOverlay(
                        vfxType = activeVfx,
                        progress = vfxProgress.value,
                        bossCenter = bossCenterInArena,
                        bossRadiusPx = bossRadiusPx,
                        playerCenter = playerCenterInArena,
                        modifier = Modifier
                            .matchParentSize()
                            .zIndex(10f)
                    )

                    // 3b. Unclipped Player Floating Feedback Popup anchored above Bottom Player HUD
                    if (playerPopupProgress.value < 0.98f && playerPopupText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = InkBlack.copy(alpha = 0.92f),
                            border = BorderStroke(1.3.dp, playerPopupColor.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 86.dp)
                                .zIndex(12f)
                                .graphicsLayer(
                                    translationY = -playerPopupProgress.value * 36f,
                                    alpha = (1f - playerPopupProgress.value).coerceIn(0f, 1f)
                                )
                        ) {
                            Text(
                                text = playerPopupText,
                                color = playerPopupColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // 4. TOP-MOST Question & Answer Form Layer (zIndex 20f — strictly ABOVE Boss, VFX, and both HUDs!)
                    AnimatedVisibility(
                        visible = battlePhase == BattlePhase.QUESTION_OPEN && !peekStage,
                        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 6 }),
                        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 6 }),
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(20f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(InkBlack.copy(alpha = 0.62f))
                                .clickable(enabled = true, onClick = {})
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = InkDark.copy(alpha = 0.98f)),
                                border = BorderStroke(1.4.dp, GoldAccent.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                                    fontSize = 10.sp,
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
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = InkMedium,
                                            border = BorderStroke(1.dp, CardBorder),
                                            modifier = Modifier.clickable { peekStage = true }
                                        ) {
                                            Text(
                                                text = "Xem Boss",
                                                color = TextSecondary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    if (boss.skillId == BossSkillId.TENGU_WIND_PRESSURE && windTotalMs > 0L) {
                                        val frac = (windRemainingMs.toFloat() / windTotalMs.toFloat()).coerceIn(0f, 1f)
                                        LinearProgressIndicator(
                                            progress = { frac },
                                            color = if (frac > 0.35f) Color(0xFF64B5F6) else Color(0xFFFFB74D),
                                            trackColor = InkLight,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                        )
                                    }

                                    if (isListening && !answered) {
                                        Text("Nghe và chọn đáp án đúng", color = TextSecondary, fontSize = 14.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(
                                                onClick = { TtsManager.speak(context, q.speakText, "", 1.0f) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = SakuraPink,
                                                    contentColor = OnAccent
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
                                            fontSize = if (q.prompt.length <= 6) 36.sp else 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                            fontFamily = NotoSansJP,
                                            textAlign = TextAlign.Center
                                        )
                                        if (q.subPrompt.isNotBlank()) {
                                            Text(
                                                q.subPrompt,
                                                color = GoldAccent,
                                                fontSize = 12.sp,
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
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                if (q.questionType == "star_order") {
                                                    StarOrderTemplateText(
                                                        template = q.contextJp,
                                                        fontSize = 16.sp,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                } else {
                                                    Text(
                                                        q.contextJp,
                                                        color = TextPrimary,
                                                        fontSize = 15.sp,
                                                        fontFamily = NotoSansJP,
                                                        lineHeight = 21.sp
                                                    )
                                                }
                                                if (q.contextVi.isNotBlank()) {
                                                    Text(q.contextVi, color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                                                }
                                            }
                                        }
                                    }

                                    if (q.speakText.isNotBlank() && (!isListening || answered) &&
                                        (answered || !ExerciseSampler.shouldHidePreAnswerAudio(q.questionType))
                                    ) {
                                        TextButton(
                                            onClick = { TtsManager.speak(context, q.speakText, "", 1.0f) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Nghe",
                                                tint = SakuraPink,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Nghe phát âm", color = SakuraPink, fontSize = 12.sp)
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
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
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = InkMedium,
                                                        border = BorderStroke(1.dp, CardBorder),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable(enabled = !answered) {
                                                                submitAnswer(opt == q.correctAnswer, opt)
                                                            }
                                                    ) {
                                                        Text(
                                                            text = opt,
                                                            color = TextPrimary,
                                                            fontSize = 15.sp,
                                                            fontFamily = NotoSansJP,
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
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
            }
        }
    }

    if (showBossDefeatedChoiceDialog) {
        val remainingCount = (questions.size - (currentIndex + 1)).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = {},
            containerColor = InkDark,
            title = {
                Text(
                    text = "Boss đã bị hạ gục!",
                    color = GoldAccent,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = NotoSansJP
                )
            },
            text = {
                Text(
                    text = "${boss.nameVi} đã cạn sạch máu (0/100 HP). Bạn có muốn tiếp tục làm nốt $remainingCount câu còn lại để luyện tập thêm không?",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontFamily = NotoSansJP
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBossDefeatedChoiceDialog = false
                        isFinished = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = OnAccent
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Tổng kết ngay", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showBossDefeatedChoiceDialog = false
                        if (currentIndex < questions.lastIndex) {
                            currentIndex++
                            answered = false
                            pickedOption = null
                            lastAnswerOk = null
                            peekStage = false
                            bossAnimState = BossAnimState.DIE
                            battlePhase = BattlePhase.QUESTION_OPEN
                        } else {
                            isFinished = true
                        }
                    },
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Tiếp tục làm bài", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showBossInfoDialog) {
        BossInfoDialog(
            initialBoss = boss,
            allowBrowseAll = false,
            liveSkillState = skillState,
            liveCombo = combo,
            liveQuestionIndex = currentIndex,
            liveWindRemainingMs = windRemainingMs,
            liveTotalQuestions = questions.size.coerceAtLeast(20),
            onDismiss = { showBossInfoDialog = false }
        )
    }
}

@Composable
private fun BossSkillStatusStrip(
    boss: ChapterBossMeta,
    state: BossSkillState,
    combo: Int,
    questionIndex: Int,
    windRemainingMs: Long,
    windTotalMs: Long,
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val accentColor = when (boss.skillId) {
        BossSkillId.KITSUNE_FOXFIRE -> Color(0xFFFF7043)
        BossSkillId.TANUKI_LEAF_GUARD -> if (BossSkillEngine.isTanukiLeafTurn(questionIndex)) SuccessGreen else GoldAccent
        BossSkillId.SHIBA_COMBO_BLADE -> if (state.playerShield > 0) Color(0xFF4FC3F7) else GoldAccent
        BossSkillId.MANEKI_LUCKY_POT -> GoldAccent
        BossSkillId.TENGU_WIND_PRESSURE -> if (windRemainingMs > 0L) Color(0xFF64B5F6) else TextHint
        BossSkillId.DARUMA_UNYIELDING -> when (state.darumaPhase) {
            2 -> Color(0xFFFFB74D)
            3 -> Color(0xFFFF5252)
            else -> GoldAccent
        }
        BossSkillId.KAPPA_TIDE_CYCLE -> if (BossSkillEngine.isKappaHighTide(questionIndex)) Color(0xFF4FC3F7) else GoldAccent
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = InkBlack.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = boss.skillNameVi,
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    when (boss.skillId) {
                        BossSkillId.KITSUNE_FOXFIRE -> {
                            Text(
                                text = "Hồ Hỏa ${state.foxFireStacks}/3",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            repeat(3) { i ->
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (i < state.foxFireStacks) Color(0xFFFF7043)
                                            else Color.White.copy(alpha = 0.18f)
                                        )
                                )
                            }
                        }

                        BossSkillId.TANUKI_LEAF_GUARD -> {
                            val active = BossSkillEngine.isTanukiLeafTurn(questionIndex)
                            val wait = BossSkillEngine.turnsUntilTanukiLeaf(questionIndex)
                            Text(
                                text = if (active) "Lá Phép đang bật!" else "Lá Phép sau $wait câu",
                                color = if (active) SuccessGreen else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                            )
                        }

                        BossSkillId.SHIBA_COMBO_BLADE -> {
                            if (state.playerShield > 0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF4FC3F7).copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = "Giáp +${state.playerShield}",
                                        color = Color(0xFF4FC3F7),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            val nextPct = (BossSkillEngine.shibaMultiplier(combo + 1) * 100f).roundToInt()
                            Text(
                                text = "Nhận $nextPct% ST · ${state.shibaShieldsGranted}/2 giáp",
                                color = if (nextPct >= 125) GoldAccent else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        BossSkillId.MANEKI_LUCKY_POT -> {
                            Text(
                                text = "Hũ Vàng ${state.manekiCoins}/4",
                                color = GoldAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            repeat(4) { i ->
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (i < state.manekiCoins) GoldAccent
                                            else Color.White.copy(alpha = 0.18f)
                                        )
                                )
                            }
                        }

                        BossSkillId.TENGU_WIND_PRESSURE -> {
                            val sec = ceil(windRemainingMs / 1000.0).toInt().coerceAtLeast(0)
                            Text(
                                text = if (windRemainingMs > 0L) "Thuận Phong ${sec}s" else "Ngược Gió",
                                color = if (windRemainingMs > 0L) Color(0xFF64B5F6) else TextHint,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        BossSkillId.DARUMA_UNYIELDING -> {
                            when (state.darumaPhase) {
                                1 -> Text(
                                    text = "GĐ1: ≤70% bật khiên",
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                2 -> {
                                    Text(
                                        text = "Khiên ${state.darumaShieldStacks}/3",
                                        color = Color(0xFFFFB74D),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    repeat(3) { i ->
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(
                                                    if (i < state.darumaShieldStacks) Color(0xFFFFB74D)
                                                    else Color.White.copy(alpha = 0.18f)
                                                )
                                        )
                                    }
                                }
                                else -> Text(
                                    text = "Phá Thế (+28%)",
                                    color = Color(0xFFFF5252),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        BossSkillId.KAPPA_TIDE_CYCLE -> {
                            val high = BossSkillEngine.isKappaHighTide(questionIndex)
                            Text(
                                text = if (high) "Nước Lên (85%)" else "Nước Rút (132%)",
                                color = if (high) Color(0xFF4FC3F7) else GoldAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (boss.skillId == BossSkillId.TENGU_WIND_PRESSURE && windTotalMs > 0L) {
                val frac = (windRemainingMs.toFloat() / windTotalMs.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { frac },
                    color = if (frac > 0.35f) Color(0xFF64B5F6) else Color(0xFFFFB74D),
                    trackColor = InkLight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }

            AnimatedVisibility(visible = expanded) {
                Text(
                    text = boss.skillSummaryVi,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontFamily = NotoSansJP
                )
            }
        }
    }
}
