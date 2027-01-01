package com.group02.mobile.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.group02.mobile.R
import com.group02.mobile.data.remote.StreakCelebrationBus
import com.group02.mobile.data.remote.StreakCelebrationEvent
import com.group02.mobile.ui.theme.GoldAccent
import com.group02.mobile.ui.theme.GoldLight
import com.group02.mobile.ui.theme.InkBlack
import com.group02.mobile.ui.theme.InkDark
import com.group02.mobile.ui.theme.InkMedium
import com.group02.mobile.ui.theme.NihonRed
import com.group02.mobile.ui.theme.NihonRedLight
import com.group02.mobile.ui.theme.NihonlishShopState
import com.group02.mobile.ui.theme.NotoSansJP
import com.group02.mobile.ui.theme.SakuraPink
import com.group02.mobile.ui.theme.TextPrimary
import com.group02.mobile.ui.theme.TextSecondary
import com.group02.mobile.utils.SoundEffectManager
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private val StreakAmber = Color(0xFFFF8F00)
private val StreakOrange = Color(0xFFFF6D00)
private val StreakWarmGold = Color(0xFFFFCA28)
private val ShieldCyan = Color(0xFF4FC3F7)
private val ShieldIndigo = Color(0xFF2B5B84)
private val WEEK_LABELS = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

private data class EmberParticle(
    val xFraction: Float,
    val startY: Float,
    val speed: Float,
    val radius: Float,
    val driftAmp: Float,
    val phase: Float,
    val colorKind: Int // 0 = gold, 1 = amber, 2 = sakura
)

@Composable
fun StreakCelebrationHost() {
    var pendingEvent by remember { mutableStateOf<StreakCelebrationEvent?>(null) }

    LaunchedEffect(Unit) {
        StreakCelebrationBus.events.collect { event ->
            delay(320)
            pendingEvent = event
        }
    }

    val current = pendingEvent
    if (current != null) {
        StreakCelebrationDialog(
            event = current,
            onDismiss = { pendingEvent = null }
        )
    }
}

