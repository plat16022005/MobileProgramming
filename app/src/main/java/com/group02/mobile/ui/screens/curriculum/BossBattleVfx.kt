package com.group02.mobile.ui.screens.curriculum

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.group02.mobile.R
import com.group02.mobile.ui.components.nihonStyleAvatarShape
import com.group02.mobile.ui.components.nihonStyleChipShape
import com.group02.mobile.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private fun DrawScope.drawSpriteCentered(
    sprite: ImageBitmap,
    center: Offset,
    sizePx: Float,
    rotationDeg: Float = 0f,
    alpha: Float = 1f
) {
    val s = sizePx.roundToInt().coerceAtLeast(1)
    val left = (center.x - s * 0.5f).roundToInt()
    val top = (center.y - s * 0.5f).roundToInt()
    rotate(degrees = rotationDeg, pivot = center) {
        drawImage(
            image = sprite,
            dstOffset = IntOffset(left, top),
            dstSize = IntSize(s, s),
            alpha = alpha.coerceIn(0f, 1f)
        )
    }
}

/**
 * Ambient animated skill VFX layer drawn continuously inside the Boss Battle Arena
 * so every Boss visually expresses its passive skill from Q1 through Q20.
 */
@Composable
fun BossAmbientArenaVfx(
    boss: ChapterBossMeta,
    state: BossSkillState,
    questionIndex: Int,
    combo: Int,
    windRemainingMs: Long,
    clock: Float,
    bossCenter: Offset? = null,
    bossRadiusPx: Float = 0f,
    playerCenter: Offset? = null,
    modifier: Modifier = Modifier
) {
    // Do not show active Boss skill ambient VFX after the Boss has been defeated
    if (state.currentHp <= 0.001f) return

    val isKappaHigh = boss.skillId == BossSkillId.KAPPA_TIDE_CYCLE &&
        BossSkillEngine.isKappaHighTide(questionIndex)
    val animatedTideLevel by animateFloatAsState(
        targetValue = if (isKappaHigh) 0.50f else 0.18f,
        animationSpec = tween(durationMillis = 700),
        label = "kappaTide"
    )
    // Load only the VFX sprite matching the active Boss skill
    val ambientSprite: ImageBitmap? = when (boss.skillId) {
        BossSkillId.KITSUNE_FOXFIRE -> ImageBitmap.imageResource(id = R.drawable.fx_kitsune_foxfire)
        BossSkillId.TANUKI_LEAF_GUARD -> ImageBitmap.imageResource(id = R.drawable.fx_tanuki_leaf)
        BossSkillId.SHIBA_COMBO_BLADE -> ImageBitmap.imageResource(id = R.drawable.fx_shiba_shield)
        BossSkillId.MANEKI_LUCKY_POT -> ImageBitmap.imageResource(id = R.drawable.fx_maneki_koban)
        BossSkillId.TENGU_WIND_PRESSURE -> ImageBitmap.imageResource(id = R.drawable.fx_tengu_wind)
        BossSkillId.DARUMA_UNYIELDING -> ImageBitmap.imageResource(id = R.drawable.fx_daruma_seal)
        BossSkillId.KAPPA_TIDE_CYCLE -> ImageBitmap.imageResource(id = R.drawable.fx_kappa_wave)
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val phase = clock * (2f * PI.toFloat())
        val bossPos = bossCenter ?: Offset(w * 0.50f, h * 0.48f)
        val bossR = if (bossRadiusPx > 0f) bossRadiusPx else minOf(w, h) * 0.28f
        val playerPos = playerCenter ?: Offset(w * 0.50f, h * 0.90f)

        when (boss.skillId) {
            BossSkillId.KAPPA_TIDE_CYCLE -> {
                val baseTop = h * (1f - animatedTideLevel)
                val amp = if (isKappaHigh) 14f else 7f
                val wavePath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, baseTop)
                    val steps = 24
                    for (i in 0..steps) {
                        val x = w * i / steps
                        val y = baseTop + sin(phase + i * 0.55f) * amp
                        lineTo(x, y)
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = wavePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF4FC3F7).copy(alpha = if (isKappaHigh) 0.34f else 0.18f),
                            Color(0xFF0277BD).copy(alpha = if (isKappaHigh) 0.44f else 0.24f)
                        ),
                        startY = baseTop,
                        endY = h
                    )
                )
                // Dual foam crest lines
                val crestPath = Path().apply {
                    moveTo(0f, baseTop)
                    val steps = 24
                    for (i in 0..steps) {
                        val x = w * i / steps
                        val y = baseTop + sin(phase + i * 0.55f) * amp
                        lineTo(x, y)
                    }
                }
                val crestPath2 = Path().apply {
                    moveTo(0f, baseTop + 10f)
                    val steps = 24
                    for (i in 0..steps) {
                        val x = w * i / steps
                        val y = baseTop + 10f + sin(phase * 1.15f + 1.2f + i * 0.6f) * (amp * 0.7f)
                        lineTo(x, y)
                    }
                }
                drawPath(
                    path = crestPath,
                    color = Color(0xFFB3E5FC).copy(alpha = if (isKappaHigh) 0.72f else 0.38f),
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = crestPath2,
                    color = Color(0xFF81D4FA).copy(alpha = if (isKappaHigh) 0.42f else 0.22f),
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round)
                )
                // 12 rising bubbles
                val bubbleCount = 12
                for (i in 0 until bubbleCount) {
                    val bx = w * ((i * 23 + 9) % 92 + 4) / 100f
                    val progress = ((clock * (0.40f + (i % 3) * 0.16f) + i * 0.13f) % 1f)
                    val by = h - progress * (h * animatedTideLevel + 28f)
                    if (by in baseTop - 16f..h) {
                        drawCircle(
                            color = Color(0xFFE1F5FE).copy(alpha = (if (isKappaHigh) 0.52f else 0.32f) * (1f - progress * 0.5f)),
                            radius = 3.2f + (i % 3) * 2.0f,
                            center = Offset(bx, by)
                        )
                    }
                }
            }

            BossSkillId.KITSUNE_FOXFIRE -> {
                val stacks = state.foxFireStacks.coerceIn(0, 3)
                val orbCount = if (stacks == 0) 2 else stacks
                val rx = bossR * 1.12f + stacks * 12f
                val ry = bossR * 0.56f
                for (i in 0 until orbCount) {
                    val angle = phase + i * (2f * PI.toFloat() / orbCount)
                    val ox = bossPos.x + cos(angle) * rx
                    val oy = bossPos.y - bossR * 0.08f + sin(angle) * ry
                    val r = 18f + stacks * 4f
                    val glowColor = if (stacks >= 2) Color(0xFFFF3D00) else Color(0xFFFF9800)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF59D).copy(alpha = if (stacks == 0) 0.45f else 0.72f),
                                glowColor.copy(alpha = if (stacks == 0) 0.20f else 0.42f),
                                Color.Transparent
                            ),
                            center = Offset(ox, oy),
                            radius = r * 2.1f
                        ),
                        radius = r * 2.1f,
                        center = Offset(ox, oy)
                    )
                    ambientSprite?.let { sp ->
                        drawSpriteCentered(
                            sprite = sp,
                            center = Offset(ox, oy),
                            sizePx = (if (stacks == 0) 56f else 68f + stacks * 14f) * (0.94f + 0.08f * sin(phase * 2f + i)),
                            rotationDeg = sin(phase + i * 1.2f) * 14f,
                            alpha = if (stacks == 0) 0.78f else 0.96f
                        )
                    }
                }
            }

            BossSkillId.TANUKI_LEAF_GUARD -> {
                if (BossSkillEngine.isTanukiLeafTurn(questionIndex)) {
                    val r1 = bossR * 1.06f
                    val r2 = bossR * 1.18f
                    val spin = clock * 360f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF66BB6A).copy(alpha = 0.20f + 0.08f * sin(phase)),
                                Color.Transparent
                            ),
                            center = bossPos,
                            radius = r2
                        ),
                        radius = r2,
                        center = bossPos
                    )
                    drawArc(
                        color = Color(0xFF66BB6A).copy(alpha = 0.56f + 0.20f * sin(phase)),
                        startAngle = spin,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = Offset(bossPos.x - r1, bossPos.y - r1),
                        size = Size(r1 * 2f, r1 * 2f),
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFFA5D6A7).copy(alpha = 0.52f + 0.18f * cos(phase)),
                        startAngle = spin + 180f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = Offset(bossPos.x - r1, bossPos.y - r1),
                        size = Size(r1 * 2f, r1 * 2f),
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                    )
                    // 8 real orbiting emerald leaf sprites around Tanuki
                    for (i in 0 until 8) {
                        val a = phase + i * (2f * PI.toFloat() / 8f)
                        val orbitR = bossR * (1.06f + (i % 2) * 0.16f)
                        val lx = bossPos.x + cos(a) * orbitR
                        val ly = bossPos.y + sin(a) * (orbitR * 0.78f)
                        ambientSprite?.let { leafSp ->
                            drawSpriteCentered(
                                sprite = leafSp,
                                center = Offset(lx, ly),
                                sizePx = if (i % 2 == 0) 64f else 52f,
                                rotationDeg = (a * 57.2958f) + 55f + sin(phase * 2f + i) * 18f,
                                alpha = 0.94f
                            )
                        }
                    }
                }
            }

            BossSkillId.TENGU_WIND_PRESSURE -> {
                if (windRemainingMs > 0L) {
                    val bandTop = bossPos.y - bossR * 1.3f
                    val bandHeight = bossR * 2.4f
                    for (i in 0 until 6) {
                        val progress = (clock * (0.95f + (i % 3) * 0.25f) + i * 0.17f) % 1f
                        val startX = w * 1.15f - progress * w * 1.45f
                        val startY = bandTop + (i / 5f) * bandHeight
                        val streakLen = 78f + (i % 2) * 44f
                        drawLine(
                            color = Color(0xFF81D4FA).copy(alpha = 0.34f * (1f - progress * 0.35f)),
                            start = Offset(startX, startY),
                            end = Offset(startX + streakLen, startY - 14f),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                    }
                    // 2 sweeping Tengu wind gust sprites orbiting Boss
                    ambientSprite?.let { windSp ->
                        val breezeR = bossR * 1.08f
                        for (i in 0 until 2) {
                            val a = phase * 1.25f + i * PI.toFloat()
                            drawSpriteCentered(
                                sprite = windSp,
                                center = Offset(bossPos.x + cos(a) * breezeR, bossPos.y + sin(a) * (breezeR * 0.65f)),
                                sizePx = 112f,
                                rotationDeg = (a * 57.2958f) + 90f,
                                alpha = 0.62f
                            )
                        }
                    }
                }
            }

            BossSkillId.DARUMA_UNYIELDING -> {
                when (state.darumaPhase) {
                    2 -> {
                        val layers = state.darumaShieldStacks.coerceIn(1, 3)
                        val spin = clock * 360f
                        for (i in 0 until layers) {
                            val r = bossR * (1.06f + i * 0.15f)
                            ambientSprite?.let { sealSp ->
                                drawSpriteCentered(
                                    sprite = sealSp,
                                    center = bossPos,
                                    sizePx = r * 2.24f,
                                    rotationDeg = if (i % 2 == 0) spin * 0.35f else -spin * 0.25f,
                                    alpha = 0.56f + 0.18f * sin(phase + i)
                                )
                            }
                        }
                    }

                    3 -> {
                        val r = bossR * 1.05f
                        for (i in 0 until 8) {
                            val angle = phase * 0.8f + i * (2f * PI.toFloat() / 8f)
                            val flicker = 0.72f + 0.28f * sin(phase * 3f + i * 1.7f)
                            val sx = bossPos.x + cos(angle) * r
                            val sy = bossPos.y + sin(angle) * r
                            drawLine(
                                color = (if (i % 2 == 0) Color(0xFFFF5252) else Color(0xFFFFAB40)).copy(alpha = 0.72f * flicker),
                                start = Offset(sx, sy),
                                end = Offset(sx + cos(angle) * (16f * flicker), sy + sin(angle) * (16f * flicker)),
                                strokeWidth = 3f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    else -> Unit
                }
            }

            BossSkillId.MANEKI_LUCKY_POT -> {
                val auraR = bossR * (1.05f + state.manekiCoins * 0.12f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GoldAccent.copy(alpha = (0.14f + state.manekiCoins * 0.06f) * (0.85f + 0.15f * sin(phase))),
                            Color.Transparent
                        ),
                        center = bossPos,
                        radius = auraR
                    ),
                    radius = auraR,
                    center = bossPos
                )
                val glintCount = 4 + state.manekiCoins * 2
                for (i in 0 until glintCount) {
                    val progress = (clock * (0.4f + (i % 3) * 0.12f) + i * 0.17f) % 1f
                    val gx = w * ((i * 29 + 7) % 90 + 5) / 100f
                    val gy = h - progress * h * 0.85f
                    if (i % 2 == 0 && ambientSprite != null) {
                        drawSpriteCentered(
                            sprite = ambientSprite,
                            center = Offset(gx, gy),
                            sizePx = 42f + (i % 3) * 6f,
                            rotationDeg = sin(phase + i) * 28f,
                            alpha = 0.62f * (1f - progress)
                        )
                    } else {
                        drawCircle(
                            color = GoldAccent.copy(alpha = 0.50f * (1f - progress)),
                            radius = 4f + (i % 2) * 2.0f,
                            center = Offset(gx, gy)
                        )
                    }
                }
            }

            BossSkillId.SHIBA_COMBO_BLADE -> {
                if (combo >= 2) {
                    val alpha = if (combo >= 4) 0.48f else 0.28f
                    val lineColor = if (combo >= 4) GoldAccent else Color(0xFFFFD54F)
                    for (i in 0 until 3) {
                        val p = (clock * 1.15f + i * 0.33f) % 1f
                        val x = bossPos.x - bossR * 1.25f + p * bossR * 2.2f
                        val y = bossPos.y - bossR * 0.85f + i * (bossR * 0.72f)
                        drawLine(
                            color = lineColor.copy(alpha = alpha * (1f - p * 0.7f)),
                            start = Offset(x, y + 36f),
                            end = Offset(x + 76f, y - 34f),
                            strokeWidth = 3.2f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                if (state.playerShield > 0) {
                    val glowW = w * 0.88f
                    val topY = playerPos.y - 54f
                    drawArc(
                        color = Color(0xFF4FC3F7).copy(alpha = 0.42f + 0.18f * sin(phase)),
                        startAngle = 195f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(playerPos.x - glowW * 0.5f, topY),
                        size = Size(glowW, 44f),
                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                    )
                    ambientSprite?.let { shSp ->
                        drawSpriteCentered(
                            sprite = shSp,
                            center = Offset(playerPos.x, topY + 6f),
                            sizePx = 56f + 6f * sin(phase * 2f),
                            alpha = 0.72f
                        )
                    }
                }
            }
        }
    }
}

/**
 * High-impact transient VFX burst anchored to the real center-stage Boss and
 * bottom-pinned Player HUD coordinates.
 */
@Composable
fun BossBurstVfxOverlay(
    vfxType: BattleVfxType,
    progress: Float,
    bossCenter: Offset? = null,
    bossRadiusPx: Float = 0f,
    playerCenter: Offset? = null,
    modifier: Modifier = Modifier
) {
    if (vfxType == BattleVfxType.NONE || progress >= 0.99f) return

    // Load only the VFX sprite matching the active burst type
    val burstSprite: ImageBitmap? = when (vfxType) {
        BattleVfxType.FOXFIRE_BURST, BattleVfxType.FOXFIRE_EXTINGUISH ->
            ImageBitmap.imageResource(id = R.drawable.fx_kitsune_foxfire)
        BattleVfxType.LEAF_GUARD_BLOCK, BattleVfxType.LEAF_PIERCE, BattleVfxType.LEAF_TRAP_HIT ->
            ImageBitmap.imageResource(id = R.drawable.fx_tanuki_leaf)
        BattleVfxType.SHIBA_SHIELD_GAIN, BattleVfxType.SHIBA_SHIELD_BLOCK ->
            ImageBitmap.imageResource(id = R.drawable.fx_shiba_shield)
        BattleVfxType.MANEKI_GOLD_RAIN, BattleVfxType.MANEKI_COIN_BACKFIRE ->
            ImageBitmap.imageResource(id = R.drawable.fx_maneki_koban)
        BattleVfxType.TENGU_WIND_SLASH, BattleVfxType.TENGU_GALE_HIT ->
            ImageBitmap.imageResource(id = R.drawable.fx_tengu_wind)
        BattleVfxType.DARUMA_SHIELD_RAISE, BattleVfxType.DARUMA_SHIELD_CRACK, BattleVfxType.DARUMA_SHIELD_SHATTER ->
            ImageBitmap.imageResource(id = R.drawable.fx_daruma_seal)
        BattleVfxType.KAPPA_WHIRLPOOL_HIT, BattleVfxType.KAPPA_TIDE_HEAL_PLAYER ->
            ImageBitmap.imageResource(id = R.drawable.fx_kappa_wave)
        else -> null
    }
    val counterGuardSprite: ImageBitmap? = if (
        vfxType == BattleVfxType.COUNTER_GUARD_HALF || vfxType == BattleVfxType.COUNTER_PERFECT_STRIKE
    ) {
        ImageBitmap.imageResource(id = R.drawable.fx_counter_guard)
    } else null
    val counterSlashSprite: ImageBitmap? = if (vfxType == BattleVfxType.COUNTER_PERFECT_STRIKE) {
        ImageBitmap.imageResource(id = R.drawable.fx_counter_slash)
    } else null

    Canvas(modifier = modifier) {
        val p = progress.coerceIn(0f, 1f)
        val fade = (1f - p).coerceIn(0f, 1f)
        val w = size.width
        val h = size.height
        val bossPos = bossCenter ?: Offset(w * 0.50f, h * 0.48f)
        val bossR = if (bossRadiusPx > 0f) bossRadiusPx else minOf(w, h) * 0.28f
        val playerPos = playerCenter ?: Offset(w * 0.50f, h * 0.90f)

        when (vfxType) {
            BattleVfxType.FOXFIRE_BURST -> {
                if (p <= 0.45f) {
                    val t = (p / 0.45f).coerceIn(0f, 1f)
                    for (i in 0 until 3) {
                        val curve = sin(t * PI.toFloat()) * (i - 1) * 90f
                        val ox = bossPos.x + (playerPos.x - bossPos.x) * t + curve
                        val oy = bossPos.y + (playerPos.y - bossPos.y) * t
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFF59D).copy(alpha = 0.7f), Color(0xFFFF5722).copy(alpha = 0.4f), Color.Transparent),
                                center = Offset(ox, oy),
                                radius = 48f
                            ),
                            radius = 48f,
                            center = Offset(ox, oy)
                        )
                        burstSprite?.let { sp ->
                            drawSpriteCentered(
                                sprite = sp,
                                center = Offset(ox, oy),
                                sizePx = 92f,
                                rotationDeg = (i - 1) * 18f,
                                alpha = 0.98f
                            )
                        }
                    }
                } else {
                    val bt = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
                    val bf = (1f - bt).coerceIn(0f, 1f)
                    drawCircle(
                        color = Color(0xFFFF3D00).copy(alpha = bf * 0.36f),
                        radius = 32f + bt * w * 0.48f,
                        center = playerPos
                    )
                    drawCircle(
                        color = Color(0xFFFF9800).copy(alpha = bf * 0.92f),
                        radius = 28f + bt * w * 0.42f,
                        center = playerPos,
                        style = Stroke(width = 10f * bf)
                    )
                    for (i in 0 until 8) {
                        val a = i * (2f * PI.toFloat() / 8f)
                        val dist = 24f + bt * w * 0.40f
                        val fx = playerPos.x + cos(a) * dist
                        val fy = playerPos.y + sin(a) * dist * 0.45f
                        burstSprite?.let { sp ->
                            drawSpriteCentered(sp, Offset(fx, fy), 56f * (0.6f + 0.5f * bf), rotationDeg = a * 57f, alpha = bf)
                        }
                    }
                }
            }

            BattleVfxType.FOXFIRE_EXTINGUISH -> {
                val r = bossR * (0.45f + p * 1.10f)
                drawCircle(
                    color = Color(0xFF4FC3F7).copy(alpha = fade * 0.80f),
                    radius = r,
                    center = bossPos,
                    style = Stroke(width = 7f * fade)
                )
                for (i in 0 until 10) {
                    val a = i * (2f * PI.toFloat() / 10f) + p * 1.4f
                    val d = bossR * (0.25f + p * 1.05f)
                    drawCircle(
                        color = Color(0xFFB3E5FC).copy(alpha = fade),
                        radius = 7f * fade + 1.5f,
                        center = Offset(bossPos.x + cos(a) * d, bossPos.y + sin(a) * d)
                    )
                }
            }

            BattleVfxType.LEAF_GUARD_BLOCK -> {
                val r = bossR * 1.08f
                drawArc(
                    color = Color(0xFF66BB6A).copy(alpha = fade * 0.90f),
                    startAngle = -50f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(bossPos.x - r, bossPos.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 9f * fade, cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color(0xFFA5D6A7).copy(alpha = fade * 0.86f),
                    startAngle = 130f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(bossPos.x - r, bossPos.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 9f * fade, cap = StrokeCap.Round)
                )
                burstSprite?.let { leafSp ->
                    for (i in 0 until 6) {
                        val a = i * (2f * PI.toFloat() / 6f) + p * 0.8f
                        val lx = bossPos.x + cos(a) * (bossR * (0.95f + p * 0.25f))
                        val ly = bossPos.y + sin(a) * (bossR * (0.85f + p * 0.20f))
                        drawSpriteCentered(leafSp, Offset(lx, ly), 74f, rotationDeg = a * 57.2958f + 40f, alpha = fade)
                    }
                }
            }

            BattleVfxType.LEAF_PIERCE -> {
                val span = bossR * 1.15f
                drawLine(
                    color = Color(0xFFB9F6CA).copy(alpha = fade),
                    start = Offset(bossPos.x - span, bossPos.y - span),
                    end = Offset(bossPos.x + span, bossPos.y + span),
                    strokeWidth = 10f * fade,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = fade * 0.95f),
                    start = Offset(bossPos.x - span * 0.85f, bossPos.y - span * 0.85f),
                    end = Offset(bossPos.x + span * 0.85f, bossPos.y + span * 0.85f),
                    strokeWidth = 4f * fade,
                    cap = StrokeCap.Round
                )
                burstSprite?.let { leafSp ->
                    for (i in 0 until 14) {
                        val a = i * (2f * PI.toFloat() / 14f)
                        val d = bossR * 0.25f + p * bossR * 1.45f
                        val lx = bossPos.x + cos(a) * d
                        val ly = bossPos.y + sin(a) * d
                        drawSpriteCentered(
                            sprite = leafSp,
                            center = Offset(lx, ly),
                            sizePx = if (i % 2 == 0) 68f else 54f,
                            rotationDeg = p * 300f + i * 36f,
                            alpha = fade
                        )
                    }
                }
            }

            BattleVfxType.LEAF_TRAP_HIT -> {
                drawCircle(
                    color = Color(0xFF43A047).copy(alpha = fade * 0.42f),
                    radius = 30f + p * w * 0.42f,
                    center = playerPos
                )
                burstSprite?.let { leafSp ->
                    for (i in 0 until 12) {
                        val a = i * (2f * PI.toFloat() / 12f) + p * 1.6f
                        val d = 24f + p * w * 0.36f
                        val lx = playerPos.x + cos(a) * d
                        val ly = playerPos.y + sin(a) * d * 0.45f
                        drawSpriteCentered(
                            sprite = leafSp,
                            center = Offset(lx, ly),
                            sizePx = 64f,
                            rotationDeg = p * 260f + i * 30f,
                            alpha = fade
                        )
                    }
                }
            }

            BattleVfxType.SHIBA_SHIELD_GAIN -> {
                val rx = w * (0.28f + p * 0.24f)
                val ry = 36f + p * 34f
                drawOval(
                    color = Color(0xFF4FC3F7).copy(alpha = fade * 0.28f),
                    topLeft = Offset(playerPos.x - rx, playerPos.y - ry),
                    size = Size(rx * 2f, ry * 2f)
                )
                drawOval(
                    color = Color(0xFF81D4FA).copy(alpha = fade * 0.92f),
                    topLeft = Offset(playerPos.x - rx, playerPos.y - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 7f * fade)
                )
                burstSprite?.let { shSp ->
                    drawSpriteCentered(
                        sprite = shSp,
                        center = Offset(playerPos.x, playerPos.y - 26f - p * 18f),
                        sizePx = 96f + p * 44f,
                        alpha = fade * 0.95f
                    )
                }
            }

            BattleVfxType.SHIBA_SHIELD_BLOCK -> {
                val rx = w * (0.24f + p * 0.20f)
                val ry = 34f + p * 28f
                drawOval(
                    color = Color(0xFF29B6F6).copy(alpha = fade * 0.88f),
                    topLeft = Offset(playerPos.x - rx, playerPos.y - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 8f * fade)
                )
                burstSprite?.let { shSp ->
                    drawSpriteCentered(
                        sprite = shSp,
                        center = Offset(playerPos.x, playerPos.y - 22f),
                        sizePx = 104f + p * 36f,
                        alpha = fade
                    )
                }
                for (i in 0 until 10) {
                    val a = i * (2f * PI.toFloat() / 10f)
                    val sx = playerPos.x + cos(a) * (rx * 0.85f + p * 44f)
                    val sy = playerPos.y + sin(a) * (ry * 0.85f + p * 26f)
                    drawRect(
                        color = Color(0xFFB3E5FC).copy(alpha = fade),
                        topLeft = Offset(sx - 5f, sy - 5f),
                        size = Size(10f, 10f)
                    )
                }
            }

            BattleVfxType.SHIBA_COUNTER_SLASH -> {
                val start = Offset(bossPos.x + bossR * 0.6f, bossPos.y - bossR * 0.4f)
                val end = Offset(playerPos.x - w * 0.28f, playerPos.y + 18f)
                val curEnd = Offset(
                    start.x + (end.x - start.x) * (p * 1.4f).coerceIn(0f, 1f),
                    start.y + (end.y - start.y) * (p * 1.4f).coerceIn(0f, 1f)
                )
                drawLine(
                    color = Color(0xFFFF1744).copy(alpha = fade),
                    start = start,
                    end = curEnd,
                    strokeWidth = 14f * fade,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = fade * 0.95f),
                    start = start,
                    end = curEnd,
                    strokeWidth = 5f * fade,
                    cap = StrokeCap.Round
                )
            }

            BattleVfxType.MANEKI_GOLD_RAIN -> {
                drawRect(
                    color = GoldAccent.copy(alpha = fade * 0.18f),
                    size = size
                )
                val maxY = playerPos.y + 16f
                burstSprite?.let { coinSp ->
                    for (i in 0 until 16) {
                        val cx = w * ((i * 19 + 8) % 92 + 4) / 100f
                        val cy = -24f + p * (maxY + 36f) * (0.72f + (i % 4) * 0.14f)
                        drawSpriteCentered(
                            sprite = coinSp,
                            center = Offset(cx, cy),
                            sizePx = if (i % 2 == 0) 64f else 52f,
                            rotationDeg = p * 220f + i * 35f,
                            alpha = fade
                        )
                    }
                }
            }

            BattleVfxType.MANEKI_COIN_BACKFIRE -> {
                drawCircle(
                    color = Color(0xFFFF8F00).copy(alpha = fade * 0.88f),
                    radius = 28f + p * w * 0.40f,
                    center = playerPos,
                    style = Stroke(width = 8f * fade)
                )
                burstSprite?.let { coinSp ->
                    for (i in 0 until 10) {
                        val a = i * (2f * PI.toFloat() / 10f)
                        val d = 24f + p * w * 0.34f
                        val cx = playerPos.x + cos(a) * d
                        val cy = playerPos.y - 12f - sin(p * PI.toFloat()) * 46f + sin(a) * d * 0.35f
                        drawSpriteCentered(coinSp, Offset(cx, cy), 56f, rotationDeg = p * 320f + i * 40f, alpha = fade)
                    }
                }
            }

            BattleVfxType.TENGU_WIND_SLASH -> {
                burstSprite?.let { windSp ->
                    for (i in 0 until 3) {
                        drawSpriteCentered(
                            sprite = windSp,
                            center = Offset(bossPos.x + (i - 1) * 44f, bossPos.y + (i - 1) * 28f),
                            sizePx = bossR * (1.4f + p * 0.45f),
                            rotationDeg = -24f + i * 32f + p * 45f,
                            alpha = fade
                        )
                    }
                }
            }

            BattleVfxType.TENGU_GALE_HIT -> {
                for (i in 0 until 4) {
                    val spread = (i - 1.5f) * 58f
                    val sx = bossPos.x + spread + 40f
                    val sy = bossPos.y - bossR * 0.3f
                    val ex = playerPos.x + spread * 1.2f - 40f
                    val ey = playerPos.y + 18f
                    val t = (p * 1.15f).coerceIn(0f, 1f)
                    val cx = sx + (ex - sx) * t
                    val cy = sy + (ey - sy) * t
                    burstSprite?.let { windSp ->
                        drawSpriteCentered(windSp, Offset(cx, cy), 124f, rotationDeg = 135f + i * 10f, alpha = fade)
                    }
                }
            }

            BattleVfxType.DARUMA_SHIELD_RAISE -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFD54F).copy(alpha = fade * 0.45f), Color.Transparent),
                        center = bossPos,
                        radius = bossR * 1.5f
                    ),
                    radius = bossR * 1.5f,
                    center = bossPos
                )
                burstSprite?.let { sealSp ->
                    drawSpriteCentered(
                        sprite = sealSp,
                        center = bossPos,
                        sizePx = bossR * (3.1f - p * 0.85f),
                        rotationDeg = p * 90f,
                        alpha = fade * 0.96f
                    )
                }
            }

            BattleVfxType.DARUMA_SHIELD_CRACK -> {
                burstSprite?.let { sealSp ->
                    drawSpriteCentered(
                        sprite = sealSp,
                        center = bossPos,
                        sizePx = bossR * 2.4f,
                        rotationDeg = 15f,
                        alpha = fade * 0.72f
                    )
                }
                val r = bossR * 0.85f
                val crack1 = Path().apply {
                    moveTo(bossPos.x - r * 0.65f, bossPos.y - r * 0.72f)
                    lineTo(bossPos.x - r * 0.12f, bossPos.y - r * 0.08f)
                    lineTo(bossPos.x + r * 0.42f, bossPos.y - r * 0.30f)
                    lineTo(bossPos.x + r * 0.22f, bossPos.y + r * 0.78f)
                }
                val crack2 = Path().apply {
                    moveTo(bossPos.x - r * 0.12f, bossPos.y - r * 0.08f)
                    lineTo(bossPos.x - r * 0.58f, bossPos.y + r * 0.52f)
                }
                drawPath(path = crack1, color = Color(0xFFFFE082).copy(alpha = fade), style = Stroke(width = 6.5f * fade, cap = StrokeCap.Round))
                drawPath(path = crack2, color = Color(0xFFFFB74D).copy(alpha = fade), style = Stroke(width = 4.5f * fade, cap = StrokeCap.Round))
                for (i in 0 until 8) {
                    val a = i * (2f * PI.toFloat() / 8f)
                    val d = bossR * (0.2f + p * 0.95f)
                    val sx = bossPos.x + cos(a) * d
                    val sy = bossPos.y + sin(a) * d
                    drawRect(
                        color = Color(0xFFFFE082).copy(alpha = fade),
                        topLeft = Offset(sx - 5f, sy - 5f),
                        size = Size(10f, 10f)
                    )
                }
            }

            BattleVfxType.DARUMA_SHIELD_SHATTER -> {
                val ringR = bossR * 0.5f + p * (w * 0.65f - bossR * 0.5f)
                drawCircle(
                    color = Color(0xFFFFD54F).copy(alpha = fade * 0.90f),
                    radius = ringR,
                    center = bossPos,
                    style = Stroke(width = 10f * fade)
                )
                for (i in 0 until 18) {
                    val a = i * (2f * PI.toFloat() / 18f)
                    val d = bossR * 0.35f + p * w * 0.52f
                    val sx = bossPos.x + cos(a) * d
                    val sy = bossPos.y + sin(a) * d * 0.85f
                    rotate(degrees = p * 240f + i * 24f, pivot = Offset(sx, sy)) {
                        drawRect(
                            color = (if (i % 2 == 0) Color(0xFFFFE082) else Color(0xFFFF9800)).copy(alpha = fade),
                            topLeft = Offset(sx - 7f, sy - 7f),
                            size = Size(14f, 14f)
                        )
                    }
                }
            }

            BattleVfxType.DARUMA_SHOCKWAVE_HIT -> {
                val slamPos = Offset(
                    bossPos.x + (playerPos.x - bossPos.x) * (p * 2.2f).coerceIn(0f, 1f),
                    bossPos.y + (playerPos.y - bossPos.y) * (p * 2.2f).coerceIn(0f, 1f)
                )
                if (p < 0.45f) {
                    drawCircle(
                        color = Color(0xFFFF7043).copy(alpha = 0.85f),
                        radius = 36f + p * 40f,
                        center = slamPos,
                        style = Stroke(width = 8f)
                    )
                } else {
                    val bt = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
                    val bf = (1f - bt).coerceIn(0f, 1f)
                    drawCircle(
                        color = Color(0xFFFF7043).copy(alpha = bf * 0.94f),
                        radius = 28f + bt * w * 0.46f,
                        center = playerPos,
                        style = Stroke(width = 11f * bf)
                    )
                }
            }

            BattleVfxType.KAPPA_TIDE_HEAL_PLAYER -> {
                burstSprite?.let { waveSp ->
                    drawSpriteCentered(
                        sprite = waveSp,
                        center = Offset(playerPos.x, playerPos.y - 26f - p * 32f),
                        sizePx = 152f + p * 36f,
                        rotationDeg = -10f + p * 18f,
                        alpha = fade * 0.55f
                    )
                }
                for (i in 0 until 14) {
                    val hx = playerPos.x + ((i - 6.5f) * 24f)
                    val hy = playerPos.y + 12f - p * 125f - (i % 3) * 16f
                    drawCircle(
                        color = (if (i % 2 == 0) SuccessGreen else Color(0xFF81D4FA)).copy(alpha = fade),
                        radius = 7f * fade + 2f,
                        center = Offset(hx, hy)
                    )
                }
            }

            BattleVfxType.KAPPA_WHIRLPOOL_HIT -> {
                for (ring in 0 until 3) {
                    val rx = 64f + ring * 38f
                    val ry = 28f + ring * 14f
                    drawArc(
                        color = Color(0xFF29B6F6).copy(alpha = fade * 0.90f),
                        startAngle = p * 420f + ring * 120f,
                        sweepAngle = 215f,
                        useCenter = false,
                        topLeft = Offset(playerPos.x - rx, playerPos.y - ry),
                        size = Size(rx * 2f, ry * 2f),
                        style = Stroke(width = 6f * fade, cap = StrokeCap.Round)
                    )
                }
                burstSprite?.let { waveSp ->
                    for (i in 0 until 3) {
                        val a = p * 5.2f + i * (2f * PI.toFloat() / 3f)
                        val wx = playerPos.x + cos(a) * 110f
                        val wy = playerPos.y - 12f + sin(a) * 32f
                        drawSpriteCentered(waveSp, Offset(wx, wy), 108f, rotationDeg = a * 57.2958f, alpha = fade)
                    }
                }
            }

            BattleVfxType.COUNTER_GUARD_HALF -> {
                val guardPos = Offset(playerPos.x, playerPos.y - 76f)
                if (p <= 0.42f) {
                    val t = (p / 0.42f).coerceIn(0f, 1f)
                    // Incoming crimson-gold Boss special energy bolt
                    val boltPos = Offset(
                        bossPos.x + (guardPos.x - bossPos.x) * t,
                        bossPos.y + (guardPos.y - bossPos.y) * t
                    )
                    drawLine(
                        color = Color(0xFFFF5252).copy(alpha = 0.72f),
                        start = Offset(
                            bossPos.x + (guardPos.x - bossPos.x) * (t - 0.25f).coerceAtLeast(0f),
                            bossPos.y + (guardPos.y - bossPos.y) * (t - 0.25f).coerceAtLeast(0f)
                        ),
                        end = boltPos,
                        strokeWidth = 10f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color(0xFFFFD54F).copy(alpha = 0.90f),
                        radius = 18f,
                        center = boltPos
                    )
                    // Snapping open Kekkai Guard Shield
                    val shieldPop = (t * 1.4f).coerceIn(0f, 1f)
                    drawCircle(
                        color = Color(0xFF4CC38A).copy(alpha = 0.30f * shieldPop),
                        radius = 96f * shieldPop,
                        center = guardPos
                    )
                    counterGuardSprite?.let { sp ->
                        drawSpriteCentered(
                            sprite = sp,
                            center = guardPos,
                            sizePx = 210f * (0.55f + 0.45f * shieldPop),
                            rotationDeg = t * 40f,
                            alpha = (0.35f + 0.65f * shieldPop).coerceIn(0f, 1f)
                        )
                    }
                } else {
                    val bt = ((p - 0.42f) / 0.58f).coerceIn(0f, 1f)
                    val bf = (1f - bt).coerceIn(0f, 1f)
                    // Absorbed ripple & sideways deflected sparks
                    drawCircle(
                        color = Color(0xFFFFB74D).copy(alpha = bf * 0.90f),
                        radius = 52f + bt * 150f,
                        center = guardPos,
                        style = Stroke(width = 8f * bf)
                    )
                    drawCircle(
                        color = Color(0xFF4CC38A).copy(alpha = bf * 0.72f),
                        radius = 36f + bt * 115f,
                        center = guardPos,
                        style = Stroke(width = 5f * bf)
                    )
                    counterGuardSprite?.let { sp ->
                        drawSpriteCentered(
                            sprite = sp,
                            center = guardPos,
                            sizePx = 214f + bt * 38f,
                            rotationDeg = 40f + bt * 50f,
                            alpha = bf
                        )
                    }
                    for (i in 0 until 10) {
                        val side = if (i % 2 == 0) 1f else -1f
                        val spread = (i / 2) * 0.24f - 0.42f
                        val a = (if (side > 0f) 0f else PI.toFloat()) + spread
                        val d = 48f + bt * 165f
                        drawCircle(
                            color = (if (i % 3 == 0) Color(0xFF4FC3F7) else Color(0xFFFFD54F)).copy(alpha = bf),
                            radius = 6f * bf + 2f,
                            center = Offset(guardPos.x + cos(a) * d, guardPos.y + sin(a) * d * 0.75f)
                        )
                    }
                }
            }

            BattleVfxType.COUNTER_PERFECT_STRIKE -> {
                val guardPos = Offset(playerPos.x, playerPos.y - 76f)
                // Beat 1: Luminous Parry Shield shatters Boss attack at player
                if (p <= 0.42f) {
                    val bt = (p / 0.42f).coerceIn(0f, 1f)
                    val bf = (1f - bt * 0.55f).coerceIn(0f, 1f)
                    if (bt <= 0.45f) {
                        val it = (bt / 0.45f).coerceIn(0f, 1f)
                        drawLine(
                            color = Color(0xFFFF3D00).copy(alpha = 0.80f * (1f - it * 0.5f)),
                            start = bossPos,
                            end = Offset(
                                bossPos.x + (guardPos.x - bossPos.x) * it,
                                bossPos.y + (guardPos.y - bossPos.y) * it
                            ),
                            strokeWidth = 10f,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(
                        color = Color(0xFF4CC38A).copy(alpha = 0.34f * bf),
                        radius = 48f + bt * 120f,
                        center = guardPos
                    )
                    drawCircle(
                        color = Color(0xFFFFE082).copy(alpha = bf),
                        radius = 40f + bt * 145f,
                        center = guardPos,
                        style = Stroke(width = 9f * bf)
                    )
                    counterGuardSprite?.let { sp ->
                        drawSpriteCentered(
                            sprite = sp,
                            center = guardPos,
                            sizePx = 155f + bt * 85f,
                            rotationDeg = bt * 65f,
                            alpha = (if (bt < 0.75f) 1f else (1f - bt) * 4f).coerceIn(0f, 1f)
                        )
                    }
                    for (i in 0 until 10) {
                        val a = i * (2f * PI.toFloat() / 10f)
                        val d = 42f + bt * 150f
                        drawCircle(
                            color = (if (i % 2 == 0) Color(0xFFFFF59D) else Color(0xFF4CC38A)).copy(alpha = bf),
                            radius = 6f * bf + 2f,
                            center = Offset(guardPos.x + cos(a) * d, guardPos.y + sin(a) * d * 0.72f)
                        )
                    }
                }

                // Beat 2: Blazing Golden-Crimson Counter-Slash rockets back & slices Boss
                if (p >= 0.30f) {
                    val ct = ((p - 0.30f) / 0.70f).coerceIn(0f, 1f)
                    if (ct <= 0.42f) {
                        val rt = (ct / 0.42f).coerceIn(0f, 1f)
                        val shotPos = Offset(
                            guardPos.x + (bossPos.x - guardPos.x) * rt,
                            guardPos.y + (bossPos.y - guardPos.y) * rt
                        )
                        drawLine(
                            color = Color(0xFFFFD54F).copy(alpha = 0.85f),
                            start = guardPos,
                            end = shotPos,
                            strokeWidth = 14f * (1f - rt * 0.3f),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.90f),
                            start = guardPos,
                            end = shotPos,
                            strokeWidth = 5f,
                            cap = StrokeCap.Round
                        )
                        counterSlashSprite?.let { sp ->
                            drawSpriteCentered(
                                sprite = sp,
                                center = shotPos,
                                sizePx = 148f + rt * 56f,
                                rotationDeg = -45f + rt * 25f,
                                alpha = 0.98f
                            )
                        }
                    } else {
                        val st = ((ct - 0.42f) / 0.58f).coerceIn(0f, 1f)
                        val sf = (1f - st).coerceIn(0f, 1f)
                        // White-gold impact shockwave at Boss
                        drawCircle(
                            color = Color(0xFFFFF59D).copy(alpha = sf * 0.38f),
                            radius = bossR * (0.45f + st * 1.15f),
                            center = bossPos
                        )
                        drawCircle(
                            color = Color(0xFFFFD54F).copy(alpha = sf * 0.95f),
                            radius = bossR * (0.35f + st * 1.35f),
                            center = bossPos,
                            style = Stroke(width = 11f * sf)
                        )
                        // Giant diagonal counter-slash sprite across Boss
                        counterSlashSprite?.let { sp ->
                            drawSpriteCentered(
                                sprite = sp,
                                center = bossPos,
                                sizePx = bossR * (2.30f + st * 0.45f),
                                rotationDeg = -18f + st * 22f,
                                alpha = (sf * 1.15f).coerceIn(0f, 1f)
                            )
                        }
                        // 12 golden-vermilion counter sparks
                        for (i in 0 until 12) {
                            val a = i * (2f * PI.toFloat() / 12f) + st * 0.35f
                            val d = bossR * (0.28f + st * 1.45f)
                            drawCircle(
                                color = (if (i % 2 == 0) Color(0xFFFFE082) else Color(0xFFFF5722)).copy(alpha = sf),
                                radius = 7f * sf + 2f,
                                center = Offset(bossPos.x + cos(a) * d, bossPos.y + sin(a) * d)
                            )
                        }
                    }
                }
            }

            BattleVfxType.NONE -> Unit
        }
    }
}

