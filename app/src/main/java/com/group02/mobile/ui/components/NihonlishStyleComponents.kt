package com.group02.mobile.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.group02.mobile.R
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager

@Composable
private fun neonPrimaryColor(): Color =
    if (NihonlishThemeState.isDarkMode) Color(0xFFFF4D9D) else Color(0xFFD81B60)

@Composable
private fun neonSecondaryColor(): Color =
    if (NihonlishThemeState.isDarkMode) Color(0xFF00E5FF) else Color(0xFF00838F)

@Composable
private fun mangaInkColor(): Color =
    if (NihonlishThemeState.isDarkMode) Color(0xFFF0ECE4) else Color(0xFF1A171D)

@Composable
private fun shojiWoodFrame(): Color =
    if (NihonlishThemeState.isDarkMode) Color(0xFF9C7654) else Color(0xFF8C5E3C)

@Composable
private fun shojiWoodDark(): Color =
    if (NihonlishThemeState.isDarkMode) Color(0xFF5D422C) else Color(0xFF5E3B22)

@Composable
private fun shojiLatticeLine(): Color =
    shojiWoodFrame().copy(alpha = if (NihonlishThemeState.isDarkMode) 0.24f else 0.16f)

@Composable
private fun shojiSunGlow(): Color =
    if (NihonlishThemeState.isDarkMode) Color(0xFFFFDF9E).copy(alpha = 0.13f) else Color(0xFFFFF3D1).copy(alpha = 0.58f)

fun nihonStyleCornerRadius(large: Boolean = false): Dp = when (NihonlishThemeState.uiStyle) {
    NihonlishUiStyle.CLASSIC -> if (large) 20.dp else 16.dp
    NihonlishUiStyle.PLAYFUL_3D -> if (large) 24.dp else 20.dp
    NihonlishUiStyle.WASHI_EDITORIAL -> if (large) 6.dp else 4.dp
    NihonlishUiStyle.SHOJI_GLASS -> if (large) 10.dp else 8.dp
    NihonlishUiStyle.MANGA_INK -> if (large) 3.dp else 2.dp
    NihonlishUiStyle.ZEN_MINIMAL -> if (large) 12.dp else 10.dp
    NihonlishUiStyle.WAGASHI_SOFT -> if (large) 28.dp else 24.dp
    NihonlishUiStyle.SHIBUYA_NEON -> if (large) 14.dp else 10.dp
}

fun nihonStyleShape(large: Boolean = false): Shape = when (NihonlishThemeState.uiStyle) {
    NihonlishUiStyle.SHIBUYA_NEON -> if (large) {
        CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp, topEnd = 4.dp, bottomStart = 4.dp)
    } else {
        CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp, topEnd = 3.dp, bottomStart = 3.dp)
    }
    else -> RoundedCornerShape(nihonStyleCornerRadius(large))
}

fun nihonStyleAvatarShape(style: NihonlishUiStyle = NihonlishThemeState.uiStyle): Shape = when (style) {
    NihonlishUiStyle.CLASSIC, NihonlishUiStyle.ZEN_MINIMAL, NihonlishUiStyle.WAGASHI_SOFT -> CircleShape
    NihonlishUiStyle.PLAYFUL_3D -> RoundedCornerShape(14.dp)
    NihonlishUiStyle.WASHI_EDITORIAL -> RoundedCornerShape(6.dp)
    NihonlishUiStyle.SHOJI_GLASS -> RoundedCornerShape(8.dp)
    NihonlishUiStyle.MANGA_INK -> RoundedCornerShape(2.dp)
    NihonlishUiStyle.SHIBUYA_NEON -> CutCornerShape(10.dp)
}

fun nihonStyleIconShape(style: NihonlishUiStyle = NihonlishThemeState.uiStyle): Shape = when (style) {
    NihonlishUiStyle.CLASSIC -> RoundedCornerShape(12.dp)
    NihonlishUiStyle.PLAYFUL_3D -> RoundedCornerShape(16.dp)
    NihonlishUiStyle.WASHI_EDITORIAL -> RoundedCornerShape(3.dp)
    NihonlishUiStyle.SHOJI_GLASS -> RoundedCornerShape(6.dp)
    NihonlishUiStyle.MANGA_INK -> RoundedCornerShape(2.dp)
    NihonlishUiStyle.ZEN_MINIMAL -> RoundedCornerShape(8.dp)
    NihonlishUiStyle.WAGASHI_SOFT -> CircleShape
    NihonlishUiStyle.SHIBUYA_NEON -> CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp, topEnd = 2.dp, bottomStart = 2.dp)
}

fun nihonStyleChipShape(style: NihonlishUiStyle = NihonlishThemeState.uiStyle): Shape = when (style) {
    NihonlishUiStyle.CLASSIC -> RoundedCornerShape(8.dp)
    NihonlishUiStyle.PLAYFUL_3D, NihonlishUiStyle.WAGASHI_SOFT -> RoundedCornerShape(999.dp)
    NihonlishUiStyle.SHOJI_GLASS -> RoundedCornerShape(6.dp)
    NihonlishUiStyle.WASHI_EDITORIAL, NihonlishUiStyle.MANGA_INK -> RoundedCornerShape(2.dp)
    NihonlishUiStyle.ZEN_MINIMAL -> RoundedCornerShape(6.dp)
    NihonlishUiStyle.SHIBUYA_NEON -> CutCornerShape(6.dp)
}

