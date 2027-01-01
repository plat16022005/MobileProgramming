package com.group02.mobile.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.group02.mobile.R
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.remote.ProfileGameOverview
import com.group02.mobile.data.remote.SocialOverviewRemote
import com.group02.mobile.data.remote.UserAchievementRecord
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.utils.TtsVoicePreset
import com.group02.mobile.viewmodel.AuthViewModel
import com.group02.mobile.viewmodel.CurriculumViewModel
import com.group02.mobile.viewmodel.DashboardViewModel
import com.group02.mobile.viewmodel.KanjiViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private data class LearnerRank(
    val titleJp: String,
    val titleVi: String,
    val minPoints: Int,
    val nextPoints: Int?
)

private fun resolveRank(points: Int): LearnerRank = when {
    points < 200 -> LearnerRank("初心者", "Tân binh", 0, 200)
    points < 600 -> LearnerRank("見習い", "Tập sự", 200, 600)
    points < 1500 -> LearnerRank("学習者", "Học giả", 600, 1500)
    points < 3000 -> LearnerRank("漢字使い", "Cao thủ Kanji", 1500, 3000)
    points < 6000 -> LearnerRank("侍", "Kiếm sĩ tiếng Nhật", 3000, 6000)
    else -> LearnerRank("達人", "Bậc thầy Nihonlish", 6000, null)
}

internal fun achievementDrawableRes(id: String): Int = when (id) {
    "starter" -> R.drawable.badge_starter
    "first_lesson", "lesson_15", "lesson_40" -> R.drawable.badge_lesson
    "lesson_3star_15" -> R.drawable.badge_crown
    "kana_master" -> R.drawable.badge_kana
    "n5_graduate" -> R.drawable.badge_crown
    "boss_first", "boss_5", "boss_12" -> R.drawable.badge_boss
    "boss_perfect" -> R.drawable.badge_crown
    "streak_3", "streak_7", "streak_14", "streak_30", "streak_100" -> R.drawable.badge_streak
    "active_days_15" -> R.drawable.badge_calendar
    "vocab_10", "vocab_50", "vocab_150", "vocab_300", "vocab_master_50", "vocab_master_150" -> R.drawable.badge_vocab
    "kanji_10", "kanji_30", "kanji_80", "kanji_master_20", "kanji_200" -> R.drawable.badge_kanji
    "reviews_50", "reviews_200" -> R.drawable.badge_lesson
    "accuracy_80", "accuracy_92" -> R.drawable.badge_accuracy
    "gamer_all_4", "gamer_pro", "gamer_legend", "gamer_combo_20" -> R.drawable.badge_gamer
    "gold_collector", "points_1500" -> R.drawable.badge_coin
    "omikuji_first", "omikuji_15", "omikuji_50", "omikuji_daikichi_3" -> R.drawable.badge_omikuji
    else -> R.drawable.badge_starter
}

private fun resolveAchievementCategory(badge: UserAchievementRecord): String {
    if (badge.category.isNotBlank()) return badge.category
    return when {
        badge.id.startsWith("boss_") -> "boss"
        badge.id.startsWith("streak_") || badge.id.startsWith("active_days_") -> "streak"
        badge.id.startsWith("vocab_") -> "vocab"
        badge.id.startsWith("kanji_") -> "kanji"
        badge.id.startsWith("reviews_") || badge.id.startsWith("accuracy_") -> "practice"
        badge.id.startsWith("gamer_") || badge.id == "gold_collector" || badge.id == "points_1500" -> "game"
        badge.id.startsWith("omikuji_") -> "omikuji"
        else -> "journey"
    }
}

private fun resolveAchievementTier(badge: UserAchievementRecord): String {
    if (badge.tier.isNotBlank()) return badge.tier
    return when (badge.id) {
        "n5_graduate", "boss_perfect", "streak_30", "streak_100", "vocab_300", "vocab_master_150", "kanji_master_20", "kanji_200", "accuracy_92", "omikuji_daikichi_3" -> "platinum"
        "lesson_40", "lesson_3star_15", "boss_12", "streak_14", "vocab_150", "vocab_master_50", "kanji_80", "reviews_200", "gamer_legend", "gamer_combo_20", "points_1500", "omikuji_50" -> "gold"
        "lesson_15", "boss_5", "streak_7", "active_days_15", "vocab_50", "kanji_30", "accuracy_80", "gamer_pro", "gold_collector", "omikuji_15" -> "silver"
        else -> "bronze"
    }
}

private fun tierColor(tier: String): Color = if (NihonlishThemeState.isDarkMode) {
    when (tier) {
        "platinum" -> Color(0xFF80DEEA)
        "gold" -> Color(0xFFFFD54F)
        "silver" -> Color(0xFFCBD5E1)
        else -> Color(0xFFE09145)
    }
} else {
    when (tier) {
        "platinum" -> Color(0xFF0E7490)
        "gold" -> Color(0xFFB68210)
        "silver" -> Color(0xFF64748B)
        else -> Color(0xFFA65E2E)
    }
}

private fun tierLabelVi(tier: String): String = when (tier) {
    "platinum" -> "Bạch Kim"
    "gold" -> "Vàng"
    "silver" -> "Bạc"
    else -> "Đồng"
}

