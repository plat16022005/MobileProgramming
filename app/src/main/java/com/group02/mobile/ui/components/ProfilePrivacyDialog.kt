package com.group02.mobile.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.data.remote.ProfilePrivacyRemote
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import kotlinx.coroutines.launch

@Composable
fun ProfilePrivacyDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var privacy by remember { mutableStateOf(ProfilePrivacyRemote()) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        SoundEffectManager.init(context)
        isLoading = true
        NihonlishBackendClient.getSocialPrivacy()
            .onSuccess { privacy = it }
            .onFailure { err ->
                Toast.makeText(context, err.message ?: "Không thể tải cài đặt quyền riêng tư.", Toast.LENGTH_SHORT).show()
            }
        isLoading = false
    }

    fun applyChange(updated: ProfilePrivacyRemote) {
        val prev = privacy
        privacy = updated
        SoundEffectManager.playButtonClickSound()
        scope.launch {
            isSaving = true
            NihonlishBackendClient.updateSocialPrivacy(updated)
                .onSuccess { synced -> privacy = synced }
                .onFailure { err ->
                    privacy = prev
                    Toast.makeText(context, err.message ?: "Không thể lưu thay đổi.", Toast.LENGTH_SHORT).show()
                }
            isSaving = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        NihonStyleCard(
            large = true,
            containerColor = InkDarkSolid,
            borderColor = AizomeIndigo.copy(alpha = 0.65f),
            accentStripeColor = AizomeIndigo,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 600.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quyền riêng tư hồ sơ",
                            color = TextPrimary,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = "公開設定 · Chọn mục người khác xem được",
                            color = TextSecondary,
                            fontSize = 11.5.sp,
                            fontFamily = NotoSansJP
                        )
                    }
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = GoldAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    NihonStyleIconButton(onClick = onDismiss, size = 34.dp) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Đóng",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = GoldAccent)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Hồ sơ học tập công khai",
                            color = GoldAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        PrivacyToggleRow(
                            title = "Thành tích học tập",
                            subtitle = "Từ vựng, Kanji, bài học & độ chính xác",
                            checked = privacy.showStudyStats,
                            onCheckedChange = { applyChange(privacy.copy(showStudyStats = it)) }
                        )
                        PrivacyToggleRow(
                            title = "Huy hiệu thành tựu",
                            subtitle = "Danh sách huy hiệu đã mở khóa",
                            checked = privacy.showAchievements,
                            onCheckedChange = { applyChange(privacy.copy(showAchievements = it)) }
                        )
                        PrivacyToggleRow(
                            title = "Kỷ lục giải trí",
                            subtitle = "Điểm cao 4 mini-game Unity",
                            checked = privacy.showGameRecords,
                            onCheckedChange = { applyChange(privacy.copy(showGameRecords = it)) }
                        )

                        HorizontalDivider(color = CardBorder, thickness = 0.8.dp)

                        Text(
                            text = "Thông tin cá nhân công khai",
                            color = SakuraPink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        PrivacyToggleRow(
                            title = "Hiển thị thông tin cá nhân",
                            subtitle = "Mặc định tắt để bảo vệ quyền riêng tư",
                            checked = privacy.showPersonalInfo,
                            onCheckedChange = { applyChange(privacy.copy(showPersonalInfo = it)) }
                        )

                        AnimatedVisibility(
                            visible = privacy.showPersonalInfo,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PrivacyToggleRow(
                                    title = "Giới tính",
                                    subtitle = null,
                                    checked = privacy.showGender,
                                    onCheckedChange = { applyChange(privacy.copy(showGender = it)) }
                                )
                                PrivacyToggleRow(
                                    title = "Ngày sinh",
                                    subtitle = null,
                                    checked = privacy.showBirthDate,
                                    onCheckedChange = { applyChange(privacy.copy(showBirthDate = it)) }
                                )
                                PrivacyToggleRow(
                                    title = "Địa chỉ",
                                    subtitle = null,
                                    checked = privacy.showAddress,
                                    onCheckedChange = { applyChange(privacy.copy(showAddress = it)) }
                                )
                                PrivacyToggleRow(
                                    title = "Số điện thoại",
                                    subtitle = "Không khuyến nghị bật công khai",
                                    checked = privacy.showPhone,
                                    onCheckedChange = { applyChange(privacy.copy(showPhone = it)) }
                                )
                                PrivacyToggleRow(
                                    title = "Email",
                                    subtitle = "Không khuyến nghị bật công khai",
                                    checked = privacy.showEmail,
                                    onCheckedChange = { applyChange(privacy.copy(showEmail = it)) }
                                )
                            }
                        }
                    }
                }

                NihonStyleButton(
                    onClick = onDismiss,
                    containerColor = NihonRedLight,
                    contentColor = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Xong", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                }
            }
        }
    }
}

@Composable
private fun PrivacyToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }
        NihonStyleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