@Composable
fun NihonStyleCard(
    modifier: Modifier = Modifier,
    containerColor: Color = InkDark,
    borderColor: Color = CardBorder,
    accentStripeColor: Color? = null,
    ledgeColor: Color? = null,
    large: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val style = NihonlishThemeState.uiStyle
    val hasWp = NihonlishThemeState.hasActiveWallpaper
    val effectiveBorder = if (hasWp && borderColor == CardBorder) {
        if (NihonlishThemeState.isDarkMode) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.80f)
    } else {
        borderColor
    }
    val radius = nihonStyleCornerRadius(large)
    val shape = RoundedCornerShape(radius)
    val resolvedContainer = if (containerColor.alpha in 0.001f..0.78f) {
        containerColor.compositeOver(InkDarkSolid).copy(alpha = InkDark.alpha)
    } else {
        containerColor
    }
    val canCastShadow = resolvedContainer.alpha >= 0.85f

    when (style) {
        NihonlishUiStyle.CLASSIC -> {
            val clickableModifier = if (onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else Modifier
            Surface(
                shape = shape,
                color = resolvedContainer,
                border = BorderStroke(1.dp, effectiveBorder),
                shadowElevation = if (canCastShadow) (if (hasWp) 5.dp else 2.dp) else 0.dp,
                modifier = modifier
                    .clip(shape)
                    .then(clickableModifier)
            ) {
                Box(content = content)
            }
        }

        NihonlishUiStyle.PLAYFUL_3D -> {
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val effectiveLedge = ledgeColor ?: if (NihonlishThemeState.isDarkMode) {
                darkenFor3DLedge(if (borderColor == CardBorder) Color(0xFF0A0C10) else borderColor, 0.55f)
            } else {
                darkenFor3DLedge(if (borderColor == CardBorder) Color(0xFFC9BEA8) else borderColor, 0.78f)
            }
            val topPad = if (onClick != null && pressed) 2.dp else 0.dp
            val bottomPad = if (onClick != null && pressed) 2.dp else 4.dp
            val clickableModifier = if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
            } else Modifier

            Box(
                propagateMinConstraints = true,
                modifier = modifier
                    .clip(shape)
                    .background(effectiveLedge, shape)
                    .then(clickableModifier)
            ) {
                Surface(
                    shape = shape,
                    color = resolvedContainer,
                    border = BorderStroke(2.dp, borderColor),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .padding(top = topPad, bottom = bottomPad)
                ) {
                    Box(content = content)
                }
            }
        }

        NihonlishUiStyle.WASHI_EDITORIAL -> {
            val clickableModifier = if (onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else Modifier
            val stripeWidthPx = accentStripeColor != null
            Surface(
                shape = shape,
                color = resolvedContainer,
                border = BorderStroke(if (hasWp) 1.dp else 0.8.dp, effectiveBorder),
                shadowElevation = if (canCastShadow && hasWp) 2.5.dp else 0.dp,
                modifier = modifier
                    .clip(shape)
                    .then(clickableModifier)
            ) {
                Box(
                    modifier = Modifier.drawBehind {
                        if (stripeWidthPx && accentStripeColor != null) {
                            val w = 3.5.dp.toPx()
                            drawRect(
                                color = accentStripeColor,
                                topLeft = Offset.Zero,
                                size = Size(w, size.height)
                            )
                        }
                    },
                    content = content
                )
            }
        }

        NihonlishUiStyle.SHOJI_GLASS -> {
            val isDark = NihonlishThemeState.isDarkMode
            val wood = shojiWoodFrame()
            val lattice = shojiLatticeLine()
            val sunGlow = shojiSunGlow()
            val paperFill = resolvedContainer.copy(
                alpha = if (hasWp) {
                    if (isDark) 0.78f else 0.84f
                } else {
                    if (isDark) 0.94f else 0.96f
                }
            )
            val clickableModifier = if (onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else Modifier
            Surface(
                shape = shape,
                color = paperFill,
                border = BorderStroke(2.dp, wood),
                shadowElevation = if (paperFill.alpha >= 0.88f) (if (hasWp) 5.dp else 2.dp) else 0.dp,
                modifier = modifier
                    .clip(shape)
                    .then(clickableModifier)
            ) {
                Box(
                    modifier = Modifier.drawBehind {
                        // Warm diagonal morning sunlight through Shoji rice paper
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(sunGlow, Color.Transparent),
                                start = Offset.Zero,
                                end = Offset(size.width * 0.85f, size.height * 0.85f)
                            )
                        )
                        // Subtle Kumiko lattice mullions
                        val strokeW = 0.9.dp.toPx()
                        if (size.width > 120.dp.toPx()) {
                            drawLine(
                                color = lattice,
                                start = Offset(size.width * 0.33f, 0f),
                                end = Offset(size.width * 0.33f, size.height),
                                strokeWidth = strokeW
                            )
                            drawLine(
                                color = lattice,
                                start = Offset(size.width * 0.67f, 0f),
                                end = Offset(size.width * 0.67f, size.height),
                                strokeWidth = strokeW
                            )
                        }
                        if (size.height > 72.dp.toPx()) {
                            val transomY = size.height - 28.dp.toPx()
                            drawLine(
                                color = lattice,
                                start = Offset(0f, transomY),
                                end = Offset(size.width, transomY),
                                strokeWidth = strokeW
                            )
                        }
                        // Inner cedar casing hairline
                        val inset = 4.dp.toPx()
                        if (size.width > inset * 4f && size.height > inset * 4f) {
                            drawRoundRect(
                                color = wood.copy(alpha = 0.28f),
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                cornerRadius = CornerRadius((radius - 3.dp).coerceAtLeast(2.dp).toPx()),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                    },
                    content = content
                )
            }
        }

        NihonlishUiStyle.MANGA_INK -> {
            val ink = mangaInkColor()
            val clickableModifier = if (onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else Modifier
            Box(
                modifier = modifier
                    .drawBehind {
                        val off = 4.dp.toPx()
                        drawRoundRect(
                            color = ink,
                            topLeft = Offset(off, off),
                            size = Size(size.width - off, size.height - off),
                            cornerRadius = CornerRadius(radius.toPx(), radius.toPx())
                        )
                    }
                    .padding(end = 4.dp, bottom = 4.dp)
            ) {
                Surface(
                    shape = shape,
                    color = resolvedContainer,
                    border = BorderStroke(2.dp, ink),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .then(clickableModifier)
                ) {
                    Box(
                        modifier = Modifier.drawBehind {
                            val dotColor = (accentStripeColor ?: ink).copy(alpha = 0.14f)
                            val dotR = 1.4.dp.toPx()
                            val step = 6.dp.toPx()
                            val startX = size.width - 22.dp.toPx()
                            val startY = 8.dp.toPx()
                            for (r in 0..1) {
                                for (c in 0..2) {
                                    drawCircle(
                                        color = dotColor,
                                        radius = dotR,
                                        center = Offset(startX + c * step, startY + r * step)
                                    )
                                }
                            }
                        },
                        content = content
                    )
                }
            }
        }

        NihonlishUiStyle.ZEN_MINIMAL -> {
            val clickableModifier = if (onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else Modifier
            Surface(
                shape = shape,
                color = resolvedContainer,
                border = BorderStroke(0.6.dp, effectiveBorder.copy(alpha = 0.65f)),
                shadowElevation = 0.dp,
                modifier = modifier
                    .clip(shape)
                    .then(clickableModifier)
            ) {
                Box(
                    modifier = Modifier.drawBehind {
                        if (accentStripeColor != null) {
                            val inset = 10.dp.toPx().coerceAtMost(size.height / 3f)
                            drawRect(
                                color = accentStripeColor.copy(alpha = 0.72f),
                                topLeft = Offset(0f, inset),
                                size = Size(2.dp.toPx(), (size.height - inset * 2f).coerceAtLeast(0f))
                            )
                        }
                    },
                    content = content
                )
            }
        }

        NihonlishUiStyle.WAGASHI_SOFT -> {
            val isDark = NihonlishThemeState.isDarkMode
            val clickableModifier = if (onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else Modifier
            val pastelBorder = (accentStripeColor ?: SakuraPink).copy(alpha = if (isDark) 0.42f else 0.55f)
            val innerColor = Color.White.copy(alpha = if (isDark) 0.10f else 0.65f)
            Surface(
                shape = shape,
                color = resolvedContainer,
                border = BorderStroke(1.6.dp, pastelBorder),
                shadowElevation = if (canCastShadow) (if (hasWp) 4.dp else 1.5.dp) else 0.dp,
                modifier = modifier
                    .clip(shape)
                    .then(clickableModifier)
            ) {
                Box(
                    modifier = Modifier.drawBehind {
                        val inset = 3.5.dp.toPx()
                        val innerR = (radius - 3.dp).coerceAtLeast(4.dp).toPx()
                        drawRoundRect(
                            color = innerColor,
                            topLeft = Offset(inset, inset),
                            size = Size(
                                (size.width - inset * 2f).coerceAtLeast(0f),
                                (size.height - inset * 2f).coerceAtLeast(0f)
                            ),
                            cornerRadius = CornerRadius(innerR, innerR),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    },
                    content = content
                )
            }
        }

        NihonlishUiStyle.SHIBUYA_NEON -> {
            val neon1 = accentStripeColor ?: neonPrimaryColor()
            val neon2 = neonSecondaryColor()
            val neonShape = nihonStyleShape(large)
            val clickableModifier = if (onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else Modifier
            Surface(
                shape = neonShape,
                color = resolvedContainer,
                border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(neon1, neon2))),
                shadowElevation = if (canCastShadow) (if (NihonlishThemeState.isDarkMode) 6.dp else 2.dp) else 0.dp,
                modifier = modifier
                    .clip(neonShape)
                    .then(clickableModifier)
            ) {
                Box(
                    modifier = Modifier.drawBehind {
                        val bevel = (if (large) 16.dp else 10.dp).toPx()
                        drawLine(
                            color = neon1.copy(alpha = 0.8f),
                            start = Offset(3.dp.toPx(), bevel + 3.dp.toPx()),
                            end = Offset(bevel + 3.dp.toPx(), 3.dp.toPx()),
                            strokeWidth = 2.dp.toPx()
                        )
                    },
                    content = content
                )
            }
        }
    }
}

@Composable
fun NihonStyleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = NihonRedLight,
    contentColor: Color = OnAccentLight,
    border: BorderStroke? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val style = NihonlishThemeState.uiStyle
    val bgColor = if (enabled) containerColor else InkLight
    val fgColor = if (enabled) contentColor else TextHint

    when (style) {
        NihonlishUiStyle.CLASSIC -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                border = border,
                colors = ButtonDefaults.buttonColors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                    disabledContainerColor = InkLight,
                    disabledContentColor = TextHint
                ),
                contentPadding = contentPadding,
                modifier = modifier
            ) {
                content()
            }
        }

        NihonlishUiStyle.PLAYFUL_3D -> {
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val lipColor = if (enabled) {
                darkenFor3DLedge(containerColor, 0.66f)
            } else {
                darkenFor3DLedge(InkLight, 0.78f)
            }
            val shape = RoundedCornerShape(16.dp)
            val topPad = if (enabled && pressed) 3.dp else 0.dp
            val bottomPad = if (enabled && pressed) 1.dp else 4.dp

            Box(
                propagateMinConstraints = true,
                modifier = modifier
                    .clip(shape)
                    .background(lipColor, shape)
                    .clickable(
                        enabled = enabled,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = topPad, bottom = bottomPad)
                        .clip(shape)
                        .background(bgColor, shape)
                        .then(if (border != null) Modifier.border(border, shape) else Modifier)
                        .drawBehind {
                            drawRect(
                                color = Color.White.copy(alpha = if (enabled) 0.16f else 0f),
                                topLeft = Offset.Zero,
                                size = Size(size.width, 3.dp.toPx())
                            )
                        }
                        .padding(contentPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalContentColor provides fgColor) {
                        ProvideTextStyle(
                            value = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = fgColor
                            )
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                content = content
                            )
                        }
                    }
                }
            }
        }

        NihonlishUiStyle.WASHI_EDITORIAL -> {
            val borderColor = if (enabled) darkenFor3DLedge(containerColor, 0.78f) else CardBorder
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(4.dp),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                    disabledElevation = 0.dp
                ),
                border = border ?: BorderStroke(1.2.dp, borderColor),
                colors = ButtonDefaults.buttonColors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                    disabledContainerColor = InkLight,
                    disabledContentColor = TextHint
                ),
                contentPadding = contentPadding,
                modifier = modifier
            ) {
                content()
            }
        }

        NihonlishUiStyle.SHOJI_GLASS -> {
            val wood = shojiWoodFrame()
            val woodDark = shojiWoodDark()
            val shape = RoundedCornerShape(8.dp)
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(bgColor, shape)
                    .border(border ?: BorderStroke(1.8.dp, if (enabled) wood else wood.copy(alpha = 0.35f)), shape)
                    .clickable(enabled = enabled, onClick = onClick)
                    .drawBehind {
                        // Diagonal sunlight sheen
                        drawRect(
                            brush = Brush.linearGradient(
                                listOf(Color.White.copy(alpha = if (enabled) 0.20f else 0f), Color.Transparent),
                                start = Offset.Zero,
                                end = Offset(size.width * 0.65f, size.height)
                            )
                        )
                        // Twin vertical Kumiko wood ticks
                        val tickColor = woodDark.copy(alpha = if (enabled) 0.32f else 0.12f)
                        val insetX = 8.dp.toPx()
                        if (size.width > insetX * 4f) {
                            drawLine(tickColor, Offset(insetX, 0f), Offset(insetX, size.height), strokeWidth = 1.dp.toPx())
                            drawLine(tickColor, Offset(size.width - insetX, 0f), Offset(size.width - insetX, size.height), strokeWidth = 1.dp.toPx())
                        }
                    }
                    .padding(contentPadding),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides fgColor) {
                    ProvideTextStyle(
                        value = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = fgColor
                        )
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            content = content
                        )
                    }
                }
            }
        }

        NihonlishUiStyle.MANGA_INK -> {
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val ink = mangaInkColor()
            val shape = RoundedCornerShape(2.dp)
            val off = 4.dp
            val shift = if (enabled && pressed) 2.dp else 0.dp
            Box(
                modifier = modifier
                    .drawBehind {
                        val o = off.toPx()
                        drawRect(
                            color = ink,
                            topLeft = Offset(o, o),
                            size = Size((size.width - o).coerceAtLeast(0f), (size.height - o).coerceAtLeast(0f))
                        )
                    }
                    .padding(start = shift, top = shift, end = off - shift, bottom = off - shift)
                    .clip(shape)
                    .background(bgColor, shape)
                    .border(border ?: BorderStroke(2.dp, ink), shape)
                    .clickable(
                        enabled = enabled,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                    .padding(contentPadding),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides fgColor) {
                    ProvideTextStyle(
                        value = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = fgColor
                        )
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            content = content
                        )
                    }
                }
            }
        }

        NihonlishUiStyle.ZEN_MINIMAL -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                border = border ?: BorderStroke(0.8.dp, if (enabled) containerColor.copy(alpha = 0.85f) else CardBorder),
                colors = ButtonDefaults.buttonColors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                    disabledContainerColor = InkLight,
                    disabledContentColor = TextHint
                ),
                contentPadding = contentPadding,
                modifier = modifier
            ) {
                content()
            }
        }

        NihonlishUiStyle.WAGASHI_SOFT -> {
            val shape = RoundedCornerShape(999.dp)
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(bgColor, shape)
                    .border(
                        border ?: BorderStroke(1.4.dp, Color.White.copy(alpha = if (enabled) 0.42f else 0.16f)),
                        shape
                    )
                    .clickable(enabled = enabled, onClick = onClick)
                    .drawBehind {
                        val h = (size.height * 0.36f).coerceAtLeast(1f)
                        drawRoundRect(
                            color = Color.White.copy(alpha = if (enabled) 0.18f else 0f),
                            topLeft = Offset(10.dp.toPx(), 3.dp.toPx()),
                            size = Size((size.width - 20.dp.toPx()).coerceAtLeast(0f), h),
                            cornerRadius = CornerRadius(h, h)
                        )
                    }
                    .padding(contentPadding),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides fgColor) {
                    ProvideTextStyle(
                        value = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = fgColor
                        )
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            content = content
                        )
                    }
                }
            }
        }

        NihonlishUiStyle.SHIBUYA_NEON -> {
            val neon2 = neonSecondaryColor()
            val shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp, topEnd = 2.dp, bottomStart = 2.dp)
            val rimBrush = Brush.horizontalGradient(listOf(neon2, Color.White.copy(alpha = if (enabled) 0.7f else 0.2f)))
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(bgColor, shape)
                    .border(border ?: BorderStroke(1.5.dp, rimBrush), shape)
                    .clickable(enabled = enabled, onClick = onClick)
                    .padding(contentPadding),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides fgColor) {
                    ProvideTextStyle(
                        value = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = fgColor
                        )
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            content = content
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NihonStyleOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color = CardBorder,
    contentColor: Color = TextPrimary,
    containerColor: Color = InkDark,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val style = NihonlishThemeState.uiStyle

    when (style) {
        NihonlishUiStyle.CLASSIC -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, borderColor),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = containerColor,
                    contentColor = contentColor
                ),
                contentPadding = contentPadding,
                modifier = modifier,
                content = content
            )
        }

        NihonlishUiStyle.PLAYFUL_3D -> {
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val shape = RoundedCornerShape(16.dp)
            val lipColor = borderColor.copy(alpha = 0.55f)
            val topPad = if (enabled && pressed) 2.dp else 0.dp
            val bottomPad = if (enabled && pressed) 1.dp else 3.dp

            Box(
                propagateMinConstraints = true,
                modifier = modifier
                    .clip(shape)
                    .background(lipColor, shape)
                    .clickable(
                        enabled = enabled,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = topPad, bottom = bottomPad)
                        .clip(shape)
                        .background(containerColor, shape)
                        .border(2.dp, borderColor, shape)
                        .padding(contentPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalContentColor provides contentColor) {
                        ProvideTextStyle(
                            value = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = contentColor
                            )
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                content = content
                            )
                        }
                    }
                }
            }
        }

        NihonlishUiStyle.WASHI_EDITORIAL -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, borderColor),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = containerColor,
                    contentColor = contentColor
                ),
                contentPadding = contentPadding,
                modifier = modifier,
                content = content
            )
        }

        NihonlishUiStyle.SHOJI_GLASS -> {
            val wood = shojiWoodFrame()
            val sunGlow = shojiSunGlow()
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.8.dp, if (enabled) wood else wood.copy(alpha = 0.35f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = containerColor.copy(alpha = 0.88f),
                    contentColor = contentColor
                ),
                contentPadding = contentPadding,
                modifier = modifier.drawBehind {
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(sunGlow, Color.Transparent),
                            start = Offset.Zero,
                            end = Offset(size.width * 0.65f, size.height)
                        )
                    )
                },
                content = content
            )
        }

        NihonlishUiStyle.MANGA_INK -> {
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val ink = mangaInkColor()
            val shape = RoundedCornerShape(2.dp)
            val off = 3.dp
            val shift = if (enabled && pressed) 2.dp else 0.dp
            Box(
                modifier = modifier
                    .drawBehind {
                        val o = off.toPx()
                        drawRect(
                            color = ink,
                            topLeft = Offset(o, o),
                            size = Size((size.width - o).coerceAtLeast(0f), (size.height - o).coerceAtLeast(0f))
                        )
                    }
                    .padding(start = shift, top = shift, end = off - shift, bottom = off - shift)
                    .clip(shape)
                    .background(containerColor, shape)
                    .border(2.dp, ink, shape)
                    .clickable(
                        enabled = enabled,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                    .padding(contentPadding),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    ProvideTextStyle(
                        value = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            content = content
                        )
                    }
                }
            }
        }

        NihonlishUiStyle.ZEN_MINIMAL -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.7.dp, borderColor.copy(alpha = 0.75f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = containerColor,
                    contentColor = contentColor
                ),
                contentPadding = contentPadding,
                modifier = modifier,
                content = content
            )
        }

        NihonlishUiStyle.WAGASHI_SOFT -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.5.dp, borderColor.copy(alpha = 0.8f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = containerColor,
                    contentColor = contentColor
                ),
                contentPadding = contentPadding,
                modifier = modifier,
                content = content
            )
        }

        NihonlishUiStyle.SHIBUYA_NEON -> {
            val neon1 = neonPrimaryColor()
            val neon2 = neonSecondaryColor()
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp, topEnd = 2.dp, bottomStart = 2.dp),
                border = BorderStroke(1.4.dp, Brush.horizontalGradient(listOf(neon1, neon2))),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = containerColor,
                    contentColor = contentColor
                ),
                contentPadding = contentPadding,
                modifier = modifier,
                content = content
            )
        }
    }
}

