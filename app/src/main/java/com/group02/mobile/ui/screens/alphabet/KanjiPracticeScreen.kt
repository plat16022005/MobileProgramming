package com.group02.mobile.ui.screens.alphabet

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.alphabet.KanjiCompound
import com.group02.mobile.data.model.alphabet.KanjiDetail
import com.group02.mobile.data.model.alphabet.KanjiPracticeMode
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.alphabet.KanjiSrsState
import com.group02.mobile.data.repository.DashboardRepository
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

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Luyện tập Kanji",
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = InkDark
                )
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KanjiPracticeMode.entries.forEach { mode ->
                    val selected = activeMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { activeMode = mode },
                        label = {
                            Text(mode.label, fontFamily = NotoSansJP, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NihonRedLight,
                            selectedLabelColor = TextPrimary,
                            containerColor = InkDark,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CardBorder,
                            selectedBorderColor = NihonRedLight
                        )
                    )
                }
            }

            if (isLoading && pool.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NihonRedLight)
                }
            } else if (pool.size < 4) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cần tải ít nhất 4 chữ Kanji để bắt đầu luyện tập.",
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        fontFamily = NotoSansJP
                    )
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

    val deck = remember(pool) {
        val now = System.currentTimeMillis()
        val due = pool.filter {
            val s = learnedMap[it.kanji]
            s != null && !s.isMastered && s.nextReviewTime <= now
        }.shuffled()
        val unlearned = pool.filter { !learnedMap.containsKey(it.kanji) }.shuffled()
        val initial = if (due.isNotEmpty()) due else if (unlearned.isNotEmpty()) unlearned.take(12) else pool.shuffled().take(12)
        mutableStateListOf<KanjiDetail>().apply { addAll(initial) }
    }
    var doneCount by remember { mutableIntStateOf(0) }

    val current = deck.firstOrNull()
    if (current == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Hoàn thành phiên ôn tập! ($doneCount thẻ)",
                    color = GoldAccent,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        doneCount = 0
                        isFlipped = false
                        deck.addAll(pool.shuffled().take(12))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NihonRedLight)
                ) {
                    Text("Học thêm 12 thẻ mới", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Còn lại: ${deck.size}  •  Đã ôn: $doneCount",
                color = TextSecondary,
                fontSize = 13.sp,
                fontFamily = NotoSansJP
            )
            TextButton(onClick = {
                reversePrompt = !reversePrompt
                isFlipped = false
            }) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = SakuraPink, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (reversePrompt) "Nghĩa → Kanji" else "Kanji → Nghĩa",
                    color = SakuraPink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val rotY by animateFloatAsState(
            targetValue = if (isFlipped) 180f else 0f,
            animationSpec = tween(durationMillis = 360),
            label = "kanjiSrsFlip"
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clickable {
                    isFlipped = !isFlipped
                    SoundEffectManager.playCardFlipSound()
                }
                .graphicsLayer {
                    rotationY = rotY
                    cameraDistance = 12f * density
                },
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = InkDark),
            border = BorderStroke(1.5.dp, CardBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp),
                contentAlignment = Alignment.Center
            ) {
                if (rotY <= 90f) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (reversePrompt) {
                            Text(
                                text = "Hãy nhớ lại chữ Kanji!",
                                color = TextHint,
                                fontSize = 13.sp,
                                fontFamily = NotoSansJP
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            if (current.hanViet.isNotBlank()) {
                                Text(
                                    text = current.hanViet,
                                    color = GoldAccent,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            Text(
                                text = current.meanings.joinToString(" • "),
                                color = TextPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP,
                                textAlign = TextAlign.Center
                            )
                            if (current.radicals.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Gợi ý bộ thủ: ${current.radicals.joinToString(" + ")}",
                                    color = SakuraPink,
                                    fontSize = 13.sp,
                                    fontFamily = NotoSansJP,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Text(
                                text = current.kanji,
                                color = SakuraPink,
                                fontSize = 96.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Chạm để lật xem Hán–Việt & chiết tự",
                                color = TextHint,
                                fontSize = 13.sp,
                                fontFamily = NotoSansJP
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationY = 180f }
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = current.kanji,
                            color = TextPrimary,
                            fontSize = 68.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
                        if (current.hanViet.isNotBlank()) {
                            Text(
                                text = current.hanViet,
                                color = GoldAccent,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = current.meanings.joinToString(" • "),
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontFamily = NotoSansJP,
                            textAlign = TextAlign.Center
                        )
                        if (current.mnemonic.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(shape = RoundedCornerShape(10.dp), color = InkMedium) {
                                Text(
                                    text = current.mnemonic,
                                    color = SakuraPink,
                                    fontSize = 13.sp,
                                    fontFamily = NotoSansJP,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        if (current.compounds.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            current.compounds.take(2).forEach { c ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clickable { TtsManager.speak(context, c.word, c.reading) }
                                        .padding(vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "${c.word} (${c.reading}) — ${c.meaning}",
                                        color = TextSecondary,
                                        fontSize = 13.sp,
                                        fontFamily = NotoSansJP
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(onClick = { onOpenDetail(current.kanji) }) {
                            Text("Xem chi tiết đầy đủ →", color = GoldAccent, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!isFlipped) {
            Button(
                onClick = { isFlipped = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SakuraPink, contentColor = OnAccent)
            ) {
                Text("Lật thẻ xem đáp án", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        } else {
            Button(
                onClick = {
                    viewModel.markKanjiMastered(current)
                    deck.removeAt(0)
                    doneCount++
                    isFlipped = false
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent)
            ) {
                Text("⭐ Thuộc lòng rồi — Không nhắc nữa", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val rate: (Int) -> Unit = { q ->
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
                Button(
                    onClick = { rate(0) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) { Text("Quên", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { rate(3) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WarningOrange)
                ) { Text("Khó", color = InkDark, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { rate(4) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) { Text("Tốt", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { rate(5) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SakuraPink)
                ) { Text("Dễ", color = InkBlack, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun MeaningHanVietQuizTab(pool: List<KanjiDetail>) {
    val queue = remember(pool) {
        mutableStateListOf<KanjiDetail>().apply { addAll(pool.shuffled().take(15)) }
    }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Điểm: $score  •  Còn lại: ${queue.size}",
            color = TextSecondary,
            fontSize = 13.sp,
            fontFamily = NotoSansJP
        )
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = InkDark),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Chọn âm Hán–Việt & nghĩa đúng", color = TextHint, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = target.kanji,
                    fontSize = 84.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        choices.forEach { opt ->
            val label = buildString {
                if (opt.hanViet.isNotBlank()) append("${opt.hanViet} — ")
                append(opt.meanings.firstOrNull() ?: opt.kanji)
            }
            val isCorrect = opt.kanji == target.kanji
            val isPicked = selected == opt.kanji
            val bg = when {
                selected == null -> InkDark
                isCorrect -> SuccessGreen.copy(alpha = 0.25f)
                isPicked -> ErrorRed.copy(alpha = 0.25f)
                else -> InkDark
            }
            val border = when {
                selected == null -> CardBorder
                isCorrect -> SuccessGreen
                isPicked -> ErrorRed
                else -> CardBorder
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clickable(enabled = selected == null) {
                        selected = opt.kanji
                        answeredCount++
                        if (isCorrect) score++
                        SoundEffectManager.playSound(isCorrect)
                    }
            ) {
                Text(
                    text = label,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = NotoSansJP,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        if (selected != null) {
            Spacer(modifier = Modifier.height(12.dp))
            if (target.mnemonic.isNotBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = InkMedium, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Chiết tự: ${target.mnemonic}",
                        color = SakuraPink,
                        fontSize = 14.sp,
                        fontFamily = NotoSansJP,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            Button(
                onClick = {
                    val wasCorrect = selected == target.kanji
                    queue.removeAt(0)
                    if (!wasCorrect) queue.add(minOf(2, queue.size), target)
                    selected = null
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent)
            ) {
                Text("Câu tiếp theo →", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CompoundContextQuizTab(pool: List<KanjiDetail>) {
    val context = LocalContext.current
    val items = remember(pool) {
        val pairs = pool.flatMap { d -> d.compounds.map { c -> d to c } }.shuffled().take(15)
        mutableStateListOf<Pair<KanjiDetail, KanjiCompound>>().apply { addAll(pairs) }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Điểm: $score  •  Còn lại: ${items.size}",
            color = TextSecondary,
            fontSize = 13.sp,
            fontFamily = NotoSansJP
        )
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = InkDark),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Nghĩa & cách đọc của từ ghép này?", color = TextHint, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = targetCompound.word,
                    fontSize = 54.sp,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Chữ gốc: ${targetDetail.kanji} (${targetDetail.hanViet})",
                    color = SakuraPink,
                    fontSize = 13.sp,
                    fontFamily = NotoSansJP
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        choices.forEach { opt ->
            val isCorrect = opt.word == targetCompound.word
            val isPicked = selected == opt.word
            val bg = when {
                selected == null -> InkDark
                isCorrect -> SuccessGreen.copy(alpha = 0.25f)
                isPicked -> ErrorRed.copy(alpha = 0.25f)
                else -> InkDark
            }
            val border = when {
                selected == null -> CardBorder
                isCorrect -> SuccessGreen
                isPicked -> ErrorRed
                else -> CardBorder
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clickable(enabled = selected == null) {
                        selected = opt.word
                        answeredCount++
                        if (isCorrect) score++
                        SoundEffectManager.playSound(isCorrect)
                        TtsManager.speak(context, targetCompound.word, targetCompound.reading)
                    }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = opt.reading,
                        color = SakuraPink,
                        fontSize = 14.sp,
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = opt.meaning,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontFamily = NotoSansJP
                    )
                }
            }
        }

        if (selected != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    val wasCorrect = selected == targetCompound.word
                    items.removeAt(0)
                    if (!wasCorrect) items.add(minOf(2, items.size), current)
                    selected = null
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent)
            ) {
                Text("Câu tiếp theo →", fontWeight = FontWeight.Bold)
            }
        }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Phân biệt chữ sinh đôi  •  Điểm: $score  •  Còn: ${withSims.size}",
            color = TextSecondary,
            fontSize = 13.sp,
            fontFamily = NotoSansJP
        )
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = InkDark),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Chữ nào đúng với gợi ý sau?", color = TextHint, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(10.dp))
                if (target.hanViet.isNotBlank()) {
                    Text(
                        text = target.hanViet,
                        color = GoldAccent,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = target.meanings.joinToString(" • "),
                    color = TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    textAlign = TextAlign.Center
                )
                if (target.radicals.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Bộ thủ: ${target.radicals.joinToString(" + ")}",
                        color = SakuraPink,
                        fontSize = 13.sp,
                        fontFamily = NotoSansJP,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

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
        Spacer(modifier = Modifier.height(10.dp))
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
            Spacer(modifier = Modifier.height(14.dp))
            if (target.mnemonic.isNotBlank()) {
                Surface(shape = RoundedCornerShape(12.dp), color = InkMedium, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Ghi nhớ: ${target.mnemonic}",
                        color = SakuraPink,
                        fontSize = 14.sp,
                        fontFamily = NotoSansJP,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenDetail(target.kanji) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Xem chi tiết", color = SakuraPink)
                }
                Button(
                    onClick = {
                        val wasCorrect = selected == target.kanji
                        withSims.removeAt(0)
                        if (!wasCorrect) withSims.add(minOf(2, withSims.size), target)
                        selected = null
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent)
                ) {
                    Text("Tiếp →", fontWeight = FontWeight.Bold)
                }
            }
        }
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
        !revealed -> InkDark
        isCorrect -> SuccessGreen.copy(alpha = 0.25f)
        isPicked -> ErrorRed.copy(alpha = 0.25f)
        else -> InkDark
    }
    val border = when {
        !revealed -> CardBorder
        isCorrect -> SuccessGreen
        isPicked -> ErrorRed
        else -> CardBorder
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.5.dp, border),
        modifier = modifier
            .aspectRatio(1.1f)
            .clickable(enabled = !revealed) { onClick() }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = char,
                fontSize = 54.sp,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontFamily = NotoSansJP
            )
            if (revealed && hanViet.isNotBlank()) {
                Text(
                    text = hanViet,
                    fontSize = 13.sp,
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = InkDark),
            border = BorderStroke(1.dp, GoldAccent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Xuất sắc!",
                    color = GoldAccent,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Kết quả: $score / $total câu đúng",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontFamily = NotoSansJP
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onRestart,
                    colors = ButtonDefaults.buttonColors(containerColor = NihonRedLight)
                ) {
                    Text("Luyện thêm lượt mới", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
