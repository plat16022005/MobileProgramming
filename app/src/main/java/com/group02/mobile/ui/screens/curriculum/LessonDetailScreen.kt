package com.group02.mobile.ui.screens.curriculum

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.R
import com.group02.mobile.data.model.alphabet.KanaCharacter
import com.group02.mobile.data.model.alphabet.KanaType
import com.group02.mobile.data.model.content.CurriculumExercise
import com.group02.mobile.data.model.content.KanaDbInfo
import com.group02.mobile.data.model.content.LessonContent
import com.group02.mobile.data.repository.ExerciseDraftStore
import com.group02.mobile.data.repository.ExerciseSampler
import com.group02.mobile.data.repository.KanaRepository
import com.group02.mobile.data.repository.ResolvedExerciseDraft
import com.group02.mobile.ui.components.CurriculumExerciseDialog
import com.group02.mobile.ui.components.JlptBadge
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.CurriculumViewModel
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonDetailScreen(
    lessonId: String,
    viewModel: CurriculumViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToWord: (String) -> Unit,
    onNavigateToKanji: (String) -> Unit,
    onNavigateToGrammar: (String) -> Unit,
    onNavigateToKanaHub: (KanaType) -> Unit = {}
) {
    val context = LocalContext.current
    val content by viewModel.currentLessonContent.collectAsState()
    val isLoading by viewModel.isLessonLoading.collectAsState()
    val completedIds by viewModel.completedLessonIds.collectAsState()
    val lessonStarsMap by viewModel.lessonStars.collectAsState()
    val isCompleting by viewModel.isCompleting.collectAsState()
    val completionMessage by viewModel.completionMessage.collectAsState()
    val lastRewardGold by viewModel.lastLessonRewardGold.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeExercises by remember { mutableStateOf<List<CurriculumExercise>?>(null) }
    var activeExerciseBank by remember { mutableStateOf<List<CurriculumExercise>>(emptyList()) }
    var activeSessionSize by remember { mutableIntStateOf(ExerciseSampler.LESSON_TAB_SESSION_SIZE) }
    var activeExerciseTitle by remember { mutableStateOf("") }
    var activeSessionKey by remember { mutableStateOf<String?>(null) }
    var activeDraft by remember { mutableStateOf<ResolvedExerciseDraft?>(null) }
    var draftRevision by remember(lessonId) { mutableIntStateOf(0) }
    var sessionStars by remember(lessonId) { mutableIntStateOf(0) }

    LaunchedEffect(lessonId) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
        viewModel.loadLesson(lessonId)
    }

    LaunchedEffect(lastRewardGold) {
        if (lastRewardGold > 0) {
            SoundEffectManager.playCollectSound()
            viewModel.clearLessonRewardGold()
        }
    }

    val isCompleted = lessonId in completedIds
    val starPrefs = remember(context) {
        context.getSharedPreferences("nihonlish_lesson_stars_prefs", Context.MODE_PRIVATE)
    }
    val passedKey = remember(lessonId) { "passed_$lessonId" }
    val passedSections = remember(lessonId) {
        val saved = starPrefs.getString(passedKey, "")
            .orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        mutableStateOf(saved)
    }
    val kaiwaDoneKey = remember(lessonId) { "kaiwa_done_$lessonId" }
    var isKaiwaPracticed by remember(lessonId) {
        mutableStateOf(starPrefs.getBoolean(kaiwaDoneKey, false))
    }
    val passedGrammarIds = remember(lessonId) { mutableStateListOf<String>() }
    var activeExerciseSection by remember { mutableStateOf("") }
    var activeGrammarId by remember { mutableStateOf<String?>(null) }

    fun markSectionPassed(section: String) {
        if (section.isBlank()) return
        val updated = passedSections.value + section
        if (updated != passedSections.value) {
            passedSections.value = updated
            starPrefs.edit().putString(passedKey, updated.joinToString(",")).apply()
        }
    }

    fun sectionLabel(section: String): String = when (section) {
        "kana" -> "Bảng chữ cái"
        "word" -> "Từ vựng"
        "kanji" -> "Kanji"
        "grammar" -> "Ngữ pháp"
        else -> section
    }

    fun launchExercises(
        section: String,
        grammarId: String?,
        title: String,
        bank: List<CurriculumExercise>,
        sessionSize: Int
    ) {
        if (bank.isEmpty()) return
        val safeSize = minOf(sessionSize, bank.size)
        val key = ExerciseDraftStore.sessionKey(lessonId, section, grammarId)
        val resolved = ExerciseDraftStore.resolveSession(context, key, bank)
        activeExerciseSection = section
        activeGrammarId = grammarId
        activeExerciseTitle = title
        activeExerciseBank = bank
        activeSessionSize = safeSize
        activeSessionKey = key
        activeDraft = resolved
        activeExercises = resolved?.exercises ?: ExerciseSampler.sampleDiverse(bank, safeSize)
    }

    fun draftProgress(section: String, grammarId: String? = null): String? {
        val draft = ExerciseDraftStore.load(context, ExerciseDraftStore.sessionKey(lessonId, section, grammarId))
            ?: return null
        return if (draft.nextIndex in 1 until draft.exerciseIds.size) {
            "câu ${draft.nextIndex + 1}/${draft.exerciseIds.size}"
        } else {
            null
        }
    }

    val loadedForCalc = content
    val kanaExercises = remember(loadedForCalc?.exercises) {
        loadedForCalc?.exercises?.filter { it.section == "kana" }.orEmpty()
    }
    val wordExercises = remember(loadedForCalc?.exercises) {
        loadedForCalc?.exercises?.filter { it.section == "word" }.orEmpty()
    }
    val kanjiExercises = remember(loadedForCalc?.exercises) {
        loadedForCalc?.exercises?.filter { it.section == "kanji" }.orEmpty()
    }
    val grammarExercises = remember(loadedForCalc?.exercises) {
        loadedForCalc?.exercises?.filter { it.section == "grammar" }.orEmpty()
    }
    val kaiwaExercises = remember(loadedForCalc?.exercises) {
        loadedForCalc?.exercises?.filter { it.section == "kaiwa" }.orEmpty()
    }

    val requiredSections = remember(loadedForCalc, kanaExercises, wordExercises, kanjiExercises, grammarExercises) {
        val loaded = loadedForCalc ?: return@remember emptyList()
        if (loaded.kana.isNotEmpty()) {
            if (kanaExercises.isNotEmpty()) listOf("kana") else emptyList()
        } else {
            buildList {
                if (wordExercises.isNotEmpty()) add("word")
                if (kanjiExercises.isNotEmpty()) add("kanji")
                if (grammarExercises.isNotEmpty()) add("grammar")
            }
        }
    }

    val passedCount = requiredSections.count { it in passedSections.value }
    val allSectionsPassed = requiredSections.all { it in passedSections.value }
    val canComplete = isCompleted || allSectionsPassed

    val computedSessionStars = when {
        requiredSections.isEmpty() -> 1
        requiredSections.size == 1 -> {
            if (requiredSections.first() in passedSections.value) maxOf(1, sessionStars) else 0
        }
        passedCount == 0 -> 0
        passedCount >= requiredSections.size -> 3
        else -> passedCount.coerceIn(1, 2)
    }
    val bestStars = maxOf(computedSessionStars, lessonStarsMap[lessonId] ?: 0)
    val effectiveStarsToSubmit = bestStars.coerceAtLeast(1)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = content?.lesson?.titleVi ?: "Bài học",
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = InkDark)
            )
        },
        bottomBar = {
            val loaded = content
            if (loaded != null) {
                Surface(
                    color = InkDark,
                    tonalElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isOnKaiwaTab = if (loaded.kana.isNotEmpty()) {
                            selectedTab.coerceIn(0, 1) == 1
                        } else {
                            selectedTab == 3
                        }
                        val showKaiwaAction = isOnKaiwaTab && kaiwaExercises.isNotEmpty()
                        OutlinedButton(
                            onClick = {
                                if (showKaiwaAction) {
                                    launchExercises(
                                        "kaiwa",
                                        null,
                                        "Luyện thêm Hội thoại",
                                        kaiwaExercises,
                                        ExerciseSampler.KAIWA_TAB_SESSION_SIZE
                                    )
                                } else {
                                    val (targetSection, targetList, title) = if (loaded.kana.isNotEmpty()) {
                                        Triple("kana", kanaExercises, "Khảo bảng chữ cái")
                                    } else {
                                        when (selectedTab) {
                                            0 -> if (wordExercises.isNotEmpty()) Triple("word", wordExercises, "Bài tập Từ vựng") else null
                                            1 -> if (kanjiExercises.isNotEmpty()) Triple("kanji", kanjiExercises, "Bài tập Kanji") else null
                                            2 -> if (grammarExercises.isNotEmpty()) Triple("grammar", grammarExercises, "Bài tập Ngữ pháp") else null
                                            else -> null
                                        } ?: run {
                                            val nextSec = requiredSections.firstOrNull { it !in passedSections.value }
                                                ?: requiredSections.firstOrNull()
                                                ?: "word"
                                            when (nextSec) {
                                                "word" -> Triple("word", wordExercises, "Bài tập Từ vựng")
                                                "kanji" -> Triple("kanji", kanjiExercises, "Bài tập Kanji")
                                                else -> Triple("grammar", grammarExercises, "Bài tập Ngữ pháp")
                                            }
                                        }
                                    }
                                    val finalList = if (targetList.isNotEmpty()) targetList else loaded.exercises
                                    val sSize = when (targetSection) {
                                        "kana" -> ExerciseSampler.KANA_TAB_SESSION_SIZE
                                        "kanji" -> ExerciseSampler.KANJI_TAB_SESSION_SIZE
                                        else -> ExerciseSampler.LESSON_TAB_SESSION_SIZE
                                    }
                                    launchExercises(targetSection, null, title, finalList, sSize)
                                }
                            },
                            enabled = if (showKaiwaAction) true else loaded.exercises.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (showKaiwaAction) GoldAccent else SakuraPink)
                        ) {
                            Icon(
                                Icons.Default.Quiz,
                                contentDescription = null,
                                tint = if (showKaiwaAction) GoldAccent else SakuraPink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    showKaiwaAction -> "Luyện thêm"
                                    requiredSections.isNotEmpty() -> "Bài tập ($passedCount/${requiredSections.size})"
                                    else -> "Thử thách"
                                },
                                color = if (showKaiwaAction) GoldAccent else SakuraPink,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = {
                                if (!canComplete) {
                                    val remaining = requiredSections.filterNot { it in passedSections.value }
                                    val firstRemaining = remaining.firstOrNull()
                                    if (loaded.kana.isNotEmpty()) {
                                        selectedTab = 0
                                    } else {
                                        selectedTab = when (firstRemaining) {
                                            "word" -> 0
                                            "kanji" -> 1
                                            "grammar" -> 2
                                            else -> selectedTab
                                        }
                                    }
                                    val names = remaining.joinToString(", ") { sectionLabel(it) }
                                    SoundEffectManager.playIncorrectSound()
                                    Toast.makeText(
                                        context,
                                        "Hãy hoàn thành bài tập bắt buộc: $names (đạt ≥60%)",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    viewModel.completeLesson(
                                        loaded,
                                        markItemsLearned = true,
                                        stars = effectiveStarsToSubmit
                                    )
                                }
                            },
                            enabled = !isCompleting,
                            modifier = Modifier.weight(1.35f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    !canComplete -> InkMedium
                                    isCompleted -> SuccessGreen
                                    else -> GoldAccent
                                },
                                contentColor = when {
                                    !canComplete -> TextSecondary
                                    isCompleted -> TextPrimary
                                    else -> InkDark
                                }
                            ),
                            border = if (!canComplete) BorderStroke(1.dp, CardBorder) else null
                        ) {
                            if (isCompleting) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = InkDark)
                            } else if (!canComplete) {
                                Text(
                                    text = "Bắt buộc: $passedCount/${requiredSections.size}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            } else if (isCompleted) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (bestStars < 3) "Cập nhật tiến độ" else "Đã hoàn thành",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_game_coin),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val rewardPreview = if (effectiveStarsToSubmit >= 3) 25 else 15
                                Text(
                                    text = "Hoàn thành · +$rewardPreview",
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        containerColor = InkBlack
    ) { innerPadding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            }
            content == null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Không tải được nội dung bài học.", color = TextSecondary, fontFamily = NotoSansJP)
                }
            }
            else -> {
                val loaded = content!!
                Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    // Per-Tab Circular Exercise Progress Bar
                    LessonExerciseProgressBar(
                        requiredSections = requiredSections,
                        passedSections = passedSections.value,
                        passedCount = passedCount,
                        allPassed = allSectionsPassed,
                        isCompleted = isCompleted,
                        hasKaiwaExercises = kaiwaExercises.isNotEmpty(),
                        isKaiwaPracticed = isKaiwaPracticed,
                        sectionLabel = ::sectionLabel,
                        onSectionClick = { sec ->
                            if (loaded.kana.isNotEmpty()) {
                                selectedTab = if (sec == "kaiwa") 1 else 0
                            } else {
                                selectedTab = when (sec) {
                                    "word" -> 0
                                    "kanji" -> 1
                                    "grammar" -> 2
                                    "kaiwa" -> 3
                                    else -> selectedTab
                                }
                            }
                        }
                    )

                    completionMessage?.let { msg ->
                        Surface(
                            color = SuccessGreen.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .clickable { viewModel.clearCompletionMessage() }
                        ) {
                            Text(
                                text = msg,
                                color = SuccessGreen,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (loaded.kana.isNotEmpty()) {
                        val kanaTabs = listOf(
                            "kana" to "Chữ cái (${loaded.kana.size})",
                            "kaiwa" to "Hội thoại (${loaded.kaiwa.size})"
                        )
                        val kanaTabIdx = selectedTab.coerceIn(0, 1)
                        TabRow(
                            selectedTabIndex = kanaTabIdx,
                            containerColor = InkDark,
                            contentColor = GoldAccent
                        ) {
                            kanaTabs.forEachIndexed { idx, (secKey, label) ->
                                val isSelected = kanaTabIdx == idx
                                val subLabel = if (secKey == "kaiwa") {
                                    if (isKaiwaPracticed) "Đã luyện ✓" else "Luyện thêm"
                                } else {
                                    when {
                                        secKey !in requiredSections -> "Không có"
                                        secKey in passedSections.value || isCompleted -> "Đã đạt ✓"
                                        else -> "Bắt buộc"
                                    }
                                }
                                val subColor = if (secKey == "kaiwa") {
                                    if (isKaiwaPracticed) GoldAccent else GoldAccent.copy(alpha = 0.85f)
                                } else {
                                    when {
                                        secKey !in requiredSections -> TextHint
                                        secKey in passedSections.value || isCompleted -> SuccessGreen
                                        else -> SakuraPink
                                    }
                                }
                                Tab(
                                    selected = isSelected,
                                    onClick = { selectedTab = idx },
                                    text = {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = label,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) GoldAccent else TextSecondary
                                            )
                                            Text(
                                                text = subLabel,
                                                fontSize = 9.sp,
                                                maxLines = 1,
                                                fontWeight = FontWeight.SemiBold,
                                                color = subColor
                                            )
                                        }
                                    }
                                )
                            }
                        }
                        if (kanaTabIdx == 0) {
                            val kanaResume = remember(lessonId, draftRevision) { draftProgress("kana") }
                            KanaLessonContent(
                                kanaList = loaded.kana,
                                kanaExerciseCount = kanaExercises.size,
                                isKanaPassed = "kana" in passedSections.value || isCompleted,
                                resumeLabel = kanaResume?.let { "Tiếp tục bài tập khảo chữ cái ($it)" },
                                onStartKanaExercises = {
                                    launchExercises(
                                        "kana",
                                        null,
                                        "Khảo bảng chữ cái",
                                        kanaExercises,
                                        ExerciseSampler.KANA_TAB_SESSION_SIZE
                                    )
                                },
                                onNavigateToKanaHub = onNavigateToKanaHub
                            )
                        } else {
                            val kaiwaResume = remember(lessonId, draftRevision) { draftProgress("kaiwa") }
                            LessonKaiwaTab(
                                dialogues = loaded.kaiwa,
                                kaiwaExerciseCount = kaiwaExercises.size,
                                isPracticed = isKaiwaPracticed,
                                resumeLabel = kaiwaResume?.let { "Tiếp tục Hội thoại ($it)" },
                                onStartKaiwaExercises = if (kaiwaExercises.isNotEmpty()) {
                                    {
                                        launchExercises(
                                            "kaiwa",
                                            null,
                                            "Luyện thêm Hội thoại",
                                            kaiwaExercises,
                                            ExerciseSampler.KAIWA_TAB_SESSION_SIZE
                                        )
                                    }
                                } else null,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        val tabs = listOf(
                            "word" to "Từ vựng",
                            "kanji" to "Kanji",
                            "grammar" to "Ngữ pháp",
                            "kaiwa" to "Hội thoại"
                        )
                        TabRow(
                            selectedTabIndex = selectedTab.coerceIn(0, tabs.lastIndex),
                            containerColor = InkDark,
                            contentColor = GoldAccent
                        ) {
                            tabs.forEachIndexed { idx, (secKey, label) ->
                                val isSelected = selectedTab == idx
                                val secDone = secKey != "kaiwa" && (secKey in passedSections.value || isCompleted)
                                val subLabel = if (secKey == "kaiwa") {
                                    if (isKaiwaPracticed) "Đã luyện ✓" else "Luyện thêm"
                                } else {
                                    when {
                                        secKey !in requiredSections -> "Không có"
                                        secDone -> "Đã đạt ✓"
                                        else -> "Bắt buộc"
                                    }
                                }
                                val subColor = if (secKey == "kaiwa") {
                                    if (isKaiwaPracticed) GoldAccent else GoldAccent.copy(alpha = 0.85f)
                                } else {
                                    when {
                                        secKey !in requiredSections -> TextHint
                                        secDone -> SuccessGreen
                                        else -> SakuraPink
                                    }
                                }
                                Tab(
                                    selected = isSelected,
                                    onClick = { selectedTab = idx },
                                    text = {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = label,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (isSelected || secDone) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isSelected -> GoldAccent
                                                    secDone -> SuccessGreen
                                                    else -> TextSecondary
                                                }
                                            )
                                            Text(
                                                text = subLabel,
                                                fontSize = 9.sp,
                                                maxLines = 1,
                                                fontWeight = FontWeight.SemiBold,
                                                color = subColor
                                            )
                                        }
                                    }
                                )
                            }
                        }

                        when (selectedTab) {
                            0 -> LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (wordExercises.isNotEmpty()) {
                                    val wordPassed = "word" in passedSections.value || isCompleted
                                    item {
                                        val wordResume = remember(lessonId, draftRevision) { draftProgress("word") }
                                        Button(
                                            onClick = {
                                                launchExercises(
                                                    "word",
                                                    null,
                                                    "Bài tập Từ vựng",
                                                    wordExercises,
                                                    ExerciseSampler.LESSON_TAB_SESSION_SIZE
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (wordPassed) SuccessGreen else GoldAccent,
                                                contentColor = InkDark
                                            )
                                        ) {
                                            Icon(
                                                if (wordPassed) Icons.Default.CheckCircle else Icons.Default.Quiz,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(horizontalAlignment = Alignment.Start) {
                                                Text(
                                                    text = when {
                                                        wordResume != null -> "Tiếp tục bài tập Từ vựng ($wordResume)"
                                                        wordPassed -> "Đã đạt bài tập Từ vựng"
                                                        else -> "Làm bài tập Từ vựng"
                                                    },
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = if (wordPassed) {
                                                        "Đã đạt mục bắt buộc · Nhấn để ôn thêm"
                                                    } else {
                                                        "Bắt buộc để hoàn thành bài · Đạt ≥60%"
                                                    },
                                                    fontSize = 11.sp,
                                                    color = InkDark.copy(alpha = 0.78f)
                                                )
                                            }
                                        }
                                    }
                                }
                                items(loaded.words, key = { it.id }) { word ->
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = InkDark),
                                        border = BorderStroke(1.dp, CardBorder),
                                        modifier = Modifier.fillMaxWidth().clickable { onNavigateToWord(word.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = word.displayWord,
                                                        fontSize = 22.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TextPrimary,
                                                        fontFamily = NotoSansJP
                                                    )
                                                    word.pitch?.badgeText()?.takeIf { it.isNotEmpty() }?.let { badge ->
                                                        Text(badge, color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                if (word.kanji.isNotEmpty() && word.kana.isNotEmpty()) {
                                                    Text(word.kana, color = SakuraPink, fontSize = 14.sp, fontFamily = NotoSansJP)
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(word.meaningsVi, color = TextSecondary, fontSize = 14.sp, maxLines = 2)
                                            }
                                            IconButton(onClick = { TtsManager.speak(context, word.kana.ifEmpty { word.kanji }, "") }) {
                                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Nghe", tint = SakuraPink)
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> if (loaded.kanji.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Bài này không có chữ Kanji mới.", color = TextSecondary)
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (kanjiExercises.isNotEmpty()) {
                                        val kanjiPassed = "kanji" in passedSections.value || isCompleted
                                        item {
                                            val kanjiResume = remember(lessonId, draftRevision) { draftProgress("kanji") }
                                            Button(
                                                onClick = {
                                                    launchExercises(
                                                        "kanji",
                                                        null,
                                                        "Bài tập Kanji",
                                                        kanjiExercises,
                                                        ExerciseSampler.KANJI_TAB_SESSION_SIZE
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (kanjiPassed) SuccessGreen else NihonRedLight,
                                                    contentColor = if (kanjiPassed) InkDark else TextPrimary
                                                )
                                            ) {
                                                Icon(
                                                    if (kanjiPassed) Icons.Default.CheckCircle else Icons.Default.Quiz,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(horizontalAlignment = Alignment.Start) {
                                                    Text(
                                                        text = when {
                                                            kanjiResume != null -> "Tiếp tục bài tập Kanji ($kanjiResume)"
                                                            kanjiPassed -> "Đã đạt bài tập Kanji"
                                                            else -> "Làm bài tập Kanji"
                                                        },
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = if (kanjiPassed) {
                                                            "Đã đạt mục bắt buộc · Nhấn để ôn thêm"
                                                        } else {
                                                            "Bắt buộc để hoàn thành bài · Đạt ≥60%"
                                                        },
                                                        fontSize = 11.sp,
                                                        color = if (kanjiPassed) InkDark.copy(alpha = 0.78f) else TextPrimary.copy(alpha = 0.85f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    items(loaded.kanji, key = { it.kanji }) { k ->
                                        Card(
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = InkDark),
                                            border = BorderStroke(1.dp, CardBorder),
                                            modifier = Modifier.fillMaxWidth().clickable { onNavigateToKanji(k.kanji) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = k.kanji,
                                                    fontSize = 36.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = GoldAccent,
                                                    fontFamily = NotoSansJP
                                                )
                                                Spacer(modifier = Modifier.width(14.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(k.meanings.joinToString(" • "), color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                                    if (k.onReadings.isNotEmpty()) {
                                                        Text("On: ${k.onReadings.joinToString(", ")}", color = SakuraPink, fontSize = 12.sp, fontFamily = NotoSansJP)
                                                    }
                                                    if (k.kunReadings.isNotEmpty()) {
                                                        Text("Kun: ${k.kunReadings.joinToString(", ")}", color = TextSecondary, fontSize = 12.sp, fontFamily = NotoSansJP)
                                                    }
                                                }
                                                k.strokeCount?.let {
                                                    Text("$it nét", color = TextHint, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            2 -> if (loaded.grammar.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Bài này không có ngữ pháp mới.", color = TextSecondary)
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (grammarExercises.isNotEmpty()) {
                                        val grammarPassed = "grammar" in passedSections.value || isCompleted
                                        item {
                                            val grammarResume = remember(lessonId, draftRevision) { draftProgress("grammar") }
                                            Button(
                                                onClick = {
                                                    launchExercises(
                                                        "grammar",
                                                        null,
                                                        "Bài tập toàn bộ Ngữ pháp",
                                                        grammarExercises,
                                                        ExerciseSampler.LESSON_TAB_SESSION_SIZE
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (grammarPassed) SuccessGreen else SakuraPink,
                                                    contentColor = InkDark
                                                )
                                            ) {
                                                Icon(
                                                    if (grammarPassed) Icons.Default.CheckCircle else Icons.Default.Quiz,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(horizontalAlignment = Alignment.Start) {
                                                    Text(
                                                        text = when {
                                                            grammarResume != null -> "Tiếp tục bài tập Ngữ pháp ($grammarResume)"
                                                            grammarPassed -> "Đã đạt bài tập Ngữ pháp"
                                                            else -> "Làm bài tập Ngữ pháp"
                                                        },
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = if (grammarPassed) {
                                                            "Đã đạt mục bắt buộc · Nhấn để ôn thêm"
                                                        } else {
                                                            "Bắt buộc để hoàn thành bài · Đạt ≥60%"
                                                        },
                                                        fontSize = 11.sp,
                                                        color = InkDark.copy(alpha = 0.78f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    items(loaded.grammar, key = { it.id.ifBlank { it.title } }) { g ->
                                        val perGrammar = grammarExercises.filter { it.targetId == g.id }
                                            .ifEmpty { loaded.grammarExercisesById[g.id].orEmpty() }
                                        Card(
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = InkDark),
                                            border = BorderStroke(1.dp, CardBorder),
                                            modifier = Modifier.fillMaxWidth().clickable {
                                                onNavigateToGrammar(g.id.ifBlank { g.title })
                                            }
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    if (g.level.isNotBlank()) JlptBadge(g.level)
                                                    Text(
                                                        text = g.title,
                                                        color = SakuraPink,
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = NotoSansJP
                                                    )
                                                }
                                                Text(g.shortExplanation, color = TextPrimary, fontSize = 14.sp)
                                                if (perGrammar.isNotEmpty()) {
                                                    val grammarDone = g.id in passedGrammarIds || "grammar" in passedSections.value
                                                    val pointResume = remember(lessonId, g.id, draftRevision) { draftProgress("grammar", g.id) }
                                                    OutlinedButton(
                                                        onClick = {
                                                            launchExercises(
                                                                "grammar",
                                                                g.id,
                                                                g.title,
                                                                perGrammar,
                                                                ExerciseSampler.GRAMMAR_POINT_SESSION_SIZE
                                                            )
                                                        },
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (grammarDone) SuccessGreen.copy(alpha = 0.8f) else GoldAccent.copy(alpha = 0.7f)
                                                        ),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                        modifier = Modifier.height(34.dp)
                                                    ) {
                                                        Icon(
                                                            if (grammarDone) Icons.Default.CheckCircle else Icons.Default.Quiz,
                                                            contentDescription = null,
                                                            tint = if (grammarDone) SuccessGreen else GoldAccent,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = when {
                                                                pointResume != null -> "Tiếp tục ($pointResume)"
                                                                grammarDone -> "Đã đạt bài tập"
                                                                else -> "Làm bài tập riêng"
                                                            },
                                                            color = if (grammarDone) SuccessGreen else GoldAccent,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            3 -> {
                                val kaiwaResume = remember(lessonId, draftRevision) { draftProgress("kaiwa") }
                                LessonKaiwaTab(
                                    dialogues = loaded.kaiwa,
                                    kaiwaExerciseCount = kaiwaExercises.size,
                                    isPracticed = isKaiwaPracticed,
                                    resumeLabel = kaiwaResume?.let { "Tiếp tục Hội thoại ($it)" },
                                    onStartKaiwaExercises = if (kaiwaExercises.isNotEmpty()) {
                                        {
                                            launchExercises(
                                                "kaiwa",
                                                null,
                                                "Luyện thêm Hội thoại",
                                                kaiwaExercises,
                                                ExerciseSampler.KAIWA_TAB_SESSION_SIZE
                                            )
                                        }
                                    } else null,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val exToRun = activeExercises
    if (exToRun != null && exToRun.isNotEmpty()) {
        CurriculumExerciseDialog(
            title = activeExerciseTitle.ifBlank { "Bài tập" },
            exercises = exToRun,
            sessionKey = activeSessionKey,
            initialIndex = activeDraft?.nextIndex ?: 0,
            initialScore = activeDraft?.score ?: 0,
            initialMistakes = activeDraft?.mistakes.orEmpty(),
            initialRetryMode = activeDraft?.isRetryMode ?: false,
            onDismiss = {
                activeExercises = null
                activeGrammarId = null
                activeDraft = null
                activeSessionKey = null
                draftRevision++
            },
            onRetryNewSet = {
                ExerciseSampler.sampleDiverse(activeExerciseBank, activeSessionSize)
            },
            onComplete = { sc, total ->
                activeSessionKey?.let { ExerciseDraftStore.clear(context, it) }
                draftRevision++
                if (total > 0) {
                    viewModel.recordLessonExerciseCompleted(sc, total)
                    val pct = (sc * 100) / total
                    if (activeExerciseSection == "kaiwa") {
                        if (pct >= 60 && !isKaiwaPracticed) {
                            isKaiwaPracticed = true
                            starPrefs.edit().putBoolean(kaiwaDoneKey, true).apply()
                        }
                    } else if (pct >= 60) {
                        val gId = activeGrammarId
                        if (activeExerciseSection == "grammar" && gId != null) {
                            if (gId !in passedGrammarIds) passedGrammarIds.add(gId)
                            val loaded = content
                            val grammarIdsWithExercises = loaded?.grammar
                                ?.filter { g ->
                                    (loaded.grammarExercisesById[g.id]?.isNotEmpty() == true) ||
                                        grammarExercises.any { it.targetId == g.id }
                                }
                                ?.map { it.id }
                                .orEmpty()
                            if (grammarIdsWithExercises.isNotEmpty() && grammarIdsWithExercises.all { it in passedGrammarIds }) {
                                markSectionPassed("grammar")
                            }
                        } else {
                            markSectionPassed(activeExerciseSection)
                            if (activeExerciseSection == "word") {
                                content?.let { loadedContent ->
                                    viewModel.saveLessonSectionLearned(loadedContent, "word") { count ->
                                        if (count > 0) {
                                            Toast.makeText(
                                                context,
                                                "Đã lưu $count từ vựng vào kho đã học!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            } else if (activeExerciseSection == "kanji") {
                                content?.let { loadedContent ->
                                    viewModel.saveLessonSectionLearned(loadedContent, "kanji") { count ->
                                        if (count > 0) {
                                            Toast.makeText(
                                                context,
                                                "Đã lưu $count chữ Kanji vào kho đã học!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            }
                        }
                        if (requiredSections.size == 1) {
                            val starsEarned = when {
                                pct >= 100 -> 3
                                pct >= 80 -> 2
                                else -> 1
                            }
                            if (starsEarned > sessionStars) sessionStars = starsEarned
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun LessonExerciseProgressBar(
    requiredSections: List<String>,
    passedSections: Set<String>,
    passedCount: Int,
    allPassed: Boolean,
    isCompleted: Boolean,
    hasKaiwaExercises: Boolean,
    isKaiwaPracticed: Boolean,
    sectionLabel: (String) -> String,
    onSectionClick: (String) -> Unit
) {
    Surface(
        color = InkDark,
        border = BorderStroke(0.6.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExerciseProgressRing(
                done = if (isCompleted) requiredSections.size.coerceAtLeast(1) else passedCount,
                total = requiredSections.size.coerceAtLeast(1),
                isCompleted = isCompleted || allPassed,
                size = 48.dp,
                strokeWidth = 4.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = when {
                        isCompleted -> "Đã hoàn thành đủ bài tập bắt buộc!"
                        allPassed -> "Đã đạt tất cả mục bắt buộc! Nhấn Hoàn thành để nhận Xu"
                        else -> "Bắt buộc để hoàn thành bài (≥60% mỗi mục)"
                    },
                    color = if (allPassed || isCompleted) SuccessGreen else TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (requiredSections.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        requiredSections.forEach { sec ->
                            val done = sec in passedSections || isCompleted
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (done) SuccessGreen.copy(alpha = 0.16f) else InkMedium,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (done) SuccessGreen.copy(alpha = 0.75f) else CardBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSectionClick(sec) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (done) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (done) SuccessGreen else TextHint,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = sectionLabel(sec),
                                        color = if (done) SuccessGreen else TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = if (done) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (hasKaiwaExercises) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InkMedium,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSectionClick("kaiwa") }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = GoldAccent.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "Tự chọn",
                                    color = GoldAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = if (isKaiwaPracticed) {
                                    "Hội thoại · Đã luyện thêm (không bắt buộc)"
                                } else {
                                    "Hội thoại · Luyện thêm không bắt buộc"
                                },
                                color = TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isKaiwaPracticed) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KanaLessonContent(
    kanaList: List<KanaDbInfo>,
    kanaExerciseCount: Int,
    isKanaPassed: Boolean,
    onStartKanaExercises: () -> Unit,
    onNavigateToKanaHub: (KanaType) -> Unit,
    resumeLabel: String? = null
) {
    val context = LocalContext.current
    val isKatakana = kanaList.firstOrNull()?.script.equals("katakana", ignoreCase = true)
    val kanaType = if (isKatakana) KanaType.KATAKANA else KanaType.HIRAGANA

    val exampleMap = remember(isKatakana) {
        val out = HashMap<String, KanaCharacter>()
        KanaRepository.getAllRows().forEach { row ->
            row.characters.forEach { ch ->
                val key = if (isKatakana) ch.katakana else ch.hiragana
                if (key.isNotEmpty()) out[key] = ch
            }
        }
        out
    }

    val groupedSections = remember(kanaList) {
        val labelForType: (String) -> String = { t ->
            when (t) {
                "base" -> "Chữ cơ bản"
                "dakuten" -> "Âm đục (゛)"
                "handakuten" -> "Âm bán đục (゜)"
                "yoon" -> "Âm ghép (Yōon)"
                "yoon_dakuten" -> "Âm ghép đục"
                "yoon_handakuten" -> "Âm ghép bán đục"
                else -> "Khác"
            }
        }
        val order = listOf("base", "dakuten", "handakuten", "yoon", "yoon_dakuten", "yoon_handakuten", "other")
        kanaList.groupBy { it.type }
            .entries
            .sortedBy { order.indexOf(it.key).let { idx -> if (idx == -1) 99 else idx } }
            .map { (type, chars) -> labelForType(type) to chars }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = InkDark),
                border = BorderStroke(1.dp, SakuraPink.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isKatakana) "Bảng chữ cứng Katakana" else "Bảng chữ mềm Hiragana",
                                color = SakuraPink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = "${kanaList.size} ký tự · Chạm từng ô để nghe phát âm",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    if (kanaExerciseCount > 0) {
                        Button(
                            onClick = onStartKanaExercises,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isKanaPassed) SuccessGreen else GoldAccent,
                                contentColor = InkDark
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                if (isKanaPassed) Icons.Default.CheckCircle else Icons.Default.Quiz,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = when {
                                        resumeLabel != null -> resumeLabel
                                        isKanaPassed -> "Đã đạt bài tập khảo chữ cái"
                                        else -> "Làm bài tập khảo chữ cái"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (isKanaPassed) {
                                        "Đã đạt mục bắt buộc · Nhấn để ôn thêm"
                                    } else {
                                        "Bắt buộc để hoàn thành bài · Đạt ≥60%"
                                    },
                                    fontSize = 11.sp,
                                    color = InkDark.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { onNavigateToKanaHub(kanaType) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GoldAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Brush, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Luyện viết & Flashcard ${if (isKatakana) "Katakana" else "Hiragana"}",
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        groupedSections.forEach { (title, chars) ->
            if (groupedSections.size > 1) {
                item {
                    Text(
                        text = "$title (${chars.size})",
                        color = GoldAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            items(chars.chunked(3)) { rowChars ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowChars.forEach { kn ->
                        val ex = exampleMap[kn.character]
                        val sampleWord = if (isKatakana) ex?.exampleWordKatakana else ex?.exampleWord
                        val sampleMeaning = if (isKatakana) ex?.exampleWordKatakanaMeaning else ex?.exampleWordMeaning
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = InkDark,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { TtsManager.speak(context, kn.character, kn.romaji) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = kn.character,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = kn.romaji,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SakuraPink,
                                    fontFamily = NotoSansJP
                                )
                                if (kn.romajiAlt.isNotEmpty()) {
                                    Text(
                                        text = kn.romajiAlt.joinToString("/"),
                                        fontSize = 10.sp,
                                        color = TextHint,
                                        maxLines = 1
                                    )
                                }
                                kn.strokeCount?.takeIf { it > 0 }?.let { st ->
                                    Text(
                                        text = "$st nét",
                                        fontSize = 10.sp,
                                        color = GoldAccent
                                    )
                                }
                                if (!sampleWord.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = sampleWord,
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                        fontFamily = NotoSansJP,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!sampleMeaning.isNullOrBlank()) {
                                        Text(
                                            text = sampleMeaning,
                                            fontSize = 10.sp,
                                            color = TextHint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat(3 - rowChars.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