@Composable
fun NihonStyleProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = GoldAccent,
    trackColor: Color = InkLight
) {
    val clamped = progress.coerceIn(0f, 1f)
    when (NihonlishThemeState.uiStyle) {
        NihonlishUiStyle.CLASSIC -> {
            LinearProgressIndicator(
                progress = { clamped },
                color = color,
                trackColor = trackColor,
                modifier = modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                gapSize = 0.dp,
                drawStopIndicator = {}
            )
        }

        NihonlishUiStyle.PLAYFUL_3D -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(trackColor)
                    .border(1.dp, CardBorder, RoundedCornerShape(999.dp))
            ) {
                if (clamped > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(clamped)
                            .clip(RoundedCornerShape(999.dp))
                            .background(color)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.30f))
                        )
                    }
                }
            }
        }

        NihonlishUiStyle.WASHI_EDITORIAL -> {
            LinearProgressIndicator(
                progress = { clamped },
                color = color,
                trackColor = trackColor,
                modifier = modifier
                    .fillMaxWidth()
                    .height(3.dp),
                gapSize = 0.dp,
                drawStopIndicator = {}
            )
        }

        NihonlishUiStyle.SHOJI_GLASS -> {
            val wood = shojiWoodFrame()
            val barShape = RoundedCornerShape(4.dp)
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(barShape)
                    .background(trackColor.copy(alpha = 0.65f))
                    .border(1.5.dp, wood, barShape)
            ) {
                if (clamped > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(clamped)
                            .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.82f), color)))
                    )
                }
                // Kumiko vertical wooden lattice panes across progress bar
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawBehind {
                            val step = 22.dp.toPx()
                            var x = step
                            while (x < size.width - 4.dp.toPx()) {
                                drawLine(
                                    color = wood.copy(alpha = 0.72f),
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = 1.2.dp.toPx()
                                )
                                x += step
                            }
                        }
                )
            }
        }

        NihonlishUiStyle.MANGA_INK -> {
            val ink = mangaInkColor()
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(trackColor)
                    .border(1.8.dp, ink)
            ) {
                if (clamped > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(clamped)
                            .background(color)
                            .drawBehind {
                                val step = 7.dp.toPx()
                                var x = -size.height
                                while (x < size.width) {
                                    drawLine(
                                        color = ink.copy(alpha = 0.22f),
                                        start = Offset(x, size.height),
                                        end = Offset(x + size.height, 0f),
                                        strokeWidth = 1.2.dp.toPx()
                                    )
                                    x += step
                                }
                            }
                    )
                }
            }
        }

        NihonlishUiStyle.ZEN_MINIMAL -> {
            BoxWithConstraints(
                modifier = modifier
                    .fillMaxWidth()
                    .height(8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(trackColor.copy(alpha = 0.75f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped)
                        .height(2.5.dp)
                        .background(color)
                )
                val tipOffset = ((maxWidth - 7.dp) * clamped).coerceAtLeast(0.dp)
                Box(
                    modifier = Modifier
                        .offset(x = tipOffset)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }

        NihonlishUiStyle.WAGASHI_SOFT -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(11.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(trackColor.copy(alpha = 0.65f))
                    .border(1.dp, SakuraPink.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            ) {
                if (clamped > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(clamped)
                            .clip(RoundedCornerShape(999.dp))
                            .background(color)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.42f))
                        )
                    }
                }
            }
        }

        NihonlishUiStyle.SHIBUYA_NEON -> {
            val neon2 = neonSecondaryColor()
            val barShape = CutCornerShape(4.dp)
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(barShape)
                    .background(trackColor)
                    .border(0.8.dp, neon2.copy(alpha = 0.45f), barShape)
            ) {
                if (clamped > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(clamped)
                            .clip(barShape)
                            .background(Brush.horizontalGradient(listOf(color, neon2)))
                    )
                }
            }
        }
    }
}