private fun categoryLabelVi(category: String): String =
    ACHIEVEMENT_CATEGORIES.firstOrNull { it.first == category }?.second ?: "Huy hiệu"

private val ACHIEVEMENT_CATEGORIES = listOf(
    "all" to "Tất cả",
    "journey" to "Lộ trình",
    "boss" to "Đấu Boss",
    "streak" to "Chuỗi học",
    "vocab" to "Từ vựng",
    "kanji" to "Kanji",
    "practice" to "Ôn tập",
    "game" to "Giải trí",
    "omikuji" to "Rút quẻ"
)

private data class GameCardMeta(
    val gameId: String,
    @param:DrawableRes val imageRes: Int,
    val title: String,
    val accent: Color
)

private fun gameCards(): List<GameCardMeta> = listOf(
    GameCardMeta("collect_letter", R.drawable.game_kana_dash, "Kana Dash", GoldAccent),
    GameCardMeta("merge_number", R.drawable.game_mochi_merge, "Mochi Hợp Số", SakuraPink),
    GameCardMeta("karuta_match", R.drawable.game_karuta_match, "Đấu Bài Karuta", SuccessGreen),
    GameCardMeta("kaiten_sushi", R.drawable.game_kaiten_sushi, "Kaiten Sushi", NihonRedLight)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: AuthViewModel,
    kanjiViewModel: KanjiViewModel,
    curriculumViewModel: CurriculumViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: () -> Unit,
    onNavigateToChangePassword: () -> Unit,
    onNavigateToPlacementTest: () -> Unit = {},
    onNavigateToDashboard: () -> Unit = {},
    onNavigateToNotificationSetting: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToShop: () -> Unit = {},
    onNavigateToFriends: (Int) -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val dashboardViewModel: DashboardViewModel = viewModel()

    val uiState by viewModel.uiState.collectAsState()
    val account = uiState.userAccount
    val profile = uiState.userProfile
    val isUploadingAvatar by viewModel.isUploadingAvatar.collectAsState()

    val userProgress by dashboardViewModel.userProgress.collectAsState()
    val learnedWordsCount by dashboardViewModel.learnedWordsCount.collectAsState()
    val accuracyPercent by dashboardViewModel.accuracyPercent.collectAsState()

    val learnedKanjiMap by kanjiViewModel.learnedKanjiMap.collectAsState()
    val completedLessonIds by curriculumViewModel.completedLessonIds.collectAsState()
    val completedUnitIds by curriculumViewModel.completedUnitIds.collectAsState()
    val units by curriculumViewModel.units.collectAsState()

    var gameOverview by remember { mutableStateOf<ProfileGameOverview?>(null) }
    var socialOverview by remember { mutableStateOf<SocialOverviewRemote?>(null) }
    var achievements by remember { mutableStateOf<List<UserAchievementRecord>>(emptyList()) }
    var isSyncingAchievements by remember { mutableStateOf(true) }
    var achievementError by remember { mutableStateOf<String?>(null) }
    var syncNonce by remember { mutableIntStateOf(0) }
    var sfxEnabled by remember { mutableStateOf(true) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var voicePreset by remember { mutableStateOf(TtsVoicePreset.FEMALE_1) }
    var showPersonalInfo by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showAllAchievementsDialog by remember { mutableStateOf(false) }
    var selectedBadgeForDetail by remember { mutableStateOf<UserAchievementRecord?>(null) }
    var showWardrobeDialog by remember { mutableStateOf(false) }
    var wardrobeInitialTab by remember { mutableIntStateOf(0) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { viewModel.uploadAndSaveAvatar(it, context) }
    }

    LaunchedEffect(Unit) {
        SoundEffectManager.init(context)
        TtsManager.init(context)
        sfxEnabled = SoundEffectManager.isSoundEnabled
        speechRate = TtsManager.defaultSpeechRate
        voicePreset = TtsManager.defaultVoicePreset
        dashboardViewModel.loadStats()
        gameOverview = runCatching { NihonlishBackendClient.getProfileOverview() }.getOrNull()
        socialOverview = NihonlishBackendClient.getSocialOverview()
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
    }

    LaunchedEffect(syncNonce) {
        isSyncingAchievements = true
        achievementError = null
        val syncResult = runCatching {
            NihonlishBackendClient.getAchievementsSmart(forceSync = syncNonce > 0)
        }
        syncResult.onSuccess { resp ->
            achievements = resp.items
            if (resp.newlyUnlockedIds.isNotEmpty()) {
                val badgePrefs = context.applicationContext.getSharedPreferences(
                    "nihonlish_celebrated_badges",
                    android.content.Context.MODE_PRIVATE
                )
                val prefKey = "seen_${account?.uid ?: "default"}"
                val seenIds = badgePrefs.getStringSet(prefKey, emptySet()).orEmpty()
                val unseenIds = resp.newlyUnlockedIds.filter { it !in seenIds }
                if (unseenIds.isNotEmpty()) {
                    badgePrefs.edit().putStringSet(prefKey, seenIds + unseenIds).apply()
                    SoundEffectManager.playCollectSound()
                    Toast.makeText(
                        context,
                        "Chúc mừng! Bạn vừa mở khóa ${unseenIds.size} huy hiệu mới!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }.onFailure { err ->
            achievementError = err.message ?: "Chưa thể đồng bộ thành tựu."
        }
        isSyncingAchievements = false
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
                title = "Hồ sơ cá nhân",
                jpCaption = "個人",
                onNavigateBack = onNavigateBack,
                actions = {
                    NihonStyleFilterChip(
                        selected = false,
                        onClick = onNavigateToEdit,
                        label = "Sửa",
                        accent = SakuraPink
                    )
                    NihonStyleIconButton(
                        onClick = onNavigateToSettings,
                        size = 36.dp
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Cài đặt",
                            tint = TextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            )

            if (profile == null || account == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NihonRedLight)
                }
            } else {
                val learnedKanjiCount = learnedKanjiMap.size
                val masteredKanjiCount = learnedKanjiMap.values.count { it.isMastered }
                val completedLessons = completedLessonIds.size
                val totalLessons = units.sumOf { it.lessons.size }.takeIf { it > 0 } ?: 79
                val completedUnits = completedUnitIds.size
                val totalUnits = units.size.takeIf { it > 0 } ?: 22

                val totalPoints = maxOf(account.totalPoints, gameOverview?.totalPoints ?: 0)
                val gold = gameOverview?.gold ?: 0
                val streak = userProgress?.streak ?: 0
                val totalReviews = userProgress?.totalReviews ?: 0
                val rank = resolveRank(totalPoints)
                val rankProgress = if (rank.nextPoints == null) {
                    1f
                } else {
                    ((totalPoints - rank.minPoints).toFloat() / (rank.nextPoints - rank.minPoints).toFloat())
                        .coerceIn(0f, 1f)
                }

                val joinedText = remember(account.createdAt) {
                    if (account.createdAt > 0L) {
                        SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(Date(account.createdAt))
                    } else ""
                }

                val unlockedBadgesCount = achievements.count { it.unlocked }

                val last28Days = remember(userProgress?.activityLog) {
                    val log = userProgress?.activityLog.orEmpty()
                    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    val cal = Calendar.getInstance()
                    cal.add(Calendar.DAY_OF_YEAR, -27)
                    buildList {
                        repeat(28) {
                            val key = keyFmt.format(cal.time)
                            add(key to (log[key] ?: 0))
                            cal.add(Calendar.DAY_OF_YEAR, 1)
                        }
                    }
                }
                val activeDays = last28Days.count { it.second > 0 }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // ── 1. Hộ chiếu Nihonlish (Hero Banner + Overlapping Avatar) ──
                    NihonStyleCard(
                        borderColor = GoldAccent.copy(alpha = 0.55f),
                        accentStripeColor = GoldAccent,
                        large = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val equippedBanner = profileBannerById(NihonlishShopState.equippedBannerId)
                        val equippedBannerRes = equippedBanner?.drawableRes
                            ?: R.drawable.profile_passport_banner
                        val profileAvatarShape = nihonStyleAvatarShape()

                        Box(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Crisp full-color hero artwork — zero fog over upper art
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(148.dp)
                                ) {
                                    Image(
                                        painter = painterResource(equippedBannerRes),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    // Subtle bottom-lip feather only where artwork meets card surface
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(36.dp)
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        InkDarkSolid.copy(alpha = 0.72f)
                                                    )
                                                )
                                            )
                                    )
                                    // Floating frosted "Trang trí" pill button
                                    Surface(
                                        onClick = {
                                            SoundEffectManager.playButtonClickSound()
                                            wardrobeInitialTab = 0
                                            showWardrobeDialog = true
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color(0xB316141A),
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.78f)),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Palette,
                                                contentDescription = "Trang trí hồ sơ",
                                                tint = GoldAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Trang trí",
                                                color = Color.White,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    if (equippedBanner != null) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0x9916141A),
                                            border = BorderStroke(0.6.dp, Color(0xFFFFE082).copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = equippedBanner.jpLabel,
                                                color = Color(0xFFFFE082),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NotoSansJP,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                // Clean solid card body
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(InkDarkSolid)
                                        .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Row 1: aligns tightly with the protruding 46dp bottom of the avatar
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Spacer(modifier = Modifier.width(104.dp))
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 46.dp),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = profile.displayName.ifBlank { "Học viên Nihonlish" },
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary,
                                                fontFamily = NotoSansJP,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${rank.titleJp} · ${rank.titleVi}",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = GoldAccent,
                                                fontFamily = NotoSansJP,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // Row 2: full-width metadata row directly under the avatar (eliminates empty white gap)
                                    val equippedTitle = profileTitleById(NihonlishShopState.equippedTitleId)
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        itemVerticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (equippedTitle != null) {
                                            NihonStyleBadge(
                                                text = "${equippedTitle.titleJp} · ${equippedTitle.titleVi}",
                                                accent = equippedTitle.accent
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = NihonRed.copy(alpha = 0.28f),
                                            border = BorderStroke(1.dp, NihonRedLight.copy(alpha = 0.8f))
                                        ) {
                                            Text(
                                                text = "Mục tiêu: ${profile.studyLevel.ifBlank { "Chưa đánh giá" }}",
                                                color = SakuraPink,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = NotoSansJP,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                        if (joinedText.isNotBlank()) {
                                            Text(
                                                text = "Từ $joinedText",
                                                color = TextSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (rank.nextPoints != null) {
                                                    "Tiến độ thăng hạng"
                                                } else {
                                                    "Đã đạt danh hiệu cao nhất"
                                                },
                                                color = TextSecondary,
                                                fontSize = 11.sp
                                            )
                                            Text(
                                                text = if (rank.nextPoints != null) {
                                                    "$totalPoints / ${rank.nextPoints} điểm"
                                                } else {
                                                    "$totalPoints điểm"
                                                },
                                                color = GoldAccent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        NihonStyleProgressBar(
                                            progress = rankProgress,
                                            color = GoldAccent,
                                            trackColor = InkMedium.copy(alpha = 0.8f)
                                        )
                                    }

                                    HorizontalDivider(color = CardBorder.copy(alpha = 0.7f), thickness = 0.8.dp)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        HeaderMetricItem(value = "$streak ngày", label = "Chuỗi học", accent = SakuraPink)
                                        HeaderMetricItem(value = "$totalPoints", label = "Tổng điểm", accent = GoldAccent)
                                        HeaderMetricItem(
                                            value = "$gold",
                                            label = "Xu game",
                                            accent = GoldAccent,
                                            iconRes = R.drawable.ic_game_coin
                                        )
                                    }
                                }
                            }

                            // Overlapping avatar anchored across banner / card boundary
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .padding(start = 18.dp, top = 100.dp)
                                    .size(94.dp)
                            ) {
                                // Solid halo backing so avatar & frame separate crisply from artwork
                                Box(
                                    modifier = Modifier
                                        .size(90.dp)
                                        .clip(profileAvatarShape)
                                        .background(InkDarkSolid)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(86.dp)
                                        .clip(profileAvatarShape)
                                        .border(
                                            width = if (NihonlishShopState.equippedFrameId.isBlank()) 2.dp else 0.5.dp,
                                            color = if (NihonlishShopState.equippedFrameId.isBlank()) GoldAccent else Color.Transparent,
                                            shape = profileAvatarShape
                                        )
                                        .clickable {
                                            imagePickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        profile.avatarUrl.isNotEmpty() -> {
                                            AsyncImage(
                                                model = profile.avatarUrl,
                                                contentDescription = "Ảnh đại diện",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        profile.photoUrl.isBlank() || profile.photoUrl == "👤" -> {
                                            Image(
                                                painter = painterResource(R.drawable.avatar_default_nihonlish),
                                                contentDescription = "Ảnh đại diện mặc định",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        else -> {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(InkDark),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = safeAvatar(profile.photoUrl),
                                                    fontSize = 42.sp
                                                )
                                            }
                                        }
                                    }

                                    if (isUploadingAvatar) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(InkMedium.copy(alpha = 0.65f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = GoldAccent,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(Color(0xA61E1B18))
                                            .padding(vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Đổi ảnh",
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                AvatarFrameRing(
                                    frameId = NihonlishShopState.equippedFrameId,
                                    size = 94.dp,
                                    shape = profileAvatarShape
                                )
                            }
                        }
                    }

                    // ── 1B. Bạn bè & Hộp thư (Friend Code + Unread Badge) ──────
                    val sFriends = socialOverview?.friends?.size ?: 0
                    val sIncoming = socialOverview?.incomingRequests?.size ?: 0
                    val sUnread = socialOverview?.unreadInboxCount ?: 0
                    val sCode = socialOverview?.myFriendCode.orEmpty()
                    @Suppress("DEPRECATION")
                    val profileClipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                    val sTargetTab = when {
                        sUnread > 0 -> 2
                        sIncoming > 0 -> 1
                        else -> 0
                    }
                    NihonStyleCard(
                        borderColor = if (sUnread + sIncoming > 0) SakuraPink.copy(alpha = 0.72f) else GoldAccent.copy(alpha = 0.45f),
                        accentStripeColor = if (sUnread + sIncoming > 0) SakuraPink else GoldAccent,
                        onClick = { onNavigateToFriends(sTargetTab) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SakuraPink.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Group,
                                    contentDescription = "Bạn bè",
                                    tint = SakuraPink,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Bạn bè & Hộp thư",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = if (sCode.isNotBlank()) "Mã: $sCode · $sFriends bạn" else "$sFriends bạn học",
                                    color = TextSecondary,
                                    fontSize = 11.5.sp
                                )
                            }
                            if (sCode.isNotBlank()) {
                                NihonStyleIconButton(
                                    onClick = {
                                        profileClipboard.setText(androidx.compose.ui.text.AnnotatedString(sCode))
                                        SoundEffectManager.playButtonClickSound()
                                        Toast.makeText(context, "Đã sao chép mã $sCode!", Toast.LENGTH_SHORT).show()
                                    },
                                    size = 34.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Sao chép mã kết bạn",
                                        tint = GoldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (sUnread + sIncoming > 0) {
                                NihonStyleBadge(
                                    text = "${sUnread + sIncoming} mới",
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

                    // ── 2. Thành tích học tập (2×2 Grid with Kanji Tiles) ──────
                    NihonStyleSectionHeader(
                        title = "Thành tích học tập",
                        jpCaption = "記録",
                        trailing = {
                            TextButton(
                                onClick = onNavigateToDashboard,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Xem thống kê",
                                    color = SakuraPink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SnapshotStatCard(
                                monogram = "語",
                                title = "Từ vựng đã học",
                                value = "$learnedWordsCount",
                                subtitle = "Đang lưu trong sổ tay",
                                accent = SakuraPink,
                                modifier = Modifier.weight(1f)
                            )
                            SnapshotStatCard(
                                monogram = "漢",
                                title = "Kanji đã nhớ",
                                value = "$learnedKanjiCount",
                                subtitle = "Thuộc lòng: $masteredKanjiCount",
                                accent = GoldAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SnapshotStatCard(
                                monogram = "道",
                                title = "Lộ trình bài học",
                                value = "$completedLessons/$totalLessons",
                                subtitle = "Xong $completedUnits/$totalUnits chương",
                                accent = SuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                            SnapshotStatCard(
                                monogram = "的",
                                title = "Độ chính xác",
                                value = "$accuracyPercent%",
                                subtitle = "$totalReviews lượt ôn tập",
                                accent = NihonRedLight,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // ── 3. Nhiệt kế chăm chỉ (28-day Heatmap) ──────────────────
                    NihonStyleCard(
                        accentStripeColor = SakuraPink,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Nhiệt kế chăm chỉ (28 ngày)",
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = "$activeDays/28 ngày",
                                    color = SakuraPink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                last28Days.chunked(7).forEach { week ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        week.forEach { (_, count) ->
                                            val color = when {
                                                count <= 0 -> InkMedium
                                                count <= 3 -> SakuraPink.copy(alpha = 0.35f)
                                                count <= 8 -> SakuraPink.copy(alpha = 0.7f)
                                                else -> NihonRedLight
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1.45f)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(color)
                                                    .border(
                                                        width = 0.5.dp,
                                                        color = if (count > 0) color else CardBorder.copy(alpha = 0.5f),
                                                        shape = RoundedCornerShape(5.dp)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Ít", color = TextHint, fontSize = 10.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                listOf(
                                    InkMedium,
                                    SakuraPink.copy(alpha = 0.35f),
                                    SakuraPink.copy(alpha = 0.7f),
                                    NihonRedLight
                                ).forEach { c ->
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(c)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text("Nhiều", color = TextHint, fontSize = 10.sp)
                            }
                        }
                    }

                    // ── 4. Huy hiệu thành tựu (Synced from Backend) ────────────
                    NihonStyleSectionHeader(
                        title = if (isSyncingAchievements && achievements.isEmpty()) {
                            "Huy hiệu thành tựu"
                        } else {
                            "Huy hiệu thành tựu ($unlockedBadgesCount/${achievements.size})"
                        },
                        jpCaption = "勲章",
                        trailing = if (achievements.isNotEmpty()) {
                            {
                                TextButton(
                                    onClick = { showAllAchievementsDialog = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Xem tất cả",
                                        color = SakuraPink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else null
                    )

                    when {
                        isSyncingAchievements && achievements.isEmpty() -> {
                            NihonStyleCard(
                                accentStripeColor = GoldAccent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = GoldAccent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Đang kiểm tra và cập nhật thành tựu...",
                                        color = TextSecondary,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                        achievementError != null && achievements.isEmpty() -> {
                            NihonStyleCard(
                                borderColor = ErrorRed.copy(alpha = 0.5f),
                                accentStripeColor = ErrorRed,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = achievementError ?: "Chưa thể đồng bộ thành tựu.",
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { syncNonce++ }) {
                                        Text("Thử lại", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                        else -> {
                            val sortedPreview = remember(achievements) {
                                achievements.sortedWith(
                                    compareByDescending<UserAchievementRecord> { it.unlocked }
                                        .thenByDescending { if (it.unlocked) it.unlockedAt ?: 0L else 0L }
                                        .thenByDescending {
                                            if (it.target > 0) it.progress.toFloat() / it.target.toFloat() else 0f
                                        }
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(end = 4.dp)
                            ) {
                                items(sortedPreview.take(12), key = { it.id }) { badge ->
                                    AchievementBadgeCard(
                                        badge = badge,
                                        grayscaleFilter = grayscaleFilter,
                                        onClick = {
                                            SoundEffectManager.playButtonClickSound()
                                            selectedBadgeForDetail = badge
                                        },
                                        modifier = Modifier.width(128.dp)
                                    )
                                }
                            }
                        }
                    }

                    // ── 5. Kỷ lục Giải trí (Unity Game Artworks) ───────────────
                    NihonStyleSectionHeader(
                        title = "Kỷ lục Giải trí",
                        jpCaption = "遊戯"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        gameCards().chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { meta ->
                                    val stat = gameOverview?.stats?.get(meta.gameId)
                                    val highScore = stat?.highScore ?: 0
                                    val played = stat?.gamesPlayed ?: 0
                                    NihonStyleCard(
                                        accentStripeColor = meta.accent,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(meta.imageRes),
                                                contentDescription = meta.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(if (NihonlishThemeState.uiStyle == NihonlishUiStyle.WASHI_EDITORIAL) 4.dp else 12.dp))
                                                    .border(0.8.dp, CardBorder, RoundedCornerShape(if (NihonlishThemeState.uiStyle == NihonlishUiStyle.WASHI_EDITORIAL) 4.dp else 12.dp))
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = meta.title,
                                                    color = TextPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (played > 0) "$highScore điểm" else "Chưa chơi",
                                                    color = if (played > 0) meta.accent else TextHint,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = NotoSansJP,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = if (played > 0) "$played ván" else "Chưa có dữ liệu",
                                                    color = TextSecondary,
                                                    fontSize = 10.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── 6. Học tập & Thông báo ─────────────────────────────────
                    NihonStyleCard(
                        accentStripeColor = GoldAccent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NihonStyleSectionHeader(
                                title = "Học tập & Thông báo",
                                jpCaption = "学習"
                            )

                            ProfileActionRow(
                                title = "Nhắc nhở học tập",
                                subtitle = "Thiết lập lịch nhắc mỗi ngày",
                                onClick = onNavigateToNotificationSetting
                            )
                            HorizontalDivider(color = CardBorder, thickness = 0.7.dp)
                            ProfileActionRow(
                                title = "Kiểm tra lại trình độ (N5 → N1)",
                                subtitle = "Cập nhật lộ trình học theo năng lực hiện tại",
                                onClick = onNavigateToPlacementTest
                            )
                            HorizontalDivider(color = CardBorder, thickness = 0.7.dp)
                            ProfileActionRow(
                                title = "Tiến trình & Thống kê học tập",
                                subtitle = "Xem biểu đồ hoạt động và độ chính xác",
                                onClick = onNavigateToDashboard
                            )
                        }
                    }

                    // ── 6b. Lối tắt Cài đặt ứng dụng ───────────────────────────
                    NihonStyleCard(
                        borderColor = GoldAccent.copy(alpha = 0.5f),
                        accentStripeColor = NihonRedLight,
                        onClick = onNavigateToSettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Cài đặt",
                                tint = GoldAccent,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cài đặt ứng dụng",
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = "Sáng/tối, phong cách giao diện, giọng đọc & bảo mật",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = TextHint
                            )
                        }
                    }

                    // ── 7. Thông tin cá nhân (Thu gọn / Mở rộng) ───────────────
                    NihonStyleCard(
                        accentStripeColor = AizomeIndigo,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPersonalInfo = !showPersonalInfo }
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Thông tin cá nhân",
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP
                                    )
                                    Text(
                                        text = if (showPersonalInfo) "Chạm để thu gọn" else "Chạm để xem hoặc chỉnh sửa",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Icon(
                                    imageVector = if (showPersonalInfo) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = TextSecondary
                                )
                            }

                            AnimatedVisibility(
                                visible = showPersonalInfo,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    HorizontalDivider(color = CardBorder, thickness = 0.7.dp)
                                    ProfileDetailItem("Họ và tên", profile.displayName.ifBlank { "Chưa cập nhật" })
                                    HorizontalDivider(color = CardBorder, thickness = 0.6.dp)
                                    ProfileDetailItem("Email", account.email)
                                    HorizontalDivider(color = CardBorder, thickness = 0.6.dp)
                                    ProfileDetailItem("Số điện thoại", profile.phoneNumber.ifBlank { "Chưa cập nhật" })
                                    HorizontalDivider(color = CardBorder, thickness = 0.6.dp)
                                    ProfileDetailItem("Ngày sinh", profile.birthDate.ifBlank { "Chưa cập nhật" })
                                    HorizontalDivider(color = CardBorder, thickness = 0.6.dp)
                                    ProfileDetailItem("Giới tính", profile.gender.ifBlank { "Chưa cập nhật" })
                                    HorizontalDivider(color = CardBorder, thickness = 0.6.dp)
                                    ProfileDetailItem("Địa chỉ", profile.address.ifBlank { "Chưa cập nhật" })

                                    Spacer(modifier = Modifier.height(4.dp))

                                    NihonStyleOutlinedButton(
                                        onClick = { showPrivacyDialog = true },
                                        borderColor = AizomeIndigo.copy(alpha = 0.72f),
                                        contentColor = TextPrimary,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = AizomeIndigo,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Cài đặt ẩn/hiện công khai",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    NihonStyleButton(
                                        onClick = onNavigateToEdit,
                                        modifier = Modifier.fillMaxWidth(),
                                        containerColor = NihonRed,
                                        contentColor = OnAccentLight
                                    ) {
                                        Text("Chỉnh sửa thông tin", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }

                                    if (uiState.hasPasswordProvider) {
                                        NihonStyleOutlinedButton(
                                            onClick = onNavigateToChangePassword,
                                            modifier = Modifier.fillMaxWidth(),
                                            contentColor = SakuraPink,
                                            borderColor = SakuraPink
                                        ) {
                                            Text("Đổi mật khẩu", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── 8. Đăng xuất ───────────────────────────────────────────
                    NihonStyleOutlinedButton(
                        onClick = { showSignOutDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        contentColor = ErrorRed,
                        borderColor = ErrorRed.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "Đăng xuất",
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }

    if (showAllAchievementsDialog) {
        AllAchievementsDialog(
            achievements = achievements,
            grayscaleFilter = grayscaleFilter,
            onSelectBadge = { badge -> selectedBadgeForDetail = badge },
            onDismiss = { showAllAchievementsDialog = false }
        )
    }

    selectedBadgeForDetail?.let { badge ->
        AchievementDetailDialog(
            badge = badge,
            grayscaleFilter = grayscaleFilter,
            onDismiss = { selectedBadgeForDetail = null }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = InkDark,
            title = {
                Text(
                    text = "Đăng xuất tài khoản?",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
            },
            text = {
                Text(
                    text = "Tiến độ học tập của bạn đã được lưu an toàn. Bạn có thể đăng nhập lại bất cứ lúc nào.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = OnAccentLight)
                ) {
                    Text("Đăng xuất", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Hủy", color = SakuraPink)
                }
            }
        )
    }

    if (showWardrobeDialog) {
        CosmeticWardrobeDialog(
            initialTab = wardrobeInitialTab,
            avatarUrl = profile?.avatarUrl.orEmpty(),
            photoUrl = profile?.photoUrl.orEmpty(),
            onNavigateToShop = {
                showWardrobeDialog = false
                onNavigateToShop()
            },
            onDismiss = { showWardrobeDialog = false }
        )
    }

    if (showPrivacyDialog) {
        ProfilePrivacyDialog(onDismiss = { showPrivacyDialog = false })
    }
}

@Composable
private fun HeaderMetricItem(
    value: String,
    label: String,
    accent: Color,
    @DrawableRes iconRes: Int? = null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (iconRes != null) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                color = accent,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = NotoSansJP
            )
        }
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SnapshotStatCard(
    monogram: String,
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    NihonStyleCard(
        accentStripeColor = accent,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = monogram,
                        color = accent,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                }
                Text(
                    text = title,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = value,
                color = accent,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = NotoSansJP
            )
            Text(
                text = subtitle,
                color = TextHint,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextHint
        )
    }
}

@Composable
fun ProfileDetailItem(
    label: String,
    value: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 11.sp,
            fontFamily = NotoSansJP
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = NotoSansJP
        )
    }
}

@Composable
private fun AchievementBadgeCard(
    badge: UserAchievementRecord,
    grayscaleFilter: ColorFilter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tier = resolveAchievementTier(badge)
    val accent = tierColor(tier)
    val unlockedDateText = badge.unlockedAt?.let { ts ->
        if (ts > 0L) {
            "Đạt " + SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date(ts))
        } else null
    }
    val pct = if (badge.target > 0) {
        (badge.progress.toFloat() / badge.target.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (badge.unlocked) InkDark else InkMedium.copy(alpha = 0.55f),
        border = BorderStroke(
            width = if (badge.unlocked) 1.dp else 0.7.dp,
            color = if (badge.unlocked) accent.copy(alpha = 0.52f) else CardBorder.copy(alpha = 0.65f)
        ),
        modifier = modifier
            .alpha(if (badge.unlocked) 1f else 0.72f)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Clean rimless emblem floating over a soft tier-tinted glow (NO circular border!)
            Box(
                modifier = Modifier.size(66.dp),
                contentAlignment = Alignment.Center
            ) {
                if (badge.unlocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        accent.copy(alpha = 0.28f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
                Image(
                    painter = painterResource(achievementDrawableRes(badge.id)),
                    contentDescription = badge.title,
                    contentScale = ContentScale.Fit,
                    colorFilter = if (badge.unlocked) null else grayscaleFilter,
                    modifier = Modifier.size(62.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = accent.copy(alpha = if (badge.unlocked) 0.18f else 0.10f)
            ) {
                Text(
                    text = tierLabelVi(tier),
                    color = if (badge.unlocked) accent else TextHint,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }

            Text(
                text = badge.title,
                color = if (badge.unlocked) TextPrimary else TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (badge.unlocked) {
                    unlockedDateText ?: "Đã đạt"
                } else {
                    badge.hint
                },
                color = if (badge.unlocked) SuccessGreen else TextHint,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 13.sp,
                modifier = Modifier.heightIn(min = 26.dp)
            )
            if (!badge.unlocked && badge.target > 1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { pct },
                        color = accent.copy(alpha = 0.85f),
                        trackColor = InkLight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        gapSize = 0.dp,
                        drawStopIndicator = {}
                    )
                    Text(
                        text = "${badge.progress.coerceAtMost(badge.target)}/${badge.target}",
                        color = accent.copy(alpha = 0.85f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AllAchievementsDialog(
    achievements: List<UserAchievementRecord>,
    grayscaleFilter: ColorFilter,
    onSelectBadge: (UserAchievementRecord) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("all") }
    val unlockedTotal = achievements.count { it.unlocked }
    val totalCount = achievements.size.coerceAtLeast(1)
    val filtered = remember(achievements, selectedCategory) {
        val list = if (selectedCategory == "all") {
            achievements
        } else {
            achievements.filter { resolveAchievementCategory(it) == selectedCategory }
        }
        list.sortedWith(
            compareByDescending<UserAchievementRecord> { it.unlocked }
                .thenByDescending {
                    if (it.target > 0) it.progress.toFloat() / it.target.toFloat() else 0f
                }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = InkDark),
            border = BorderStroke(1.3.dp, GoldAccent.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.86f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(InkMedium.copy(alpha = 0.65f))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Bộ sưu tập huy hiệu",
                                color = GoldAccent,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = "Đã mở khóa $unlockedTotal / ${achievements.size} huy hiệu",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Đóng",
                                tint = TextPrimary
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (unlockedTotal.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) },
                        color = GoldAccent,
                        trackColor = InkLight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        gapSize = 0.dp,
                        drawStopIndicator = {}
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ACHIEVEMENT_CATEGORIES.forEach { (key, label) ->
                            val isSel = selectedCategory == key
                            val countInCat = if (key == "all") {
                                unlockedTotal
                            } else {
                                achievements.count { resolveAchievementCategory(it) == key && it.unlocked }
                            }
                            val totalInCat = if (key == "all") {
                                achievements.size
                            } else {
                                achievements.count { resolveAchievementCategory(it) == key }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSel) GoldAccent else InkMedium,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (isSel) GoldAccent else CardBorder
                                ),
                                modifier = Modifier.clickable { selectedCategory = key }
                            ) {
                                Text(
                                    text = "$label ($countInCat/$totalInCat)",
                                    color = if (isSel) OnAccentLight else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // 2-Column Scrollable Grid
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    filtered.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { badge ->
                                AchievementBadgeCard(
                                    badge = badge,
                                    grayscaleFilter = grayscaleFilter,
                                    onClick = {
                                        SoundEffectManager.playButtonClickSound()
                                        onSelectBadge(badge)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementDetailDialog(
    badge: UserAchievementRecord,
    grayscaleFilter: ColorFilter,
    onDismiss: () -> Unit
) {
    val tier = resolveAchievementTier(badge)
    val category = resolveAchievementCategory(badge)
    val accent = tierColor(tier)
    val safeTarget = badge.target.coerceAtLeast(1)
    val shownProgress = if (badge.unlocked) safeTarget else badge.progress.coerceIn(0, safeTarget)
    val pct = (shownProgress.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val unlockedDateText = badge.unlockedAt?.let { ts ->
        if (ts > 0L) {
            SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.getDefault()).format(Date(ts))
        } else null
    }
    val remaining = (safeTarget - shownProgress).coerceAtLeast(0)

    Dialog(onDismissRequest = onDismiss) {
        NihonStyleCard(
            large = true,
            borderColor = accent.copy(alpha = 0.72f),
            accentStripeColor = accent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NihonStyleBadge(text = tierLabelVi(tier), accent = accent)
                        NihonStyleBadge(text = categoryLabelVi(category), accent = GoldAccent)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đóng",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Large Emblem with soft tier-tinted glow
                Box(
                    modifier = Modifier.size(124.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        accent.copy(alpha = if (badge.unlocked) 0.34f else 0.14f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Image(
                        painter = painterResource(achievementDrawableRes(badge.id)),
                        contentDescription = badge.title,
                        contentScale = ContentScale.Fit,
                        colorFilter = if (badge.unlocked) null else grayscaleFilter,
                        modifier = Modifier
                            .size(116.dp)
                            .alpha(if (badge.unlocked) 1f else 0.78f)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = badge.title,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = NotoSansJP,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = (if (badge.unlocked) SuccessGreen else InkMedium).copy(alpha = if (badge.unlocked) 0.16f else 1f),
                        border = BorderStroke(
                            0.8.dp,
                            if (badge.unlocked) SuccessGreen.copy(alpha = 0.6f) else CardBorder
                        )
                    ) {
                        Text(
                            text = if (badge.unlocked) {
                                if (unlockedDateText != null) "Đã mở khóa · $unlockedDateText" else "Đã mở khóa"
                            } else {
                                "Chưa mở khóa"
                            },
                            color = if (badge.unlocked) SuccessGreen else TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                // Requirement Box
                Surface(
                    shape = nihonStyleShape(false),
                    color = InkMedium.copy(alpha = 0.65f),
                    border = BorderStroke(0.8.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Điều kiện mở khóa",
                            color = GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = badge.hint,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }

                // Progress Section
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tiến độ",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$shownProgress / $safeTarget (${(pct * 100).toInt()}%)",
                            color = if (badge.unlocked) SuccessGreen else accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    NihonStyleProgressBar(
                        progress = pct,
                        color = if (badge.unlocked) SuccessGreen else accent,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!badge.unlocked && safeTarget > 1 && remaining > 0) {
                        Text(
                            text = "Còn thiếu $remaining nữa để mở khóa!",
                            color = TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                NihonStyleButton(
                    onClick = onDismiss,
                    containerColor = if (badge.unlocked) accent else NihonRedLight,
                    contentColor = Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Đóng", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }
        }
    }
}
