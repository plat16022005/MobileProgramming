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
import com.group02.mobile.data.remote.UserAchievementRecord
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

private fun achievementDrawableRes(id: String): Int = when (id) {
    "starter" -> R.drawable.badge_starter
    "first_lesson", "lesson_15", "lesson_40" -> R.drawable.badge_lesson
    "kana_master" -> R.drawable.badge_kana
    "n5_graduate" -> R.drawable.badge_crown
    "boss_first", "boss_5", "boss_12" -> R.drawable.badge_boss
    "boss_perfect" -> R.drawable.badge_crown
    "streak_3", "streak_7", "streak_14", "streak_30" -> R.drawable.badge_streak
    "active_days_15" -> R.drawable.badge_calendar
    "vocab_10", "vocab_50", "vocab_150", "vocab_300" -> R.drawable.badge_vocab
    "kanji_10", "kanji_30", "kanji_80", "kanji_master_20" -> R.drawable.badge_kanji
    "reviews_50", "reviews_200" -> R.drawable.badge_lesson
    "accuracy_80", "accuracy_92" -> R.drawable.badge_accuracy
    "gamer_all_4", "gamer_pro", "gamer_legend" -> R.drawable.badge_gamer
    "gold_collector", "points_1500" -> R.drawable.badge_coin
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
        else -> "journey"
    }
}

private fun resolveAchievementTier(badge: UserAchievementRecord): String {
    if (badge.tier.isNotBlank()) return badge.tier
    return when (badge.id) {
        "n5_graduate", "boss_perfect", "streak_30", "vocab_300", "kanji_master_20", "accuracy_92" -> "platinum"
        "lesson_40", "boss_12", "streak_14", "vocab_150", "kanji_80", "reviews_200", "gamer_legend", "points_1500" -> "gold"
        "lesson_15", "boss_5", "streak_7", "active_days_15", "vocab_50", "kanji_30", "accuracy_80", "gamer_pro", "gold_collector" -> "silver"
        else -> "bronze"
    }
}

private fun tierColor(tier: String): Color = when (tier) {
    "platinum" -> Color(0xFF80DEEA)
    "gold" -> Color(0xFFFFD54F)
    "silver" -> Color(0xFFB0BEC5)
    else -> Color(0xFFCD7F32)
}

private fun tierLabelVi(tier: String): String = when (tier) {
    "platinum" -> "Bạch Kim"
    "gold" -> "Vàng"
    "silver" -> "Bạc"
    else -> "Đồng"
}

private val ACHIEVEMENT_CATEGORIES = listOf(
    "all" to "Tất cả",
    "journey" to "Lộ trình",
    "boss" to "Đấu Boss",
    "streak" to "Chuỗi học",
    "vocab" to "Từ vựng",
    "kanji" to "Kanji",
    "practice" to "Ôn tập",
    "game" to "Giải trí"
)

private data class GameCardMeta(
    val gameId: String,
    @param:DrawableRes val imageRes: Int,
    val title: String,
    val accent: Color
)

private val GAME_CARDS = listOf(
    GameCardMeta("collect_letter", R.drawable.game_kana_dash, "Kana Dash", GoldAccent),
    GameCardMeta("merge_number", R.drawable.game_mochi_merge, "Mochi Hợp Số", SakuraPink),
    GameCardMeta("karuta_match", R.drawable.game_karuta_match, "Đấu Bài Karuta", SuccessGreen),
    GameCardMeta("kaiten_sushi", R.drawable.game_kaiten_sushi, "Kaiten Sushi", NihonRedLight)
)

