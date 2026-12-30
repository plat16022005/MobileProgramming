package com.group02.mobile.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.group02.mobile.data.model.content.CurriculumExercise
import com.group02.mobile.ui.theme.*
import com.group02.mobile.utils.RomajiUtils
import com.group02.mobile.utils.SpeechToTextManager
import com.group02.mobile.utils.TtsManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object JapaneseSpeechMatcher {
    private val SINGLE_MORA_HOMOPHONES = mapOf(
        // あ
        "亜" to "あ", "阿" to "あ", "嗚呼" to "あ", "あー" to "あ", "ああ" to "あ", "あっ" to "あ",
        // い
        "胃" to "い", "意" to "い", "位" to "い", "医" to "い", "異" to "い", "井" to "い", "いー" to "い", "いい" to "い",
        // う
        "鵜" to "う", "卯" to "う", "右" to "う", "うー" to "う", "うう" to "う",
        // え
        "絵" to "え", "柄" to "え", "江" to "え", "重" to "え", "えー" to "え", "ええ" to "え", "えっ" to "え",
        // お
        "尾" to "お", "雄" to "お", "緒" to "お", "御" to "お", "王" to "お", "大" to "お", "おー" to "お", "おお" to "お", "を" to "お",
        // か
        "蚊" to "か", "科" to "か", "課" to "か", "可" to "か", "香" to "か", "かー" to "か",
        // き
        "木" to "き", "気" to "き", "黄" to "き", "期" to "き", "機" to "き", "記" to "き", "きー" to "き", "キー" to "き",
        // く
        "区" to "く", "苦" to "く", "句" to "く", "9" to "く", "九" to "く", "くー" to "く",
        // け
        "毛" to "け", "家" to "け", "けー" to "け",
        // こ
        "子" to "こ", "粉" to "こ", "個" to "こ", "弧" to "こ", "こー" to "こ", "こう" to "こ",
        // さ
        "差" to "さ", "左" to "さ", "茶" to "さ", "さー" to "さ", "さあ" to "さ",
        // し
        "市" to "し", "死" to "し", "詩" to "し", "四" to "し", "4" to "し", "氏" to "し", "しー" to "し", "シー" to "し",
        // す
        "巣" to "す", "酢" to "す", "素" to "す", "州" to "す", "すー" to "す",
        // せ
        "背" to "せ", "瀬" to "せ", "せー" to "せ",
        // そ
        "祖" to "そ", "そー" to "そ", "そう" to "そ",
        // た
        "田" to "た", "他" to "た", "多" to "た", "たー" to "た",
        // ち
        "血" to "ち", "地" to "ち", "知" to "ち", "乳" to "ち", "ちー" to "ち",
        // つ
        "津" to "つ", "都" to "つ", "つー" to "つ", "ツー" to "つ",
        // て
        "手" to "て", "てー" to "て",
        // と
        "戸" to "と", "とー" to "と", "とう" to "と",
        // な
        "名" to "な", "菜" to "な", "なー" to "な", "なあ" to "な",
        // に
        "二" to "に", "2" to "に", "荷" to "に", "煮" to "に", "にー" to "に",
        // ぬ
        "奴" to "ぬ", "ぬー" to "ぬ",
        // ね
        "根" to "ね", "音" to "ね", "値" to "ね", "ねー" to "ね", "ねえ" to "ね",
        // の
        "野" to "の", "脳" to "の", "能" to "の", "のー" to "の", "ノー" to "の",
        // は
        "歯" to "は", "葉" to "は", "派" to "は", "羽" to "は", "はー" to "は", "はあ" to "は",
        // ひ
        "日" to "ひ", "火" to "ひ", "非" to "ひ", "費" to "ひ", "灯" to "ひ", "ひー" to "ひ",
        // ふ
        "譜" to "ふ", "府" to "ふ", "負" to "ふ", "歩" to "ふ", "ふー" to "ふ", "ふう" to "ふ",
        // へ
        "辺" to "へ", "へー" to "へ", "へえ" to "へ",
        // ほ
        "穂" to "ほ", "帆" to "ほ", "補" to "ほ", "ほー" to "ほ", "ほう" to "ほ",
        // ま
        "間" to "ま", "魔" to "ま", "真" to "ま", "まー" to "ま", "まあ" to "ま",
        // み
        "実" to "み", "身" to "み", "味" to "み", "見" to "み", "みー" to "み",
        // む
        "無" to "む", "夢" to "む", "6" to "む", "むー" to "む",
        // め
        "目" to "め", "芽" to "め", "女" to "め", "めー" to "め",
        // も
        "藻" to "も", "喪" to "も", "もー" to "も", "もう" to "も",
        // や
        "矢" to "や", "屋" to "や", "やー" to "や", "やあ" to "や",
        // ゆ
        "湯" to "ゆ", "ゆー" to "ゆ", "ゆう" to "ゆ", "言う" to "ゆ",
        // よ
        "世" to "よ", "夜" to "よ", "代" to "よ", "よー" to "よ", "よう" to "よ",
        // ら
        "等" to "ら", "らー" to "ら", "ラー" to "ら",
        // り
        "利" to "り", "理" to "り", "里" to "り", "りー" to "り",
        // る
        "留" to "る", "るー" to "る", "ルー" to "る",
        // れ
        "例" to "れ", "礼" to "れ", "零" to "れ", "れー" to "れ",
        // ろ
        "炉" to "ろ", "路" to "ろ", "露" to "ろ", "ろー" to "ろ", "ろう" to "ろ",
        // わ
        "輪" to "わ", "和" to "わ", "話" to "わ", "わー" to "わ", "わあ" to "わ",
        // ん
        "うん" to "ん", "うーん" to "ん", "んー" to "ん", "んん" to "ん", "んっ" to "ん",
        "運" to "ん", "えぬ" to "ん", "エヌ" to "ん", "n" to "ん", "nn" to "ん",
        "ウン" to "ん", "ウーン" to "ん",
        // が〜ご
        "画" to "が", "蛾" to "が", "我" to "が", "がー" to "が",
        "義" to "ぎ", "儀" to "ぎ", "技" to "ぎ", "ぎー" to "ぎ",
        "具" to "ぐ", "愚" to "ぐ", "ぐー" to "ぐ",
        "下" to "げ", "げー" to "げ",
        "語" to "ご", "5" to "ご", "五" to "ご", "碁" to "ご", "ごー" to "ご",
        // ざ〜ぞ
        "座" to "ざ", "ざー" to "ざ",
        "字" to "じ", "時" to "じ", "事" to "じ", "次" to "じ", "痔" to "じ", "ぢ" to "じ", "じー" to "じ",
        "図" to "ず", "づ" to "ず", "ずー" to "ず",
        "是" to "ぜ", "ぜー" to "ぜ",
        "象" to "ぞ", "ぞー" to "ぞ",
        // だ・で・ど
        "打" to "だ", "だー" to "だ",
        "出" to "で", "でー" to "で",
        "度" to "ど", "土" to "ど", "どー" to "ど",
        // ば〜ぼ
        "場" to "ば", "ばー" to "ば",
        "美" to "び", "微" to "び", "びー" to "び",
        "部" to "ぶ", "武" to "ぶ", "ぶー" to "ぶ",
        "べー" to "べ",
        "墓" to "ぼ", "簿" to "ぼ", "ぼー" to "ぼ",
        // ぱ〜ぽ
        "ぱー" to "ぱ", "ぴー" to "ぴ", "ぷー" to "ぷ", "ぺー" to "ぺ", "ぽー" to "ぽ",
        // 数字
        "一" to "いち", "1" to "いち",
        "三" to "さん", "3" to "さん",
        "七" to "なな", "7" to "なな",
        "八" to "はち", "8" to "はち",
        "十" to "じゅう", "10" to "じゅう",
        "0" to "ぜろ"
    )

    private fun canonicalizeShortMora(s: String): String = when (s) {
        "を" -> "お"
        "ぢ" -> "じ"
        "づ" -> "ず"
        else -> s
    }

    private fun normalizeTargets(acceptedTargets: List<String>): List<String> = acceptedTargets
        .flatMap { it.split("|") }
        .map { RomajiUtils.normalizeJapaneseForMatch(it) }
        .filter { it.isNotEmpty() }
        .distinct()

    private fun normalizeShortSpoken(raw: String): List<String> {
        val trimmed = raw.trim()
        val norm = RomajiUtils.normalizeJapaneseForMatch(trimmed)
        val out = LinkedHashSet<String>()
        fun addWithCanonical(value: String) {
            if (value.isNotEmpty()) {
                out.add(value)
                out.add(canonicalizeShortMora(value))
            }
        }
        addWithCanonical(norm)
        SINGLE_MORA_HOMOPHONES[trimmed]?.let { addWithCanonical(it) }
        SINGLE_MORA_HOMOPHONES[norm]?.let { addWithCanonical(it) }
        // Collapse single-kana elongation or trailing sokuon (e.g., "あー", "ああ", "んっ" -> "あ", "ん")
        val noChoon = norm.replace("ー", "").trimEnd('っ')
        addWithCanonical(noChoon)
        SINGLE_MORA_HOMOPHONES[noChoon]?.let { addWithCanonical(it) }
        if (noChoon.length in 2..3 && noChoon.all { it == noChoon[0] }) {
            addWithCanonical(noChoon[0].toString())
        }
        return out.toList()
    }

    fun minTargetLength(acceptedTargets: List<String>): Int =
        normalizeTargets(acceptedTargets).minOfOrNull { it.length } ?: 1

    fun passThresholdFor(acceptedTargets: List<String>): Int {
        val minTargetLen = minTargetLength(acceptedTargets)
        return if (minTargetLen <= 2) 100 else 85
    }

    fun scoreMatch(spokenCandidates: List<String>, acceptedTargets: List<String>): Int {
        val normTargets = normalizeTargets(acceptedTargets)
        if (normTargets.isEmpty() || spokenCandidates.isEmpty()) return 0

        val minTargetLen = normTargets.minOf { it.length }
        val candidatesToCheck: List<Pair<String, Int>> = when {
            minTargetLen >= 6 -> listOf(spokenCandidates.first() to 100)
            minTargetLen in 3..5 -> buildList {
                add(spokenCandidates.first() to 100)
                spokenCandidates.getOrNull(1)?.let { add(it to 95) }
                spokenCandidates.getOrNull(2)?.let { add(it to 95) }
            }
            else -> spokenCandidates.take(8).map { it to 100 }
        }

        var best = 0
        for ((rawSpoken, hypothesisCap) in candidatesToCheck) {
            val sNorm = RomajiUtils.normalizeJapaneseForMatch(rawSpoken)
            val sHira = RomajiUtils.normalizeJapaneseForMatch(RomajiUtils.toHiragana(rawSpoken))
            val shortVariants = if (minTargetLen <= 3) normalizeShortSpoken(rawSpoken) else emptyList()
            for (target in normTargets) {
                val tHira = RomajiUtils.normalizeJapaneseForMatch(RomajiUtils.toHiragana(target))
                val pairs = buildList {
                    add(sNorm to target)
                    add(sHira to target)
                    add(sNorm to tHira)
                    add(sHira to tHira)
                    if (target.length <= 3 || tHira.length <= 3) {
                        val tCanon = canonicalizeShortMora(target)
                        val tHiraCanon = canonicalizeShortMora(tHira)
                        for (sv in shortVariants) {
                            add(sv to target)
                            add(sv to tHira)
                            add(sv to tCanon)
                            add(sv to tHiraCanon)
                        }
                    }
                }
                for ((spoken, expected) in pairs) {
                    if (spoken.isEmpty() || expected.isEmpty()) continue
                    val rawScore = if (spoken == expected) {
                        100
                    } else {
                        val sim = similarityPercent(spoken, expected)
                        if (spoken.length * 100 < expected.length * 65) {
                            minOf(sim, (spoken.length * 100) / expected.length)
                        } else {
                            sim
                        }
                    }
                    val cappedScore = minOf(rawScore, hypothesisCap)
                    if (cappedScore > best) best = cappedScore
                }
            }
        }
        return best.coerceIn(0, 100)
    }

    private fun similarityPercent(a: String, b: String): Int {
        val dist = levenshtein(a, b)
        val maxLen = maxOf(a.length, b.length)
        if (maxLen == 0) return 100
        return ((maxLen - dist) * 100) / maxLen
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }
}

