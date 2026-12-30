package com.group02.mobile.ui.screens.vocabulary

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.vocabulary.UserVocabulary
import com.group02.mobile.viewmodel.UiState
import com.group02.mobile.viewmodel.UserVocabularyViewModel
import com.group02.mobile.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditVocabularyScreen(
    vocabularyId: String?,
    viewModel: UserVocabularyViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val vocabularyList by viewModel.vocabularyList.collectAsState()
    
    val editingItem = remember(vocabularyId, vocabularyList) {
        vocabularyList.find { it.id == vocabularyId }
    }

    var kanji by remember { mutableStateOf(editingItem?.kanji ?: "") }
    var hiragana by remember { mutableStateOf(editingItem?.hiragana ?: "") }
    var romaji by remember { mutableStateOf(editingItem?.romaji ?: "") }
    var meaning by remember { mutableStateOf(editingItem?.meaning ?: "") }

    val isEditing = vocabularyId != null
    val isValid = hiragana.isNotBlank() && meaning.isNotBlank()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.importFromCsv(uri)
        }
    }

    LaunchedEffect(uiState) {
        if (uiState is UiState.Success) {
            viewModel.resetUiState()
            onNavigateBack()
        }
    }

    Scaffold(
        containerColor = InkBlack,
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = if (isEditing) "Chỉnh sửa từ" else "Thêm từ mới",
                        fontFamily = NotoSansJP, 
                        fontWeight = FontWeight.Bold
                    ) 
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedBorderColor = SakuraPink,
                unfocusedBorderColor = CardBorder,
                cursorColor = SakuraPink,
                focusedContainerColor = InkDark,
                unfocusedContainerColor = InkDark,
                focusedLabelColor = SakuraPink,
                unfocusedLabelColor = TextSecondary
            )
            val shape = RoundedCornerShape(12.dp)

            OutlinedTextField(
                value = kanji,
                onValueChange = { kanji = it },
                label = { Text("Kanji / Katakana (Tùy chọn)") },
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
                shape = shape
            )

            OutlinedTextField(
                value = hiragana,
                onValueChange = { hiragana = it },
                label = { Text("Hiragana *") },
                modifier = Modifier.fillMaxWidth(),
                isError = hiragana.isBlank(),
                colors = colors,
                shape = shape
            )

            OutlinedTextField(
                value = romaji,
                onValueChange = { romaji = it },
                label = { Text("Romaji (Tùy chọn)") },
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
                shape = shape
            )

            OutlinedTextField(
                value = meaning,
                onValueChange = { meaning = it },
                label = { Text("Ý nghĩa (Tiếng Việt) *") },
                modifier = Modifier.fillMaxWidth(),
                isError = meaning.isBlank(),
                colors = colors,
                shape = shape
            )

            Button(
                onClick = {
                    if (isEditing && editingItem != null) {
                        viewModel.updateVocabulary(
                            editingItem.copy(
                                kanji = kanji.trim(),
                                hiragana = hiragana.trim(),
                                romaji = romaji.trim(),
                                meaning = meaning.trim()
                            )
                        )
                    } else {
                        viewModel.addVocabulary(
                            kanji = kanji.trim(),
                            hiragana = hiragana.trim(),
                            romaji = romaji.trim(),
                            meaning = meaning.trim()
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = isValid && uiState !is UiState.Loading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SakuraPink,
                    contentColor = OnAccent,
                    disabledContainerColor = CardBorder,
                    disabledContentColor = TextSecondary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (uiState is UiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = InkDark)
                } else {
                    Text("Lưu", fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = NotoSansJP)
                }
            }

            if (!isEditing) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = CardBorder)
                
                Text(
                    text = "Hoặc nhập từ tệp danh sách",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontFamily = NotoSansJP
                )
                
                Button(
                    onClick = { filePickerLauncher.launch("text/*") },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = InkDark,
                        contentColor = SakuraPink
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SakuraPink)
                ) {
                    Text("Chọn tệp danh sách", fontSize = 16.sp, fontWeight = FontWeight.Medium, fontFamily = NotoSansJP)
                }
            }

            if (uiState is UiState.Error) {
                Text(
                    text = (uiState as UiState.Error).message,
                    color = NihonRedLight,
                    fontSize = 14.sp,
                    fontFamily = NotoSansJP
                )
            }
        }
    }
}