@Composable
fun NihonStyleSectionHeader(
    title: String,
    jpCaption: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val hasWp = NihonlishThemeState.hasActiveWallpaper
    val rowContent: @Composable (Modifier) -> Unit = { rowMod ->
        when (NihonlishThemeState.uiStyle) {
            NihonlishUiStyle.CLASSIC -> {
                Row(
                    modifier = rowMod.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                    trailing?.invoke()
                }
            }

            NihonlishUiStyle.PLAYFUL_3D -> {
                Row(
                    modifier = rowMod.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(NihonRedLight)
                        )
                        Text(
                            text = title,
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP
                        )
                    }
                    trailing?.invoke()
                }
            }

            NihonlishUiStyle.WASHI_EDITORIAL -> {
                Row(
                    modifier = rowMod.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!jpCaption.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(2.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, NihonRedLight.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = jpCaption,
                                color = NihonRedLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        maxLines = 1
                    )
                    HorizontalDivider(
                        color = CardBorder,
                        thickness = 0.8.dp,
                        modifier = Modifier.weight(1f)
                    )
                    trailing?.invoke()
                }
            }

            NihonlishUiStyle.SHOJI_GLASS -> {
                val wood = shojiWoodFrame()
                Row(
                    modifier = rowMod.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Authentic 4-pane Shoji window icon (田)
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .border(1.5.dp, wood, RoundedCornerShape(2.dp))
                            .drawBehind {
                                drawLine(wood, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), strokeWidth = 1.1.dp.toPx())
                                drawLine(wood, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 1.1.dp.toPx())
                            }
                    )
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(wood.copy(alpha = 0.50f))
                    )
                    trailing?.invoke()
                }
            }

            NihonlishUiStyle.MANGA_INK -> {
                val ink = mangaInkColor()
                Column(modifier = rowMod.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(ink, RoundedCornerShape(2.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = jpCaption?.takeIf { it.isNotBlank() } ?: "章",
                                color = InkBlackSolid,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = NotoSansJP
                            )
                        }
                        Text(
                            text = title,
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP,
                            modifier = Modifier.weight(1f)
                        )
                        trailing?.invoke()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(ink)
                    )
                }
            }

            NihonlishUiStyle.ZEN_MINIMAL -> {
                Row(
                    modifier = rowMod.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NotoSansJP,
                        maxLines = 1
                    )
                    if (!jpCaption.isNullOrBlank()) {
                        Text(
                            text = jpCaption,
                            color = TextHint,
                            fontSize = 11.sp,
                            fontFamily = NotoSansJP
                        )
                    }
                    HorizontalDivider(
                        color = CardBorder.copy(alpha = 0.65f),
                        thickness = 0.6.dp,
                        modifier = Modifier.weight(1f)
                    )
                    trailing?.invoke()
                }
            }

            NihonlishUiStyle.WAGASHI_SOFT -> {
                Row(
                    modifier = rowMod.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(SakuraPink.copy(alpha = 0.25f))
                            .border(2.dp, SakuraPink, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(GoldAccent)
                        )
                    }
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        modifier = Modifier.weight(1f)
                    )
                    trailing?.invoke()
                }
            }

            NihonlishUiStyle.SHIBUYA_NEON -> {
                val neon1 = neonPrimaryColor()
                val neon2 = neonSecondaryColor()
                Row(
                    modifier = rowMod.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CutCornerShape(4.dp),
                        color = neon1.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, neon1)
                    ) {
                        Text(
                            text = jpCaption?.takeIf { it.isNotBlank() } ?: "//",
                            color = neon1,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = NotoSansJP,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(neon1, neon2, Color.Transparent)
                                )
                            )
                    )
                    trailing?.invoke()
                }
            }
        }
    }

    if (hasWp) {
        Surface(
            shape = nihonStyleShape(false),
            color = InkDarkSolid.copy(alpha = if (NihonlishThemeState.isDarkMode) 0.86f else 0.92f),
            border = BorderStroke(
                width = 0.9.dp,
                color = if (NihonlishThemeState.isDarkMode) Color.White.copy(alpha = 0.14f) else CardBorder
            ),
            shadowElevation = if (NihonlishThemeState.uiStyle == NihonlishUiStyle.CLASSIC) 2.dp else 0.dp,
            modifier = modifier.fillMaxWidth()
        ) {
            rowContent(Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
        }
    } else {
        rowContent(modifier)
    }
}

