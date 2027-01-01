package com.group02.mobile.ui.screens.alphabet

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.group02.mobile.data.model.alphabet.KanaCharacter
import com.group02.mobile.data.model.alphabet.KanaRow
import com.group02.mobile.data.model.alphabet.KanaType
import com.group02.mobile.data.repository.KanaRepository

data class KanaHintInfo(
    val mnemonic: String,
    val pronunciationTip: String = "",
    val confusables: List<String> = emptyList()
)

data class ConfusableGroup(
    val title: String,
    val script: KanaType,
    val chars: List<Pair<String, String>>,
    val tip: String
)

object KanaProgressStore {
    private const val PREFS_NAME = "nihonlish_kana_progress"
    private const val KEY_PRACTICED = "practiced_chars"
    private const val KEY_ROW_BEST_PREFIX = "row_best_"

    private fun userKeyPrefix(): String {
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: "guest"
        return "u_${uid}_"
    }

    fun getPracticedChars(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet("${userKeyPrefix()}$KEY_PRACTICED", emptySet())?.toSet() ?: emptySet()
    }

    fun markPracticed(context: Context, displayChar: String) {
        if (displayChar.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "${userKeyPrefix()}$KEY_PRACTICED"
        val current = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (current.add(displayChar)) {
            prefs.edit().putStringSet(key, current).apply()
        }
    }

    fun countPracticed(context: Context, rows: List<KanaRow>, type: KanaType): Int {
        val practiced = getPracticedChars(context)
        return countPracticedFromSet(practiced, rows, type)
    }

    fun countPracticedFromSet(practiced: Set<String>, rows: List<KanaRow>, type: KanaType): Int {
        return rows.sumOf { row ->
            row.characters.count { ch ->
                practiced.contains(KanaRepository.getCharacterDisplay(ch, type))
            }
        }
    }

    fun recordRowBestScore(context: Context, rowId: String, type: KanaType, pct: Int) {
        val safePct = pct.coerceIn(0, 100)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "${userKeyPrefix()}$KEY_ROW_BEST_PREFIX${type.name}_$rowId"
        val prev = prefs.getInt(key, 0)
        if (safePct > prev) {
            prefs.edit().putInt(key, safePct).apply()
        }
    }

    fun getRowBestScore(context: Context, rowId: String, type: KanaType): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt("${userKeyPrefix()}$KEY_ROW_BEST_PREFIX${type.name}_$rowId", 0)
    }
}

object KanaLearningHints {

