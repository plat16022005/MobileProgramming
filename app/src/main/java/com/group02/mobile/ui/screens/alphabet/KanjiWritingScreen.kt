package com.group02.mobile.ui.screens.alphabet

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.core.graphics.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.digitalink.Ink
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.DigitalInkManager
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.viewmodel.KanjiViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KanjiWritingScreen(
    initialKanji: String? = null,
    level: String? = null,
    viewModel: KanjiViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val kanjiDetails by viewModel.kanjiDetails.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    LaunchedEffect(level, initialKanji) {
        DigitalInkManager.setup("ja")
        SoundEffectManager.init(context)
        if (kanjiDetails.isEmpty()) {
            viewModel.fetchAllKanji(level)
        }
    }

    val deck = remember(kanjiDetails, initialKanji) {
        val base = viewModel.getPracticePool(level, null)
        val source = if (base.isNotEmpty()) base else kanjiDetails
        if (!initialKanji.isNullOrBlank()) {
            val focused = viewModel.getCachedDetail(initialKanji) ?: source.firstOrNull { it.kanji == initialKanji }
            if (focused != null) listOf(focused) + source.filter { it.kanji != focused.kanji }.take(14)
            else source.take(15)
        } else {
            source.take(15)
        }
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var showGuide by remember { mutableStateOf(true) }
    val paths = remember { mutableStateListOf<Path>() }
    var currentPath by remember { mutableStateOf<Path?>(null) }
    val inkBuilder = remember { mutableStateOf(Ink.builder()) }
    var strokeBuilder by remember { mutableStateOf(Ink.Stroke.builder()) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isCorrect by remember { mutableStateOf(false) }

    val resetCanvas = {
        paths.clear()
        currentPath = null
        inkBuilder.value = Ink.builder()
        strokeBuilder = Ink.Stroke.builder()
        feedbackMessage = null
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Luyện viết Kanji",
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showGuide = !showGuide }) {
                        Icon(
                            imageVector = if (showGuide) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Ẩn/hiện nét mẫu",
                            tint = SakuraPink
                        )
                    }
                    IconButton(onClick = resetCanvas) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Xóa bảng viết",
                            tint = NihonRedLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = InkDark)
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        if (isLoading && deck.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = NihonRedLight)
            }
            return@Scaffold
        }

    val current = deck.getOrNull(currentIndex)
    var guidePaths by remember(current?.kanji) { mutableStateOf<List<AndroidPath>>(emptyList()) }
    LaunchedEffect(current?.kanji) {
        val ch = current?.kanji ?: return@LaunchedEffect
        val rawPaths = viewModel.getStrokePaths(ch)
        guidePaths = rawPaths.mapNotNull { d -> runCatching { PathParser.createPathFromPathData(d) }.getOrNull() }
    }
        if (current == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Chưa có dữ liệu Kanji để luyện viết.", color = TextSecondary, fontFamily = NotoSansJP)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (current.hanViet.isNotBlank()) {
                Text(
                    text = current.hanViet,
                    color = GoldAccent,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
            }
            Text(
                text = current.meanings.joinToString(" • "),
                color = TextPrimary,
                fontSize = 15.sp,
                fontFamily = NotoSansJP,
                textAlign = TextAlign.Center
            )
            if (current.radicals.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Bộ thủ: ${current.radicals.joinToString(" + ")}",
                    color = SakuraPink,
                    fontSize = 12.sp,
                    fontFamily = NotoSansJP,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(InkDark, RoundedCornerShape(16.dp))
                    .border(1.5.dp, CardBorder, RoundedCornerShape(16.dp))
                    .pointerInput(currentIndex) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                currentPath = Path().apply { moveTo(offset.x, offset.y) }
                                strokeBuilder = Ink.Stroke.builder()
                                strokeBuilder.addPoint(Ink.Point.create(offset.x, offset.y))
                            },
                            onDrag = { change, _ ->
                                val offset = change.position
                                currentPath?.lineTo(offset.x, offset.y)
                                strokeBuilder.addPoint(Ink.Point.create(offset.x, offset.y))
                                val tmp = currentPath
                                currentPath = null
                                currentPath = tmp
                            },
                            onDragEnd = {
                                currentPath?.let { paths.add(it) }
                                currentPath = null
                                inkBuilder.value.addStroke(strokeBuilder.build())
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (showGuide && guidePaths.isEmpty()) {
                    Text(
                        text = current.kanji,
                        fontSize = 180.sp,
                        color = SakuraPink.copy(alpha = 0.2f),
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold
                    )
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val grid = size.width / 3
                    for (i in 1..2) {
                        drawLine(
                            color = CardBorder.copy(alpha = 0.5f),
                            start = Offset(grid * i, 0f),
                            end = Offset(grid * i, size.height),
                            strokeWidth = 1.5f
                        )
                        drawLine(
                            color = CardBorder.copy(alpha = 0.5f),
                            start = Offset(0f, grid * i),
                            end = Offset(size.width, grid * i),
                            strokeWidth = 1.5f
                        )
                    }
                    if (showGuide && guidePaths.isNotEmpty()) {
                        val scale = minOf(size.width, size.height) / 109f
                        val matrix = Matrix().apply { setScale(scale, scale) }
                        guidePaths.forEach { src ->
                            val scaled = AndroidPath(src).also { it.transform(matrix) }
                            drawPath(
                                path = scaled.asComposePath(),
                                color = SakuraPink.copy(alpha = 0.28f),
                                style = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                    val strokeStyle = Stroke(width = 14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    paths.forEach { drawPath(it, color = SakuraPink, style = strokeStyle) }
                    currentPath?.let { drawPath(it, color = SakuraPink, style = strokeStyle) }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier.fillMaxWidth().height(52.dp),
                contentAlignment = Alignment.Center
            ) {
                feedbackMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = if (isCorrect) SuccessGreen else NihonRedLight,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = NotoSansJP,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Button(
                onClick = {
                    val ink = inkBuilder.value.build()
                    if (ink.strokes.isNotEmpty()) {
                        DigitalInkManager.recognize(ink) { recognized, _ ->
                            isCorrect = recognized.contains(current.kanji)
                            SoundEffectManager.playSound(isCorrect)
                            feedbackMessage = when {
                                isCorrect -> "Chính xác! Bạn viết chữ ${current.kanji} rất đẹp."
                                recognized.isNotEmpty() -> "Nhận diện là '$recognized'. Thử viết lại chữ ${current.kanji} nhé!"
                                else -> "Chưa nhận diện được, hãy viết rõ nét hơn."
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SakuraPink, contentColor = OnAccent)
            ) {
                Text("Kiểm tra nét viết", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        currentIndex--
                        resetCanvas()
                    },
                    enabled = currentIndex > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = InkDark)
                ) {
                    Text("◀ Trước", color = TextPrimary)
                }
                Text(
                    text = "${currentIndex + 1} / ${deck.size}",
                    color = TextSecondary,
                    fontFamily = NotoSansJP
                )
                Button(
                    onClick = {
                        currentIndex++
                        resetCanvas()
                    },
                    enabled = currentIndex < deck.size - 1,
                    colors = ButtonDefaults.buttonColors(containerColor = NihonRedLight)
                ) {
                    Text("Tiếp ▶", color = TextPrimary)
                }
            }
        }
    }
}
