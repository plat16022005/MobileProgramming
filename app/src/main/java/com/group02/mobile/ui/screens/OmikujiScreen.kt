package com.group02.mobile.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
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
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SlowMotionVideo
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.group02.mobile.R
import com.group02.mobile.data.model.omikuji.OmikujiDailyRecord
import com.group02.mobile.data.model.omikuji.OmikujiFortune
import com.group02.mobile.data.model.omikuji.OmikujiProverb
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.data.repository.OmikujiRepository
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private enum class OmikujiStage {
    READY,
    SHAKING,
    STICK_FALLING,
    FORTUNE_REVEAL,
    SUMMARY
}

private fun fortuneColor(fortune: OmikujiFortune): Color = when (fortune) {
    OmikujiFortune.DAIKICHI -> Color(0xFFC62828)
    OmikujiFortune.CHUKICHI -> Color(0xFFB68210)
    OmikujiFortune.SHOKICHI -> Color(0xFF2E7D5B)
    OmikujiFortune.KICHI -> Color(0xFF2B5B84)
    OmikujiFortune.SUEKICHI -> Color(0xFF8C5E3C)
    OmikujiFortune.KYO -> Color(0xFF5A4E6E)
    OmikujiFortune.DAIKYO -> Color(0xFF3E3438)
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
    else -> "Tục ngữ · ことわざ"
}

@Composable
fun OmikujiScreen(
    onNavigateBack: () -> Unit,
    onNavigateToKanji: (String) -> Unit = {}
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

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
        allEntries = OmikujiRepository.getAllEntries(context)
        collectedIds = OmikujiRepository.getCollectedIds(context)
        val existing = OmikujiRepository.getTodayRecord(context)
        todayRecord = existing
        if (existing != null) {
            stage = OmikujiStage.SUMMARY
            unrollProgress.snapTo(1f)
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

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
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
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = paperBg,
                                border = BorderStroke(2.2.dp, stampColor),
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
                                Column(
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .border(1.dp, stampColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "御神籤",
                                        color = stampColor.copy(alpha = 0.85f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP
                                    )
                                    HorizontalDivider(
                                        color = stampColor.copy(alpha = 0.35f),
                                        thickness = 0.8.dp,
                                        modifier = Modifier.width(44.dp)
                                    )
                                    Text(
                                        text = f.kanji.toCharArray().joinToString("\n"),
                                        color = stampColor,
                                        fontSize = if (f.kanji.length == 1) 42.sp else 34.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP,
                                        lineHeight = 40.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    HorizontalDivider(
                                        color = stampColor.copy(alpha = 0.35f),
                                        thickness = 0.8.dp,
                                        modifier = Modifier.width(44.dp)
                                    )
                                    Text(
                                        text = f.nameVi,
                                        color = paperInk,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP,
                                        textAlign = TextAlign.Center
                                    )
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
                    val stampColor = fortuneColor(f)
                    val paperBg = if (NihonlishThemeState.isDarkMode) Color(0xFF26201D) else Color(0xFFFFFAF0)
                    val paperInk = if (NihonlishThemeState.isDarkMode) Color(0xFFF6EFE2) else Color(0xFF231D18)
                    val paperSub = if (NihonlishThemeState.isDarkMode) Color(0xFFCBBFA9) else Color(0xFF66584A)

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

                                // Traditional Bad-Luck Tie-to-Pine Ritual (only for KYO / DAIKYO)
                                if (f.isBadLuck) {
                                    HorizontalDivider(color = stampColor.copy(alpha = 0.25f), thickness = 1.dp)
                                    if (record.isTied) {
                                        Surface(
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
                                                    text = "Đã buộc quẻ lên giá gỗ giải xui — chúc bạn cả ngày bình an!",
                                                    color = paperInk,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    } else {
                                        NihonStyleButton(
                                            onClick = {
                                                OmikujiRepository.markTodayTied(context)?.let {
                                                    todayRecord = it
                                                }
                                                scope.launch {
                                                    OmikujiRepository.pushToCloud(context)
                                                }
                                                SoundEffectManager.playCollectSound()
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            containerColor = stampColor,
                                            contentColor = OnAccentLight,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Buộc quẻ lên giá gỗ giải xui",
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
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

                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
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