    val confusableGroups: List<ConfusableGroup> = listOf(
        ConfusableGroup(
            title = "シ vs ツ",
            script = KanaType.KATAKANA,
            chars = listOf("シ" to "shi", "ツ" to "tsu"),
            tip = "シ (shi): 2 nét chấm xếp dọc, nét hất đi NGANG từ dưới lên. ツ (tsu): 2 nét chấm xếp ngang, nét phẩy đi DỌC từ trên xuống."
        ),
        ConfusableGroup(
            title = "ソ vs ン",
            script = KanaType.KATAKANA,
            chars = listOf("ソ" to "so", "ン" to "n"),
            tip = "ソ (so): chấm đứng trên, nét phẩy dốc từ TRÊN xuống. ン (n): chấm nằm ngang, nét hất lên từ DƯỚI trái sang phải."
        ),
        ConfusableGroup(
            title = "ク vs ケ vs タ",
            script = KanaType.KATAKANA,
            chars = listOf("ク" to "ku", "ケ" to "ke", "タ" to "ta"),
            tip = "ク gọn 2 nét không có nét ngang giữa; タ có nét ngang xuyên vào trong; ケ có nét ngang nhô rõ sang bên phải."
        ),
        ConfusableGroup(
            title = "ウ vs ワ vs フ",
            script = KanaType.KATAKANA,
            chars = listOf("ウ" to "u", "ワ" to "wa", "フ" to "fu"),
            tip = "フ là khung trơn; ワ thêm 1 gạch dọc bên trái; ウ có thêm nét mũ nhỏ đứng trên đỉnh."
        ),
        ConfusableGroup(
            title = "コ vs ユ vs ヨ",
            script = KanaType.KATAKANA,
            chars = listOf("コ" to "ko", "ユ" to "yu", "ヨ" to "yo"),
            tip = "コ gồm 2 cạnh (trên & dưới); ユ có nét đáy dài hơn lòi sang hai bên; ヨ có 3 nét ngang đều nhau."
        ),
        ConfusableGroup(
            title = "わ vs れ vs ね",
            script = KanaType.HIRAGANA,
            chars = listOf("わ" to "wa", "れ" to "re", "ね" to "ne"),
            tip = "Cùng thân chữ: わ cong tròn vào trong, れ hất vểnh ra ngoài, ね cuộn thành vòng tròn nhỏ ở đuôi."
        ),
        ConfusableGroup(
            title = "ぬ vs め",
            script = KanaType.HIRAGANA,
            chars = listOf("ぬ" to "nu", "め" to "me"),
            tip = "め có đuôi thả mở (mắt tròn), ぬ có thêm nút thắt xoắn ở đuôi (sợi mì xoắn)."
        ),
        ConfusableGroup(
            title = "る vs ろ",
            script = KanaType.HIRAGANA,
            chars = listOf("る" to "ru", "ろ" to "ro"),
            tip = "る cuộn thêm vòng nhỏ ở đuôi như cầm viên ngọc (ruby), ろ để đuôi mở giống số 3."
        ),
        ConfusableGroup(
            title = "は vs ほ",
            script = KanaType.HIRAGANA,
            chars = listOf("は" to "ha", "ほ" to "ho"),
            tip = "は chỉ có 1 nét ngang ở trên, ほ có 2 nét ngang giống đội thêm chiếc mũ."
        ),
        ConfusableGroup(
            title = "さ vs ち",
            script = KanaType.HIRAGANA,
            chars = listOf("さ" to "sa", "ち" to "chi"),
            tip = "さ quay mặt sang trái (giống số 5 ngược nhẹ), ち quay bụng tròn sang phải (giống số 5 xuôi)."
        )
    )

