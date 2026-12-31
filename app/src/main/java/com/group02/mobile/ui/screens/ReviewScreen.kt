package com.group02.mobile.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
fun ReviewScreen(
    viewModel: ReviewViewModel,
    onNavigateBack: () -> Unit
) {
    val wordsToReview by viewModel.wordsToReview.collectAsState()
    val masteredCount by viewModel.masteredCount.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var initialTotal by remember { mutableIntStateOf(0) }
    var reviewedCount by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }

    val context = LocalContext.current

    LaunchedEffect(Unit) {
        SoundEffectManager.init(context)
        TtsManager.init(context)
        viewModel.fetchDailyPlan()
    }

    LaunchedEffect(wordsToReview.size) {
        if (initialTotal == 0 && wordsToReview.isNotEmpty()) {
            initialTotal = wordsToReview.size
        }
    }

    val totalForBar = initialTotal.coerceAtLeast(wordsToReview.size + reviewedCount).coerceAtLeast(1)
    val progress = (reviewedCount.toFloat() / totalForBar.toFloat()).coerceIn(0f, 1f)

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
                title = "Ôn tập hàng ngày",
                jpCaption = "復習",
                onNavigateBack = onNavigateBack,
                actions = {
                    if (wordsToReview.isNotEmpty()) {
                        NihonStyleBadge(
                            text = "$reviewedCount/$totalForBar",
                            accent = GoldAccent
                        )
                    }
                }
            )

            when {
                isLoading && wordsToReview.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NihonStyleCard(
                            containerColor = InkDarkSolid,
                            borderColor = GoldAccent.copy(alpha = 0.5f),
                            accentStripeColor = GoldAccent,
                            large = true
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 36.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = GoldAccent)
                                Text(
                                    text = "Đang tải thẻ ôn tập...",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = NotoSansJP
                                )
                            }
                        }
                    }
                }

                wordsToReview.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
                    ) {
                        NihonResultSummaryCard(
                            outcome = NihonResultOutcome.VICTORY,
                            badgeText = if (reviewedCount > 0) "完了 · HOÀN THÀNH ÔN TẬP" else "完了 · ĐÃ SẠCH BÀI ÔN",
                            title = if (reviewedCount > 0) "Hoàn thành mục tiêu hôm nay!" else "Chưa có từ đến hạn ôn",
                            subtitle = if (reviewedCount > 0) {
                                "Tuyệt vời! Bạn đã ôn xong $reviewedCount thẻ từ vựng trong phiên này."
                            } else {
                                "Mọi từ vựng đã học đều còn trong chu kỳ ghi nhớ. Quay lại sau nhé!"
                            },
                            stats = listOf(
                                NihonResultStat(
                                    label = "Đã ôn phiên này",
                                    value = "$reviewedCount từ",
                                    valueColor = SuccessGreen
                                ),
                                NihonResultStat(
                                    label = "Tổng thuộc lòng",
                                    value = "$masteredCount từ",
                                    valueColor = GoldAccent
                                )
                            ),
                            emblem = {
                                NihonAccuracyRing(
                                    pct = 100,
                                    subtitle = if (reviewedCount > 0) "$reviewedCount thẻ" else "$masteredCount thuộc"
                                )
                            }
                        )
                        NihonStyleButton(
                            onClick = onNavigateBack,
                            containerColor = NihonRedLight,
                            contentColor = OnAccentLight,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Quay lại Trang chủ", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }

                else -> {
                    val currentWord = wordsToReview.first()
                    val frontText = currentWord.word.ifEmpty { currentWord.hiragana }
                    val hasSeparateReading = currentWord.word.isNotEmpty() &&
                        currentWord.hiragana.isNotBlank() &&
                        currentWord.hiragana != currentWord.word
                    var showReadingHint by remember(currentWord.wordId) { mutableStateOf(false) }

                    val rotationY by animateFloatAsState(
                        targetValue = if (isFlipped) 180f else 0f,
                        animationSpec = tween(durationMillis = 380),
                        label = "flipAnimation"
                    )
                    val frontVisible = rotationY <= 90f
                    val cardAccent = if (frontVisible) GoldAccent else SakuraPink

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // 1. Session HUD Card
                        NihonStyleCard(
                            containerColor = InkDarkSolid,
                            borderColor = CardBorder,
                            accentStripeColor = GoldAccent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ReviewHudStat(
                                        label = "Còn lại",
                                        value = "${wordsToReview.size}",
                                        valueColor = SakuraPink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ReviewHudStat(
                                        label = "Đã ôn",
                                        value = "$reviewedCount",
                                        valueColor = SuccessGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ReviewHudStat(
                                        label = "Thuộc lòng",
                                        value = "$masteredCount",
                                        valueColor = GoldAccent,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                NihonStyleProgressBar(
                                    progress = progress,
                                    color = GoldAccent,
                                    trackColor = InkLight,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // 2. Stacked 3D Flashcard Deck
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            if (wordsToReview.size >= 2) {
                                Surface(
                                    shape = nihonStyleShape(true),
                                    color = InkMedium,
                                    border = BorderStroke(1.dp, CardBorder.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 0.dp)
                                ) {}
                            }

                            val waveColor = cardAccent.copy(alpha = 0.06f)
                            NihonStyleCard(
                                large = true,
                                containerColor = InkDarkSolid,
                                borderColor = cardAccent.copy(alpha = 0.7f),
                                accentStripeColor = cardAccent,
                                onClick = {
                                    isFlipped = !isFlipped
                                    SoundEffectManager.playCardFlipSound()
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = 10.dp)
                                    .graphicsLayer {
                                        this.rotationY = rotationY
                                        cameraDistance = 14f * density
                                    }
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    // Subtle Japanese concentric wave watermark
                                    Canvas(modifier = Modifier.matchParentSize()) {
                                        val center = Offset(size.width / 2f, size.height * 0.5f)
                                        val baseR = size.minDimension * 0.24f
                                        for (i in 1..3) {
                                            drawCircle(
                                                color = waveColor,
                                                radius = baseR * i * 0.78f,
                                                center = center,
                                                style = Stroke(width = 1.4.dp.toPx())
                                            )
                                        }
                                    }

                                    if (frontVisible) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(16.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            // Front Top Row
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (currentWord.level.isNotBlank()) {
                                                        NihonStyleBadge(
                                                            text = currentWord.level,
                                                            accent = GoldAccent
                                                        )
                                                    }
                                                    NihonStyleBadge(
                                                        text = if (currentWord.repetition == 0) "Mới học" else "Ôn lần ${currentWord.repetition + 1}",
                                                        accent = SakuraPink
                                                    )
                                                }

                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    NihonStyleIconButton(
                                                        onClick = { TtsManager.speak(context, frontText, currentWord.romaji, 1.0f) },
                                                        size = 36.dp
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                            contentDescription = "Nghe phát âm",
                                                            tint = GoldAccent,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                    NihonStyleIconButton(
                                                        onClick = { TtsManager.speak(context, frontText, currentWord.romaji, 0.7f) },
                                                        size = 36.dp
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.SlowMotionVideo,
                                                            contentDescription = "Nghe chậm",
                                                            tint = SakuraPink,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            // Front Center Word + Reading Hint
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp)
                                            ) {
                                                Text(
                                                    text = frontText,
                                                    fontSize = when {
                                                        frontText.length > 7 -> 32.sp
                                                        frontText.length > 4 -> 40.sp
                                                        else -> 52.sp
                                                    },
                                                    color = TextPrimary,
                                                    fontFamily = NotoSansJP,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    textAlign = TextAlign.Center,
                                                    lineHeight = when {
                                                        frontText.length > 7 -> 40.sp
                                                        frontText.length > 4 -> 48.sp
                                                        else -> 60.sp
                                                    }
                                                )

                                                if (hasSeparateReading) {
                                                    if (showReadingHint) {
                                                        Surface(
                                                            shape = nihonStyleShape(false),
                                                            color = GoldAccent.copy(alpha = 0.14f),
                                                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
                                                        ) {
                                                            Text(
                                                                text = currentWord.hiragana,
                                                                color = GoldAccent,
                                                                fontSize = 17.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFamily = NotoSansJP,
                                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                                            )
                                                        }
                                                    } else {
                                                        NihonStyleFilterChip(
                                                            selected = false,
                                                            onClick = { showReadingHint = true },
                                                            label = "Gợi ý cách đọc",
                                                            accent = GoldAccent
                                                        )
                                                    }
                                                }
                                            }

                                            // Front Bottom Hint Pill
                                            Surface(
                                                shape = nihonStyleChipShape(),
                                                color = InkMedium,
                                                border = BorderStroke(0.8.dp, CardBorder.copy(alpha = 0.6f))
                                            ) {
                                                Text(
                                                    text = "Chạm vào thẻ để lật xem nghĩa",
                                                    color = TextSecondary,
                                                    fontSize = 11.5.sp,
                                                    fontFamily = NotoSansJP,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        // Back Side (counter-rotated)
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer { this.rotationY = 180f }
                                                .padding(16.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            // Back Top Row
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    NihonStyleBadge(
                                                        text = "ĐÁP ÁN",
                                                        accent = SakuraPink
                                                    )
                                                    if (currentWord.level.isNotBlank()) {
                                                        NihonStyleBadge(
                                                            text = currentWord.level,
                                                            accent = GoldAccent
                                                        )
                                                    }
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    NihonStyleIconButton(
                                                        onClick = { TtsManager.speak(context, frontText, currentWord.romaji, 1.0f) },
                                                        size = 36.dp
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                            contentDescription = "Nghe phát âm",
                                                            tint = SakuraPink,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                    NihonStyleIconButton(
                                                        onClick = { TtsManager.speak(context, frontText, currentWord.romaji, 0.7f) },
                                                        size = 36.dp
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.SlowMotionVideo,
                                                            contentDescription = "Nghe chậm",
                                                            tint = GoldAccent,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            // Scrollable Answer Body
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                                    .verticalScroll(rememberScrollState()),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = frontText,
                                                    fontSize = 26.sp,
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = NotoSansJP,
                                                    textAlign = TextAlign.Center
                                                )

                                                if (hasSeparateReading || currentWord.romaji.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(10.dp))
                                                    Surface(
                                                        shape = nihonStyleShape(false),
                                                        color = InkMedium,
                                                        border = BorderStroke(0.9.dp, GoldAccent.copy(alpha = 0.45f))
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            if (hasSeparateReading) {
                                                                Text(
                                                                    text = currentWord.hiragana,
                                                                    fontSize = 18.sp,
                                                                    color = GoldAccent,
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontFamily = NotoSansJP,
                                                                    textAlign = TextAlign.Center
                                                                )
                                                            }
                                                            if (currentWord.romaji.isNotBlank()) {
                                                                Text(
                                                                    text = currentWord.romaji,
                                                                    fontSize = 12.5.sp,
                                                                    color = TextSecondary,
                                                                    fontFamily = NotoSansJP,
                                                                    textAlign = TextAlign.Center
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(14.dp))

                                                Surface(
                                                    shape = nihonStyleShape(false),
                                                    color = InkMedium,
                                                    border = BorderStroke(1.dp, SakuraPink.copy(alpha = 0.45f)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "NGHĨA TIẾNG VIỆT",
                                                            color = SakuraPink,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = currentWord.meanings,
                                                            fontSize = 19.sp,
                                                            color = TextPrimary,
                                                            fontFamily = NotoSansJP,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            lineHeight = 26.sp,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Bottom Action Area
                        if (isFlipped) {
                            val goodDays = when (currentWord.repetition) {
                                0 -> 1
                                1 -> 3
                                else -> Math.round(currentWord.interval * currentWord.easeFactor).coerceAtLeast(1)
                            }
                            val easyDays = when (currentWord.repetition) {
                                0 -> 2
                                1 -> 6
                                else -> Math.round(currentWord.interval * currentWord.easeFactor * 1.3f).coerceAtLeast(2)
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Đánh giá mức độ ghi nhớ của bạn",
                                    color = TextSecondary,
                                    fontSize = 11.5.sp,
                                    fontFamily = NotoSansJP
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SrsRatingTile(
                                        title = "Quên",
                                        intervalText = "Ôn ngày mai",
                                        accent = ErrorRed,
                                        onClick = {
                                            SoundEffectManager.playIncorrectSound()
                                            viewModel.processReview(currentWord, 0)
                                            reviewedCount++
                                            isFlipped = false
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SrsRatingTile(
                                        title = "Khó",
                                        intervalText = "1 ngày nữa",
                                        accent = WarningOrange,
                                        onClick = {
                                            SoundEffectManager.playButtonClickSound()
                                            viewModel.processReview(currentWord, 3)
                                            reviewedCount++
                                            isFlipped = false
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SrsRatingTile(
                                        title = "Tốt",
                                        intervalText = "$goodDays ngày nữa",
                                        accent = SuccessGreen,
                                        onClick = {
                                            SoundEffectManager.playCorrectSound()
                                            viewModel.processReview(currentWord, 4)
                                            reviewedCount++
                                            isFlipped = false
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SrsRatingTile(
                                        title = "Dễ",
                                        intervalText = "$easyDays ngày nữa",
                                        accent = SakuraPink,
                                        onClick = {
                                            SoundEffectManager.playCorrectSound()
                                            viewModel.processReview(currentWord, 5)
                                            reviewedCount++
                                            isFlipped = false
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                NihonStyleOutlinedButton(
                                    onClick = {
                                        SoundEffectManager.playCollectSound()
                                        viewModel.markAsMastered(currentWord)
                                        reviewedCount++
                                        isFlipped = false
                                    },
                                    borderColor = GoldAccent.copy(alpha = 0.72f),
                                    contentColor = GoldAccent,
                                    containerColor = InkDarkSolid,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Thuộc lòng rồi · Không nhắc nữa",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        } else {
                            NihonStyleButton(
                                onClick = {
                                    isFlipped = true
                                    SoundEffectManager.playCardFlipSound()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = NihonRedLight,
                                contentColor = OnAccentLight,
                                contentPadding = PaddingValues(vertical = 14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Lật thẻ xem đáp án", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewHudStat(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
private fun SrsRatingTile(
    title: String,
    intervalText: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NihonStyleCard(
        containerColor = InkDarkSolid,
        borderColor = accent.copy(alpha = 0.7f),
        accentStripeColor = accent,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.copy(alpha = 0.10f))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = NotoSansJP,
                maxLines = 1
            )
            Text(
                text = intervalText,
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
