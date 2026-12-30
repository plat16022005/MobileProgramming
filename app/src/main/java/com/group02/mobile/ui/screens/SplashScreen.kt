package com.group02.mobile.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    isLoggedIn: Boolean,
    isAuthReady: Boolean,
    isProfileLoaded: Boolean,
    isProfileCompleted: Boolean,
    onEnsureProfileLoaded: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToSetupProfile: () -> Unit
) {
    val logoScale by rememberInfiniteTransition(label = "logo").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val alphaAnim = remember { Animatable(0f) }
    val slideAnim = remember { Animatable(48f) }

    var minAnimDone by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        alphaAnim.animateTo(1f, animationSpec = tween(750))
        slideAnim.animateTo(0f, animationSpec = tween(750, easing = FastOutSlowInEasing))
        delay(550)
        minAnimDone = true
    }

    LaunchedEffect(isAuthReady, isLoggedIn, isProfileLoaded) {
        if (isAuthReady && isLoggedIn && !isProfileLoaded) {
            onEnsureProfileLoaded()
        }
    }

    LaunchedEffect(minAnimDone, isAuthReady, isLoggedIn, isProfileLoaded, isProfileCompleted) {
        if (minAnimDone && isAuthReady) {
            when {
                !isLoggedIn -> onNavigateToLogin()
                isProfileLoaded -> {
                    if (isProfileCompleted) onNavigateToHome() else onNavigateToSetupProfile()
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        SplashGlowCenter,
                        SplashGlowMid,
                        InkBlack
                    ),
                    center = Offset(0.5f, 0.38f),
                    radius = 1200f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Soft Washi sunrise rings
        Box(
            modifier = Modifier
                .size(320.dp)
                .scale(logoScale)
                .background(
                    Brush.radialGradient(
                        colors = listOf(NihonRedLight.copy(alpha = 0.11f), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(210.dp)
                .border(1.dp, GoldAccent.copy(alpha = 0.18f), CircleShape)
        )

        Column(
            modifier = Modifier
                .offset(y = slideAnim.value.dp)
                .alpha(alphaAnim.value),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hanko Vermilion Stamp Seal
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .scale(logoScale)
                    .border(2.dp, NihonRed.copy(alpha = 0.25f), CircleShape)
                    .padding(6.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(NihonRedLight, NihonRedDark)
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "日",
                    fontSize = 50.sp,
                    color = OnAccentLight,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = "Nihonlish",
                fontSize = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
                fontFamily = NotoSansJP,
                letterSpacing = 1.5.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "日本語を学ぼう",
                fontSize = 18.sp,
                color = SakuraPink,
                fontWeight = FontWeight.SemiBold,
                fontFamily = NotoSansJP,
                letterSpacing = 3.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Học tiếng Nhật nhẹ nhàng mỗi ngày",
                fontSize = 13.sp,
                color = TextSecondary,
                fontFamily = NotoSansJP,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(52.dp))

            LoadingDots()
        }

        Text(
            text = "✦ Nihonlish v1.0 ✦",
            fontSize = 11.sp,
            color = TextHint,
            fontFamily = NotoSansJP,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .alpha(alphaAnim.value)
        )
    }
}

@Composable
private fun LoadingDots() {
    val infiniteTransition = rememberInfiniteTransition(label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { index ->
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, delayMillis = index * 200, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot_$index"
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(alpha)
                    .background(NihonRedLight, shape = CircleShape)
            )
        }
    }
}
