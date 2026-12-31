package com.group02.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.data.model.srs.SrsData
import com.group02.mobile.ui.components.*
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import com.group02.mobile.viewmodel.ReviewViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyLessonScreen(
    viewModel: ReviewViewModel,
    onNavigateBack: () -> Unit
) {
    val dailyWords by viewModel.dailyNewWords.collectAsState()
    val learnedIds by viewModel.learnedDailyWordIds.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        SoundEffectManager.init(context)
        viewModel.fetchDailyNewWords()
    }

    val learnedCount = learnedIds.size
    val totalCount = dailyWords.size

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
            // ── Top Bar ────────────────────────────────────────────────────────
            NihonStyleTopBar(
                title = "Từ cần học hôm nay",
                jpCaption = "学習",
                onNavigateBack = onNavigateBack,
                titleContent = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Từ cần học hôm nay",
                            fontFamily = NotoSansJP,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            fontSize = 18.sp
                        )
                        if (totalCount > 0) {
                            val remainingCount = totalCount - learnedCount
                            Text(
                                text = "Còn $remainingCount từ chưa thuộc",
                                color = GoldAccent,
                                fontSize = 12.sp,
                                fontFamily = NotoSansJP
                            )
                        }
                    }
                }
            )

            // ── Progress Card ──────────────────────────────────────────────────
            if (totalCount > 0) {
                NihonStyleCard(
                    containerColor = InkDarkSolid,
                    borderColor = CardBorder,
                    accentStripeColor = GoldAccent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tiến độ hôm nay",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = "$learnedCount/$totalCount từ",
                                color = GoldAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        NihonStyleProgressBar(
                            progress = learnedCount.toFloat() / totalCount,
                            color = GoldAccent,
                            trackColor = InkLight,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // ── Content ────────────────────────────────────────────────────────
            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GoldAccent)
                    }
                }

                dailyWords.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            NihonResultSummaryCard(
                                outcome = NihonResultOutcome.VICTORY,
                                badgeText = "完了 · HOÀN THÀNH HÔM NAY",
                                title = "Đã hoàn thành tất cả từ mới!",
                                subtitle = "Hôm nay chưa có từ mới cần học thêm. Hãy ôn tập hoặc quay lại vào ngày mai nhé!",
                                stats = listOf(
                                    NihonResultStat(
                                        label = "Trạng thái",
                                        value = "Hoàn tất",
                                        valueColor = SuccessGreen
                                    )
                                ),
                                emblem = {
                                    NihonAccuracyRing(
                                        pct = 100,
                                        subtitle = "Xong hôm nay"
                                    )
                                }
                            )
                            NihonStyleButton(
                                onClick = onNavigateBack,
                                containerColor = NihonRedLight,
                                contentColor = OnAccentLight,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Quay lại Trang chủ", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(dailyWords) { _, wordItem ->
                            val isLearned = wordItem.wordId in learnedIds
                            DailyWordItem(
                                word = wordItem,
                                isLearned = isLearned,
                                onToggleLearned = {
                                    if (!isLearned) {
                                        SoundEffectManager.playCollectSound()
                                        viewModel.markWordAsLearned(wordItem)
                                    }
                                },
                                onSpeak = {
                                    val speakText = wordItem.hiragana.ifEmpty { wordItem.word }
                                    TtsManager.speak(context, speakText, "")
                                }
                            )
                        }

                        // Completion banner
                        if (learnedCount == totalCount && totalCount > 0) {
                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                                NihonResultSummaryCard(
                                    outcome = NihonResultOutcome.VICTORY,
                                    badgeText = "完了 · MỤC TIÊU HÔM NAY",
                                    title = "Tuyệt vời! Học xong $totalCount từ!",
                                    subtitle = "Tất cả từ đã được thêm vào hệ thống ôn tập thông minh. Quay lại ngày mai nhé!",
                                    stats = listOf(
                                        NihonResultStat(
                                            label = "Từ mới đã học",
                                            value = "$totalCount từ",
                                            valueColor = GoldAccent
                                        ),
                                        NihonResultStat(
                                            label = "Trạng thái",
                                            value = "Hoàn thành",
                                            valueColor = SuccessGreen
                                        )
                                    ),
                                    emblem = {
                                        NihonAccuracyRing(
                                            pct = 100,
                                            subtitle = "$totalCount/$totalCount từ"
                                        )
                                    }
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                NihonStyleButton(
                                    onClick = onNavigateBack,
                                    containerColor = GoldAccent,
                                    contentColor = OnAccent,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Hoàn thành", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyWordItem(
    word: SrsData,
    isLearned: Boolean,
    onToggleLearned: () -> Unit,
    onSpeak: () -> Unit
) {
    NihonStyleCard(
        borderColor = if (isLearned) GoldAccent.copy(alpha = 0.6f) else CardBorder,
        accentStripeColor = if (isLearned) GoldAccent else SakuraPink,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // ── Header: word info + action buttons ────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Word info column
                Column(modifier = Modifier.weight(1f)) {
                    val displayWord = word.word.ifEmpty { word.hiragana }
                    Text(
                        text = displayWord,
                        fontSize = 28.sp,
                        color = TextPrimary,
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold
                    )
                    if (word.hiragana.isNotEmpty() && word.hiragana != word.word) {
                        Text(
                            text = word.hiragana,
                            fontSize = 16.sp,
                            color = SakuraPink,
                            fontFamily = NotoSansJP
                        )
                    }
                    if (word.romaji.isNotEmpty()) {
                        Text(
                            text = word.romaji,
                            fontSize = 14.sp,
                            color = TextSecondary,
                            fontFamily = NotoSansJP
                        )
                    }
                }

                // Action buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // "Đã thuộc" toggle
                    NihonStyleIconButton(
                        onClick = onToggleLearned,
                        containerColor = if (isLearned) GoldAccent.copy(alpha = 0.18f) else InkMedium,
                        size = 40.dp
                    ) {
                        Icon(
                            imageVector = if (isLearned) Icons.Filled.CheckCircle
                                          else Icons.Outlined.CheckCircle,
                            contentDescription = "Đã thuộc",
                            tint = if (isLearned) GoldAccent else TextHint,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    // TTS button
                    NihonStyleIconButton(
                        onClick = onSpeak,
                        containerColor = InkMedium,
                        size = 40.dp
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Phát âm",
                            tint = SakuraPink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = CardBorder)
            Spacer(modifier = Modifier.height(12.dp))

            // ── Vietnamese meaning ────────────────────────────────────────────
            Text(
                text = word.meanings,
                fontSize = 16.sp,
                color = TextSecondary,
                fontFamily = NotoSansJP
            )

            // ── Level / Learned badges ───────────────────────────────────────
            if (word.level.isNotBlank() || isLearned) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (word.level.isNotBlank()) {
                        NihonStyleBadge(text = word.level, accent = SakuraPink)
                    }
                    if (isLearned) {
                        NihonStyleBadge(text = "Đã thuộc ✓", accent = GoldAccent)
                    }
                }
            }
        }
    }
}
