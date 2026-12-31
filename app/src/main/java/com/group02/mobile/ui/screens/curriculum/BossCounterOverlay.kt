package com.group02.mobile.ui.screens.curriculum

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.digitalink.Ink
import com.group02.mobile.data.model.content.UnitCounterChallenge
import com.group02.mobile.ui.components.JapaneseSpeechMatcher
import com.group02.mobile.ui.components.NihonStyleBadge
import com.group02.mobile.ui.components.NihonStyleButton
import com.group02.mobile.ui.components.NihonStyleCard
import com.group02.mobile.ui.components.NihonStyleIconButton
import com.group02.mobile.ui.components.NihonStyleOutlinedButton
import com.group02.mobile.ui.components.NihonStyleProgressBar
import com.group02.mobile.ui.components.nihonStyleShape
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.DigitalInkManager
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.SpeechToTextManager
import com.group02.mobile.utils.TtsManager
import kotlinx.coroutines.delay
import kotlin.math.ceil

@Composable
fun BossCounterAttackOverlay(
    boss: ChapterBossMeta,
    challenge: UnitCounterChallenge,
    alternateChallenge: UnitCounterChallenge?,
    incomingBonusDmg: Int,
    onResolve: (CounterOutcome) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeChallenge by remember(challenge) { mutableStateOf(challenge) }
    var usedHint by remember(challenge) { mutableStateOf(false) }
    var resolved by remember(challenge) { mutableStateOf(false) }

    val totalDurationMs = if (activeChallenge is UnitCounterChallenge.DrawCharacter) 28_000L else 22_000L
    var remainingMs by remember(challenge, activeChallenge) { mutableLongStateOf(totalDurationMs) }
    var feedbackText by remember(challenge, activeChallenge) { mutableStateOf<String?>(null) }

    // Drawing state (reset whenever activeChallenge changes)
    val completedStrokes = remember(challenge, activeChallenge) { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember(challenge, activeChallenge) { mutableStateOf<List<Offset>>(emptyList()) }
    var inkBuilder by remember(challenge, activeChallenge) { mutableStateOf(Ink.builder()) }
    var strokeBuilder by remember(challenge, activeChallenge) { mutableStateOf(Ink.Stroke.builder()) }
    var isCheckingInk by remember(challenge, activeChallenge) { mutableStateOf(false) }

    // Speech state
    val sttManager = remember(context) { SpeechToTextManager(context) }
    var isListening by remember(challenge, activeChallenge) { mutableStateOf(false) }
    var partialSpoken by remember(challenge, activeChallenge) { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose {
            sttManager.destroy()
        }
    }

    fun finish(outcome: CounterOutcome) {
        if (resolved) return
        resolved = true
        sttManager.stopListening()
        isListening = false
        onResolve(outcome)
    }

    val startSpeaking: (UnitCounterChallenge.SpeakKaiwa) -> Unit = { ch ->
        if (!resolved) {
            feedbackText = null
            partialSpoken = ""
            isListening = true
            val acceptedTargets = listOfNotNull(
                ch.jp.takeIf { it.isNotBlank() },
                ch.kana.takeIf { it.isNotBlank() },
                ch.romaji.takeIf { it.isNotBlank() }
            )
            val threshold = (JapaneseSpeechMatcher.passThresholdFor(acceptedTargets) - 8).coerceAtLeast(75)
            sttManager.startListening(
                languageTag = "ja-JP",
                shortUtterance = ch.jp.length <= 6,
                onPartialResult = { text -> partialSpoken = text },
                onAllResults = { texts ->
                    isListening = false
                    if (resolved) return@startListening
                    val matchScore = JapaneseSpeechMatcher.scoreMatch(texts, acceptedTargets)
                    if (matchScore >= threshold) {
                        finish(if (usedHint) CounterOutcome.HINT_GUARD else CounterOutcome.PERFECT_COUNTER)
                    } else {
                        val heard = texts.firstOrNull().orEmpty()
                        feedbackText = if (heard.isNotBlank()) {
                            "Nghe được: \"$heard\" · Thử đọc lại rõ hơn!"
                        } else {
                            "Chưa nghe rõ · Hãy thử nói lại!"
                        }
                    }
                },
                onResult = { /* handled in onAllResults */ },
                onError = { err ->
                    isListening = false
                    if (!resolved) feedbackText = err
                }
            )
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val ch = activeChallenge as? UnitCounterChallenge.SpeakKaiwa ?: return@rememberLauncherForActivityResult
        if (granted) {
            startSpeaking(ch)
        } else {
            feedbackText = "Cần quyền Micro để phản đòn bằng giọng nói."
        }
    }

    LaunchedEffect(challenge, activeChallenge, resolved) {
        if (resolved) return@LaunchedEffect
        while (remainingMs > 0L && !resolved) {
            delay(100L)
            if (!isListening && !isCheckingInk) {
                remainingMs = (remainingMs - 100L).coerceAtLeast(0L)
            }
        }
        if (remainingMs <= 0L && !resolved) {
            finish(CounterOutcome.FAILED)
        }
    }

    val urgent = remainingMs <= 6_000L
    val timerSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(0)
    val timerColor = if (urgent) ErrorRed else GoldAccent
    val progress = (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)

    NihonStyleCard(
        large = true,
        containerColor = InkDarkSolid,
        borderColor = if (urgent) ErrorRed else GoldAccent,
        accentStripeColor = NihonRedLight,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Urgent Header & Countdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    NihonStyleBadge(text = "PHẢN ĐÒN", accent = NihonRedLight)
                    Text(
                        text = "${boss.skillNameVi} (-$incomingBonusDmg HP)",
                        color = ErrorRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                NihonStyleBadge(text = "${timerSec}s", accent = timerColor)
            }

            NihonStyleProgressBar(
                progress = progress,
                color = timerColor,
                trackColor = InkLight,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = nihonStyleShape(false),
                color = (if (usedHint) WarningOrange else SuccessGreen).copy(alpha = 0.12f),
                border = BorderStroke(
                    0.8.dp,
                    (if (usedHint) WarningOrange else SuccessGreen).copy(alpha = 0.48f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (usedHint) {
                        "Đã dùng gợi ý: Giảm 50% sát thương chiêu Boss"
                    } else {
                        "Không gợi ý: Chặn 100% chiêu + Phản công thường"
                    },
                    color = if (usedHint) WarningOrange else SuccessGreen,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // 2. Challenge Body
            when (val ch = activeChallenge) {
                is UnitCounterChallenge.DrawCharacter -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (ch.isKana) "Vẽ Kana:" else "Vẽ Kanji:",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = ch.hanViet,
                                color = GoldAccent,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = NotoSansJP
                            )
                        }
                        Text(
                            text = ch.meaningVi,
                            color = TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (usedHint) {
                            val hintLine = buildString {
                                ch.strokeCount?.let { append("$it nét") }
                                if (ch.radicals.isNotEmpty()) {
                                    if (isNotEmpty()) append(" · ")
                                    append("Bộ: ${ch.radicals.joinToString(" + ")}")
                                }
                            }
                            if (hintLine.isNotEmpty()) {
                                NihonStyleBadge(text = hintLine, accent = WarningOrange)
                            }
                        }
                    }

                    // Interactive Drawing Pad
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(InkBlackSolid)
                            .border(1.4.dp, if (usedHint) WarningOrange.copy(alpha = 0.65f) else CardBorder, RoundedCornerShape(14.dp))
                            .pointerInput(challenge, activeChallenge, resolved) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        if (resolved) return@detectDragGestures
                                        currentStroke = listOf(offset)
                                        strokeBuilder = Ink.Stroke.builder()
                                        strokeBuilder.addPoint(Ink.Point.create(offset.x, offset.y))
                                        feedbackText = null
                                    },
                                    onDrag = { change, _ ->
                                        if (resolved) return@detectDragGestures
                                        change.consume()
                                        val pt = change.position
                                        currentStroke = currentStroke + pt
                                        strokeBuilder.addPoint(Ink.Point.create(pt.x, pt.y))
                                    },
                                    onDragEnd = {
                                        if (resolved) return@detectDragGestures
                                        if (currentStroke.isNotEmpty()) {
                                            completedStrokes.add(currentStroke)
                                            inkBuilder.addStroke(strokeBuilder.build())
                                            currentStroke = emptyList()
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // Subtle crosshair guide lines
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val guideColor = CardBorder.copy(alpha = 0.35f)
                            drawLine(
                                color = guideColor,
                                start = Offset(size.width / 2f, 10.dp.toPx()),
                                end = Offset(size.width / 2f, size.height - 10.dp.toPx()),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                color = guideColor,
                                start = Offset(10.dp.toPx(), size.height / 2f),
                                end = Offset(size.width - 10.dp.toPx(), size.height / 2f),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // Translucent trace watermark ONLY after user taps Hint
                        if (usedHint) {
                            Text(
                                text = ch.targetChar,
                                fontSize = 112.sp,
                                color = GoldAccent.copy(alpha = 0.24f),
                                fontWeight = FontWeight.Normal,
                                fontFamily = NotoSansJP
                            )
                        }

                        // Rendered user strokes
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val drawSingleStroke: (List<Offset>) -> Unit = { pts ->
                                if (pts.size == 1) {
                                    drawCircle(
                                        color = TextPrimary,
                                        radius = 4.dp.toPx(),
                                        center = pts.first()
                                    )
                                } else if (pts.size > 1) {
                                    val path = Path().apply {
                                        moveTo(pts.first().x, pts.first().y)
                                        for (i in 1 until pts.size) {
                                            lineTo(pts[i].x, pts[i].y)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = TextPrimary,
                                        style = Stroke(
                                            width = 7.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                            completedStrokes.forEach(drawSingleStroke)
                            if (currentStroke.isNotEmpty()) drawSingleStroke(currentStroke)
                        }

                        if (completedStrokes.isEmpty() && currentStroke.isEmpty() && !usedHint) {
                            Text(
                                text = "Vẽ nét chữ bằng ngón tay tại đây",
                                color = TextHint,
                                fontSize = 12.sp,
                                fontFamily = NotoSansJP
                            )
                        }
                    }

                    if (!feedbackText.isNullOrBlank()) {
                        Text(
                            text = feedbackText.orEmpty(),
                            color = ErrorRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NihonStyleOutlinedButton(
                            onClick = {
                                completedStrokes.clear()
                                currentStroke = emptyList()
                                inkBuilder = Ink.builder()
                                strokeBuilder = Ink.Stroke.builder()
                                feedbackText = null
                            },
                            borderColor = CardBorder,
                            contentColor = TextPrimary,
                            containerColor = InkMedium,
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Xóa nét", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        NihonStyleButton(
                            onClick = {
                                if (isCheckingInk || resolved) return@NihonStyleButton
                                val strokeCount = completedStrokes.size
                                if (strokeCount == 0) {
                                    feedbackText = "Hãy vẽ chữ trước khi phản đòn!"
                                    return@NihonStyleButton
                                }
                                if ((ch.strokeCount ?: 1) >= 3 && strokeCount < 2) {
                                    feedbackText = "Cần vẽ đủ nét hơn nhé!"
                                    return@NihonStyleButton
                                }
                                if (!DigitalInkManager.isReady()) {
                                    feedbackText = "Bộ nhận diện chữ đang tải, vui lòng đổi sang Nói hoặc chờ giây lát."
                                    return@NihonStyleButton
                                }
                                isCheckingInk = true
                                val ink = inkBuilder.build()
                                DigitalInkManager.recognizeTopCandidates(ink, maxCandidates = 5) { candidates ->
                                    isCheckingInk = false
                                    if (resolved) return@recognizeTopCandidates
                                    val matched = candidates.take(3).any { it.contains(ch.targetChar) }
                                    if (matched) {
                                        finish(if (usedHint) CounterOutcome.HINT_GUARD else CounterOutcome.PERFECT_COUNTER)
                                    } else {
                                        val top = candidates.firstOrNull().orEmpty()
                                        feedbackText = if (top.isNotBlank()) {
                                            "Nhận diện ra \"$top\" · Thử vẽ lại nhanh!"
                                        } else {
                                            "Chưa nhận diện được · Thử vẽ rõ nét hơn!"
                                        }
                                    }
                                }
                            },
                            containerColor = NihonRedLight,
                            contentColor = OnAccentLight,
                            enabled = !isCheckingInk,
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Text(
                                text = if (isCheckingInk) "Đang kiểm tra..." else "Phản đòn!",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                is UnitCounterChallenge.SpeakKaiwa -> {
                    Surface(
                        shape = nihonStyleShape(false),
                        color = InkMedium,
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Đọc to câu hội thoại trong Chương:",
                                color = TextSecondary,
                                fontSize = 11.5.sp,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = ch.jp,
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = NotoSansJP,
                                textAlign = TextAlign.Center,
                                lineHeight = 24.sp
                            )
                            if (ch.vi.isNotBlank()) {
                                Text(
                                    text = ch.vi,
                                    color = SakuraPink,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (usedHint) {
                        Surface(
                            shape = nihonStyleShape(false),
                            color = WarningOrange.copy(alpha = 0.12f),
                            border = BorderStroke(0.9.dp, WarningOrange.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (ch.kana.isNotBlank()) {
                                        Text(
                                            text = ch.kana,
                                            color = GoldAccent,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NotoSansJP
                                        )
                                    }
                                    if (ch.romaji.isNotBlank()) {
                                        Text(
                                            text = ch.romaji,
                                            color = TextSecondary,
                                            fontSize = 11.5.sp,
                                            fontFamily = NotoSansJP
                                        )
                                    }
                                }
                                NihonStyleIconButton(
                                    onClick = { TtsManager.speak(context, ch.jp, ch.romaji, 0.9f) },
                                    size = 36.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Nghe mẫu",
                                        tint = GoldAccent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (partialSpoken.isNotBlank()) {
                        Text(
                            text = "Đang nghe: \"$partialSpoken\"",
                            color = GoldAccent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (!feedbackText.isNullOrBlank()) {
                        Text(
                            text = feedbackText.orEmpty(),
                            color = ErrorRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    NihonStyleButton(
                        onClick = {
                            if (isListening) {
                                sttManager.stopListening()
                                isListening = false
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    startSpeaking(ch)
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        containerColor = if (isListening) ErrorRed else NihonRedLight,
                        contentColor = OnAccentLight,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isListening) "Đang nghe... (Chạm để dừng)" else "Nhấn để nói phản đòn",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // 3. Footer Controls (Hint / Switch / Skip)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!usedHint) {
                    NihonStyleOutlinedButton(
                        onClick = {
                            usedHint = true
                            SoundEffectManager.playSelectSound()
                            val speakCh = activeChallenge as? UnitCounterChallenge.SpeakKaiwa
                            if (speakCh != null) {
                                TtsManager.speak(context, speakCh.jp, speakCh.romaji, 0.9f)
                            }
                        },
                        borderColor = GoldAccent,
                        contentColor = GoldAccent,
                        containerColor = InkDarkSolid,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Gợi ý (-50%)", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                if (alternateChallenge != null && !usedHint) {
                    val switchLabel = if (alternateChallenge is UnitCounterChallenge.DrawCharacter) {
                        "Đổi sang Vẽ"
                    } else {
                        "Đổi sang Nói"
                    }
                    NihonStyleOutlinedButton(
                        onClick = {
                            sttManager.stopListening()
                            isListening = false
                            activeChallenge = alternateChallenge
                            feedbackText = null
                            SoundEffectManager.playButtonClickSound()
                        },
                        borderColor = SakuraPink.copy(alpha = 0.65f),
                        contentColor = SakuraPink,
                        containerColor = InkDarkSolid,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(switchLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                NihonStyleOutlinedButton(
                    onClick = { finish(CounterOutcome.FAILED) },
                    borderColor = CardBorder,
                    contentColor = TextSecondary,
                    containerColor = InkMedium,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Bỏ qua", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}
