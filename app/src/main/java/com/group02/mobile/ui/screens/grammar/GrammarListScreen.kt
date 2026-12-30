package com.group02.mobile.ui.screens.grammar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.GrammarViewModel

private data class GrammarLevelMeta(
    val label: String,
    val kanji: String,
    val description: String,
    val hintVi: String
)

private val grammarLevelMetas = mapOf(
    "N5" to GrammarLevelMeta("N5", "初", "Người mới bắt đầu", "Cấu trúc câu cơ bản & giao tiếp hàng ngày"),
    "N4" to GrammarLevelMeta("N4", "基", "Sơ cấp", "Liên kết câu, thể điều kiện & lịch sự"),
    "N3" to GrammarLevelMeta("N3", "中", "Trung cấp", "Diễn đạt tự nhiên, sắc thái & đọc hiểu"),
    "N2" to GrammarLevelMeta("N2", "上", "Nâng cao", "Văn viết, học thuật & công sở"),
    "N1" to GrammarLevelMeta("N1", "極", "Thành thạo", "Biểu đạt trang trọng & văn chương")
)

@Composable
internal fun grammarLevelAccent(level: String): Color = when (level) {
    "N5" -> SuccessGreen
    "N4" -> AizomeIndigo
    "N3" -> GoldAccent
    "N2" -> if (NihonlishThemeState.isDarkMode) Color(0xFFA78BFA) else Color(0xFF6D28D9)
    "N1" -> NihonRedLight
    else -> SakuraPink
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrammarListScreen(
    viewModel: GrammarViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToLevel: (String) -> Unit,
    // Legacy param kept for NavGraph compatibility (unused here)
    onGrammarClick: (com.group02.mobile.data.model.grammar.Grammar) -> Unit = {}
) {
    val countByLevel by viewModel.grammarCountByLevel.collectAsState()
    val isCountLoading by viewModel.isCountLoading.collectAsState()
    val totalCount = countByLevel.values.sum()
    val uiStyle = NihonlishThemeState.uiStyle

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Ngữ Pháp JLPT",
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
            // ── Modern Hero Banner ────────────────────────────────
            NihonStyleCard(
                large = true,
                borderColor = GoldAccent.copy(alpha = 0.5f),
                accentStripeColor = NihonRedLight,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(HeroGradientStart, HeroGradientMid, InkDark)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Text(
                        text = "文法",
                        fontSize = 58.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = NotoSansJP,
                        color = NihonRedLight.copy(alpha = 0.12f),
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NihonStyleBadge(
                            text = "JLPT N5 – N1",
                            accent = NihonRedLight
                        )
                        Text(
                            text = "Kho Ngữ pháp JLPT",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = if (totalCount > 0) {
                                "$totalCount mẫu ngữ pháp · Ví dụ & bài tập riêng"
                            } else {
                                "Giải thích dễ hiểu · Ví dụ & bài tập riêng"
                            },
                            fontSize = 12.sp,
                            color = TextSecondary,
                            fontFamily = NotoSansJP
                        )
                    }
                }
            }

            NihonStyleSectionHeader(
                title = "Chọn cấp độ",
                jpCaption = "級別"
            )

            // ── Level Cards ───────────────────────────────────────
            if (uiStyle == NihonlishUiStyle.WASHI_EDITORIAL) {
                NihonStyleCard(
                    accentStripeColor = AizomeIndigo,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        viewModel.levels.forEachIndexed { idx, level ->
                            val meta = grammarLevelMetas[level] ?: GrammarLevelMeta(level, "文", "", "")
                            val accent = grammarLevelAccent(level)
                            val count = countByLevel[level]
                            EditorialGrammarLevelRow(
                                meta = meta,
                                accent = accent,
                                count = count,
                                isLoading = isCountLoading && count == null,
                                onClick = { onNavigateToLevel(level) }
                            )
                            if (idx < viewModel.levels.lastIndex) {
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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    viewModel.levels.forEach { level ->
                        val meta = grammarLevelMetas[level] ?: GrammarLevelMeta(level, "文", "", "")
                        val accent = grammarLevelAccent(level)
                        val count = countByLevel[level]
                        ModernGrammarLevelCard(
                            meta = meta,
                            accent = accent,
                            count = count,
                            isLoading = isCountLoading && count == null,
                            onClick = { onNavigateToLevel(level) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ModernGrammarLevelCard(
    meta: GrammarLevelMeta,
    accent: Color,
    count: Int?,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    val uiStyle = NihonlishThemeState.uiStyle
    val iconShape = when (uiStyle) {
        NihonlishUiStyle.PLAYFUL_3D -> RoundedCornerShape(16.dp)
        NihonlishUiStyle.WASHI_EDITORIAL -> RoundedCornerShape(3.dp)
        NihonlishUiStyle.CLASSIC -> RoundedCornerShape(14.dp)
    }

    NihonStyleCard(
        borderColor = accent.copy(alpha = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) 0.72f else 0.42f),
        ledgeColor = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) darkenFor3DLedge(accent, 0.72f) else null,
        accentStripeColor = accent,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accent.copy(alpha = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) 0.14f else 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(iconShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(
                        width = if (uiStyle == NihonlishUiStyle.PLAYFUL_3D) 1.8.dp else 1.dp,
                        color = accent.copy(alpha = 0.55f),
                        shape = iconShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = meta.kanji,
                    fontSize = 28.sp,
                    fontFamily = NotoSansJP,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "JLPT ${meta.label}",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        fontFamily = NotoSansJP
                    )
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                    } else if (count != null) {
                        NihonStyleBadge(
                            text = "$count mẫu",
                            accent = accent
                        )
                    }
                }
                Text(
                    text = meta.description,
                    fontSize = 13.sp,
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = NotoSansJP
                )
                if (meta.hintVi.isNotBlank()) {
                    Text(
                        text = meta.hintVi,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextHint,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun EditorialGrammarLevelRow(
    meta: GrammarLevelMeta,
    accent: Color,
    count: Int?,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .let { mod ->
                mod
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(2.dp),
            color = accent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
            onClick = onClick
        ) {
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = meta.kanji,
                    color = accent,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
            }
        }
        Surface(
            color = Color.Transparent,
            onClick = onClick,
            modifier = Modifier.weight(1f)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "JLPT ${meta.label}",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                    if (!isLoading && count != null) {
                        Text(
                            text = "· $count mẫu",
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = "${meta.description} — ${meta.hintVi}",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
        IconButton(onClick = onClick, modifier = Modifier.size(28.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextHint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