/**
 * Learner Battle HUD row inside the Boss Arena showing real avatar, display name,
 * study level badge, animated 2-layer HP bar (100/100 HP), and cyan Shield overlay.
 */
@Composable
fun PlayerBattleStatusRow(
    playerName: String,
    playerAvatarUrl: String,
    playerLevel: String,
    playerHp: Int,
    playerMaxHp: Int,
    playerShield: Int,
    questionNumber: Int,
    totalQuestions: Int,
    shakeX: Float,
    flashAlpha: Float,
    flashColor: Color,
    popupText: String,
    popupColor: Color,
    popupProgress: Float,
    auraPulse: Float,
    modifier: Modifier = Modifier
) {
    val hpFraction = if (playerMaxHp <= 0) 0f else (playerHp.toFloat() / playerMaxHp.toFloat()).coerceIn(0f, 1f)
    val animatedHp by animateFloatAsState(
        targetValue = hpFraction,
        animationSpec = tween(durationMillis = 200),
        label = "playerHpFast"
    )
    val trailHp by animateFloatAsState(
        targetValue = hpFraction,
        animationSpec = tween(durationMillis = 520, delayMillis = 200),
        label = "playerHpTrail"
    )
    val shieldFraction = if (playerMaxHp <= 0) 0f else (playerShield.toFloat() / playerMaxHp.toFloat()).coerceIn(0f, 1f)
    val hpBarColor = when {
        hpFraction > 0.50f -> SuccessGreen
        hpFraction > 0.25f -> GoldAccent
        else -> ErrorRed
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer(translationX = shakeX),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Learner Avatar with Shield Halo & Floating Damage/Heal Popup
        Box(
            modifier = Modifier.size(46.dp),
            contentAlignment = Alignment.Center
        ) {
            val playerAvatarShape = nihonStyleAvatarShape()
            if (playerShield > 0) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(playerAvatarShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xFF4FC3F7).copy(alpha = 0.50f * auraPulse),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(playerAvatarShape)
                    .border(
                        width = if (playerShield > 0) 2.2.dp else 1.5.dp,
                        color = when {
                            flashAlpha > 0.1f -> flashColor
                            playerShield > 0 -> Color(0xFF4FC3F7)
                            hpFraction <= 0.25f -> ErrorRed
                            else -> GoldAccent.copy(alpha = 0.8f)
                        },
                        shape = playerAvatarShape
                    )
            ) {
                if (playerAvatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = playerAvatarUrl,
                        contentDescription = playerName.ifBlank { "Học viên" },
                        contentScale = ContentScale.Crop,
                        error = painterResource(id = R.drawable.avatar_default_nihonlish),
                        placeholder = painterResource(id = R.drawable.avatar_default_nihonlish),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.avatar_default_nihonlish),
                        contentDescription = playerName.ifBlank { "Học viên" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (flashAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(flashColor.copy(alpha = flashAlpha * 0.6f))
                    )
                }
            }

            if (popupProgress < 0.98f && popupText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = InkBlack.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, popupColor.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .graphicsLayer(
                            translationY = -10f - popupProgress * 26f,
                            alpha = (1f - popupProgress).coerceIn(0f, 1f)
                        )
                ) {
                    Text(
                        text = popupText,
                        color = popupColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }

        // Learner Name + HP/Shield Bar + Question Counter
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = playerName.ifBlank { "Học viên Nihonlish" },
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = nihonStyleChipShape(),
                        color = SakuraPink.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = playerLevel.ifBlank { "N5" },
                            color = SakuraPink,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = "Câu $questionNumber/$totalQuestions",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // 2-Layer Player HP Bar + Cyan Shield Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.White.copy(alpha = 0.15f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(trailHp.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFFFFE082).copy(alpha = 0.78f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedHp.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(5.dp))
                        .background(hpBarColor)
                )
                if (playerShield > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((animatedHp + shieldFraction).coerceIn(0f, 1f))
                            .clip(RoundedCornerShape(5.dp))
                            .border(1.5.dp, Color(0xFF4FC3F7), RoundedCornerShape(5.dp))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$playerHp / $playerMaxHp HP",
                    color = if (hpFraction <= 0.25f) ErrorRed else TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (playerShield > 0) {
                    Text(
                        text = "+$playerShield Giáp",
                        color = Color(0xFF4FC3F7),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
