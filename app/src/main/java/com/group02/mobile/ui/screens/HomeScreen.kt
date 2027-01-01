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
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.group02.mobile.R
import com.group02.mobile.data.model.content.DailyKaiwaSpotlight
import com.group02.mobile.data.model.omikuji.OmikujiDailyRecord
import com.group02.mobile.data.model.omikuji.OmikujiFortune
import com.group02.mobile.data.model.srs.SrsData
import com.group02.mobile.data.remote.DailyQuestsRemote
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.data.repository.OmikujiRepository
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.screens.curriculum.CurriculumJourneyMeta
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.AuthViewModel
import com.group02.mobile.viewmodel.DashboardViewModel
import com.group02.mobile.viewmodel.KanjiViewModel
import com.group02.mobile.viewmodel.ReviewViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class HomeGameShortcut(
    @param:DrawableRes val imageRes: Int,
    val title: String,
    val tagline: String,
    val accent: Color
)

private fun homeGameShortcuts(): List<HomeGameShortcut> = listOf(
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
    kanjiViewModel: KanjiViewModel,
    onNavigateToSetupProfile: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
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
    onLaunchEntertainment: () -> Unit = {},
    onNavigateToKanjiPractice: () -> Unit = {},
    onNavigateToOmikuji: () -> Unit = {},
    onNavigateToShop: () -> Unit = {},
    onNavigateToDailyQuests: () -> Unit = {},
    onNavigateToFriends: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val dashboardViewModel: DashboardViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val wordsToReview by reviewViewModel.wordsToReview.collectAsState()
    val learnedWordsPool by reviewViewModel.learnedWordsPool.collectAsState()
    val newWordsToday by reviewViewModel.newWordsToday.collectAsState()
    val dailyNewWords by reviewViewModel.dailyNewWords.collectAsState()
    val learnedDailyWordIds by reviewViewModel.learnedDailyWordIds.collectAsState()
    val learnedKanjiMap by kanjiViewModel.learnedKanjiMap.collectAsState()
    val nowMillis = remember(learnedKanjiMap) { System.currentTimeMillis() }
    val dueKanjiCount = remember(learnedKanjiMap, nowMillis) {
        learnedKanjiMap.values.count { !it.isMastered && it.nextReviewTime <= nowMillis }
    }
    val learnedKanjiCount = learnedKanjiMap.size
    val masteredKanjiCount = remember(learnedKanjiMap) {
        learnedKanjiMap.values.count { it.isMastered }
    }

    val userProgress by dashboardViewModel.userProgress.collectAsState()
    val learnedWordsCount by dashboardViewModel.learnedWordsCount.collectAsState()

    val uiState by viewModel.uiState.collectAsState()
    val userAccount = uiState.userAccount
    val userProfile = uiState.userProfile
    val uiStyle = NihonlishThemeState.uiStyle

    var todayOmikuji by remember { mutableStateOf<OmikujiDailyRecord?>(null) }
    var dailyQuestsSummary by remember { mutableStateOf<DailyQuestsRemote?>(null) }
    var socialSummary by remember { mutableStateOf<com.group02.mobile.data.remote.SocialOverviewRemote?>(null) }
    val homeScope = rememberCoroutineScope()
    LaunchedEffect(userAccount?.uid) {
        todayOmikuji = OmikujiRepository.getTodayRecord(context)
        todayOmikuji = OmikujiRepository.syncFromCloud(context)
        NihonlishShopState.loadLocal(context)
        NihonlishBackendClient.getShopInventory()?.let { remote ->
            NihonlishShopState.applyRemote(
                context = context,
                gold = remote.gold,
                ownedIds = remote.ownedIds,
                streakFreezes = remote.streakFreezes,
                omikujiTickets = remote.omikujiTickets,
                equippedBannerId = remote.equippedBannerId,
                equippedFrameId = remote.equippedFrameId,
                equippedTitleId = remote.equippedTitleId,
                equippedSlipStyleId = remote.equippedSlipStyleId
            )
        }
        dailyQuestsSummary = NihonlishBackendClient.getDailyQuests()
        socialSummary = NihonlishBackendClient.getSocialOverview()
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                todayOmikuji = OmikujiRepository.getTodayRecord(context)
                homeScope.launch {
                    NihonlishBackendClient.getDailyQuests()?.let { dailyQuestsSummary = it }
                    NihonlishBackendClient.getSocialOverview()?.let { socialSummary = it }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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
                val hasWp = NihonlishThemeState.hasActiveWallpaper
                val topBarBg = when (uiStyle) {
                    NihonlishUiStyle.SHOJI_GLASS -> InkDarkSolid.copy(alpha = if (NihonlishThemeState.isDarkMode) 0.76f else 0.84f)
                    else -> if (hasWp) InkDarkSolid.copy(alpha = if (NihonlishThemeState.isDarkMode) 0.90f else 0.94f) else InkDark
                }
                val topBarShape = if (uiStyle == NihonlishUiStyle.WAGASHI_SOFT) {
                    RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                } else {
                    RoundedCornerShape(0.dp)
                }
                Surface(
                    shape = topBarShape,
                    color = topBarBg,
                    border = if (uiStyle == NihonlishUiStyle.WAGASHI_SOFT) BorderStroke(1.3.dp, SakuraPink.copy(alpha = 0.42f)) else null,
                    shadowElevation = when (uiStyle) {
                        NihonlishUiStyle.WAGASHI_SOFT -> 3.dp
                        NihonlishUiStyle.SHOJI_GLASS -> 4.dp
                        else -> if (hasWp) 3.dp else 0.dp
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val rankTitleVi = remember(userAccount.totalPoints) {
                        when {
                            userAccount.totalPoints < 200 -> "Tân binh"
                            userAccount.totalPoints < 600 -> "Tập sự"
                            userAccount.totalPoints < 1500 -> "Học giả"
                            userAccount.totalPoints < 3000 -> "Cao thủ Kanji"
                            userAccount.totalPoints < 6000 -> "Kiếm sĩ"
                            else -> "Bậc thầy"
                        }
                    }
                    val equippedFrameId = NihonlishShopState.equippedFrameId
                    val equippedTitle = profileTitleById(NihonlishShopState.equippedTitleId)
                    val displayRankTitleVi = equippedTitle?.titleVi ?: rankTitleVi
                    val avatarShape = nihonStyleAvatarShape(uiStyle)
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(52.dp)
                        ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(avatarShape)
                                .background(InkDark)
                                .border(
                                    width = if (equippedFrameId.isNotBlank()) 0.dp else if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) 2.2.dp else 1.4.dp,
                                    color = if (equippedFrameId.isNotBlank()) Color.Transparent else if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) GoldAccent else NihonRedLight,
                                    shape = avatarShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                userProfile.avatarUrl.isNotEmpty() -> {
                                    AsyncImage(
                                        model = userProfile.avatarUrl,
                                        contentDescription = "Ảnh đại diện",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(avatarShape)
                                    )
                                }
                                userProfile.photoUrl.isBlank() || userProfile.photoUrl == "👤" -> {
                                    Image(
                                        painter = painterResource(id = R.drawable.avatar_default_nihonlish),
                                        contentDescription = "Ảnh đại diện mặc định",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(avatarShape)
                                    )
                                }
                                else -> {
                                    Text(
                                        text = safeAvatar(userProfile.photoUrl),
                                        fontSize = 24.sp
                                    )
                                }
                            }
                        }
                            AvatarFrameRing(
                                frameId = equippedFrameId,
                                size = 52.dp,
                                shape = avatarShape
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = userAccount.displayName.ifBlank { "Học viên" },
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary,
                                    fontFamily = NotoSansJP,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                val badgeShape = nihonStyleChipShape(uiStyle)
                                Surface(
                                    shape = badgeShape,
                                    color = if (uiStyle == NihonlishUiStyle.WASHI_EDITORIAL) Color.Transparent else GoldAccent.copy(alpha = 0.18f),
                                    border = BorderStroke(
                                        if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) 1.4.dp else 0.9.dp,
                                        GoldAccent.copy(alpha = 0.7f)
                                    )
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = greetingJp,
                                    color = SakuraPink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = "·",
                                    color = TextHint,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = displayRankTitleVi,
                                    color = equippedTitle?.accent ?: GoldAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = NotoSansJP,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val streakShape = if (uiStyle == NihonlishUiStyle.WASHI_EDITORIAL) {
                            RoundedCornerShape(4.dp)
                        } else {
                            RoundedCornerShape(999.dp)
                        }
                        if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) {
                            Box(
                                modifier = Modifier
                                    .clip(streakShape)
                                    .background(darkenFor3DLedge(WarningOrange, 0.72f), streakShape)
                                    .padding(bottom = 2.5.dp)
                                    .clickable { onNavigateToDashboard() }
                            ) {
                                Surface(
                                    shape = streakShape,
                                    color = InkDark,
                                    border = BorderStroke(1.8.dp, WarningOrange.copy(alpha = 0.75f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
                                        if (NihonlishShopState.streakFreezes > 0) {
                                            Icon(
                                                imageVector = Icons.Default.Shield,
                                                contentDescription = "Bùa bảo vệ chuỗi",
                                                tint = AizomeIndigo,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = streakShape,
                                color = InkDark,
                                border = BorderStroke(1.dp, WarningOrange.copy(alpha = 0.55f)),
                                modifier = Modifier.clickable { onNavigateToDashboard() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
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
                                    if (NihonlishShopState.streakFreezes > 0) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = "Bùa bảo vệ chuỗi",
                                            tint = AizomeIndigo,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }

                        NihonStyleIconButton(
                            onClick = { onNavigateToShop() },
                            containerColor = InkMedium,
                            size = 38.dp
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = "Cửa hàng",
                                tint = GoldAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        NihonStyleIconButton(
                            onClick = { onNavigateToSettings() },
                            containerColor = InkMedium,
                            size = 38.dp
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Cài đặt",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                }

                when (uiStyle) {
                    NihonlishUiStyle.PLAYFUL_3D -> {
                        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(CardBorder))
                        Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(darkenFor3DLedge(CardBorder, 0.72f)))
                    }
                    NihonlishUiStyle.MANGA_INK -> {
                        val ink = if (NihonlishThemeState.isDarkMode) Color(0xFFF0ECE4) else Color(0xFF1A171D)
                        Box(modifier = Modifier.fillMaxWidth().height(2.2.dp).background(ink))
                    }
                    NihonlishUiStyle.SHIBUYA_NEON -> {
                        val n1 = if (NihonlishThemeState.isDarkMode) Color(0xFFFF4D9D) else Color(0xFFD81B60)
                        val n2 = if (NihonlishThemeState.isDarkMode) Color(0xFF00E5FF) else Color(0xFF00838F)
                        Box(modifier = Modifier.fillMaxWidth().height(1.8.dp).background(Brush.horizontalGradient(listOf(n1, n2))))
                    }
                    NihonlishUiStyle.SHOJI_GLASS -> {
                        val wood = if (NihonlishThemeState.isDarkMode) Color(0xFF9C7654) else Color(0xFF8C5E3C)
                        val woodDark = if (NihonlishThemeState.isDarkMode) Color(0xFF5D422C) else Color(0xFF5E3B22)
                        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(wood))
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(woodDark))
                    }
                    NihonlishUiStyle.WAGASHI_SOFT -> Unit
                    else -> HorizontalDivider(color = CardBorder, thickness = 0.8.dp)
                }

                // ── SCROLLABLE HOME BODY ───────────────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // ── 1. DAILY OMIKUJI RESULT CARD (COMPACT, TOP POSITION) ───
                    val drawnRecord = todayOmikuji
                    val omikujiFortune = drawnRecord?.entry?.fortune
                    val omikujiAccent = when (omikujiFortune) {
                        OmikujiFortune.DAIKICHI -> NihonRedLight
                        OmikujiFortune.CHUKICHI -> GoldAccent
                        OmikujiFortune.SHOKICHI -> SuccessGreen
                        OmikujiFortune.KICHI -> AizomeIndigo
                        OmikujiFortune.SUEKICHI -> WarningOrange
                        OmikujiFortune.KYO -> Color(0xFF9C7CB8)
                        OmikujiFortune.DAIKYO -> ErrorRed
                        null -> GoldAccent
                    }
                    NihonStyleCard(
                        borderColor = omikujiAccent.copy(alpha = 0.6f),
                        accentStripeColor = omikujiAccent,
                        onClick = onNavigateToOmikuji,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(omikujiAccent.copy(alpha = 0.12f), Color.Transparent)
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            if (drawnRecord == null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.omikuji_cylinder_box),
                                        contentDescription = "Rút quẻ Omikuji",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Rút quẻ Omikuji",
                                                color = TextPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = NotoSansJP
                                            )
                                            NihonStyleBadge(text = "CHƯA RÚT", accent = omikujiAccent)
                                        }
                                        Text(
                                            text = "Lắc ống xăm nhận tục ngữ Nhật hôm nay",
                                            color = TextSecondary,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    NihonStyleButton(
                                        onClick = onNavigateToOmikuji,
                                        containerColor = NihonRedLight,
                                        contentColor = OnAccentLight,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text("Rút ngay", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                    }
                                }
                            } else {
                                val entry = drawnRecord.entry
                                val f = entry.fortune
                                val slipBg = if (NihonlishThemeState.isDarkMode) Color(0xFF28211E) else Color(0xFFFFFAF0)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            NihonStyleBadge(
                                                text = "${f.kanji} · ${f.nameVi}",
                                                accent = omikujiAccent
                                            )
                                            Text(
                                                text = "Quẻ hôm nay",
                                                color = TextHint,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            if (drawnRecord.isTied) {
                                                NihonStyleBadge(text = "Đã buộc", accent = SuccessGreen)
                                            }
                                        }
                                        Text(
                                            text = entry.jp,
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = NotoSansJP,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "“${entry.vi}”",
                                            color = TextSecondary,
                                            fontSize = 12.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            lineHeight = 16.sp
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = slipBg,
                                        border = BorderStroke(1.5.dp, omikujiAccent),
                                        modifier = Modifier.width(48.dp)
                                    ) {
                                        Text(
                                            text = f.kanji.toCharArray().joinToString("\n"),
                                            color = omikujiAccent,
                                            fontSize = if (f.kanji.length == 1) 22.sp else 18.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = NotoSansJP,
                                            lineHeight = 20.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ── 1B. DAILY QUESTS & MILESTONE CHESTS CARD ────────────────
                    val dqPoints = dailyQuestsSummary?.totalPoints ?: 0
                    val dqMax = (dailyQuestsSummary?.maxPoints ?: 100).coerceAtLeast(1)
                    val dqReadyChests = dailyQuestsSummary?.chests?.count { it.unlocked && !it.claimed } ?: 0
                    val dqAccent = if (dqReadyChests > 0) GoldAccent else AizomeIndigo
                    NihonStyleCard(
                        borderColor = dqAccent.copy(alpha = if (dqReadyChests > 0) 0.78f else 0.50f),
                        accentStripeColor = dqAccent,
                        onClick = onNavigateToDailyQuests,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(
                                    id = if (dqReadyChests > 0) R.drawable.quest_chest_gold else R.drawable.quest_chest_wood
                                ),
                                contentDescription = "Nhiệm vụ hằng ngày",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, dqAccent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Nhiệm vụ hằng ngày",
                                        color = TextPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP
                                    )
                                    if (dqReadyChests > 0) {
                                        NihonStyleBadge(
                                            text = "Mở rương! ($dqReadyChests)",
                                            accent = GoldAccent
                                        )
                                    } else {
                                        Text(
                                            text = "$dqPoints/$dqMax đ",
                                            color = GoldAccent,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                NihonStyleProgressBar(
                                    progress = (dqPoints.toFloat() / dqMax).coerceIn(0f, 1f),
                                    color = if (dqReadyChests > 0) GoldAccent else AizomeIndigo,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = dqAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // ── 1C. FRIENDS & POSTCARDS INBOX CARD ───────────────────────
                    val hFriends = socialSummary?.friends?.size ?: 0
                    val hIncoming = socialSummary?.incomingRequests?.size ?: 0
                    val hUnread = socialSummary?.unreadInboxCount ?: 0
                    val hAlertCount = hIncoming + hUnread
                    val hTargetTab = when {
                        hUnread > 0 -> 2
                        hIncoming > 0 -> 1
                        else -> 0
                    }
                    val hAccent = if (hAlertCount > 0) SakuraPink else GoldAccent
                    NihonStyleCard(
                        borderColor = hAccent.copy(alpha = if (hAlertCount > 0) 0.72f else 0.42f),
                        accentStripeColor = hAccent,
                        onClick = { onNavigateToFriends(hTargetTab) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(hAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Group,
                                    contentDescription = "Bạn bè & Hộp thư",
                                    tint = hAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Bạn bè & Hộp thư",
                                    color = TextPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = when {
                                        hUnread > 0 -> "$hUnread thiệp tiếng Nhật chưa đọc"
                                        hIncoming > 0 -> "$hIncoming lời mời kết bạn đang chờ"
                                        hFriends > 0 -> "$hFriends bạn học · Tìm bạn & gửi thiệp"
                                        else -> "Tìm bằng mã NH-... hoặc tên · Gửi thiệp"
                                    },
                                    color = TextSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (hAlertCount > 0) {
                                NihonStyleBadge(
                                    text = "$hAlertCount mới",
                                    accent = SakuraPink
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = GoldAccent.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Tìm bạn",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Tìm bạn",
                                            color = GoldAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ── 2. HERO CURRICULUM CARD WITH ACTIVE BOSS ───────────────
                    NihonStyleCard(
                        borderColor = GoldAccent.copy(alpha = 0.6f),
                        accentStripeColor = NihonRedLight,
                        large = true,
                        onClick = onNavigateToCurriculum,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            HeroGradientStart,
                                            HeroGradientMid,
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f, fill = false)
                                    ) {
                                        if (uiStyle == NihonlishUiStyle.WASHI_EDITORIAL) {
                                            Surface(
                                                shape = RoundedCornerShape(2.dp),
                                                color = NihonRedLight
                                            ) {
                                                Text(
                                                    text = "道",
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = NotoSansJP,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        NihonStyleBadge(
                                            text = "Chương $currentUnitOrder • ${activeBoss.nameVi}",
                                            accent = GoldAccent
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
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
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Lộ trình học $jlptLevel",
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
                                        NihonStyleProgressBar(
                                            progress = currProgress,
                                            color = GoldAccent,
                                            trackColor = InkLight
                                        )
                                        NihonStyleButton(
                                            onClick = onNavigateToCurriculum,
                                            containerColor = NihonRedLight,
                                            contentColor = OnAccentLight,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = "Tiếp tục học",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }

                                    val bossShape = nihonStyleAvatarShape(uiStyle)
                                    Box(
                                        modifier = Modifier
                                            .size(86.dp)
                                            .clip(bossShape)
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(
                                                        GoldAccent.copy(alpha = 0.28f),
                                                        Color.Transparent
                                                    )
                                                )
                                            )
                                            .border(
                                                if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) 2.2.dp else 1.2.dp,
                                                GoldAccent.copy(alpha = 0.55f),
                                                bossShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = activeBoss.drawableRes),
                                            contentDescription = activeBoss.nameVi,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(78.dp)
                                                .clip(bossShape)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ── 3b. 2-TAB SPOTLIGHT: MINI FLASHCARD & DAILY KAIWA ──────
                    NihonStyleCard(
                        borderColor = if (spotlightTab == 0) GoldAccent.copy(alpha = 0.45f) else SakuraPink.copy(alpha = 0.42f),
                        accentStripeColor = if (spotlightTab == 0) GoldAccent else SakuraPink,
                        large = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Segmented Tab Switcher
                            NihonStyleTabBar(
                                tabs = listOf(
                                    NihonTabItem(
                                        label = "Ôn nhanh từ cũ",
                                        badge = wordsToReview.takeIf { it.isNotEmpty() }?.size?.toString(),
                                        accent = GoldAccent
                                    ),
                                    NihonTabItem(
                                        label = "Câu giao tiếp",
                                        accent = SakuraPink
                                    )
                                ),
                                selectedIndex = spotlightTab,
                                onSelectTab = { idx ->
                                    userSelectedTab = true
                                    spotlightTab = idx
                                }
                            )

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
                                        NihonStyleButton(
                                            onClick = onNavigateToDailyLesson,
                                            containerColor = GoldAccent,
                                            contentColor = OnAccent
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
                                            NihonStyleOutlinedButton(
                                                onClick = {
                                                    reviewViewModel.processReview(currentCard, 0)
                                                    SoundEffectManager.playIncorrectSound()
                                                    isCardFlipped = false
                                                    skipOffset++
                                                },
                                                modifier = Modifier.weight(1f),
                                                borderColor = NihonRedLight,
                                                contentColor = NihonRedLight,
                                                contentPadding = PaddingValues(vertical = 10.dp)
                                            ) {
                                                Text("Chưa nhớ ↺", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            }
                                            NihonStyleButton(
                                                onClick = {
                                                    reviewViewModel.processReview(currentCard, 4)
                                                    SoundEffectManager.playCorrectSound()
                                                    reviewedIdsInSession = reviewedIdsInSession + currentCard.wordId
                                                    quickReviewedCount++
                                                    isCardFlipped = false
                                                },
                                                modifier = Modifier.weight(1f),
                                                containerColor = SuccessGreen,
                                                contentColor = OnAccentLight,
                                                contentPadding = PaddingValues(vertical = 10.dp)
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

                    // ── 2c. 7-DAY WEEKLY STREAK STRIP (after Ôn nhanh từ cũ) ────
                    NihonStyleCard(
                        accentStripeColor = WarningOrange,
                        onClick = onNavigateToDashboard,
                        modifier = Modifier.fillMaxWidth()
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

                            val dayShape = nihonStyleIconShape(uiStyle)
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
                                                .size(if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) 34.dp else 32.dp)
                                                .clip(dayShape)
                                                .background(
                                                    when {
                                                        day.isActive && uiStyle == NihonlishUiStyle.PLAYFUL_3D -> WarningOrange
                                                        day.isActive -> WarningOrange.copy(alpha = 0.25f)
                                                        day.isToday -> GoldAccent.copy(alpha = 0.1f)
                                                        else -> InkMedium
                                                    }
                                                )
                                                .border(
                                                    width = when {
                                                        uiStyle == NihonlishUiStyle.PLAYFUL_3D && (day.isToday || day.isActive) -> 2.dp
                                                        day.isToday || day.isActive -> 1.4.dp
                                                        else -> 0.7.dp
                                                    },
                                                    color = when {
                                                        day.isActive -> if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) darkenFor3DLedge(WarningOrange, 0.78f) else WarningOrange
                                                        day.isToday -> GoldAccent
                                                        else -> CardBorder
                                                    },
                                                    shape = dayShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (day.isActive) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Đã học",
                                                    tint = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) Color.White else WarningOrange,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            } else if (day.isToday) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(dayShape)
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

                    // ── 3. DAILY PLAN CARD (CIRCULAR PROGRESS RING) ────────────
                    NihonStyleCard(
                        accentStripeColor = GoldAccent,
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
                                            color = InkLight,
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
                                        text = "Chờ ôn từ vựng: ${wordsToReview.size} từ",
                                        color = if (wordsToReview.isNotEmpty()) NihonRedLight else TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (wordsToReview.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                    Text(
                                        text = if (dueKanjiCount > 0) {
                                            "Chờ ôn Kanji: $dueKanjiCount chữ"
                                        } else {
                                            "Kanji đã học: $learnedKanjiCount chữ"
                                        },
                                        color = if (dueKanjiCount > 0) NihonRedLight else TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (dueKanjiCount > 0) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NihonStyleButton(
                                    onClick = onNavigateToDailyLesson,
                                    enabled = dailyNewWords.isNotEmpty(),
                                    modifier = Modifier.weight(1f),
                                    containerColor = GoldAccent,
                                    contentColor = OnAccentLight,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 11.dp)
                                ) {
                                    Text(
                                        text = "Học từ mới ($remainingCount)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                }
                                NihonStyleButton(
                                    onClick = onNavigateToReview,
                                    enabled = wordsToReview.isNotEmpty(),
                                    modifier = Modifier.weight(1f),
                                    containerColor = NihonRedLight,
                                    contentColor = OnAccentLight,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 11.dp)
                                ) {
                                    Text(
                                        text = "Ôn từ (${wordsToReview.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                }
                            }

                            HorizontalDivider(
                                color = CardBorder.copy(alpha = 0.75f),
                                thickness = 0.8.dp
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateToKanjiPractice() },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val kanjiIconShape = nihonStyleIconShape(uiStyle)
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(kanjiIconShape)
                                        .background(SakuraPink.copy(alpha = 0.14f))
                                        .border(1.dp, SakuraPink.copy(alpha = 0.45f), kanjiIconShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "漢字",
                                        color = SakuraPink,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Ôn tập Kanji",
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = NotoSansJP
                                        )
                                        if (dueKanjiCount > 0) {
                                            NihonStyleBadge(
                                                text = "$dueKanjiCount đến hạn",
                                                accent = NihonRedLight
                                            )
                                        }
                                    }
                                    Text(
                                        text = when {
                                            dueKanjiCount > 0 -> "Ôn thẻ SRS Hán tự để giữ trí nhớ lâu"
                                            learnedKanjiCount > 0 -> "Thuộc $masteredKanjiCount/$learnedKanjiCount chữ · Luyện thêm"
                                            else -> "Học & ôn thẻ nhớ Kanji theo Hán–Việt"
                                        },
                                        color = TextSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                NihonStyleButton(
                                    onClick = onNavigateToKanjiPractice,
                                    containerColor = if (dueKanjiCount > 0) SakuraPink else AizomeIndigo,
                                    contentColor = OnAccentLight,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = if (dueKanjiCount > 0) "Ôn ngay" else "Luyện thẻ",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // ── 4. STUDY HUB (Grid in Classic/3D, Book Index in Editorial) ──
                    NihonStyleSectionHeader(
                        title = "Kho học tập",
                        jpCaption = "学習"
                    )

                    val hubItems = remember(jlptLevel, learnedWordsCount, dueKanjiCount, learnedKanjiCount) {
                        val kanjiSubtitle = when {
                            dueKanjiCount > 0 -> "$dueKanjiCount cần ôn · $learnedKanjiCount đã học"
                            learnedKanjiCount > 0 -> "$learnedKanjiCount chữ đã học"
                            else -> "Tra cứu & luyện viết"
                        }
                        if (jlptLevel == "N5") {
                            listOf(
                                Triple("Bảng chữ cái", "Hiragana & Katakana", "あア") to (SakuraPink to onNavigateToAlphabet),
                                Triple("Từ vựng N5", "$learnedWordsCount từ đã học", "語彙") to (GoldAccent to { onNavigateToDictionary(jlptLevel) }),
                                Triple("Hán tự N5", kanjiSubtitle, "漢字") to (NihonRedLight to { onNavigateToKanjiList(jlptLevel) }),
                                Triple("Ngữ pháp N5", "Mẫu câu & bài tập", "文法") to (AizomeIndigo to { onNavigateToGrammarLevel(jlptLevel) })
                            )
                        } else {
                            listOf(
                                Triple("Từ vựng $jlptLevel", "$learnedWordsCount từ đã học", "語彙") to (GoldAccent to { onNavigateToDictionary(jlptLevel) }),
                                Triple("Hán tự $jlptLevel", kanjiSubtitle, "漢字") to (NihonRedLight to { onNavigateToKanjiList(jlptLevel) }),
                                Triple("Ngữ pháp $jlptLevel", "Mẫu câu & bài tập", "文法") to (AizomeIndigo to { onNavigateToGrammarLevel(jlptLevel) }),
                                Triple("Đọc hiểu", "Luyện đọc theo cấp độ", "読解") to (SakuraPink to onNavigateToReadingPractice)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (uiStyle == NihonlishUiStyle.WASHI_EDITORIAL) {
                            NihonStyleCard(
                                accentStripeColor = AizomeIndigo,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    hubItems.forEachIndexed { idx, (info, styleAction) ->
                                        val (title, subtitle, jpMark) = info
                                        val (accent, action) = styleAction
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(onClick = action)
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(2.dp),
                                                color = accent.copy(alpha = 0.12f),
                                                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
                                            ) {
                                                Box(
                                                    modifier = Modifier.size(width = 48.dp, height = 38.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = jpMark,
                                                        color = accent,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = NotoSansJP
                                                    )
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = title,
                                                    color = TextPrimary,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = NotoSansJP
                                                )
                                                Text(
                                                    text = subtitle,
                                                    color = TextSecondary,
                                                    fontSize = 12.sp
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                tint = TextHint,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        if (idx < hubItems.lastIndex) {
                                            HorizontalDivider(
                                                color = CardBorder,
                                                thickness = 0.8.dp,
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            hubItems.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { (info, styleAction) ->
                                        val (title, subtitle, jpMark) = info
                                        val (accent, action) = styleAction
                                        HomeHubTile(
                                            title = title,
                                            subtitle = subtitle,
                                            jpMark = jpMark,
                                            accent = accent,
                                            onClick = action,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        LessonCard(
                            title = "Luyện tập & Đọc hiểu",
                            subtitle = "Ôn tập thông minh, sổ từ & đọc hiểu",
                            jpText = "練習",
                            color = SuccessGreen,
                            onClick = onNavigateToPractice
                        )
                    }

                    // ── 5. QUICK ENTERTAINMENT STRIP (4 UNITY GAMES) ───────────
                    NihonStyleSectionHeader(
                        title = "Giải trí nhanh",
                        jpCaption = "遊戯",
                        trailing = {
                            Text(
                                text = "Mở sảnh →",
                                color = GoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onLaunchEntertainment() }
                            )
                        }
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(homeGameShortcuts()) { game ->
                            NihonStyleCard(
                                borderColor = game.accent.copy(alpha = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) 0.7f else 0.35f),
                                accentStripeColor = game.accent,
                                onClick = onLaunchEntertainment,
                                modifier = Modifier.width(136.dp)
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
                                            .clip(
                                                RoundedCornerShape(
                                                    if (uiStyle == NihonlishUiStyle.WASHI_EDITORIAL) 3.dp else 12.dp
                                                )
                                            )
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
    val uiStyle = NihonlishThemeState.uiStyle
    NihonStyleCard(
        borderColor = accent.copy(alpha = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) 0.72f else 0.35f),
        ledgeColor = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) darkenFor3DLedge(accent, 0.72f) else null,
        accentStripeColor = accent,
        onClick = onClick,
        modifier = modifier.height(if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) 116.dp else 110.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) 0.18f else 0.12f),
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
                NihonStyleBadge(text = jpMark, accent = accent)

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) FontWeight.ExtraBold else FontWeight.Bold,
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
    val uiStyle = NihonlishThemeState.uiStyle
    NihonStyleCard(
        borderColor = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) color.copy(alpha = 0.65f) else CardBorder,
        accentStripeColor = color,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val iconShape = nihonStyleIconShape(uiStyle)
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(iconShape)
                    .background(color.copy(alpha = 0.15f))
                    .then(
                        if (uiStyle == NihonlishUiStyle.WASHI_EDITORIAL) Modifier.border(1.dp, color.copy(alpha = 0.65f), iconShape)
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = jpText,
                    fontSize = 22.sp,
                    color = color,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 13.sp,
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