@Composable
fun NihonStyleBadge(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    when (NihonlishThemeState.uiStyle) {
        NihonlishUiStyle.CLASSIC -> {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = modifier
            ) {
                Text(
                    text = text,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        NihonlishUiStyle.PLAYFUL_3D -> {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accent.copy(alpha = 0.16f),
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
                modifier = modifier
            ) {
                Text(
                    text = text,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }

        NihonlishUiStyle.WASHI_EDITORIAL -> {
            Surface(
                shape = RoundedCornerShape(2.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.8f)),
                modifier = modifier
            ) {
                Text(
                    text = text,
                    color = accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        NihonlishUiStyle.SHOJI_GLASS -> {
            val wood = shojiWoodFrame()
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.2.dp, wood),
                modifier = modifier
            ) {
                Text(
                    text = text,
                    color = accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                )
            }
        }

        NihonlishUiStyle.MANGA_INK -> {
            val ink = mangaInkColor()
            Surface(
                shape = RoundedCornerShape(2.dp),
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.6.dp, ink),
                modifier = modifier
            ) {
                Text(
                    text = text,
                    color = accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }

        NihonlishUiStyle.ZEN_MINIMAL -> {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = accent.copy(alpha = 0.12f),
                modifier = modifier
            ) {
                Text(
                    text = text,
                    color = accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        NihonlishUiStyle.WAGASHI_SOFT -> {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accent.copy(alpha = 0.15f),
                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
                modifier = modifier
            ) {
                Text(
                    text = text,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }

        NihonlishUiStyle.SHIBUYA_NEON -> {
            val neon2 = neonSecondaryColor()
            Surface(
                shape = CutCornerShape(5.dp),
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.1.dp, Brush.horizontalGradient(listOf(accent, neon2))),
                modifier = modifier
            ) {
                Text(
                    text = text,
                    color = accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun NihonStyleIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = InkMedium,
    size: Dp = 38.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val style = NihonlishThemeState.uiStyle
    val isDark = NihonlishThemeState.isDarkMode
    val btnShape = nihonStyleIconShape(style)

    when (style) {
        NihonlishUiStyle.CLASSIC -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(containerColor.copy(alpha = 0.65f), CircleShape)
                    .border(0.8.dp, CardBorder, CircleShape)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
                content = content
            )
        }

        NihonlishUiStyle.PLAYFUL_3D -> {
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val shape = RoundedCornerShape(12.dp)
            val lip = darkenFor3DLedge(CardBorder, if (isDark) 0.55f else 0.72f)
            Box(
                modifier = modifier
                    .size(width = size, height = size + 2.5.dp)
                    .clip(shape)
                    .background(lip, shape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                    .padding(top = if (pressed) 2.dp else 0.dp, bottom = if (pressed) 0.5.dp else 2.5.dp)
                    .clip(shape)
                    .background(containerColor, shape)
                    .border(1.8.dp, CardBorder, shape),
                contentAlignment = Alignment.Center,
                content = content
            )
        }

        NihonlishUiStyle.WASHI_EDITORIAL -> {
            val shape = RoundedCornerShape(4.dp)
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(containerColor, shape)
                    .border(1.dp, CardBorder, shape)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
                content = content
            )
        }

        NihonlishUiStyle.SHOJI_GLASS -> {
            val wood = shojiWoodFrame()
            val sunGlow = shojiSunGlow()
            val shojiBtnShape = RoundedCornerShape(6.dp)
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shojiBtnShape)
                    .background(containerColor.copy(alpha = 0.88f), shojiBtnShape)
                    .border(1.5.dp, wood, shojiBtnShape)
                    .drawBehind {
                        drawRect(
                            brush = Brush.linearGradient(
                                listOf(sunGlow, Color.Transparent),
                                start = Offset.Zero,
                                end = Offset(this.size.width, this.size.height)
                            )
                        )
                    }
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
                content = content
            )
        }

        NihonlishUiStyle.MANGA_INK -> {
            val ink = mangaInkColor()
            val shape = RoundedCornerShape(2.dp)
            Box(
                modifier = modifier
                    .size(size + 2.dp)
                    .drawBehind {
                        val o = 2.dp.toPx()
                        drawRect(
                            color = ink,
                            topLeft = Offset(o, o),
                            size = Size(this.size.width - o, this.size.height - o)
                        )
                    }
                    .padding(end = 2.dp, bottom = 2.dp)
                    .background(containerColor, shape)
                    .border(2.dp, ink, shape)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
                content = content
            )
        }

        NihonlishUiStyle.ZEN_MINIMAL -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(Color.Transparent, CircleShape)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
                content = content
            )
        }

        NihonlishUiStyle.WAGASHI_SOFT -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(SakuraPink.copy(alpha = if (isDark) 0.16f else 0.14f), CircleShape)
                    .border(1.2.dp, SakuraPink.copy(alpha = 0.45f), CircleShape)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
                content = content
            )
        }

        NihonlishUiStyle.SHIBUYA_NEON -> {
            val neon1 = neonPrimaryColor()
            val neon2 = neonSecondaryColor()
            Box(
                modifier = modifier
                    .size(size)
                    .clip(btnShape)
                    .background(containerColor, btnShape)
                    .border(1.2.dp, Brush.linearGradient(listOf(neon1, neon2)), btnShape)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
                content = content
            )
        }
    }
}

@Composable
fun NihonStyleTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onNavigateBack: (() -> Unit)? = null,
    jpCaption: String? = null,
    containerColor: Color? = null,
    actions: @Composable RowScope.() -> Unit = {},
    titleContent: (@Composable () -> Unit)? = null
) {
    val style = NihonlishThemeState.uiStyle
    val isDark = NihonlishThemeState.isDarkMode
    val hasWp = NihonlishThemeState.hasActiveWallpaper
    val baseColor = containerColor ?: when (style) {
        NihonlishUiStyle.SHOJI_GLASS -> InkDarkSolid.copy(alpha = if (hasWp) (if (isDark) 0.84f else 0.88f) else (if (isDark) 0.95f else 0.97f))
        else -> if (hasWp) InkDarkSolid.copy(alpha = 0.94f) else InkDark
    }
    val ink = mangaInkColor()
    val neon1 = neonPrimaryColor()
    val neon2 = neonSecondaryColor()
    val wood = shojiWoodFrame()
    val woodDark = shojiWoodDark()
    val lattice = shojiLatticeLine()
    val sunGlow = shojiSunGlow()
    val barShape = if (style == NihonlishUiStyle.WAGASHI_SOFT) {
        RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
    } else {
        RoundedCornerShape(0.dp)
    }
    val barBorder = if (style == NihonlishUiStyle.WAGASHI_SOFT) {
        BorderStroke(1.3.dp, SakuraPink.copy(alpha = 0.42f))
    } else null
    val barElevation = when (style) {
        NihonlishUiStyle.WAGASHI_SOFT -> 3.dp
        NihonlishUiStyle.SHOJI_GLASS -> 4.dp
        else -> 0.dp
    }

    Surface(
        shape = barShape,
        color = baseColor,
        border = barBorder,
        shadowElevation = barElevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        if (style == NihonlishUiStyle.WASHI_EDITORIAL) {
                            drawRect(
                                color = NihonRedLight,
                                topLeft = Offset.Zero,
                                size = Size(3.5.dp.toPx(), size.height)
                            )
                        } else if (style == NihonlishUiStyle.SHOJI_GLASS) {
                            drawRect(
                                brush = Brush.linearGradient(
                                    listOf(sunGlow, Color.Transparent),
                                    start = Offset.Zero,
                                    end = Offset(size.width * 0.7f, size.height)
                                )
                            )
                            val w = 0.9.dp.toPx()
                            drawLine(lattice, Offset(size.width * 0.25f, 0f), Offset(size.width * 0.25f, size.height), strokeWidth = w)
                            drawLine(lattice, Offset(size.width * 0.50f, 0f), Offset(size.width * 0.50f, size.height), strokeWidth = w)
                            drawLine(lattice, Offset(size.width * 0.75f, 0f), Offset(size.width * 0.75f, size.height), strokeWidth = w)
                        }
                    }
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onNavigateBack != null) {
                        NihonStyleIconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Quay lại",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = if (onNavigateBack != null) Alignment.CenterStart else Alignment.Center
                    ) {
                        if (titleContent != null) {
                            titleContent()
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                if (style == NihonlishUiStyle.WASHI_EDITORIAL && !jpCaption.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(2.dp),
                                        color = Color.Transparent,
                                        border = BorderStroke(1.dp, NihonRedLight.copy(alpha = 0.78f))
                                    ) {
                                        Text(
                                            text = jpCaption,
                                            color = NihonRedLight,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NotoSansJP,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                } else if (style == NihonlishUiStyle.SHIBUYA_NEON && !jpCaption.isNullOrBlank()) {
                                    Surface(
                                        shape = CutCornerShape(4.dp),
                                        color = neon1.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, neon1)
                                    ) {
                                        Text(
                                            text = jpCaption,
                                            color = neon1,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = NotoSansJP,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = title,
                                    color = TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = when (style) {
                                        NihonlishUiStyle.MANGA_INK, NihonlishUiStyle.PLAYFUL_3D, NihonlishUiStyle.SHIBUYA_NEON -> FontWeight.ExtraBold
                                        NihonlishUiStyle.ZEN_MINIMAL -> FontWeight.SemiBold
                                        else -> FontWeight.Bold
                                    },
                                    fontFamily = NotoSansJP,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        content = actions
                    )
                }
            }

            // Style-distinct bottom rule / ledge
            when (style) {
                NihonlishUiStyle.CLASSIC -> HorizontalDivider(color = CardBorder, thickness = 0.8.dp)
                NihonlishUiStyle.PLAYFUL_3D -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(CardBorder)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(darkenFor3DLedge(CardBorder, if (isDark) 0.55f else 0.72f))
                    )
                }
                NihonlishUiStyle.WASHI_EDITORIAL -> HorizontalDivider(color = CardBorder, thickness = 0.8.dp)
                NihonlishUiStyle.SHOJI_GLASS -> {
                    Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(wood))
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(woodDark))
                }
                NihonlishUiStyle.MANGA_INK -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.2.dp)
                        .background(ink)
                )
                NihonlishUiStyle.ZEN_MINIMAL -> HorizontalDivider(color = CardBorder.copy(alpha = 0.6f), thickness = 0.6.dp)
                NihonlishUiStyle.WAGASHI_SOFT -> Unit // Border already wraps bottom rounded corners
                NihonlishUiStyle.SHIBUYA_NEON -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.8.dp)
                        .background(Brush.horizontalGradient(listOf(neon1, neon2)))
                )
            }
        }
    }
}

@Composable
fun NihonStyleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    checkedColor: Color = GoldAccent
) {
    val style = NihonlishThemeState.uiStyle
    val isDark = NihonlishThemeState.isDarkMode
    val ink = mangaInkColor()
    val neon1 = neonPrimaryColor()
    val neon2 = neonSecondaryColor()

    val trackW: Dp
    val trackH: Dp
    val thumbSize: Dp
    val pad: Dp
    when (style) {
        NihonlishUiStyle.PLAYFUL_3D -> { trackW = 50.dp; trackH = 30.dp; thumbSize = 22.dp; pad = 4.dp }
        NihonlishUiStyle.WASHI_EDITORIAL -> { trackW = 46.dp; trackH = 24.dp; thumbSize = 16.dp; pad = 4.dp }
        NihonlishUiStyle.MANGA_INK -> { trackW = 48.dp; trackH = 26.dp; thumbSize = 18.dp; pad = 4.dp }
        NihonlishUiStyle.ZEN_MINIMAL -> { trackW = 46.dp; trackH = 20.dp; thumbSize = 14.dp; pad = 3.dp }
        NihonlishUiStyle.WAGASHI_SOFT -> { trackW = 50.dp; trackH = 30.dp; thumbSize = 22.dp; pad = 4.dp }
        NihonlishUiStyle.SHIBUYA_NEON -> { trackW = 50.dp; trackH = 26.dp; thumbSize = 18.dp; pad = 4.dp }
        else -> { trackW = 48.dp; trackH = 28.dp; thumbSize = 22.dp; pad = 3.dp }
    }

    val trackShape: Shape = when (style) {
        NihonlishUiStyle.WASHI_EDITORIAL -> RoundedCornerShape(3.dp)
        NihonlishUiStyle.SHOJI_GLASS -> RoundedCornerShape(4.dp)
        NihonlishUiStyle.MANGA_INK -> RoundedCornerShape(2.dp)
        NihonlishUiStyle.SHIBUYA_NEON -> CutCornerShape(7.dp)
        else -> RoundedCornerShape(999.dp)
    }
    val thumbShape: Shape = when (style) {
        NihonlishUiStyle.PLAYFUL_3D -> RoundedCornerShape(8.dp)
        NihonlishUiStyle.SHOJI_GLASS -> RoundedCornerShape(2.dp)
        NihonlishUiStyle.WASHI_EDITORIAL -> RoundedCornerShape(2.dp)
        NihonlishUiStyle.MANGA_INK -> RoundedCornerShape(1.dp)
        NihonlishUiStyle.SHIBUYA_NEON -> CutCornerShape(4.dp)
        else -> CircleShape
    }
    val shojiWood = shojiWoodFrame()

    val targetTrackColor = when {
        checked && style == NihonlishUiStyle.SHOJI_GLASS -> checkedColor.copy(alpha = 0.82f)
        checked && style == NihonlishUiStyle.SHIBUYA_NEON -> neon1.copy(alpha = 0.25f)
        checked -> checkedColor
        style == NihonlishUiStyle.SHOJI_GLASS -> InkMedium.copy(alpha = 0.85f)
        else -> InkLight
    }
    val trackColor by animateColorAsState(targetTrackColor, tween(180), label = "switchTrack")
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) trackW - thumbSize - pad * 2 else 0.dp,
        animationSpec = tween(180),
        label = "switchThumb"
    )

    val outerModifier = when (style) {
        NihonlishUiStyle.PLAYFUL_3D -> modifier
            .size(width = trackW, height = trackH + 2.dp)
            .clip(trackShape)
            .background(darkenFor3DLedge(if (checked) checkedColor else CardBorder, 0.65f), trackShape)
            .padding(bottom = 2.dp)
        NihonlishUiStyle.MANGA_INK -> modifier
            .size(width = trackW + 2.dp, height = trackH + 2.dp)
            .drawBehind {
                val o = 2.dp.toPx()
                drawRect(ink, Offset(o, o), Size(size.width - o, size.height - o))
            }
            .padding(end = 2.dp, bottom = 2.dp)
        else -> modifier.size(width = trackW, height = trackH)
    }

    Box(
        modifier = outerModifier
            .clip(trackShape)
            .background(trackColor, trackShape)
            .then(
                when (style) {
                    NihonlishUiStyle.PLAYFUL_3D -> Modifier.border(1.8.dp, if (checked) darkenFor3DLedge(checkedColor, 0.7f) else CardBorder, trackShape)
                    NihonlishUiStyle.WASHI_EDITORIAL -> Modifier.border(1.dp, if (checked) darkenFor3DLedge(checkedColor, 0.7f) else CardBorder, trackShape)
                    NihonlishUiStyle.SHOJI_GLASS -> Modifier.border(1.8.dp, shojiWood, trackShape)
                    NihonlishUiStyle.MANGA_INK -> Modifier.border(2.dp, ink, trackShape)
                    NihonlishUiStyle.ZEN_MINIMAL -> Modifier.border(0.8.dp, if (checked) checkedColor else CardBorder, trackShape)
                    NihonlishUiStyle.WAGASHI_SOFT -> Modifier.border(1.4.dp, if (checked) Color.White.copy(alpha = 0.6f) else SakuraPink.copy(alpha = 0.45f), trackShape)
                    NihonlishUiStyle.SHIBUYA_NEON -> Modifier.border(1.3.dp, if (checked) Brush.horizontalGradient(listOf(neon1, neon2)) else Brush.horizontalGradient(listOf(CardBorder, CardBorder)), trackShape)
                    NihonlishUiStyle.CLASSIC -> Modifier.border(0.9.dp, if (checked) checkedColor else CardBorder, trackShape)
                }
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(pad),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(thumbShape)
                .background(
                    when {
                        style == NihonlishUiStyle.SHIBUYA_NEON && checked -> neon2
                        style == NihonlishUiStyle.MANGA_INK && checked -> Color.White
                        else -> Color.White
                    },
                    thumbShape
                )
                .then(
                    when (style) {
                        NihonlishUiStyle.MANGA_INK -> Modifier.border(1.5.dp, ink, thumbShape)
                        NihonlishUiStyle.SHOJI_GLASS -> Modifier
                            .border(1.3.dp, shojiWood, thumbShape)
                            .drawBehind {
                                drawLine(shojiWood.copy(alpha = 0.55f), Offset(size.width * 0.35f, 0f), Offset(size.width * 0.35f, size.height), strokeWidth = 0.9.dp.toPx())
                                drawLine(shojiWood.copy(alpha = 0.55f), Offset(size.width * 0.65f, 0f), Offset(size.width * 0.65f, size.height), strokeWidth = 0.9.dp.toPx())
                            }
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (style == NihonlishUiStyle.WAGASHI_SOFT) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (checked) checkedColor else SakuraPink.copy(alpha = 0.5f))
                )
            }
        }
    }
}

