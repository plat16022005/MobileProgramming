package com.group02.mobile.ui.screens

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.group02.mobile.R
import com.group02.mobile.data.remote.ClaimQuestChestRemote
import com.group02.mobile.data.remote.DailyQuestChestRemote
import com.group02.mobile.data.remote.DailyQuestItemRemote
import com.group02.mobile.data.remote.DailyQuestsRemote
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@DrawableRes
private fun chestDrawableRes(tier: String): Int = when (tier.lowercase()) {
    "silver" -> R.drawable.quest_chest_silver
    "gold" -> R.drawable.quest_chest_gold
    else -> R.drawable.quest_chest_wood
}

@DrawableRes
private fun chestOpenDrawableRes(tier: String): Int = when (tier.lowercase()) {
    "silver" -> R.drawable.quest_chest_silver_open
    "gold" -> R.drawable.quest_chest_gold_open
    else -> R.drawable.quest_chest_wood_open
}

private fun chestAccentColor(tier: String): Color = when (tier.lowercase()) {
    "silver" -> Color(0xFF4A739D)
    "gold" -> Color(0xFFD99A1B)
    else -> Color(0xFFA06B3B)
}

@Composable
fun DailyQuestsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToOmikuji: () -> Unit = {},
    onNavigateToCurriculum: () -> Unit = {},
    onNavigateToReview: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var dailyState by remember { mutableStateOf<DailyQuestsRemote?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var claimingChestId by remember { mutableStateOf<String?>(null) }
    var openedChestReward by remember { mutableStateOf<ClaimQuestChestRemote?>(null) }
    var previewLockedChest by remember { mutableStateOf<DailyQuestChestRemote?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    suspend fun refreshQuests(force: Boolean = true) {
        isLoading = dailyState == null
        errorMessage = null
        val loaded = NihonlishBackendClient.getDailyQuests(forceRefresh = force)
        if (loaded != null) {
            dailyState = loaded
            NihonlishShopState.updateGold(context, loaded.gold)
        } else if (dailyState == null) {
            errorMessage = "Không thể tải nhiệm vụ hằng ngày lúc này. Hãy thử lại sau."
        }
        isLoading = false
    }

    LaunchedEffect(Unit) {
        SoundEffectManager.init(context)
        NihonlishShopState.loadLocal(context)
        refreshQuests(force = true)
    }

    fun handleChestTap(chest: DailyQuestChestRemote) {
        SoundEffectManager.playButtonClickSound()
        when {
            chest.claimed -> {
                Toast.makeText(context, "Bạn đã mở ${chest.nameVi} hôm nay rồi!", Toast.LENGTH_SHORT).show()
            }
            !chest.unlocked -> {
                previewLockedChest = chest
            }
            claimingChestId == null -> {
                claimingChestId = chest.id
                scope.launch {
                    val res = NihonlishBackendClient.claimQuestChest(chest.id)
                    claimingChestId = null
                    res.onSuccess { claim ->
                        dailyState = claim.daily
                        NihonlishShopState.updateGold(context, claim.newGold)
                        NihonlishShopState.updateOmikujiTickets(context, claim.newOmikujiTickets)
                        openedChestReward = claim
                    }.onFailure { err ->
                        SoundEffectManager.playIncorrectSound()
                        Toast.makeText(
                            context,
                            err.message ?: "Không thể mở rương lúc này.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    val gold = dailyState?.gold ?: NihonlishShopState.gold

    Scaffold(
        topBar = {
            NihonStyleTopBar(
                title = "Nhiệm vụ ngày",
                jpCaption = "任務",
                onNavigateBack = onNavigateBack,
                actions = {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InkDark,
                        border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.72f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_game_coin),
                                contentDescription = "Xu",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$gold",
                                color = GoldAccent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = NotoSansJP
                            )
                        }
                    }
                }
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = GoldAccent)
            }
        } else if (dailyState == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                NihonStyleCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = errorMessage ?: "Không có dữ liệu nhiệm vụ.",
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        NihonStyleButton(
                            onClick = { scope.launch { refreshQuests(true) } },
                            containerColor = NihonRedLight,
                            contentColor = OnAccentLight
                        ) {
                            Text("Thử lại", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            val state = dailyState!!
            val progressFrac = (state.totalPoints.toFloat() / state.maxPoints.coerceAtLeast(1)).coerceIn(0f, 1f)
            val readyCount = state.chests.count { it.unlocked && !it.claimed }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ── 1. MILESTONE CHEST TRACK CARD ─────────────────────────────
                NihonStyleCard(
                    large = true,
                    borderColor = GoldAccent.copy(alpha = 0.65f),
                    accentStripeColor = GoldAccent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Mốc thưởng hôm nay",
                                    color = TextPrimary,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = if (readyCount > 0) {
                                        "Có $readyCount rương đang chờ bạn mở!"
                                    } else {
                                        "Hoàn thành nhiệm vụ để mở rương báu"
                                    },
                                    color = if (readyCount > 0) GoldAccent else TextSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (readyCount > 0) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = GoldAccent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "${state.totalPoints}/${state.maxPoints} đ",
                                    color = GoldAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        NihonStyleProgressBar(
                            progress = progressFrac,
                            color = GoldAccent,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            state.chests.forEach { chest ->
                                MilestoneChestNode(
                                    chest = chest,
                                    isClaiming = claimingChestId == chest.id,
                                    onClick = { handleChestTap(chest) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // ── 2. DAILY QUEST LIST ───────────────────────────────────────
                NihonStyleSectionHeader(
                    title = "Danh sách nhiệm vụ",
                    jpCaption = "今日"
                )

                state.quests.forEach { quest ->
                    DailyQuestCard(
                        quest = quest,
                        onAction = {
                            SoundEffectManager.playButtonClickSound()
                            when (quest.actionType) {
                                "omikuji" -> onNavigateToOmikuji()
                                "streak" -> onNavigateToReview()
                                else -> onNavigateToCurriculum()
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // ── Locked Chest Info Dialog ──────────────────────────────────────────────
    previewLockedChest?.let { chest ->
        AlertDialog(
            onDismissRequest = { previewLockedChest = null },
            containerColor = InkDark,
            title = {
                Text(
                    text = chest.nameVi,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = NotoSansJP
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        painter = painterResource(id = chestDrawableRes(chest.tier)),
                        contentDescription = chest.nameVi,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(110.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.5.dp, chestAccentColor(chest.tier).copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    )
                    Text(
                        text = "Đạt ${chest.requiredPoints} điểm hôm nay để mở khóa rương này.",
                        color = TextSecondary,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InkMedium,
                        border = BorderStroke(0.9.dp, GoldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Phần thưởng bên trong", color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_game_coin),
                                        contentDescription = "Xu",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "+${chest.goldReward}",
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                if (chest.omikujiTicketReward > 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ConfirmationNumber,
                                            contentDescription = null,
                                            tint = NihonRedLight,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "+${chest.omikujiTicketReward} Vé quẻ",
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                NihonStyleButton(
                    onClick = { previewLockedChest = null },
                    containerColor = GoldAccent,
                    contentColor = Color(0xFF1F160A),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text("Đã hiểu", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // ── Dramatic Chest Opening Animation Dialog ───────────────────────────────
    openedChestReward?.let { claim ->
        ChestOpeningDialog(
            claim = claim,
            onDismiss = { openedChestReward = null }
        )
    }
}

@Composable
private fun MilestoneChestNode(
    chest: DailyQuestChestRemote,
    isClaiming: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isReady = chest.unlocked && !chest.claimed
    val accent = chestAccentColor(chest.tier)
    val inf = rememberInfiniteTransition(label = "chest_ready_${chest.id}")
    val readyBounce by inf.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isReady) 1.09f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounce"
    )
    val readyRock by inf.animateFloat(
        initialValue = if (isReady) -4f else 0f,
        targetValue = if (isReady) 4f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rock"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !isClaiming, onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(72.dp)
        ) {
            if (isReady) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .scale(readyBounce)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(GoldLight.copy(alpha = 0.55f), accent.copy(alpha = 0.16f), Color.Transparent)
                            )
                        )
                )
            }

            Image(
                painter = painterResource(
                    id = if (chest.claimed) chestOpenDrawableRes(chest.tier) else chestDrawableRes(chest.tier)
                ),
                contentDescription = chest.nameVi,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(62.dp)
                    .graphicsLayer {
                        scaleX = if (isReady) readyBounce else 1f
                        scaleY = if (isReady) readyBounce else 1f
                        rotationZ = if (isReady) readyRock else 0f
                        alpha = when {
                            chest.claimed -> 0.62f
                            chest.unlocked -> 1f
                            else -> 0.80f
                        }
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = if (isReady) 2.2.dp else 1.dp,
                        color = when {
                            isReady -> GoldAccent
                            chest.claimed -> SuccessGreen.copy(alpha = 0.6f)
                            else -> CardBorder
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
            )

            if (isClaiming) {
                CircularProgressIndicator(
                    color = GoldAccent,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(28.dp)
                )
            } else if (chest.claimed) {
                Surface(
                    shape = CircleShape,
                    color = SuccessGreen,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Đã nhận",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            } else if (!chest.unlocked) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Chưa mở khóa",
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = when {
                isReady -> GoldAccent
                chest.claimed -> SuccessGreen.copy(alpha = 0.16f)
                else -> InkMedium
            }
        ) {
            Text(
                text = when {
                    isReady -> "Mở! (${chest.requiredPoints}đ)"
                    chest.claimed -> "Đã nhận"
                    else -> "${chest.requiredPoints} điểm"
                },
                color = when {
                    isReady -> Color(0xFF1F160A)
                    chest.claimed -> SuccessGreen
                    else -> TextSecondary
                },
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun DailyQuestCard(
    quest: DailyQuestItemRemote,
    onAction: () -> Unit
) {
    val (icon, accent) = when (quest.actionType) {
        "checkin" -> Icons.Default.EventAvailable to SuccessGreen
        "omikuji" -> Icons.Default.AutoAwesome to NihonRedLight
        "streak" -> Icons.Default.LocalFireDepartment to WarningOrange
        else -> if (quest.target >= 15) Icons.Default.School to AizomeIndigo else Icons.Default.MenuBook to GoldAccent
    }
    val frac = (quest.current.toFloat() / quest.target.coerceAtLeast(1)).coerceIn(0f, 1f)

    NihonStyleCard(
        borderColor = if (quest.completed) SuccessGreen.copy(alpha = 0.55f) else CardBorder,
        accentStripeColor = if (quest.completed) SuccessGreen else accent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = nihonStyleIconShape(),
                    color = (if (quest.completed) SuccessGreen else accent).copy(alpha = 0.15f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (quest.completed) Icons.Default.CheckCircle else icon,
                            contentDescription = null,
                            tint = if (quest.completed) SuccessGreen else accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = quest.titleVi,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        NihonStyleBadge(text = "+${quest.points} đ", accent = GoldAccent)
                    }
                    Text(
                        text = quest.descriptionVi,
                        color = TextSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NihonStyleProgressBar(
                    progress = frac,
                    color = if (quest.completed) SuccessGreen else accent,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${quest.current}/${quest.target}",
                    color = if (quest.completed) SuccessGreen else TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (quest.completed) {
                    NihonStyleBadge(text = "Xong ✓", accent = SuccessGreen)
                } else {
                    NihonStyleOutlinedButton(
                        onClick = onAction,
                        borderColor = accent.copy(alpha = 0.7f),
                        contentColor = accent,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = when (quest.actionType) {
                                "omikuji" -> "Rút quẻ"
                                "streak" -> "Ôn tập"
                                else -> "Học ngay"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private data class BurstParticle(
    val angleRad: Float,
    val speed: Float,
    val radius: Float,
    val isPetal: Boolean
)

@Composable
private fun ChestOpeningDialog(
    claim: ClaimQuestChestRemote,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var isOpened by remember(claim) { mutableStateOf(false) }
    var showRewards by remember(claim) { mutableStateOf(false) }

    val chestShake = remember { Animatable(0f) }
    val chestScale = remember { Animatable(0.75f) }
    val flashAlpha = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }

    val inf = rememberInfiniteTransition(label = "chest_open_bg")
    val rayAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rays"
    )
    val glowPulse by inf.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    val particles = remember {
        List(26) { i ->
            BurstParticle(
                angleRad = (i * (360f / 26f) * Math.PI / 180.0).toFloat(),
                speed = 0.65f + (i % 4) * 0.22f,
                radius = 4f + (i % 3) * 2.5f,
                isPetal = i % 3 == 0
            )
        }
    }

    LaunchedEffect(claim) {
        SoundEffectManager.init(context)
        chestScale.animateTo(1.0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow))

        // Phase 1: Accelerating chest shake
        val angles = listOf(-8f, 9f, -12f, 13f, -15f, 15f, -10f, 0f)
        angles.forEachIndexed { idx, deg ->
            if (idx % 2 == 0) {
                SoundEffectManager.playButtonClickSound()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            launch {
                chestScale.animateTo(
                    targetValue = 1.0f + idx * 0.025f,
                    animationSpec = tween(durationMillis = 82)
                )
            }
            chestShake.animateTo(deg, tween(durationMillis = 82, easing = FastOutSlowInEasing))
        }

        // Phase 2: Golden burst & open Tamatebako chest
        isOpened = true
        flashAlpha.snapTo(0.88f)
        SoundEffectManager.playCollectSound()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        launch {
            flashAlpha.animateTo(0f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
        launch {
            chestScale.animateTo(1.12f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium))
            chestScale.animateTo(1.0f, tween(260))
        }
        burstProgress.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))

        // Phase 3: Reveal rewards
        showRewards = true
    }

    Dialog(
        onDismissRequest = { if (showRewards) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1F140A), Color(0xFF16100C), Color(0xFF0E0B09))
                    )
                )
        ) {
            // Sunburst rays + shockwave + coin/petal burst
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.40f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            GoldLight.copy(alpha = (if (isOpened) 0.42f else 0.18f) * glowPulse),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.62f * glowPulse
                    ),
                    center = center,
                    radius = size.minDimension * 0.62f * glowPulse
                )

                if (isOpened) {
                    rotate(degrees = rayAngle, pivot = center) {
                        val count = 14
                        val len = size.minDimension * 0.56f
                        for (i in 0 until count) {
                            val a = Math.toRadians(i * (360.0 / count)).toFloat()
                            val end = Offset(center.x + cos(a) * len, center.y + sin(a) * len)
                            drawLine(
                                brush = Brush.linearGradient(
                                    listOf(GoldLight.copy(alpha = 0.22f), Color.Transparent),
                                    start = center,
                                    end = end
                                ),
                                start = center,
                                end = end,
                                strokeWidth = 12f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                val bp = burstProgress.value
                if (bp > 0.01f && bp < 0.99f) {
                    drawCircle(
                        color = GoldLight.copy(alpha = (1f - bp) * 0.8f),
                        radius = size.minDimension * (0.12f + 0.44f * bp),
                        center = center,
                        style = Stroke(width = (1f - bp) * 14f + 2f)
                    )
                    val maxDist = size.minDimension * 0.46f
                    particles.forEach { p ->
                        val dist = maxDist * bp * p.speed
                        val pos = Offset(
                            center.x + cos(p.angleRad) * dist,
                            center.y + sin(p.angleRad) * dist - bp * 30f
                        )
                        drawCircle(
                            color = (if (p.isPetal) SakuraPink else GoldLight).copy(alpha = (1f - bp) * 0.95f),
                            radius = p.radius * (1f - bp * 0.3f),
                            center = pos
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = claim.nameVi,
                    color = GoldLight,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = NotoSansJP
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isOpened) "Chúc mừng bạn nhận được phần thưởng!" else "Đang mở rương báu...",
                    color = TextSecondary,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(26.dp))

                Image(
                    painter = painterResource(
                        id = if (isOpened) chestOpenDrawableRes(claim.tier) else chestDrawableRes(claim.tier)
                    ),
                    contentDescription = claim.nameVi,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(210.dp)
                        .graphicsLayer {
                            rotationZ = chestShake.value
                            scaleX = chestScale.value
                            scaleY = chestScale.value
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .border(2.5.dp, GoldLight.copy(alpha = if (isOpened) 0.85f else 0.45f), RoundedCornerShape(28.dp))
                )

                Spacer(modifier = Modifier.height(28.dp))

                AnimatedVisibility(
                    visible = showRewards,
                    enter = fadeIn(tween(280)) + scaleIn(initialScale = 0.8f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = InkDark.copy(alpha = 0.94f),
                                border = BorderStroke(1.6.dp, GoldAccent)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_game_coin),
                                        contentDescription = "Xu",
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = "+${claim.goldAwarded}",
                                        color = GoldLight,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            if (claim.omikujiTicketsAwarded > 0) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = InkDark.copy(alpha = 0.94f),
                                    border = BorderStroke(1.6.dp, NihonRedLight)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ConfirmationNumber,
                                            contentDescription = null,
                                            tint = NihonRedLight,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text(
                                            text = "+${claim.omikujiTicketsAwarded} Vé quẻ",
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }

                        if (claim.ticketConvertedToGold) {
                            Text(
                                text = "Túi vé quẻ đã đầy (5/5) nên được quy đổi thành +150 Xu!",
                                color = GoldLight.copy(alpha = 0.85f),
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        NihonStyleButton(
                            onClick = {
                                SoundEffectManager.playButtonClickSound()
                                onDismiss()
                            },
                            containerColor = GoldAccent,
                            contentColor = Color(0xFF1F160A),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Nhận thưởng!",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            if (flashAlpha.value > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(flashAlpha.value)
                        .background(Color(0xFFFFF8E1))
                )
            }
        }
    }
}
