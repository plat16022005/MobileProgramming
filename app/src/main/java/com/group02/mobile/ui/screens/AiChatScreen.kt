package com.group02.mobile.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.group02.mobile.data.model.chat.ChatMessage
import com.group02.mobile.ui.theme.* 
import com.group02.mobile.viewmodel.AiChatViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(
    onNavigateBack: () -> Unit,
    viewModel: AiChatViewModel = viewModel()
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()

    val isLoading by viewModel.isLoading.collectAsState()
    val messages = viewModel.messages

    var isListening by remember { mutableStateOf(false) }
    var partialTextByVoice by remember { mutableStateOf("") }

    // ── BỘ XIN QUYỀN GHI ÂM TỰ ĐỘNG CHUẨN ANDROID JETPACK ──
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            isListening = true
            partialTextByVoice = ""
            viewModel.startListeningToUser(context) { partial ->
                partialTextByVoice = partial
            }
        } else {
            Toast.makeText(context, "Bổn tiểu thư cần quyền Mic để lắng nghe ngươi nói!", Toast.LENGTH_SHORT).show()
        }
    }

    // Khởi tạo bộ tai nghe STT ngay khi bước vào màn hình
    LaunchedEffect(Unit) {
        viewModel.initSpeechToText(context)
        viewModel.initializeChat()
    }

    // Tự động cuộn xuống dưới cùng mỗi khi có tin nhắn mới đổ về
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Trợ Lý Ảo Hanabi 🎆", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 18.sp)
                        Text(if (isLoading) "Đang suy nghĩ..." else "Đang trực tuyến", color = if (isLoading) NihonRedLight else Color.Green, fontSize = 12.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = NihonRedLight)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = InkDark)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(InkBlack) // Nền đen sâu thẳm quý tộc
                .padding(paddingValues)
        ) {
            // ── DANH SÁCH BONG BÓNG CHAT ──
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages) { message ->
                    ChatBubble(message = message)
                }
            }

            // Hiển thị dòng chữ người dùng đang nói theo thời gian thực (Realtime Preview)
            if (isListening && partialTextByVoice.isNotEmpty()) {
                Text(
                    text = "🎙️ Bạn đang nói: $partialTextByVoice",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // ── KHU VỰC ĐIỀU KHIỂN: NÚT BẤM MIC THẦN THÁNH ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(InkDark)
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                FloatingActionButton(
                    onClick = {
                        if (isListening) {
                            // Nếu đang nghe thì bấm vào để DỪNG và gửi mật lệnh
                            isListening = false
                            viewModel.stopListening()
                        } else {
                            // Nếu chưa nghe, kiểm tra quyền Microphone trước khi bật mic
                            val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (hasPermission) {
                                isListening = true
                                partialTextByVoice = ""
                                viewModel.startListeningToUser(context) { partial ->
                                    partialTextByVoice = partial
                                }
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    containerColor = if (isListening) Color.Red else NihonRedLight,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(percent = 50),
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Microphone Button",
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.isUser
    val alignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    val bubbleColor = if (isUser) NihonRedLight else CardBorder
    val textColor = TextPrimary
    val shape = if (isUser) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 0.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 0.dp, bottomEnd = 16.dp)
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Card(
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = bubbleColor),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!isUser && !message.japaneseText.isNullOrBlank()) {
                    Text(
                        text = message.japaneseText,
                        color = textColor,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        fontFamily = NotoSansJP
                    )
                    if (!message.vietnameseText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(
                            color = TextSecondary.copy(alpha = 0.35f),
                            thickness = 0.5.dp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = message.vietnameseText,
                            color = SakuraPink,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            fontStyle = FontStyle.Italic
                        )
                    }
                } else {
                    Text(
                        text = message.text,
                        color = textColor,
                        fontSize = 15.sp,
                        fontFamily = if (isUser) null else NotoSansJP
                    )
                }
            }
        }
    }
}