@Composable
fun NihonStyleFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    accent: Color = NihonRedLight,
    badgeCount: Int? = null,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val style = NihonlishThemeState.uiStyle
    val isDark = NihonlishThemeState.isDarkMode
    val chipShape = nihonStyleChipShape(style)
    val ink = mangaInkColor()
    val neon2 = neonSecondaryColor()
    val solidFillColor = if (accent == GoldAccent) OnAccent else OnAccentLight

    val chipContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            leadingIcon?.invoke()
            Text(
                text = label,
                color = when {
                    selected && (style == NihonlishUiStyle.CLASSIC || style == NihonlishUiStyle.PLAYFUL_3D || style == NihonlishUiStyle.WAGASHI_SOFT || style == NihonlishUiStyle.MANGA_INK) -> solidFillColor
                    selected -> accent
                    else -> TextSecondary
                },
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontFamily = NotoSansJP,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (badgeCount != null) {
                val badgeBg = if (selected && (style == NihonlishUiStyle.CLASSIC || style == NihonlishUiStyle.PLAYFUL_3D || style == NihonlishUiStyle.WAGASHI_SOFT || style == NihonlishUiStyle.MANGA_INK)) {
                    solidFillColor.copy(alpha = 0.22f)
                } else {
                    accent.copy(alpha = 0.16f)
                }
                val badgeFg = if (selected && (style == NihonlishUiStyle.CLASSIC || style == NihonlishUiStyle.PLAYFUL_3D || style == NihonlishUiStyle.WAGASHI_SOFT || style == NihonlishUiStyle.MANGA_INK)) {
                    solidFillColor
                } else {
                    accent
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(badgeBg)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "$badgeCount",
                        color = badgeFg,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    when (style) {
        NihonlishUiStyle.CLASSIC -> {
            Surface(
                shape = chipShape,
                color = if (selected) accent else InkDarkSolid,
                border = BorderStroke(if (selected) 1.2.dp else 0.9.dp, if (selected) accent else CardBorder),
                modifier = modifier
                    .clip(chipShape)
                    .clickable(onClick = onClick)
            ) { chipContent() }
        }

        NihonlishUiStyle.PLAYFUL_3D -> {
            val lip = darkenFor3DLedge(if (selected) accent else CardBorder, if (isDark) 0.58f else 0.72f)
            Box(
                modifier = modifier
                    .clip(chipShape)
                    .background(lip, chipShape)
                    .padding(bottom = 2.5.dp)
                    .clip(chipShape)
                    .background(if (selected) accent else InkDarkSolid, chipShape)
                    .border(1.6.dp, if (selected) darkenFor3DLedge(accent, 0.72f) else CardBorder, chipShape)
                    .clickable(onClick = onClick)
            ) { chipContent() }
        }

        NihonlishUiStyle.WASHI_EDITORIAL -> {
            Surface(
                shape = chipShape,
                color = if (selected) accent.copy(alpha = 0.14f) else InkDarkSolid,
                border = BorderStroke(if (selected) 1.3.dp else 0.8.dp, if (selected) accent else CardBorder),
                modifier = modifier
                    .clip(chipShape)
                    .clickable(onClick = onClick)
            ) { chipContent() }
        }

        NihonlishUiStyle.SHOJI_GLASS -> {
            val wood = shojiWoodFrame()
            Surface(
                shape = chipShape,
                color = if (selected) accent.copy(alpha = 0.20f) else InkDarkSolid.copy(alpha = 0.90f),
                border = BorderStroke(if (selected) 1.6.dp else 1.4.dp, if (selected) accent else wood),
                modifier = modifier
                    .clip(chipShape)
                    .clickable(onClick = onClick)
            ) { chipContent() }
        }

        NihonlishUiStyle.MANGA_INK -> {
            val off = if (selected) 2.5.dp else 0.dp
            Box(
                modifier = modifier
                    .then(
                        if (selected) Modifier
                            .drawBehind {
                                val o = off.toPx()
                                drawRect(ink, Offset(o, o), Size(size.width - o, size.height - o))
                            }
                            .padding(end = off, bottom = off)
                        else Modifier
                    )
                    .clip(chipShape)
                    .background(if (selected) accent else InkDarkSolid, chipShape)
                    .border(if (selected) 1.8.dp else 1.2.dp, ink, chipShape)
                    .clickable(onClick = onClick)
            ) { chipContent() }
        }

        NihonlishUiStyle.ZEN_MINIMAL -> {
            Column(
                modifier = modifier
                    .clip(chipShape)
                    .background(if (selected) accent.copy(alpha = 0.12f) else InkDarkSolid.copy(alpha = 0.6f))
                    .clickable(onClick = onClick),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                chipContent()
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(2.dp)
                        .background(if (selected) accent else Color.Transparent)
                )
            }
        }

        NihonlishUiStyle.WAGASHI_SOFT -> {
            Surface(
                shape = chipShape,
                color = if (selected) accent else InkDarkSolid,
                border = BorderStroke(
                    1.4.dp,
                    if (selected) Color.White.copy(alpha = 0.55f) else SakuraPink.copy(alpha = 0.42f)
                ),
                modifier = modifier
                    .clip(chipShape)
                    .clickable(onClick = onClick)
            ) { chipContent() }
        }

        NihonlishUiStyle.SHIBUYA_NEON -> {
            Surface(
                shape = chipShape,
                color = if (selected) accent.copy(alpha = 0.18f) else InkDarkSolid,
                border = BorderStroke(
                    if (selected) 1.4.dp else 0.9.dp,
                    if (selected) Brush.horizontalGradient(listOf(accent, neon2))
                    else Brush.horizontalGradient(listOf(CardBorder, CardBorder))
                ),
                modifier = modifier
                    .clip(chipShape)
                    .clickable(onClick = onClick)
            ) { chipContent() }
        }
    }
}

@Composable
fun NihonStyleSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    accent: Color = SakuraPink,
    isLoading: Boolean = false
) {
    val active = value.isNotEmpty()
    NihonStyleCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = InkDarkSolid,
        borderColor = if (active) accent else CardBorder,
        accentStripeColor = if (active) accent else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onSearch,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Tìm kiếm",
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = TextHint,
                        fontSize = 13.5.sp,
                        fontFamily = NotoSansJP,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontFamily = NotoSansJP
                    ),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(20.dp)
                        .padding(end = 2.dp),
                    color = accent,
                    strokeWidth = 2.dp
                )
            }
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Xóa",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

data class NihonTabItem(
    val label: String,
    val badge: String? = null,
    val accent: Color? = null
)

