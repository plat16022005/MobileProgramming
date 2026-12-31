package com.group02.mobile.ui.screens.curriculum

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.R
import com.group02.mobile.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class BossAnimState {
    IDLE,
    HURT_IDLE,
    HIT,
    ATTACK_NORMAL,
    ATTACK_SPECIAL,
    SKILL_ACTIVATE,
    DIE
}

enum class BattlePhase {
    INTRO,
    SKILL_INTRO,
    QUESTION_OPEN,
    ACTION_CINEMATIC,
    COUNTER_ATTACK,
    RESULT_SHEET
}

/**
 * Full-body animated 4x2 sprite-sheet Boss stage centered on the arena.
 * Frame layout (4 columns x 2 rows):
 *  0 = Idle 1, 1 = Idle 2, 2 = Hit, 3 = Hurt Idle (<=30% HP),
 *  4 = Normal Attack, 5 = Special Attack, 6 = Skill Activate, 7 = Die.
 */
@Composable
fun BossCenterStageSprite(
    boss: ChapterBossMeta,
    animState: BossAnimState,
    animEventId: Int,
    bossHpFraction: Float,
    isRageMode: Boolean,
    auraPulse: Float,
    breathY: Float,
    shakeX: Float,
    flashAlpha: Float,
    slashProgress: Float,
    lastHitWasCrit: Boolean,
    damageFloatProgress: Float,
    lastDamagePct: Int,
    bannerText: String,
    showBanner: Boolean,
    spriteSize: Dp = 228.dp,
    onSpriteBoundsInRoot: ((center: Offset, radiusPx: Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val sheet: ImageBitmap = ImageBitmap.imageResource(id = boss.spriteSheetRes)
    var currentFrame by remember(boss.spriteSheetRes) { mutableIntStateOf(0) }
    var stageOffsetY by remember { mutableFloatStateOf(0f) }
    var stageScale by remember { mutableFloatStateOf(1f) }
    var stageAlpha by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(animState, animEventId) {
        when (animState) {
            BossAnimState.IDLE -> {
                stageOffsetY = 0f
                stageScale = 1f
                stageAlpha = 1f
                var step = 0
                while (true) {
                    currentFrame = if (step % 2 == 0) 0 else 1
                    step++
                    delay(460L)
                }
            }

            BossAnimState.HURT_IDLE -> {
                // Strictly injured expression (frame 3) — subtle weary breathing/sway, never alternate with Idle
                currentFrame = 3
                stageAlpha = 1f
                var dip = false
                while (true) {
                    stageOffsetY = if (dip) 12f else 5f
                    stageScale = if (dip) 0.945f else 0.975f
                    dip = !dip
                    delay(480L)
                }
            }

            BossAnimState.HIT -> {
                currentFrame = 2
                stageOffsetY = -8f
                stageScale = 0.96f
                stageAlpha = 1f
                delay(180L)
                stageOffsetY = 0f
                stageScale = 1f
            }

            BossAnimState.ATTACK_NORMAL -> {
                currentFrame = 1
                stageOffsetY = -12f
                stageScale = 1.03f
                stageAlpha = 1f
                delay(150L)
                currentFrame = 4
                stageOffsetY = 44f
                stageScale = 1.18f
                delay(380L)
                stageOffsetY = 10f
                stageScale = 1.04f
            }

            BossAnimState.ATTACK_SPECIAL -> {
                currentFrame = 6
                stageOffsetY = -20f
                stageScale = 1.10f
                stageAlpha = 1f
                delay(220L)
                currentFrame = 5
                stageOffsetY = 54f
                stageScale = 1.28f
                delay(480L)
                stageOffsetY = 16f
                stageScale = 1.08f
            }

            BossAnimState.SKILL_ACTIVATE -> {
                currentFrame = 6
                stageOffsetY = -16f
                stageScale = 1.12f
                stageAlpha = 1f
            }

            BossAnimState.DIE -> {
                // Once defeated (frame 7), stay permanently collapsed with zero flicker
                if (currentFrame == 7) {
                    stageOffsetY = 18f
                    stageScale = 0.95f
                    stageAlpha = 0.88f
                    return@LaunchedEffect
                }
                currentFrame = 2
                stageOffsetY = -6f
                stageScale = 0.96f
                stageAlpha = 1f
                delay(160L)
                currentFrame = 7
                stageOffsetY = 18f
                stageScale = 0.95f
                stageAlpha = 0.88f
            }
        }
    }

    val auraColor = when {
        animState == BossAnimState.ATTACK_SPECIAL -> Color(0xFFFF3D00)
        animState == BossAnimState.SKILL_ACTIVATE -> Color(0xFF4FC3F7)
        isRageMode || bossHpFraction <= 0.30f -> Color(0xFFFF3D3D)
        else -> GoldAccent
    }

    val stateTagText = when (animState) {
        BossAnimState.ATTACK_NORMAL -> "Tấn công!"
        BossAnimState.ATTACK_SPECIAL -> "TUYỆT KỸ!"
        BossAnimState.SKILL_ACTIVATE -> "Kích hoạt kỹ năng!"
        BossAnimState.DIE -> "Đã hạ gục!"
        BossAnimState.HURT_IDLE -> "Bị thương"
        else -> ""
    }

    Box(
        modifier = modifier
            .size(spriteSize)
            .onGloballyPositioned { coords ->
                val b = coords.boundsInRoot()
                onSpriteBoundsInRoot?.invoke(b.center, minOf(b.width, b.height) * 0.5f)
            },
        contentAlignment = Alignment.Center
    ) {
            // Ground platform shadow & aura glow
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(34.dp)
                    .align(Alignment.BottomCenter)
            ) {
                val ovalW = size.width
                val ovalH = size.height
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            auraColor.copy(alpha = (0.36f + auraPulse * 0.22f)),
                            Color.Transparent
                        ),
                        center = Offset(ovalW / 2f, ovalH / 2f),
                        radius = ovalW * 0.55f
                    ),
                    topLeft = Offset(0f, 0f),
                    size = Size(ovalW, ovalH)
                )
                drawOval(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = Offset(ovalW * 0.14f, ovalH * 0.22f),
                    size = Size(ovalW * 0.72f, ovalH * 0.54f)
                )
                if (animState == BossAnimState.SKILL_ACTIVATE || animState == BossAnimState.ATTACK_SPECIAL) {
                    drawOval(
                        color = auraColor.copy(alpha = 0.75f * auraPulse),
                        topLeft = Offset(ovalW * 0.04f, ovalH * 0.08f),
                        size = Size(ovalW * 0.92f, ovalH * 0.84f),
                        style = Stroke(width = 3.5f)
                    )
                }
            }

            // Full-body animated sprite cell
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        translationX = shakeX,
                        translationY = breathY * (if (animState == BossAnimState.IDLE || animState == BossAnimState.HURT_IDLE) 1.5f else 0f) + stageOffsetY,
                        scaleX = stageScale,
                        scaleY = stageScale,
                        alpha = stageAlpha
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cellW = sheet.width / 4
                    val cellH = sheet.height / 2
                    val safeFrame = currentFrame.coerceIn(0, 7)
                    val col = safeFrame % 4
                    val row = safeFrame / 4
                    drawImage(
                        image = sheet,
                        srcOffset = IntOffset(col * cellW, row * cellH),
                        srcSize = IntSize(cellW, cellH),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                    )
                }

                // Brief radial hit flash over Boss body
                if (flashAlpha > 0.02f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        (if (lastHitWasCrit) GoldAccent else Color.White)
                                            .copy(alpha = flashAlpha * 0.58f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                // Sword slash sprite overlay on HIT
                if (slashProgress > 0.01f && slashProgress < 0.99f) {
                    val slashAlpha = (1f - slashProgress * 0.82f).coerceIn(0f, 1f)
                    Image(
                        painter = painterResource(id = R.drawable.fx_slash_crit),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize(0.85f)
                            .align(Alignment.Center)
                            .graphicsLayer(
                                scaleX = 0.72f + slashProgress * 0.7f,
                                scaleY = 0.72f + slashProgress * 0.7f,
                                rotationZ = -20f + slashProgress * 28f,
                                alpha = slashAlpha
                            )
                    )
                    if (lastHitWasCrit) {
                        Image(
                            painter = painterResource(id = R.drawable.fx_slash_crit),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize(0.85f)
                                .align(Alignment.Center)
                                .graphicsLayer(
                                    scaleX = -(0.72f + slashProgress * 0.7f),
                                    scaleY = 0.72f + slashProgress * 0.7f,
                                    rotationZ = 24f - slashProgress * 24f,
                                    alpha = slashAlpha * 0.9f
                                )
                        )
                    }
                }
            }

            // Floating Damage Popup (-X%)
            if (damageFloatProgress < 0.98f && lastDamagePct > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = InkBlack.copy(alpha = 0.88f),
                    border = BorderStroke(
                        1.2.dp,
                        if (lastHitWasCrit) GoldAccent else Color.White.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .graphicsLayer(
                            translationY = 10f - damageFloatProgress * 46f,
                            alpha = (1f - damageFloatProgress).coerceIn(0f, 1f)
                        )
                ) {
                    Text(
                        text = "-$lastDamagePct% HP",
                        color = if (lastHitWasCrit) GoldAccent else TextPrimary,
                        fontSize = if (lastHitWasCrit) 16.sp else 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Small state badge floating near top-right of Boss when Hurt/Attacking/Skill
            if (stateTagText.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = InkBlack.copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, auraColor.copy(alpha = 0.78f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                ) {
                    Text(
                        text = stateTagText,
                        color = auraColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
    }
}

@Composable
fun BossSpeechBanner(
    text: String,
    auraColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = InkBlack.copy(alpha = 0.84f),
        border = BorderStroke(1.2.dp, auraColor.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Text(
            text = text,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = NotoSansJP,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}
