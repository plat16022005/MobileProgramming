package com.group02.mobile.ui.screens.vocabulary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.group02.mobile.data.model.vocabulary.UserVocabulary
import com.group02.mobile.viewmodel.UserVocabularyViewModel
import com.group02.mobile.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyVocabularyScreen(
    viewModel: UserVocabularyViewModel,
    onNavigateToAddEdit: (String?) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val vocabularyList by viewModel.filteredList.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    Scaffold(
        containerColor = InkBlack,
        topBar = {
            TopAppBar(
                title = { 
                    Text("Từ của tôi", fontFamily = NotoSansJP, fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Trở lại")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val csvText = viewModel.exportToCsvText()
                        val sendIntent: android.content.Intent = android.content.Intent().apply {
                            action = android.content.Intent.ACTION_SEND
                            putExtra(android.content.Intent.EXTRA_TEXT, csvText)
                            type = "text/csv"
                        }
                        val shareIntent = android.content.Intent.createChooser(sendIntent, "Lưu danh sách từ")
                        context.startActivity(shareIntent)
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Xuất danh sách")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = InkDark,
                    titleContentColor = TextPrimary,
                    navigationIconContentColor = TextPrimary,
                    actionIconContentColor = SakuraPink
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigateToAddEdit(null) },
                containerColor = SakuraPink,
                contentColor = OnAccent,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Thêm từ mới")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.onSearchQueryChange(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                placeholder = { Text("Tìm kiếm...", color = TextHint) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = SakuraPink,
                    unfocusedBorderColor = CardBorder,
                    cursorColor = SakuraPink,
                    focusedContainerColor = InkDark,
                    unfocusedContainerColor = InkDark
                ),
                shape = RoundedCornerShape(12.dp)
            )

            if (vocabularyList.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isEmpty()) "Chưa có từ vựng nào. Hãy thêm từ đầu tiên!" else "Không tìm thấy từ nào.",
                        color = TextSecondary,
                        fontFamily = NotoSansJP,
                        fontSize = 16.sp
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(vocabularyList, key = { it.id }) { item ->
                        VocabularyItem(
                            item = item,
                            onEditClick = { onNavigateToAddEdit(item.id) },
                            onDeleteClick = { viewModel.deleteVocabulary(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VocabularyItem(
    item: UserVocabulary,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = InkDark),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    if (item.kanji.isNotEmpty()) {
                        Text(
                            text = item.kanji,
                            fontSize = 24.sp,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "(${item.hiragana})",
                            fontSize = 16.sp,
                            color = SakuraPink,
                            fontFamily = NotoSansJP
                        )
                    } else {
                        Text(
                            text = item.hiragana,
                            fontSize = 24.sp,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.meaning,
                    fontSize = 16.sp,
                    color = TextSecondary,
                    fontFamily = NotoSansJP
                )
            }
            
            IconButton(onClick = onEditClick) {
                Icon(Icons.Default.Edit, contentDescription = "Sửa", tint = SakuraPink)
            }
            IconButton(onClick = onDeleteClick) {
                Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = NihonRedLight)
            }
        }
    }
}
