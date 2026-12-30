package com.group02.mobile.ui.screens.vocabulary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.components.*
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
    onNavigateToAteji: () -> Unit = {},
    onNavigateToGrammarList: () -> Unit = {},
    onNavigateToTranslation: () -> Unit = {}
) {
    val hasWp = NihonlishThemeState.hasActiveWallpaper
    val topBarColor = if (hasWp) {
        InkDarkSolid.copy(alpha = if (NihonlishThemeState.isDarkMode) 0.90f else 0.94f)
    } else {
        InkDark
    }
    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = "Tra cứu & Công cụ",
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 20.sp
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = topBarColor
                    )
                )
                HorizontalDivider(color = CardBorder, thickness = 0.8.dp)
            }
        },
        containerColor = InkBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val uiStyle = NihonlishThemeState.uiStyle
            // Hero Washi Header Banner
            NihonStyleCard(
                large = true,
                accentStripeColor = NihonRedLight,
                borderColor = CardBorder,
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
                        .padding(18.dp)
                ) {
                    Text(
                        text = "辞書",
                        fontSize = 58.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = NotoSansJP,
                        color = GoldAccent.copy(alpha = 0.12f),
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        NihonStyleBadge(
                            text = "Ngoại tuyến 100%",
                            accent = NihonRedLight
                        )
                        Text(
                            text = "Kho Tra cứu Nhật – Việt",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = "Từ điển • Hán tự • Ngữ pháp • Dịch thuật nhanh",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            fontFamily = NotoSansJP
                        )
                    }
                }
            }

            // Core Tools (Grid in Classic/3D, Book Index in Editorial)
            NihonStyleSectionHeader(
                title = "Công cụ chính",
                jpCaption = "道具"
            )

            val coreTools = listOf(
                Triple("Từ điển Nhật–Việt", "23.119 từ · Trọng âm", "辞書") to (GoldAccent to onNavigateToDictionary),
                Triple("Hán tự (Kanji)", "13.108 chữ · Nét viết", "漢字") to (NihonRedLight to onNavigateToKanji),
                Triple("Ngữ pháp JLPT", "N5 → N1 · Bài tập", "文法") to (AizomeIndigo to onNavigateToGrammarList),
                Triple("Dịch thuật nhanh", "Dịch câu Nhật – Việt", "翻訳") to (SuccessGreen to onNavigateToTranslation)
            )

            if (uiStyle == NihonlishUiStyle.WASHI_EDITORIAL) {
                NihonStyleCard(accentStripeColor = GoldAccent, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        coreTools.forEachIndexed { idx, (info, styleAction) ->
                            val (title, subtitle, jpMark) = info
                            val (accent, action) = styleAction
                            EditorialLookupRow(title, subtitle, jpMark, accent, action)
                            if (idx < coreTools.lastIndex) {
                                HorizontalDivider(
                                    color = CardBorder,
                                    thickness = 0.8.dp,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    coreTools.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { (info, styleAction) ->
                                val (title, subtitle, jpMark) = info
                                val (accent, action) = styleAction
                                WashiToolTile(
                                    title = title,
                                    subtitle = subtitle,
                                    jpMark = jpMark,
                                    accent = accent,
                                    onClick = action,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Featured Alphabet Card
            NihonStyleCard(
                large = true,
                borderColor = SakuraPink.copy(alpha = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) 0.7f else 0.38f),
                accentStripeColor = SakuraPink,
                onClick = onNavigateToAlphabet,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(SakuraPinkLight.copy(alpha = 0.65f), InkDark)
                            )
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val alphaShape = when (uiStyle) {
                        NihonlishUiStyle.WASHI_EDITORIAL -> RoundedCornerShape(3.dp)
                        NihonlishUiStyle.PLAYFUL_3D -> RoundedCornerShape(16.dp)
                        NihonlishUiStyle.CLASSIC -> RoundedCornerShape(14.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(SakuraPink.copy(alpha = 0.14f), alphaShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "あア",
                            fontSize = 20.sp,
                            color = SakuraPink,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bảng chữ cái",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = "Hiragana & Katakana · Bảng 5 cột & tập viết",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontFamily = NotoSansJP
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = SakuraPink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Deep Reference Section
            NihonStyleSectionHeader(
                title = "Tham khảo chuyên sâu",
                jpCaption = "資料"
            )

            val refTools = listOf(
                Triple("Bộ thủ Kanji", "253 bộ theo số nét", "部首") to (AizomeIndigo to onNavigateToRadicals),
                Triple("Lượng từ", "125 cách đếm chuẩn", "助数") to (WarningOrange to onNavigateToCounters),
                Triple("Thành ngữ & Cụm từ", "13.220 biểu đạt N5–N1", "慣用") to (SuccessGreen to onNavigateToExpressions),
                Triple("Từ Ateji", "239 từ mượn âm (寿司...)", "当て") to (NihonRedLight to onNavigateToAteji)
            )

            if (uiStyle == NihonlishUiStyle.WASHI_EDITORIAL) {
                NihonStyleCard(accentStripeColor = NihonRedLight, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        refTools.forEachIndexed { idx, (info, styleAction) ->
                            val (title, subtitle, jpMark) = info
                            val (accent, action) = styleAction
                            EditorialLookupRow(title, subtitle, jpMark, accent, action)
                            if (idx < refTools.lastIndex) {
                                HorizontalDivider(
                                    color = CardBorder,
                                    thickness = 0.8.dp,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    refTools.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { (info, styleAction) ->
                                val (title, subtitle, jpMark) = info
                                val (accent, action) = styleAction
                                WashiToolTile(
                                    title = title,
                                    subtitle = subtitle,
                                    jpMark = jpMark,
                                    accent = accent,
                                    onClick = action,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EditorialLookupRow(
    title: String,
    subtitle: String,
    jpMark: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(2.dp),
            color = accent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
        ) {
            Box(
                modifier = Modifier.size(width = 48.dp, height = 38.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = jpMark,
                    color = accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NotoSansJP
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = TextHint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun WashiToolTile(
    title: String,
    subtitle: String,
    jpMark: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiStyle = NihonlishThemeState.uiStyle
    NihonStyleCard(
        borderColor = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) accent.copy(alpha = 0.72f) else CardBorder,
        ledgeColor = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) darkenFor3DLedge(accent, 0.72f) else null,
        accentStripeColor = accent,
        onClick = onClick,
        modifier = modifier.height(114.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) 0.14f else 0.06f), Color.Transparent)
                    )
                )
                .padding(13.dp)
        ) {
            Text(
                text = jpMark,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent.copy(alpha = 0.10f),
                fontFamily = NotoSansJP,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                NihonStyleBadge(text = jpMark, accent = accent)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) FontWeight.ExtraBold else FontWeight.Bold,
                        fontFamily = NotoSansJP,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = InkDark,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp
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
