package com.group02.mobile.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.group02.mobile.data.model.Detection
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.utils.YoloDetector
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private fun confidenceColor(conf: Float): Color = when {
    conf >= 0.75f -> SuccessGreen
    conf >= 0.50f -> GoldAccent
    else -> SakuraPink
}

private data class ParsedDetectionLabel(
    val japanese: String,
    val romaji: String,
    val vietnamese: String
)

private fun parseDetectionLabel(label: String): ParsedDetectionLabel {
    val parenStart = label.indexOf(" (")
    val parenEnd = label.indexOf(")")
    val japanese = if (parenStart > 0) label.substring(0, parenStart).trim() else label.trim()
    val romaji = if (parenStart >= 0 && parenEnd > parenStart + 2) {
        label.substring(parenStart + 2, parenEnd).trim()
    } else ""
    val dashIdx = label.lastIndexOf(" - ")
    val vietnamese = if (dashIdx >= 0) label.substring(dashIdx + 3).trim() else ""
    return ParsedDetectionLabel(japanese, romaji, vietnamese)
}

private fun smoothDetections(
    prev: List<Detection>,
    next: List<Detection>,
    alpha: Float = 0.55f
): List<Detection> {
    if (prev.isEmpty() || next.isEmpty()) return next
    return next.map { curr ->
        val match = prev
            .filter { it.label == curr.label }
            .minByOrNull {
                abs(it.x1 - curr.x1) + abs(it.y1 - curr.y1) +
                    abs(it.x2 - curr.x2) + abs(it.y2 - curr.y2)
            }
        if (match != null &&
            abs(match.x1 - curr.x1) < 0.18f &&
            abs(match.y1 - curr.y1) < 0.18f
        ) {
            curr.copy(
                x1 = match.x1 + (curr.x1 - match.x1) * alpha,
                y1 = match.y1 + (curr.y1 - match.y1) * alpha,
                x2 = match.x2 + (curr.x2 - match.x2) * alpha,
                y2 = match.y2 + (curr.y2 - match.y2) * alpha,
                confidence = match.confidence + (curr.confidence - match.confidence) * alpha
            )
        } else {
            curr
        }
    }
}