@Composable
fun StreakCelebrationDialog(
    event: StreakCelebrationEvent,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var showNewCount by remember(event) { mutableStateOf(false) }
    var todayLit by remember(event) { mutableStateOf(false) }
    var showDetails by remember(event) { mutableStateOf(false) }
    var shieldActivated by remember(event) { mutableStateOf(false) }

    val heroScale = remember { Animatable(if (event.freezeUsed) 0.78f else 0.35f) }
    val burstProgress = remember { Animatable(0f) }
    val shieldDropY = remember { Animatable(if (event.freezeUsed) -210f else 0f) }
    val shieldScale = remember { Animatable(0.45f) }
    val shieldAlpha = remember { Animatable(0f) }
    val shieldBurst = remember { Animatable(0f) }
    val flameTremble = remember { Animatable(0f) }
    val flameDim = remember { Animatable(if (event.freezeUsed) 0.48f else 1f) }

    LaunchedEffect(event) {
        SoundEffectManager.init(context)
        if (!event.isPreview && event.freezeUsed && event.remainingStreakFreezes != null) {
            NihonlishShopState.updateStreakFreezes(context, event.remainingStreakFreezes)
        }
        if (event.freezeUsed) {
            // Phase 1: Dimmed trembling flame in danger
            repeat(6) { idx ->
                flameTremble.animateTo(
                    targetValue = if (idx % 2 == 0) 9f else -9f,
                    animationSpec = tween(durationMillis = 68, easing = FastOutSlowInEasing)
                )
            }
            flameTremble.animateTo(0f, tween(50))

            // Phase 2: Omamori Shield drops in with cyan-gold shockwave
            shieldActivated = true
            shieldAlpha.animateTo(1f, tween(180))
            SoundEffectManager.playCardFlipSound()
            shieldDropY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
            )
            shieldScale.animateTo(
                targetValue = 1.15f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
            )
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            shieldBurst.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
            shieldScale.animateTo(0.95f, tween(220))

            // Phase 3: Flame re-ignites triumphantly
            flameDim.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
            heroScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessLow)
            )
            shieldAlpha.animateTo(0.86f, tween(300))
        } else {
            heroScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = 0.52f,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
    }

    LaunchedEffect(event) {
        delay(if (event.freezeUsed) 1150 else 380)
        showNewCount = true
        SoundEffectManager.playCollectSound()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        burstProgress.animateTo(1f, animationSpec = tween(720, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(event) {
        delay(if (event.freezeUsed) 1450 else 680)
        todayLit = true
        delay(220)
        showDetails = true
    }

    val infiniteTransition = rememberInfiniteTransition(label = "streak_bg")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val particleTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particles"
    )
    val rayAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rays"
    )

    val particles = remember {
        List(28) { i ->
            EmberParticle(
                xFraction = ((i * 37) % 100) / 100f,
                startY = ((i * 53) % 100) / 100f,
                speed = 0.65f + (i % 5) * 0.22f,
                radius = 2.4f + (i % 4) * 1.4f,
                driftAmp = 14f + (i % 6) * 6f,
                phase = i * 0.7f,
                colorKind = when {
                    i % 7 == 0 -> 2
                    i % 2 == 0 -> 0
                    else -> 1
                }
            )
        }
    }

    val displayedStreak = if (showNewCount) event.newStreak else event.previousStreak
    val milestoneText = remember(event.newStreak) { resolveStreakMilestone(event.newStreak) }
    val encouragement = remember(event.newStreak) { resolveStreakEncouragement(event.newStreak) }
    val weekDays = remember(event.weekDaysActive, event.todayDayIndex) {
        if (event.weekDaysActive.size == 7) {
            event.weekDaysActive
        } else {
            List(7) { idx -> idx == event.todayDayIndex }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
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
                        colors = if (event.freezeUsed) {
                            listOf(
                                Color(0xFF0C1829),
                                Color(0xFF131B2E),
                                Color(0xFF1A0F0A)
                            )
                        } else {
                            listOf(
                                Color(0xFF1C0C08),
                                InkBlack,
                                Color(0xFF14090A)
                            )
                        }
                    )
                )
        ) {
            // Ambient glowing radial rays + rising embers / sakura sparks
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.30f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            StreakOrange.copy(alpha = 0.32f * pulse),
                            NihonRed.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.68f * pulse
                    ),
                    center = center,
                    radius = size.minDimension * 0.68f * pulse
                )

                // Rotating subtle Japanese sunburst rays
                rotate(degrees = rayAngle, pivot = center) {
                    val rayCount = 12
                    val maxLen = size.minDimension * 0.52f
                    for (i in 0 until rayCount) {
                        val angleRad = Math.toRadians((i * (360.0 / rayCount))).toFloat()
                        val end = Offset(
                            center.x + cos(angleRad) * maxLen,
                            center.y + sin(angleRad) * maxLen
                        )
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    GoldLight.copy(alpha = 0.13f),
                                    Color.Transparent
                                ),
                                start = center,
                                end = end
                            ),
                            start = center,
                            end = end,
                            strokeWidth = 10f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Ignition shockwave ring
                val bp = burstProgress.value
                if (bp > 0.01f && bp < 0.99f) {
                    val ringRadius = size.minDimension * (0.16f + 0.42f * bp)
                    drawCircle(
                        color = GoldLight.copy(alpha = (1f - bp) * 0.72f),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = (1f - bp) * 14f + 2f)
                    )
                }

                // Shield barrier shockwave ring (cyan -> gold)
                val sb = shieldBurst.value
                if (event.freezeUsed && sb > 0.01f && sb < 0.99f) {
                    val sRadius = size.minDimension * (0.12f + 0.48f * sb)
                    drawCircle(
                        color = ShieldCyan.copy(alpha = (1f - sb) * 0.85f),
                        radius = sRadius,
                        center = center,
                        style = Stroke(width = (1f - sb) * 16f + 2f)
                    )
                }

                // Rising embers & sakura petals (plus frost-cyan sparks when freeze used)
                particles.forEach { p ->
                    val yRaw = (p.startY - particleTime * p.speed) % 1f
                    val yFrac = if (yRaw < 0f) yRaw + 1f else yRaw
                    val y = yFrac * size.height
                    val x = p.xFraction * size.width +
                        sin(particleTime * 6.28318f + p.phase) * p.driftAmp
                    val alphaFade = (sin(yFrac * Math.PI.toFloat())).coerceIn(0f, 1f) * 0.78f
                    val col = when {
                        event.freezeUsed && p.colorKind == 1 -> ShieldCyan.copy(alpha = alphaFade)
                        p.colorKind == 0 -> GoldLight.copy(alpha = alphaFade)
                        p.colorKind == 1 -> StreakAmber.copy(alpha = alphaFade)
                        else -> SakuraPink.copy(alpha = alphaFade * 0.85f)
                    }
                    drawCircle(
                        color = col,
                        radius = p.radius,
                        center = Offset(x, y)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.weight(0.55f))

                // Illustrated Flame Hero Emblem
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(204.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .scale(pulse)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        StreakWarmGold.copy(alpha = 0.28f),
                                        StreakOrange.copy(alpha = 0.14f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Image(
                        painter = painterResource(id = R.drawable.streak_flame_hero),
                        contentDescription = "Ngọn lửa chuỗi học",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(182.dp)
                            .graphicsLayer {
                                val s = heroScale.value * (0.98f + 0.03f * (pulse - 0.94f) / 0.12f)
                                scaleX = s
                                scaleY = s
                                translationX = flameTremble.value
                                alpha = flameDim.value
                            }
                    )

                    if (event.freezeUsed) {
                        Surface(
                            shape = CircleShape,
                            color = ShieldIndigo.copy(alpha = 0.86f),
                            border = BorderStroke(2.5.dp, ShieldCyan),
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .size(74.dp)
                                .graphicsLayer {
                                    translationY = shieldDropY.value
                                    scaleX = shieldScale.value
                                    scaleY = shieldScale.value
                                    alpha = shieldAlpha.value
                                }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = "Bùa Bảo vệ Chuỗi",
                                    tint = GoldLight,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = "連続守",
                                    color = Color.White,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = NotoSansJP
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Rolling Streak Counter
                AnimatedContent(
                    targetState = displayedStreak,
                    transitionSpec = {
                        (slideInVertically(animationSpec = spring(dampingRatio = 0.6f)) { it / 2 } +
                            fadeIn(tween(240)) +
                            scaleIn(initialScale = 0.7f, animationSpec = spring(dampingRatio = 0.55f)))
                            .togetherWith(slideOutVertically(tween(180)) { -it / 2 })
                    },
                    label = "streak_counter"
                ) { value ->
                    Text(
                        text = "$value",
                        fontSize = 72.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldLight,
                        fontFamily = NotoSansJP,
                        lineHeight = 76.sp
                    )
                }

                Text(
                    text = "NGÀY LIÊN TIẾP",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = StreakWarmGold,
                    letterSpacing = 2.6.sp,
                    fontFamily = NotoSansJP
                )

                // Freeze Protection Banner or Milestone Pill
                if (event.freezeUsed) {
                    Spacer(modifier = Modifier.height(14.dp))
                    AnimatedVisibility(
                        visible = shieldActivated,
                        enter = fadeIn(tween(300)) + scaleIn(initialScale = 0.85f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ShieldIndigo.copy(alpha = 0.55f),
                            border = BorderStroke(1.3.dp, ShieldCyan.copy(alpha = 0.9f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = ShieldCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Bùa Bảo vệ Chuỗi đã kích hoạt!",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                            }
                        }
                    }
                    if (event.remainingStreakFreezes != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (event.isPreview) {
                                "(Bản xem thử · không trừ bùa thật)"
                            } else {
                                "Còn ${event.remainingStreakFreezes} Bùa Bảo vệ trong kho"
                            },
                            color = ShieldCyan.copy(alpha = 0.88f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = NotoSansJP
                        )
                    }
                } else if (milestoneText != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    AnimatedVisibility(
                        visible = showNewCount,
                        enter = fadeIn(tween(300)) + scaleIn(initialScale = 0.85f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = GoldAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.75f))
                        ) {
                            Text(
                                text = milestoneText,
                                color = GoldLight,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // 7-Day Week Tracker Card (T2..CN)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = InkDark.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            // Connector track between consecutive active days
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (i in 0 until 6) {
                                    val leftActive = weekDays[i] && (i != event.todayDayIndex || todayLit)
                                    val rightActive = weekDays[i + 1] && (i + 1 != event.todayDayIndex || todayLit)
                                    val linked = leftActive && rightActive
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(
                                                if (linked) {
                                                    Brush.horizontalGradient(
                                                        listOf(StreakOrange, StreakWarmGold)
                                                    )
                                                } else {
                                                    Brush.horizontalGradient(
                                                        listOf(InkMedium, InkMedium)
                                                    )
                                                }
                                            )
                                    )
                                }
                            }

                            // 7 Day circles
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                WEEK_LABELS.forEachIndexed { idx, label ->
                                    val isToday = idx == event.todayDayIndex
                                    val isProtectedYesterday = event.freezeUsed && idx == event.todayDayIndex - 1
                                    val isLit = if (isToday) todayLit else weekDays[idx]
                                    val circleScale by animateFloatAsState(
                                        targetValue = if (isToday && todayLit) 1.14f else 1f,
                                        animationSpec = spring(
                                            dampingRatio = 0.42f,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        label = "day_$idx"
                                    )

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.width(38.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .scale(circleScale)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isProtectedYesterday -> Brush.verticalGradient(
                                                            listOf(ShieldCyan, ShieldIndigo)
                                                        )
                                                        isLit -> Brush.verticalGradient(
                                                            listOf(StreakWarmGold, StreakOrange)
                                                        )
                                                        else -> Brush.verticalGradient(
                                                            listOf(InkMedium, InkMedium)
                                                        )
                                                    }
                                                )
                                                .border(
                                                    width = if (isToday || isProtectedYesterday) 2.dp else 1.dp,
                                                    color = when {
                                                        isProtectedYesterday -> Color.White.copy(alpha = 0.9f)
                                                        isToday && isLit -> Color.White.copy(alpha = 0.9f)
                                                        isLit -> GoldLight.copy(alpha = 0.7f)
                                                        isToday -> StreakAmber.copy(alpha = 0.6f)
                                                        else -> Color(0xFF3A3A3A)
                                                    },
                                                    shape = CircleShape
                                                )
                                        ) {
                                            if (isProtectedYesterday) {
                                                Icon(
                                                    imageVector = Icons.Default.Shield,
                                                    contentDescription = "Đã được bảo vệ",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            } else if (isLit) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = InkBlack,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (isToday || isLit) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isToday -> GoldLight
                                                isLit -> StreakWarmGold
                                                else -> TextSecondary
                                            },
                                            fontFamily = NotoSansJP
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (event.freezeUsed) {
                                "Bùa 連続守 đã cứu ngọn lửa hôm qua! Chuỗi học của bạn được giữ an toàn và tiếp tục bùng cháy."
                            } else {
                                encouragement
                            },
                            color = TextPrimary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center,
                            fontFamily = NotoSansJP
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Continue CTA Button
                val btnAlpha by animateFloatAsState(
                    targetValue = if (showDetails) 1f else 0f,
                    animationSpec = tween(320),
                    label = "btn_alpha"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .alpha(btnAlpha)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(StreakAmber, NihonRedLight)
                            )
                        )
                        .clickable(enabled = showDetails) {
                            SoundEffectManager.playButtonClickSound()
                            onDismiss()
                        }
                ) {
                    Text(
                        text = "Tiếp tục",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        letterSpacing = 0.6.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

private fun resolveStreakMilestone(streak: Int): String? = when (streak) {
    1 -> "Khởi đầu rực rỡ"
    3 -> "Cột mốc 3 ngày · Giữ nhịp tốt"
    7 -> "Cột mốc 7 ngày · Giữ lửa bền bỉ"
    14 -> "Cột mốc 14 ngày · Đã thành thói quen"
    30 -> "Cột mốc 30 ngày · Bậc thầy kiên trì"
    50 -> "Cột mốc 50 ngày · Đỉnh cao nỗ lực"
    100 -> "Cột mốc 100 ngày · Huyền thoại Nihonlish"
    else -> null
}

private fun resolveStreakEncouragement(streak: Int): String = when {
    streak <= 1 -> "Tuyệt vời! Bạn đã hoàn thành bài tập hôm nay và thắp sáng ngọn lửa đầu tiên."
    streak < 7 -> "Mỗi ngày hoàn thành một bài tập là thêm một bước gần hơn tới mục tiêu tiếng Nhật!"
    streak < 14 -> "Bạn đã giữ lửa cả tuần rồi! Hãy tiếp tục duy trì nhịp học ấn tượng này nhé."
    streak < 30 -> "Sự kiên trì của bạn thật đáng nể. Ngọn lửa đang cháy rực rỡ hơn bao giờ hết!"
    else -> "Ý chí bền bỉ đáng kinh ngạc! Tiếp tục bứt phá trên hành trình chinh phục tiếng Nhật nhé."
}
