package com.group02.myapplication

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.util.Log
import android.util.Size
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

// ── Singleton TTS ──────────────────────────────────────────────────────────
object TtsManager {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var isJapaneseSupported = false

    fun init(context: android.content.Context) {
        if (tts != null) return
        
        // Cố gắng khởi tạo với Google TTS Engine trước
        tts = TextToSpeech(context, { status ->
            if (status == TextToSpeech.SUCCESS) {
                val locale = java.util.Locale.JAPANESE
                val result = tts?.setLanguage(locale)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    android.util.Log.e("TTS", "Japanese not available – falling back to English")
                    tts?.setLanguage(java.util.Locale.ENGLISH)
                    isJapaneseSupported = false
                } else {
                    android.util.Log.d("TTS", "TTS ready with Japanese")
                    isJapaneseSupported = true
                }
                ready = true
            } else {
                android.util.Log.e("TTS", "TTS init failed: $status")
            }
        }, "com.google.android.tts")
    }

    fun speak(context: android.content.Context, japanese: String, romaji: String) {
        android.util.Log.d("TTS", "speak() called | ready=$ready | isJp=$isJapaneseSupported")
        val engine = tts
        if (engine == null || !ready) {
            android.widget.Toast.makeText(
                context, "Đang tải giọng đọc, thử lại sau giây lát…",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return
        }
        engine.stop()
        
        if (isJapaneseSupported) {
            // Đọc chuẩn tiếng Nhật
            engine.speak(japanese, TextToSpeech.QUEUE_FLUSH, null, "utt_${System.currentTimeMillis()}")
        } else {
            // Máy không hỗ trợ tiếng Nhật -> Đọc Romaji bằng tiếng Anh
            engine.speak(romaji.ifEmpty { japanese }, TextToSpeech.QUEUE_FLUSH, null, "utt_${System.currentTimeMillis()}")
            android.widget.Toast.makeText(
                context, "Chưa có dữ liệu tiếng Nhật, đang phát âm tạm Romaji.",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}

// ── MainActivity ───────────────────────────────────────────────────────────
class MainActivity : ComponentActivity() {

    private lateinit var cameraExecutor: ExecutorService
    private lateinit var yoloDetector: YoloDetector

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        yoloDetector = YoloDetector(this)
        cameraExecutor = Executors.newSingleThreadExecutor()

        TtsManager.init(this)  // Khởi tạo TTS một lần duy nhất
        requestCameraPermission()

        setContent {
            MaterialTheme {
                MainAppScreen(yoloDetector, cameraExecutor)
            }
        }
    }

    private fun requestCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        TtsManager.shutdown()
    }
}

// ── Helpers ─────────────────────────────────────────────────────────────────
/** Lấy phần chữ Nhật trước dấu "(" trong nhãn "猫 (Neko) - Mèo" */
fun extractJapanese(label: String): String {
    val idx = label.indexOf(" (")
    return if (idx > 0) label.substring(0, idx).trim() else label
}

// ── MainAppScreen ────────────────────────────────────────────────────────────
@Composable
fun MainAppScreen(yoloDetector: YoloDetector, cameraExecutor: ExecutorService) {
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedBitmap   by remember { mutableStateOf<Bitmap?>(null) }
    var staticDetections by remember { mutableStateOf<List<Detection>>(emptyList()) }
    var isProcessing     by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope   = rememberCoroutineScope()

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
                    selectedBitmap   = bmp
                    staticDetections = result
                    isProcessing     = false
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) { isProcessing = false }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (selectedImageUri == null) {
            CameraScreen(yoloDetector, cameraExecutor)
        } else {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                selectedBitmap?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                DetectionPanel(
                    modifier     = Modifier.align(Alignment.BottomCenter),
                    isProcessing = isProcessing,
                    detections   = staticDetections
                )
                SmallFloatingActionButton(
                    onClick = {
                        selectedImageUri = null
                        selectedBitmap   = null
                        staticDetections = emptyList()
                    },
                    modifier       = Modifier.align(Alignment.TopEnd).padding(16.dp),
                    containerColor = Color.Red.copy(alpha = 0.85f)
                ) {
                    Text("X", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
            }
        }

        if (selectedImageUri == null) {
            FloatingActionButton(
                onClick        = { galleryLauncher.launch("image/*") },
                modifier       = Modifier.align(Alignment.TopEnd).padding(top = 32.dp, end = 16.dp),
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Text("ẢNH", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ── DetectionPanel ───────────────────────────────────────────────────────────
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
            .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        when {
            isProcessing      -> Text("Đang phân tích…", color = Color.White, fontSize = 18.sp)
            detections.isEmpty() -> Text(
                "Không tìm thấy vật thể…",
                color    = Color.White.copy(alpha = 0.6f),
                fontSize = 18.sp
            )
            else -> Column {
                Text(
                    "Nhấn 🔊 để nghe phát âm tiếng Nhật",
                    color    = Color(0xFFFFCC00),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                    items(detections) { det -> DetectionRow(det) }
                }
            }
        }
    }
}

// ── DetectionRow ─────────────────────────────────────────────────────────────
@Composable
fun DetectionRow(detection: Detection) {
    val context  = LocalContext.current          // ← lấy context ngay trong composable
    val japanese = extractJapanese(detection.label)

    val parenStart = detection.label.indexOf("(")
    val parenEnd   = detection.label.indexOf(")")
    val romaji     = if (parenStart >= 0 && parenEnd > parenStart)
        detection.label.substring(parenStart + 1, parenEnd).trim() else ""

    val dashIdx    = detection.label.lastIndexOf(" - ")
    val vietnamese = if (dashIdx >= 0) detection.label.substring(dashIdx + 3).trim() else ""

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        // Nút loa riêng biệt — thông minh lựa chọn Kanji hoặc Romaji
        Button(
            onClick = { TtsManager.speak(context, japanese, romaji) },
            colors         = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF1565C0),
                contentColor   = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier       = Modifier.padding(end = 10.dp)
        ) {
            Text("🔊", fontSize = 18.sp)
        }

        // Thông tin
        Column(modifier = Modifier.weight(1f)) {
            Text(japanese,   color = Color.White,         fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(romaji,     color = Color(0xFF90CAF9),   fontSize = 13.sp)
            Text(vietnamese, color = Color(0xFFAAAAAA),   fontSize = 13.sp)
        }

        // Độ tin cậy
        Text(
            "${"%.0f".format(detection.confidence * 100)}%",
            color    = Color(0xFF4CAF50),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
    Spacer(modifier = Modifier.height(4.dp))
}

// ── CameraScreen ─────────────────────────────────────────────────────────────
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
                    val preview  = Preview.Builder().build().also {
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
                    } catch (e: Exception) { e.printStackTrace() }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        DetectionPanel(
            modifier   = Modifier.align(Alignment.BottomCenter),
            detections = detections
        )
    }
}