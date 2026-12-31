package com.group02.mobile.ui.screens.alphabet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.group02.mobile.data.model.alphabet.KanaType
import com.group02.mobile.data.repository.KanaRepository
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.TtsManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlphabetHomeScreen(
    onNavigateBack: () -> Unit,
    onSelectKanaType: (KanaType) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val basicRows = remember { KanaRepository.getBasicRows() }
    val compareRows = remember { basicRows.filter { it.rowId != "row_nn" } }

    var practicedSet by remember { mutableStateOf(KanaProgressStore.getPracticedChars(context)) }
    var selectedCompareRowId by remember { mutableStateOf("row_a") }
    var lastSpokenKey by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        practicedSet = KanaProgressStore.getPracticedChars(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                practicedSet = KanaProgressStore.getPracticedChars(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hiraPracticed = remember(practicedSet) {
        KanaProgressStore.countPracticedFromSet(practicedSet, basicRows, KanaType.HIRAGANA)
    }
    val kataPracticed = remember(practicedSet) {
        KanaProgressStore.countPracticedFromSet(practicedSet, basicRows, KanaType.KATAKANA)
    }
    val totalBasicPerScript = remember { basicRows.sumOf { it.characters.size } } // 46
    val totalCombined = totalBasicPerScript * 2
    val totalPracticed = hiraPracticed + kataPracticed

    val activeCompareRow = remember(selectedCompareRowId) {
        compareRows.find { it.rowId == selectedCompareRowId } ?: compareRows.first()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InkBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            NihonStyleTopBar(
                title = "Bảng Chữ Cái",
                jpCaption = "仮名",
                onNavigateBack = onNavigateBack
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Hero Banner Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = InkDark,
                    border = BorderStroke(1.dp, NihonRedLight.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        HeroGradientStart,
                                        HeroGradientMid,
                                        InkDark
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "あ・ア",
                            fontSize = 64.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP,
                            color = SakuraPink.copy(alpha = 0.09f),
                            modifier = Modifier.align(Alignment.TopEnd)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = GoldAccent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "Nền tảng tiếng Nhật",
                                    color = GoldAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            Text(
                                text = "Phòng luyện Kana",
                                color = TextPrimary,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = "Nghe chuẩn • Đối chiếu song song • Tập viết nét mờ",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                fontFamily = NotoSansJP
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tiến độ chữ cơ bản",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "$totalPracticed / $totalCombined chữ",
                                    color = GoldAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                            }

                            LinearProgressIndicator(
                                progress = {
                                    if (totalCombined > 0) (totalPracticed.toFloat() / totalCombined).coerceIn(0f, 1f) else 0f
                                },
                                color = SakuraPink,
                                trackColor = InkLight,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                        }
                    }
                }

                // 2. Two Redesigned Script Cards
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    KanaTypeCard(
                        title = "ひらがな",
                        subtitle = "Hiragana • Chữ mềm",
                        description = "Dùng cho từ thuần Nhật, trợ từ và đuôi động từ.",
                        iconText = "あ",
                        accent = SakuraPink,
                        sealBg = NihonRed.copy(alpha = 0.25f),
                        practiced = hiraPracticed,
                        totalBasic = totalBasicPerScript,
                        tags = listOf("46 cơ bản", "25 âm đục", "33 âm ghép"),
                        onClick = { onSelectKanaType(KanaType.HIRAGANA) }
                    )

                    KanaTypeCard(
                        title = "カタカナ",
                        subtitle = "Katakana • Chữ cứng",
                        description = "Dùng cho từ mượn nước ngoài, tên riêng và nhấn mạnh.",
                        iconText = "ア",
                        accent = GoldAccent,
                        sealBg = GoldAccent.copy(alpha = 0.16f),
                        practiced = kataPracticed,
                        totalBasic = totalBasicPerScript,
                        tags = listOf("Từ mượn", "46 cơ bản", "Âm đục & ghép"),
                        onClick = { onSelectKanaType(KanaType.KATAKANA) }
                    )
                }

                // 3. Parallel Quick Comparison Strip
                val hasWp = NihonlishThemeState.hasActiveWallpaper
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (hasWp) InkDarkSolid.copy(alpha = 0.90f) else Color.Transparent,
                        border = if (hasWp) BorderStroke(0.8.dp, CardBorder) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = if (hasWp) Modifier.padding(horizontal = 12.dp, vertical = 8.dp) else Modifier
                        ) {
                            Text(
                                text = "So sánh nhanh あ ↔ ア",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = "Chạm vào từng ô để nghe phát âm",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        compareRows.forEach { row ->
                            val selected = row.rowId == activeCompareRow.rowId
                            val shortLabel = when (row.rowId) {
                                "row_a" -> "A"
                                "row_k" -> "K"
                                "row_s" -> "S"
                                "row_t" -> "T"
                                "row_n" -> "N"
                                "row_h" -> "H"
                                "row_m" -> "M"
                                "row_y" -> "Y"
                                "row_r" -> "R"
                                "row_w" -> "W"
                                else -> row.rowNameDisplay.take(2)
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) SakuraPink else InkDark,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) SakuraPink else CardBorder
                                ),
                                modifier = Modifier.clickable { selectedCompareRowId = row.rowId }
                            ) {
                                Text(
                                    text = shortLabel,
                                    color = if (selected) OnAccent else TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    val slots = KanaLearningHints.alignedFiveColumnSlots(activeCompareRow)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        slots.forEach { ch ->
                            if (ch == null) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(106.dp)
                                        .background(InkDark.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                        .border(1.dp, CardBorder.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                )
                            } else {
                                val isSpoken = lastSpokenKey == ch.hiragana
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSpoken) HeroGradientStart else InkDark,
                                    border = BorderStroke(
                                        width = if (isSpoken) 1.5.dp else 1.dp,
                                        color = if (isSpoken) SakuraPink else CardBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(106.dp)
                                        .clickable {
                                            lastSpokenKey = ch.hiragana
                                            TtsManager.speak(context, ch.hiragana, ch.romaji)
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = ch.hiragana,
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SakuraPink,
                                            fontFamily = NotoSansJP
                                        )
                                        Text(
                                            text = ch.katakana,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldAccent,
                                            fontFamily = NotoSansJP
                                        )
                                        Text(
                                            text = ch.romaji,
                                            fontSize = 11.sp,
                                            color = TextSecondary,
                                            fontFamily = NotoSansJP
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Confusable Kana Spotlight Carousel
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (hasWp) InkDarkSolid.copy(alpha = 0.90f) else Color.Transparent,
                        border = if (hasWp) BorderStroke(0.8.dp, CardBorder) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = if (hasWp) Modifier.padding(horizontal = 12.dp, vertical = 8.dp) else Modifier
                        ) {
                            Text(
                                text = "Cặp chữ dễ nhầm",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = "Ghi nhớ mẹo phân biệt các chữ trông giống nhau",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(KanaLearningHints.confusableGroups) { group ->
                            val groupAccent = if (group.script == KanaType.HIRAGANA) SakuraPink else GoldAccent
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = InkDark,
                                border = BorderStroke(1.dp, groupAccent.copy(alpha = 0.35f)),
                                modifier = Modifier.width(268.dp)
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
                                            text = group.title,
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = NotoSansJP
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = groupAccent.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = if (group.script == KanaType.HIRAGANA) "Hiragana" else "Katakana",
                                                color = groupAccent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        group.chars.forEach { (glyph, romaji) ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = InkMedium,
                                                border = BorderStroke(1.dp, groupAccent.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable {
                                                        TtsManager.speak(context, glyph, romaji)
                                                    }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = glyph,
                                                        fontSize = 26.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = groupAccent,
                                                        fontFamily = NotoSansJP
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Text(
                                                            text = romaji,
                                                            fontSize = 11.sp,
                                                            color = TextSecondary,
                                                            fontFamily = NotoSansJP
                                                        )
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                            contentDescription = "Nghe",
                                                            tint = groupAccent.copy(alpha = 0.8f),
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = group.tip,
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        fontFamily = NotoSansJP
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun KanaTypeCard(
    title: String,
    subtitle: String,
    description: String,
    iconText: String,
    accent: Color = SakuraPink,
    sealBg: Color = NihonRedLight.copy(alpha = 0.2f),
    practiced: Int = 0,
    totalBasic: Int = 46,
    tags: List<String> = emptyList(),
    onClick: () -> Unit
) {
    val pct = if (totalBasic > 0) (practiced.toFloat() / totalBasic).coerceIn(0f, 1f) else 0f
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = InkDark,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accent.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(sealBg, RoundedCornerShape(16.dp))
                        .border(1.2.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = iconText,
                        fontSize = 42.sp,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 23.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = NotoSansJP
                    )
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = description,
                        fontSize = 12.sp,
                        color = TextSecondary,
                        fontFamily = NotoSansJP,
                        lineHeight = 16.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (tags.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = InkMedium,
                            border = BorderStroke(0.7.dp, CardBorder)
                        ) {
                            Text(
                                text = tag,
                                color = TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Đã luyện cơ bản",
                        color = TextHint,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "$practiced / $totalBasic",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                }
                LinearProgressIndicator(
                    progress = { pct },
                    color = accent,
                    trackColor = InkLight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
            }
        }
    }
}