@Composable
fun StarOrderTemplateText(
    template: String,
    fontSize: TextUnit = 18.sp,
    modifier: Modifier = Modifier
) {
    val styled = remember(template) {
        buildAnnotatedString {
            var i = 0
            while (i < template.length) {
                if (template[i] == '★') {
                    withStyle(SpanStyle(color = GoldAccent, fontWeight = FontWeight.ExtraBold)) {
                        append(" ★ ")
                    }
                } else {
                    append(template[i])
                }
                i++
            }
        }
    }
    Text(
        text = styled,
        fontSize = fontSize,
        color = TextPrimary,
        fontFamily = NotoSansJP,
        lineHeight = (fontSize.value * 1.55f).sp,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SentenceBuildExerciseView(
    exercise: CurriculumExercise,
    isAnswered: Boolean,
    onSubmit: (isCorrect: Boolean, userAnswer: String) -> Unit
) {
    val tiles = remember(exercise.id) { exercise.options }
    val pickedIndices = remember(exercise.id) { mutableStateListOf<Int>() }
    val allPlaced = pickedIndices.size == tiles.size && tiles.isNotEmpty()
    val builtText = pickedIndices.joinToString("") { tiles[it] }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Answer Tray
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = InkBlack,
            border = BorderStroke(
                1.2.dp,
                when {
                    isAnswered && builtText == exercise.correctAnswer -> SuccessGreen
                    isAnswered -> ErrorRed
                    pickedIndices.isNotEmpty() -> GoldAccent.copy(alpha = 0.7f)
                    else -> CardBorder
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 66.dp)
        ) {
            if (pickedIndices.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Chạm các mảnh ghép bên dưới để xếp thành câu...",
                        color = TextHint,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pickedIndices.forEachIndexed { pos, tileIdx ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GoldAccent.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, GoldAccent),
                            modifier = Modifier.clickable(enabled = !isAnswered) {
                                pickedIndices.removeAt(pos)
                            }
                        ) {
                            Text(
                                text = tiles[tileIdx],
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = NotoSansJP,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Available Scrambled Tiles
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tiles.forEachIndexed { tileIdx, chunk ->
                val used = tileIdx in pickedIndices
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (used) InkBlack.copy(alpha = 0.4f) else InkMedium,
                    border = BorderStroke(
                        1.dp,
                        if (used) CardBorder.copy(alpha = 0.35f) else SakuraPink.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.clickable(enabled = !isAnswered && !used) {
                        pickedIndices.add(tileIdx)
                    }
                ) {
                    Text(
                        text = chunk,
                        color = if (used) Color.Transparent else TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = NotoSansJP,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (!isAnswered) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { pickedIndices.clear() },
                    enabled = pickedIndices.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Xóa hết", color = TextSecondary, fontSize = 13.sp)
                }
                Button(
                    onClick = {
                        val ok = builtText == exercise.correctAnswer
                        onSubmit(ok, builtText)
                    },
                    enabled = allPlaced,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("Kiểm tra", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun MatchPairsExerciseView(
    exercise: CurriculumExercise,
    isAnswered: Boolean,
    onSubmit: (isCorrect: Boolean, userAnswer: String) -> Unit
) {
    val scope = rememberCoroutineScope()

    val pairs = remember(exercise.id) {
        exercise.options.mapNotNull { entry ->
            val parts = entry.split("|||")
            if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
        }
    }
    val rightOrder = remember(exercise.id) { pairs.indices.shuffled() }

    var selectedLeft by remember(exercise.id) { mutableStateOf<Int?>(null) }
    var selectedRight by remember(exercise.id) { mutableStateOf<Int?>(null) }
    val matchedPairs = remember(exercise.id) { mutableStateListOf<Int>() }
    var wrongAttempts by remember(exercise.id) { mutableIntStateOf(0) }
    var flashErrorLeft by remember(exercise.id) { mutableStateOf<Int?>(null) }
    var flashErrorRight by remember(exercise.id) { mutableStateOf<Int?>(null) }
    var completed by remember(exercise.id) { mutableStateOf(false) }

    fun evaluatePair(leftIdx: Int, rightOriginalIdx: Int) {
        if (leftIdx == rightOriginalIdx) {
            matchedPairs.add(leftIdx)
            selectedLeft = null
            selectedRight = null
            if (matchedPairs.size == pairs.size && !completed && !isAnswered) {
                completed = true
                val ok = wrongAttempts <= 1
                onSubmit(ok, if (wrongAttempts == 0) "Nối đúng 4/4" else "Nối xong ($wrongAttempts lần nhầm)")
            }
        } else {
            wrongAttempts++
            flashErrorLeft = leftIdx
            flashErrorRight = rightOriginalIdx
            selectedLeft = null
            selectedRight = null
            scope.launch {
                delay(420)
                if (flashErrorLeft == leftIdx) flashErrorLeft = null
                if (flashErrorRight == rightOriginalIdx) flashErrorRight = null
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Đã nối: ${matchedPairs.size}/${pairs.size} cặp",
                color = if (matchedPairs.size == pairs.size) SuccessGreen else GoldAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            if (wrongAttempts > 0) {
                Text(
                    text = "Nhầm: $wrongAttempts",
                    color = ErrorRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        pairs.indices.forEach { rowIdx ->
            val leftText = pairs[rowIdx].first
            val rightOrigIdx = rightOrder[rowIdx]
            val rightText = pairs[rightOrigIdx].second

            val leftMatched = rowIdx in matchedPairs
            val rightMatched = rightOrigIdx in matchedPairs
            val leftSelected = selectedLeft == rowIdx
            val rightSelected = selectedRight == rightOrigIdx
            val leftErr = flashErrorLeft == rowIdx
            val rightErr = flashErrorRight == rightOrigIdx

            val leftBg by animateColorAsState(
                when {
                    leftErr -> ErrorRed.copy(alpha = 0.28f)
                    leftMatched -> SuccessGreen.copy(alpha = 0.22f)
                    leftSelected -> GoldAccent.copy(alpha = 0.24f)
                    else -> InkMedium
                }, label = "leftBg"
            )
            val rightBg by animateColorAsState(
                when {
                    rightErr -> ErrorRed.copy(alpha = 0.28f)
                    rightMatched -> SuccessGreen.copy(alpha = 0.22f)
                    rightSelected -> GoldAccent.copy(alpha = 0.24f)
                    else -> InkMedium
                }, label = "rightBg"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = leftBg,
                    border = BorderStroke(
                        1.2.dp,
                        when {
                            leftErr -> ErrorRed
                            leftMatched -> SuccessGreen
                            leftSelected -> GoldAccent
                            else -> CardBorder
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(enabled = !leftMatched && !isAnswered) {
                            selectedLeft = if (selectedLeft == rowIdx) null else rowIdx
                            val r = selectedRight
                            if (selectedLeft != null && r != null) {
                                evaluatePair(selectedLeft!!, r)
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = leftText,
                            color = if (leftMatched) SuccessGreen else TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NotoSansJP,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = rightBg,
                    border = BorderStroke(
                        1.2.dp,
                        when {
                            rightErr -> ErrorRed
                            rightMatched -> SuccessGreen
                            rightSelected -> GoldAccent
                            else -> CardBorder
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(enabled = !rightMatched && !isAnswered) {
                            selectedRight = if (selectedRight == rightOrigIdx) null else rightOrigIdx
                            val l = selectedLeft
                            if (l != null && selectedRight != null) {
                                evaluatePair(l, selectedRight!!)
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = rightText,
                            color = if (rightMatched) SuccessGreen else TextPrimary,
                            fontSize = 13.sp,
                            fontFamily = NotoSansJP,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SpeakingPracticeExerciseView(
    exercise: CurriculumExercise,
    isAnswered: Boolean,
    onSubmit: (isCorrect: Boolean, userAnswer: String) -> Unit
) {
    val context = LocalContext.current
    val sttManager = remember(context) { SpeechToTextManager(context) }

    var isListening by remember(exercise.id) { mutableStateOf(false) }
    var isProcessing by remember(exercise.id) { mutableStateOf(false) }
    var isMicReady by remember(exercise.id) { mutableStateOf(false) }
    var voiceLevel by remember(exercise.id) { mutableFloatStateOf(0f) }
    var partialText by remember(exercise.id) { mutableStateOf("") }
    var lastTranscript by remember(exercise.id) { mutableStateOf("") }
    var lastScore by remember(exercise.id) { mutableStateOf<Int?>(null) }
    var errorMsg by remember(exercise.id) { mutableStateOf<String?>(null) }
    var attempts by remember(exercise.id) { mutableIntStateOf(0) }

    val acceptedTargets = remember(exercise.id) {
        (exercise.options + exercise.correctAnswer.split("|"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }
    val minTargetLen = remember(exercise.id) {
        JapaneseSpeechMatcher.minTargetLength(acceptedTargets)
    }
    val isShortTarget = minTargetLen <= 2
    val passThreshold = remember(exercise.id) {
        JapaneseSpeechMatcher.passThresholdFor(acceptedTargets)
    }

    fun startRecording() {
        TtsManager.stop()
        errorMsg = null
        partialText = ""
        isProcessing = false
        isMicReady = false
        voiceLevel = 0f
        isListening = true
        sttManager.startListening(
            onResult = { best ->
                isListening = false
                isProcessing = false
                isMicReady = false
                voiceLevel = 0f
                if (best.isBlank()) {
                    errorMsg = "Chưa nghe rõ giọng đọc, thử nói lại nhé!"
                }
            },
            onError = { err ->
                isListening = false
                isProcessing = false
                isMicReady = false
                voiceLevel = 0f
                errorMsg = err
            },
            onPartialResult = { partial ->
                partialText = partial
            },
            languageTag = "ja-JP",
            shortUtterance = isShortTarget,
            onReady = {
                isMicReady = true
            },
            onRmsChanged = { rmsDb ->
                voiceLevel = ((rmsDb + 2f) / 12f).coerceIn(0f, 1f)
            },
            onAllResults = { list ->
                isListening = false
                isProcessing = false
                isMicReady = false
                voiceLevel = 0f
                val all = list.filter { it.isNotBlank() }
                if (all.isEmpty()) {
                    errorMsg = "Chưa nghe rõ giọng đọc, thử nói lại nhé!"
                    return@startListening
                }
                val bestText = all.first()
                lastTranscript = bestText
                val score = JapaneseSpeechMatcher.scoreMatch(all, acceptedTargets)
                lastScore = score
                attempts++
                if (!isAnswered) {
                    if (score >= passThreshold) {
                        onSubmit(true, "$bestText ($score%)")
                    } else if (attempts >= 3) {
                        onSubmit(false, "$bestText ($score%)")
                    }
                }
            }
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecording()
        } else {
            errorMsg = "Cần cấp quyền micro để luyện phát âm."
        }
    }

    DisposableEffect(exercise.id) {
        onDispose {
            sttManager.destroy()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { TtsManager.speak(context, exercise.speakText.ifBlank { exercise.prompt }, "", 1.0f) },
                border = BorderStroke(1.dp, SakuraPink),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = SakuraPink, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Nghe mẫu 1.0x", color = SakuraPink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { TtsManager.speak(context, exercise.speakText.ifBlank { exercise.prompt }, "", 0.7f) },
                border = BorderStroke(1.dp, GoldAccent),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.SlowMotionVideo, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("0.7x", color = GoldAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (!isAnswered) {
            Button(
                onClick = {
                    if (isListening) {
                        sttManager.stopListening()
                        isListening = false
                        isProcessing = true
                        isMicReady = false
                        voiceLevel = 0f
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) startRecording()
                        else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                enabled = !isProcessing,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        isListening && isMicReady -> ErrorRed
                        isListening -> GoldAccent.copy(alpha = 0.72f)
                        else -> GoldAccent
                    },
                    contentColor = if (isListening && isMicReady) OnAccentLight else OnAccent,
                    disabledContainerColor = GoldAccent.copy(alpha = 0.4f),
                    disabledContentColor = OnAccent.copy(alpha = 0.6f)
                ),
                modifier = Modifier.size(72.dp),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = "Ghi âm",
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = when {
                    isProcessing -> "Đang xử lý giọng đọc..."
                    isListening && !isMicReady -> "Đang mở micro..."
                    isListening && partialText.isNotBlank() -> "Đang nghe: $partialText"
                    isListening -> "Đang nghe · Hãy nói ngay!"
                    else -> "Chạm micro để đọc (lượt $attempts/3)"
                },
                color = when {
                    isProcessing -> GoldAccent
                    isListening && !isMicReady -> GoldAccent
                    isListening -> SakuraPink
                    else -> TextSecondary
                },
                fontSize = 12.sp,
                fontWeight = if (isListening || isProcessing) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center
            )
            if (isListening && isMicReady) {
                LinearProgressIndicator(
                    progress = { voiceLevel },
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = SakuraPink,
                    trackColor = InkMedium
                )
            }
            if (isShortTarget && !isListening) {
                Text(
                    text = "Mẹo: Đọc rõ và kéo nhẹ âm để micro bắt tốt hơn",
                    color = TextHint,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        val scoreVal = lastScore
        if (scoreVal != null && lastTranscript.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (scoreVal >= passThreshold) SuccessGreen.copy(alpha = 0.18f) else ErrorRed.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, if (scoreVal >= passThreshold) SuccessGreen else ErrorRed),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Bạn đọc: 「$lastTranscript」",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontFamily = NotoSansJP
                    )
                    Text(
                        text = if (scoreVal >= passThreshold) "Độ khớp: $scoreVal% — Rất tốt!" else "Độ khớp: $scoreVal% — Cần đạt ≥ $passThreshold%, thử đọc lại nhé!",
                        color = if (scoreVal >= passThreshold) SuccessGreen else ErrorRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        errorMsg?.let { err ->
            Text(
                text = err,
                color = ErrorRed,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }

        if (!isAnswered) {
            Spacer(modifier = Modifier.height(2.dp))
            OutlinedButton(
                onClick = {
                    sttManager.stopListening()
                    isListening = false
                    isProcessing = false
                    isMicReady = false
                    voiceLevel = 0f
                    onSubmit(true, "Tự xác nhận phát âm")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, SakuraPink.copy(alpha = 0.75f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = InkMedium,
                    contentColor = SakuraPink
                )
            ) {
                Icon(
                    imageVector = Icons.Default.MicOff,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Hiện tại không nói được",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TypingInputExerciseView(
    exercise: CurriculumExercise,
    isAnswered: Boolean,
    onSubmit: (isCorrect: Boolean, userAnswer: String) -> Unit
) {
    var input by remember(exercise.id) { mutableStateOf("") }
    val previewHira = remember(input) {
        if (input.any { it.code < 128 && it.isLetter() }) RomajiUtils.toHiragana(input) else ""
    }

    val accepted = remember(exercise.id) {
        (exercise.options + exercise.correctAnswer)
            .map { RomajiUtils.normalizeJapaneseForMatch(it) }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun checkInput() {
        val raw = input.trim()
        if (raw.isEmpty() || isAnswered) return
        val normRaw = RomajiUtils.normalizeJapaneseForMatch(raw)
        val normHira = RomajiUtils.normalizeJapaneseForMatch(RomajiUtils.toHiragana(raw))
        val ok = normRaw in accepted || normHira in accepted
        onSubmit(ok, raw)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = input,
            onValueChange = { if (!isAnswered) input = it },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isAnswered,
            singleLine = true,
            placeholder = { Text("Gõ Hiragana hoặc Romaji...", color = TextHint) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { checkInput() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedBorderColor = GoldAccent,
                unfocusedBorderColor = CardBorder,
                cursorColor = GoldAccent,
                focusedContainerColor = InkBlack,
                unfocusedContainerColor = InkBlack
            ),
            shape = RoundedCornerShape(12.dp)
        )

        if (previewHira.isNotBlank() && previewHira != input.trim().lowercase()) {
            Text(
                text = "Chuyển đổi: $previewHira",
                color = SakuraPink,
                fontSize = 13.sp,
                fontFamily = NotoSansJP,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (!isAnswered) {
            Button(
                onClick = { checkInput() },
                enabled = input.trim().isNotEmpty(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = OnAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kiểm tra", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun TrueFalseExerciseView(
    exercise: CurriculumExercise,
    selectedOption: String?,
    isAnswered: Boolean,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        listOf("Đúng", "Sai").forEach { opt ->
            val isTrueBtn = opt == "Đúng"
            val isPicked = selectedOption == opt
            val isCorrect = opt == exercise.correctAnswer
            val bg = when {
                !isAnswered -> InkMedium
                isCorrect -> SuccessGreen.copy(alpha = 0.28f)
                isPicked -> ErrorRed.copy(alpha = 0.28f)
                else -> InkMedium
            }
            val border = when {
                !isAnswered -> if (isTrueBtn) SuccessGreen.copy(alpha = 0.6f) else ErrorRed.copy(alpha = 0.6f)
                isCorrect -> SuccessGreen
                isPicked -> ErrorRed
                else -> CardBorder
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bg,
                border = BorderStroke(1.4.dp, border),
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = !isAnswered) { onSelect(opt) }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 16.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isTrueBtn) Icons.Default.Check else Icons.Default.Close,
                        contentDescription = null,
                        tint = when {
                            isAnswered && isCorrect -> SuccessGreen
                            isAnswered && isPicked -> ErrorRed
                            isTrueBtn -> SuccessGreen
                            else -> ErrorRed
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = opt,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