    private val hiraganaHints: Map<String, KanaHintInfo> = mapOf(
        "あ" to KanaHintInfo("Giống quả táo (apple) có cuống ở trên và vòng tròn bên dưới.", "Đọc ngắn, rõ như chữ 'a' tiếng Việt.", listOf("お")),
        "い" to KanaHintInfo("Hai nét đứng song song như hai chiếc cột thẳng.", "Đọc như 'i' nhưng gọn và hơi khép môi."),
        "う" to KanaHintInfo("Giống cái tai người đang lắng nghe hoặc chữ 'u' nghiêng.", "Đọc nhẹ, không chu môi tròn quá như tiếng Việt."),
        "え" to KanaHintInfo("Giống chữ Z uốn lượn nghệ thuật.", "Đọc như 'ê' ngắn gọn."),
        "お" to KanaHintInfo("Giống chữ 'a' nhưng đội thêm một dấu chấm nhỏ bên phải (onigiri).", "Đọc như 'ô' nhẹ nhàng.", listOf("あ", "む")),

        "か" to KanaHintInfo("Giống lưỡi dao (katana) chém kèm một giọt nước bắn sang phải.", "Bật hơi rất nhẹ ở đầu chữ 'k'."),
        "き" to KanaHintInfo("Giống chiếc chìa khóa (key) có hai răng ngang.", "Âm 'ki' gọn, sáng.", listOf("さ")),
        "く" to KanaHintInfo("Giống mỏ chim cu đang há ra (ku-ku).", "Đọc 'ư' không chu môi mạnh."),
        "け" to KanaHintInfo("Giống cánh cổng hay thùng gỗ (keg).", "Đọc 'kê' rõ ràng.", listOf("は")),
        "こ" to KanaHintInfo("Hai con cá bơi song song đối đầu (koi).", "Đọc 'kô' ngắn gọn."),

        "さ" to KanaHintInfo("Nét cong phía dưới giống chữ 's' mềm mại.", "Đọc nhẹ như 'xa/sa'.", listOf("き", "ち")),
        "し" to KanaHintInfo("Giống chiếc cần câu cá (shi) đang thả xuống nước.", "Đọc như 'si' hơi mềm, cong lưỡi nhẹ (không nặng như 's' miền Bắc).", listOf("つ")),
        "す" to KanaHintInfo("Một sợi mì xoắn rơi xuống như vòng lặp.", "Âm 'u' đọc rất ngắn và nhẹ (su gần như 'sư')."),
        "せ" to KanaHintInfo("Giống hai người ngồi nói chuyện (sensei).", "Đọc 'xê/sê' rõ."),
        "そ" to KanaHintInfo("Giống đường khâu zic-zac (so = sew).", "Đọc 'xô/sô' ngắn gọn."),

        "た" to KanaHintInfo("Nhìn giống chính chữ 'ta' viết cách điệu.", "Bật âm 't' rõ ở đầu lưỡi.", listOf("な")),
        "ち" to KanaHintInfo("Giống số 5 (cheer leader đang tạo dáng).", "Đọc như 'chi' trong tiếng Việt nhưng nhẹ hơn.", listOf("さ")),
        "つ" to KanaHintInfo("Giống con sóng thần (tsunami) cuộn tròn.", "Đọc liền 'ts' + 'ư' (nghe hơi giống 'chư' chạm răng).", listOf("し")),
        "て" to KanaHintInfo("Giống hình bàn tay (te) đang xòe ra.", "Đọc 'tê' dứt khoát."),
        "と" to KanaHintInfo("Giống ngón chân (toe) có cái gai nhỏ đâm vào.", "Đọc 'tô' ngắn."),

        "な" to KanaHintInfo("Một chữ thập bên cạnh đường xoắn nhỏ.", "Đọc 'na' nhẹ nhàng.", listOf("た")),
        "に" to KanaHintInfo("Giống chữ 'co' thêm nét đứng (2 = ni, hai phần).", "Đọc 'ni' gọn."),
        "ぬ" to KanaHintInfo("Đũa gắp sợi mì (noodles) có vòng xoắn nhỏ ở đuôi.", "Phân biệt với め: ぬ có thêm nút thắt cuối!", listOf("め")),
        "ね" to KanaHintInfo("Con mèo (neko) cuộn tròn chiếc đuôi ở góc phải.", "Đuôi cuộn tròn phân biệt với わ và れ.", listOf("わ", "れ")),
        "の" to KanaHintInfo("Giống biển báo cấm 'NO' xoay tròn một nét.", "Nét đơn giản nhất, đọc 'nô'."),

        "は" to KanaHintInfo("Giống chữ 'h' hoa nối thêm chữ 'a' ở bên phải.", "Khi làm trợ từ trong câu sẽ đọc là 'wa'.", listOf("ほ", "ま")),
        "ひ" to KanaHintInfo("Giống khuôn miệng đang cười 'hi hi'.", "Âm 'hi' bật hơi nhẹ."),
        "ふ" to KanaHintInfo("Giống đỉnh núi Phú Sĩ (Fuji) và những đám mây xung quanh.", "Thổi hơi nhẹ qua hai môi (lai giữa 'ph' và 'h')."),
        "へ" to KanaHintInfo("Mái nhà tam giác vươn lên cao.", "Khi làm trợ từ trong câu sẽ đọc là 'e'."),
        "ほ" to KanaHintInfo("Giống chữ は nhưng thêm 1 nét ngang ở trên đầu.", "Đọc 'hô' tròn miệng.", listOf("は", "ま")),

        "ま" to KanaHintInfo("Giống cột buồm (mast) có hai thanh ngang.", "Đọc 'ma' rõ ràng.", listOf("は", "ほ")),
        "み" to KanaHintInfo("Nhìn như số 21 (mi = tuổi 21?).", "Đọc 'mi' ngắn."),
        "む" to KanaHintInfo("Giống con bò kêu 'muuu' có cái đuôi cong.", "Đọc 'mư' nhẹ.", listOf("お")),
        "め" to KanaHintInfo("Giống con mắt (me) mở tròn, không có nút xoắn đuôi.", "Đuôi mở trơn để khác với ぬ.", listOf("ぬ")),
        "も" to KanaHintInfo("Giống lưỡi câu có 2 ngạnh để bắt thêm nhiều cá (more).", "Đọc 'mô' ngắn."),

        "や" to KanaHintInfo("Giống khuôn mặt con bò Tây Tạng (yak) có sừng nhỏ.", "Đọc 'da/ya' nhẹ."),
        "ゆ" to KanaHintInfo("Giống con cá bơi ngang tròn trịa.", "Đọc 'du/yu' không chu môi mạnh."),
        "よ" to KanaHintInfo("Giống người đang giơ tay chào 'Yo!'.", "Đọc 'dô/yô' gọn."),

        "ら" to KanaHintInfo("Giống con thỏ (rabbit) đang vểnh tai ngồi.", "Âm 'r' tiếng Nhật lướt nhẹ giữa 'l' và 'r'."),
        "り" to KanaHintInfo("Hai cây sậy (reed) cao thấp đứng cạnh nhau.", "Đọc lướt nhẹ 'ri/li'."),
        "る" to KanaHintInfo("Giống số 3 có thêm vòng tròn nhỏ ở đuôi (ruby).", "Nhớ 'ru' có vòng ngọc, 'ro' không có.", listOf("ろ")),
        "れ" to KanaHintInfo("Nét đuôi hất vểnh ra ngoài như đang vươn lên.", "Khác với わ (cong vào) và ね (xoắn vòng).", listOf("わ", "ね")),
        "ろ" to KanaHintInfo("Giống số 3 trơn mượt, không có vòng tròn ở đuôi.", "Đọc 'rô' nhẹ.", listOf("る")),

        "わ" to KanaHintInfo("Đuôi chữ uốn cong tròn ôm vào trong.", "Khác với れ (hất ra) và ね (cuộn nút).", listOf("れ", "ね")),
        "を" to KanaHintInfo("Hình người đang đi trên dây.", "Chủ yếu dùng làm trợ từ, thường đọc là 'o'."),
        "ん" to KanaHintInfo("Giống hệt chữ 'n' viết thường hơi nghiêng.", "Đứng riêng không bắt đầu từ; kéo dài 1 nhịp âm.")
    )

