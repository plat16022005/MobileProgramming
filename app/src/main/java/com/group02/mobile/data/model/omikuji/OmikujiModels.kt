package com.group02.mobile.data.model.omikuji

enum class OmikujiFortune(
    val key: String,
    val kanji: String,
    val nameVi: String,
    val nameEn: String,
    val weight: Int,
    val taglineVi: String,
    val isBadLuck: Boolean
) {
    DAIKICHI(
        key = "DAIKICHI",
        kanji = "大吉",
        nameVi = "Đại Cát",
        nameEn = "Great Blessing",
        weight = 16,
        taglineVi = "Vận may rực rỡ, làm gì cũng hanh thông!",
        isBadLuck = false
    ),
    CHUKICHI(
        key = "CHUKICHI",
        kanji = "中吉",
        nameVi = "Trung Cát",
        nameEn = "Middle Blessing",
        weight = 22,
        taglineVi = "Nỗ lực bền bỉ sẽ gặt quả ngọt xứng đáng.",
        isBadLuck = false
    ),
    SHOKICHI(
        key = "SHOKICHI",
        kanji = "小吉",
        nameVi = "Tiểu Cát",
        nameEn = "Small Blessing",
        weight = 20,
        taglineVi = "Bình an nhẹ nhàng, niềm vui nhỏ mỗi ngày.",
        isBadLuck = false
    ),
    KICHI(
        key = "KICHI",
        kanji = "吉",
        nameVi = "Cát",
        nameEn = "Blessing",
        weight = 16,
        taglineVi = "Khởi đầu thuận lợi, hành động đúng lúc sẽ tốt lành.",
        isBadLuck = false
    ),
    SUEKICHI(
        key = "SUEKICHI",
        kanji = "末吉",
        nameVi = "Mạt Cát",
        nameEn = "Future Blessing",
        weight = 12,
        taglineVi = "Kiên nhẫn chờ đợi, vận tốt sẽ nở về sau.",
        isBadLuck = false
    ),
    KYO(
        key = "KYO",
        kanji = "凶",
        nameVi = "Hung",
        nameEn = "Misfortune",
        weight = 10,
        taglineVi = "Cẩn trọng lời ăn tiếng nói và đừng chủ quan hôm nay.",
        isBadLuck = true
    ),
    DAIKYO(
        key = "DAIKYO",
        kanji = "大凶",
        nameVi = "Đại Hung",
        nameEn = "Great Misfortune",
        weight = 4,
        taglineVi = "Lùi một bước để giữ bình an — buộc quẻ để hóa giải!",
        isBadLuck = true
    );

    companion object {
        fun fromKey(key: String?): OmikujiFortune =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: KICHI
    }
}

data class OmikujiProverb(
    val id: String,
    val fortune: OmikujiFortune,
    val category: String,
    val jp: String,
    val kana: String,
    val romaji: String,
    val vi: String,
    val viMeaning: String,
    val en: String,
    val enMeaning: String,
    val author: String = "",
    val studyAdvice: String,
    val workAdvice: String,
    val moodAdvice: String
)

data class OmikujiDailyRecord(
    val dateKey: String,
    val entry: OmikujiProverb,
    val isTied: Boolean,
    val luckyKanji: String = "福",
    val luckyColorVi: String = "Đỏ son & Vàng kim"
)
