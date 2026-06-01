package com.group02.mobile.data.repository

import com.group02.mobile.data.model.alphabet.KanaCharacter
import com.group02.mobile.data.model.alphabet.KanaRow
import com.group02.mobile.data.model.alphabet.KanaType

object KanaRepository {
    private val basicRows = listOf(
        KanaRow("row_a", "Hàng A", listOf(
            KanaCharacter("kana_a","あ", "ア", "a", "あめ", "ame", "mưa"),
            KanaCharacter("kana_i","い", "イ", "i", "いぬ", "inu", "con chó"),
            KanaCharacter("kana_u","う", "ウ", "u", "うみ", "umi", "biển"),
            KanaCharacter("kana_e","え", "エ", "e", "えき", "eki", "nhà ga"),
            KanaCharacter("kana_o","お", "オ", "o", "おにぎり", "onigiri", "cơm nắm")
        )),
        KanaRow("row_k", "Hàng K (Ka)", listOf(
            KanaCharacter("kana_ka","か", "カ", "ka", "かさ", "kasa", "cái ô"),
            KanaCharacter("kana_ki","き", "キ", "ki", "きのこ", "kinoko", "nấm"),
            KanaCharacter("kana_ku","く", "ク", "ku", "くるま", "kuruma", "ô tô"),
            KanaCharacter("kana_ke","け", "ケ", "ke", "けいさつ", "keisatsu", "cảnh sát"),
            KanaCharacter("kana_ko","こ", "コ", "ko", "こども", "kodomo", "trẻ em")
        )),
        KanaRow("row_s", "Hàng S (Sa)", listOf(
            KanaCharacter("kana_sa","さ", "サ", "sa", "さくら", "sakura", "hoa anh đào"),
            KanaCharacter("kana_shi","し", "シ", "shi", "しろ", "shiro", "màu trắng"),
            KanaCharacter("kana_su","す", "ス", "su", "すいか", "suika", "dưa hấu"),
            KanaCharacter("kana_se","せ", "セ", "se", "せんせい", "sensei", "giáo viên"),
            KanaCharacter("kana_so","そ", "ソ", "so", "そら", "sora", "bầu trời")
        )),
        KanaRow("row_t", "Hàng T (Ta)", listOf(
            KanaCharacter("kana_ta","た", "タ", "ta", "たべもの", "tabemono", "thức ăn"),
            KanaCharacter("kana_chi","ち", "チ", "chi", "ちかてつ", "chikatetsu", "tàu điện ngầm"),
            KanaCharacter("kana_tsu","つ", "ツ", "tsu", "つくえ", "tsukue", "bàn"),
            KanaCharacter("kana_te","て", "テ", "te", "てがみ", "tegami", "bức thư"),
            KanaCharacter("kana_to","と", "ト", "to", "とけい", "tokei", "đồng hồ")
        )),
        KanaRow("row_n", "Hàng N (Na)", listOf(
            KanaCharacter("kana_na","な", "ナ", "na", "なつ", "natsu", "mùa hè"),
            KanaCharacter("kana_ni","に", "ニ", "ni", "にく", "niku", "thịt"),
            KanaCharacter("kana_nu","ぬ", "ヌ", "nu", "ぬいぐるみ", "nuigurumi", "thú nhồi bông"),
            KanaCharacter("kana_ne","ね", "ネ", "ne", "ねこ", "neko", "con mèo"),
            KanaCharacter("kana_no","の", "ノ", "no", "のみもの", "nomimono", "đồ uống")
        )),
        KanaRow("row_h", "Hàng H (Ha)", listOf(
            KanaCharacter("kana_ha","は", "ハ", "ha", "はな", "hana", "hoa"),
            KanaCharacter("kana_hi","ひ", "ヒ", "hi", "ひこうき", "hikouki", "máy bay"),
            KanaCharacter("kana_fu","ふ", "フ", "fu", "ふね", "fune", "thuyền"),
            KanaCharacter("kana_he","へ", "ヘ", "he", "へや", "heya", "căn phòng"),
            KanaCharacter("kana_ho","ほ", "ホ", "ho", "ほん", "hon", "sách")
        )),
        KanaRow("row_m", "Hàng M (Ma)", listOf(
            KanaCharacter("kana_ma","ま", "マ", "ma", "まど", "mado", "cửa sổ"),
            KanaCharacter("kana_mi","み", "ミ", "mi", "みず", "mizu", "nước"),
            KanaCharacter("kana_mu","む", "ム", "mu", "むし", "mushi", "côn trùng"),
            KanaCharacter("kana_me","め", "メ", "me", "めがね", "megane", "kính mắt"),
            KanaCharacter("kana_mo","も", "モ", "mo", "もも", "momo", "quả đào")
        )),
        KanaRow("row_y", "Hàng Y (Ya)", listOf(
            KanaCharacter("kana_ya","や", "ヤ", "ya", "やま", "yama", "núi"),
            KanaCharacter("kana_yu","ゆ", "ユ", "yu", "ゆき", "yuki", "tuyết"),
            KanaCharacter("kana_yo","よ", "ヨ", "yo", "よる", "yoru", "buổi tối")
        )),
        KanaRow("row_r", "Hàng R (Ra)", listOf(
            KanaCharacter("kana_ra","ら", "ラ", "ra", "らいおん", "raion", "sư tử"),
            KanaCharacter("kana_ri","り", "リ", "ri", "りんご", "ringo", "quả táo"),
            KanaCharacter("kana_ru","る", "ル", "ru", "るす", "rusu", "vắng nhà"),
            KanaCharacter("kana_re","れ", "レ", "re", "れいぞうこ", "reizouko", "tủ lạnh"),
            KanaCharacter("kana_ro","ろ", "ロ", "ro", "ろうそく", "rousoku", "cây nến")
        )),
        KanaRow("row_w", "Hàng W (Wa)", listOf(
            KanaCharacter("kana_wa","わ", "ワ", "wa", "わたし", "watashi", "tôi"),
            KanaCharacter("kana_wo","を", "ヲ", "wo", "", "", "")
        )),
        KanaRow("row_nn", "Âm N đặc biệt", listOf(
            KanaCharacter("kana_n","ん", "ン", "n", "", "", "")
        ))
    )

