package com.group02.mobile.ui.screens.alphabet

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.alphabet.KanjiCompound
import com.group02.mobile.data.model.alphabet.KanjiDetail
import com.group02.mobile.data.model.alphabet.KanjiPracticeMode
import com.group02.mobile.data.model.alphabet.KanjiSrsState
import com.group02.mobile.data.repository.DashboardRepository
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.KanjiViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanjiPracticeScreen(
    initialLevel: String? = null,
    initialMode: KanjiPracticeMode = KanjiPracticeMode.SRS_FLASHCARD,
    focusKanji: String? = null,
    viewModel: KanjiViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit
) {
    val context = LocalContext.current
    val kanjiDetails by viewModel.kanjiDetails.collectAsState()
    val learnedMap by viewModel.learnedKanjiMap.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var activeMode by remember(initialMode) { mutableStateOf(initialMode) }

    LaunchedEffect(initialLevel) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
        viewModel.fetchAllKanji(initialLevel)
    }

    val pool = remember(kanjiDetails, initialLevel, focusKanji) {
        val base = viewModel.getPracticePool(initialLevel, null)
        if (base.isNotEmpty()) base else kanjiDetails
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            NihonStyleTopBar(
                title = if (activeMode == KanjiPracticeMode.SRS_FLASHCARD) "Ôn tập Kanji" else "Luyện tập Kanji",
                jpCaption = if (activeMode == KanjiPracticeMode.SRS_FLASHCARD) "復習" else "漢字",
                onNavigateBack = onNavigateBack
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KanjiPracticeMode.entries.forEach { mode ->
                    val selected = activeMode == mode
                    NihonStyleFilterChip(
                        selected = selected,
                        onClick = { activeMode = mode },
                        label = mode.label,
                        accent = NihonRedLight
                    )
                }
            }

            if (isLoading && pool.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    NihonStyleCard(
                        containerColor = InkDarkSolid,
                        borderColor = GoldAccent.copy(alpha = 0.5f),
                        accentStripeColor = GoldAccent,
                        large = true
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 36.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = GoldAccent)
                            Text(
                                text = "Đang tải thẻ Kanji...",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = NotoSansJP
                            )
                        }
                    }
                }
            } else if (pool.size < 4) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    NihonStyleCard(
                        containerColor = InkDarkSolid,
                        borderColor = CardBorder,
                        accentStripeColor = GoldAccent
                    ) {
                        Text(
                            text = "Cần tải ít nhất 4 chữ Kanji để bắt đầu luyện tập.",
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            fontFamily = NotoSansJP,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                when (activeMode) {
                    KanjiPracticeMode.SRS_FLASHCARD -> {
                        SrsFlashcardTab(
                            pool = pool,
                            learnedMap = learnedMap,
                            viewModel = viewModel,
                            onOpenDetail = onNavigateToDetail
                        )
                    }
                    KanjiPracticeMode.MEANING_QUIZ -> MeaningHanVietQuizTab(pool = pool)
                    KanjiPracticeMode.COMPOUND_QUIZ -> CompoundContextQuizTab(pool = pool)
                    KanjiPracticeMode.CONFUSABLE_DRILL -> {
                        ConfusableTwinsDrillTab(
                            pool = pool,
                            focusKanji = focusKanji,
                            viewModel = viewModel,
                            onOpenDetail = onNavigateToDetail
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SrsFlashcardTab(
    pool: List<KanjiDetail>,
    learnedMap: Map<String, KanjiSrsState>,
    viewModel: KanjiViewModel,
    onOpenDetail: (String) -> Unit
) {
    val context = LocalContext.current
    var reversePrompt by remember { mutableStateOf(true) }
    var isFlipped by remember { mutableStateOf(false) }

    val deck = remember { mutableStateListOf<KanjiDetail>() }
    var doneCount by remember { mutableIntStateOf(0) }
    var initialTotal by remember { mutableIntStateOf(0) }
    var isDueSession by remember { mutableStateOf(false) }
    var seededFromLearnedMap by remember { mutableStateOf(false) }

    LaunchedEffect(pool, learnedMap.size) {
        val shouldSeed = (deck.isEmpty() && doneCount == 0) ||
            (doneCount == 0 && !seededFromLearnedMap && learnedMap.isNotEmpty())
        if (shouldSeed && pool.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val due = pool.filter {
                val s = learnedMap[it.kanji]
                s != null && !s.isMastered && s.nextReviewTime <= now
            }.shuffled()
            val unlearned = pool.filter { !learnedMap.containsKey(it.kanji) }.shuffled()
            val initial = when {
                due.isNotEmpty() -> due
                unlearned.isNotEmpty() -> unlearned.take(12)
                else -> pool.shuffled().take(12)
            }
            deck.clear()
            deck.addAll(initial)
            initialTotal = initial.size
            isDueSession = due.isNotEmpty()
            isFlipped = false
            if (learnedMap.isNotEmpty()) {
                seededFromLearnedMap = true
            }
        }
    }

    val masteredCount = remember(learnedMap) {
        learnedMap.values.count { it.isMastered }
    }
    val totalForBar = initialTotal.coerceAtLeast(deck.size + doneCount).coerceAtLeast(1)
    val progress = (doneCount.toFloat() / totalForBar.toFloat()).coerceIn(0f, 1f)

    val current = deck.firstOrNull()
    if (current == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
        ) {
            NihonResultSummaryCard(
                outcome = NihonResultOutcome.VICTORY,
                badgeText = "完了 · HOÀN THÀNH ÔN THẺ",
                title = "Hoàn thành phiên ôn tập!",
                subtitle = "Tuyệt vời! Bạn đã ôn xong $doneCount chữ Kanji trong lượt này.",
                stats = listOf(
                    NihonResultStat(
                        label = "Đã ôn phiên này",
                        value = "$doneCount chữ",
                        valueColor = SuccessGreen
                    ),
                    NihonResultStat(
                        label = "Tổng thuộc lòng",
                        value = "$masteredCount chữ",
                        valueColor = GoldAccent
                    )
                ),
                emblem = {
                    NihonAccuracyRing(
                        pct = 100,
                        subtitle = "$doneCount chữ"
                    )
                }
            )
            NihonStyleButton(
                onClick = {
                    val nextBatch = pool.shuffled().take(12)
                    doneCount = 0
                    isFlipped = false
                    isDueSession = false
                    initialTotal = nextBatch.size
                    deck.clear()
                    deck.addAll(nextBatch)
                },
                containerColor = NihonRedLight,
                contentColor = OnAccentLight,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Học thêm 12 thẻ mới", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
        return
    }

    val srs = learnedMap[current.kanji]
    val curRep = srs?.repetition ?: 0
    val curInterval = srs?.interval ?: 1
    val curEase = srs?.easeFactor ?: 2.5f
    var showHint by remember(current.kanji, reversePrompt) { mutableStateOf(false) }

    val primaryCompound = current.compounds.firstOrNull()
    val speakTarget = primaryCompound?.word ?: current.kanji
    val speakReading = primaryCompound?.reading
        ?: current.kunReadings.firstOrNull()?.replace(".", "")
        ?: current.onReadings.firstOrNull()
        ?: ""

    val rotY by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 380),
        label = "kanjiSrsFlip"
    )
    val frontVisible = rotY <= 90f
    val cardAccent = if (frontVisible) GoldAccent else SakuraPink

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Session HUD Card
        NihonStyleCard(
            containerColor = InkDarkSolid,
            borderColor = CardBorder,
            accentStripeColor = GoldAccent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    KanjiHudStat(
                        label = "Còn lại",
                        value = "${deck.size}",
                        valueColor = SakuraPink,
                        modifier = Modifier.weight(1f)
                    )
                    KanjiHudStat(
                        label = "Đã ôn",
                        value = "$doneCount",
                        valueColor = SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                    KanjiHudStat(
                        label = "Thuộc lòng",
                        value = "$masteredCount",
                        valueColor = GoldAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
                NihonStyleProgressBar(
                    progress = progress,
                    color = GoldAccent,
                    trackColor = InkLight,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NihonStyleBadge(
                        text = if (isDueSession) "ĐẾN HẠN ÔN" else "LUYỆN THÊM",
                        accent = if (isDueSession) NihonRedLight else AizomeIndigo
                    )
                    Surface(
                        shape = nihonStyleChipShape(),
                        color = InkMedium,
                        border = BorderStroke(0.8.dp, SakuraPink.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable {
                            reversePrompt = !reversePrompt
                            isFlipped = false
                            SoundEffectManager.playButtonClickSound()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = SakuraPink,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (reversePrompt) "Nghĩa → Kanji" else "Kanji → Nghĩa",
                                color = SakuraPink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 2. Stacked 3D Flashcard Deck
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (deck.size >= 2) {
                Surface(
                    shape = nihonStyleShape(true),
                    color = InkMedium,
                    border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 0.dp)
                ) {}
            }

            val waveColor = cardAccent.copy(alpha = 0.06f)
            NihonStyleCard(
                large = true,
                containerColor = InkDarkSolid,
                borderColor = cardAccent.copy(alpha = 0.7f),
                accentStripeColor = cardAccent,
                onClick = {
                    isFlipped = !isFlipped
                    SoundEffectManager.playCardFlipSound()
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 10.dp)
                    .graphicsLayer {
                        rotationY = rotY
                        cameraDistance = 14f * density
                    }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Subtle Japanese concentric wave watermark
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val center = Offset(size.width / 2f, size.height * 0.5f)
                        val baseR = size.minDimension * 0.24f
                        for (i in 1..3) {
                            drawCircle(
                                color = waveColor,
                                radius = baseR * i * 0.78f,
                                center = center,
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                        }
                    }

                    if (frontVisible) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Front Top Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (current.jlpt != null) {
                                        NihonStyleBadge(
                                            text = "N${current.jlpt}",
                                            accent = GoldAccent
                                        )
                                    }
                                    NihonStyleBadge(
                                        text = if (curRep == 0) "Mới học" else "Ôn lần ${curRep + 1}",
                                        accent = SakuraPink
                                    )
                                    if (current.strokeCount != null) {
                                        NihonStyleBadge(
                                            text = "${current.strokeCount} nét",
                                            accent = AizomeIndigo
                                        )
                                    }
                                }

                                if (!reversePrompt) {
                                    NihonStyleIconButton(
                                        onClick = { TtsManager.speak(context, speakTarget, speakReading, 1.0f) },
                                        size = 36.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Nghe phát âm",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                } else {
                                    NihonStyleIconButton(
                                        onClick = {
                                            reversePrompt = false
                                            isFlipped = false
                                            SoundEffectManager.playButtonClickSound()
                                        },
                                        size = 36.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SwapHoriz,
                                            contentDescription = "Đổi chiều thẻ",
                                            tint = SakuraPink,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }

                            // Front Center Prompt + Radical Hint
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                if (reversePrompt) {
                                    Text(
                                        text = "NHỚ LẠI CHỮ KANJI",
                                        color = TextHint,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP
                                    )
                                    if (current.hanViet.isNotBlank()) {
                                        Text(
                                            text = current.hanViet,
                                            color = GoldAccent,
                                            fontSize = 36.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = NotoSansJP,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Text(
                                        text = current.meanings.joinToString(" • "),
                                        color = TextPrimary,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 28.sp
                                    )
                                } else {
                                    Text(
                                        text = current.kanji,
                                        color = TextPrimary,
                                        fontSize = 88.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                if (current.radicals.isNotEmpty()) {
                                    if (showHint) {
                                        Surface(
                                            shape = nihonStyleShape(false),
                                            color = GoldAccent.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
                                        ) {
                                            Text(
                                                text = "Bộ thủ: ${current.radicals.joinToString(" + ")}",
                                                color = GoldAccent,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NotoSansJP,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                            )
                                        }
                                    } else {
                                        NihonStyleFilterChip(
                                            selected = false,
                                            onClick = { showHint = true },
                                            label = "Gợi ý bộ thủ",
                                            accent = GoldAccent
                                        )
                                    }
                                }
                            }

                            // Front Bottom Hint Pill
                            Surface(
                                shape = nihonStyleChipShape(),
                                color = InkMedium,
                                border = BorderStroke(0.8.dp, CardBorder.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "Chạm vào thẻ để lật xem đáp án",
                                    color = TextSecondary,
                                    fontSize = 11.5.sp,
                                    fontFamily = NotoSansJP,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    } else {
                        // Back Side (counter-rotated)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationY = 180f }
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Back Top Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    NihonStyleBadge(
                                        text = "ĐÁP ÁN",
                                        accent = SakuraPink
                                    )
                                    if (current.jlpt != null) {
                                        NihonStyleBadge(
                                            text = "N${current.jlpt}",
                                            accent = GoldAccent
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    NihonStyleIconButton(
                                        onClick = { TtsManager.speak(context, speakTarget, speakReading, 1.0f) },
                                        size = 36.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Nghe phát âm",
                                            tint = SakuraPink,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    NihonStyleIconButton(
                                        onClick = { TtsManager.speak(context, speakTarget, speakReading, 0.7f) },
                                        size = 36.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SlowMotionVideo,
                                            contentDescription = "Nghe chậm",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            // Scrollable Answer Body
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = current.kanji,
                                        fontSize = 58.sp,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP
                                    )
                                    if (current.hanViet.isNotBlank()) {
                                        Text(
                                            text = current.hanViet,
                                            fontSize = 20.sp,
                                            color = GoldAccent,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = NotoSansJP
                                        )
                                    }
                                }

                                Surface(
                                    shape = nihonStyleShape(false),
                                    color = InkMedium,
                                    border = BorderStroke(1.dp, SakuraPink.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "NGHĨA TIẾNG VIỆT",
                                            color = SakuraPink,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = current.meanings.joinToString(" • "),
                                            fontSize = 16.sp,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = NotoSansJP,
                                            textAlign = TextAlign.Center,
                                            lineHeight = 22.sp
                                        )
                                    }
                                }

                                if (current.onReadings.isNotEmpty() || current.kunReadings.isNotEmpty()) {
                                    Surface(
                                        shape = nihonStyleShape(false),
                                        color = InkMedium,
                                        border = BorderStroke(0.9.dp, GoldAccent.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 9.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (current.onReadings.isNotEmpty()) {
                                                Text(
                                                    text = "Âm On: ${current.onReadings.take(4).joinToString(" · ")}",
                                                    color = GoldAccent,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = NotoSansJP
                                                )
                                            }
                                            if (current.kunReadings.isNotEmpty()) {
                                                Text(
                                                    text = "Âm Kun: ${current.kunReadings.take(4).joinToString(" · ")}",
                                                    color = SakuraPink,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = NotoSansJP
                                                )
                                            }
                                        }
                                    }
                                }

                                if (current.mnemonic.isNotBlank()) {
                                    Surface(
                                        shape = nihonStyleShape(false),
                                        color = InkMedium,
                                        border = BorderStroke(0.8.dp, CardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 9.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "CHIẾT TỰ & MẸO NHỚ",
                                                color = GoldAccent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = current.mnemonic,
                                                color = TextPrimary,
                                                fontSize = 12.5.sp,
                                                fontFamily = NotoSansJP,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                }

                                if (current.compounds.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        current.compounds.take(2).forEach { c ->
                                            Surface(
                                                shape = nihonStyleShape(false),
                                                color = InkMedium,
                                                border = BorderStroke(0.7.dp, CardBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { TtsManager.speak(context, c.word, c.reading, 1.0f) }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "${c.word} (${c.reading})",
                                                            color = TextPrimary,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            fontFamily = NotoSansJP,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = c.meaning,
                                                            color = TextSecondary,
                                                            fontSize = 11.5.sp,
                                                            fontFamily = NotoSansJP,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                        contentDescription = "Nghe từ ghép",
                                                        tint = GoldAccent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .clickable { onOpenDetail(current.kanji) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Xem chi tiết đầy đủ",
                                        color = GoldAccent,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Bottom Action Area
        if (isFlipped) {
            val goodDays = when (curRep) {
                0 -> 1
                1 -> 3
                else -> Math.round(curInterval * curEase).coerceAtLeast(1)
            }
            val easyDays = when (curRep) {
                0 -> 2
                1 -> 6
                else -> Math.round(curInterval * curEase * 1.3f).coerceAtLeast(2)
            }
            val rate: (Int) -> Unit = { q ->
                when (q) {
                    0 -> SoundEffectManager.playIncorrectSound()
                    3 -> SoundEffectManager.playButtonClickSound()
                    else -> SoundEffectManager.playCorrectSound()
                }
                viewModel.processKanjiReview(current, q)
                deck.removeAt(0)
                if (q == 0) {
                    val insertIdx = minOf(2, deck.size)
                    deck.add(insertIdx, current)
                } else {
                    doneCount++
                }
                isFlipped = false
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Đánh giá mức độ ghi nhớ của bạn",
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    fontFamily = NotoSansJP
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KanjiSrsRatingTile(
                        title = "Quên",
                        intervalText = "Ôn lại ngay",
                        accent = ErrorRed,
                        onClick = { rate(0) },
                        modifier = Modifier.weight(1f)
                    )
                    KanjiSrsRatingTile(
                        title = "Khó",
                        intervalText = "1 ngày nữa",
                        accent = WarningOrange,
                        onClick = { rate(3) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KanjiSrsRatingTile(
                        title = "Tốt",
                        intervalText = "$goodDays ngày nữa",
                        accent = SuccessGreen,
                        onClick = { rate(4) },
                        modifier = Modifier.weight(1f)
                    )
                    KanjiSrsRatingTile(
                        title = "Dễ",
                        intervalText = "$easyDays ngày nữa",
                        accent = SakuraPink,
                        onClick = { rate(5) },
                        modifier = Modifier.weight(1f)
                    )
                }

                NihonStyleOutlinedButton(
                    onClick = {
                        SoundEffectManager.playCollectSound()
                        viewModel.markKanjiMastered(current)
                        deck.removeAt(0)
                        doneCount++
                        isFlipped = false
                    },
                    borderColor = GoldAccent.copy(alpha = 0.72f),
                    contentColor = GoldAccent,
                    containerColor = InkDarkSolid,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Thuộc lòng rồi · Không nhắc nữa",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            NihonStyleButton(
                onClick = {
                    isFlipped = true
                    SoundEffectManager.playCardFlipSound()
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = NihonRedLight,
                contentColor = OnAccentLight,
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Lật thẻ xem đáp án", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun KanjiHudStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
private fun KanjiSrsRatingTile(
    title: String,
    intervalText: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NihonStyleCard(
        containerColor = InkDarkSolid,
        borderColor = accent.copy(alpha = 0.7f),
        accentStripeColor = accent,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.copy(alpha = 0.10f))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = NotoSansJP,
                maxLines = 1
            )
            Text(
                text = intervalText,
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MeaningHanVietQuizTab(pool: List<KanjiDetail>) {
    val queue = remember(pool) {
        mutableStateListOf<KanjiDetail>().apply { addAll(pool.shuffled().take(15)) }
    }
    val totalInitial = remember(pool) { pool.size.coerceAtMost(15).coerceAtLeast(1) }
    var selected by remember { mutableStateOf<String?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var answeredCount by remember { mutableIntStateOf(0) }

    val target = queue.firstOrNull()
    if (target == null) {
        QuizDoneCard(score = score, total = answeredCount) {
            score = 0; answeredCount = 0; selected = null
            queue.addAll(pool.shuffled().take(15))
        }
        return
    }

    val choices = remember(target.kanji) {
        val distractors = pool.filter { it.kanji != target.kanji }.shuffled().take(3)
        (listOf(target) + distractors).shuffled()
    }
    val progress = ((totalInitial - queue.size).toFloat() / totalInitial.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NihonStyleCard(
            containerColor = InkDarkSolid,
            borderColor = CardBorder,
            accentStripeColor = GoldAccent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Điểm: $score  •  Còn lại: ${queue.size}",
                        color = TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NotoSansJP
                    )
                    NihonStyleBadge(text = "HÁN–VIỆT", accent = GoldAccent)
                }
                NihonStyleProgressBar(progress = progress, color = GoldAccent, trackColor = InkLight)
            }
        }

        NihonStyleCard(
            large = true,
            containerColor = InkDarkSolid,
            borderColor = GoldAccent.copy(alpha = 0.55f),
            accentStripeColor = GoldAccent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Chọn âm Hán–Việt & nghĩa đúng",
                    color = TextHint,
                    fontSize = 12.5.sp,
                    fontFamily = NotoSansJP
                )
                Text(
                    text = target.kanji,
                    fontSize = 84.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = NotoSansJP
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            choices.forEach { opt ->
                val label = buildString {
                    if (opt.hanViet.isNotBlank()) append("${opt.hanViet} — ")
                    append(opt.meanings.firstOrNull() ?: opt.kanji)
                }
                val isCorrect = opt.kanji == target.kanji
                val isPicked = selected == opt.kanji
                val bg = when {
                    selected == null -> InkDarkSolid
                    isCorrect -> SuccessGreen.copy(alpha = 0.22f).compositeOver(InkDarkSolid)
                    isPicked -> ErrorRed.copy(alpha = 0.22f).compositeOver(InkDarkSolid)
                    else -> InkDarkSolid
                }
                val border = when {
                    selected == null -> CardBorder
                    isCorrect -> SuccessGreen
                    isPicked -> ErrorRed
                    else -> CardBorder
                }
                val stripe = when {
                    selected == null -> null
                    isCorrect -> SuccessGreen
                    isPicked -> ErrorRed
                    else -> null
                }

                NihonStyleCard(
                    containerColor = bg,
                    borderColor = border,
                    accentStripeColor = stripe,
                    onClick = if (selected == null) {
                        {
                            selected = opt.kanji
                            answeredCount++
                            if (isCorrect) score++
                            SoundEffectManager.playSound(isCorrect)
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = label,
                        color = TextPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NotoSansJP,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
            }
        }

        if (selected != null) {
            if (target.mnemonic.isNotBlank()) {
                NihonStyleCard(
                    containerColor = InkDarkSolid,
                    borderColor = SakuraPink.copy(alpha = 0.5f),
                    accentStripeColor = SakuraPink,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "CHIẾT TỰ & MẸO NHỚ",
                            color = SakuraPink,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = target.mnemonic,
                            color = TextPrimary,
                            fontSize = 13.5.sp,
                            fontFamily = NotoSansJP
                        )
                    }
                }
            }
            NihonStyleButton(
                onClick = {
                    val wasCorrect = selected == target.kanji
                    queue.removeAt(0)
                    if (!wasCorrect) queue.add(minOf(2, queue.size), target)
                    selected = null
                },
                containerColor = GoldAccent,
                contentColor = OnAccent,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Text("Câu tiếp theo", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun CompoundContextQuizTab(pool: List<KanjiDetail>) {
    val context = LocalContext.current
    val items = remember(pool) {
        val pairs = pool.flatMap { d -> d.compounds.map { c -> d to c } }.shuffled().take(15)
        mutableStateListOf<Pair<KanjiDetail, KanjiCompound>>().apply { addAll(pairs) }
    }
    val totalInitial = remember(pool) {
        pool.sumOf { it.compounds.size }.coerceAtMost(15).coerceAtLeast(1)
    }
    var selected by remember { mutableStateOf<String?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var answeredCount by remember { mutableIntStateOf(0) }

    val current = items.firstOrNull()
    if (current == null) {
        QuizDoneCard(score = score, total = answeredCount) {
            score = 0; answeredCount = 0; selected = null
            items.addAll(pool.flatMap { d -> d.compounds.map { c -> d to c } }.shuffled().take(15))
        }
        return
    }

    val targetDetail = current.first
    val targetCompound = current.second
    val allCompounds = remember(pool) { pool.flatMap { it.compounds }.distinctBy { it.word } }
    val choices = remember(targetCompound.word) {
        val distractors = allCompounds.filter { it.word != targetCompound.word && it.meaning != targetCompound.meaning }
            .shuffled().take(3)
        (listOf(targetCompound) + distractors).shuffled()
    }
    val progress = ((totalInitial - items.size).toFloat() / totalInitial.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NihonStyleCard(
            containerColor = InkDarkSolid,
            borderColor = CardBorder,
            accentStripeColor = SakuraPink,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Điểm: $score  •  Còn lại: ${items.size}",
                        color = TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NotoSansJP
                    )
                    NihonStyleBadge(text = "TỪ GHÉP", accent = SakuraPink)
                }
                NihonStyleProgressBar(progress = progress, color = SakuraPink, trackColor = InkLight)
            }
        }

        NihonStyleCard(
            large = true,
            containerColor = InkDarkSolid,
            borderColor = SakuraPink.copy(alpha = 0.55f),
            accentStripeColor = SakuraPink,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Nghĩa & cách đọc của từ ghép này?",
                    color = TextHint,
                    fontSize = 12.5.sp,
                    fontFamily = NotoSansJP
                )
                Text(
                    text = targetCompound.word,
                    fontSize = 54.sp,
                    color = GoldAccent,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = NotoSansJP
                )
                NihonStyleBadge(
                    text = "Chữ gốc: ${targetDetail.kanji} (${targetDetail.hanViet})",
                    accent = SakuraPink
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            choices.forEach { opt ->
                val isCorrect = opt.word == targetCompound.word
                val isPicked = selected == opt.word
                val bg = when {
                    selected == null -> InkDarkSolid
                    isCorrect -> SuccessGreen.copy(alpha = 0.22f).compositeOver(InkDarkSolid)
                    isPicked -> ErrorRed.copy(alpha = 0.22f).compositeOver(InkDarkSolid)
                    else -> InkDarkSolid
                }
                val border = when {
                    selected == null -> CardBorder
                    isCorrect -> SuccessGreen
                    isPicked -> ErrorRed
                    else -> CardBorder
                }
                val stripe = when {
                    selected == null -> null
                    isCorrect -> SuccessGreen
                    isPicked -> ErrorRed
                    else -> null
                }
                NihonStyleCard(
                    containerColor = bg,
                    borderColor = border,
                    accentStripeColor = stripe,
                    onClick = if (selected == null) {
                        {
                            selected = opt.word
                            answeredCount++
                            if (isCorrect) score++
                            SoundEffectManager.playSound(isCorrect)
                            TtsManager.speak(context, targetCompound.word, targetCompound.reading, 1.0f)
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = opt.reading,
                            color = SakuraPink,
                            fontSize = 13.5.sp,
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = opt.meaning,
                            color = TextPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = NotoSansJP
                        )
                    }
                }
            }
        }

        if (selected != null) {
            NihonStyleButton(
                onClick = {
                    val wasCorrect = selected == targetCompound.word
                    items.removeAt(0)
                    if (!wasCorrect) items.add(minOf(2, items.size), current)
                    selected = null
                },
                containerColor = GoldAccent,
                contentColor = OnAccent,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Text("Câu tiếp theo", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun ConfusableTwinsDrillTab(
    pool: List<KanjiDetail>,
    focusKanji: String?,
    viewModel: KanjiViewModel,
    onOpenDetail: (String) -> Unit
) {
    val withSims = remember(pool, focusKanji) {
        val candidates = pool.filter { it.confusables.isNotEmpty() }.shuffled()
        val focused = focusKanji?.let { fk -> pool.firstOrNull { it.kanji == fk } }
        val list = if (focused != null) {
            (listOf(focused) + candidates.filter { it.kanji != focused.kanji }).take(12)
        } else {
            candidates.take(12)
        }
        mutableStateListOf<KanjiDetail>().apply { addAll(list) }
    }
    val totalInitial = remember(pool) {
        pool.count { it.confusables.isNotEmpty() }.coerceAtMost(12).coerceAtLeast(1)
    }
    var selected by remember { mutableStateOf<String?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var answeredCount by remember { mutableIntStateOf(0) }

    val target = withSims.firstOrNull()
    if (target == null) {
        QuizDoneCard(score = score, total = answeredCount) {
            score = 0; answeredCount = 0; selected = null
            withSims.addAll(pool.filter { it.confusables.isNotEmpty() }.shuffled().take(12))
        }
        return
    }

    val options = remember(target.kanji) {
        val raw = mutableListOf(target.kanji)
        target.confusables.forEach { if (it !in raw && raw.size < 4) raw.add(it) }
        val fillers = pool.map { it.kanji }.filter { it !in raw }.shuffled()
        for (f in fillers) {
            if (raw.size >= 4) break
            raw.add(f)
        }
        raw.shuffled()
    }
    val progress = ((totalInitial - withSims.size).toFloat() / totalInitial.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NihonStyleCard(
            containerColor = InkDarkSolid,
            borderColor = CardBorder,
            accentStripeColor = NihonRedLight,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Điểm: $score  •  Còn lại: ${withSims.size}",
                        color = TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NotoSansJP
                    )
                    NihonStyleBadge(text = "CHỮ DỄ NHẦM", accent = NihonRedLight)
                }
                NihonStyleProgressBar(progress = progress, color = NihonRedLight, trackColor = InkLight)
            }
        }

        NihonStyleCard(
            large = true,
            containerColor = InkDarkSolid,
            borderColor = NihonRedLight.copy(alpha = 0.5f),
            accentStripeColor = NihonRedLight,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Chữ nào đúng với gợi ý sau?", color = TextHint, fontSize = 12.5.sp, fontFamily = NotoSansJP)
                if (target.hanViet.isNotBlank()) {
                    Text(
                        text = target.hanViet,
                        color = GoldAccent,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = NotoSansJP
                    )
                }
                Text(
                    text = target.meanings.joinToString(" • "),
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    textAlign = TextAlign.Center
                )
                if (target.radicals.isNotEmpty()) {
                    NihonStyleBadge(
                        text = "Bộ thủ: ${target.radicals.joinToString(" + ")}",
                        accent = SakuraPink
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            options.take(2).forEach { ch ->
                ConfusableChoiceCard(
                    char = ch,
                    hanViet = viewModel.getCachedDetail(ch)?.hanViet ?: "",
                    isCorrect = ch == target.kanji,
                    isPicked = selected == ch,
                    revealed = selected != null,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selected = ch
                        answeredCount++
                        if (ch == target.kanji) score++
                        SoundEffectManager.playSound(ch == target.kanji)
                    }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            options.drop(2).take(2).forEach { ch ->
                ConfusableChoiceCard(
                    char = ch,
                    hanViet = viewModel.getCachedDetail(ch)?.hanViet ?: "",
                    isCorrect = ch == target.kanji,
                    isPicked = selected == ch,
                    revealed = selected != null,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selected = ch
                        answeredCount++
                        if (ch == target.kanji) score++
                        SoundEffectManager.playSound(ch == target.kanji)
                    }
                )
            }
        }

        if (selected != null) {
            if (target.mnemonic.isNotBlank()) {
                NihonStyleCard(
                    containerColor = InkDarkSolid,
                    borderColor = SakuraPink.copy(alpha = 0.5f),
                    accentStripeColor = SakuraPink,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "MẸO PHÂN BIỆT",
                            color = SakuraPink,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = target.mnemonic,
                            color = TextPrimary,
                            fontSize = 13.5.sp,
                            fontFamily = NotoSansJP
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NihonStyleOutlinedButton(
                    onClick = { onOpenDetail(target.kanji) },
                    borderColor = SakuraPink.copy(alpha = 0.7f),
                    contentColor = SakuraPink,
                    containerColor = InkDarkSolid,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Xem chi tiết", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
                NihonStyleButton(
                    onClick = {
                        val wasCorrect = selected == target.kanji
                        withSims.removeAt(0)
                        if (!wasCorrect) withSims.add(minOf(2, withSims.size), target)
                        selected = null
                    },
                    containerColor = GoldAccent,
                    contentColor = OnAccent,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Câu tiếp", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun ConfusableChoiceCard(
    char: String,
    hanViet: String,
    isCorrect: Boolean,
    isPicked: Boolean,
    revealed: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = when {
        !revealed -> InkDarkSolid
        isCorrect -> SuccessGreen.copy(alpha = 0.22f).compositeOver(InkDarkSolid)
        isPicked -> ErrorRed.copy(alpha = 0.22f).compositeOver(InkDarkSolid)
        else -> InkDarkSolid
    }
    val border = when {
        !revealed -> CardBorder
        isCorrect -> SuccessGreen
        isPicked -> ErrorRed
        else -> CardBorder
    }
    val stripe = when {
        !revealed -> null
        isCorrect -> SuccessGreen
        isPicked -> ErrorRed
        else -> null
    }

    NihonStyleCard(
        containerColor = bg,
        borderColor = border,
        accentStripeColor = stripe,
        onClick = if (!revealed) onClick else null,
        modifier = modifier.aspectRatio(1.1f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = char,
                fontSize = 54.sp,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = NotoSansJP
            )
            if (revealed && hanViet.isNotBlank()) {
                Text(
                    text = hanViet,
                    fontSize = 12.5.sp,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun QuizDoneCard(score: Int, total: Int, onRestart: () -> Unit) {
    LaunchedEffect(score, total) {
        if (total > 0) {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
            if (uid != null) {
                DashboardRepository().recordActivity(
                    uid = uid,
                    isReview = true,
                    isCorrect = score * 2 >= total,
                    activityCount = total,
                    countsForStreak = true
                )
            }
        }
    }
    val pct = if (total <= 0) 0 else (score * 100) / total
    val grade = resolveNihonResultGrade(pct)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
    ) {
        NihonResultSummaryCard(
            outcome = if (pct >= 70) NihonResultOutcome.VICTORY else NihonResultOutcome.SUMMARY,
            badgeText = "漢字 · KẾT QUẢ LUYỆN KANJI",
            title = grade.labelVi,
            subtitle = if (pct >= 80) {
                "Khả năng ghi nhớ Hán tự của bạn tiến bộ rõ rệt!"
            } else {
                "Làm thêm một lượt để củng cố mặt chữ nhé."
            },
            stats = listOf(
                NihonResultStat(
                    label = "Số câu đúng",
                    value = "$score / $total",
                    valueColor = if (pct >= 70) SuccessGreen else TextPrimary
                ),
                NihonResultStat(
                    label = "Độ chính xác",
                    value = "$pct%",
                    valueColor = GoldAccent
                )
            ),
            emblem = {
                NihonAccuracyRing(
                    pct = pct,
                    subtitle = "$score / $total câu"
                )
            }
        )
        NihonStyleButton(
            onClick = onRestart,
            containerColor = NihonRedLight,
            contentColor = OnAccentLight,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Luyện thêm lượt mới", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}
