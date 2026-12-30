package com.group02.mobile.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.group02.mobile.R
import com.group02.mobile.data.model.content.DailyKaiwaSpotlight
import com.group02.mobile.data.model.srs.SrsData
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.ui.screens.curriculum.CurriculumJourneyMeta
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.AuthViewModel
import com.group02.mobile.viewmodel.DashboardViewModel
import com.group02.mobile.viewmodel.ReviewViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class HomeGameShortcut(
    @param:DrawableRes val imageRes: Int,
    val title: String,
    val tagline: String,
    val accent: Color
)

private val HOME_GAME_SHORTCUTS = listOf(
    HomeGameShortcut(R.drawable.game_kana_dash, "Kana Dash", "Bắt chữ siêu tốc", GoldAccent),
    HomeGameShortcut(R.drawable.game_mochi_merge, "Mochi Hợp Số", "Ghép số Nhật", SakuraPink),
    HomeGameShortcut(R.drawable.game_karuta_match, "Đấu Bài Karuta", "Nhanh tay tìm thẻ", SuccessGreen),
    HomeGameShortcut(R.drawable.game_kaiten_sushi, "Kaiten Sushi", "Đọc nhanh ăn sushi", NihonRedLight)
)

private data class WeekDayStatus(
    val label: String,
    val dateKey: String,
    val isActive: Boolean,
    val isToday: Boolean
)

private fun resolveGreetingByHour(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 5..10 -> "おはよう"
        in 11..17 -> "こんにちは"
        else -> "こんばんは"
    }
}

private fun buildCurrentWeekStatuses(
    streakDates: List<String>,
    activityLog: Map<String, Int>
): List<WeekDayStatus> {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val todayCal = Calendar.getInstance()
    val todayKey = fmt.format(todayCal.time)

    val monday = Calendar.getInstance().apply {
        firstDayOfWeek = Calendar.MONDAY
        val dow = get(Calendar.DAY_OF_WEEK)
        val delta = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
        add(Calendar.DAY_OF_YEAR, delta)
    }

    val labels = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
    val useStreakDates = streakDates.isNotEmpty()
    val streakSet = streakDates.toSet()

    return labels.mapIndexed { idx, label ->
        val dayCal = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, idx) }
        val key = fmt.format(dayCal.time)
        val active = if (useStreakDates) {
            key in streakSet
        } else {
            (activityLog[key] ?: 0) > 0
        }
        WeekDayStatus(
            label = label,
            dateKey = key,
            isActive = active,
            isToday = key == todayKey
        )
    }
}