    private val dakutenRows = listOf(
        KanaRow("row_g", "Hàng G (Ga) ゛", listOf(
            KanaCharacter("kana_ga","が", "ガ", "ga"),
            KanaCharacter("kana_gi","ぎ", "ギ", "gi"),
            KanaCharacter("kana_gu","ぐ", "グ", "gu"),
            KanaCharacter("kana_ge","げ", "ゲ", "ge"),
            KanaCharacter("kana_go","ご", "ゴ", "go")
        )),
        KanaRow("row_z", "Hàng Z (Za) ゛", listOf(
            KanaCharacter("kana_za","ざ", "ザ", "za"),
            KanaCharacter("kana_ji","じ", "ジ", "ji"),
            KanaCharacter("kana_zu","ず", "ズ", "zu"),
            KanaCharacter("kana_ze","ぜ", "ゼ", "ze"),
            KanaCharacter("kana_zo","ぞ", "ゾ", "zo")
        )),
        KanaRow("row_d", "Hàng D (Da) ゛", listOf(
            KanaCharacter("kana_da","だ", "ダ", "da"),
            KanaCharacter("kana_ji_d","ぢ", "ヂ", "ji"),
            KanaCharacter("kana_zu_d","づ", "ヅ", "zu"),
            KanaCharacter("kana_de","で", "デ", "de"),
            KanaCharacter("kana_do","ど", "ド", "do")
        )),
        KanaRow("row_b", "Hàng B (Ba) ゛", listOf(
            KanaCharacter("kana_ba","ば", "バ", "ba"),
            KanaCharacter("kana_bi","び", "ビ", "bi"),
            KanaCharacter("kana_bu","ぶ", "ブ", "bu"),
            KanaCharacter("kana_be","べ", "ベ", "be"),
            KanaCharacter("kana_bo","ぼ", "ボ", "bo")
        )),
        KanaRow("row_p", "Hàng P (Pa) ゜", listOf(
            KanaCharacter("kana_pa","ぱ", "パ", "pa"),
            KanaCharacter("kana_pi","ぴ", "ピ", "pi"),
            KanaCharacter("kana_pu","ぷ", "プ", "pu"),
            KanaCharacter("kana_pe","ぺ", "ペ", "pe"),
            KanaCharacter("kana_po","ぽ", "ポ", "po")
        ))
    )

