package com.group02.mobile.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.widget.Toast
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
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.R
import com.group02.mobile.data.model.omikuji.OmikujiDailyRecord
import com.group02.mobile.data.model.omikuji.OmikujiFortune
import com.group02.mobile.data.model.omikuji.OmikujiProverb
import com.group02.mobile.data.remote.OmikujiRackEntryRemote
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.data.repository.OmikujiRepository
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private enum class OmikujiStage {
    READY,
    SHAKING,
    STICK_FALLING,
    FORTUNE_REVEAL,
    SUMMARY
}

private fun fortuneColor(
    fortune: OmikujiFortune,
    isDark: Boolean = NihonlishThemeState.isDarkMode
): Color = if (isDark) {
    when (fortune) {
        OmikujiFortune.DAIKICHI -> Color(0xFFFF6B6B)
        OmikujiFortune.CHUKICHI -> Color(0xFFFFCA4F)
        OmikujiFortune.SHOKICHI -> Color(0xFF5CE0A8)
        OmikujiFortune.KICHI -> Color(0xFF72B8FF)
        OmikujiFortune.SUEKICHI -> Color(0xFFFFB27D)
        OmikujiFortune.KYO -> Color(0xFFC8A6F5)
        OmikujiFortune.DAIKYO -> Color(0xFFFF758F)
    }
} else {
    when (fortune) {
        OmikujiFortune.DAIKICHI -> Color(0xFFC62828)
        OmikujiFortune.CHUKICHI -> Color(0xFFB68210)
        OmikujiFortune.SHOKICHI -> Color(0xFF2E7D5B)
        OmikujiFortune.KICHI -> Color(0xFF2B5B84)
        OmikujiFortune.SUEKICHI -> Color(0xFF8C5E3C)
        OmikujiFortune.KYO -> Color(0xFF6B538C)
        OmikujiFortune.DAIKYO -> Color(0xFF8E2434)
    }
}

private fun fortuneDisplayAccent(fortune: OmikujiFortune): Color = when (fortune) {
    OmikujiFortune.DAIKICHI -> NihonRedLight
    OmikujiFortune.CHUKICHI -> GoldAccent
    OmikujiFortune.SHOKICHI -> SuccessGreen
    OmikujiFortune.KICHI -> AizomeIndigo
    OmikujiFortune.SUEKICHI -> WarningOrange
    OmikujiFortune.KYO -> Color(0xFF9C7CB8)
    OmikujiFortune.DAIKYO -> ErrorRed
}

private fun categoryLabelVi(category: String): String = when (category) {
    "四字熟語" -> "Thành ngữ 4 chữ · 四字熟語"
    "俳句" -> "Thơ Haiku · 俳句"
    "和歌" -> "Thơ Waka · 和歌"
    else -> "Tục ngữ · ことわざ"
}