@Composable
fun NihonStyleTabBar(
    tabs: List<NihonTabItem>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false
) {
    val style = NihonlishThemeState.uiStyle
    val isDark = NihonlishThemeState.isDarkMode
    val ink = mangaInkColor()
    val neon1 = neonPrimaryColor()
    val neon2 = neonSecondaryColor()
    val outerShape = nihonStyleShape(false)
    val compact = !scrollable && tabs.size >= 4
    val tabHPad = if (compact) 4.dp else 10.dp
    val tabSlimHPad = if (compact) 4.dp else 8.dp

    val rowContent: @Composable RowScope.() -> Unit = {
        tabs.forEachIndexed { idx, tab ->
            val selected = idx == selectedIndex
            val tabAccent = tab.accent ?: NihonRedLight
            val itemModifier = if (scrollable) Modifier else Modifier.weight(1f)
            val solidFg = if (tabAccent == GoldAccent) OnAccent else OnAccentLight

            when (style) {
                NihonlishUiStyle.PLAYFUL_3D -> {
                    Box(
                        modifier = itemModifier
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (selected) Modifier
                                    .background(darkenFor3DLedge(tabAccent, 0.65f), RoundedCornerShape(12.dp))
                                    .padding(bottom = 2.dp)
                                    .background(tabAccent, RoundedCornerShape(12.dp))
                                else Modifier
                            )
                            .clickable { onSelectTab(idx) }
                            .padding(horizontal = tabHPad, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TabLabelRow(tab, selected, if (selected) solidFg else TextSecondary, tabAccent, compact, scrollable)
                    }
                }

                NihonlishUiStyle.WASHI_EDITORIAL -> {
                    Column(
                        modifier = itemModifier
                            .clickable { onSelectTab(idx) }
                            .padding(horizontal = tabSlimHPad, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TabLabelRow(tab, selected, if (selected) tabAccent else TextSecondary, tabAccent, compact, scrollable)
                        Box(
                            modifier = Modifier
                                .then(if (scrollable) Modifier.width(28.dp) else Modifier.fillMaxWidth(0.7f))
                                .height(2.dp)
                                .background(if (selected) tabAccent else Color.Transparent)
                        )
                    }
                }

                NihonlishUiStyle.MANGA_INK -> {
                    Box(
                        modifier = itemModifier
                            .then(
                                if (selected) Modifier
                                    .background(tabAccent, RoundedCornerShape(2.dp))
                                    .border(1.6.dp, ink, RoundedCornerShape(2.dp))
                                else Modifier
                            )
                            .clickable { onSelectTab(idx) }
                            .padding(horizontal = tabHPad, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TabLabelRow(tab, selected, if (selected) solidFg else TextSecondary, tabAccent, compact, scrollable)
                    }
                }

                NihonlishUiStyle.ZEN_MINIMAL -> {
                    Column(
                        modifier = itemModifier
                            .clickable { onSelectTab(idx) }
                            .padding(horizontal = tabSlimHPad, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        TabLabelRow(tab, selected, if (selected) tabAccent else TextSecondary, tabAccent, compact, scrollable)
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (selected) tabAccent else Color.Transparent)
                        )
                    }
                }

                NihonlishUiStyle.SHIBUYA_NEON -> {
                    Column(
                        modifier = itemModifier
                            .clip(CutCornerShape(6.dp))
                            .background(if (selected) tabAccent.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable { onSelectTab(idx) }
                            .padding(horizontal = tabHPad, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TabLabelRow(tab, selected, if (selected) tabAccent else TextSecondary, tabAccent, compact, scrollable)
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(2.dp)
                                .background(
                                    if (selected) Brush.horizontalGradient(listOf(neon1, neon2))
                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                        )
                    }
                }

                NihonlishUiStyle.SHOJI_GLASS -> {
                    val wood = shojiWoodFrame()
                    Column(
                        modifier = itemModifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) tabAccent.copy(alpha = 0.16f) else Color.Transparent)
                            .then(
                                if (selected) Modifier.border(1.4.dp, wood, RoundedCornerShape(6.dp))
                                else Modifier
                            )
                            .clickable { onSelectTab(idx) }
                            .padding(horizontal = tabHPad, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .then(if (scrollable) Modifier.width(28.dp) else Modifier.fillMaxWidth(0.55f))
                                .height(2.dp)
                                .background(if (selected) tabAccent else Color.Transparent)
                        )
                        TabLabelRow(tab, selected, if (selected) tabAccent else TextSecondary, tabAccent, compact, scrollable)
                    }
                }

                NihonlishUiStyle.WAGASHI_SOFT -> {
                    Box(
                        modifier = itemModifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) tabAccent else Color.Transparent)
                            .clickable { onSelectTab(idx) }
                            .padding(horizontal = tabHPad, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TabLabelRow(tab, selected, if (selected) solidFg else TextSecondary, tabAccent, compact, scrollable)
                    }
                }

                NihonlishUiStyle.CLASSIC -> {
                    Box(
                        modifier = itemModifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) tabAccent.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { onSelectTab(idx) }
                            .padding(horizontal = tabHPad, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TabLabelRow(tab, selected, if (selected) tabAccent else TextSecondary, tabAccent, compact, scrollable)
                    }
                }
            }
        }
    }

    val barContainerColor = when (style) {
        NihonlishUiStyle.SHOJI_GLASS -> InkDarkSolid.copy(alpha = 0.92f)
        else -> InkDarkSolid
    }
    val shojiWoodBar = shojiWoodFrame()
    val barBorder = when (style) {
        NihonlishUiStyle.MANGA_INK -> BorderStroke(1.8.dp, ink)
        NihonlishUiStyle.SHIBUYA_NEON -> BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(neon1, neon2)))
        NihonlishUiStyle.SHOJI_GLASS -> BorderStroke(1.6.dp, shojiWoodBar)
        NihonlishUiStyle.WAGASHI_SOFT -> BorderStroke(1.3.dp, SakuraPink.copy(alpha = 0.42f))
        else -> BorderStroke(0.9.dp, CardBorder)
    }

    Surface(
        shape = outerShape,
        color = barContainerColor,
        border = barBorder,
        modifier = modifier.fillMaxWidth()
    ) {
        if (scrollable) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = rowContent
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = rowContent
            )
        }
    }
}