    private val youonRows = listOf(
        KanaRow("row_ky", "Hàng KY", listOf(
            KanaCharacter("kana_kya","きゃ", "キャ", "kya"), KanaCharacter("kana_kyu","きゅ", "キュ", "kyu"), KanaCharacter("kana_kyo","きょ", "キョ", "kyo")
        )),
        KanaRow("row_sy", "Hàng SY (Sha)", listOf(
            KanaCharacter("kana_sha","しゃ", "シャ", "sha"), KanaCharacter("kana_shu","しゅ", "シュ", "shu"), KanaCharacter("kana_sho","しょ", "ショ", "sho")
        )),
        KanaRow("row_ty", "Hàng TY (Cha)", listOf(
            KanaCharacter("kana_cha","ちゃ", "チャ", "cha"), KanaCharacter("kana_chu","ちゅ", "チュ", "chu"), KanaCharacter("kana_cho","ちょ", "チョ", "cho")
        )),
        KanaRow("row_ny", "Hàng NY", listOf(
            KanaCharacter("kana_nya","にゃ", "ニャ", "nya"), KanaCharacter("kana_nyu","にゅ", "ニュ", "nyu"), KanaCharacter("kana_nyo","にょ", "ニョ", "nyo")
        )),
        KanaRow("row_hy", "Hàng HY", listOf(
            KanaCharacter("kana_hya","ひゃ", "ヒャ", "hya"), KanaCharacter("kana_hyu","ひゅ", "ヒュ", "hyu"), KanaCharacter("kana_hyo","ひょ", "ヒョ", "hyo")
        )),
        KanaRow("row_my", "Hàng MY", listOf(
            KanaCharacter("kana_mya","みゃ", "ミャ", "mya"), KanaCharacter("kana_myu","みゅ", "ミュ", "myu"), KanaCharacter("kana_myo","みょ", "ミョ", "myo")
        )),
        KanaRow("row_ry", "Hàng RY", listOf(
            KanaCharacter("kana_rya","りゃ", "リャ", "rya"), KanaCharacter("kana_ryu","りゅ", "リュ", "ryu"), KanaCharacter("kana_ryo","りょ", "リョ", "ryo")
        )),
        KanaRow("row_gy", "Hàng GY", listOf(
            KanaCharacter("kana_gya","ぎゃ", "ギャ", "gya"), KanaCharacter("kana_gyu","ぎゅ", "ギュ", "gyu"), KanaCharacter("kana_gyo","ぎょ", "ギョ", "gyo")
        )),
        KanaRow("row_jy", "Hàng JY", listOf(
            KanaCharacter("kana_ja","じゃ", "ジャ", "ja"), KanaCharacter("kana_ju","じゅ", "ジュ", "ju"), KanaCharacter("kana_jo","じょ", "ジョ", "jo")
        )),
        KanaRow("row_by", "Hàng BY", listOf(
            KanaCharacter("kana_bya","びゃ", "ビャ", "bya"), KanaCharacter("kana_byu","びゅ", "ビュ", "byu"), KanaCharacter("kana_byo","びょ", "ビョ", "byo")
        )),
        KanaRow("row_py", "Hàng PY", listOf(
            KanaCharacter("kana_pya","ぴゃ", "ピャ", "pya"), KanaCharacter("kana_pyu","ぴゅ", "ピュ", "pyu"), KanaCharacter("kana_pyo","ぴょ", "ピョ", "pyo")
        ))
    )

    fun getAllRows(): List<KanaRow> = basicRows + dakutenRows + youonRows
    fun getBasicRows(): List<KanaRow> = basicRows
    fun getDakutenRows(): List<KanaRow> = dakutenRows
    fun getYouonRows(): List<KanaRow> = youonRows

    fun getRowById(rowId: String): KanaRow? {
        return getAllRows().find { it.rowId == rowId }
    }

    fun getCharacterDisplay(char: KanaCharacter, type: KanaType): String {
        return if (type == KanaType.HIRAGANA) char.hiragana else char.katakana
    }
}