@Composable
fun OmikujiScreen(
    onNavigateBack: () -> Unit,
    onNavigateToKanji: (String) -> Unit = {},
    onNavigateToShop: () -> Unit = {},
    onNavigateToPublicProfile: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var allEntries by remember { mutableStateOf<List<OmikujiProverb>>(emptyList()) }
    var todayRecord by remember { mutableStateOf<OmikujiDailyRecord?>(null) }
    var collectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var luckyKanjiHanViet by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf(OmikujiStage.READY) }
    var showCollection by remember { mutableStateOf(false) }
    var showSlipWardrobe by remember { mutableStateOf(false) }
    var isRedrawingWithTicket by remember { mutableStateOf(false) }

    // Community Wooden Rack & Tying Animation State
    var selectedTab by remember { mutableIntStateOf(0) }
    var rackItems by remember { mutableStateOf<List<OmikujiRackEntryRemote>>(emptyList()) }
    var rackTotalTied by remember { mutableIntStateOf(0) }
    var isLoadingRack by remember { mutableStateOf(false) }
    var selectedRackSlip by remember { mutableStateOf<OmikujiRackEntryRemote?>(null) }
    var tyingRecord by remember { mutableStateOf<OmikujiDailyRecord?>(null) }
    var showTieSuccessBanner by remember { mutableStateOf(false) }
    val tieProgress = remember { Animatable(0f) }
    val currentUser = remember { runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() }
    val currentUid = remember(currentUser) { currentUser?.uid.orEmpty() }

    LaunchedEffect(todayRecord?.luckyKanji) {
        val kanji = todayRecord?.luckyKanji?.trim().orEmpty()
        luckyKanjiHanViet = if (kanji.isNotEmpty()) {
            runCatching {
                ContentRepository(context.applicationContext)
                    .getKanjiDetail(kanji)
                    ?.hanViet
                    ?.split(',', ';')
                    ?.firstOrNull()
                    ?.trim()
                    ?.uppercase()
                    .orEmpty()
            }.getOrDefault("")
        } else {
            ""
        }
    }

    // Animation channels
    val density = LocalDensity.current
    val boxRotate = remember { Animatable(0f) }
    val boxAxisShift = remember { Animatable(0f) }
    val boxFadeAlpha = remember { Animatable(1f) }
    val boxLiftY = remember { Animatable(0f) }
    val stickEmerge = remember { Animatable(0f) }
    val stickFreeFall = remember { Animatable(0f) }
    var isStickDetached by remember { mutableStateOf(false) }
    val flashAlpha = remember { Animatable(0f) }
    val slipSlideProgress = remember { Animatable(0f) }
    val proverbAlpha = remember { Animatable(0f) }
    val translationAlpha = remember { Animatable(0f) }
    val confirmAlpha = remember { Animatable(0f) }
    val unrollProgress = remember { Animatable(0f) }

    val ambientTransition = rememberInfiniteTransition(label = "omikujiAmbient")
    val ambientClock by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambientClock"
    )
    val idleFloatY by ambientTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idleFloatY"
    )

    fun loadCommunityRack(forceRefresh: Boolean = false) {
        if (isLoadingRack) return
        scope.launch {
            isLoadingRack = true
            val res = OmikujiRepository.getCommunityRack(forceRefresh)
            if (res.items.isNotEmpty() || res.totalTied > 0 || forceRefresh) {
                rackItems = res.items
                rackTotalTied = res.totalTied
            }
            isLoadingRack = false
        }
    }

    fun performTieRitual(record: OmikujiDailyRecord) {
        val tiedLocal = OmikujiRepository.markTodayTied(context) ?: record.copy(isTied = true)
        todayRecord = tiedLocal

        // Optimistic center slip so animation plays smoothly right away
        val myUid = currentUid.ifEmpty { "guest" }
        val optimisticId = "${myUid}_${record.dateKey}"
        val optimisticEntry = OmikujiRackEntryRemote(
            id = optimisticId,
            uid = myUid,
            displayName = currentUser?.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Bạn",
            avatarUrl = currentUser?.photoUrl?.toString().orEmpty(),
            photoUrl = "",
            date = record.dateKey,
            entryId = record.entry.id,
            fortune = record.entry.fortune.key,
            tiedAt = System.currentTimeMillis(),
            slipStyle = NihonlishShopState.equippedSlipStyleId,
            avatarFrameId = NihonlishShopState.equippedFrameId
        )
        val alreadyOnRack = rackItems.any { it.id == optimisticId }
        rackItems = listOf(optimisticEntry) + rackItems.filterNot { it.id == optimisticId }
        if (!alreadyOnRack) rackTotalTied += 1

        // Sync to backend community rack in parallel
        scope.launch {
            OmikujiRepository.tieToCommunityRack(context, record)
                .onSuccess { res ->
                    rackItems = res.items
                    rackTotalTied = res.totalTied
                }
                .onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message ?: "Không thể đồng bộ quẻ lên giá gỗ.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        }

        // Play 3-phase tying ritual on the Wooden Rack tab
        scope.launch {
            showTieSuccessBanner = false
            tyingRecord = tiedLocal
            selectedTab = 1
            tieProgress.snapTo(0f)
            SoundEffectManager.playCardFlipSound()
            tieProgress.animateTo(
                targetValue = 0.45f,
                animationSpec = tween(durationMillis = 580, easing = FastOutSlowInEasing)
            )
            SoundEffectManager.playCollectSound()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            tieProgress.animateTo(
                targetValue = 0.78f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
            tieProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
            tyingRecord = null
            showTieSuccessBanner = true
        }
    }

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
        NihonlishShopState.loadLocal(context)
        scope.launch {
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
        allEntries = OmikujiRepository.getAllEntries(context)
        collectedIds = OmikujiRepository.getCollectedIds(context)
        val existing = OmikujiRepository.getTodayRecord(context)
        todayRecord = existing
        if (existing != null) {
            stage = OmikujiStage.SUMMARY
            unrollProgress.snapTo(1f)
        }
        launch {
            val res = OmikujiRepository.getCommunityRack(false)
            if (res.items.isNotEmpty() || res.totalTied > 0) {
                rackItems = res.items
                rackTotalTied = res.totalTied
            }
        }
        val synced = OmikujiRepository.syncFromCloud(context)
        collectedIds = OmikujiRepository.getCollectedIds(context)
        if (synced != null) {
            if (stage == OmikujiStage.READY) {
                todayRecord = synced
                stage = OmikujiStage.SUMMARY
                unrollProgress.snapTo(1f)
            } else if (stage == OmikujiStage.SUMMARY) {
                todayRecord = synced
            }
        }
    }

    fun startRitual(recordToShow: OmikujiDailyRecord) {
        if (stage == OmikujiStage.SHAKING || stage == OmikujiStage.STICK_FALLING) return
        scope.launch {
            todayRecord = recordToShow
            collectedIds = OmikujiRepository.getCollectedIds(context)
            stage = OmikujiStage.SHAKING
            unrollProgress.snapTo(0f)
            slipSlideProgress.snapTo(0f)
            proverbAlpha.snapTo(0f)
            translationAlpha.snapTo(0f)
            confirmAlpha.snapTo(0f)
            isStickDetached = false
            boxFadeAlpha.snapTo(1f)
            boxLiftY.snapTo(0f)
            boxAxisShift.snapTo(0f)
            stickEmerge.snapTo(0f)
            stickFreeFall.snapTo(0f)
            flashAlpha.snapTo(0f)

            // 1. Tilt the shaker box downward (148°) and shake naturally along its axis
            boxRotate.animateTo(148f, animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing))
            val beats = listOf(18f, -15f, 20f, -16f, 16f, -14f, 18f, -12f, 10f, 0f)
            beats.forEachIndexed { idx, amp ->
                if (idx % 2 == 0) {
                    SoundEffectManager.playButtonClickSound()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                val tiltDelta = if (idx % 2 == 0) 153f else 143f
                launch {
                    boxRotate.animateTo(
                        targetValue = if (idx == beats.lastIndex) 148f else tiltDelta,
                        animationSpec = tween(durationMillis = 82, easing = FastOutSlowInEasing)
                    )
                }
                boxAxisShift.animateTo(amp, animationSpec = tween(durationMillis = 82, easing = FastOutSlowInEasing))
            }
            boxAxisShift.animateTo(0f, tween(70))
            boxRotate.animateTo(148f, tween(70))

            // 2A. Stick slides straight OUT of the exact dark round hole (clipped cleanly at hole rim)
            stage = OmikujiStage.STICK_FALLING
            SoundEffectManager.playSelectSound()
            stickEmerge.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
            )
            delay(110L)

            // 2B. Detach seamlessly from hole exit, fade & lift box away, stick curves upright into center
            isStickDetached = true
            launch { boxFadeAlpha.animateTo(0f, tween(durationMillis = 360, easing = FastOutSlowInEasing)) }
            launch { boxLiftY.animateTo(-72f, tween(durationMillis = 380, easing = FastOutSlowInEasing)) }
            stickFreeFall.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 540, easing = FastOutSlowInEasing)
            )
            flashAlpha.snapTo(0.85f)
            SoundEffectManager.playCollectSound()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            flashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 480))
            delay(220L)

            // 3. Split reveal: vertical fortune slip slides right, proverb + translation fade in left
            boxRotate.snapTo(0f)
            boxFadeAlpha.snapTo(1f)
            boxLiftY.snapTo(0f)
            isStickDetached = false
            stickEmerge.snapTo(0f)
            stickFreeFall.snapTo(0f)
            stage = OmikujiStage.FORTUNE_REVEAL
            SoundEffectManager.playCardFlipSound()
            slipSlideProgress.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing))
            proverbAlpha.animateTo(1f, animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing))
            delay(180L)
            translationAlpha.animateTo(1f, animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing))
            confirmAlpha.animateTo(1f, animationSpec = tween(durationMillis = 300))
        }
    }

    fun openSummary() {
        scope.launch {
            unrollProgress.snapTo(0f)
            stage = OmikujiStage.SUMMARY
            SoundEffectManager.playCardFlipSound()
            unrollProgress.animateTo(1f, animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing))
        }
    }

    fun triggerDraw() {
        if (stage != OmikujiStage.READY) return
        if (allEntries.isEmpty()) return
        val record = OmikujiRepository.drawToday(context)
        startRitual(record)
        scope.launch {
            OmikujiRepository.pushToCloud(context)
            collectedIds = OmikujiRepository.getCollectedIds(context)
        }
    }

    // Physical phone shake detection via accelerometer while READY
    DisposableEffect(stage, allEntries.size) {
        if (stage != OmikujiStage.READY) {
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var lastShakeMs = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return
                val ax = event.values[0] / SensorManager.GRAVITY_EARTH
                val ay = event.values[1] / SensorManager.GRAVITY_EARTH
                val az = event.values[2] / SensorManager.GRAVITY_EARTH
                val gForce = sqrt(ax * ax + ay * ay + az * az)
                val now = System.currentTimeMillis()
                if (gForce > 2.3f && now - lastShakeMs > 1200L) {
                    lastShakeMs = now
                    triggerDraw()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (accel != null) {
            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed Japanese shrine dawn backdrop
        Image(
            painter = painterResource(id = R.drawable.omikuji_shrine_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (NihonlishThemeState.isDarkMode) {
                            listOf(
                                Color(0xFF140E18).copy(alpha = 0.62f),
                                Color(0xFF18111D).copy(alpha = 0.45f),
                                Color(0xFF120D14).copy(alpha = 0.80f)
                            )
                        } else {
                            listOf(
                                Color(0xFFFFF8EE).copy(alpha = 0.42f),
                                Color(0xFFFFF4E4).copy(alpha = 0.24f),
                                Color(0xFFF6EBDC).copy(alpha = 0.68f)
                            )
                        }
                    )
                )
        )

        // Drifting sakura petals & warm lantern dust motes
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (i in 0 until 14) {
                val p = (ambientClock + i * 0.071f) % 1f
                val px = ((i * 89f) % w) + sin((p * 2f * PI).toFloat() + i) * 32f
                val py = p * (h + 60f) - 30f
                val petalAlpha = (0.30f + (i % 3) * 0.16f).coerceIn(0f, 0.72f)
                drawCircle(
                    color = if (i % 3 == 0) Color(0xFFFFD54F).copy(alpha = petalAlpha * 0.75f)
                    else Color(0xFFFFB7C5).copy(alpha = petalAlpha),
                    radius = if (i % 3 == 0) 3.5f else 6.5f + (i % 2) * 2.5f,
                    center = Offset(px, py)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            NihonStyleTopBar(
                title = "Rút quẻ Omikuji",
                jpCaption = "籤",
                onNavigateBack = onNavigateBack,
                actions = {
                    NihonStyleIconButton(
                        onClick = {
                            SoundEffectManager.playButtonClickSound()
                            showSlipWardrobe = true
                        },
                        size = 34.dp
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Đổi giấy quẻ",
                            tint = GoldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    NihonStyleCard(
                        containerColor = InkDarkSolid,
                        borderColor = GoldAccent.copy(alpha = 0.6f),
                        onClick = { showCollection = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bookmark,
                                contentDescription = "Sổ quẻ đã rút",
                                tint = GoldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${collectedIds.size}/${allEntries.size}",
                                color = GoldAccent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            )

            if (selectedTab == 1 || stage == OmikujiStage.READY || stage == OmikujiStage.SUMMARY) {
                NihonStyleTabBar(
                    tabs = listOf(
                        NihonTabItem(label = "Rút quẻ", accent = GoldAccent),
                        NihonTabItem(
                            label = "Giá buộc quẻ",
                            badge = if (rackTotalTied > 0) "$rackTotalTied" else null,
                            accent = NihonRedLight
                        )
                    ),
                    selectedIndex = selectedTab,
                    onSelectTab = { tab ->
                        selectedTab = tab
                        if (tab == 1 && rackItems.isEmpty()) {
                            loadCommunityRack(forceRefresh = true)
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (selectedTab == 1) {
                    OmikujiWoodenRackView(
                        rackItems = rackItems,
                        totalTied = rackTotalTied,
                        isLoading = isLoadingRack,
                        currentUid = currentUid,
                        todayRecord = todayRecord,
                        allEntries = allEntries,
                        ambientClock = ambientClock,
                        tyingRecord = tyingRecord,
                        tieProgress = tieProgress.value,
                        showSuccessBanner = showTieSuccessBanner,
                        onRefresh = { loadCommunityRack(forceRefresh = true) },
                        onSelectSlip = { selectedRackSlip = it },
                        onBackToDraw = { selectedTab = 0 },
                        onTieToday = { rec -> performTieRitual(rec) }
                    )
                } else {
                // Stage 1-3: Interactive Omikuji Cylinder & Falling Bamboo Stick
                if (stage == OmikujiStage.READY || stage == OmikujiStage.SHAKING || stage == OmikujiStage.STICK_FALLING) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        NihonStyleCard(
                            containerColor = InkDarkSolid.copy(alpha = 0.92f),
                            borderColor = GoldAccent.copy(alpha = 0.6f),
                            accentStripeColor = NihonRedLight
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "御神籤 · Lời Chúc Đầu Ngày",
                                    color = GoldAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = when (stage) {
                                        OmikujiStage.READY -> "Lắc điện thoại hoặc chạm vào ống xăm để rút quẻ hôm nay"
                                        OmikujiStage.SHAKING -> "Đang lắc ống xăm..."
                                        else -> "Một quẻ tre đã rơi ra!"
                                    },
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Central Shaker Stage (exact hole-aligned stick emergence + smooth curved free-fall)
                        val boxSize = 210.dp
                        val holeDist = 57.dp // Measured exact hole center (y=0.227) on 210dp cylinder PNG
                        val stickPngSize = 156.dp
                        val stickVisibleExitDist = 66.dp // Stick center offset outside hole rim when fully emerged
                        val tiltRad = (boxRotate.value * PI / 180.0).toFloat()
                        val axisShiftPx = boxAxisShift.value * density.density
                        val axisX = sin(tiltRad) * axisShiftPx
                        val axisY = -cos(tiltRad) * axisShiftPx
                        val baseBoxShiftY = if (stage == OmikujiStage.SHAKING || stage == OmikujiStage.STICK_FALLING) {
                            with(density) { (-34.dp).toPx() }
                        } else {
                            idleFloatY
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Warm golden halo behind cylinder
                            Canvas(modifier = Modifier.size(280.dp)) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(
                                            Color(0xFFFFE082).copy(
                                                alpha = (if (stage == OmikujiStage.SHAKING) 0.55f else 0.34f) * boxFadeAlpha.value
                                            ),
                                            Color(0xFFFFB74D).copy(alpha = 0.14f * boxFadeAlpha.value),
                                            Color.Transparent
                                        )
                                    )
                                )
                                if (stage == OmikujiStage.SHAKING) {
                                    for (i in 0 until 8) {
                                        val a = (ambientClock * 10f + i * (2f * PI / 8f)).toFloat()
                                        val dist = 90f + sin(a * 2f) * 18f
                                        drawCircle(
                                            color = Color(0xFFFFF59D).copy(alpha = 0.85f),
                                            radius = 5f,
                                            center = Offset(
                                                size.width / 2f + cos(a) * dist,
                                                size.height / 2f + sin(a) * dist
                                            )
                                        )
                                    }
                                }
                            }

                            // Omikuji Wooden Shaker Box
                            Image(
                                painter = painterResource(id = R.drawable.omikuji_cylinder_box),
                                contentDescription = "Ống xăm Omikuji",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(boxSize)
                                    .graphicsLayer {
                                        translationX = axisX
                                        translationY = axisY + baseBoxShiftY + boxLiftY.value
                                        rotationZ = boxRotate.value
                                        alpha = boxFadeAlpha.value
                                    }
                                    .clickable(enabled = stage == OmikujiStage.READY) {
                                        triggerDraw()
                                    }
                            )

                            // Phase 2A: Clipped bamboo stick sliding strictly OUT of the exact dark round hole
                            if (stage == OmikujiStage.STICK_FALLING && !isStickDetached && stickEmerge.value > 0.005f) {
                                val apertureHeight = 175.dp
                                val apertureCenterOffsetY = -(holeDist + apertureHeight / 2f)
                                Box(
                                    modifier = Modifier
                                        .size(boxSize)
                                        .graphicsLayer {
                                            translationX = axisX
                                            translationY = axisY + baseBoxShiftY
                                            rotationZ = boxRotate.value
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .offset(y = apertureCenterOffsetY)
                                            .size(width = 92.dp, height = apertureHeight)
                                            .clipToBounds(),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        val slidePx = with(density) {
                                            val hidden = (stickPngSize * 0.88f).toPx()
                                            val emerged = (-14.dp).toPx()
                                            hidden + (emerged - hidden) * stickEmerge.value
                                        }
                                        Image(
                                            painter = painterResource(id = R.drawable.omikuji_bamboo_stick),
                                            contentDescription = "Quẻ tre Omikuji",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .size(stickPngSize)
                                                .graphicsLayer { translationY = slidePx }
                                        )
                                    }
                                }
                            }

                            // Phase 2B: Seamless handoff — detached bamboo stick curves smoothly to upright center
                            if (stage == OmikujiStage.STICK_FALLING && isStickDetached) {
                                val fortuneTint = todayRecord?.entry?.fortune?.let(::fortuneDisplayAccent) ?: GoldAccent
                                val exitRad = (148.0 * PI / 180.0).toFloat()
                                val exitDistPx = with(density) { (holeDist + stickVisibleExitDist).toPx() }
                                val startX = sin(exitRad) * exitDistPx
                                val startY = -cos(exitRad) * exitDistPx + baseBoxShiftY
                                val t = stickFreeFall.value.coerceIn(0f, 1f)
                                val curX = startX * (1f - t)
                                val curY = startY + (with(density) { 12.dp.toPx() } - startY) * t - sin(t * PI).toFloat() * with(density) { 26.dp.toPx() }
                                val curRot = 148f * (1f - t)
                                val curScale = 1f + 0.16f * t

                                Box(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            translationX = curX
                                            translationY = curY
                                            rotationZ = curRot
                                            scaleX = curScale
                                            scaleY = curScale
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.omikuji_bamboo_stick),
                                        contentDescription = "Quẻ tre Omikuji",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(stickPngSize)
                                    )
                                }

                                if (flashAlpha.value > 0.04f) {
                                    Canvas(
                                        modifier = Modifier
                                            .size(230.dp)
                                            .graphicsLayer { translationY = with(density) { 12.dp.toPx() } }
                                    ) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                listOf(
                                                    fortuneTint.copy(alpha = flashAlpha.value),
                                                    Color.White.copy(alpha = flashAlpha.value * 0.55f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        if (stage == OmikujiStage.READY) {
                            NihonStyleButton(
                                onClick = { triggerDraw() },
                                containerColor = NihonRedLight,
                                contentColor = OnAccentLight,
                                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Lắc ống xăm rút quẻ",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.height(50.dp))
                        }
                    }
                }

                // Stage 4: Split Fortune Reveal — Slip slides RIGHT, Proverb + Translation appear LEFT
                val revealRecord = todayRecord
                if (stage == OmikujiStage.FORTUNE_REVEAL && revealRecord != null) {
                    val entry = revealRecord.entry
                    val f = entry.fortune
                    val stampColor = fortuneColor(f)
                    val paperBg = if (NihonlishThemeState.isDarkMode) Color(0xFF26201D) else Color(0xFFFFFAF0)
                    val paperInk = if (NihonlishThemeState.isDarkMode) Color(0xFFF6EFE2) else Color(0xFF231D18)
                    val paperSub = if (NihonlishThemeState.isDarkMode) Color(0xFFCBBFA9) else Color(0xFF66584A)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        NihonStyleCard(
                            containerColor = InkDarkSolid.copy(alpha = 0.90f),
                            borderColor = stampColor.copy(alpha = 0.65f),
                            accentStripeColor = stampColor
                        ) {
                            Text(
                                text = "御神籤 · Quẻ của bạn hôm nay",
                                color = GoldAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = NotoSansJP,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // LEFT: Proverb & Vietnamese Translation
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = paperBg,
                                border = BorderStroke(1.8.dp, stampColor.copy(alpha = 0.6f)),
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        alpha = proverbAlpha.value
                                        translationX = (1f - proverbAlpha.value) * -28f
                                    }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        NihonStyleBadge(
                                            text = categoryLabelVi(entry.category).substringBefore(" ·"),
                                            accent = fortuneDisplayAccent(f)
                                        )
                                        NihonStyleIconButton(
                                            onClick = { TtsManager.speak(context, entry.jp, entry.kana, 1.0f) },
                                            size = 32.dp
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Nghe tiếng Nhật",
                                                tint = GoldAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = entry.jp,
                                        color = paperInk,
                                        fontSize = if (entry.jp.length > 14) 18.sp else 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP,
                                        lineHeight = 28.sp
                                    )

                                    if (entry.kana.isNotBlank() && entry.kana != entry.jp) {
                                        Text(
                                            text = entry.kana,
                                            color = stampColor,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = NotoSansJP
                                        )
                                    }
                                    if (entry.romaji.isNotBlank()) {
                                        Text(
                                            text = entry.romaji,
                                            color = paperSub,
                                            fontSize = 11.5.sp,
                                            fontStyle = FontStyle.Italic
                                        )
                                    }
                                    if (entry.author.isNotBlank()) {
                                        Text(
                                            text = "— ${entry.author}",
                                            color = paperSub,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer {
                                                alpha = translationAlpha.value
                                                translationY = (1f - translationAlpha.value) * 12f
                                            },
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        HorizontalDivider(
                                            color = stampColor.copy(alpha = 0.28f),
                                            thickness = 1.dp
                                        )
                                        Text(
                                            text = "“${entry.vi}”",
                                            color = paperInk,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                            }

                            // RIGHT: Vertical Omikuji Fortune Slip sliding out
                            val mySlipSkinId = NihonlishShopState.equippedSlipStyleId
                            val mySlipVisual = resolveOmikujiSlipVisual(mySlipSkinId, NihonlishThemeState.isDarkMode)
                            val activeSlipBg = if (mySlipSkinId.isNotBlank()) mySlipVisual.paperBg else paperBg
                            val activeSlipInk = if (mySlipSkinId.isNotBlank()) mySlipVisual.paperInk else paperInk
                            val activeSlipStamp = mySlipVisual.sealColorOverride ?: stampColor
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = activeSlipBg,
                                border = BorderStroke(2.2.dp, if (mySlipSkinId.isNotBlank()) mySlipVisual.borderColor else stampColor),
                                shadowElevation = 8.dp,
                                modifier = Modifier
                                    .width(106.dp)
                                    .graphicsLayer {
                                        translationX = (1f - slipSlideProgress.value) * -140f
                                        scaleX = 0.82f + 0.18f * slipSlideProgress.value
                                        scaleY = 0.82f + 0.18f * slipSlideProgress.value
                                        alpha = (slipSlideProgress.value * 1.6f).coerceIn(0f, 1f)
                                    }
                            ) {
                                Box {
                                OmikujiSlipPatternOverlay(slipStyleId = mySlipSkinId, modifier = Modifier.matchParentSize())
                                Column(
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .border(1.dp, activeSlipStamp.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "御神籤",
                                        color = activeSlipStamp.copy(alpha = 0.85f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP
                                    )
                                    HorizontalDivider(
                                        color = activeSlipStamp.copy(alpha = 0.35f),
                                        thickness = 0.8.dp,
                                        modifier = Modifier.width(44.dp)
                                    )
                                    Text(
                                        text = f.kanji.toCharArray().joinToString("\n"),
                                        color = activeSlipStamp,
                                        fontSize = if (f.kanji.length == 1) 42.sp else 34.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP,
                                        lineHeight = 40.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    HorizontalDivider(
                                        color = activeSlipStamp.copy(alpha = 0.35f),
                                        thickness = 0.8.dp,
                                        modifier = Modifier.width(44.dp)
                                    )
                                    Text(
                                        text = f.nameVi,
                                        color = activeSlipInk,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                }
                            }
                        }

                        NihonStyleButton(
                            onClick = { openSummary() },
                            enabled = confirmAlpha.value > 0.5f,
                            containerColor = NihonRedLight,
                            contentColor = OnAccentLight,
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { alpha = confirmAlpha.value }
                        ) {
                            Text(
                                text = "Xác nhận · Xem bảng tổng kết",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Stage 5: Unrolling Cream Washi Fortune Slip Summary
                val record = todayRecord
                if (stage == OmikujiStage.SUMMARY && record != null) {
                    val entry = record.entry
                    val f = entry.fortune
                    val equippedSkinId = NihonlishShopState.equippedSlipStyleId
                    val slipVisual = resolveOmikujiSlipVisual(equippedSkinId, NihonlishThemeState.isDarkMode)
                    val stampColor = slipVisual.sealColorOverride ?: fortuneColor(f)
                    val paperBg = if (equippedSkinId.isNotBlank()) slipVisual.paperBg else if (NihonlishThemeState.isDarkMode) Color(0xFF26201D) else Color(0xFFFFFAF0)
                    val paperInk = if (equippedSkinId.isNotBlank()) slipVisual.paperInk else if (NihonlishThemeState.isDarkMode) Color(0xFFF6EFE2) else Color(0xFF231D18)
                    val paperSub = if (equippedSkinId.isNotBlank()) slipVisual.paperSub else if (NihonlishThemeState.isDarkMode) Color(0xFFCBBFA9) else Color(0xFF66584A)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top red scroll dowel
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF6E1410), Color(0xFFB91C1C), Color(0xFF6E1410))
                                    )
                                )
                        )

                        // Washi paper body animated unroll
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = paperBg,
                            border = BorderStroke(2.dp, stampColor.copy(alpha = 0.78f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleY = unrollProgress.value.coerceIn(0.05f, 1f)
                                    alpha = (unrollProgress.value * 1.4f).coerceIn(0f, 1f)
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                                }
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                            if (equippedSkinId.isNotBlank()) {
                                OmikujiSlipPatternOverlay(
                                    slipStyleId = equippedSkinId,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp)
                                    .border(0.9.dp, stampColor.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Fortune Hanko Seal + Tier Title
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "QUẺ HÔM NAY · ${record.dateKey}",
                                            color = stampColor,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = f.nameVi,
                                            color = paperInk,
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = NotoSansJP
                                        )
                                    }

                                    // Authentic square Hanko seal stamp
                                    Box(
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(stampColor.copy(alpha = 0.12f))
                                            .border(2.5.dp, stampColor, RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = f.kanji,
                                            color = stampColor,
                                            fontSize = if (f.kanji.length == 1) 34.sp else 23.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = NotoSansJP
                                        )
                                    }
                                }

                                Text(
                                    text = f.taglineVi,
                                    color = stampColor,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                HorizontalDivider(color = stampColor.copy(alpha = 0.28f), thickness = 1.dp)

                                // Proverb / Idiom / Haiku Showcase
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    NihonStyleBadge(
                                        text = categoryLabelVi(entry.category),
                                        accent = fortuneDisplayAccent(f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        NihonStyleIconButton(
                                            onClick = { TtsManager.speak(context, entry.jp, entry.kana, 1.0f) },
                                            size = 34.dp
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Nghe tiếng Nhật",
                                                tint = GoldAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        NihonStyleIconButton(
                                            onClick = { TtsManager.speak(context, entry.jp, entry.kana, 0.7f) },
                                            size = 34.dp
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SlowMotionVideo,
                                                contentDescription = "Nghe chậm",
                                                tint = SakuraPink,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = entry.jp,
                                        color = paperInk,
                                        fontSize = if (entry.jp.length > 14) 20.sp else 25.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 32.sp
                                    )
                                    if (entry.kana.isNotBlank() && entry.kana != entry.jp) {
                                        Text(
                                            text = entry.kana,
                                            color = stampColor,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = NotoSansJP,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    if (entry.romaji.isNotBlank()) {
                                        Text(
                                            text = entry.romaji,
                                            color = paperSub,
                                            fontSize = 12.sp,
                                            fontStyle = FontStyle.Italic,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    if (entry.author.isNotBlank()) {
                                        Text(
                                            text = "— ${entry.author}",
                                            color = paperSub,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                // Vietnamese Meaning Card (English kept in JSON for future expansion)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = stampColor.copy(alpha = 0.08f),
                                    border = BorderStroke(0.9.dp, stampColor.copy(alpha = 0.28f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "BẢN DỊCH & Ý NGHĨA",
                                            color = stampColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "“${entry.vi}”",
                                            color = paperInk,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = entry.viMeaning,
                                            color = paperSub,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }

                                // Lucky Kanji & Color Strip
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            val k = record.luckyKanji.trim()
                                            if (k.isNotEmpty()) {
                                                SoundEffectManager.playButtonClickSound()
                                                onNavigateToKanji(k)
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = GoldAccent.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text("Chữ may mắn", color = paperSub, fontSize = 10.5.sp)
                                            Text(
                                                text = record.luckyKanji,
                                                color = stampColor,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = NotoSansJP
                                            )
                                            Text(
                                                text = if (luckyKanjiHanViet.isNotBlank()) {
                                                    "$luckyKanjiHanViet · Tra →"
                                                } else {
                                                    "Tra Kanji →"
                                                },
                                                color = stampColor.copy(alpha = 0.85f),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = SakuraPink.copy(alpha = 0.12f),
                                        border = BorderStroke(0.8.dp, SakuraPink.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .weight(1.6f)
                                            .fillMaxHeight()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text("Màu hợp hôm nay", color = paperSub, fontSize = 10.5.sp)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = record.luckyColorVi,
                                                color = paperInk,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }

                                // 3-Pillar Daily Advice
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OmikujiAdviceRow("Học tập", entry.studyAdvice, GoldAccent, paperInk, paperSub)
                                    OmikujiAdviceRow("Mục tiêu", entry.workAdvice, AizomeIndigo, paperInk, paperSub)
                                    OmikujiAdviceRow("Tâm trạng", entry.moodAdvice, SakuraPink, paperInk, paperSub)
                                }

                                // Traditional Tie-to-Rack Ritual (available for all 7 fortunes)
                                HorizontalDivider(color = stampColor.copy(alpha = 0.25f), thickness = 1.dp)
                                if (record.isTied) {
                                    val todaySlipOnRack = rackItems.any {
                                        it.uid == currentUid.ifEmpty { "guest" } && it.date == record.dateKey
                                    }
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                selectedTab = 1
                                                if (rackItems.isEmpty()) loadCommunityRack(forceRefresh = true)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = SuccessGreen.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.5f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = SuccessGreen,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = if (f.isBadLuck) {
                                                        "Đã buộc quẻ giải xui — chạm xem giá gỗ"
                                                    } else {
                                                        "Đã buộc quẻ kết duyên lành — chạm xem giá gỗ"
                                                    },
                                                    color = paperInk,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "Xem →",
                                                    color = SuccessGreen,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                        if (!todaySlipOnRack) {
                                            NihonStyleButton(
                                                onClick = { performTieRitual(record) },
                                                containerColor = if (NihonlishThemeState.isDarkMode && f.isBadLuck) Color(0xFFB8324B) else stampColor,
                                                contentColor = OnAccentLight,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "Gửi quẻ lên giá gỗ & xem hiệu ứng",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        } else {
                                            NihonStyleOutlinedButton(
                                                onClick = { performTieRitual(record) },
                                                borderColor = stampColor.copy(alpha = 0.65f),
                                                contentColor = stampColor,
                                                containerColor = paperBg,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Replay,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Xem lại hiệu ứng buộc quẻ",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        NihonStyleButton(
                                            onClick = { performTieRitual(record) },
                                            containerColor = if (NihonlishThemeState.isDarkMode && f.isBadLuck) Color(0xFFB8324B) else stampColor,
                                            contentColor = OnAccentLight,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = if (f.isBadLuck) {
                                                    "Buộc quẻ lên giá gỗ giải xui"
                                                } else {
                                                    "Buộc quẻ lên giá gỗ kết duyên lành"
                                                },
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        if (!f.isBadLuck) {
                                            Text(
                                                text = "Theo phong tục Nhật, quẻ tốt có thể giữ bên mình hoặc buộc lên giá gỗ để kết duyên lành.",
                                                color = paperSub,
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                            }
                        }

                        // Footer Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NihonStyleOutlinedButton(
                                onClick = { startRitual(record) },
                                borderColor = GoldAccent,
                                contentColor = GoldAccent,
                                containerColor = InkDarkSolid,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Lắc xem lại", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            NihonStyleButton(
                                onClick = { showCollection = true },
                                containerColor = NihonRedLight,
                                contentColor = OnAccentLight,
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Sổ quẻ (${collectedIds.size}/${allEntries.size})",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Extra Draw Ticket (Shop utility)
                        val tickets = NihonlishShopState.omikujiTickets
                        if (tickets > 0) {
                            NihonStyleButton(
                                onClick = {
                                    if (!isRedrawingWithTicket) {
                                        isRedrawingWithTicket = true
                                        scope.launch {
                                            val result = OmikujiRepository.redrawTodayWithTicket(context)
                                            isRedrawingWithTicket = false
                                            result.onSuccess { newRecord ->
                                                collectedIds = OmikujiRepository.getCollectedIds(context)
                                                startRitual(newRecord)
                                            }.onFailure { err ->
                                                SoundEffectManager.playIncorrectSound()
                                                Toast.makeText(
                                                    context,
                                                    err.message ?: "Không thể sử dụng vé lúc này.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                enabled = !isRedrawingWithTicket,
                                containerColor = GoldAccent,
                                contentColor = Color(0xFF1F160A),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isRedrawingWithTicket) {
                                    CircularProgressIndicator(
                                        color = Color(0xFF1F160A),
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.ConfirmationNumber,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Dùng vé rút thêm quẻ (còn $tickets vé)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        } else {
                            NihonStyleOutlinedButton(
                                onClick = onNavigateToShop,
                                borderColor = GoldAccent.copy(alpha = 0.7f),
                                contentColor = GoldAccent,
                                containerColor = InkDarkSolid.copy(alpha = 0.90f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storefront,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Mua Vé rút thêm quẻ tại Cửa hàng",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
                }
            }
        }
    }

    selectedRackSlip?.let { slip ->
        val matchedEntry = remember(slip.entryId, allEntries) {
            allEntries.firstOrNull { it.id == slip.entryId }
        }
        TiedSlipDetailDialog(
            slip = slip,
            entry = matchedEntry,
            isMine = slip.uid == currentUid || slip.uid == "guest",
            onVisitProfile = if (slip.uid.isNotBlank() && slip.uid != "guest" && slip.uid != currentUid) {
                {
                    selectedRackSlip = null
                    onNavigateToPublicProfile(slip.uid)
                }
            } else null,
            onDismiss = { selectedRackSlip = null }
        )
    }

    if (showSlipWardrobe) {
        CosmeticWardrobeDialog(
            initialTab = 3,
            onNavigateToShop = {
                showSlipWardrobe = false
                onNavigateToShop()
            },
            onDismiss = { showSlipWardrobe = false }
        )
    }

    if (showCollection) {
        OmikujiCollectionDialog(
            allEntries = allEntries,
            collectedIds = collectedIds,
            onDismiss = { showCollection = false }
        )
    }
}

@Composable
private fun OmikujiRackAvatar(
    avatarUrl: String,
    photoUrl: String,
    size: Dp,
    borderColor: Color,
    frameId: String = ""
) {
    val hasFrame = frameId.isNotBlank()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(if (hasFrame) size + 6.dp else size)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(InkDarkSolid)
                .border(if (hasFrame) 0.dp else 1.4.dp, if (hasFrame) Color.Transparent else borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            when {
                avatarUrl.isNotBlank() -> {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = "Ảnh đại diện",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                photoUrl.isNotBlank() && photoUrl != "👤" -> {
                    Text(
                        text = photoUrl,
                        fontSize = (size.value * 0.56f).sp,
                        textAlign = TextAlign.Center
                    )
                }
                else -> {
                    Image(
                        painter = painterResource(id = R.drawable.avatar_default_nihonlish),
                        contentDescription = "Ảnh đại diện",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
            }
        }
        if (hasFrame) {
            AvatarFrameRing(frameId = frameId, size = size + 6.dp, shape = CircleShape)
        }
    }
}

@Composable
private fun TiedSlipNode(
    slip: OmikujiRackEntryRemote,
    isMine: Boolean,
    ambientClock: Float,
    swayPhase: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fortune = OmikujiFortune.fromKey(slip.fortune)
    val skinId = slip.slipStyle
    val hasCustomSkin = skinId.isNotBlank()
    val visual = resolveOmikujiSlipVisual(skinId, isDarkFallback = false)
    val sealColor = visual.sealColorOverride ?: fortuneColor(fortune, isDark = false)
    val paperColor = if (hasCustomSkin) visual.paperBg else if (isMine) Color(0xFFFFF8E6) else Color(0xFFFFFAF0)
    val nameInkColor = if (hasCustomSkin) visual.paperInk else Color(0xFF2B2118)
    val rimColor = when {
        hasCustomSkin -> visual.borderColor
        isMine -> GoldAccent
        else -> sealColor.copy(alpha = 0.58f)
    }
    val swayDeg = sin(ambientClock * 2.0 * PI + swayPhase).toFloat() * if (isMine) 2.8f else 2.2f

    Box(
        modifier = modifier
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0f)
                rotationZ = swayDeg
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Folded top paper knot clasping the hemp rope
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(visual.knotTopColor, paperColor, visual.knotBottomColor)
                        )
                    )
                    .border(0.8.dp, rimColor, RoundedCornerShape(3.dp))
            )
            // Hanging folded Washi ribbon body
            Surface(
                shape = RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp, topStart = 2.dp, topEnd = 2.dp),
                color = paperColor,
                border = BorderStroke(if (isMine) 2.dp else 1.2.dp, rimColor),
                shadowElevation = if (isMine) 6.dp else 3.dp,
                modifier = Modifier.width(if (isMine) 94.dp else 82.dp)
            ) {
                Box {
                    if (hasCustomSkin) {
                        OmikujiSlipPatternOverlay(slipStyleId = skinId, modifier = Modifier.matchParentSize())
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isMine) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = NihonRedLight
                            ) {
                                Text(
                                    text = "Của bạn",
                                    color = Color.White,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        OmikujiRackAvatar(
                            avatarUrl = slip.avatarUrl,
                            photoUrl = slip.photoUrl,
                            size = if (isMine) 32.dp else 26.dp,
                            borderColor = if (isMine) GoldAccent else sealColor.copy(alpha = 0.7f),
                            frameId = slip.avatarFrameId
                        )
                        Text(
                            text = fortune.kanji,
                            color = sealColor,
                            fontSize = if (isMine) 16.sp else 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = slip.displayName,
                            color = nameInkColor,
                            fontSize = if (isMine) 10.sp else 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCenterTieSlot(
    canTieToday: Boolean,
    label: String = if (canTieToday) "Chạm để\nbuộc quẻ" else "Vị trí\ncủa bạn",
    onClick: () -> Unit
) {
    val slotColor = GoldAccent.copy(alpha = 0.8f)
    Box(
        modifier = Modifier
            .width(96.dp)
            .height(104.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF241712).copy(alpha = 0.56f))
            .clickable(onClick = onClick)
            .graphicsLayer { }
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                color = slotColor,
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            )
        }
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "結",
                color = GoldAccent,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = NotoSansJP
            )
            Text(
                text = label,
                color = Color(0xFFFFF3DC),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                lineHeight = 12.sp
            )
        }
    }
}

@Composable
private fun RackRopeRow(
    content: @Composable RowScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        // Horizontal taut braided hemp rope (縄)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .padding(top = 3.dp)
        ) {
            val y = size.height / 2f
            drawLine(
                color = Color(0xFF5D4228),
                start = Offset(0f, y + 1.5.dp.toPx()),
                end = Offset(size.width, y + 1.5.dp.toPx()),
                strokeWidth = 5.dp.toPx()
            )
            drawLine(
                color = Color(0xFFCBB082),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 4.2.dp.toPx()
            )
            drawLine(
                color = Color(0xFFE7D3A8).copy(alpha = 0.7f),
                start = Offset(0f, y - 0.8.dp.toPx()),
                end = Offset(size.width, y - 0.8.dp.toPx()),
                strokeWidth = 1.6.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top,
            content = content
        )
    }
}

@Composable
private fun OmikujiWoodenRackView(
    rackItems: List<OmikujiRackEntryRemote>,
    totalTied: Int,
    isLoading: Boolean,
    currentUid: String,
    todayRecord: OmikujiDailyRecord?,
    allEntries: List<OmikujiProverb>,
    ambientClock: Float,
    tyingRecord: OmikujiDailyRecord?,
    tieProgress: Float,
    showSuccessBanner: Boolean,
    onRefresh: () -> Unit,
    onSelectSlip: (OmikujiRackEntryRemote) -> Unit,
    onBackToDraw: () -> Unit,
    onTieToday: (OmikujiDailyRecord) -> Unit
) {
    val mySlip = remember(rackItems, currentUid, todayRecord) {
        val todayId = todayRecord?.let { "${currentUid.ifEmpty { "guest" }}_${it.dateKey}" }
        val found = rackItems.firstOrNull { it.id == todayId }
            ?: rackItems.firstOrNull { it.uid == currentUid && currentUid.isNotEmpty() }
            ?: rackItems.firstOrNull { it.uid == "guest" }
        if (found != null) {
            found
        } else if (todayRecord != null && todayRecord.isTied) {
            // Keep user's own today tied slip centered even if pushed out of the latest 36 global slips
            val fbUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            OmikujiRackEntryRemote(
                id = todayId ?: "local_${todayRecord.dateKey}",
                uid = currentUid.ifEmpty { "guest" },
                displayName = fbUser?.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Bạn",
                avatarUrl = fbUser?.photoUrl?.toString().orEmpty(),
                photoUrl = "",
                date = todayRecord.dateKey,
                entryId = todayRecord.entry.id,
                fortune = todayRecord.entry.fortune.key,
                tiedAt = System.currentTimeMillis(),
                slipStyle = NihonlishShopState.equippedSlipStyleId,
                avatarFrameId = NihonlishShopState.equippedFrameId
            )
        } else {
            null
        }
    }
    val otherSlips = remember(rackItems, mySlip?.id) {
        rackItems.filter { it.id != mySlip?.id }
    }
    // Distribute evenly across exactly 3 fixed horizontal hemp-rope rows
    val topRow = remember(otherSlips) { otherSlips.filterIndexed { i, _ -> i % 3 == 0 } }
    val midOthers = remember(otherSlips) { otherSlips.filterIndexed { i, _ -> i % 3 == 1 } }
    val bottomRow = remember(otherSlips) { otherSlips.filterIndexed { i, _ -> i % 3 == 2 } }
    val midLeft = remember(midOthers) { midOthers.take((midOthers.size + 1) / 2) }
    val midRight = remember(midOthers) { midOthers.drop((midOthers.size + 1) / 2) }

    val isAnimatingTie = tyingRecord != null
    val showStaticCenterSlip = mySlip != null && (!isAnimatingTie || tieProgress >= 0.78f)
    val canTieToday = todayRecord != null && !todayRecord.isTied
    val scope = rememberCoroutineScope()
    val hScrollState = rememberScrollState()
    val density = LocalDensity.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Card
        NihonStyleCard(
            containerColor = InkDarkSolid.copy(alpha = 0.92f),
            borderColor = GoldAccent.copy(alpha = 0.55f),
            accentStripeColor = NihonRedLight,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "結び処 · Giá Buộc Quẻ Cộng Đồng",
                        color = GoldAccent,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = NotoSansJP
                    )
                    Text(
                        text = "$totalTied quẻ đã được buộc · Hiển thị ${rackItems.size} quẻ mới nhất",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                NihonStyleIconButton(onClick = onRefresh, size = 34.dp) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = GoldAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Làm mới giá gỗ",
                            tint = GoldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (showSuccessBanner && mySlip != null) {
            NihonStyleCard(
                containerColor = InkDarkSolid.copy(alpha = 0.94f),
                borderColor = SuccessGreen.copy(alpha = 0.72f),
                accentStripeColor = SuccessGreen,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Đã buộc quẻ của bạn vào chính giữa giá gỗ! Chúc bạn cả ngày bình an.",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Fixed 3-Row Cedar-Wood Shrine Rack with Smooth Horizontal Panning
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1F1410).copy(alpha = 0.62f))
                .border(1.5.dp, Color(0xFF8C5C34), RoundedCornerShape(12.dp))
        ) {
            val viewportWidth = maxWidth
            val halfSideCols = maxOf(1, midLeft.size, midRight.size)
            val totalCols = maxOf(3, topRow.size, bottomRow.size, halfSideCols * 2 + 1)
            val rackInnerWidth = maxOf(viewportWidth, (totalCols * 96 + 44).dp)
            val centerPx = with(density) {
                ((rackInnerWidth - viewportWidth).toPx() / 2f).roundToInt().coerceAtLeast(0)
            }
            val canPan = rackInnerWidth > viewportWidth + 4.dp
            val isAwayFromCenter = canPan && abs(hScrollState.value - centerPx) > 48

            LaunchedEffect(centerPx, isAnimatingTie) {
                if (centerPx > 0) {
                    if (isAnimatingTie) {
                        hScrollState.animateScrollTo(centerPx)
                    } else {
                        hScrollState.scrollTo(centerPx)
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(hScrollState)
                ) {
                    Column(modifier = Modifier.width(rackInnerWidth)) {
                        // Continuous vermilion & cedar shrine top roof beam
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF8E2218), Color(0xFFB33224), Color(0xFF6B1B13))
                                    )
                                )
                                .border(0.8.dp, GoldAccent.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "おみくじ結び処",
                                color = Color(0xFFFFE7B3),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = NotoSansJP
                            )
                        }

                        // Timber posts framing the 3 continuous horizontal hemp ropes
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Box(modifier = Modifier.matchParentSize()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .fillMaxHeight()
                                        .width(10.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFF4B2E1A), Color(0xFF7A4E2D), Color(0xFF3E2414))
                                            )
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxHeight()
                                        .width(10.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFF3E2414), Color(0xFF7A4E2D), Color(0xFF4B2E1A))
                                            )
                                        )
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Row 1: Top horizontal rope
                                RackRopeRow {
                                    if (topRow.isEmpty()) {
                                        Spacer(modifier = Modifier.height(78.dp))
                                    } else {
                                        topRow.forEachIndexed { idx, s ->
                                            TiedSlipNode(
                                                slip = s,
                                                isMine = false,
                                                ambientClock = ambientClock,
                                                swayPhase = idx * 1.1f,
                                                onClick = { onSelectSlip(s) }
                                            )
                                        }
                                    }
                                }

                                // Row 2: Hero Center Rope — [midLeft] [★ USER CENTER ★] [midRight]
                                RackRopeRow {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        midLeft.forEachIndexed { idx, s ->
                                            TiedSlipNode(
                                                slip = s,
                                                isMine = false,
                                                ambientClock = ambientClock,
                                                swayPhase = 2.0f + idx * 0.9f,
                                                onClick = { onSelectSlip(s) }
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        if (showStaticCenterSlip && mySlip != null) {
                                            TiedSlipNode(
                                                slip = mySlip,
                                                isMine = true,
                                                ambientClock = ambientClock,
                                                swayPhase = 0.6f,
                                                onClick = { onSelectSlip(mySlip) }
                                            )
                                        } else if (!isAnimatingTie) {
                                            if (todayRecord != null) {
                                                EmptyCenterTieSlot(
                                                    canTieToday = true,
                                                    label = "Chạm để\nbuộc quẻ",
                                                    onClick = { onTieToday(todayRecord) }
                                                )
                                            } else {
                                                EmptyCenterTieSlot(
                                                    canTieToday = false,
                                                    label = "Vị trí\ncủa bạn",
                                                    onClick = onBackToDraw
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.width(96.dp).height(114.dp))
                                        }

                                        // Animated folding -> rising -> knotting -> purification burst overlay
                                        if (isAnimatingTie && tyingRecord != null) {
                                            val riseT = (tieProgress / 0.45f).coerceIn(0f, 1f)
                                            val knotT = ((tieProgress - 0.45f) / 0.33f).coerceIn(0f, 1f)
                                            val burstAlpha = if (tieProgress in 0.45f..0.95f) {
                                                (1f - ((tieProgress - 0.45f) / 0.50f)).coerceIn(0f, 1f)
                                            } else 0f
                                            val slipAlpha = if (tieProgress >= 0.78f) {
                                                (1f - ((tieProgress - 0.78f) / 0.22f)).coerceIn(0f, 1f)
                                            } else 1f
                                            val f = tyingRecord.entry.fortune
                                            val flySkinId = NihonlishShopState.equippedSlipStyleId
                                            val hasFlySkin = flySkinId.isNotBlank()
                                            val flyVisual = resolveOmikujiSlipVisual(flySkinId, isDarkFallback = false)
                                            val sealColor = flyVisual.sealColorOverride ?: fortuneColor(f, isDark = false)
                                            val flyPaperColor = if (hasFlySkin) flyVisual.paperBg else Color(0xFFFFF8E6)
                                            val flyBorderColor = if (hasFlySkin) flyVisual.borderColor else GoldAccent
                                            val flyInkColor = if (hasFlySkin) flyVisual.paperInk else Color(0xFF4B3726)

                                            Box(
                                                modifier = Modifier.width(120.dp).height(140.dp),
                                                contentAlignment = Alignment.TopCenter
                                            ) {
                                                if (burstAlpha > 0f) {
                                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                                        val center = Offset(size.width / 2f, 24.dp.toPx())
                                                        val ringR = (14f + knotT * 58f).dp.toPx()
                                                        drawCircle(
                                                            color = GoldAccent.copy(alpha = burstAlpha * 0.9f),
                                                            radius = ringR,
                                                            center = center,
                                                            style = Stroke(width = (3.5f * burstAlpha).dp.toPx())
                                                        )
                                                        drawCircle(
                                                            color = SakuraPink.copy(alpha = burstAlpha * 0.7f),
                                                            radius = ringR * 0.65f,
                                                            center = center,
                                                            style = Stroke(width = (2.2f * burstAlpha).dp.toPx())
                                                        )
                                                        for (i in 0 until 10) {
                                                            val ang = (i * 36f) * (PI / 180.0)
                                                            val dist = (18f + knotT * 54f).dp.toPx()
                                                            val px = center.x + cos(ang).toFloat() * dist
                                                            val py = center.y + sin(ang).toFloat() * dist
                                                            drawCircle(
                                                                color = if (i % 2 == 0) GoldAccent.copy(alpha = burstAlpha)
                                                                else Color(0xFFFFB7C5).copy(alpha = burstAlpha),
                                                                radius = (4.2f - knotT * 1.5f).coerceAtLeast(1.5f).dp.toPx(),
                                                                center = Offset(px, py)
                                                            )
                                                        }
                                                    }
                                                }

                                                val yOffset = (1f - riseT) * 190f
                                                val foldScaleX = (1.18f - riseT * 0.24f) + (if (knotT > 0f) -0.06f * sin(knotT * PI).toFloat() else 0f)
                                                val pinchScaleY = 1f + (if (knotT > 0f) -0.08f * sin(knotT * PI).toFloat() else 0f)
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = flyPaperColor,
                                                    border = BorderStroke(2.2.dp, flyBorderColor),
                                                    shadowElevation = 10.dp,
                                                    modifier = Modifier
                                                        .width(94.dp)
                                                        .height(110.dp)
                                                        .graphicsLayer {
                                                            translationY = yOffset
                                                            scaleX = foldScaleX
                                                            scaleY = pinchScaleY
                                                            rotationZ = (1f - riseT) * -10f
                                                            alpha = slipAlpha
                                                        }
                                                ) {
                                                    Box(modifier = Modifier.fillMaxSize()) {
                                                        if (hasFlySkin) {
                                                            OmikujiSlipPatternOverlay(
                                                                slipStyleId = flySkinId,
                                                                modifier = Modifier.matchParentSize()
                                                            )
                                                        }
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .padding(8.dp),
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.Center
                                                        ) {
                                                            Text(
                                                                text = "御神籤",
                                                                color = sealColor.copy(alpha = 0.7f),
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFamily = NotoSansJP
                                                            )
                                                            Text(
                                                                text = f.kanji,
                                                                color = sealColor,
                                                                fontSize = 28.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                fontFamily = NotoSansJP
                                                            )
                                                            Text(
                                                                text = if (knotT > 0.25f) "Đã buộc!" else "Đang buộc...",
                                                                color = flyInkColor,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.ExtraBold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.Start),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        midRight.forEachIndexed { idx, s ->
                                            TiedSlipNode(
                                                slip = s,
                                                isMine = false,
                                                ambientClock = ambientClock,
                                                swayPhase = 3.2f + idx * 0.9f,
                                                onClick = { onSelectSlip(s) }
                                            )
                                        }
                                    }
                                }

                                // Row 3: Bottom horizontal rope
                                RackRopeRow {
                                    if (bottomRow.isEmpty()) {
                                        Spacer(modifier = Modifier.height(78.dp))
                                    } else {
                                        bottomRow.forEachIndexed { idx, s ->
                                            TiedSlipNode(
                                                slip = s,
                                                isMine = false,
                                                ambientClock = ambientClock,
                                                swayPhase = 4.2f + idx * 1.1f,
                                                onClick = { onSelectSlip(s) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Continuous wooden base beam
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF7A4E2D), Color(0xFF4B2E1A))
                                    )
                                )
                        )
                    }
                }

                // Quick re-center button when user pans away from center
                if (isAwayFromCenter) {
                    Surface(
                        onClick = { scope.launch { hScrollState.animateScrollTo(centerPx) } },
                        shape = RoundedCornerShape(999.dp),
                        color = InkDarkSolid.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, GoldAccent),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 18.dp)
                    ) {
                        Text(
                            text = "Về giữa",
                            color = GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        if (rackItems.isEmpty() && !isLoading) {
            NihonStyleCard(
                containerColor = InkDarkSolid.copy(alpha = 0.88f),
                borderColor = CardBorder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Chưa có quẻ nào được buộc gần đây.\nSau khi rút quẻ hôm nay, bạn có thể buộc lên giá gỗ để giải xui hoặc kết duyên lành cùng mọi người!",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                )
            }
        } else {
            NihonStyleCard(
                containerColor = InkDarkSolid.copy(alpha = 0.92f),
                borderColor = CardBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 12.dp)
            ) {
                Text(
                    text = "← Kéo qua lại dọc giá gỗ để xem thêm quẻ →\nChạm vào bất kỳ quẻ nào để xem người buộc và lời khuyên.",
                    color = TextPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun TiedSlipDetailDialog(
    slip: OmikujiRackEntryRemote,
    entry: OmikujiProverb?,
    isMine: Boolean,
    onVisitProfile: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val fortune = OmikujiFortune.fromKey(slip.fortune)
    val accent = fortuneColor(fortune)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        NihonStyleCard(
            large = true,
            containerColor = InkDarkSolid,
            borderColor = accent.copy(alpha = 0.7f),
            accentStripeColor = accent,
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OmikujiRackAvatar(
                        avatarUrl = slip.avatarUrl,
                        photoUrl = slip.photoUrl,
                        size = 48.dp,
                        borderColor = if (isMine) GoldAccent else accent,
                        frameId = slip.avatarFrameId
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = slip.displayName,
                                color = TextPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isMine) {
                                NihonStyleBadge(text = "Bạn", accent = GoldAccent)
                            }
                        }
                        Text(
                            text = "Đã buộc ngày ${slip.date}",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                    NihonStyleIconButton(onClick = onDismiss, size = 32.dp) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đóng",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                HorizontalDivider(color = CardBorder, thickness = 0.8.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    NihonStyleBadge(
                        text = "${fortune.kanji} · ${fortune.nameVi}",
                        accent = accent
                    )
                    if (entry != null) {
                        NihonStyleIconButton(
                            onClick = { TtsManager.speak(context, entry.jp, entry.kana, 1.0f) },
                            size = 34.dp
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Nghe",
                                tint = GoldAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                if (entry != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = entry.jp,
                            color = TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP
                        )
                        if (entry.kana.isNotBlank() && entry.kana != entry.jp) {
                            Text(
                                text = entry.kana,
                                color = accent,
                                fontSize = 12.5.sp,
                                fontFamily = NotoSansJP
                            )
                        }
                        Text(
                            text = "“${entry.vi}”",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = entry.viMeaning,
                            color = TextSecondary,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        )
                    }
                } else {
                    Text(
                        text = if (fortune.isBadLuck) {
                            "Quẻ ${fortune.nameVi} đã được gửi lại đền thần để hóa giải."
                        } else {
                            "Quẻ ${fortune.nameVi} đã được buộc lên giá gỗ để kết duyên lành."
                        },
                        color = TextPrimary,
                        fontSize = 13.5.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SuccessGreen.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, SuccessGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (fortune.isBadLuck) {
                            "Đã gửi lại điềm xui nơi đền thần — chúc mọi điều bình an luôn đồng hành!"
                        } else {
                            "Đã buộc quẻ kết duyên lành nơi đền thần — chúc niềm vui và may mắn luôn bên bạn!"
                        },
                        color = TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (!isMine && onVisitProfile != null) {
                    NihonStyleOutlinedButton(
                        onClick = onVisitProfile,
                        borderColor = GoldAccent.copy(alpha = 0.78f),
                        contentColor = GoldAccent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Thăm hồ sơ · Kết bạn",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OmikujiAdviceRow(
    label: String,
    text: String,
    accent: Color,
    inkColor: Color,
    subColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = accent.copy(alpha = 0.16f),
            modifier = Modifier.width(74.dp)
        ) {
            Text(
                text = label,
                color = accent,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
        Text(
            text = text,
            color = if (text.isNotBlank()) inkColor else subColor,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun OmikujiCollectionDialog(
    allEntries: List<OmikujiProverb>,
    collectedIds: Set<String>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedFortune by remember { mutableStateOf<OmikujiFortune?>(null) }

    val unlocked = remember(allEntries, collectedIds, selectedFortune) {
        allEntries.filter { it.id in collectedIds && (selectedFortune == null || it.fortune == selectedFortune) }
    }
    val totalInFilter = remember(allEntries, selectedFortune) {
        allEntries.count { selectedFortune == null || it.fortune == selectedFortune }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        NihonStyleCard(
            large = true,
            containerColor = InkDarkSolid,
            borderColor = GoldAccent.copy(alpha = 0.7f),
            accentStripeColor = GoldAccent,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Sổ sưu tập quẻ Omikuji",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = "Đã mở khóa ${collectedIds.size}/${allEntries.size} câu thành ngữ & thơ Nhật",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                    NihonStyleIconButton(onClick = onDismiss, size = 32.dp) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đóng",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Filter chips by fortune tier
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NihonStyleFilterChip(
                        selected = selectedFortune == null,
                        onClick = { selectedFortune = null },
                        label = "Tất cả",
                        accent = GoldAccent
                    )
                    OmikujiFortune.entries.forEach { f ->
                        NihonStyleFilterChip(
                            selected = selectedFortune == f,
                            onClick = { selectedFortune = f },
                            label = "${f.kanji} ${f.nameVi}",
                            accent = fortuneDisplayAccent(f)
                        )
                    }
                }

                if (unlocked.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Chưa có quẻ nào ở mục này.\nMỗi ngày quay lại rút thêm quẻ mới nhé!",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(unlocked, key = { it.id }) { item ->
                            val acc = fortuneDisplayAccent(item.fortune)
                            Surface(
                                shape = nihonStyleShape(false),
                                color = InkMedium,
                                border = BorderStroke(0.9.dp, acc.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        NihonStyleBadge(
                                            text = "${item.fortune.kanji} · ${item.fortune.nameVi}",
                                            accent = acc
                                        )
                                        Text(
                                            text = item.jp,
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = NotoSansJP
                                        )
                                        if (item.kana.isNotBlank()) {
                                            Text(
                                                text = item.kana,
                                                color = GoldAccent,
                                                fontSize = 11.5.sp,
                                                fontFamily = NotoSansJP
                                            )
                                        }
                                        Text(
                                            text = item.vi,
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    NihonStyleIconButton(
                                        onClick = { TtsManager.speak(context, item.jp, item.kana, 1.0f) },
                                        size = 34.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Nghe",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (unlocked.size < totalInFilter) {
                            item {
                                Text(
                                    text = "Còn ${totalInFilter - unlocked.size} câu bí ẩn đang chờ bạn mở khóa!",
                                    color = TextHint,
                                    fontSize = 11.5.sp,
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
        }
    }
}
