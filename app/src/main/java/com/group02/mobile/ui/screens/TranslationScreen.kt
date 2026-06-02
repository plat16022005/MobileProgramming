package com.group02.mobile.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.group02.mobile.viewmodel.TranslationMode
import com.group02.mobile.viewmodel.TranslationUiState
import com.group02.mobile.viewmodel.TranslationViewModel

// Reuse colors or define similar ones
private val BackgroundDark = Color(0xFF0D0D0F)
private val SurfaceDark = Color(0xFF1A1A2E)
private val AccentBlue = Color(0xFF4F8EF7)
private val AccentPurple = Color(0xFF9B59B6)
private val AccentTeal = Color(0xFF00CED1)
private val TextPrimary = Color(0xFFF0F0F5)
private val TextSecondary = Color(0xFF9B9BB5)
private val OverlayDark = Color(0xCC0D0D1A)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslationScreen(
    onNavigateBack: () -> Unit,
    viewModel: TranslationViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.onImagePicked(it, context) }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Dịch Thuật",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = BackgroundDark
                )
            )
        },
        containerColor = BackgroundDark
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LanguageModeSelector(
                    currentMode = uiState.translationMode,
                    onModeSelected = viewModel::switchTranslationMode
                )
                
                Spacer(modifier = Modifier.width(16.dp))
                
                IconButton(
                    onClick = { galleryLauncher.launch("image/*") },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceDark)
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        Icons.Default.Image,
                        contentDescription = "Chọn ảnh",
                        tint = AccentTeal
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Input Section
            Text(
                text = if (uiState.translationMode == TranslationMode.JA_TO_VI) "Tiếng Nhật" else "Tiếng Việt",
                color = AccentTeal,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            OutlinedTextField(
                value = uiState.inputText,
                onValueChange = viewModel::onInputTextChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp),
                placeholder = { Text("Nhập văn bản cần dịch...", color = TextSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = AccentBlue,
                    unfocusedBorderColor = Color(0x33FFFFFF),
                    cursorColor = AccentBlue,
                    focusedContainerColor = SurfaceDark,
                    unfocusedContainerColor = SurfaceDark
                ),
                shape = RoundedCornerShape(16.dp),
                trailingIcon = {
                    if (uiState.inputText.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearInput) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextSecondary)
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Result Section
            Text(
                text = if (uiState.translationMode == TranslationMode.JA_TO_VI) "Bản dịch Tiếng Việt" else "Bản dịch Tiếng Nhật",
                color = AccentBlue,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(OverlayDark)
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(listOf(AccentBlue, AccentPurple)),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(16.dp)
            ) {
                if (uiState.isTranslating) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = AccentBlue
                    )
                } else {
                    Text(
                        text = uiState.translatedText.ifEmpty { "Kết quả dịch sẽ hiện ở đây" },
                        color = if (uiState.translatedText.isEmpty()) TextSecondary else TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 24.sp
                    )
                }
            }

            uiState.errorMessage?.let { msg ->
                Spacer(modifier = Modifier.height(16.dp))
                ErrorBanner(msg)
            }
        }
    }
}

@Composable
private fun LanguageModeSelector(
    currentMode: TranslationMode,
    onModeSelected: (TranslationMode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50.dp))
                .background(Brush.horizontalGradient(listOf(AccentBlue, AccentPurple)))
                .clickable { expanded = true }
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⇄", color = Color.White, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            Text(currentMode.label, color = Color.White,
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Default.ArrowDropDown, contentDescription = null,
                tint = Color.White, modifier = Modifier.size(20.dp))
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(SurfaceDark)
        ) {
            TranslationMode.entries.forEach { mode ->
                val selected = mode == currentMode
                DropdownMenuItem(
                    text = {
                        Text(
                            text = mode.label,
                            color = if (selected) AccentBlue else TextPrimary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 14.sp
                        )
                    },
                    onClick = { onModeSelected(mode); expanded = false },
                    leadingIcon = if (selected) ({
                        Text("⇄", color = AccentBlue, fontSize = 14.sp)
                    }) else null
                )
            }
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xBBB71C1C))
            .padding(12.dp)
    ) {
        Text(message, color = Color.White, fontSize = 13.sp)
    }
}
