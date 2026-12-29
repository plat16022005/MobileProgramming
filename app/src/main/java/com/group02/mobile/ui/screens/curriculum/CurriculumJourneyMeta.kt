package com.group02.mobile.ui.screens.curriculum

import androidx.annotation.DrawableRes
import com.group02.mobile.R

data class ChapterBossMeta(
    val nameVi: String,
    val titleJp: String,
    @param:DrawableRes val drawableRes: Int,
    val introLine: String,
    val hitLine: String,
    val missLine: String,
    val defeatLine: String
)

object CurriculumJourneyMeta {
    private val bosses: List<ChapterBossMeta> = listOf(
        ChapterBossMeta(
            nameVi = "Kitsune Linh Hồ",
            titleJp = "狐神官",
            drawableRes = R.drawable.boss_kitsune_oracle,
            introLine = "Để vượt qua Chương này, hãy chứng minh bạn nhớ vững kiến thức nhé!",
            hitLine = "Ồ! Đòn đánh rất chuẩn xác!",
            missLine = "Hihi, suýt đúng rồi đó — bình tĩnh nào!",
            defeatLine = "Tuyệt vời! Bạn đã chinh phục thành công Chương này!"
        ),
        ChapterBossMeta(
            nameVi = "Tanuki Học Giả",
            titleJp = "狸先生",
            drawableRes = R.drawable.boss_tanuki_scribe,
            introLine = "Sẵn sàng kiểm tra vốn tiếng Nhật của Chương này chưa?",
            hitLine = "Hay lắm! Nắm bài chắc thật đấy!",
            missLine = "Ôi chao, cẩn thận bẫy nhỏ của ta nha!",
            defeatLine = "Khâm phục! Bạn đã làm chủ hoàn toàn Chương này!"
        ),
        ChapterBossMeta(
            nameVi = "Shiba Dũng Sĩ",
            titleJp = "柴勇者",
            drawableRes = R.drawable.boss_shiba_warrior,
            introLine = "Giữ chuỗi đúng thật dài để hạ gục ta thật nhanh!",
            hitLine = "Chắc tay lắm! Tiếp tục tiến lên!",
            missLine = "Đừng nản, đọc kỹ rồi phản công lại nhé!",
            defeatLine = "Chiến thắng vang dội! Mau tiếp tục Chương tiếp theo nào!"
        ),
        ChapterBossMeta(
            nameVi = "Maneki Tài Lộc",
            titleJp = "招き猫",
            drawableRes = R.drawable.boss_maneki_neko,
            introLine = "Meo~ Trả lời thật khéo để rước Xu vàng của Chương này nha!",
            hitLine = "Đúng rồi! May mắn đang đứng về phía bạn!",
            missLine = "Ôi, suýt chút nữa là trúng vàng rồi!",
            defeatLine = "Tuyệt đỉnh! Rước luôn 50 Xu thưởng vượt Chương nhé!"
        ),
        ChapterBossMeta(
            nameVi = "Tengu Phong Sư",
            titleJp = "天狗師範",
            drawableRes = R.drawable.boss_tengu_master,
            introLine = "Nhanh như gió nhưng phải chính xác từng chữ mới vượt qua ta!",
            hitLine = "Nhanh mắt tinh ý lắm!",
            missLine = "Gió thổi lướt qua mất rồi — tập trung nào!",
            defeatLine = "Đệ tử xuất sắc! Chương này đã được chinh phục!"
        ),
        ChapterBossMeta(
            nameVi = "Daruma Bất Khuất",
            titleJp = "達磨大師",
            drawableRes = R.drawable.boss_daruma_sage,
            introLine = "Ngã bảy lần đứng dậy tám lần — hãy chinh phục Chương này!",
            hitLine = "Ý chí vững vàng! Hay lắm!",
            missLine = "Không sao, đứng dậy phản công tiếp nào!",
            defeatLine = "Bền bỉ tuyệt vời! Chúc mừng bạn đã vượt qua Chương!"
        ),
        ChapterBossMeta(
            nameVi = "Kappa Thủy Thần",
            titleJp = "河童守",
            drawableRes = R.drawable.boss_kappa_guardian,
            introLine = "Nước chảy đá mòn — để xem trí nhớ của bạn sâu tới đâu!",
            hitLine = "Chuẩn xác như dòng nước trong!",
            missLine = "Trượt nhẹ một nhịp rồi đó, đọc kỹ lại nha!",
            defeatLine = "Xuất sắc lắm! Mời bạn đi tiếp sang Chương kế tiếp!"
        )
    )

    fun bossFor(unitOrder: Int): ChapterBossMeta {
        val index = (unitOrder - 1).coerceAtLeast(0) % bosses.size
        return bosses[index]
    }
}
