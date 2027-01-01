package com.group02.mobile.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.group02.mobile.data.remote.NihonlishBackendClient
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.SoundEffectManager
import com.group02.mobile.utils.TtsManager
import kotlinx.coroutines.launch

data class SocialPostcardTemplate(
    val id: String,
    val category: String,
    val jp: String,
    val kana: String,
    val vi: String
)

val SOCIAL_POSTCARD_TEMPLATES: List<SocialPostcardTemplate> = listOf(
    SocialPostcardTemplate("greet_morning", "greeting", "おはよう！今日も頑張ろう！", "おはよう！きょうもがんばろう！", "Chào buổi sáng! Hôm nay cùng cố gắng nhé!"),
    SocialPostcardTemplate("greet_hello", "greeting", "こんにちは！元気？", "こんにちは！げんき？", "Xin chào! Bạn khỏe không?"),
    SocialPostcardTemplate("greet_evening", "greeting", "こんばんは！今日もお疲れさま！", "こんばんは！きょうもおつかれさま！", "Chào buổi tối! Hôm nay bạn vất vả rồi!"),
    SocialPostcardTemplate("cheer_fight", "cheer", "応援してるよ！ファイト！", "おうえんしてるよ！ふぁいと！", "Mình luôn cổ vũ bạn đó! Cố lên!"),
    SocialPostcardTemplate("cheer_respect", "cheer", "すごいね！尊敬するよ！", "すごいね！そんけいするよ！", "Giỏi quá đi! Ngưỡng mộ bạn thật đó!"),
    SocialPostcardTemplate("cheer_steady", "cheer", "毎日コツコツ、えらいね！", "まいにちこつこつ、えらいね！", "Chăm chỉ từng chút mỗi ngày, tuyệt vời quá!"),
    SocialPostcardTemplate("nudge_streak", "nudge", "連続記録を守ろう！今日も少し学ぼう！", "れんぞくきろくをまもろう！きょうもすこしまなぼう！", "Giữ chuỗi học nhé! Hôm nay học một chút nào!"),
    SocialPostcardTemplate("nudge_jlpt", "nudge", "一緒に日本語をマスターしよう！", "いっしょににほんごをますたーしよう！", "Cùng nhau chinh phục tiếng Nhật nhé!"),
    SocialPostcardTemplate("nudge_review", "nudge", "今日の単語、もう復習した？", "きょうのたんご、もうふくしゅうした？", "Từ vựng hôm nay bạn đã ôn chưa đó?"),
    SocialPostcardTemplate("reply_thanks", "reply", "ありがとう！うれしいよ！", "ありがとう！うれしいよ！", "Cảm ơn bạn nhé! Mình vui lắm!"),
    SocialPostcardTemplate("reply_together", "reply", "一緒に頑張ろうね！", "いっしょにがんばろうね！", "Chúng ta cùng cố gắng nha!"),
    SocialPostcardTemplate("reply_tomorrow", "reply", "また明日も頑張ろう！", "またあしたもがんばろう！", "Ngày mai lại cùng cố gắng tiếp nhé!")
)

private val POSTCARD_CATEGORIES = listOf(
    "greeting" to "Chào hỏi",
    "cheer" to "Cổ vũ",
    "nudge" to "Nhắc chuỗi",
    "reply" to "Đáp lại"
)

@Composable
fun SocialPostcardDialog(
    targetUid: String,
    targetName: String,
    initialCategory: String = "cheer",
    onSent: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val startIdx = POSTCARD_CATEGORIES.indexOfFirst { it.first == initialCategory }.coerceAtLeast(0)
    var selectedTab by remember { mutableIntStateOf(startIdx) }
    var sendingId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        TtsManager.init(context)
        SoundEffectManager.init(context)
    }

    val activeCategory = POSTCARD_CATEGORIES[selectedTab].first
    val visibleTemplates = remember(activeCategory) {
        SOCIAL_POSTCARD_TEMPLATES.filter { it.category == activeCategory }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        NihonStyleCard(
            large = true,
            containerColor = InkDarkSolid,
            borderColor = SakuraPink.copy(alpha = 0.65f),
            accentStripeColor = SakuraPink,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 520.dp)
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
                            text = "Gửi thiệp tiếng Nhật",
                            color = TextPrimary,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = NotoSansJP
                        )
                        Text(
                            text = "葉書 · Gửi tới $targetName",
                            color = TextSecondary,
                            fontSize = 11.5.sp,
                            fontFamily = NotoSansJP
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

                NihonStyleTabBar(
                    tabs = POSTCARD_CATEGORIES.map { NihonTabItem(label = it.second) },
                    selectedIndex = selectedTab,
                    scrollable = true,
                    onSelectTab = {
                        selectedTab = it
                        SoundEffectManager.playButtonClickSound()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    visibleTemplates.forEach { tpl ->
                        val isSendingThis = sendingId == tpl.id
                        Surface(
                            shape = RoundedCornerShape(nihonStyleCornerRadius(false)),
                            color = InkMedium,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = tpl.jp,
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = NotoSansJP,
                                        modifier = Modifier.weight(1f)
                                    )
                                    NihonStyleIconButton(
                                        onClick = { TtsManager.speak(context, tpl.jp, tpl.kana, 1.0f) },
                                        size = 32.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Nghe phát âm",
                                            tint = GoldAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = tpl.kana,
                                    color = SakuraPink,
                                    fontSize = 11.5.sp,
                                    fontFamily = NotoSansJP
                                )
                                Text(
                                    text = tpl.vi,
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    NihonStyleButton(
                                        onClick = {
                                            if (sendingId != null) return@NihonStyleButton
                                            scope.launch {
                                                sendingId = tpl.id
                                                val res = NihonlishBackendClient.sendSocialPostcard(targetUid, tpl.id)
                                                sendingId = null
                                                res.onSuccess {
                                                    SoundEffectManager.playCollectSound()
                                                    Toast.makeText(
                                                        context,
                                                        "Đã gửi thiệp tới $targetName!",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                    onSent()
                                                    onDismiss()
                                                }.onFailure { err ->
                                                    SoundEffectManager.playIncorrectSound()
                                                    Toast.makeText(
                                                        context,
                                                        err.message ?: "Không thể gửi thiệp lúc này.",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        },
                                        containerColor = NihonRedLight,
                                        contentColor = Color.White,
                                        enabled = sendingId == null
                                    ) {
                                        if (isSendingThis) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Send,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Gửi", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
