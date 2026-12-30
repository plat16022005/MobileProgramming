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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.AuthViewModel

@Composable
fun RegisterScreen(
    viewModel: AuthViewModel,
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToSetupProfile: () -> Unit
) {
    var showTermsDialog by remember { mutableStateOf(false) }
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var agreedToTerms by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    val alphaAnim = remember { Animatable(0f) }
    val slideAnim = remember { Animatable(36f) }
    LaunchedEffect(Unit) {
        viewModel.clearError()
        viewModel.resetSuccess()
        alphaAnim.animateTo(1f, animationSpec = tween(550))
        slideAnim.animateTo(0f, animationSpec = tween(550, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(uiState.isLoggedIn, uiState.isSuccess, uiState.isProfileLoaded) {
        if (uiState.isLoggedIn && uiState.isSuccess && uiState.isProfileLoaded) {
            val completed = uiState.userAccount?.profileCompleted == true
            android.widget.Toast.makeText(
                context,
                if (completed) "Đăng nhập thành công!" else "Đăng ký tài khoản thành công!",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            viewModel.resetSuccess()
            if (completed) {
                onNavigateToHome()
            } else {
                onNavigateToSetupProfile()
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
        Box(
            modifier = Modifier
                .size(260.dp)
                .align(Alignment.TopEnd)
                .offset(x = 70.dp, y = (-50).dp)
                .background(
                    Brush.radialGradient(
                        listOf(SakuraPink.copy(alpha = 0.09f), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-80).dp, y = 70.dp)
                .background(
                    Brush.radialGradient(
                        listOf(GoldAccent.copy(alpha = 0.11f), Color.Transparent)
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
            Spacer(modifier = Modifier.height(24.dp))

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
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "Tạo tài khoản",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        fontFamily = NotoSansJP
                    )
                    Text(
                        text = "はじめましょう • Bắt đầu thôi!",
                        fontSize = 12.sp,
                        color = SakuraPink,
                        fontWeight = FontWeight.Medium,
                        fontFamily = NotoSansJP,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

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
                        placeholder = "Tối thiểu 6 ký tự",
                        leadingIcon = Icons.Outlined.Lock,
                        isPassword = true,
                        passwordVisible = passwordVisible,
                        onPasswordToggle = { passwordVisible = !passwordVisible },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        )
                    )

                    if (password.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        PasswordStrengthBar(password = password)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    NihonTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = "Xác nhận mật khẩu",
                        placeholder = "Nhập lại mật khẩu",
                        leadingIcon = Icons.Outlined.Lock,
                        isPassword = true,
                        passwordVisible = confirmPasswordVisible,
                        onPasswordToggle = { confirmPasswordVisible = !confirmPasswordVisible },
                        isError = confirmPassword.isNotEmpty() && password != confirmPassword,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = agreedToTerms,
                            onCheckedChange = { agreedToTerms = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = NihonRedLight,
                                uncheckedColor = TextHint,
                                checkmarkColor = OnAccentLight
                            )
                        )
                        Text(
                            text = "Tôi đồng ý với ",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = "Điều khoản sử dụng",
                            color = NihonRedLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP,
                            modifier = Modifier.clickable {
                                showTermsDialog = true
                            }
                        )
                    }

                    AnimatedVisibility(visible = uiState.errorMessage != null) {
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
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

                    Spacer(modifier = Modifier.height(16.dp))

                    NihonPrimaryButton(
                        text = "Đăng ký",
                        isLoading = uiState.isLoading,
                        enabled = agreedToTerms,
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.clearError()
                            viewModel.registerWithEmail(email, password, confirmPassword)
                        }
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = CardBorder)
                        Text("  hoặc  ", color = TextHint, fontSize = 12.sp, fontFamily = NotoSansJP)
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
                    text = "Đã có tài khoản?",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontFamily = NotoSansJP
                )
                TextButton(onClick = onNavigateToLogin) {
                    Text(
                        text = "Đăng nhập",
                        color = NihonRedLight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = NotoSansJP
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            containerColor = InkDark,
            title = {
                Text(
                    text = "Điều khoản sử dụng",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontFamily = NotoSansJP
                )
            },
            text = {
                Text(
                    text = """
                        1. Người dùng cần cung cấp thông tin chính xác khi đăng ký tài khoản.

                        2. Ứng dụng chỉ sử dụng thông tin người dùng cho mục đích học tập và quản lý tài khoản.

                        3. Người dùng không được sử dụng ứng dụng cho các mục đích vi phạm pháp luật.

                        4. Nội dung bài học, từ vựng và câu hỏi chỉ phục vụ mục đích học tiếng Nhật.
                    """.trimIndent(),
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { showTermsDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NihonRedLight,
                        contentColor = OnAccentLight
                    )
                ) {
                    Text("Đồng ý", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun PasswordStrengthBar(password: String) {
    val strength = when {
        password.length < 6 -> 0
        password.length < 8 -> 1
        password.length >= 8 && (password.any { it.isUpperCase() } || password.any { it.isDigit() }) -> 2
        password.length >= 10 && password.any { it.isUpperCase() } && password.any { it.isDigit() } -> 3
        else -> 2
    }
    val (color, label) = when (strength) {
        0 -> ErrorRed to "Yếu"
        1 -> WarningOrange to "Trung bình"
        2 -> SuccessGreen to "Mạnh"
        else -> GoldAccent to "Rất mạnh"
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(4) { i ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (i <= strength) color else InkLight)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = "Độ mạnh: $label",
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = NotoSansJP
        )
    }
}