@OptIn(ExperimentalMaterial3Api::class)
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
                SoundEffectManager.playCollectSound()
                Toast.makeText(
                    context,
                    "Chúc mừng! Bạn vừa mở khóa ${resp.newlyUnlockedIds.size} huy hiệu mới!",
                    Toast.LENGTH_SHORT
                ).show()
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
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Hồ sơ cá nhân",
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
                actions = {
                    TextButton(onClick = onNavigateToEdit) {
                        Text(
                            text = "Sửa",
                            color = SakuraPink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = InkDark
                )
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
                    // ── 1. Hộ chiếu Nihonlish (Illustrated Banner Card) ────────
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = InkDark),
                        border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                painter = painterResource(R.drawable.profile_passport_banner),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                InkBlack.copy(alpha = 0.42f),
                                                InkDark.copy(alpha = 0.90f)
                                            )
                                        )
                                    )
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(86.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, GoldAccent, CircleShape)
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
                                                    .background(InkBlack.copy(alpha = 0.55f)),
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
                                                .background(InkBlack.copy(alpha = 0.62f))
                                                .padding(vertical = 2.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Đổi ảnh",
                                                color = TextPrimary,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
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
                                        Text(
                                            text = "${rank.titleJp} · ${rank.titleVi}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = GoldAccent,
                                            fontFamily = NotoSansJP
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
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
                                    LinearProgressIndicator(
                                        progress = { rankProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = GoldAccent,
                                        trackColor = InkMedium.copy(alpha = 0.8f),
                                        gapSize = 0.dp,
                                        drawStopIndicator = {}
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
                    }

                    // ── 2. Thành tích học tập (2×2 Grid with Kanji Tiles) ──────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Thành tích học tập",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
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
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = InkDark),
                        border = BorderStroke(1.dp, CardBorder),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Huy hiệu thành tựu",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = if (isSyncingAchievements && achievements.isEmpty()) {
                                    "Đang cập nhật..."
                                } else {
                                    "Đã mở: $unlockedBadgesCount/${achievements.size}"
                                },
                                color = GoldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (achievements.isNotEmpty()) {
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
                    }

                    when {
                        isSyncingAchievements && achievements.isEmpty() -> {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = InkDark),
                                border = BorderStroke(1.dp, CardBorder),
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
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = InkDark),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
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
                                        onClick = { showAllAchievementsDialog = true },
                                        modifier = Modifier.width(128.dp)
                                    )
                                }
                            }
                        }
                    }

                    // ── 5. Kỷ lục Giải trí (Unity Game Artworks) ───────────────
                    Text(
                        text = "Kỷ lục Giải trí",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GAME_CARDS.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { meta ->
                                    val stat = gameOverview?.stats?.get(meta.gameId)
                                    val highScore = stat?.highScore ?: 0
                                    val played = stat?.gamesPlayed ?: 0
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = InkDark,
                                        border = BorderStroke(1.dp, CardBorder),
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
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .border(0.8.dp, CardBorder, RoundedCornerShape(12.dp))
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

                    // ── 6. Tùy chỉnh học tập ───────────────────────────────────
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = InkDark),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Tùy chỉnh học tập",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Âm thanh hiệu ứng",
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = if (sfxEnabled) "Đang bật tiếng đúng, sai, lật thẻ" else "Đang tắt hiệu ứng âm thanh",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Switch(
                                    checked = sfxEnabled,
                                    onCheckedChange = { checked ->
                                        sfxEnabled = checked
                                        SoundEffectManager.setSoundEnabled(context, checked)
                                        if (checked) SoundEffectManager.playButtonClickSound()
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = InkDark,
                                        checkedTrackColor = GoldAccent,
                                        uncheckedThumbColor = TextSecondary,
                                        uncheckedTrackColor = InkMedium
                                    )
                                )
                            }

                            HorizontalDivider(color = CardBorder, thickness = 0.7.dp)

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Tốc độ giọng đọc",
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    TextButton(
                                        onClick = {
                                            TtsManager.speak(
                                                context,
                                                "こんにちは、一緒に頑張りましょう！",
                                                "Konnichiwa",
                                                1.0f
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Nghe thử", color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        0.75f to "0.75x Chậm",
                                        1.0f to "1.0x Chuẩn",
                                        1.25f to "1.25x Nhanh"
                                    ).forEach { (rate, label) ->
                                        val selected = abs(speechRate - rate) < 0.05f
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) GoldAccent.copy(alpha = 0.2f) else InkMedium,
                                            border = BorderStroke(
                                                width = if (selected) 1.3.dp else 0.8.dp,
                                                color = if (selected) GoldAccent else CardBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    speechRate = rate
                                                    TtsManager.setDefaultSpeechRate(context, rate)
                                                    SoundEffectManager.playButtonClickSound()
                                                }
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) GoldAccent else TextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Giọng đọc tiếng Nhật",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TtsVoicePreset.entries.forEach { preset ->
                                        val selected = voicePreset == preset
                                        val accent = if (preset == TtsVoicePreset.FEMALE_1 || preset == TtsVoicePreset.FEMALE_2) {
                                            SakuraPink
                                        } else {
                                            GoldAccent
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) accent.copy(alpha = 0.2f) else InkMedium,
                                            border = BorderStroke(
                                                width = if (selected) 1.3.dp else 0.8.dp,
                                                color = if (selected) accent else CardBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    voicePreset = preset
                                                    TtsManager.setDefaultVoicePreset(context, preset)
                                                    SoundEffectManager.playButtonClickSound()
                                                    TtsManager.speak(
                                                        context,
                                                        "こんにちは、よろしくおねがいします。",
                                                        "Konnichiwa, yoroshiku onegaishimasu.",
                                                        1.0f,
                                                        voicePreset = preset
                                                    )
                                                }
                                        ) {
                                            Text(
                                                text = preset.labelVi,
                                                color = if (selected) accent else TextSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = CardBorder, thickness = 0.7.dp)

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
                        }
                    }

                    // ── 7. Thông tin cá nhân (Thu gọn / Mở rộng) ───────────────
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = InkDark),
                        border = BorderStroke(1.dp, CardBorder),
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

                                    Button(
                                        onClick = onNavigateToEdit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NihonRed,
                                            contentColor = TextPrimary
                                        )
                                    ) {
                                        Text("Chỉnh sửa thông tin", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }

                                    if (uiState.hasPasswordProvider) {
                                        OutlinedButton(
                                            onClick = onNavigateToChangePassword,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SakuraPink),
                                            border = BorderStroke(1.dp, SakuraPink)
                                        ) {
                                            Text("Đổi mật khẩu", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── 8. Đăng xuất ───────────────────────────────────────────
                    OutlinedButton(
                        onClick = { showSignOutDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.7f))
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
            onDismiss = { showAllAchievementsDialog = false }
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
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed, contentColor = TextPrimary)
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
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = InkDark,
        border = BorderStroke(1.dp, CardBorder),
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
                        trackColor = Color.White.copy(alpha = 0.12f),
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
                        .background(InkBlack.copy(alpha = 0.55f))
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
                        trackColor = Color.White.copy(alpha = 0.14f),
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
                                    color = if (isSel) InkDark else TextSecondary,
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
                                    onClick = {},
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