@Composable
private fun TabLabelRow(
    tab: NihonTabItem,
    selected: Boolean,
    textColor: Color,
    accent: Color,
    compact: Boolean = false,
    scrollable: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp, Alignment.CenterHorizontally)
    ) {
        Text(
            text = tab.label,
            color = textColor,
            fontSize = if (compact) 11.sp else 12.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontFamily = NotoSansJP,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = if (scrollable) Modifier else Modifier.weight(1f, fill = false)
        )
        if (!tab.badge.isNullOrBlank()) {
            val isSingleChar = tab.badge.length == 1
            Surface(
                shape = if (isSingleChar) CircleShape else RoundedCornerShape(999.dp),
                color = if (selected && textColor != accent) textColor.copy(alpha = 0.22f) else accent,
                modifier = Modifier.defaultMinSize(
                    minWidth = if (isSingleChar) 17.dp else 20.dp,
                    minHeight = 17.dp
                )
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(
                        horizontal = if (isSingleChar) 2.dp else 5.dp,
                        vertical = 1.dp
                    )
                ) {
                    Text(
                        text = tab.badge,
                        color = if (selected && textColor != accent) textColor else Color.White,
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
fun UiStylePickerSection(
    selectedStyle: NihonlishUiStyle,
    onSelectStyle: (NihonlishUiStyle) -> Unit,
    modifier: Modifier = Modifier,
    onOpenShop: (() -> Unit)? = null
) {
    val entries = NihonlishUiStyle.entries
    val selectedIdx = entries.indexOf(selectedStyle).coerceAtLeast(0) + 1
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(entries) { style ->
                val isSelected = selectedStyle == style
                val isUnlocked = NihonlishShopState.isStyleUnlocked(style)
                val borderCol = when {
                    isSelected -> NihonRedLight
                    !isUnlocked -> GoldAccent.copy(alpha = 0.45f)
                    else -> CardBorder
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) NihonRedLight.copy(alpha = 0.10f) else InkMedium,
                    border = BorderStroke(if (isSelected) 1.8.dp else 0.9.dp, borderCol),
                    modifier = Modifier
                        .width(104.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (isUnlocked) {
                                onSelectStyle(style)
                            } else {
                                SoundEffectManager.playButtonClickSound()
                                onOpenShop?.invoke()
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            UiStyleMiniPreview(
                                style = style,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                            )
                            if (!isUnlocked) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.36f))
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.72f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(17.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Cần mở khóa",
                                            tint = Color(0xFFFFD54F),
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.76f),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_game_coin),
                                            contentDescription = "Xu",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = "${style.priceGold}",
                                            color = Color(0xFFFFD54F),
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            } else if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(NihonRedLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Đang chọn",
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = style.titleVi,
                            color = if (isSelected) NihonRedLight else TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Surface(
            shape = nihonStyleShape(false),
            color = InkMedium,
            border = BorderStroke(0.8.dp, CardBorder.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = NihonRedLight.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "$selectedIdx/${entries.size}",
                        color = NihonRedLight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = selectedStyle.subtitleVi,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontFamily = NotoSansJP,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun UiStyleMiniPreview(
    style: NihonlishUiStyle,
    modifier: Modifier = Modifier
) {
    val frameShape = when (style) {
        NihonlishUiStyle.CLASSIC -> RoundedCornerShape(10.dp)
        NihonlishUiStyle.PLAYFUL_3D -> RoundedCornerShape(12.dp)
        NihonlishUiStyle.WASHI_EDITORIAL -> RoundedCornerShape(3.dp)
        NihonlishUiStyle.SHOJI_GLASS -> RoundedCornerShape(6.dp)
        NihonlishUiStyle.MANGA_INK -> RoundedCornerShape(2.dp)
        NihonlishUiStyle.ZEN_MINIMAL -> RoundedCornerShape(8.dp)
        NihonlishUiStyle.WAGASHI_SOFT -> RoundedCornerShape(14.dp)
        NihonlishUiStyle.SHIBUYA_NEON -> CutCornerShape(8.dp)
    }
    val ink = mangaInkColor()
    val neon1 = neonPrimaryColor()
    val neon2 = neonSecondaryColor()

    Box(
        modifier = modifier
            .clip(frameShape)
            .background(InkBlack)
            .border(0.8.dp, CardBorder, frameShape)
            .padding(5.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Mini hero card
            when (style) {
                NihonlishUiStyle.CLASSIC -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(InkDark)
                            .border(0.7.dp, CardBorder, RoundedCornerShape(6.dp))
                            .padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(TextSecondary.copy(alpha = 0.55f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(GoldAccent)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(NihonRedLight)
                        )
                    }
                }

                NihonlishUiStyle.PLAYFUL_3D -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(darkenFor3DLedge(GoldAccent, 0.65f))
                            .padding(bottom = 2.5.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(InkDark)
                                .border(1.2.dp, GoldAccent.copy(alpha = 0.7f), RoundedCornerShape(7.dp))
                                .padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(GoldAccent)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(darkenFor3DLedge(NihonRedLight, 0.65f))
                                    .padding(bottom = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(NihonRedLight)
                                )
                            }
                        }
                    }
                }

                NihonlishUiStyle.WASHI_EDITORIAL -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(2.dp))
                            .background(InkDark)
                            .border(0.6.dp, CardBorder, RoundedCornerShape(2.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(26.dp)
                                .background(NihonRedLight)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .border(0.7.dp, NihonRedLight, RoundedCornerShape(1.dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.6f)
                                        .height(3.dp)
                                        .background(TextSecondary.copy(alpha = 0.6f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(GoldAccent)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.45f)
                                    .height(6.dp)
                                    .border(0.7.dp, NihonRedLight, RoundedCornerShape(1.dp))
                            )
                        }
                    }
                }

                NihonlishUiStyle.SHOJI_GLASS -> {
                    val wood = shojiWoodFrame()
                    val sun = shojiSunGlow()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(InkDark)
                            .border(1.6.dp, wood, RoundedCornerShape(4.dp))
                            .drawBehind {
                                drawRect(Brush.linearGradient(listOf(sun, Color.Transparent)))
                                val lColor = wood.copy(alpha = 0.42f)
                                drawLine(lColor, Offset(size.width * 0.33f, 0f), Offset(size.width * 0.33f, size.height), strokeWidth = 0.9.dp.toPx())
                                drawLine(lColor, Offset(size.width * 0.67f, 0f), Offset(size.width * 0.67f, size.height), strokeWidth = 0.9.dp.toPx())
                                drawLine(lColor, Offset(0f, size.height * 0.52f), Offset(size.width, size.height * 0.52f), strokeWidth = 0.9.dp.toPx())
                            }
                            .padding(5.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .height(3.5.dp)
                                    .background(wood.copy(alpha = 0.65f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .background(GoldAccent)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.48f)
                                    .height(6.dp)
                                    .background(NihonRedLight)
                                    .border(0.9.dp, wood)
                            )
                        }
                    }
                }

                NihonlishUiStyle.MANGA_INK -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                val o = 2.5.dp.toPx()
                                drawRect(
                                    color = ink,
                                    topLeft = Offset(o, o),
                                    size = Size(size.width - o, size.height - o)
                                )
                            }
                            .padding(end = 2.5.dp, bottom = 2.5.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(InkDark)
                                .border(1.5.dp, ink)
                                .padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .height(4.dp)
                                    .background(ink)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .background(GoldAccent)
                                    .border(1.dp, ink)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.5f)
                                    .height(7.dp)
                                    .background(NihonRedLight)
                                    .border(1.dp, ink)
                            )
                        }
                    }
                }

                NihonlishUiStyle.ZEN_MINIMAL -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .background(InkDark)
                            .border(0.5.dp, CardBorder.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                            .padding(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.5f)
                                .height(3.dp)
                                .background(TextSecondary.copy(alpha = 0.45f))
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.7f)
                                    .height(1.8.dp)
                                    .background(GoldAccent)
                            )
                            Box(
                                modifier = Modifier
                                    .size(4.5.dp)
                                    .clip(CircleShape)
                                    .background(GoldAccent)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.4f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .border(0.6.dp, NihonRedLight, RoundedCornerShape(4.dp))
                        )
                    }
                }

                NihonlishUiStyle.WAGASHI_SOFT -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(InkDark)
                            .border(1.2.dp, SakuraPink.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.6f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(SakuraPink.copy(alpha = 0.65f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(GoldAccent.copy(alpha = 0.85f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(NihonRedLight)
                        )
                    }
                }

                NihonlishUiStyle.SHIBUYA_NEON -> {
                    val neonShape = CutCornerShape(topStart = 7.dp, bottomEnd = 7.dp, topEnd = 2.dp, bottomStart = 2.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(neonShape)
                            .background(InkDark)
                            .border(1.2.dp, Brush.linearGradient(listOf(neon1, neon2)), neonShape)
                            .padding(5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.6f)
                                .height(3.5.dp)
                                .background(neon1)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(Brush.horizontalGradient(listOf(neon1, neon2)))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.52f)
                                .height(7.dp)
                                .clip(CutCornerShape(3.dp))
                                .background(neon2.copy(alpha = 0.8f))
                        )
                    }
                }
            }

            // Mini bottom bar silhouette
            when (style) {
                NihonlishUiStyle.CLASSIC -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .background(InkDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(NihonRedLight)
                        )
                    }
                }

                NihonlishUiStyle.PLAYFUL_3D -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(InkDark)
                            .border(1.dp, CardBorder, RoundedCornerShape(999.dp))
                            .height(11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(NihonRedLight)
                        )
                    }
                }

                NihonlishUiStyle.WASHI_EDITORIAL -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(InkDark)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.28f)
                                .height(1.8.dp)
                                .background(NihonRedLight)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(NihonRedLight)
                            )
                        }
                    }
                }

                NihonlishUiStyle.SHOJI_GLASS -> {
                    val wood = shojiWoodFrame()
                    Column(modifier = Modifier.fillMaxWidth().background(InkDark)) {
                        Box(modifier = Modifier.fillMaxWidth().height(1.8.dp).background(wood))
                        Box(
                            modifier = Modifier.fillMaxWidth().height(9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(NihonRedLight)
                                    .border(0.9.dp, wood, RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }

                NihonlishUiStyle.MANGA_INK -> {
                    Column(modifier = Modifier.fillMaxWidth().background(InkDark)) {
                        Box(modifier = Modifier.fillMaxWidth().height(1.6.dp).background(ink))
                        Box(
                            modifier = Modifier.fillMaxWidth().height(9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(NihonRedLight)
                                    .border(1.dp, ink)
                            )
                        }
                    }
                }

                NihonlishUiStyle.ZEN_MINIMAL -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().background(InkDark),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f), thickness = 0.5.dp)
                        Box(
                            modifier = Modifier.fillMaxWidth().height(9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(NihonRedLight)
                            )
                        }
                    }
                }

                NihonlishUiStyle.WAGASHI_SOFT -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(InkDark)
                            .border(1.dp, SakuraPink.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                            .height(11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(SakuraPink)
                        )
                    }
                }

                NihonlishUiStyle.SHIBUYA_NEON -> {
                    Column(modifier = Modifier.fillMaxWidth().background(InkDark)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.5.dp)
                                .background(Brush.horizontalGradient(listOf(neon1, neon2)))
                        )
                        Box(
                            modifier = Modifier.fillMaxWidth().height(9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CutCornerShape(2.dp))
                                    .background(neon1)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UiStylePickerDialog(
    onDismiss: () -> Unit,
    onOpenShop: (() -> Unit)? = null
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        NihonStyleCard(
            large = true,
            borderColor = GoldAccent.copy(alpha = 0.55f),
            accentStripeColor = NihonRedLight,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NihonStyleSectionHeader(
                    title = "Phong cách giao diện",
                    jpCaption = "様式"
                )

                UiStylePickerSection(
                    selectedStyle = NihonlishThemeState.uiStyle,
                    onSelectStyle = { style ->
                        NihonlishThemeState.setUiStyle(context, style)
                        SoundEffectManager.playButtonClickSound()
                    },
                    onOpenShop = if (onOpenShop != null) {
                        {
                            onDismiss()
                            onOpenShop()
                        }
                    } else null
                )

                HorizontalDivider(color = CardBorder, thickness = 0.7.dp)

                // Quick Light/Dark mode toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isDark = NihonlishThemeState.isDarkMode
                    Surface(
                        shape = nihonStyleShape(false),
                        color = if (!isDark) GoldAccent.copy(alpha = 0.2f) else InkMedium,
                        border = BorderStroke(if (!isDark) 1.4.dp else 0.8.dp, if (!isDark) GoldAccent else CardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(nihonStyleShape(false))
                            .clickable {
                                NihonlishThemeState.setDarkMode(context, false)
                                SoundEffectManager.playButtonClickSound()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LightMode,
                                contentDescription = null,
                                tint = if (!isDark) GoldAccent else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Giấy Washi",
                                color = if (!isDark) GoldAccent else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        shape = nihonStyleShape(false),
                        color = if (isDark) GoldAccent.copy(alpha = 0.2f) else InkMedium,
                        border = BorderStroke(if (isDark) 1.4.dp else 0.8.dp, if (isDark) GoldAccent else CardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(nihonStyleShape(false))
                            .clickable {
                                NihonlishThemeState.setDarkMode(context, true)
                                SoundEffectManager.playButtonClickSound()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.DarkMode,
                                contentDescription = null,
                                tint = if (isDark) GoldAccent else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Đêm Kyoto",
                                color = if (isDark) GoldAccent else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                NihonStyleButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = NihonRedLight,
                    contentColor = OnAccentLight
                ) {
                    Text("Xong", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}
