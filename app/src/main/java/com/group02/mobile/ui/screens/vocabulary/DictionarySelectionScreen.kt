package com.group02.mobile.ui.screens.vocabulary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
fun DictionarySelectionScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAlphabet: () -> Unit,
    onNavigateToDictionary: () -> Unit,
    onNavigateToKanji: () -> Unit,
    onNavigateToRadicals: () -> Unit = {},
    onNavigateToCounters: () -> Unit = {},
    onNavigateToExpressions: () -> Unit = {},
    onNavigateToAteji: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Tra cứu",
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = InkDark)
            )
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Kho Tra cứu & Học tập",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontFamily = NotoSansJP
            )
            Text(
                text = "Tra cứu nhanh mọi lúc, không cần kết nối mạng",
                fontSize = 13.sp,
                color = GoldAccent,
                fontFamily = NotoSansJP
            )
            Spacer(modifier = Modifier.height(8.dp))

            SelectionCard(
                title = "Bảng chữ cái",
                subtitle = "Hiragana & Katakana (215 ký tự)",
                jpText = "文字",
                onClick = onNavigateToAlphabet
            )

            SelectionCard(
                title = "Từ điển Nhật–Việt",
                subtitle = "23.119 từ · Furigana · Trọng âm · Chia thể",
                jpText = "辞書",
                onClick = onNavigateToDictionary
            )

            SelectionCard(
                title = "Hán tự (Kanji)",
                subtitle = "13.108 Kanji · 6.416 nét viết động · Từ ghép",
                jpText = "漢字",
                onClick = onNavigateToKanji
            )

            SelectionCard(
                title = "Bộ thủ Kanji",
                subtitle = "Tra 253 bộ thủ theo số nét & chữ liên quan",
                jpText = "部首",
                onClick = onNavigateToRadicals
            )

            SelectionCard(
                title = "Lượng từ tiếng Nhật",
                subtitle = "125 cách đếm thông dụng kèm phát âm",
                jpText = "助数",
                onClick = onNavigateToCounters
            )

            SelectionCard(
                title = "Thành ngữ & Cụm từ",
                subtitle = "13.220 biểu đạt tự nhiên N5–N1",
                jpText = "慣用",
                onClick = onNavigateToExpressions
            )

            SelectionCard(
                title = "Từ Ateji (Mượn âm)",
                subtitle = "239 từ ghép Kanji theo âm đọc (寿司, 珈琲...)",
                jpText = "当て",
                onClick = onNavigateToAteji
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun SelectionCard(
    title: String,
    subtitle: String,
    jpText: String,
    onClick: () -> Unit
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
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = jpText,
                fontSize = 28.sp,
                color = SakuraPink,
                fontWeight = FontWeight.Bold,
                fontFamily = NotoSansJP
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontFamily = NotoSansJP
                )
            }
        }
    }
}
