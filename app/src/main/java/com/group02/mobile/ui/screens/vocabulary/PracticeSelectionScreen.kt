package com.group02.mobile.ui.screens.vocabulary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeSelectionScreen(
    onNavigateBack: () -> Unit,
    onNavigateToCustomPractice: () -> Unit,
    onNavigateToReadingPractice: () -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Luyện tập",
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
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
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Luyện tập",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontFamily = NotoSansJP
            )
            Text(
                text = "Nâng cao kỹ năng của bạn",
                fontSize = 16.sp,
                color = TextSecondary,
                fontFamily = NotoSansJP
            )
            Spacer(modifier = Modifier.height(40.dp))

            PracticeCard(
                title = "Luyện tập tùy chỉnh",
                subtitle = "Tạo bộ thẻ và bài kiểm tra riêng",
                jpText = "練習",
                onClick = onNavigateToCustomPractice
            )

            Spacer(modifier = Modifier.height(16.dp))

            PracticeCard(
                title = "Luyện đọc",
                subtitle = "Cải thiện kỹ năng đọc và phát âm",
                jpText = "読む",
                onClick = onNavigateToReadingPractice,
                accentColor = GoldAccent
            )
        }
    }
}

@Composable
fun PracticeCard(
    title: String,
    subtitle: String,
    jpText: String,
    onClick: () -> Unit,
    accentColor: androidx.compose.ui.graphics.Color = SakuraPink
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = InkDark),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = jpText,
                fontSize = 32.sp,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 14.sp,
                    fontFamily = NotoSansJP
                )
            }
        }
    }
}