    private val katakanaHints: Map<String, KanaHintInfo> = mapOf(
        "ア" to KanaHintInfo("Giống chữ 'A' nghiêng hoặc cái rìu (axe).", "Đọc ngắn, dứt khoát như 'a'."),
        "イ" to KanaHintInfo("Giống giá vẽ tranh (easel) nghiêng.", "Đọc như 'i'."),
        "ウ" to KanaHintInfo("Giống chiếc vương miện hay chữ ワ có thêm gai trên đầu.", "Đừng nhầm với ワ và フ!", listOf("ワ", "フ")),
        "エ" to KanaHintInfo("Giống chữ 'I' in hoa nằm vuông góc (elevator).", "Đọc như 'ê'."),
        "オ" to KanaHintInfo("Giống một người mặc áo choàng đang lao tới.", "Đọc như 'ô'."),

        "カ" to KanaHintInfo("Giống hệt chữ か Hiragana nhưng nét thẳng sắc hơn.", "Bật hơi nhẹ 'k'."),
        "キ" to KanaHintInfo("Giống chìa khóa (key) không có phần vòng tròn đáy.", "Đọc 'ki' rõ."),
        "ク" to KanaHintInfo("Gồm 2 nét gọn như đuôi cá (cuckoo).", "Không có nét ngang xuyên giữa như タ.", listOf("ケ", "タ")),
        "ケ" to KanaHintInfo("Giống chữ K mở ra (keg).", "Nét ngang nhô rõ sang phải.", listOf("ク", "タ")),
        "コ" to KanaHintInfo("Hai góc vuông tạo thành cái hộp mở (corner).", "Chỉ 2 nét ngang (trên và dưới).", listOf("ユ", "ヨ")),

        "サ" to KanaHintInfo("Hai cột gỗ treo thanh ngang (sa-mu-rai).", "Đọc 'sa' nhẹ."),
        "シ" to KanaHintInfo("Khuôn mặt cười nghiêng (she is smiling): chấm dọc, hất NGANG.", "Luôn nhớ: シ nhìn sang PHẢI, ツ nhìn XUỐNG.", listOf("ツ", "ン")),
        "ス" to KanaHintInfo("Người trượt băng tạo góc nhọn (ski/su).", "Đọc 'sư' ngắn."),
        "セ" to KanaHintInfo("Gần giống chữ せ nhưng sắc cạnh và tối giản hơn.", "Đọc 'sê'."),
        "ソ" to KanaHintInfo("Hai nét chụm xuống từ TRÊN: chấm đứng, phẩy dốc xuống.", "Khác với ン (hất lên từ dưới).", listOf("ン", "ツ")),

        "タ" to KanaHintInfo("Giống chữ ク nhưng thêm một nét gạch ngang bên trong.", "Phân biệt kỹ với ク và ケ.", listOf("ク", "ケ")),
        "チ" to KanaHintInfo("Giống cái nón lá đặt trên chữ 十 (cheer).", "Đọc 'chi' nhẹ."),
        "ツ" to KanaHintInfo("Hai chấm nằm NGANG ở trên, nét phẩy kéo DỌC xuống.", "Khác với シ (chấm dọc, hất ngang).", listOf("シ", "ソ")),
        "テ" to KanaHintInfo("Giống trụ cột điện thoại (telephone).", "Đọc 'tê'."),
        "ト" to KanaHintInfo("Giống cột vật tổ (totem) có một nhánh nhỏ.", "Đọc 'tô'."),

        "ナ" to KanaHintInfo("Giống lưỡi dao (knife) bắt chéo.", "Đọc 'na'."),
        "ニ" to KanaHintInfo("Hai gạch ngang như số 2 (ni = 2 trong tiếng Nhật).", "Đọc 'ni'."),
        "ヌ" to KanaHintInfo("Giống chiếc kẹp vắt ngang.", "Đừng nhầm với ス (không có nét gạch xuyên)."),
        "ネ" to KanaHintInfo("Giống cái cây có tán gọn.", "Đọc 'nê'."),
        "ノ" to KanaHintInfo("Một nét phẩy đơn như đường chém cấm (NO).", "Rất dễ nhận diện.", listOf("メ")),

        "ハ" to KanaHintInfo("Hai nét mở rộng như mái lều (hat).", "Đọc 'ha'."),
        "ヒ" to KanaHintInfo("Giống người đang cười hay chữ 'he' vuông góc.", "Đọc 'hi'."),
        "フ" to KanaHintInfo("Giống sườn núi Phú Sĩ (Fuji) tối giản 1 nét.", "Khác ウ (có đỉnh) và ワ (có cạnh trái).", listOf("ワ", "ウ")),
        "ヘ" to KanaHintInfo("Gần giống hệt chữ へ Hiragana.", "Đọc 'hê'."),
        "ホ" to KanaHintInfo("Giống cây thánh giá (holy) có hai chấm hai bên.", "Đọc 'hô'."),

        "マ" to KanaHintInfo("Giống cánh buồm tam giác nghiêng.", "Đọc 'ma'."),
        "ミ" to KanaHintInfo("Ba nét chéo như số 3 (mi = ba nét song song).", "Đọc 'mi'."),
        "ム" to KanaHintInfo("Giống hình mũi tên nhỏ hoặc cánh mũi.", "Đọc 'mư'."),
        "メ" to KanaHintInfo("Hình dấu nhân (×) hơi nghiêng (con mắt nhắm).", "Khác ノ vì có nét gạch chéo qua.", listOf("ノ", "ナ")),
        "モ" to KanaHintInfo("Giống chữ も Hiragana viết thẳng nét.", "Đọc 'mô'."),

        "ヤ" to KanaHintInfo("Rút gọn sắc nét từ chữ や Hiragana.", "Đọc 'ya' nhẹ."),
        "ユ" to KanaHintInfo("Giống số 1 lồng trên thanh ngang dài (U-turn).", "Khác コ vì nét đáy kéo dài ra ngoài.", listOf("コ", "ヨ")),
        "ヨ" to KanaHintInfo("Giống chữ E quay ngược sang trái.", "Có đủ 3 nét ngang.", listOf("コ", "ユ")),

        "ラ" to KanaHintInfo("Giống chiếc ghế bành nghiêng.", "Âm 'r' lướt nhẹ giữa 'l' và 'r'."),
        "リ" to KanaHintInfo("Gần giống chữ り Hiragana nhưng nét thẳng hơn.", "Đọc 'ri'."),
        "ル" to KanaHintInfo("Hai nhánh cây vươn xuống (roots).", "Đọc 'rư' nhẹ."),
        "レ" to KanaHintInfo("Giống dấu tích (V) hất gọn lên.", "Đọc 'rê'."),
        "ロ" to KanaHintInfo("Hình vuông như con đường vòng (road) hoặc cái miệng.", "Đọc 'rô'."),

        "ワ" to KanaHintInfo("Giống khung cửa không có gai trên đầu.", "Khác フ (có nét dọc trái) và ウ (không có gai đỉnh).", listOf("ウ", "フ")),
        "ヲ" to KanaHintInfo("Hai nét ngang trên cùng một nét phẩy cong.", "Đọc là 'o'."),
        "ン" to KanaHintInfo("Chấm nằm ngang bên trái, nét hất đi LÊN từ dưới.", "Luôn nhớ: ン ngước LÊN, ソ cúi XUỐNG.", listOf("ソ", "シ"))
    )

