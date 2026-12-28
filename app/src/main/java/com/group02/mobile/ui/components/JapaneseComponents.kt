package com.group02.mobile.ui.components

import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.PathParser
import com.group02.mobile.data.model.content.FuriganaSegment
import com.group02.mobile.data.model.content.KanjiStrokeData
import com.group02.mobile.data.model.content.PitchAccent
import com.group02.mobile.data.model.content.SentenceItem
import com.group02.mobile.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Color-coded compact JLPT badge pill.
 */
@Composable
fun JlptBadge(
    level: String,
    modifier: Modifier = Modifier
) {
    val bg = when (level.uppercase()) {
        "N5" -> Color(0xFF52B788)
        "N4" -> Color(0xFF5BA4CF)
        "N3" -> Color(0xFFD4845A)
        "N2" -> Color(0xFF9B72CF)
        "N1" -> Color(0xFFE57373)
        else -> TextHint
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, bg.copy(alpha = 0.7f))
    ) {
        Text(
            text = level.uppercase(),
            color = bg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = NotoSansJP,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

/**
 * Renders Japanese text with centered ruby furigana above Kanji segments.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FuriganaText(
    segments: List<FuriganaSegment>,
    fallbackText: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 32.sp,
    rubyFontSize: TextUnit = 13.sp,
    color: Color = TextPrimary,
    rubyColor: Color = SakuraPink,
    fontWeight: FontWeight = FontWeight.Bold
) {
    if (segments.isEmpty()) {
        Text(
            text = fallbackText,
            fontSize = fontSize,
            color = color,
            fontWeight = fontWeight,
            fontFamily = NotoSansJP,
            modifier = modifier
        )
        return
    }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.Bottom
    ) {
        segments.forEach { seg ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = seg.rt ?: " ",
                    fontSize = rubyFontSize,
                    color = if (seg.rt != null) rubyColor else Color.Transparent,
                    fontFamily = NotoSansJP,
                    lineHeight = rubyFontSize * 1.15f,
                    maxLines = 1
                )
                Text(
                    text = seg.ruby,
                    fontSize = fontSize,
                    color = color,
                    fontWeight = fontWeight,
                    fontFamily = NotoSansJP,
                    lineHeight = fontSize * 1.1f,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Splits Japanese kana into approximate mora units (combining small kana ゃゅょぁぃぅぇぉャュョァィゥェォ).
 */
private fun splitIntoMorae(kana: String): List<String> {
    val smallSet = setOf('ゃ', 'ゅ', 'ょ', 'ぁ', 'ぃ', 'ぅ', 'ぇ', 'ぉ', 'ャ', 'ュ', 'ョ', 'ァ', 'ィ', 'ゥ', 'ェ', 'ォ')
    val out = mutableListOf<String>()
    for (ch in kana) {
        if (ch in smallSet && out.isNotEmpty()) {
            out[out.lastIndex] = out.last() + ch
        } else {
            out.add(ch.toString())
        }
    }
    return out
}

/**
 * Computes Tokyo pitch height (true = High, false = Low) for each mora index.
 */
private fun computePitchHeights(moraCount: Int, dropPos: Int): List<Boolean> {
    if (moraCount <= 0) return emptyList()
    return List(moraCount) { idx ->
        val mora1 = idx + 1
        when {
            dropPos == 0 -> mora1 != 1 // Heiban: L H H H...
            dropPos == 1 -> mora1 == 1 // Atamadaka: H L L L...
            else -> mora1 in 2..dropPos // Nakadaka / Odaka: L H ... H L ...
        }
    }
}

/**
 * Interactive Tokyo Pitch-Accent contour chart using Compose Canvas.
 */
@Composable
fun PitchAccentVisualizer(
    kana: String,
    pitch: PitchAccent,
    modifier: Modifier = Modifier
) {
    val morae = remember(kana) { splitIntoMorae(kana) }
    val dropPos = pitch.positions.firstOrNull() ?: return
    if (morae.isEmpty()) return
    val heights = remember(morae.size, dropPos) { computePitchHeights(morae.size, dropPos) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Trọng âm phát âm",
                color = SakuraPink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NotoSansJP
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = GoldAccent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = pitch.patternLabelVi(),
                    color = GoldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val itemWidthDp = 42.dp
        val chartHeightDp = 44.dp
        // Draw contour + dots above mora labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .width(itemWidthDp * morae.size)
                    .height(chartHeightDp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stepX = size.width / morae.size
                    val highY = size.height * 0.28f
                    val lowY = size.height * 0.78f
                    val points = heights.mapIndexed { i, isHigh ->
                        Offset(x = stepX * i + stepX / 2f, y = if (isHigh) highY else lowY)
                    }
                    // Lines
                    for (i in 0 until points.lastIndex) {
                        drawLine(
                            color = SakuraPink,
                            start = points[i],
                            end = points[i + 1],
                            strokeWidth = 5f,
                            cap = StrokeCap.Round
                        )
                    }
                    // Dots
                    points.forEachIndexed { i, pt ->
                        val isDrop = dropPos > 0 && (i + 1) == dropPos
                        drawCircle(
                            color = if (isDrop) NihonRedLight else SakuraPink,
                            radius = if (isDrop) 11f else 9f,
                            center = pt
                        )
                        drawCircle(
                            color = InkDark,
                            radius = 4f,
                            center = pt
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.width(itemWidthDp * morae.size),
            horizontalArrangement = Arrangement.Start
        ) {
            morae.forEachIndexed { i, mora ->
                val isDrop = dropPos > 0 && (i + 1) == dropPos
                Text(
                    text = if (isDrop) "$mora↓" else mora,
                    modifier = Modifier.width(itemWidthDp),
                    textAlign = TextAlign.Center,
                    color = if (isDrop) NihonRedLight else TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = if (isDrop) FontWeight.Bold else FontWeight.Medium,
                    fontFamily = NotoSansJP
                )
            }
        }
    }
}

/**
 * Interactive animated KanjiVG stroke-order player (`viewBox="0 0 109 109"`).
 */
@Composable
fun StrokeOrderPlayer(
    strokeData: KanjiStrokeData,
    modifier: Modifier = Modifier
) {
    val parsedPaths = remember(strokeData.paths) {
        strokeData.paths.mapNotNull { d ->
            runCatching { PathParser.createPathFromPathData(d) }.getOrNull()
        }
    }
    if (parsedPaths.isEmpty()) return

    var isPlaying by remember(strokeData.character) { mutableStateOf(false) }
    var currentStroke by remember(strokeData.character) { mutableIntStateOf(parsedPaths.size - 1) }
    var speedMultiplier by remember { mutableFloatStateOf(1f) }
    val strokeProgress = remember(strokeData.character) { Animatable(1f) }

    LaunchedEffect(isPlaying, strokeData.character, speedMultiplier) {
        if (!isPlaying) return@LaunchedEffect
        // If already at the end, restart from stroke 0
        val startIndex = if (currentStroke >= parsedPaths.lastIndex && strokeProgress.value >= 0.99f) 0 else currentStroke
        for (i in startIndex until parsedPaths.size) {
            currentStroke = i
            strokeProgress.snapTo(0f)
            val durationMs = (560f / speedMultiplier).toInt().coerceIn(220, 1100)
            strokeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
            )
            delay((150f / speedMultiplier).toLong().coerceIn(60L, 300L))
        }
        isPlaying = false
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = InkDark),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Thứ tự nét viết",
                    color = SakuraPink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = InkLight
                ) {
                    Text(
                        text = "Nét ${currentStroke + 1} / ${parsedPaths.size}",
                        color = GoldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .size(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(InkMedium)
                    .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                    .padding(10.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val scale = minOf(size.width, size.height) / 109f
                    val matrix = Matrix().apply { setScale(scale, scale) }

                    // Dashed 田 crosshair grid
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    drawLine(
                        color = CardBorder,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width / 2f, size.height),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )
                    drawLine(
                        color = CardBorder,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )

                    val scaledPaths = parsedPaths.map { src ->
                        AndroidPath(src).also { it.transform(matrix) }
                    }

                    // 1. Ghost guide for all strokes
                    scaledPaths.forEach { sp ->
                        drawPath(
                            path = sp.asComposePath(),
                            color = TextHint.copy(alpha = 0.25f),
                            style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    // 2. Completed strokes before currentStroke
                    for (i in 0 until currentStroke.coerceAtMost(scaledPaths.size)) {
                        drawPath(
                            path = scaledPaths[i].asComposePath(),
                            color = TextPrimary,
                            style = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    // 3. Active stroke animated progressively
                    if (currentStroke in scaledPaths.indices) {
                        val activePath = scaledPaths[currentStroke]
                        val pm = PathMeasure(activePath, false)
                        val segment = AndroidPath()
                        val stopD = pm.length * strokeProgress.value.coerceIn(0f, 1f)
                        if (stopD > 0f) {
                            pm.getSegment(0f, stopD, segment, true)
                            drawPath(
                                path = segment.asComposePath(),
                                color = if (isPlaying) NihonRedLight else SakuraPink,
                                style = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        isPlaying = false
                        currentStroke = 0
                    }
                ) {
                    Icon(Icons.Default.Replay, contentDescription = "Viết lại", tint = TextSecondary)
                }
                IconButton(
                    onClick = {
                        isPlaying = false
                        currentStroke = (currentStroke - 1).coerceAtLeast(0)
                    },
                    enabled = currentStroke > 0
                ) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Nét trước", tint = TextPrimary)
                }
                FilledIconButton(
                    onClick = { isPlaying = !isPlaying },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = NihonRedLight,
                        contentColor = TextPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Tạm dừng" else "Phát nét viết"
                    )
                }
                IconButton(
                    onClick = {
                        isPlaying = false
                        currentStroke = (currentStroke + 1).coerceAtMost(parsedPaths.lastIndex)
                    },
                    enabled = currentStroke < parsedPaths.lastIndex
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Nét sau", tint = TextPrimary)
                }
                TextButton(
                    onClick = {
                        speedMultiplier = when {
                            speedMultiplier < 0.9f -> 1f
                            speedMultiplier < 1.2f -> 1.5f
                            else -> 0.7f
                        }
                    }
                ) {
                    val label = if (speedMultiplier == 1f) "1x" else "${speedMultiplier}x"
                    Text(label, color = SakuraPink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

/**
 * Bilingual example sentence card with expandable vocabulary chips (tap any word -> WordDetail).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SentenceWithVocabCard(
    sentence: SentenceItem,
    onSpeak: () -> Unit,
    onWordClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = InkMedium
) {
    var expanded by remember(sentence.id) { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sentence.japanese,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontFamily = NotoSansJP,
                        lineHeight = 22.sp
                    )
                    if (sentence.vietnamese.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = sentence.vietnamese,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
                IconButton(onClick = onSpeak) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Nghe ví dụ",
                        tint = SakuraPink
                    )
                }
            }

            if (sentence.words.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .padding(vertical = 2.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Từ trong câu (${sentence.words.size})",
                        color = GoldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = NotoSansJP
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                AnimatedVisibility(visible = expanded) {
                    FlowRow(
                        modifier = Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sentence.words.forEach { ws ->
                            val shortMeaning = ws.meaningsVi.substringBefore(";").trim()
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = InkDark,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.clickable {
                                    if (ws.id.isNotBlank()) onWordClick(ws.id)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = ws.displayText,
                                        color = SakuraPink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP
                                    )
                                    if (shortMeaning.isNotBlank()) {
                                        Text(
                                            text = "· $shortMeaning",
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 130.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