private fun decodeScanBitmap(context: Context, uri: Uri, maxEdge: Int = 1600): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val decoded = runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
                val maxDim = max(info.size.width, info.size.height)
                if (maxDim > maxEdge && maxDim > 0) {
                    val scale = maxEdge.toFloat() / maxDim.toFloat()
                    decoder.setTargetSize(
                        max(1, (info.size.width * scale).roundToInt()),
                        max(1, (info.size.height * scale).roundToInt())
                    )
                }
            }
        }.getOrNull()
        if (decoded != null) return decoded
    }
    @Suppress("DEPRECATION")
    val legacy = runCatching {
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }.getOrNull() ?: return null
    val maxDim = max(legacy.width, legacy.height)
    return if (maxDim > maxEdge) {
        val scale = maxEdge.toFloat() / maxDim.toFloat()
        Bitmap.createScaledBitmap(
            legacy,
            max(1, (legacy.width * scale).roundToInt()),
            max(1, (legacy.height * scale).roundToInt()),
            true
        )
    } else legacy
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObjectScanScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val yoloDetector = remember { YoloDetector(context.applicationContext) }
    val detectorExecutor = remember { Executors.newSingleThreadExecutor() }
    val detectorDispatcher = remember(detectorExecutor) { detectorExecutor.asCoroutineDispatcher() }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var staticDetections by remember { mutableStateOf<List<Detection>>(emptyList()) }
    var staticSelectedIndex by remember { mutableStateOf<Int?>(null) }
    var liveCount by remember { mutableIntStateOf(0) }
    var isProcessing by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        selectedImageUri = uri
        staticSelectedIndex = null
        staticDetections = emptyList()
        isProcessing = true
        scope.launch {
            try {
                val pair = withContext(detectorDispatcher) {
                    val bmp = decodeScanBitmap(context.applicationContext, uri) ?: return@withContext null
                    val result = yoloDetector.detect(bmp)
                    bmp to result
                }
                if (pair != null) {
                    selectedBitmap = pair.first
                    staticDetections = pair.second
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isProcessing = false
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                detectorExecutor.execute { yoloDetector.close() }
                detectorExecutor.shutdown()
            }
        }
    }

    val displayCount = if (selectedImageUri == null) liveCount else staticDetections.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Quét vật thể",
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp
                        )
                        if (displayCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = SuccessGreen.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "$displayCount vật thể",
                                    color = SuccessGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Quay lại"
                        )
                    }
                },
                actions = {
                    if (selectedImageUri == null) {
                        TextButton(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Text(
                                text = "Chọn ảnh",
                                color = SakuraPink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        TextButton(
                            onClick = {
                                selectedImageUri = null
                                selectedBitmap = null
                                staticDetections = emptyList()
                                staticSelectedIndex = null
                            }
                        ) {
                            Text(
                                text = "Đóng ảnh",
                                color = SakuraPink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = InkDark,
                    titleContentColor = TextPrimary,
                    navigationIconContentColor = TextPrimary
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(InkBlack)
        ) {
            if (selectedImageUri == null) {
                if (hasCameraPermission) {
                    CameraScreen(
                        yoloDetector = yoloDetector,
                        cameraExecutor = detectorExecutor,
                        onDetectionCountChanged = { liveCount = it }
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Cần quyền Máy ảnh để quét vật thể trực tiếp.",
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NihonRed,
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cấp quyền", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    val bmp = selectedBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Ảnh cần nhận diện",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        DetectionOverlay(
                            detections = staticDetections,
                            sourceWidth = bmp.width,
                            sourceHeight = bmp.height,
                            isFillCenter = false,
                            selectedIndex = staticSelectedIndex,
                            onSelectDetection = { idx, det ->
                                staticSelectedIndex = idx
                                val parsed = parseDetectionLabel(det.label)
                                TtsManager.speak(context, parsed.japanese, parsed.romaji)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    DetectionPanel(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        isProcessing = isProcessing,
                        detections = staticDetections,
                        selectedIndex = staticSelectedIndex,
                        onSelectDetection = { idx, det ->
                            staticSelectedIndex = idx
                            val parsed = parseDetectionLabel(det.label)
                            TtsManager.speak(context, parsed.japanese, parsed.romaji)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CameraScreen(
    yoloDetector: YoloDetector,
    cameraExecutor: ExecutorService,
    onDetectionCountChanged: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    var detections by remember { mutableStateOf<List<Detection>>(emptyList()) }
    var frameWidth by remember { mutableIntStateOf(0) }
    var frameHeight by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var selectedIndex by remember { mutableStateOf<Int?>(null) }

    val isPausedState by rememberUpdatedState(isPaused)
    val prevDetectionsRef = remember { mutableStateOf<List<Detection>>(emptyList()) }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener({
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analyzer = ImageAnalysis.Builder()
                        .setTargetResolution(Size(640, 640))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(cameraExecutor) { proxy ->
                                if (isPausedState) {
                                    proxy.close()
                                    return@setAnalyzer
                                }
                                var rawBmp: Bitmap? = null
                                var uprightBmp: Bitmap? = null
                                try {
                                    val rotation = proxy.imageInfo.rotationDegrees
                                    rawBmp = proxy.toBitmap()
                                    uprightBmp = if (rotation != 0) {
                                        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                                        Bitmap.createBitmap(
                                            rawBmp, 0, 0, rawBmp.width, rawBmp.height, matrix, true
                                        )
                                    } else {
                                        rawBmp
                                    }
                                    val fw = uprightBmp.width
                                    val fh = uprightBmp.height
                                    val rawDets = yoloDetector.detect(uprightBmp)
                                    val smoothed = smoothDetections(prevDetectionsRef.value, rawDets)
                                    prevDetectionsRef.value = smoothed

                                    mainExecutor.execute {
                                        if (!isPausedState) {
                                            frameWidth = fw
                                            frameHeight = fh
                                            detections = smoothed
                                            onDetectionCountChanged(smoothed.size)
                                        }
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                } finally {
                                    if (uprightBmp != null && uprightBmp !== rawBmp && !uprightBmp.isRecycled) {
                                        uprightBmp.recycle()
                                    }
                                    if (rawBmp != null && !rawBmp.isRecycled) {
                                        rawBmp.recycle()
                                    }
                                    proxy.close()
                                }
                            }
                        }
                    try {
                        provider.unbindAll()
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analyzer
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }, mainExecutor)
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Real-time bounding box border & confidence % overlay
        DetectionOverlay(
            detections = detections,
            sourceWidth = frameWidth,
            sourceHeight = frameHeight,
            isFillCenter = true,
            selectedIndex = selectedIndex,
            onSelectDetection = { idx, det ->
                selectedIndex = idx
                val parsed = parseDetectionLabel(det.label)
                TtsManager.speak(context, parsed.japanese, parsed.romaji)
            },
            modifier = Modifier.fillMaxSize()
        )

        // Bottom controls + detection list
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isPaused) GoldAccent else InkDark.copy(alpha = 0.88f),
                border = BorderStroke(
                    1.dp,
                    if (isPaused) GoldAccent else CardBorder
                ),
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .clickable { isPaused = !isPaused }
            ) {
                Text(
                    text = if (isPaused) "Tiếp tục quét" else "Tạm dừng khung hình",
                    color = if (isPaused) InkDark else TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }

            DetectionPanel(
                modifier = Modifier.fillMaxWidth(),
                detections = detections,
                selectedIndex = selectedIndex,
                onSelectDetection = { idx, det ->
                    selectedIndex = idx
                    val parsed = parseDetectionLabel(det.label)
                    TtsManager.speak(context, parsed.japanese, parsed.romaji)
                }
            )
        }
    }
}

@Composable
fun DetectionOverlay(
    detections: List<Detection>,
    sourceWidth: Int,
    sourceHeight: Int,
    isFillCenter: Boolean,
    selectedIndex: Int?,
    onSelectDetection: (Int, Detection) -> Unit,
    modifier: Modifier = Modifier
) {
    if (detections.isEmpty() || sourceWidth <= 0 || sourceHeight <= 0) return
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val viewW = constraints.maxWidth.toFloat()
        val viewH = constraints.maxHeight.toFloat()
        if (viewW <= 0f || viewH <= 0f) return@BoxWithConstraints

        val srcW = sourceWidth.toFloat()
        val srcH = sourceHeight.toFloat()
        val scale = if (isFillCenter) max(viewW / srcW, viewH / srcH) else min(viewW / srcW, viewH / srcH)
        val offsetX = (viewW - srcW * scale) / 2f
        val offsetY = (viewH - srcH * scale) / 2f

        val strokePx = with(density) { 2.5.dp.toPx() }
        val selectedStrokePx = with(density) { 3.5.dp.toPx() }
        val cornerStrokePx = with(density) { 4.dp.toPx() }
        val cornerRadiusPx = with(density) { 10.dp.toPx() }
        val pillHeightPx = with(density) { 26.dp.toPx() }
        val marginPx = with(density) { 4.dp.toPx() }

        Canvas(modifier = Modifier.fillMaxSize()) {
            detections.forEachIndexed { idx, det ->
                val isSelected = idx == selectedIndex
                val color = if (isSelected) NihonRedLight else confidenceColor(det.confidence)

                val left = (det.x1 * srcW * scale + offsetX).coerceIn(0f, viewW)
                val top = (det.y1 * srcH * scale + offsetY).coerceIn(0f, viewH)
                val right = (det.x2 * srcW * scale + offsetX).coerceIn(0f, viewW)
                val bottom = (det.y2 * srcH * scale + offsetY).coerceIn(0f, viewH)
                val boxW = (right - left).coerceAtLeast(0f)
                val boxH = (bottom - top).coerceAtLeast(0f)
                if (boxW < 8f || boxH < 8f) return@forEachIndexed

                // Translucent fill + rounded border
                drawRoundRect(
                    color = color.copy(alpha = if (isSelected) 0.22f else 0.11f),
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(boxW, boxH),
                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(boxW, boxH),
                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                    style = Stroke(width = if (isSelected) selectedStrokePx else strokePx)
                )

                // Crisp scanner corner brackets
                val tick = min(min(boxW, boxH) * 0.22f, with(density) { 20.dp.toPx() })
                if (tick > 6f) {
                    // Top-left
                    drawLine(color, Offset(left, top + tick), Offset(left, top), cornerStrokePx, StrokeCap.Round)
                    drawLine(color, Offset(left, top), Offset(left + tick, top), cornerStrokePx, StrokeCap.Round)
                    // Top-right
                    drawLine(color, Offset(right - tick, top), Offset(right, top), cornerStrokePx, StrokeCap.Round)
                    drawLine(color, Offset(right, top), Offset(right, top + tick), cornerStrokePx, StrokeCap.Round)
                    // Bottom-left
                    drawLine(color, Offset(left, bottom - tick), Offset(left, bottom), cornerStrokePx, StrokeCap.Round)
                    drawLine(color, Offset(left, bottom), Offset(left + tick, bottom), cornerStrokePx, StrokeCap.Round)
                    // Bottom-right
                    drawLine(color, Offset(right - tick, bottom), Offset(right, bottom), cornerStrokePx, StrokeCap.Round)
                    drawLine(color, Offset(right, bottom), Offset(right, bottom - tick), cornerStrokePx, StrokeCap.Round)
                }
            }
        }

        // Clickable floating pill tags with Japanese word + confidence %
        detections.forEachIndexed { idx, det ->
            val isSelected = idx == selectedIndex
            val color = if (isSelected) NihonRedLight else confidenceColor(det.confidence)
            val parsed = parseDetectionLabel(det.label)
            val pct = (det.confidence * 100f).roundToInt()

            val left = (det.x1 * srcW * scale + offsetX).coerceIn(marginPx, max(marginPx, viewW - 140f))
            val rawTop = det.y1 * srcH * scale + offsetY - pillHeightPx - marginPx
            val top = if (rawTop < marginPx) {
                (det.y1 * srcH * scale + offsetY + marginPx).coerceIn(marginPx, max(marginPx, viewH - pillHeightPx))
            } else {
                rawTop.coerceIn(marginPx, max(marginPx, viewH - pillHeightPx))
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = InkBlack.copy(alpha = 0.86f),
                border = BorderStroke(1.2.dp, color),
                modifier = Modifier
                    .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                    .clickable { onSelectDetection(idx, det) }
            ) {
                Text(
                    text = "${parsed.japanese} · $pct%",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun DetectionPanel(
    modifier: Modifier,
    isProcessing: Boolean = false,
    detections: List<Detection>,
    selectedIndex: Int? = null,
    onSelectDetection: (Int, Detection) -> Unit = { _, _ -> }
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = InkDark.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, CardBorder),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            when {
                isProcessing -> Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = GoldAccent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Đang nhận diện vật thể...",
                        color = TextPrimary,
                        fontSize = 13.sp
                    )
                }
                detections.isEmpty() -> Text(
                    text = "Hướng camera vào vật thể để nhận diện...",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    fontFamily = NotoSansJP,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(vertical = 6.dp)
                )
                else -> Column {
                    Text(
                        text = "Chạm vào khung trên ảnh hoặc dòng dưới để nghe phát âm",
                        color = GoldAccent,
                        fontSize = 11.sp,
                        fontFamily = NotoSansJP,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 188.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(detections) { idx, det ->
                            DetectionRow(
                                detection = det,
                                isSelected = idx == selectedIndex,
                                onClick = { onSelectDetection(idx, det) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetectionRow(
    detection: Detection,
    isSelected: Boolean = false,
    onClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val parsed = parseDetectionLabel(detection.label)
    val pct = (detection.confidence * 100f).roundToInt()
    val accent = if (isSelected) NihonRedLight else confidenceColor(detection.confidence)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) accent.copy(alpha = 0.16f) else InkMedium.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (isSelected) 1.2.dp else 0.7.dp,
            color = if (isSelected) accent else CardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { TtsManager.speak(context, parsed.japanese, parsed.romaji) },
                modifier = Modifier.size(34.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = SakuraPink.copy(alpha = 0.14f),
                    contentColor = SakuraPink
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Nghe phát âm",
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
            ) {
                Text(
                    text = parsed.japanese,
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = listOf(parsed.romaji, parsed.vietnamese)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = NotoSansJP,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.18f),
                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.7f))
            ) {
                Text(
                    text = "$pct%",
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

fun extractJapaneseFromLabel(label: String): String = parseDetectionLabel(label).japanese
