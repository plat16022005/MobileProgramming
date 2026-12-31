package com.group02.mobile.ui.components

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.theme.*
import kotlin.math.sin

enum class NihonResultOutcome { VICTORY, DEFEAT, SUMMARY }

data class NihonResultStat(
    val label: String,
    val value: String,
    val valueColor: Color? = null,
    val accentBorder: Color? = null
)

data class NihonResultGrade(
    val kanji: String,
    val labelVi: String,
    val accent: Color
)

@Composable
fun resolveNihonResultGrade(pct: Int): NihonResultGrade = when {
    pct >= 95 -> NihonResultGrade("秀", "Xuất sắc", GoldAccent)
    pct >= 80 -> NihonResultGrade("優", "Rất tốt", SuccessGreen)
    pct >= 60 -> NihonResultGrade("良", "Khá tốt", SakuraPink)
    else -> NihonResultGrade("勉", "Cần ôn thêm", WarningOrange)
}

@Composable
fun NihonHankoGradeSeal(
    grade: NihonResultGrade,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val sealShape = when (NihonlishThemeState.uiStyle) {
        NihonlishUiStyle.WASHI_EDITORIAL, NihonlishUiStyle.MANGA_INK -> RoundedCornerShape(4.dp)
        NihonlishUiStyle.SHIBUYA_NEON -> CutCornerShape(4.dp)
        else -> CircleShape
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(sealShape)
            .background(InkDarkSolid)
            .border(1.8.dp, grade.accent, sealShape)
            .padding(2.dp)
            .clip(sealShape)
            .background(grade.accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = grade.kanji,
            color = grade.accent,
            fontSize = (size.value * 0.48f).sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = NotoSansJP,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun NihonAccuracyRing(
    pct: Int,
    subtitle: String,
    ringSize: Dp = 120.dp,
    showGradeSeal: Boolean = true,
    modifier: Modifier = Modifier
) {
    val clampedPct = pct.coerceIn(0, 100)
    val grade = resolveNihonResultGrade(clampedPct)
    val sweepAnim = remember(clampedPct) { Animatable(0f) }
    val trackColor = InkLight

    LaunchedEffect(clampedPct) {
        sweepAnim.animateTo(
            targetValue = clampedPct / 100f,
            animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 10.dp.toPx()
            val inset = strokePx / 2f + 3.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Faint decorative concentric ring
            drawCircle(
                color = grade.accent.copy(alpha = 0.12f),
                radius = (size.minDimension / 2f) - 1.dp.toPx(),
                style = Stroke(width = 1.dp.toPx())
            )
            // Track ring
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            // Animated progress arc
            if (sweepAnim.value > 0f) {
                drawArc(
                    color = grade.accent,
                    startAngle = -90f,
                    sweepAngle = sweepAnim.value * 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = "$clampedPct%",
                color = grade.accent,
                fontSize = if (ringSize <= 104.dp) 24.sp else 28.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (showGradeSeal) {
            NihonHankoGradeSeal(
                grade = grade,
                size = if (ringSize <= 104.dp) 32.dp else 36.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
            )
        }
    }
}

@Composable
fun NihonBossOutcomeEmblem(
    passed: Boolean,
    @DrawableRes bossDrawableRes: Int,
    bossNameVi: String,
    bossRemainPct: Int,
    @DrawableRes victoryChestDrawableRes: Int,
    modifier: Modifier = Modifier
) {
    val scaleAnim = remember(passed) { Animatable(if (passed) 0.72f else 0.90f) }

    LaunchedEffect(passed) {
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    if (passed) {
        Box(
            modifier = modifier
                .width(192.dp)
                .height(152.dp)
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                },
            contentAlignment = Alignment.Center
        ) {
            // Soft golden radial halo
            Box(
                modifier = Modifier
                    .size(152.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(GoldAccent.copy(alpha = 0.34f), Color.Transparent)
                        ),
                        shape = CircleShape
                    )
            )

            // Circular golden medallion housing the victory chest
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = 8.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, GoldAccent, CircleShape)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .border(1.dp, GoldAccent.copy(alpha = 0.45f), CircleShape)
            ) {
                Image(
                    painter = painterResource(id = victoryChestDrawableRes),
                    contentDescription = "Rương chiến thắng",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Small defeated boss badge tucked at top-right
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-18).dp, y = 8.dp)
            ) {
                Image(
                    painter = painterResource(id = bossDrawableRes),
                    contentDescription = bossNameVi,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .alpha(0.85f)
                        .clip(CircleShape)
                        .border(1.5.dp, GoldAccent, CircleShape)
                )
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = 2.dp)
                        .background(InkDarkSolid, CircleShape)
                )
            }

            // Bottom rim pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = InkDarkSolid,
                border = BorderStroke(1.2.dp, GoldAccent),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (-6).dp)
            ) {
                Text(
                    text = if (bossRemainPct <= 0) "HẠ GỤC BOSS · 0% HP" else "ĐÃ VƯỢT ẢI · BOSS CÒN $bossRemainPct%",
                    color = GoldAccent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .width(196.dp)
                .height(136.dp)
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                },
            contentAlignment = Alignment.Center
        ) {
            // Crimson aura
            Box(
                modifier = Modifier
                    .size(134.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(ErrorRed.copy(alpha = 0.28f), Color.Transparent)
                        ),
                        shape = CircleShape
                    )
            )

            // Boss portrait
            Image(
                painter = painterResource(id = bossDrawableRes),
                contentDescription = bossNameVi,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(98.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = 8.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, ErrorRed, CircleShape)
            )

            // Bottom rim pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = InkDarkSolid,
                border = BorderStroke(1.2.dp, ErrorRed),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (-6).dp)
            ) {
                Text(
                    text = "$bossNameVi · Còn $bossRemainPct% HP",
                    color = ErrorRed,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private data class ResultPetalParticle(
    val xFraction: Float,
    val startY: Float,
    val speed: Float,
    val radius: Float,
    val driftAmp: Float,
    val phase: Float,
    val isSakura: Boolean
)

@Composable
fun NihonResultSummaryCard(
    outcome: NihonResultOutcome,
    badgeText: String,
    title: String,
    subtitle: String,
    stats: List<NihonResultStat>,
    modifier: Modifier = Modifier,
    emblem: @Composable () -> Unit,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    val accentColor = when (outcome) {
        NihonResultOutcome.VICTORY -> GoldAccent
        NihonResultOutcome.DEFEAT -> ErrorRed
        NihonResultOutcome.SUMMARY -> GoldAccent
    }
    val borderColor = accentColor.copy(alpha = if (outcome == NihonResultOutcome.SUMMARY) 0.65f else 0.90f)
    val ledgeFactor = if (NihonlishThemeState.isDarkMode) 0.45f else 0.72f
    val heroTopTint = accentColor.copy(alpha = if (NihonlishThemeState.isDarkMode) 0.18f else 0.10f)
    val waveColor = accentColor.copy(alpha = 0.07f)
    val sakuraColor = SakuraPink
    val goldColor = GoldAccent

    val particles = remember {
        List(16) { i ->
            ResultPetalParticle(
                xFraction = ((i * 41 + 11) % 100) / 100f,
                startY = ((i * 59) % 100) / 100f,
                speed = 0.22f + ((i * 19) % 8) * 0.04f,
                radius = 3.5f + (i % 4) * 1.8f,
                driftAmp = 10f + (i % 5) * 3.5f,
                phase = i * 0.85f,
                isSakura = i % 2 == 0
            )
        }
    }

    val particleClock = if (outcome == NihonResultOutcome.VICTORY) {
        val infiniteTransition = rememberInfiniteTransition(label = "resultHeroParticles")
        val anim by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "resultParticleClock"
        )
        anim
    } else {
        0f
    }

    NihonStyleCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = InkDarkSolid,
        borderColor = borderColor,
        accentStripeColor = accentColor,
        ledgeColor = darkenFor3DLedge(accentColor, ledgeFactor),
        large = true
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Hero Band
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(heroTopTint, Color.Transparent)
                        )
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    // Subtle Seigaiha / concentric wave arcs
                    val centerBottom = Offset(size.width / 2f, size.height * 0.42f)
                    val baseRadius = size.minDimension * 0.28f
                    for (ring in 1..4) {
                        drawCircle(
                            color = waveColor,
                            radius = baseRadius * ring * 0.58f,
                            center = centerBottom,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }

                    // Victory falling petals & gold sparkles
                    if (outcome == NihonResultOutcome.VICTORY) {
                        particles.forEach { p ->
                            val progressY = (p.startY + particleClock * p.speed * 2.1f) % 1f
                            val py = progressY * size.height
                            val px = p.xFraction * size.width +
                                sin((particleClock * 6.283f + p.phase).toDouble()).toFloat() * p.driftAmp
                            val alpha = (1f - progressY * 0.65f).coerceIn(0.15f, 0.68f)
                            drawCircle(
                                color = if (p.isSakura) {
                                    sakuraColor.copy(alpha = alpha * 0.72f)
                                } else {
                                    goldColor.copy(alpha = alpha * 0.85f)
                                },
                                radius = p.radius,
                                center = Offset(px.coerceIn(0f, size.width), py)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NihonStyleBadge(text = badgeText, accent = accentColor)
                    emblem()
                    Text(
                        text = title,
                        color = when (outcome) {
                            NihonResultOutcome.DEFEAT -> ErrorRed
                            NihonResultOutcome.VICTORY -> GoldAccent
                            NihonResultOutcome.SUMMARY -> TextPrimary
                        },
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = NotoSansJP,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = subtitle,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            HorizontalDivider(
                color = CardBorder.copy(alpha = 0.65f),
                thickness = 1.dp
            )

            // Stats Grid & Extra Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                stats.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { stat ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = nihonStyleShape(false),
                                color = InkMedium,
                                border = BorderStroke(
                                    1.dp,
                                    stat.accentBorder ?: CardBorder.copy(alpha = 0.7f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = stat.label,
                                        color = TextSecondary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = stat.value,
                                        color = stat.valueColor ?: TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                extraContent?.invoke(this)
            }
        }
    }
}

@Composable
fun NihonMistakeReviewCard(
    prompt: String,
    userAnswer: String,
    correctAnswer: String,
    categoryLabel: String? = null,
    contextJp: String? = null,
    explanation: String? = null,
    modifier: Modifier = Modifier
) {
    NihonStyleCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = InkDarkSolid,
        borderColor = ErrorRed.copy(alpha = 0.35f),
        accentStripeColor = ErrorRed
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (!categoryLabel.isNullOrBlank()) {
                NihonStyleBadge(text = categoryLabel, accent = ErrorRed)
            }
            Text(
                text = prompt,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NotoSansJP
            )
            if (!contextJp.isNullOrBlank()) {
                Text(
                    text = contextJp,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontFamily = NotoSansJP
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = nihonStyleShape(false),
                    color = ErrorRed.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.30f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Bạn chọn",
                            color = ErrorRed,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = userAnswer.ifBlank { "(Bỏ trống)" },
                            color = TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = NotoSansJP
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = nihonStyleShape(false),
                    color = SuccessGreen.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Đáp án đúng",
                            color = SuccessGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = correctAnswer,
                            color = TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
                    }
                }
            }
            if (!explanation.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = nihonStyleShape(false),
                    color = InkMedium
                ) {
                    Text(
                        text = explanation,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