    fun getHint(char: KanaCharacter, type: KanaType): KanaHintInfo {
        val display = KanaRepository.getCharacterDisplay(char, type)
        val direct = if (type == KanaType.HIRAGANA) hiraganaHints[display] else katakanaHints[display]
        if (direct != null) return direct

        // Fallback cho Âm Đục (Dakuten / Handakuten) & Âm Ghép (Youon)
        val isHandakuten = char.romaji.startsWith("p") && display.length == 1
        val isYouon = display.length > 1
        return when {
            isYouon -> KanaHintInfo(
                mnemonic = "Âm ghép: kết hợp chữ cột I với chữ nhỏ ${display.last()} để tạo 1 nhịp âm gọn '${char.romaji}'.",
                pronunciationTip = "Đọc lướt liền thành 1 phách, không tách rời 2 chữ."
            )
            isHandakuten -> KanaHintInfo(
                mnemonic = "Âm nửa đục (Handakuten): thêm dấu tròn ゜ vào hàng H để biến âm thành 'p' bật hơi.",
                pronunciationTip = "Đọc dứt khoát như chữ 'p' tiếng Anh/Việt."
            )
            else -> KanaHintInfo(
                mnemonic = "Âm đục (Dakuten): thêm hai dấu phẩy ゛ ở góc trên phải để âm rung/trầm hơn.",
                pronunciationTip = "Phát âm mạnh và trầm hơn chữ gốc tương ứng."
            )
        }
    }

    fun alignedFiveColumnSlots(row: KanaRow): List<KanaCharacter?> {
        return when (row.rowId) {
            "row_y" -> listOf(
                row.characters.getOrNull(0),
                null,
                row.characters.getOrNull(1),
                null,
                row.characters.getOrNull(2)
            )
            "row_w" -> listOf(
                row.characters.getOrNull(0),
                null,
                null,
                null,
                row.characters.getOrNull(1)
            )
            "row_nn" -> listOf(
                row.characters.getOrNull(0),
                null,
                null,
                null,
                null
            )
            else -> row.characters
        }
    }

    fun findCharacterAndRow(displayChar: String): Triple<KanaRow, KanaCharacter, KanaType>? {
        for (row in KanaRepository.getAllRows()) {
            for (ch in row.characters) {
                if (ch.hiragana == displayChar) return Triple(row, ch, KanaType.HIRAGANA)
                if (ch.katakana == displayChar) return Triple(row, ch, KanaType.KATAKANA)
            }
        }
        return null
    }
}
