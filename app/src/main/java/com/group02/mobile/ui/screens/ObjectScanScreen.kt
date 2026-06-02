package com.group02.mobile.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.group02.mobile.data.model.Detection
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.utils.YoloDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObjectScanScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val yoloDetector = remember { YoloDetector(context) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var staticDetections by remember { mutableStateOf<List<Detection>>(emptyList()) }
    var isProcessing by remember { mutableStateOf(false) }
    
    val scope = rememberCoroutineScope()

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
        uri ?: return@rememberLauncherForActivityResult
        isProcessing = true
        scope.launch(Dispatchers.IO) {
            try {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }.copy(Bitmap.Config.ARGB_8888, true)

                val result = yoloDetector.detect(bmp)
                withContext(Dispatchers.Main) {
                    selectedBitmap = bmp
                    staticDetections = result
                    isProcessing = false
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) { isProcessing = false }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Quét vật thể", 
                        fontFamily = NotoSansJP, 
                        fontWeight = FontWeight.Bold 
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (selectedImageUri == null) {
                        IconButton(onClick = { galleryLauncher.launch("image/*") }) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery")
                        }
                    } else {
                        IconButton(onClick = {
                            selectedImageUri = null
                            selectedBitmap = null
                            staticDetections = emptyList()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Close Image")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = InkDark,
                    titleContentColor = TextPrimary,
                    navigationIconContentColor = SakuraPink,
                    actionIconContentColor = SakuraPink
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
                    CameraScreen(yoloDetector, cameraExecutor)
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Cần quyền Camera để sử dụng chức năng này",
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(containerColor = SakuraPink)
                        ) {
                            Text("Cấp quyền")
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    selectedBitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    DetectionPanel(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        isProcessing = isProcessing,
                        detections = staticDetections
                    )
                }
            }
        }
    }
}

@Composable
fun CameraScreen(yoloDetector: YoloDetector, cameraExecutor: ExecutorService) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var detections by remember { mutableStateOf<List<Detection>>(emptyList()) }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                ProcessCameraProvider.getInstance(ctx).addListener({
                    val provider = ProcessCameraProvider.getInstance(ctx).get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analyzer = ImageAnalysis.Builder()
                        .setTargetResolution(Size(640, 640))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build()
                        .also {
                            it.setAnalyzer(cameraExecutor) { proxy ->
                                detections = yoloDetector.detect(proxy.toBitmap())
                                proxy.close()
                            }
                        }
                    try {
                        provider.unbindAll()
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview, analyzer
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        DetectionPanel(
            modifier = Modifier.align(Alignment.BottomCenter),
            detections = detections
        )
    }
}

@Composable
fun DetectionPanel(
    modifier: Modifier,
    isProcessing: Boolean = false,
    detections: List<Detection>
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 24.dp)
            .background(InkDark.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        when {
            isProcessing -> CircularProgressIndicator(
                color = SakuraPink,
                modifier = Modifier.align(Alignment.Center)
            )
            detections.isEmpty() -> Text(
                "Không tìm thấy vật thể…",
                color = TextSecondary,
                fontSize = 16.sp,
                fontFamily = NotoSansJP,
                modifier = Modifier.align(Alignment.Center)
            )
            else -> Column {
                Text(
                    "Nhấn biểu tượng loa để nghe phát âm",
                    color = GoldAccent,
                    fontSize = 12.sp,
                    fontFamily = NotoSansJP,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                    items(detections) { det -> DetectionRow(det) }
                }
            }
        }
    }
}

@Composable
fun DetectionRow(detection: Detection) {
    val context = LocalContext.current
    val japanese = extractJapaneseFromLabel(detection.label)

    val parenStart = detection.label.indexOf("(")
    val parenEnd = detection.label.indexOf(")")
    val romaji = if (parenStart >= 0 && parenEnd > parenStart)
        detection.label.substring(parenStart + 1, parenEnd).trim() else ""

    val dashIdx = detection.label.lastIndexOf(" - ")
    val vietnamese = if (dashIdx >= 0) detection.label.substring(dashIdx + 3).trim() else ""

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(InkLight.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { TtsManager.speak(context, japanese, romaji) },
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = SakuraPink.copy(alpha = 0.1f),
                contentColor = SakuraPink
            )
        ) {
            Icon(Icons.Default.VolumeUp, contentDescription = "Speak")
        }

        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                japanese, 
                color = TextPrimary, 
                fontSize = 18.sp, 
                fontWeight = FontWeight.Bold,
                fontFamily = NotoSansJP
            )
            if (romaji.isNotEmpty()) {
                Text(
                    romaji, 
                    color = SakuraPink, 
                    fontSize = 12.sp,
                    fontFamily = NotoSansJP
                )
            }
            if (vietnamese.isNotEmpty()) {
                Text(
                    vietnamese, 
                    color = TextSecondary, 
                    fontSize = 12.sp,
                    fontFamily = NotoSansJP
                )
            }
        }

        Text(
            "${"%.0f".format(detection.confidence * 100)}%",
            color = Color(0xFF4CAF50),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

fun extractJapaneseFromLabel(label: String): String {
    val idx = label.indexOf(" (")
    return if (idx > 0) label.substring(0, idx).trim() else label
}
