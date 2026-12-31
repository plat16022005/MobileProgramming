package com.group02.mobile.ui.screens.alphabet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.digitalink.Ink
import com.group02.mobile.data.model.alphabet.KanaType
import com.group02.mobile.data.model.content.KanaDbInfo
import com.group02.mobile.data.repository.ContentRepository
import com.group02.mobile.data.repository.KanaRepository
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.DigitalInkManager
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.KanaViewModel

private fun buildInkFromStrokes(strokes: List<List<Pair<Float, Float>>>): Ink {
    val builder = Ink.builder()
    for (pts in strokes) {
        if (pts.isEmpty()) continue
        val sb = Ink.Stroke.builder()
        for ((x, y) in pts) {
            sb.addPoint(Ink.Point.create(x, y))
        }
        builder.addStroke(sb.build())
    }
    return builder.build()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WritingPracticeScreen(
    rowId: String,
    kanaType: KanaType,
    viewModel: KanaViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val row = KanaRepository.getRowById(rowId) ?: return
    val currentIndex by viewModel.currentWritingCharIndex.collectAsState()
    val char = row.characters.getOrNull(currentIndex) ?: return
    val targetChar = KanaRepository.getCharacterDisplay(char, kanaType)
    val accent = if (kanaType == KanaType.HIRAGANA) SakuraPink else GoldAccent

    val paths = remember { mutableStateListOf<Path>() }
    val recordedStrokes = remember { mutableStateListOf<List<Pair<Float, Float>>>() }
    var currentPath by remember { mutableStateOf<Path?>(null) }
    var currentPoints by remember { mutableStateOf<MutableList<Pair<Float, Float>>>(mutableListOf()) }

    var showGhostGuide by remember { mutableStateOf(true) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isCorrectFeedback by remember { mutableStateOf(false) }
    val completedInSession = remember { mutableStateListOf<String>() }
    var kanaDbMap by remember { mutableStateOf<Map<String, KanaDbInfo>>(emptyMap()) }

    val clearCanvas: () -> Unit = {
        paths.clear()
        recordedStrokes.clear()
        currentPath = null
        currentPoints = mutableListOf()
        feedbackMessage = null
    }

    LaunchedEffect(Unit) {
        DigitalInkManager.setup("ja")
        TtsManager.init(context)
        SoundEffectManager.init(context)
        kanaDbMap = runCatching { ContentRepository(context).getKanaInfoMap() }.getOrDefault(emptyMap())
    }

    val expectedStrokes = kanaDbMap[targetChar]?.strokeCount ?: 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            NihonStyleTopBar(
                title = "Luyện Viết — ${char.romaji}",
                jpCaption = "書",
                onNavigateBack = {
                    viewModel.resetWritingPractice()
                    onNavigateBack()
                },
                titleContent = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Luyện Viết — ${char.romaji}",
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 18.sp
                        )
                        Text(
                            text = if (expectedStrokes > 0) "Chuẩn: $expectedStrokes nét • Đã vẽ: ${recordedStrokes.size} nét" else "Đã vẽ: ${recordedStrokes.size} nét",
                            color = if (expectedStrokes > 0 && recordedStrokes.size == expectedStrokes) SuccessGreen else GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                actions = {
                    NihonStyleIconButton(
                        onClick = { TtsManager.speak(context, targetChar, char.romaji) },
                        size = 36.dp
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Nghe phát âm",
                            tint = accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Row character pill selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    row.characters.forEachIndexed { idx, ch ->
                        val glyph = KanaRepository.getCharacterDisplay(ch, kanaType)
                        val selected = idx == currentIndex
                        val done = completedInSession.contains(glyph)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) accent else InkDark,
                            border = BorderStroke(
                                1.dp,
                                when {
                                    selected -> accent
                                    done -> SuccessGreen.copy(alpha = 0.7f)
                                    else -> CardBorder
                                }
                            ),
                            modifier = Modifier.clickable {
                                if (idx != currentIndex) {
                                    while (viewModel.currentWritingCharIndex.value < idx) {
                                        viewModel.nextWritingChar(row.characters.size)
                                    }
                                    while (viewModel.currentWritingCharIndex.value > idx) {
                                        viewModel.prevWritingChar()
                                    }
                                    clearCanvas()
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = glyph,
                                    color = if (selected) OnAccent else if (done) SuccessGreen else TextSecondary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                                if (done && !selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Writing Toolbar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InkDarkSolid,
                        border = BorderStroke(
                            width = if (showGhostGuide) 1.5.dp else 1.dp,
                            color = if (showGhostGuide) accent else CardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showGhostGuide = !showGhostGuide }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (showGhostGuide) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = if (showGhostGuide) accent else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Nét mờ",
                                color = if (showGhostGuide) accent else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InkDarkSolid,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = paths.isNotEmpty()) {
                                if (paths.isNotEmpty()) {
                                    paths.removeAt(paths.lastIndex)
                                }
                                if (recordedStrokes.isNotEmpty()) {
                                    recordedStrokes.removeAt(recordedStrokes.lastIndex)
                                }
                                feedbackMessage = null
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = null,
                                tint = if (paths.isNotEmpty()) TextPrimary else TextHint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Hoàn tác",
                                color = if (paths.isNotEmpty()) TextPrimary else TextHint,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = InkDarkSolid,
                        border = BorderStroke(1.dp, NihonRedLight.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { clearCanvas() }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = NihonRedLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Xóa hết",
                                color = NihonRedLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Square Genkoyoshi Writing Canvas with optional Ghost Guide
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .background(InkDarkSolid, RoundedCornerShape(18.dp))
                        .border(1.4.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                        .pointerInput(currentIndex) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentPath = Path().apply {
                                        moveTo(offset.x, offset.y)
                                    }
                                    currentPoints = mutableListOf(offset.x to offset.y)
                                },
                                onDrag = { change, _ ->
                                    val offset = change.position
                                    currentPath?.lineTo(offset.x, offset.y)
                                    currentPoints.add(offset.x to offset.y)
                                    val tempPath = currentPath
                                    currentPath = null
                                    currentPath = tempPath
                                },
                                onDragEnd = {
                                    currentPath?.let { paths.add(it) }
                                    if (currentPoints.isNotEmpty()) {
                                        recordedStrokes.add(currentPoints.toList())
                                    }
                                    currentPath = null
                                    currentPoints = mutableListOf()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    KanaCrosshairGrid(
                        modifier = Modifier.fillMaxSize(),
                        color = CardBorder.copy(alpha = 0.7f)
                    )

                    if (showGhostGuide) {
                        Text(
                            text = targetChar,
                            fontSize = if (targetChar.length > 1) 140.sp else 210.sp,
                            color = accent.copy(alpha = 0.14f),
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val drawPathParams = Stroke(
                            width = 16f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                        paths.forEach { path ->
                            drawPath(
                                path = path,
                                color = accent,
                                style = drawPathParams
                            )
                        }
                        currentPath?.let { path ->
                            drawPath(
                                path = path,
                                color = accent,
                                style = drawPathParams
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Feedback Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val msg = feedbackMessage
                    if (msg != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = InkDarkSolid,
                            border = BorderStroke(
                                1.dp,
                                if (isCorrectFeedback) SuccessGreen else NihonRedLight
                            )
                        ) {
                            Text(
                                text = msg,
                                color = if (isCorrectFeedback) SuccessGreen else NihonRedLight,
                                fontSize = 14.sp,
                                fontFamily = NotoSansJP,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = InkDarkSolid.copy(alpha = 0.90f),
                            border = BorderStroke(0.8.dp, CardBorder)
                        ) {
                            Text(
                                text = "Viết chữ '$targetChar' theo nét mờ rồi nhấn kiểm tra",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        if (recordedStrokes.isEmpty()) {
                            feedbackMessage = "Bạn chưa vẽ nét nào trên khung."
                            isCorrectFeedback = false
                            return@Button
                        }
                        val ink = buildInkFromStrokes(recordedStrokes.toList())
                        DigitalInkManager.recognize(ink) { recognizedText, _ ->
                            isCorrectFeedback = recognizedText == targetChar
                            SoundEffectManager.playSound(isCorrectFeedback)
                            if (isCorrectFeedback) {
                                if (!completedInSession.contains(targetChar)) {
                                    completedInSession.add(targetChar)
                                }
                                KanaProgressStore.markPracticed(context, targetChar)
                                feedbackMessage = "Chính xác! Bạn viết chữ '$targetChar' rất đẹp."
                            } else if (recognizedText.isNotEmpty()) {
                                feedbackMessage = "Hệ thống nhận ra '$recognizedText'. Hãy thử lại nhé."
                            } else {
                                feedbackMessage = "Chưa nhận diện được. Hãy viết to và rõ hơn."
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnAccent)
                ) {
                    Text("Kiểm tra kết quả", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.prevWritingChar()
                            clearCanvas()
                        },
                        enabled = currentIndex > 0,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = InkDarkSolid,
                            contentColor = TextPrimary,
                            disabledContainerColor = InkDarkSolid.copy(alpha = 0.65f),
                            disabledContentColor = TextHint
                        )
                    ) {
                        Text("◀ Trước", fontWeight = FontWeight.Bold)
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = InkDarkSolid.copy(alpha = 0.90f),
                        border = BorderStroke(0.8.dp, CardBorder)
                    ) {
                        Text(
                            text = "${currentIndex + 1} / ${row.characters.size}",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.nextWritingChar(row.characters.size)
                            clearCanvas()
                        },
                        enabled = currentIndex < row.characters.size - 1,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NihonRedLight, contentColor = OnAccentLight)
                    ) {
                        Text("Tiếp ▶", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
