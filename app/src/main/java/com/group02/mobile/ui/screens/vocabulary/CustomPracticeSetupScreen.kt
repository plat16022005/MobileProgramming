package com.group02.mobile.ui.screens.vocabulary

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.vocabulary.PracticeMode
import com.group02.mobile.viewmodel.CustomPracticeViewModel
import com.group02.mobile.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomPracticeSetupScreen(
    viewModel: CustomPracticeViewModel,
    onNavigateBack: () -> Unit,
    onStartPractice: (com.group02.mobile.data.model.vocabulary.PracticeSession) -> Unit
) {
    val selectedVocabularies by viewModel.selectedVocabularies.collectAsState()
    val selectedMode by viewModel.practiceMode.collectAsState()
    val isReady by viewModel.sessionReady.collectAsState()
    val importError by viewModel.importError.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.importFromCsv(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.clearSelection()
    }

    Scaffold(
        containerColor = InkBlack,
        topBar = {
            TopAppBar(
                title = { 
                    Text("Luyện tập Tùy chỉnh", fontFamily = NotoSansJP, fontWeight = FontWeight.Bold) 
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Trở về")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = InkDark,
                    titleContentColor = TextPrimary,
                    navigationIconContentColor = TextPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Phần 1: Chọn nguồn từ vựng
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = InkDark),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Nguồn từ vựng", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary, fontFamily = NotoSansJP)
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { viewModel.loadAllMyVocabularies() },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SakuraPink, contentColor = OnAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Từ kho của tôi", fontWeight = FontWeight.Bold, fontFamily = NotoSansJP)
                        }
                        Button(
                            onClick = { filePickerLauncher.launch("text/*") },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CardBorder, contentColor = TextPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Nhập tệp từ", fontWeight = FontWeight.Bold, fontFamily = NotoSansJP)
                        }
                    }

                    if (importError != null) {
                        Text(text = importError!!, color = NihonRedLight, fontFamily = NotoSansJP, fontSize = 14.sp)
                    }
                }
            }

            // Phần 2: Bộ từ đã chọn
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = InkDark),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedVocabularies.size} từ đã chọn",
                            fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary, fontFamily = NotoSansJP
                        )
                        if (selectedVocabularies.isNotEmpty()) {
                            TextButton(onClick = { viewModel.clearSelection() }) {
                                Text("Xóa hết", color = NihonRedLight, fontFamily = NotoSansJP, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    if (selectedVocabularies.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(selectedVocabularies) { item ->
                                InputChip(
                                    selected = false,
                                    onClick = { },
                                    label = { Text(if (item.kanji.isNotEmpty()) item.kanji else item.hiragana, color = TextPrimary, fontFamily = NotoSansJP) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Xóa",
                                            tint = SakuraPink,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { viewModel.removeVocabulary(item.id) }
                                        )
                                    },
                                    colors = InputChipDefaults.inputChipColors(containerColor = InkBlack)
                                )
                            }
                        }
                    } else {
                        Text("Chưa có từ nào được chọn.", color = TextSecondary, fontFamily = NotoSansJP)
                    }
                }
            }

            // Phần 3: Chọn chế độ
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = InkDark),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Chế độ luyện tập", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary, fontFamily = NotoSansJP)

                    val modes = listOf(
                        PracticeMode.STUDY to "Học từ",
                        PracticeMode.FLASHCARD to "Flashcard",
                        PracticeMode.QUIZ to "Trắc nghiệm",
                        PracticeMode.CHALLENGE to "Thử thách"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        modes.forEach { (mode, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setPracticeMode(mode) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedMode == mode,
                                    onClick = { viewModel.setPracticeMode(mode) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = SakuraPink,
                                        unselectedColor = TextSecondary
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(label, color = TextPrimary, fontSize = 16.sp, fontFamily = NotoSansJP)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    val session = viewModel.startSession()
                    if (session != null) {
                        onStartPractice(session)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = isReady,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SakuraPink,
                    contentColor = OnAccent,
                    disabledContainerColor = CardBorder,
                    disabledContentColor = TextSecondary
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Bắt đầu luyện tập", fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = NotoSansJP)
            }
        }
    }
}
