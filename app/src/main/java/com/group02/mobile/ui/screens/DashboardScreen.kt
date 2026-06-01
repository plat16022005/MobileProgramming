package com.group02.mobile.ui.screens

import android.graphics.Paint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.DashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateBack: () -> Unit
) {
    val isLoading by viewModel.isLoading.collectAsState()
    val progress by viewModel.userProgress.collectAsState()
    val wordsCount by viewModel.learnedWordsCount.collectAsState()
    val accuracy by viewModel.accuracyPercent.collectAsState()
    val dailyActivity by viewModel.dailyActivityData.collectAsState()
    val retention by viewModel.retentionData.collectAsState()
    val error by viewModel.error.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadStats()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Tiến trình & Thống kê",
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
                actions = {
                    IconButton(onClick = { viewModel.loadStats() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Làm mới",
                            tint = SakuraPink
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = InkDark
                )
            )
        },
        containerColor = InkBlack
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NihonRedLight)
                }
            } else if (error != null) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = error ?: "",
                            color = ErrorRed,
                            textAlign = TextAlign.Center,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.loadStats() },
                            colors = ButtonDefaults.buttonColors(containerColor = NihonRedLight)
                        ) {
                            Text("Thử lại", color = TextPrimary)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // ── OVERVIEW STATS (3.4.1) ───────────────────────────────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Learned Words Card
                        StatCard(
                            title = "Đã học",
                            value = "$wordsCount",
                            subtitle = "từ vựng",
                            icon = Icons.Default.Book,
                            accentColor = GoldAccent,
                            modifier = Modifier.weight(1f)
                        )

                        // Streak Card
                        StatCard(
                            title = "Chuỗi ngày",
                            value = "${progress?.streak ?: 0}",
                            subtitle = "ngày liên tục",
                            icon = Icons.Default.LocalFireDepartment,
                            accentColor = NihonRedLight,
                            modifier = Modifier.weight(1f)
                        )

                        // Accuracy Card
                        StatCard(
                            title = "Chính xác",
                            value = "$accuracy%",
                            subtitle = "luyện tập",
                            icon = Icons.Default.TrackChanges,
                            accentColor = SuccessGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // ── DAILY ACTIVITY CHART (3.4.2) ─────────────────────────────
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = InkDark),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Text(
                                text = "Hoạt động hàng ngày (7 ngày qua)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = "Số lượng từ đã học hoặc ôn tập mỗi ngày",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                fontFamily = NotoSansJP
                            )
                            Spacer(modifier = Modifier.height(24.dp))

                            DailyActivityBarChart(
                                data = dailyActivity,
                                barColorStart = NihonRed,
                                barColorEnd = SakuraPink
                            )
                        }
                    }

                    // ── RETENTION RATE CHART (3.4.2) ──────────────────────────────
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = InkDark),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Text(
                                text = "Độ bền trí nhớ (Retention Rate)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontFamily = NotoSansJP
                            )
                            Text(
                                text = "Đánh giá mức độ lưu trữ từ vựng dựa trên SRS",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                fontFamily = NotoSansJP
                            )
                            Spacer(modifier = Modifier.height(24.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(150.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    RetentionDonutChart(
                                        learning = retention.learning,
                                        reviewing = retention.reviewing,
                                        mastered = retention.mastered,
                                        total = wordsCount
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "${retention.retentionIndex}%",
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldLight
                                        )
                                        Text(
                                            text = "Ghi nhớ",
                                            fontSize = 10.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(20.dp))

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    LegendItem(
                                        label = "Đã thuộc lòng",
                                        count = retention.mastered,
                                        percentage = if (wordsCount > 0) (retention.mastered * 100) / wordsCount else 0,
                                        color = SakuraPink
                                    )
                                    LegendItem(
                                        label = "Đang ôn tập",
                                        count = retention.reviewing,
                                        percentage = if (wordsCount > 0) (retention.reviewing * 100) / wordsCount else 0,
                                        color = GoldAccent
                                    )
                                    LegendItem(
                                        label = "Đang học/Mới",
                                        count = retention.learning,
                                        percentage = if (wordsCount > 0) (retention.learning * 100) / wordsCount else 0,
                                        color = NihonRedLight
                                    )
                                }
                            }
                        }
                    }

                    // ── UTILITIES & RECONSTRUCTION ────────────────────────────────
                    Button(
                        onClick = { viewModel.forceReconstructHistory() },
                        colors = ButtonDefaults.buttonColors(containerColor = InkMedium),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Đồng bộ lại lịch sử học tập",
                            color = TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = NotoSansJP
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.aspectRatio(0.9f),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = InkDark),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            Text(
                text = value,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = TextHint,
                fontFamily = NotoSansJP,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun DailyActivityBarChart(
    data: List<Pair<String, Int>>,
    barColorStart: Color,
    barColorEnd: Color
) {
    val density = LocalDensity.current
    val strokeWidthPx = with(density) { 1.dp.toPx() }
    val labelTextSize = with(density) { 10.sp.toPx() }
    val valueTextSize = with(density) { 9.sp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
    ) {
        androidx.compose.foundation.Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val width = size.width
            val height = size.height

            val gridPaint = Paint().apply {
                color = CardBorder.toArgb()
                strokeWidth = strokeWidthPx
                style = Paint.Style.STROKE
            }

            val textPaint = Paint().apply {
                color = TextSecondary.toArgb()
                textSize = labelTextSize
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }

            val valuePaint = Paint().apply {
                color = TextPrimary.toArgb()
                textSize = valueTextSize
                textAlign = Paint.Align.CENTER
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                isAntiAlias = true
            }

            // Draw Y-axis grid lines (3 lines)
            val gridStep = height / 4f
            for (i in 1..3) {
                val y = i * gridStep
                drawLine(
                    color = CardBorder,
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = strokeWidthPx
                )
            }

            if (data.isEmpty()) return@Canvas

            // Compute max value for scaling
            val maxVal = (data.maxOfOrNull { it.second } ?: 10).coerceAtLeast(5)
            val chartBottom = height - 30f // space for labels
            val chartTop = 20f // space for values on top of bars
            val drawableHeight = chartBottom - chartTop

            val barCount = data.size
            val barWidth = (width / barCount) * 0.5f
            val spacing = (width / barCount) * 0.5f

            data.forEachIndexed { index, pair ->
                val count = pair.second
                val label = pair.first

                val barHeight = (count.toFloat() / maxVal) * drawableHeight
                val left = index * (barWidth + spacing) + spacing / 2f
                val right = left + barWidth
                val top = chartBottom - barHeight

                // Draw Bar
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(barColorEnd, barColorStart)
                    ),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                // Draw label at the bottom
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawText(
                        label,
                        left + barWidth / 2f,
                        height - 8f,
                        textPaint
                    )
                }

                // Draw value on top of bar (only if > 0)
                if (count > 0) {
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawText(
                            "$count",
                            left + barWidth / 2f,
                            top - 6f,
                            valuePaint
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RetentionDonutChart(
    learning: Int,
    reviewing: Int,
    mastered: Int,
    total: Int
) {
    val totalCount = total.coerceAtLeast(1)

    val learningSweep = (learning.toFloat() / totalCount) * 360f
    val reviewingSweep = (reviewing.toFloat() / totalCount) * 360f
    val masteredSweep = (mastered.toFloat() / totalCount) * 360f

    // Animated sweeps for smooth intro
    val lSweepAnim by animateFloatAsState(targetValue = learningSweep, animationSpec = tween(800), label = "lSweep")
    val rSweepAnim by animateFloatAsState(targetValue = reviewingSweep, animationSpec = tween(800), label = "rSweep")
    val mSweepAnim by animateFloatAsState(targetValue = masteredSweep, animationSpec = tween(800), label = "mSweep")

    androidx.compose.foundation.Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        val width = size.width
        val height = size.height
        val sizeMin = size.minDimension
        val strokeWidth = sizeMin * 0.16f

        val innerRadius = (sizeMin - strokeWidth) / 2f

        var startAngle = -90f

        // Draw Mastered (Sakura Pink)
        if (mSweepAnim > 0) {
            drawArc(
                color = SakuraPink,
                startAngle = startAngle,
                sweepAngle = mSweepAnim,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            startAngle += mSweepAnim
        }

        // Draw Reviewing (Gold)
        if (rSweepAnim > 0) {
            drawArc(
                color = GoldAccent,
                startAngle = startAngle,
                sweepAngle = rSweepAnim,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            startAngle += rSweepAnim
        }

        // Draw Learning (Nihon Red Light)
        if (lSweepAnim > 0) {
            drawArc(
                color = NihonRedLight,
                startAngle = startAngle,
                sweepAngle = lSweepAnim,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun LegendItem(
    label: String,
    count: Int,
    percentage: Int,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                color = TextPrimary,
                fontFamily = NotoSansJP,
                fontWeight = FontWeight.Medium
            )
        }
        Text(
            text = "$count từ ($percentage%)",
            fontSize = 11.sp,
            color = TextSecondary,
            fontFamily = NotoSansJP
        )
    }
}