@Composable
fun HomeScreen(
    viewModel: AuthViewModel,
    reviewViewModel: ReviewViewModel,
    onNavigateToSetupProfile: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToAlphabet: () -> Unit,
    onNavigateToKanjiList: (String?) -> Unit,
    onNavigateToDictionary: (String?) -> Unit,
    onNavigateToNotificationSetting: () -> Unit,
    onNavigateToReview: () -> Unit,
    onNavigateToDailyLesson: () -> Unit,
    onNavigateToGrammarList: () -> Unit,
    onNavigateToGrammarLevel: (String) -> Unit,
    onNavigateToAiChat: () -> Unit,
    onNavigateToReadingPractice: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToTranslation: () -> Unit,
    onNavigateToObjectScan: () -> Unit,
    onNavigateToPractice: () -> Unit,
    onSignOut: () -> Unit,
    completedLessonsCount: Int = 0,
    totalLessonsCount: Int = 79,
    currentUnitOrder: Int = 1,
    currentUnitTitle: String = "",
    nextLessonTitle: String = "",
    onNavigateToCurriculum: () -> Unit = {},
    onLaunchEntertainment: () -> Unit = {}
) {
    val context = LocalContext.current
    val dashboardViewModel: DashboardViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val wordsToReview by reviewViewModel.wordsToReview.collectAsState()
    val learnedWordsPool by reviewViewModel.learnedWordsPool.collectAsState()
    val newWordsToday by reviewViewModel.newWordsToday.collectAsState()
    val dailyNewWords by reviewViewModel.dailyNewWords.collectAsState()
    val learnedDailyWordIds by reviewViewModel.learnedDailyWordIds.collectAsState()

    val userProgress by dashboardViewModel.userProgress.collectAsState()
    val learnedWordsCount by dashboardViewModel.learnedWordsCount.collectAsState()

    val uiState by viewModel.uiState.collectAsState()
    val userAccount = uiState.userAccount
    val userProfile = uiState.userProfile
    var menuExpanded by remember { mutableStateOf(false) }

    var dailyKaiwaPool by remember { mutableStateOf<List<DailyKaiwaSpotlight>>(emptyList()) }
    var phraseOffset by remember { mutableIntStateOf(0) }
    var spotlightTab by remember { mutableIntStateOf(0) }
    var isCardFlipped by remember { mutableStateOf(false) }
    var skipOffset by remember { mutableIntStateOf(0) }
    var reviewedIdsInSession by remember { mutableStateOf<Set<String>>(emptySet()) }
    var quickReviewedCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
        if (userAccount == null || userProfile == null) {
            viewModel.fetchUserProfile()
        }
        reviewViewModel.startLearnedWordsSync()
        reviewViewModel.fetchDailyPlan()
        dashboardViewModel.loadStats()
        dailyKaiwaPool = runCatching {
            ContentRepository(context).getDailyKaiwaPool(limit = 60)
        }.getOrDefault(emptyList())
    }

    LaunchedEffect(userProfile?.studyLevel) {
        if (userProfile != null) {
            reviewViewModel.fetchDailyNewWords()
        }
    }

    LaunchedEffect(userAccount) {
        if (userAccount != null && !userAccount.profileCompleted) {
            onNavigateToSetupProfile()
        }
    }

    if (uiState.isLoading || userAccount == null || userProfile == null || !userAccount.profileCompleted) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InkBlack),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = NihonRedLight)
        }
    } else {
        val jlptLevel = extractJlptLevel(userProfile.studyLevel)
        val greetingJp = remember { resolveGreetingByHour() }
        val streak = userProgress?.streak ?: 0
        val weekStatuses = remember(userProgress?.streakDates, userProgress?.activityLog) {
            buildCurrentWeekStatuses(
                streakDates = userProgress?.streakDates.orEmpty(),
                activityLog = userProgress?.activityLog.orEmpty()
            )
        }

        val activeBoss = remember(currentUnitOrder) {
            CurriculumJourneyMeta.bossFor(currentUnitOrder)
        }
        val currProgress = if (totalLessonsCount <= 0) 0f else (completedLessonsCount.toFloat() / totalLessonsCount).coerceIn(0f, 1f)

        val remainingCount = (dailyNewWords.size - learnedDailyWordIds.size).coerceAtLeast(0)
        val dailyGoal = dailyNewWords.size.coerceAtLeast(1)
        val completedGoal = learnedDailyWordIds.size.coerceAtMost(dailyGoal)
        val ringProgress = (completedGoal.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)

        val dayOfYear = remember { Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }
        val dailyPhrase = remember(dailyKaiwaPool, phraseOffset, dayOfYear) {
            if (dailyKaiwaPool.isEmpty()) null
            else dailyKaiwaPool[(dayOfYear + phraseOffset) % dailyKaiwaPool.size]
        }

        val fullFlashcardPool = remember(wordsToReview, learnedWordsPool) {
            val map = LinkedHashMap<String, SrsData>()
            wordsToReview.forEach { if (it.wordId.isNotBlank()) map[it.wordId] = it }
            learnedWordsPool.forEach { if (it.wordId.isNotBlank()) map.putIfAbsent(it.wordId, it) }
            map.values.toList()
        }
        val activeDeck = remember(fullFlashcardPool, reviewedIdsInSession) {
            val remaining = fullFlashcardPool.filter { it.wordId !in reviewedIdsInSession }
            if (remaining.isNotEmpty()) remaining else fullFlashcardPool
        }
        val currentCard = activeDeck.getOrNull(if (activeDeck.isNotEmpty()) skipOffset % activeDeck.size else 0)
        val hasFlashcardPool = fullFlashcardPool.isNotEmpty()
        var userSelectedTab by remember { mutableStateOf(false) }
        LaunchedEffect(hasFlashcardPool) {
            if (!userSelectedTab) {
                spotlightTab = if (hasFlashcardPool) 0 else 1
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InkBlack)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // ── 1. COMPACT DYNAMIC TOP BAR ─────────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = greetingJp,
                            color = SakuraPink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = NotoSansJP
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = userAccount.displayName,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextPrimary,
                                fontFamily = NotoSansJP,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = GoldAccent.copy(alpha = 0.18f),
                                border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = jlptLevel,
                                    color = GoldAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = InkDark,
                            border = BorderStroke(1.dp, WarningOrange.copy(alpha = 0.5f)),
                            modifier = Modifier.clickable { onNavigateToDashboard() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.streak_flame_hero),
                                    contentDescription = "Chuỗi học",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "$streak",
                                    color = WarningOrange,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = NotoSansJP
                                )
                            }
                        }

                        Box(modifier = Modifier.wrapContentSize()) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(InkDark)
                                    .border(1.5.dp, NihonRedLight, CircleShape)
                                    .clickable { menuExpanded = true },
                                contentAlignment = Alignment.Center
                            ) {
                                if (userProfile.avatarUrl.isNotEmpty()) {
                                    AsyncImage(
                                        model = userProfile.avatarUrl,
                                        contentDescription = "Avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Text(
                                        text = safeAvatar(userProfile.photoUrl),
                                        fontSize = 22.sp
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                modifier = Modifier
                                    .background(InkDark)
                                    .border(1.dp, CardBorder, RoundedCornerShape(8.dp))
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Xem thông tin", color = TextPrimary, fontFamily = NotoSansJP) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Person, contentDescription = null, tint = SakuraPink)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onNavigateToProfile()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Tiến trình học tập", color = TextPrimary, fontFamily = NotoSansJP) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Leaderboard, contentDescription = null, tint = SakuraPink)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onNavigateToDashboard()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Nhắc nhở học tập", color = NihonRedLight, fontFamily = NotoSansJP) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Notifications, contentDescription = null, tint = SakuraPink)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onNavigateToNotificationSetting()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Đăng xuất", color = NihonRedLight, fontFamily = NotoSansJP) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = NihonRedLight)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onSignOut()
                                    }
                                )
                            }
                        }
                    }
                }

                // ── SCROLLABLE HOME BODY ───────────────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // ── 1b. 7-DAY WEEKLY STREAK STRIP ──────────────────────────
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = InkDark,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToDashboard() }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Chuỗi học $streak ngày",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = "$learnedWordsCount từ đã học →",
                                    color = GoldAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = NotoSansJP
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                weekStatuses.forEach { day ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        day.isActive -> WarningOrange.copy(alpha = 0.25f)
                                                        day.isToday -> GoldAccent.copy(alpha = 0.1f)
                                                        else -> InkMedium
                                                    }
                                                )
                                                .border(
                                                    width = if (day.isToday || day.isActive) 1.4.dp else 0.7.dp,
                                                    color = when {
                                                        day.isActive -> WarningOrange
                                                        day.isToday -> GoldAccent
                                                        else -> CardBorder
                                                    },
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (day.isActive) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Đã học",
                                                    tint = WarningOrange,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            } else if (day.isToday) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(GoldAccent)
                                                )
                                            }
                                        }
                                        Text(
                                            text = day.label,
                                            color = when {
                                                day.isToday -> GoldAccent
                                                day.isActive -> WarningOrange
                                                else -> TextHint
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = if (day.isToday || day.isActive) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ── 2. HERO CURRICULUM CARD WITH ACTIVE BOSS ───────────────
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = InkDark,
                        border = BorderStroke(1.3.dp, GoldAccent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToCurriculum() }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF3A141A),
                                            Color(0xFF23151B),
                                            InkDark
                                        )
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = GoldAccent.copy(alpha = 0.16f),
                                        border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = "Chương $currentUnitOrder • ${activeBoss.nameVi}",
                                            color = GoldAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = "$completedLessonsCount/$totalLessonsCount bài",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Text(
                                            text = "Lộ trình học N5",
                                            color = TextPrimary,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = NotoSansJP
                                        )
                                        Text(
                                            text = nextLessonTitle.ifBlank {
                                                currentUnitTitle.ifBlank { "22 chủ đề · $totalLessonsCount bài học" }
                                            },
                                            color = TextSecondary,
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            fontFamily = NotoSansJP
                                        )
                                        LinearProgressIndicator(
                                            progress = { currProgress },
                                            color = GoldAccent,
                                            trackColor = Color.White.copy(alpha = 0.14f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            gapSize = 0.dp,
                                            drawStopIndicator = {}
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = GoldAccent
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = "Tiếp tục học",
                                                    color = InkBlack,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                    contentDescription = null,
                                                    tint = InkBlack,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(86.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(
                                                        GoldAccent.copy(alpha = 0.28f),
                                                        Color.Transparent
                                                    )
                                                )
                                            )
                                            .border(1.2.dp, GoldAccent.copy(alpha = 0.45f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = activeBoss.drawableRes),
                                            contentDescription = activeBoss.nameVi,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(78.dp)
                                                .clip(CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ── 3b. 2-TAB SPOTLIGHT: MINI FLASHCARD & DAILY KAIWA ──────
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = InkDark,
                        border = BorderStroke(
                            1.dp,
                            if (spotlightTab == 0) GoldAccent.copy(alpha = 0.42f) else SakuraPink.copy(alpha = 0.38f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Segmented Tab Switcher
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(InkBlack, RoundedCornerShape(12.dp))
                                    .border(0.8.dp, CardBorder, RoundedCornerShape(12.dp))
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    0 to "Ôn nhanh từ cũ",
                                    1 to "Câu giao tiếp"
                                ).forEach { (idx, label) ->
                                    val selected = spotlightTab == idx
                                    val tabAccent = if (idx == 0) GoldAccent else SakuraPink
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (selected) tabAccent.copy(alpha = 0.2f) else Color.Transparent)
                                            .border(
                                                width = if (selected) 1.dp else 0.dp,
                                                color = if (selected) tabAccent.copy(alpha = 0.7f) else Color.Transparent,
                                                shape = RoundedCornerShape(9.dp)
                                            )
                                            .clickable {
                                                userSelectedTab = true
                                                spotlightTab = idx
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) tabAccent else TextSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NotoSansJP
                                            )
                                            if (idx == 0 && wordsToReview.isNotEmpty()) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = NihonRedLight
                                                ) {
                                                    Text(
                                                        text = "${wordsToReview.size}",
                                                        color = Color.White,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (spotlightTab == 0) {
                                // TAB 0: 3D MINI FLASHCARD
                                if (currentCard == null) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Bạn chưa có từ đã học",
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NotoSansJP
                                        )
                                        Text(
                                            text = "Học vài từ mới để mở chế độ lật thẻ ôn nhanh ngay tại đây!",
                                            color = TextSecondary,
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center
                                        )
                                        Button(
                                            onClick = onNavigateToDailyLesson,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = InkBlack)
                                        ) {
                                            Text("Học từ mới ngay", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    }
                                } else {
                                    val flipAngle by animateFloatAsState(
                                        targetValue = if (isCardFlipped) 180f else 0f,
                                        animationSpec = tween(durationMillis = 360),
                                        label = "homeMiniFlip"
                                    )
                                    val frontWord = currentCard.word.ifBlank { currentCard.hiragana }
                                    val readingText = listOfNotNull(
                                        currentCard.hiragana.takeIf { it.isNotBlank() && it != frontWord },
                                        currentCard.romaji.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")

                                    if (quickReviewedCount > 0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Đã ôn nhanh phiên này: $quickReviewedCount từ",
                                                color = SuccessGreen,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = if (wordsToReview.any { it.wordId == currentCard.wordId }) "Đến hạn ôn" else "Từ đã học",
                                                color = TextHint,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = InkBlack,
                                        border = BorderStroke(
                                            1.2.dp,
                                            if (flipAngle <= 90f) GoldAccent.copy(alpha = 0.5f) else SakuraPink.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(174.dp)
                                            .graphicsLayer {
                                                rotationY = flipAngle
                                                cameraDistance = 12f * density
                                            }
                                            .clickable {
                                                isCardFlipped = !isCardFlipped
                                                SoundEffectManager.playCardFlipSound()
                                            }
                                    ) {
                                        if (flipAngle <= 90f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(12.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .align(Alignment.TopCenter),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = InkMedium,
                                                        modifier = Modifier.clickable {
                                                            isCardFlipped = false
                                                            skipOffset++
                                                        }
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Refresh,
                                                                contentDescription = "Đổi thẻ",
                                                                tint = TextSecondary,
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                            Text("Đổi thẻ", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                                        }
                                                    }

                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        if (currentCard.level.isNotBlank()) {
                                                            Surface(
                                                                shape = RoundedCornerShape(6.dp),
                                                                color = GoldAccent.copy(alpha = 0.16f)
                                                            ) {
                                                                Text(
                                                                    text = currentCard.level,
                                                                    color = GoldAccent,
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                        IconButton(
                                                            onClick = { TtsManager.speak(context, frontWord, currentCard.romaji) },
                                                            modifier = Modifier
                                                                .size(32.dp)
                                                                .clip(CircleShape)
                                                                .background(GoldAccent.copy(alpha = 0.16f))
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                                contentDescription = "Nghe phát âm",
                                                                tint = GoldAccent,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                Text(
                                                    text = frontWord,
                                                    color = TextPrimary,
                                                    fontSize = if (frontWord.length > 5) 28.sp else 38.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = NotoSansJP,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier
                                                        .align(Alignment.Center)
                                                        .padding(horizontal = 12.dp)
                                                )

                                                Text(
                                                    text = "Chạm để lật xem nghĩa",
                                                    color = TextHint,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.align(Alignment.BottomCenter)
                                                )
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer { rotationY = 180f }
                                                    .padding(14.dp)
                                            ) {
                                                IconButton(
                                                    onClick = { TtsManager.speak(context, frontWord, currentCard.romaji) },
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(SakuraPink.copy(alpha = 0.16f))
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                        contentDescription = "Nghe phát âm",
                                                        tint = SakuraPink,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }

                                                Column(
                                                    modifier = Modifier
                                                        .align(Alignment.Center)
                                                        .padding(horizontal = 12.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = frontWord,
                                                        color = TextSecondary,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = NotoSansJP
                                                    )
                                                    if (readingText.isNotBlank()) {
                                                        Text(
                                                            text = readingText,
                                                            color = GoldAccent,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            fontFamily = NotoSansJP,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                    Text(
                                                        text = currentCard.meanings.ifBlank { "Chưa có nghĩa" },
                                                        color = TextPrimary,
                                                        fontSize = 18.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (isCardFlipped) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    reviewViewModel.processReview(currentCard, 0)
                                                    SoundEffectManager.playIncorrectSound()
                                                    isCardFlipped = false
                                                    skipOffset++
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(42.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, NihonRedLight),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NihonRedLight)
                                            ) {
                                                Text("Chưa nhớ ↺", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            }
                                            Button(
                                                onClick = {
                                                    reviewViewModel.processReview(currentCard, 4)
                                                    SoundEffectManager.playCorrectSound()
                                                    reviewedIdsInSession = reviewedIdsInSession + currentCard.wordId
                                                    quickReviewedCount++
                                                    isCardFlipped = false
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(42.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = SuccessGreen,
                                                    contentColor = InkBlack
                                                )
                                            ) {
                                                Text("Nhớ rồi ✓", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }
                            } else {
                                // TAB 1: DAILY KAIWA PHRASE
                                if (dailyPhrase != null) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(SakuraPink.copy(alpha = 0.08f), Color.Transparent)
                                                ),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = dailyPhrase.topicVi.ifBlank { "Hội thoại hàng ngày" },
                                                color = TextHint,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = InkMedium,
                                                border = BorderStroke(0.7.dp, CardBorder),
                                                modifier = Modifier.clickable { phraseOffset++ }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Refresh,
                                                        contentDescription = "Đổi câu",
                                                        tint = TextSecondary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text("Đổi câu", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = dailyPhrase.jp,
                                                    color = TextPrimary,
                                                    fontSize = 17.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = NotoSansJP,
                                                    lineHeight = 23.sp
                                                )
                                                if (dailyPhrase.romaji.isNotBlank()) {
                                                    Text(
                                                        text = dailyPhrase.romaji,
                                                        color = TextSecondary,
                                                        fontSize = 12.sp,
                                                        fontFamily = NotoSansJP
                                                    )
                                                }
                                                Text(
                                                    text = dailyPhrase.vi,
                                                    color = SakuraPink,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                            IconButton(
                                                onClick = { TtsManager.speak(context, dailyPhrase.jp, dailyPhrase.romaji) },
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(SakuraPink.copy(alpha = 0.16f))
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = "Nghe câu giao tiếp",
                                                    tint = SakuraPink
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Đang tải câu giao tiếp...",
                                        color = TextHint,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // ── 3. DAILY PLAN CARD (CIRCULAR PROGRESS RING) ────────────
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = InkDark,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(68.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val strokeWidth = 7.dp.toPx()
                                        val inset = strokeWidth / 2f
                                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                                        drawArc(
                                            color = Color.White.copy(alpha = 0.12f),
                                            startAngle = 0f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = arcSize,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            color = GoldAccent,
                                            startAngle = -90f,
                                            sweepAngle = 360f * ringProgress,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = arcSize,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                        )
                                    }
                                    Text(
                                        text = "$completedGoal/$dailyGoal",
                                        color = GoldAccent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Kế hoạch hôm nay",
                                        color = SakuraPink,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP
                                    )
                                    Text(
                                        text = "Đã học hôm nay: $newWordsToday từ",
                                        color = TextPrimary,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "Đang chờ ôn tập: ${wordsToReview.size} từ",
                                        color = if (wordsToReview.isNotEmpty()) NihonRedLight else TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (wordsToReview.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onNavigateToDailyLesson,
                                    enabled = dailyNewWords.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GoldAccent,
                                        contentColor = InkDark,
                                        disabledContainerColor = InkLight,
                                        disabledContentColor = TextSecondary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = "Học từ mới ($remainingCount)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                }
                                Button(
                                    onClick = onNavigateToReview,
                                    enabled = wordsToReview.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NihonRedLight,
                                        contentColor = TextPrimary,
                                        disabledContainerColor = InkLight,
                                        disabledContentColor = TextSecondary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = "Ôn tập (${wordsToReview.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // ── 4. 2x2 STUDY HUB GRID + PRACTICE BANNER ────────────────
                    Text(
                        text = "Kho học tập",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontFamily = NotoSansJP
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (jlptLevel == "N5") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HomeHubTile(
                                    title = "Bảng chữ cái",
                                    subtitle = "Hiragana & Katakana",
                                    jpMark = "あア",
                                    accent = SakuraPink,
                                    onClick = onNavigateToAlphabet,
                                    modifier = Modifier.weight(1f)
                                )
                                HomeHubTile(
                                    title = "Từ vựng N5",
                                    subtitle = "$learnedWordsCount từ đã học",
                                    jpMark = "語彙",
                                    accent = GoldAccent,
                                    onClick = { onNavigateToDictionary(jlptLevel) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HomeHubTile(
                                    title = "Hán tự N5",
                                    subtitle = "Tra cứu & luyện viết",
                                    jpMark = "漢字",
                                    accent = NihonRedLight,
                                    onClick = { onNavigateToKanjiList(jlptLevel) },
                                    modifier = Modifier.weight(1f)
                                )
                                HomeHubTile(
                                    title = "Ngữ pháp N5",
                                    subtitle = "Mẫu câu & bài tập",
                                    jpMark = "文法",
                                    accent = Color(0xFF64B5F6),
                                    onClick = { onNavigateToGrammarLevel(jlptLevel) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HomeHubTile(
                                    title = "Từ vựng $jlptLevel",
                                    subtitle = "$learnedWordsCount từ đã học",
                                    jpMark = "語彙",
                                    accent = GoldAccent,
                                    onClick = { onNavigateToDictionary(jlptLevel) },
                                    modifier = Modifier.weight(1f)
                                )
                                HomeHubTile(
                                    title = "Hán tự $jlptLevel",
                                    subtitle = "Tra cứu & luyện viết",
                                    jpMark = "漢字",
                                    accent = NihonRedLight,
                                    onClick = { onNavigateToKanjiList(jlptLevel) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HomeHubTile(
                                    title = "Ngữ pháp $jlptLevel",
                                    subtitle = "Mẫu câu & bài tập",
                                    jpMark = "文法",
                                    accent = Color(0xFF64B5F6),
                                    onClick = { onNavigateToGrammarLevel(jlptLevel) },
                                    modifier = Modifier.weight(1f)
                                )
                                HomeHubTile(
                                    title = "Đọc hiểu",
                                    subtitle = "Luyện đọc theo cấp độ",
                                    jpMark = "読解",
                                    accent = SakuraPink,
                                    onClick = onNavigateToReadingPractice,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        LessonCard(
                            title = "Luyện tập & Đọc hiểu",
                            subtitle = "Ôn tập thông minh, sổ từ & đọc hiểu",
                            jpText = "練習",
                            color = Color(0xFF81C784),
                            onClick = onNavigateToPractice
                        )
                    }

                    // ── 5. QUICK ENTERTAINMENT STRIP (4 UNITY GAMES) ───────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Giải trí nhanh",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = "Mở sảnh game →",
                            color = GoldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onLaunchEntertainment() }
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(HOME_GAME_SHORTCUTS) { game ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = InkDark,
                                border = BorderStroke(1.dp, game.accent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .width(136.dp)
                                    .clickable { onLaunchEntertainment() }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = game.imageRes),
                                        contentDescription = game.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(82.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = game.title,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NotoSansJP,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = game.tagline,
                                            color = game.accent,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun HomeHubTile(
    title: String,
    subtitle: String,
    jpMark: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = InkDark,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .height(110.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Text(
                text = jpMark,
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent.copy(alpha = 0.12f),
                fontFamily = NotoSansJP,
                modifier = Modifier.align(Alignment.BottomEnd)
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = jpMark,
                        color = accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun LessonCard(
    title: String,
    subtitle: String,
    jpText: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = InkDark),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = jpText,
                    fontSize = 24.sp,
                    color = color,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 14.sp,
                    fontFamily = NotoSansJP
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = TextHint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

fun extractJlptLevel(studyLevel: String): String {
    return when {
        studyLevel.contains("N1") -> "N1"
        studyLevel.contains("N2") -> "N2"
        studyLevel.contains("N3") -> "N3"
        studyLevel.contains("N4") -> "N4"
        else -> "N5"
    }
}
