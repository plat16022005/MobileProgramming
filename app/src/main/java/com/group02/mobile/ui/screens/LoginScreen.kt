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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.AuthViewModel

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    isAuthReady: Boolean,
    isRestoringSession: Boolean,
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToSetupProfile: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    val alphaAnim = remember { Animatable(0f) }
    val slideAnim = remember { Animatable(36f) }
    LaunchedEffect(Unit) {
        viewModel.clearError()
        alphaAnim.animateTo(1f, animationSpec = tween(550))
        slideAnim.animateTo(0f, animationSpec = tween(550, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(uiState.isLoggedIn, uiState.isProfileLoaded, uiState.isLoading) {
        if (uiState.isLoggedIn) {
            if (!uiState.isProfileLoaded) {
                if (!uiState.isLoading) {
                    viewModel.fetchUserProfile()
                }
            } else {
                viewModel.resetSuccess()
                if (uiState.userAccount?.profileCompleted == true) {
                    onNavigateToHome()
                } else {
                    onNavigateToSetupProfile()
                }
            }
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
        // Gentle Washi watercolor washes
        Box(
            modifier = Modifier
                .size(280.dp)
                .offset(x = (-90).dp, y = (-70).dp)
                .background(
                    Brush.radialGradient(
                        listOf(NihonRedLight.copy(alpha = 0.09f), androidx.compose.ui.graphics.Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 70.dp, y = 70.dp)
                .background(
                    Brush.radialGradient(
                        listOf(GoldAccent.copy(alpha = 0.12f), androidx.compose.ui.graphics.Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp)
                .offset(y = slideAnim.value.dp)
                .alpha(alphaAnim.value),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(56.dp))

            // Hanko Seal Logo
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .border(1.5.dp, NihonRed.copy(alpha = 0.25f), CircleShape)
                    .padding(5.dp)
                    .background(
                        Brush.radialGradient(colors = listOf(NihonRedLight, NihonRedDark)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "日",
                    fontSize = 36.sp,
                    color = OnAccentLight,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Nihonlish",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
                fontFamily = NotoSansJP,
                letterSpacing = 1.sp
            )
            Text(
                text = "ようこそ  •  Xin chào",
                fontSize = 13.sp,
                color = SakuraPink,
                fontWeight = FontWeight.Medium,
                fontFamily = NotoSansJP,
                letterSpacing = 1.5.sp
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
                    Text(
                        text = "Đăng nhập",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        fontFamily = NotoSansJP
                    )
                    Text(
                        text = "Tiếp tục hành trình chinh phục tiếng Nhật",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        fontFamily = NotoSansJP
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    NihonTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = "Email",
                        placeholder = "email@example.com",
                        leadingIcon = Icons.Outlined.Email,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    NihonTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Mật khẩu",
                        placeholder = "••••••••",
                        leadingIcon = Icons.Outlined.Lock,
                        isPassword = true,
                        passwordVisible = passwordVisible,
                        onPasswordToggle = { passwordVisible = !passwordVisible },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                viewModel.signInWithEmail(email, password)
                            }
                        )
                    )

                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        TextButton(onClick = onNavigateToForgotPassword) {
                            Text(
                                text = "Quên mật khẩu?",
                                color = NihonRedLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = NotoSansJP
                            )
                        }
                    }

                    AnimatedVisibility(visible = uiState.errorMessage != null) {
                        Column {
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
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    NihonPrimaryButton(
                        text = "Đăng nhập",
                        isLoading = uiState.isLoading,
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.clearError()
                            viewModel.signInWithEmail(email, password)
                        }
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = CardBorder)
                        Text(
                            text = "  hoặc  ",
                            color = TextHint,
                            fontSize = 12.sp,
                            fontFamily = NotoSansJP
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = CardBorder)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    GoogleSignInButton(
                        isLoading = uiState.isLoading,
                        onClick = {
                            viewModel.clearError()
                            viewModel.signInWithGoogle(
                                context = context,
                                webClientId = "301401160677-l4t3qa2151shi0o3odff7e9k9lvgkr3d.apps.googleusercontent.com"
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Chưa có tài khoản?",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontFamily = NotoSansJP
                )
                TextButton(onClick = onNavigateToRegister) {
                    Text(
                        text = "Đăng ký ngay",
                        color = NihonRedLight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        if (isRestoringSession) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(SakuraPinkLight)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = NihonRedLight,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Đang kiểm tra phiên đăng nhập...",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontFamily = NotoSansJP
                )
            }
        }
    }
}
