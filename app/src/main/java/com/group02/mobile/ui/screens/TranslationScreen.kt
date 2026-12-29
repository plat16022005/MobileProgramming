package com.group02.mobile.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.TranslationMode
import com.group02.mobile.viewmodel.TranslationViewModel
import java.io.File

private val JA_SAMPLES = listOf(
    "すみません、駅はどこですか？",
    "おすすめは何ですか？",
    "お会計をお願いします。"
)

private val VI_SAMPLES = listOf(
    "Cho tôi xem thực đơn",
    "Cảm ơn bạn rất nhiều",
    "Hôm nay trời đẹp quá"
)

private fun createTempPhotoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "translation_photos").apply { mkdirs() }
    val photoFile = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        photoFile
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslationScreen(
    onNavigateBack: () -> Unit,
    viewModel: TranslationViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showFullImageDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            focusManager.clearFocus()
            viewModel.onImagePicked(it, context)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            focusManager.clearFocus()
            viewModel.onImagePicked(uri, context)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempPhotoUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Cần cấp quyền máy ảnh để chụp ảnh dịch.", Toast.LENGTH_SHORT).show()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceInput(context)
        } else {
            Toast.makeText(context, "Cần cấp quyền micro để nói và dịch.", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCameraCapture() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = createTempPhotoUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun toggleVoiceInput() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startVoiceInput(context)
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun copyToClipboard(text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("Nihonlish Translation", text))
        Toast.makeText(context, "Đã sao chép bản dịch", Toast.LENGTH_SHORT).show()
    }

    fun pasteFromClipboard() {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val pasted = cb.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        if (pasted.isNotBlank()) {
            viewModel.onInputTextChanged(pasted)
        } else {
            Toast.makeText(context, "Bộ nhớ tạm đang trống", Toast.LENGTH_SHORT).show()
        }
    }

    val japaneseToSpeak = if (uiState.translationMode == TranslationMode.JA_TO_VI) {
        uiState.inputText
    } else {
        uiState.translatedText
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Dịch thuật",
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = InkDark
                )
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── 1. Language Swap Bar ───────────────────────────────────
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = InkDark,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = uiState.translationMode.fromLabel,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                SoundEffectManager.playButtonClickSound()
                                viewModel.swapLanguages()
                            }
                            .padding(vertical = 8.dp)
                    )
                    Surface(
                        shape = CircleShape,
                        color = NihonRed,
                        modifier = Modifier
                            .size(40.dp)
                            .clickable {
                                SoundEffectManager.playButtonClickSound()
                                viewModel.swapLanguages()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = "Đổi chiều dịch",
                                tint = TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Text(
                        text = uiState.translationMode.toLabel,
                        color = GoldAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                SoundEffectManager.playButtonClickSound()
                                viewModel.swapLanguages()
                            }
                            .padding(vertical = 8.dp)
                    )
                }
            }

            // ── 2. Camera / Gallery Photo Translation Actions ──────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { launchCameraCapture() },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent)
                ) {
                    Text(
                        text = "Chụp ảnh dịch",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = {
                        galleryLauncher.launch("image/*")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SakuraPink.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SakuraPink)
                ) {
                    Text(
                        text = "Chọn ảnh dịch",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }

            // ── 3. Selected Image Preview ──────────────────────────────
            if (uiState.selectedImageUri != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = InkDark),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(InkBlack)
                                .clickable { showFullImageDialog = true }
                        ) {
                            val bmp = uiState.previewBitmap
                            if (bmp != null) {
                                val ratio = (bmp.width.toFloat() / bmp.height.toFloat()).coerceAtLeast(0.25f)
                                val displayHeight = (maxWidth / ratio).coerceIn(72.dp, 420.dp)
                                Image(
                                    bitmap = remember(bmp) { bmp.asImageBitmap() },
                                    contentDescription = "Ảnh cần dịch",
                                    contentScale = ContentScale.Fit,
                                    alignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(displayHeight)
                                )
                            } else {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(uiState.selectedImageUri)
                                        .size(Size.ORIGINAL)
                                        .build(),
                                    contentDescription = "Ảnh cần dịch",
                                    contentScale = ContentScale.Fit,
                                    alignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 360.dp)
                                )
                            }
                            if (uiState.isReadingImage) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(InkBlack.copy(alpha = 0.55f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = GoldAccent,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Đang đọc toàn bộ chữ trong ảnh...",
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                        uiState.imageWarning?.let { warning ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoldAccent.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = warning,
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    uiState.isReadingImage -> "Đang xử lý ảnh..."
                                    uiState.errorMessage != null -> "Chưa đọc được nội dung ảnh"
                                    uiState.translatedText.isNotBlank() -> "Đã đọc nội dung ảnh"
                                    else -> "Ảnh đã chọn"
                                },
                                color = when {
                                    uiState.isReadingImage -> GoldAccent
                                    uiState.errorMessage != null -> ErrorRed
                                    uiState.translatedText.isNotBlank() -> SuccessGreen
                                    else -> TextSecondary
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = { showFullImageDialog = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Phóng to", color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                TextButton(
                                    onClick = {
                                        galleryLauncher.launch("image/*")
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Đổi ảnh", color = SakuraPink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                TextButton(
                                    onClick = viewModel::clearImage,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Đóng", color = TextSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            // ── 4. Input Card ──────────────────────────────────────────
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = InkDark),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.translationMode.fromLabel,
                            color = SakuraPink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${uiState.inputText.length}/5000",
                                color = TextHint,
                                fontSize = 11.sp
                            )
                            if (uiState.inputText.isEmpty()) {
                                TextButton(
                                    onClick = { pasteFromClipboard() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text("Dán", color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                IconButton(
                                    onClick = viewModel::clearAll,
                                    modifier = Modifier.size(28.dp)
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

                    OutlinedTextField(
                        value = uiState.inputText,
                        onValueChange = viewModel::onInputTextChanged,
                        maxLines = 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 108.dp),
                        placeholder = {
                            Text(
                                text = if (uiState.translationMode == TranslationMode.JA_TO_VI) {
                                    "Nhập câu tiếng Nhật, hoặc chụp/chọn ảnh..."
                                } else {
                                    "Nhập câu tiếng Việt cần dịch sang tiếng Nhật..."
                                },
                                color = TextHint,
                                fontSize = 14.sp
                            )
                        },
                        textStyle = LocalTextStyle.current.copy(
                            color = TextPrimary,
                            fontSize = 16.sp,
                            lineHeight = 23.sp,
                            fontFamily = NotoSansJP
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SakuraPink.copy(alpha = 0.7f),
                            unfocusedBorderColor = CardBorder,
                            cursorColor = GoldAccent,
                            focusedContainerColor = InkMedium.copy(alpha = 0.55f),
                            unfocusedContainerColor = InkMedium.copy(alpha = 0.35f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { toggleVoiceInput() },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (uiState.isListening) NihonRedLight else CardBorder
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (uiState.isListening) NihonRed.copy(alpha = 0.25f) else InkMedium,
                                    contentColor = if (uiState.isListening) SakuraPink else TextPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (uiState.isListening) "Đang nghe..." else "Nói",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (uiState.translationMode == TranslationMode.JA_TO_VI && uiState.inputText.isNotBlank()) {
                                IconButton(
                                    onClick = { TtsManager.speak(context, uiState.inputText, "", 1.0f) },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(InkMedium)
                                        .border(0.8.dp, CardBorder, RoundedCornerShape(10.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Nghe câu gốc",
                                        tint = SakuraPink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                viewModel.translateNow()
                            },
                            enabled = !uiState.isTranslating && uiState.inputText.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NihonRed,
                                contentColor = TextPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text("Dịch ngay", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            // Quick sample chips when empty
            if (uiState.inputText.isBlank() && uiState.selectedImageUri == null) {
                val samples = if (uiState.translationMode == TranslationMode.JA_TO_VI) JA_SAMPLES else VI_SAMPLES
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    samples.forEach { sample ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = InkDark,
                            border = BorderStroke(0.8.dp, CardBorder),
                            modifier = Modifier.clickable {
                                viewModel.onInputTextChanged(sample)
                                viewModel.translateNow()
                            }
                        ) {
                            Text(
                                text = sample,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                fontFamily = NotoSansJP,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // ── 5. Error Banner ────────────────────────────────────────
            uiState.errorMessage?.let { msg ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ErrorRed.copy(alpha = 0.16f)),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = msg,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (uiState.inputText.isNotBlank() || uiState.selectedImageUri != null) {
                            TextButton(onClick = {
                                val imgUri = uiState.selectedImageUri
                                if (imgUri != null && uiState.inputText.isBlank()) {
                                    viewModel.onImagePicked(imgUri, context)
                                } else {
                                    viewModel.translateNow()
                                }
                            }) {
                                Text("Thử lại", color = GoldAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // ── 6. Translation Result Card ─────────────────────────────
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = InkDark),
                border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = if (uiState.translatedText.isNotEmpty()) 0.5f else 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bản dịch ${uiState.translationMode.toLabel}",
                            color = GoldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (uiState.translatedText.isNotEmpty() && !uiState.isTranslating) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (japaneseToSpeak.isNotBlank()) {
                                    TextButton(
                                        onClick = {
                                            TtsManager.speak(context, japaneseToSpeak, uiState.romaji, 1.0f)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Nghe phát âm",
                                            tint = SakuraPink,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Nghe", color = SakuraPink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                TextButton(
                                    onClick = { copyToClipboard(uiState.translatedText) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Sao chép",
                                        tint = GoldAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sao chép", color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (uiState.isTranslating) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = GoldAccent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (uiState.isReadingImage) "Đang đọc ảnh và dịch..." else "Đang dịch...",
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    } else if (uiState.translatedText.isEmpty()) {
                        Text(
                            text = "Kết quả dịch sẽ hiển thị tại đây.",
                            color = TextHint,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    } else {
                        SelectionContainer {
                            Text(
                                text = uiState.translatedText,
                                color = TextPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 27.sp,
                                fontFamily = NotoSansJP
                            )
                        }

                        if (uiState.readingKana.isNotBlank()) {
                            Text(
                                text = uiState.readingKana,
                                color = SakuraPink,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                fontFamily = NotoSansJP
                            )
                        }
                        if (uiState.romaji.isNotBlank()) {
                            Text(
                                text = uiState.romaji,
                                color = TextSecondary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
                        if (uiState.nuanceNote.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = InkMedium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = uiState.nuanceNote,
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

            // ── 7. Image Block-by-Block Translation ────────────────────
            if (uiState.imageBlocks.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = InkDark),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Chi tiết từng vùng trong ảnh (${uiState.imageBlocks.size})",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
                        uiState.imageBlocks.forEachIndexed { idx, block ->
                            if (idx > 0) {
                                HorizontalDivider(color = CardBorder, thickness = 0.6.dp)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val speak = if (uiState.translationMode == TranslationMode.JA_TO_VI) {
                                            block.original
                                        } else {
                                            block.translated
                                        }
                                        TtsManager.speak(context, speak, "", 1.0f)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = block.original,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = NotoSansJP
                                    )
                                    if (block.reading.isNotBlank()) {
                                        Text(
                                            text = block.reading,
                                            color = SakuraPink,
                                            fontSize = 11.sp,
                                            fontFamily = NotoSansJP
                                        )
                                    }
                                    Text(
                                        text = block.translated,
                                        color = GoldAccent,
                                        fontSize = 13.sp
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Nghe",
                                    tint = SakuraPink.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ── 8. Vocabulary Breakdown ────────────────────────────────
            if (uiState.breakdown.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = InkDark),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Phân tích từ vựng",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
                        uiState.breakdown.forEachIndexed { idx, word ->
                            if (idx > 0) {
                                HorizontalDivider(color = CardBorder, thickness = 0.6.dp)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        TtsManager.speak(context, word.surface, word.reading, 1.0f)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.widthIn(min = 76.dp, max = 140.dp)) {
                                    Text(
                                        text = word.surface,
                                        color = SakuraPink,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = NotoSansJP
                                    )
                                    if (word.reading.isNotBlank() && word.reading != word.surface) {
                                        Text(
                                            text = word.reading,
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            fontFamily = NotoSansJP
                                        )
                                    }
                                }
                                Text(
                                    text = word.meaning,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // ── 9. Recent History ──────────────────────────────────────
            if (uiState.history.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Dịch gần đây",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
                        TextButton(
                            onClick = viewModel::clearHistory,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Xóa lịch sử", color = TextSecondary, fontSize = 12.sp)
                        }
                    }

                    uiState.history.take(8).forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = InkDark,
                            border = BorderStroke(0.8.dp, CardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.restoreFromHistory(item) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.mode.label,
                                        color = SakuraPink,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = item.sourceText,
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = item.translatedText,
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontFamily = NotoSansJP
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showFullImageDialog && uiState.selectedImageUri != null) {
        Dialog(
            onDismissRequest = { showFullImageDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            var scale by remember { mutableFloatStateOf(1f) }
            var offset by remember { mutableStateOf(Offset.Zero) }
            val bmp = uiState.previewBitmap

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(InkBlack.copy(alpha = 0.96f))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            offset = if (newScale > 1f) {
                                Offset(offset.x + pan.x, offset.y + pan.y)
                            } else {
                                Offset.Zero
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                scale = 1f
                                offset = Offset.Zero
                            }
                        )
                    }
                    .padding(16.dp)
            ) {
                val imageModifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.Center)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )

                if (bmp != null) {
                    Image(
                        bitmap = remember(bmp) { bmp.asImageBitmap() },
                        contentDescription = "Xem toàn bộ ảnh",
                        contentScale = ContentScale.Fit,
                        modifier = imageModifier
                    )
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(uiState.selectedImageUri)
                            .size(Size.ORIGINAL)
                            .build(),
                        contentDescription = "Xem toàn bộ ảnh",
                        contentScale = ContentScale.Fit,
                        modifier = imageModifier
                    )
                }

                Button(
                    onClick = { showFullImageDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = InkDark, contentColor = TextPrimary),
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                ) {
                    Text("Đóng", fontWeight = FontWeight.Bold)
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = InkDark.copy(alpha = 0.8f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp)
                ) {
                    Text(
                        text = "Chụm hai ngón để phóng to · Chạm đúp để đặt lại",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
