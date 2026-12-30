package com.group02.mobile.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.AuthViewModel

@Composable
fun ForgotPasswordScreen(
    viewModel: AuthViewModel,
    onNavigateToLogin: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    var email by remember { mutableStateOf("") }
    var emailSent by remember { mutableStateOf(false) }

    val alphaAnim = remember { Animatable(0f) }
    val slideAnim = remember { Animatable(36f) }
    LaunchedEffect(Unit) {
        viewModel.clearError()
        alphaAnim.animateTo(1f, animationSpec = tween(550))
        slideAnim.animateTo(0f, animationSpec = tween(550, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            emailSent = true
            viewModel.resetSuccess()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(GradientStart, InkBlack, GradientEnd)
                )
            )
    ) {
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.TopCenter)
                .offset(y = (-60).dp)
                .background(
                    Brush.radialGradient(
                        listOf(NihonRedLight.copy(alpha = 0.08f), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .offset(y = slideAnim.value.dp)
                .alpha(alphaAnim.value),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateToLogin) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            val pulseAnim by rememberInfiniteTransition(label = "pulse").animateFloat(
                initialValue = 0.96f,
                targetValue = 1.04f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1500, easing = EaseInOutSine),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pulse"
            )

            Box(
                modifier = Modifier
                    .size(92.dp)
                    .scale(pulseAnim)
                    .border(1.5.dp, NihonRed.copy(alpha = 0.22f), CircleShape)
                    .padding(6.dp)
                    .background(
                        Brush.radialGradient(
                            colors = if (emailSent) {
                                listOf(SuccessGreen, Color(0xFF1E5C42))
                            } else {
                                listOf(NihonRedLight, NihonRedDark)
                            }
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (emailSent) Icons.Filled.CheckCircle else Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = OnAccentLight,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedContent(
                targetState = emailSent,
                transitionSpec = {
                    fadeIn(animationSpec = tween(400)) togetherWith
                        fadeOut(animationSpec = tween(400))
                },
                label = "content"
            ) { sent ->
                if (sent) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Email đã gửi!",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            fontFamily = NotoSansJP
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Chúng tôi đã gửi liên kết đặt lại mật khẩu đến\n$email",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            fontFamily = NotoSansJP,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "メールを確認してください",
                            fontSize = 12.sp,
                            color = SakuraPink,
                            fontWeight = FontWeight.Medium,
                            fontFamily = NotoSansJP,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(32.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, CardBorder),
                            shadowElevation = 3.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Mẹo nhỏ",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldAccent,
                                    fontFamily = NotoSansJP
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Kiểm tra hộp thư rác (Spam) nếu bạn chưa thấy email sau vài phút.",
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    fontFamily = NotoSansJP,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 18.sp
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                NihonPrimaryButton(
                                    text = "Quay lại đăng nhập",
                                    isLoading = false,
                                    onClick = onNavigateToLogin
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                TextButton(onClick = {
                                    emailSent = false
                                    viewModel.clearError()
                                }) {
                                    Text(
                                        text = "Gửi lại email",
                                        color = TextSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = NotoSansJP
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Quên mật khẩu?",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            fontFamily = NotoSansJP
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Nhập email để nhận liên kết đặt lại mật khẩu",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            fontFamily = NotoSansJP,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "パスワードをリセット",
                            fontSize = 12.sp,
                            color = SakuraPink,
                            fontWeight = FontWeight.Medium,
                            fontFamily = NotoSansJP,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(28.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, CardBorder),
                            shadowElevation = 3.dp
                        ) {
                            Column(modifier = Modifier.padding(24.dp)) {
                                NihonTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    label = "Email",
                                    placeholder = "email@example.com",
                                    leadingIcon = Icons.Outlined.Email,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            focusManager.clearFocus()
                                            viewModel.sendPasswordReset(email)
                                        }
                                    )
                                )

                                AnimatedVisibility(visible = uiState.errorMessage != null) {
                                    Column {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = ErrorRed.copy(alpha = 0.08f),
                                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Filled.Warning,
                                                    contentDescription = null,
                                                    tint = ErrorRed,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = uiState.errorMessage ?: "",
                                                    color = ErrorRed,
                                                    fontSize = 12.sp,
                                                    fontFamily = NotoSansJP
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                NihonPrimaryButton(
                                    text = "Gửi email",
                                    isLoading = uiState.isLoading,
                                    onClick = {
                                        focusManager.clearFocus()
                                        viewModel.clearError()
                                        viewModel.sendPasswordReset(email)
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        TextButton(onClick = onNavigateToLogin) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    tint = NihonRedLight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Quay lại đăng nhập",
                                    color = NihonRedLight,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = NotoSansJP
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
