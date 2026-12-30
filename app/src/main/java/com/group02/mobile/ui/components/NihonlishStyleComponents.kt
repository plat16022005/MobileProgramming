package com.group02.mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager

fun nihonStyleCornerRadius(large: Boolean = false): Dp = when (NihonlishThemeState.uiStyle) {
    NihonlishUiStyle.CLASSIC -> if (large) 20.dp else 16.dp
    NihonlishUiStyle.PLAYFUL_3D -> if (large) 24.dp else 20.dp
    NihonlishUiStyle.WASHI_EDITORIAL -> if (large) 6.dp else 4.dp
}

fun nihonStyleShape(large: Boolean = false): Shape =
    RoundedCornerShape(nihonStyleCornerRadius(large))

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

    when (style) {
        NihonlishUiStyle.CLASSIC -> {
            val clickableModifier = if (onClick != null) {
                Modifier.clickable(onClick = onClick)
            } else Modifier
            Surface(
                shape = shape,
                color = containerColor,
                border = BorderStroke(1.dp, effectiveBorder),
                shadowElevation = if (hasWp) 5.dp else 2.dp,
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
                modifier = modifier
                    .clip(shape)
                    .background(effectiveLedge, shape)
                    .then(clickableModifier)
            ) {
                Surface(
                    shape = shape,
                    color = containerColor,
                    border = BorderStroke(2.dp, borderColor),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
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
                color = containerColor,
                border = BorderStroke(if (hasWp) 1.dp else 0.8.dp, effectiveBorder),
                shadowElevation = if (hasWp) 2.5.dp else 0.dp,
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
                        .fillMaxWidth()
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
                        .fillMaxWidth()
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
    }
}

@Composable
fun UiStylePickerSection(
    selectedStyle: NihonlishUiStyle,
    onSelectStyle: (NihonlishUiStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NihonlishUiStyle.entries.forEach { style ->
                val isSelected = selectedStyle == style
                val borderCol = if (isSelected) NihonRedLight else CardBorder
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) NihonRedLight.copy(alpha = 0.08f) else InkMedium,
                    border = BorderStroke(if (isSelected) 1.8.dp else 0.9.dp, borderCol),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectStyle(style) }
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            UiStyleMiniPreview(
                                style = style,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(NihonRedLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Đang chọn",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = style.titleVi,
                            color = if (isSelected) NihonRedLight else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Text(
            text = selectedStyle.subtitleVi,
            color = TextSecondary,
            fontSize = 11.sp,
            fontFamily = NotoSansJP
        )
    }
}

@Composable
private fun UiStyleMiniPreview(
    style: NihonlishUiStyle,
    modifier: Modifier = Modifier
) {
    val frameShape = when (style) {
        NihonlishUiStyle.CLASSIC -> RoundedCornerShape(10.dp)
        NihonlishUiStyle.PLAYFUL_3D -> RoundedCornerShape(12.dp)
        NihonlishUiStyle.WASHI_EDITORIAL -> RoundedCornerShape(3.dp)
    }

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
            }
        }
    }
}

@Composable
fun UiStylePickerDialog(
    onDismiss: () -> Unit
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
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    }
                )

                HorizontalDivider(color = CardBorder, thickness = 0.7.dp)

                // Quick Light/Dark mode toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isDark = NihonlishThemeState.isDarkMode
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (!isDark) GoldAccent.copy(alpha = 0.2f) else InkMedium,
                        border = BorderStroke(if (!isDark) 1.4.dp else 0.8.dp, if (!isDark) GoldAccent else CardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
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
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) GoldAccent.copy(alpha = 0.2f) else InkMedium,
                        border = BorderStroke(if (isDark) 1.4.dp else 0.8.dp, if (isDark) GoldAccent else CardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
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
