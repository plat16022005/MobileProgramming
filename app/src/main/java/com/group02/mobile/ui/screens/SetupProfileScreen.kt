package com.group02.mobile.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.group02.mobile.ui.components.NihonStyleButton
import com.group02.mobile.ui.components.NihonStyleCard
import com.group02.mobile.ui.components.NihonStyleOutlinedButton
import com.group02.mobile.ui.components.NihonStyleSectionHeader
import com.group02.mobile.ui.components.nihonStyleShape
import com.group02.mobile.ui.theme.*
import com.group02.mobile.viewmodel.AuthViewModel
import java.util.Locale

private val GENDER_LIST = listOf("Nam", "Nữ", "Khác")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupProfileScreen(
    viewModel: AuthViewModel,
    onNavigateToHome: () -> Unit,
    onNavigateToPlacementTest: () -> Unit = {},
    onNavigateBack: () -> Unit,
    onSignOut: () -> Unit,
    isEditMode: Boolean
) {
    val uiState by viewModel.uiState.collectAsState()
    val isUploadingAvatar by viewModel.isUploadingAvatar.collectAsState()
    val context = LocalContext.current

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.uploadAndSaveAvatar(it, context) }
    }

    var displayName by remember { mutableStateOf(uiState.userProfile?.displayName ?: "") }
    var phoneNumber by remember { mutableStateOf(uiState.userProfile?.phoneNumber ?: "") }
    var birthDate by remember { mutableStateOf(uiState.userProfile?.birthDate ?: "") }
    var gender by remember { mutableStateOf(uiState.userProfile?.gender?.ifEmpty { "Nam" } ?: "Nam") }
    var address by remember { mutableStateOf(uiState.userProfile?.address ?: "") }
    var selectedAvatar by remember { mutableStateOf(safeAvatar(uiState.userProfile?.photoUrl)) }
    var localError by remember { mutableStateOf<String?>(null) }

    var selectedDay by remember { mutableIntStateOf(1) }
    var selectedMonth by remember { mutableIntStateOf(1) }
    var selectedYear by remember { mutableIntStateOf(2005) }

    val days = remember { (1..31).toList() }
    val months = remember { (1..12).toList() }
    val years = remember { (1950..2025).reversed().toList() }

    LaunchedEffect(Unit) {
        if (uiState.userAccount == null || uiState.userProfile == null) {
            viewModel.fetchUserProfile()
        }
    }

    LaunchedEffect(uiState.userProfile) {
        uiState.userProfile?.let {
            displayName = it.displayName
            phoneNumber = it.phoneNumber
            birthDate = it.birthDate
            address = it.address

            if (it.gender.isNotEmpty()) gender = it.gender
            if (it.photoUrl.isNotEmpty()) selectedAvatar = safeAvatar(it.photoUrl)

            try {
                if (it.birthDate.contains("/")) {
                    val parts = it.birthDate.split("/")
                    if (parts.size == 3) {
                        selectedDay = parts[0].toInt()
                        selectedMonth = parts[1].toInt()
                        selectedYear = parts[2].toInt()
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    birthDate = String.format(
        Locale.getDefault(),
        "%02d/%02d/%04d",
        selectedDay,
        selectedMonth,
        selectedYear
    )

    val uiStyle = NihonlishThemeState.uiStyle
    val avatarShape = when (uiStyle) {
        NihonlishUiStyle.WASHI_EDITORIAL -> RoundedCornerShape(10.dp)
        NihonlishUiStyle.PLAYFUL_3D -> RoundedCornerShape(26.dp)
        NihonlishUiStyle.CLASSIC -> CircleShape
    }

    Scaffold(
        containerColor = InkBlack,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Chỉnh sửa thông tin" else "Thiết lập hồ sơ",
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontSize = 20.sp
                    )
                },
                navigationIcon = {
                    if (isEditMode) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Quay lại",
                                tint = TextPrimary
                            )
                        }
                    }
                },
                actions = {
                    if (!isEditMode) {
                        IconButton(onClick = onSignOut) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Đăng xuất",
                                tint = NihonRedLight
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = InkDark
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── 1. Avatar Header Card ───────────────────────────────────
            val displayAvatarUrl = uiState.userProfile?.avatarUrl.orEmpty()
            NihonStyleCard(
                large = true,
                accentStripeColor = GoldAccent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(avatarShape)
                            .background(InkMedium)
                            .border(2.dp, NihonRedLight, avatarShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (displayAvatarUrl.isNotEmpty()) {
                            AsyncImage(
                                model = displayAvatarUrl,
                                contentDescription = "Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(avatarShape)
                            )
                        } else {
                            Text(
                                text = selectedAvatar,
                                fontSize = 50.sp
                            )
                        }

                        if (isUploadingAvatar) {
                            CircularProgressIndicator(
                                color = SakuraPink,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }

                    NihonStyleOutlinedButton(
                        onClick = {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        borderColor = CardBorder,
                        contentColor = TextPrimary,
                        containerColor = InkMedium,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            tint = SakuraPink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Thay đổi ảnh đại diện",
                            fontFamily = NotoSansJP,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // ── 2. Personal Info Form Card ──────────────────────────────
            NihonStyleCard(
                large = true,
                accentStripeColor = NihonRedLight,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    NihonStyleSectionHeader(
                        title = "Thông tin cá nhân",
                        jpCaption = "個人"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel("Họ và tên")
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            placeholder = { Text("Nhập họ và tên", color = TextHint) },
                            leadingIcon = { Icon(Icons.Default.Person, null, tint = SakuraPink) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = nihonStyleShape(false),
                            colors = nihonFieldColors(),
                            singleLine = true
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel("Số điện thoại")
                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = { phoneNumber = it },
                            placeholder = { Text("Nhập số điện thoại", color = TextHint) },
                            leadingIcon = { Icon(Icons.Default.Phone, null, tint = SakuraPink) },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = nihonStyleShape(false),
                            colors = nihonFieldColors(),
                            singleLine = true
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel("Địa chỉ")
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            placeholder = { Text("Nhập địa chỉ", color = TextHint) },
                            leadingIcon = { Icon(Icons.Default.LocationOn, null, tint = SakuraPink) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = nihonStyleShape(false),
                            colors = nihonFieldColors(),
                            maxLines = 2
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel("Ngày sinh")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DropdownSelector(
                                modifier = Modifier.weight(1f),
                                subLabel = "Ngày",
                                selectedValue = selectedDay.toString(),
                                items = days.map { it.toString() }
                            ) { selectedDay = it.toInt() }

                            DropdownSelector(
                                modifier = Modifier.weight(1f),
                                subLabel = "Tháng",
                                selectedValue = selectedMonth.toString(),
                                items = months.map { it.toString() }
                            ) { selectedMonth = it.toInt() }

                            DropdownSelector(
                                modifier = Modifier.weight(1.15f),
                                subLabel = "Năm",
                                selectedValue = selectedYear.toString(),
                                items = years.map { it.toString() }
                            ) { selectedYear = it.toInt() }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel("Giới tính")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GENDER_LIST.forEach { item ->
                                SelectChip(
                                    label = item,
                                    isSelected = gender == item,
                                    onClick = { gender = item },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (!isEditMode) {
                NihonStyleCard(
                    borderColor = GoldAccent.copy(alpha = 0.6f),
                    accentStripeColor = GoldAccent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Bước tiếp theo: Kiểm tra trình độ",
                            color = GoldAccent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = "Sau khi lưu thông tin, bạn sẽ làm bài kiểm tra nhanh (tối đa 40 câu theo chuẩn JLPT từ Bảng chữ cái đến N1) để hệ thống tự xếp trình độ học phù hợp.",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            fontFamily = NotoSansJP
                        )
                    }
                }
            }

            val error = localError ?: uiState.errorMessage
            if (error != null) {
                Text(
                    text = error,
                    color = ErrorRed,
                    fontSize = 13.sp,
                    fontFamily = NotoSansJP,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val existingStudyLevel = uiState.userProfile?.studyLevel?.takeIf { it.isNotBlank() } ?: "N5"
            NihonStyleButton(
                onClick = {
                    if (displayName.isBlank()) {
                        localError = "Vui lòng nhập họ và tên"
                        return@NihonStyleButton
                    }
                    if (phoneNumber.isBlank()) {
                        localError = "Vui lòng nhập số điện thoại"
                        return@NihonStyleButton
                    }
                    localError = null

                    if (isEditMode) {
                        viewModel.updateUserProfile(
                            displayName = displayName,
                            phoneNumber = phoneNumber,
                            birthDate = birthDate,
                            gender = gender,
                            studyLevel = existingStudyLevel,
                            address = address,
                            photoUrl = selectedAvatar,
                            onSuccess = onNavigateBack
                        )
                    } else {
                        viewModel.saveBasicProfileBeforePlacement(
                            displayName = displayName,
                            phoneNumber = phoneNumber,
                            birthDate = birthDate,
                            gender = gender,
                            address = address,
                            photoUrl = selectedAvatar,
                            onSuccess = onNavigateToPlacementTest
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = NihonRed,
                contentColor = OnAccentLight,
                enabled = !uiState.isLoading,
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = OnAccentLight,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (isEditMode) "Lưu thay đổi" else "Tiếp tục — Kiểm tra trình độ",
                        fontFamily = NotoSansJP,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelector(
    modifier: Modifier = Modifier,
    subLabel: String,
    selectedValue: String,
    items: List<String>,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = subLabel,
            color = TextHint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = NotoSansJP
        )
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = selectedValue,
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
                colors = nihonFieldColors(),
                shape = nihonStyleShape(false),
                singleLine = true
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = InkDarkSolid
            ) {
                items.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item, color = TextPrimary) },
                        onClick = {
                            onSelected(item)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun nihonFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = NihonRedLight,
    unfocusedBorderColor = CardBorder,
    focusedContainerColor = InkMedium,
    unfocusedContainerColor = InkMedium,
    cursorColor = NihonRedLight
)

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = NotoSansJP,
        fontWeight = FontWeight.SemiBold,
        color = TextSecondary,
        fontSize = 13.sp,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun SelectChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = nihonStyleShape(false)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (isSelected) NihonRedLight.copy(alpha = 0.16f) else InkMedium)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) NihonRedLight else CardBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) NihonRedLight else TextSecondary,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp
        )
    }
}
