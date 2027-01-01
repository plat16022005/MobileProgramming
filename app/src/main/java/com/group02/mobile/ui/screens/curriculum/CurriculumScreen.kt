package com.group02.mobile.ui.screens.curriculum

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.R
import com.group02.mobile.data.model.content.CurriculumLesson
import com.group02.mobile.data.model.content.CurriculumUnit
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.CurriculumViewModel
import kotlinx.coroutines.launch

@Composable
fun ExerciseProgressRing(
    done: Int,
    total: Int,
    isCompleted: Boolean = false,
    size: Dp = 38.dp,
    strokeWidth: Dp = 3.5.dp,
    modifier: Modifier = Modifier
) {
    val safeTotal = total.coerceAtLeast(1)
    val safeDone = if (isCompleted) safeTotal else done.coerceIn(0, safeTotal)
    val targetFraction = safeDone.toFloat() / safeTotal.toFloat()
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 360),
        label = "exerciseRing"
    )
    val ringColor = when {
        isCompleted || safeDone >= safeTotal -> SuccessGreen
        safeDone > 0 -> GoldAccent
        else -> CardBorder
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = InkLight,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedFraction > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = animatedFraction * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = "$safeDone/$safeTotal",
            color = when {
                isCompleted || safeDone >= safeTotal -> SuccessGreen
                safeDone > 0 -> GoldAccent
                else -> TextSecondary
            },
            fontSize = if (size >= 44.dp) 12.sp else 10.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurriculumScreen(
    viewModel: CurriculumViewModel,
    onNavigateBack: () -> Unit,
    onLessonClick: (String) -> Unit,
    onUnitTestClick: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val units by viewModel.units.collectAsState()
    val completedIds by viewModel.completedLessonIds.collectAsState()
    val completedUnitIds by viewModel.completedUnitIds.collectAsState()
    val userGold by viewModel.userGold.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val starPrefs = remember(context) {
        context.getSharedPreferences("nihonlish_lesson_stars_prefs", Context.MODE_PRIVATE)
    }
    val currentUid = remember(completedIds, completedUnitIds) {
        runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: "guest"
    }

    fun savedPassedCountFor(lessonId: String): Int {
        return starPrefs.getString("u_${currentUid}_passed_$lessonId", "")
            .orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .size
    }

    val totalLessons = remember(units) { units.sumOf { it.lessons.size } }
    val completedCount = remember(units, completedIds) {
        units.sumOf { u -> u.lessons.count { it.id in completedIds } }
    }

    fun isUnitUnlocked(unit: CurriculumUnit): Boolean {
        if (unit.unitOrder <= 1) return true
        val prev = units.firstOrNull { it.unitOrder == unit.unitOrder - 1 } ?: return true
        return prev.id in completedUnitIds
    }

    val activeUnit = remember(units, completedUnitIds) {
        units.firstOrNull { u -> isUnitUnlocked(u) && u.id !in completedUnitIds }
            ?: units.lastOrNull()
    }

    var expandedUnitId by remember(units, completedUnitIds) {
        mutableStateOf(activeUnit?.id)
    }
    var inspectingBoss by remember { mutableStateOf<ChapterBossMeta?>(null) }
    var inspectingUnitForBattle by remember { mutableStateOf<CurriculumUnit?>(null) }

    val nextActionLabel = remember(activeUnit, completedIds, completedUnitIds) {
        val u = activeUnit ?: return@remember "Khám phá lộ trình"
        val nextLesson = u.lessons.firstOrNull { it.id !in completedIds }
        when {
            u.id in completedUnitIds -> "Xem lại Chương ${u.unitOrder}"
            nextLesson != null -> "Tiếp tục Chương ${u.unitOrder}"
            else -> "Đấu Boss Chương ${u.unitOrder}"
        }
    }

    fun handleContinueJourney() {
        val u = activeUnit ?: return
        val nextLesson = u.lessons.firstOrNull { it.id !in completedIds }
        if (u.id !in completedUnitIds && nextLesson != null) {
            onLessonClick(nextLesson.id)
        } else if (u.id !in completedUnitIds && u.lessons.isNotEmpty() && u.lessons.all { it.id in completedIds }) {
            onUnitTestClick(u.id)
        } else {
            expandedUnitId = u.id
            val idx = units.indexOfFirst { it.id == u.id }
            if (idx >= 0) {
                scope.launch { listState.animateScrollToItem(idx + 1) }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            NihonStyleTopBar(
                title = "Lộ trình học N5",
                jpCaption = "道",
                onNavigateBack = onNavigateBack,
                actions = {
                    NihonStyleFilterChip(
                        selected = false,
                        onClick = {
                            inspectingBoss = CurriculumJourneyMeta.bossFor(activeUnit?.unitOrder ?: 1)
                            inspectingUnitForBattle = null
                        },
                        label = "Boss",
                        accent = SakuraPink,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Hồ sơ Boss",
                                tint = SakuraPink,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                    Surface(
                        shape = nihonStyleChipShape(),
                        color = InkMedium,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_game_coin),
                                contentDescription = "Xu",
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$userGold",
                                color = GoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        if (isLoading && units.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = GoldAccent)
            }
            return@Scaffold
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item(key = "hero_banner") {
                JourneyHeroCard(
                    completedChapters = completedUnitIds.size,
                    totalChapters = units.size,
                    completedLessons = completedCount,
                    totalLessons = totalLessons,
                    activeChapterLabel = activeUnit?.let { "Chương ${it.unitOrder} · ${it.titleVi}" } ?: "Chương 1",
                    ctaLabel = nextActionLabel,
                    onContinue = { handleContinueJourney() }
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            itemsIndexed(units, key = { _, u -> u.id }) { index, unit ->
                val unlocked = isUnitUnlocked(unit)
                val unitPassed = unit.id in completedUnitIds
                val isLeft = index % 2 == 0
                val isLast = index == units.lastIndex
                val boss = CurriculumJourneyMeta.bossFor(unit.unitOrder)

                JourneyChapterItem(
                    unit = unit,
                    boss = boss,
                    isLeft = isLeft,
                    completedIds = completedIds,
                    passedCountLookup = ::savedPassedCountFor,
                    isUnlocked = unlocked,
                    isUnitPassed = unitPassed,
                    isActive = activeUnit?.id == unit.id && !unitPassed,
                    expanded = unlocked && expandedUnitId == unit.id,
                    onToggle = {
                        if (!unlocked) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "Đánh bại Boss Chương ${unit.unitOrder - 1} để mở khóa Chương ${unit.unitOrder}!"
                                )
                            }
                        } else {
                            expandedUnitId = if (expandedUnitId == unit.id) null else unit.id
                        }
                    },
                    onLessonClick = { lessonId ->
                        onLessonClick(lessonId)
                    },
                    onUnitTestClick = {
                        val allLessonsDone = unit.lessons.isNotEmpty() && unit.lessons.all { it.id in completedIds }
                        if (allLessonsDone || unitPassed) {
                            onUnitTestClick(unit.id)
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "Hoàn thành đủ ${unit.lessons.size} bài của Chương ${unit.unitOrder} để thách đấu ${boss.nameVi}!"
                                )
                            }
                        }
                    },
                    onBossInfoClick = {
                        val allLessonsDone = unit.lessons.isNotEmpty() && unit.lessons.all { it.id in completedIds }
                        inspectingBoss = boss
                        inspectingUnitForBattle = if (allLessonsDone || unitPassed) unit else null
                    }
                )

                if (!isLast) {
                    CurvedJourneyConnector(
                        fromLeft = isLeft,
                        isLit = unitPassed || (unlocked && activeUnit?.id == unit.id)
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    inspectingBoss?.let { bossToShow ->
        val readyUnit = inspectingUnitForBattle
        BossInfoDialog(
            initialBoss = bossToShow,
            allowBrowseAll = true,
            primaryActionLabel = if (readyUnit != null) "Vào đấu Boss" else null,
            onPrimaryAction = readyUnit?.let { u -> { onUnitTestClick(u.id) } },
            onDismiss = {
                inspectingBoss = null
                inspectingUnitForBattle = null
            }
        )
    }
}

@Composable
private fun JourneyHeroCard(
    completedChapters: Int,
    totalChapters: Int,
    completedLessons: Int,
    totalLessons: Int,
    activeChapterLabel: String,
    ctaLabel: String,
    onContinue: () -> Unit
) {
    val progress = if (totalLessons == 0) 0f else completedLessons.toFloat() / totalLessons.toFloat()

    NihonStyleCard(
        borderColor = GoldAccent.copy(alpha = 0.6f),
        accentStripeColor = NihonRedLight,
        large = true,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.journey_banner_n5),
                contentDescription = "Lộ trình học N5",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                InkBlack.copy(alpha = 0.50f),
                                InkDark.copy(alpha = 0.88f),
                                InkDark.copy(alpha = 0.96f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lộ trình học N5",
                            color = GoldAccent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = "Chương hiện tại: $activeChapterLabel",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    NihonStyleBadge(
                        text = "$completedChapters/$totalChapters Chương",
                        accent = if (totalChapters > 0 && completedChapters >= totalChapters) {
                            SuccessGreen
                        } else {
                            GoldAccent
                        }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    NihonStyleProgressBar(
                        progress = progress.coerceIn(0f, 1f),
                        color = GoldAccent,
                        trackColor = InkLight
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Đã hoàn thành $completedLessons / $totalLessons bài học",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            color = GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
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
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_game_coin),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "+25 Xu/bài · +50 Xu/Boss",
                            color = GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    NihonStyleButton(
                        onClick = onContinue,
                        containerColor = GoldAccent,
                        contentColor = OnAccent,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = ctaLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CurvedJourneyConnector(
    fromLeft: Boolean,
    isLit: Boolean
) {
    val lineColor = if (isLit) GoldAccent.copy(alpha = 0.72f) else CardBorder.copy(alpha = 0.65f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
    ) {
        val startX = if (fromLeft) size.width * 0.22f else size.width * 0.78f
        val endX = if (fromLeft) size.width * 0.78f else size.width * 0.22f
        val path = Path().apply {
            moveTo(startX, 0f)
            cubicTo(
                startX, size.height * 0.55f,
                endX, size.height * 0.45f,
                endX, size.height
            )
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(
                width = 4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JourneyChapterItem(
    unit: CurriculumUnit,
    boss: ChapterBossMeta,
    isLeft: Boolean,
    completedIds: Set<String>,
    passedCountLookup: (String) -> Int,
    isUnlocked: Boolean,
    isUnitPassed: Boolean,
    isActive: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onLessonClick: (String) -> Unit,
    onUnitTestClick: () -> Unit,
    onBossInfoClick: () -> Unit
) {
    val doneInUnit = unit.lessons.count { it.id in completedIds }
    val allLessonsDone = unit.lessons.isNotEmpty() && doneInUnit == unit.lessons.size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isUnlocked) 1f else 0.62f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (isLeft) 0.dp else 24.dp,
                    end = if (isLeft) 24.dp else 0.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NihonStyleCard(
                containerColor = if (isActive) HeroGradientStart else InkDark,
                borderColor = when {
                    isUnitPassed -> SuccessGreen.copy(alpha = 0.78f)
                    isActive -> GoldAccent
                    !isUnlocked -> CardBorder.copy(alpha = 0.45f)
                    else -> CardBorder
                },
                accentStripeColor = when {
                    isUnitPassed -> SuccessGreen
                    isActive -> GoldAccent
                    else -> CardBorder
                },
                onClick = onToggle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChapterOrderBadge(
                        unitOrder = unit.unitOrder,
                        isUnlocked = isUnlocked,
                        isPassed = isUnitPassed,
                        isActive = isActive
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        NihonStyleBadge(
                            text = "Chương ${unit.unitOrder}",
                            accent = when {
                                isUnitPassed -> SuccessGreen
                                isActive -> GoldAccent
                                else -> TextSecondary
                            }
                        )

                        Text(
                            text = unit.titleVi,
                            color = if (isUnlocked) TextPrimary else TextSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = when {
                                !isUnlocked -> "Hạ Boss Chương ${unit.unitOrder - 1} để mở khóa"
                                isUnitPassed -> "Đã vượt qua Boss · $doneInUnit/${unit.lessons.size} bài"
                                allLessonsDone -> "Sẵn sàng thách đấu ${boss.nameVi}!"
                                else -> "$doneInUnit/${unit.lessons.size} bài học"
                            },
                            color = when {
                                isUnitPassed -> SuccessGreen
                                allLessonsDone -> GoldAccent
                                !isUnlocked -> TextHint
                                else -> TextSecondary
                            },
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!isUnlocked) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Đã khóa",
                            tint = TextHint,
                            modifier = Modifier.size(18.dp)
                        )
                    } else if (isUnitPassed) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Đã vượt qua",
                            tint = SuccessGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Mở chương",
                            tint = if (isActive) GoldAccent else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = expanded) {
            NihonStyleCard(
                containerColor = InkDarkSolid,
                borderColor = when {
                    isUnitPassed -> SuccessGreen.copy(alpha = 0.65f)
                    isActive -> GoldAccent.copy(alpha = 0.72f)
                    else -> CardBorder
                },
                accentStripeColor = when {
                    isUnitPassed -> SuccessGreen
                    isActive -> GoldAccent
                    else -> CardBorder
                },
                large = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (unit.descriptionVi.isNotBlank()) {
                        Text(
                            text = unit.descriptionVi,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }

                    unit.lessons.forEach { lesson ->
                        val isDone = lesson.id in completedIds
                        val totalEx = if (lesson.kanaCount > 0) {
                            1
                        } else {
                            listOf(lesson.wordCount, lesson.kanjiCount, lesson.grammarCount)
                                .count { it > 0 }
                                .coerceAtLeast(1)
                        }
                        val doneEx = if (isDone) totalEx else passedCountLookup(lesson.id).coerceAtMost(totalEx)
                        JourneyLessonRow(
                            lesson = lesson,
                            isCompleted = isDone,
                            doneExercises = doneEx,
                            totalExercises = totalEx,
                            onClick = { onLessonClick(lesson.id) }
                        )
                    }

                    // Chapter Boss Battle Card
                    val testReady = allLessonsDone || isUnitPassed
                    val bossAvatarShape = nihonStyleAvatarShape()
                    val bossAccent = when {
                        isUnitPassed -> SuccessGreen
                        allLessonsDone -> GoldAccent
                        else -> TextHint
                    }
                    NihonStyleCard(
                        containerColor = InkDarkSolid,
                        borderColor = when {
                            isUnitPassed -> SuccessGreen.copy(alpha = 0.65f)
                            allLessonsDone -> GoldAccent
                            else -> CardBorder
                        },
                        accentStripeColor = if (isUnitPassed) SuccessGreen else GoldAccent,
                        onClick = { onUnitTestClick() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            bossAccent.copy(alpha = if (NihonlishThemeState.isDarkMode) 0.16f else 0.11f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(modifier = Modifier.size(54.dp)) {
                                    Image(
                                        painter = painterResource(id = boss.drawableRes),
                                        contentDescription = "Xem thông tin ${boss.nameVi}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(bossAvatarShape)
                                            .border(
                                                1.8.dp,
                                                if (isUnitPassed) SuccessGreen else GoldAccent.copy(alpha = 0.8f),
                                                bossAvatarShape
                                            )
                                            .clickable { onBossInfoClick() }
                                    )
                                    if (isUnitPassed) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(18.dp)
                                                .background(SuccessGreen, CircleShape)
                                                .border(1.5.dp, InkDarkSolid, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = OnAccentLight,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        itemVerticalAlignment = Alignment.CenterVertically
                                    ) {
                                        NihonStyleBadge(
                                            text = when {
                                                isUnitPassed -> "ĐÃ HẠ BOSS"
                                                allLessonsDone -> "SẴN SÀNG"
                                                else -> "BOSS CHƯƠNG ${unit.unitOrder}"
                                            },
                                            accent = bossAccent
                                        )
                                        if (!isUnitPassed) {
                                            Surface(
                                                shape = nihonStyleChipShape(),
                                                color = GoldAccent.copy(alpha = 0.12f),
                                                border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.5f))
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.ic_game_coin),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = "+50",
                                                        color = GoldAccent,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = boss.nameVi,
                                        color = TextPrimary,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Kỹ năng: ${boss.skillNameVi}",
                                        color = GoldAccent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            isUnitPassed -> "Chạm để đấu lại"
                                            allLessonsDone -> "Hạ máu Boss ≤30% để vượt Chương"
                                            else -> "Hoàn thành $doneInUnit/${unit.lessons.size} bài để thách đấu"
                                        },
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    NihonStyleIconButton(
                                        onClick = onBossInfoClick,
                                        size = 34.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = "Xem hồ sơ Boss",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    NihonStyleIconButton(
                                        onClick = onUnitTestClick,
                                        size = 34.dp,
                                        containerColor = if (testReady) {
                                            bossAccent.copy(alpha = 0.18f).compositeOver(InkDarkSolid)
                                        } else {
                                            InkMedium
                                        }
                                    ) {
                                        if (testReady) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = if (isUnitPassed) "Đấu lại" else "Vào đấu Boss",
                                                tint = bossAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = "Chưa mở khóa",
                                                tint = TextHint,
                                                modifier = Modifier.size(15.dp)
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

@Composable
private fun ChapterOrderBadge(
    unitOrder: Int,
    isUnlocked: Boolean,
    isPassed: Boolean,
    isActive: Boolean
) {
    val bgColor = when {
        isPassed -> SuccessGreen.copy(alpha = 0.2f)
        isActive -> GoldAccent.copy(alpha = 0.18f)
        !isUnlocked -> InkLight
        else -> InkMedium
    }
    val borderColor = when {
        isPassed -> SuccessGreen
        isActive -> GoldAccent
        !isUnlocked -> CardBorder.copy(alpha = 0.5f)
        else -> CardBorder
    }

    val badgeShape = nihonStyleIconShape()
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(badgeShape)
            .background(bgColor)
            .border(
                if (isPassed || isActive) 1.6.dp else 1.dp,
                borderColor,
                badgeShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!isUnlocked) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Đã khóa",
                tint = TextHint,
                modifier = Modifier.size(20.dp)
            )
        } else if (isPassed) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Đã vượt qua",
                tint = SuccessGreen,
                modifier = Modifier.size(24.dp)
            )
        } else {
            Text(
                text = "$unitOrder",
                color = if (isActive) GoldAccent else TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun JourneyLessonRow(
    lesson: CurriculumLesson,
    isCompleted: Boolean,
    doneExercises: Int,
    totalExercises: Int,
    onClick: () -> Unit
) {
    NihonStyleCard(
        containerColor = InkMedium,
        borderColor = if (isCompleted) SuccessGreen.copy(alpha = 0.55f) else CardBorder,
        accentStripeColor = if (isCompleted) SuccessGreen else null,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isCompleted) SuccessGreen else TextHint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lesson.titleVi,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = lesson.summaryVi,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontFamily = NotoSansJP,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (!isCompleted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_game_coin),
                        contentDescription = null,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "+25",
                        color = GoldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            ExerciseProgressRing(
                done = doneExercises,
                total = totalExercises,
                isCompleted = isCompleted,
                size = 36.dp,
                strokeWidth = 3.2.dp
            )
        }
    }
}
