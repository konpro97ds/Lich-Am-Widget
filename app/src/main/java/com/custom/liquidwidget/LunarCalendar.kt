package com.custom.liquidwidget

import java.util.Calendar
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

object LunarCalendar {

    data class HolidayInfo(
        val name: String,
        val themeType: String, // "NONE", "TET", "NATIONAL", "NEW_YEAR", "MID_AUTUMN", "XMAS"
        val quote: String = "" // câu ca dao / tục ngữ đi kèm
    )

    private val CAN = arrayOf("Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý")
    private val CHI = arrayOf("Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi")

    /**
     * Chuyển đổi Dương lịch sang Âm lịch Việt Nam (múi giờ UTC+7)
     * Trả về Triple(ngày Âm, tháng Âm, chuỗi mô tả đầy đủ kèm Can Chi)
     */
    fun getLunarInfo(dd: Int, mm: Int, yy: Int): Triple<Int, Int, String> {
        val lunar = convertSolar2Lunar(dd, mm, yy, 7.0)
        val lunarDay = lunar[0]
        val lunarMonth = lunar[1]
        val lunarYear = lunar[2]
        val isLeap = lunar[3] == 1

        val canChiYear = "${CAN[(lunarYear + 6) % 10]} ${CHI[(lunarYear + 8) % 12]}"
        val leapStr = if (isLeap) " (Nhuận)" else ""
        val dayPrefix = if (lunarDay <= 10) "Mùng $lunarDay" else "$lunarDay"
        val fullText = "$dayPrefix/$lunarMonth$leapStr · Năm $canChiYear"

        return Triple(lunarDay, lunarMonth, fullText)
    }

    /**
     * Ngày cúng lễ dân gian & ngày vía Phật giáo theo Âm lịch Việt Nam.
     * Trả về chuỗi mô tả (rỗng nếu ngày thường).
     */
    fun getFolkBuddhistObservance(dd: Int, mm: Int, yy: Int): String {
        val lunar = convertSolar2Lunar(dd, mm, yy, 7.0)
        val lDay = lunar[0]
        val lMonth = lunar[1]
        val isLeap = lunar[3] == 1
        if (isLeap) return ""

        // Các ngày vía / lễ Phật giáo & tín ngưỡng dân gian cố định theo tháng/ngày Âm lịch
        val specific = when (lMonth to lDay) {
            1 to 1 -> "🙏 Vía Đức Di Lặc · Cúng Mùng 1 Đầu Năm"
            1 to 8 -> "🕯️ Cúng Sao Giải Hạn Đầu Năm"
            1 to 9 -> "🙏 Vía Ngọc Hoàng Thượng Đế"
            1 to 10 -> "🪙 Vía Thần Tài"
            1 to 15 -> "🏮 Lễ Thượng Nguyên · Rằm Tháng Giêng"
            2 to 8 -> "🪷 Phật Thích Ca Xuất Gia"
            2 to 15 -> "🪷 Phật Thích Ca Nhập Niết Bàn"
            2 to 19 -> "🪷 Vía Bồ Tát Quán Thế Âm (Đản Sanh)"
            2 to 21 -> "🪷 Vía Bồ Tát Phổ Hiền"
            3 to 3 -> "🍡 Cúng Tết Hàn Thực"
            3 to 16 -> "🪷 Vía Bồ Tát Chuẩn Đề"
            4 to 4 -> "🪷 Vía Bồ Tát Văn Thù"
            4 to 8 -> "🪷 Tắm Phật · Mùng 8 Tháng Tư"
            4 to 15 -> "🪷 Đại Lễ Phật Đản"
            5 to 5 -> "🌿 Cúng Tết Đoan Ngọ (Diệt Sâu Bọ)"
            6 to 19 -> "🪷 Vía Bồ Tát Quán Thế Âm (Thành Đạo)"
            7 to 7 -> "🌌 Lễ Thất Tịch"
            7 to 13 -> "🪷 Vía Bồ Tát Đại Thế Chí"
            7 to 15 -> "🌹 Lễ Vu Lan · Xá Tội Vong Nhân"
            7 to 30 -> "🪷 Vía Bồ Tát Địa Tạng"
            8 to 15 -> "🌕 Cúng Rằm Trung Thu"
            9 to 9 -> "🌼 Tết Trùng Cửu"
            9 to 19 -> "🪷 Vía Bồ Tát Quán Thế Âm (Xuất Gia)"
            9 to 30 -> "🪷 Vía Phật Dược Sư"
            10 to 10 -> "🌾 Tết Cơm Mới (Thường Tân)"
            10 to 15 -> "🏮 Lễ Hạ Nguyên · Rằm Tháng Mười"
            11 to 17 -> "🪷 Vía Phật A Di Đà"
            12 to 8 -> "🪷 Lễ Phật Thành Đạo (Mùng 8 Chạp)"
            12 to 16 -> "🕯️ Cúng Tất Niên Cuối Năm"
            12 to 23 -> "🐟 Cúng Ông Công Ông Táo"
            else -> ""
        }
        if (specific.isNotEmpty()) return specific

        // Ngày sóc / vọng định kỳ hằng tháng
        return when (lDay) {
            1 -> "🕯️ Cúng Mùng 1 Đầu Tháng"
            15 -> "🌕 Cúng Rằm Giữa Tháng"
            else -> ""
        }
    }

    /**
     * Ghép hiển thị vùng Lịch Âm & Sự kiện theo quy tắc:
     * Trùng nhiều thông tin trong ngày thì mỗi mục xuống một dòng (\n).
     */
    fun formatLunarDisplay(
        baseLunarStr: String,
        holidayName: String,
        gcalEvent: String,
        folkBuddhistEvent: String,
        countdownStr: String
    ): String {
        val lines = mutableListOf<String>()

        // 1. Ngày lễ lớn (nếu có)
        if (holidayName.isNotBlank()) {
            lines += holidayName
        }

        // 2. Sự kiện Google Calendar trong ngày (nếu có và không trùng tên ngày lễ)
        if (gcalEvent.isNotBlank() && !gcalEvent.equals(holidayName, ignoreCase = true)) {
            lines += "📅 $gcalEvent"
        }

        // 3. Ngày cúng lễ / vía Phật giáo (nếu có và chưa nằm trong tên ngày lễ)
        if (folkBuddhistEvent.isNotBlank()) {
            val cleanHoliday = holidayName.replace(Regex("^[^\\p{L}\\p{N}]+"), "").trim()
            val cleanFolk = folkBuddhistEvent.replace(Regex("^[^\\p{L}\\p{N}]+"), "").trim()
            val isDuplicate = cleanHoliday.isNotEmpty() && (
                cleanFolk.contains(cleanHoliday, ignoreCase = true) ||
                cleanHoliday.contains(cleanFolk, ignoreCase = true)
            )
            if (!isDuplicate) {
                lines += folkBuddhistEvent
            }
        }

        // 4. Ngày Âm lịch gốc (luôn hiển thị)
        lines += baseLunarStr

        // 5. Đếm ngược (nếu bật chế độ LUNAR và đang không trùng ngày lễ)
        if (countdownStr.isNotBlank()) {
            lines += countdownStr
        }

        return lines.joinToString("\n")
    }

    const val SCENE_EMPTY = 0   // 23-24 tháng Chạp: chỉ cây mai
    const val SCENE_CLEAN = 1   // 25 Chạp -> trước Giao Thừa: ông bà dọn dẹp nhà cửa
    const val SCENE_FULL = 2    // Giao Thừa -> mùng 4: đủ cả nhà, mai nở rộ, nồi bánh chưng
    const val SCENE_SAD = 3     // mùng 5: ông bà buồn hiu (con cháu đã đi hết)

    /**
     * Cảnh Tết theo ngày Dương lịch dd/mm/yy (tự đổi sang Âm lịch).
     * Ngày không thuộc dải Tết (ví dụ thử hiệu ứng thủ công) -> cảnh đầy đủ.
     */
    fun getTetScene(dd: Int, mm: Int, yy: Int): Int {
        val lunar = convertSolar2Lunar(dd, mm, yy, 7.0)
        val lDay = lunar[0]
        val lMonth = lunar[1]
        val isLeap = lunar[3] == 1
        if (isLeap) return SCENE_FULL
        if (lMonth == 1) return if (lDay == 5) SCENE_SAD else SCENE_FULL
        if (lMonth != 12) return SCENE_FULL
        val tomorrow = Calendar.getInstance().apply {
            set(yy, mm - 1, dd)
            add(Calendar.DAY_OF_MONTH, 1)
        }
        val tmr = convertSolar2Lunar(
            tomorrow.get(Calendar.DAY_OF_MONTH), tomorrow.get(Calendar.MONTH) + 1, tomorrow.get(Calendar.YEAR), 7.0
        )
        val isEve = tmr[0] == 1 && tmr[1] == 1          // ngày Giao Thừa (30 hoặc 29 Chạp)
        return when {
            isEve -> SCENE_FULL
            lDay < 25 -> SCENE_EMPTY
            else -> SCENE_CLEAN
        }
    }

    // ====================================================================================
    //  KHO NGÀY LỄ / NGÀY KỶ NIỆM VIỆT NAM & THẾ GIỚI + CA DAO, TỤC NGỮ
    // ====================================================================================
    private data class Obs(val dd: Int, val mm: Int, val name: String, val quote: String)

    private val SOLAR_OBS = listOf(
        Obs(3, 2, "🚩 Thành lập Đảng Cộng sản Việt Nam", "Đoàn kết là sức mạnh."),
        Obs(27, 2, "🩺 Ngày Thầy thuốc Việt Nam", "Lương y như từ mẫu."),
        Obs(26, 3, "🏅 Thành lập Đoàn TNCS Hồ Chí Minh", "Tre già măng mọc."),
        Obs(7, 4, "⚕️ Ngày Sức khỏe Thế giới", "Một nụ cười bằng mười thang thuốc bổ."),
        Obs(21, 4, "📖 Ngày Sách & Văn hóa đọc Việt Nam", "Có học mới hay, có cày mới có thóc."),
        Obs(22, 4, "🌍 Ngày Trái Đất", "Đất lành chim đậu."),
        Obs(7, 5, "🕊️ Chiến thắng Điện Biên Phủ", "Không có gì quý hơn độc lập, tự do."),
        Obs(8, 5, "➕ Ngày Chữ thập đỏ Thế giới", "Lá lành đùm lá rách."),
        Obs(19, 5, "🌺 Sinh nhật Chủ tịch Hồ Chí Minh", "Không có gì quý hơn độc lập, tự do."),
        Obs(5, 6, "🌳 Ngày Môi trường Thế giới", "Rừng vàng, biển bạc."),
        Obs(21, 6, "📰 Ngày Báo chí Cách mạng Việt Nam", "Lời nói chẳng mất tiền mua, lựa lời mà nói cho vừa lòng nhau."),
        Obs(28, 6, "👨‍👩‍👧 Ngày Gia đình Việt Nam", "Công cha như núi Thái Sơn, nghĩa mẹ như nước trong nguồn chảy ra."),
        Obs(27, 7, "🎗️ Ngày Thương binh Liệt sĩ", "Ăn quả nhớ kẻ trồng cây."),
        Obs(19, 8, "⭐ Kỷ niệm Cách mạng Tháng Tám", "Không có gì quý hơn độc lập, tự do."),
        Obs(5, 9, "🎒 Ngày Khai giảng", "Có công mài sắt, có ngày nên kim."),
        Obs(1, 10, "👴 Ngày Quốc tế Người cao tuổi", "Kính lão đắc thọ."),
        Obs(5, 10, "🍎 Ngày Nhà giáo Thế giới", "Không thầy đố mày làm nên."),
        Obs(13, 10, "💼 Ngày Doanh nhân Việt Nam", "Buôn có bạn, bán có phường."),
        Obs(31, 10, "🎃 Halloween", "Cẩn tắc vô áy náy."),
        Obs(9, 11, "⚖️ Ngày Pháp luật Việt Nam", "Gieo gió gặt bão."),
        Obs(1, 12, "🎗️ Ngày Thế giới phòng chống AIDS", "Phòng bệnh hơn chữa bệnh."),
        Obs(22, 12, "🎖️ Thành lập Quân đội Nhân dân Việt Nam", "Một cây làm chẳng nên non, ba cây chụm lại nên hòn núi cao."),
        Obs(31, 12, "🎆 Đêm Giao thừa Dương lịch", "Có chí thì nên.")
    )

    private val LUNAR_OBS = listOf(
        Obs(3, 3, "🍡 Tết Hàn Thực", "Thân em vừa trắng lại vừa tròn, bảy nổi ba chìm với nước non.")
    )

    /** Lời ca dao / tục ngữ theo từ khóa trong tên ngày lễ (từ khóa cụ thể đặt trước). */
    private val QUOTE_BY_KEYWORD = listOf(
        "Mùng 5" to "Cha mẹ nuôi con biển hồ lai láng, con nuôi cha mẹ tính tháng tính ngày.",
        "Giao Thừa" to "Tháng Giêng ăn Tết ở nhà, tháng Hai cờ bạc, tháng Ba hội hè.",
        "Tết Nguyên Đán" to "Mùng một Tết cha, mùng hai Tết mẹ, mùng ba Tết thầy.",
        "Cận Tết" to "Nhà sạch thì mát, bát sạch ngon cơm.",
        "Ông Công Ông Táo" to "Tháng Chạp là tháng trồng khoai, tháng Giêng trồng đậu, tháng Hai trồng cà.",
        "Rằm Tháng Giêng" to "Tháng Giêng ăn Tết ở nhà, tháng Hai cờ bạc, tháng Ba hội hè.",
        "Giỗ Tổ" to "Dù ai đi ngược về xuôi, nhớ ngày giỗ Tổ mùng mười tháng Ba.",
        "Đoan Ngọ" to "Phòng bệnh hơn chữa bệnh.",
        "Vu Lan" to "Lên non mới biết non cao, nuôi con mới biết công lao mẫu từ.",
        "Trung Thu" to "Mười Rằm trăng náu, mười sáu trăng treo.",
        "Phật Đản" to "Thương người như thể thương thân.",
        "Quán Thế Âm" to "Ở hiền gặp lành.",
        "Thần Tài" to "Buôn có bạn, bán có phường.",
        "Giải Phóng" to "Không có gì quý hơn độc lập, tự do.",
        "Quốc Khánh" to "Không có gì quý hơn độc lập, tự do.",
        "Văn Hóa Việt Nam" to "Bầu ơi thương lấy bí cùng, tuy rằng khác giống nhưng chung một giàn.",
        "Quốc Tế Lao Động" to "Có làm thì mới có ăn, không dưng ai dễ mang phần đến cho.",
        "Lao Động" to "Có làm thì mới có ăn, không dưng ai dễ mang phần đến cho.",
        "Thiếu Nhi" to "Trẻ em như búp trên cành, biết ăn ngủ, biết học hành là ngoan.",
        "Phụ Nữ Việt Nam" to "Giỏi việc nước, đảm việc nhà.",
        "Phụ Nữ" to "Nhất vợ nhì trời.",
        "Nhà Giáo" to "Không thầy đố mày làm nên.",
        "Tình Nhân" to "Thuận vợ thuận chồng, tát bể Đông cũng cạn.",
        "Valentine" to "Thuận vợ thuận chồng, tát bể Đông cũng cạn.",
        "Giáng Sinh" to "Của cho không bằng cách cho.",
        "Tết Dương Lịch" to "Có chí thì nên.",
        "Ngày của Mẹ" to "Lên non mới biết non cao, nuôi con mới biết công lao mẫu từ.",
        "Ngày của Cha" to "Công cha như núi Thái Sơn, nghĩa mẹ như nước trong nguồn chảy ra.",
        "Tạ Ơn" to "Ăn quả nhớ kẻ trồng cây."
    )

    private val DAILY_PROVERBS = listOf(
        "Có công mài sắt, có ngày nên kim.", "Uống nước nhớ nguồn.", "Ăn quả nhớ kẻ trồng cây.",
        "Một cây làm chẳng nên non, ba cây chụm lại nên hòn núi cao.", "Lá lành đùm lá rách.",
        "Thương người như thể thương thân.", "Học ăn, học nói, học gói, học mở.",
        "Đi một ngày đàng, học một sàng khôn.", "Có chí thì nên.", "Nước chảy đá mòn.",
        "Gần mực thì đen, gần đèn thì sáng.", "Lời chào cao hơn mâm cỗ.", "Một điều nhịn, chín điều lành.",
        "Tốt gỗ hơn tốt nước sơn.", "Cái nết đánh chết cái đẹp.", "Ở hiền gặp lành.", "Thất bại là mẹ thành công.",
        "Nhà sạch thì mát, bát sạch ngon cơm.", "Chị ngã em nâng.",
        "Anh em như thể tay chân, rách lành đùm bọc, dở hay đỡ đần.", "Một nụ cười bằng mười thang thuốc bổ.",
        "Cái khó ló cái khôn.", "Kiến tha lâu cũng đầy tổ.", "Tre già măng mọc.", "Có cứng mới đứng đầu gió.",
        "Dục tốc bất đạt.", "Trong họa có phúc.", "Đất lành chim đậu.",
        "Bầu ơi thương lấy bí cùng, tuy rằng khác giống nhưng chung một giàn.",
        "Công cha như núi Thái Sơn, nghĩa mẹ như nước trong nguồn chảy ra.",
        "Lên non mới biết non cao, nuôi con mới biết công lao mẫu từ.", "Ăn cây nào, rào cây nấy.",
        "Đói cho sạch, rách cho thơm.", "Nói phải củ cải cũng nghe.", "Mưa dầm thấm lâu.",
        "Trời nắng tốt dưa, trời mưa tốt lúa.", "Lửa thử vàng, gian nan thử sức.",
        "Muốn sang thì bắc cầu kiều, muốn con hay chữ thì yêu lấy thầy.", "Học thầy không tày học bạn.",
        "Thuốc đắng dã tật, sự thật mất lòng.", "Tích tiểu thành đại.", "Không thầy đố mày làm nên."
    )

    private fun nthWeekday(dd: Int, mm: Int, yy: Int, weekday: Int, nth: Int): Boolean {
        val c = Calendar.getInstance().apply { set(yy, mm - 1, dd) }
        return c.get(Calendar.DAY_OF_WEEK) == weekday && (dd - 1) / 7 == nth - 1
    }

    private fun extraObservance(dd: Int, mm: Int, yy: Int): HolidayInfo? {
        SOLAR_OBS.firstOrNull { it.dd == dd && it.mm == mm }?.let { return HolidayInfo(it.name, "NONE", it.quote) }
        if (mm == 5 && nthWeekday(dd, mm, yy, Calendar.SUNDAY, 2)) return HolidayInfo("💐 Ngày của Mẹ", "NONE")
        if (mm == 6 && nthWeekday(dd, mm, yy, Calendar.SUNDAY, 3)) return HolidayInfo("👔 Ngày của Cha", "NONE")
        if (mm == 11 && nthWeekday(dd, mm, yy, Calendar.THURSDAY, 4)) return HolidayInfo("🦃 Lễ Tạ Ơn", "NONE")
        val lunar = convertSolar2Lunar(dd, mm, yy, 7.0)
        if (lunar[3] == 0) {
            LUNAR_OBS.firstOrNull { it.dd == lunar[0] && it.mm == lunar[1] }?.let { return HolidayInfo(it.name, "NONE", it.quote) }
        }
        return null
    }

    private fun quoteFor(name: String): String {
        if (name.isEmpty()) return ""
        return QUOTE_BY_KEYWORD.firstOrNull { name.contains(it.first) }?.second ?: ""
    }

    /** Ngày lễ / kỷ niệm trong ngày (Việt Nam + thế giới), kèm câu ca dao tục ngữ. */
    fun getVietnameseHoliday(dd: Int, mm: Int, yy: Int): HolidayInfo {
        val core = coreHoliday(dd, mm, yy)
        val base = if (core.name.isNotEmpty()) core else (extraObservance(dd, mm, yy) ?: core)
        if (base.quote.isNotEmpty()) return base
        return base.copy(quote = quoteFor(base.name))
    }

    /**
     * Sự kiện / ngày lễ sắp tới trong 120 ngày (gồm kho ngày lễ Việt Nam, thế giới và sự kiện Google Calendar).
     * @return Pair(tên sự kiện, số ngày còn lại) hoặc null nếu không có
     */
    fun getNextEvent(dd: Int, mm: Int, yy: Int, extra: (Calendar) -> String = { "" }): Pair<String, Int>? {
        val cal = Calendar.getInstance().apply { set(yy, mm - 1, dd) }
        for (offset in 1..120) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val h = getVietnameseHoliday(cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR))
            if (h.name.isNotEmpty()) return h.name to offset
            val g = extra(cal)
            if (g.isNotEmpty()) return g to offset
        }
        return null
    }

    fun countdownText(name: String, days: Int): String =
        if (days == 1) "ngày mai: $name" else "còn $days ngày: $name"

    /** Câu ca dao / tục ngữ của ngày: mỗi ngày một câu, đổi theo ngày trong năm. */
    fun getDailyProverb(dd: Int, mm: Int, yy: Int): String {
        val c = Calendar.getInstance().apply { set(yy, mm - 1, dd) }
        return DAILY_PROVERBS[(c.get(Calendar.DAY_OF_YEAR) + yy) % DAILY_PROVERBS.size]
    }

    /**
     * @param mode "OFF" không hiện | "EVENT" chỉ ngày lễ | "DAILY" ngày lễ, ngày thường hiện câu của ngày
     */
    fun pickQuote(mode: String, holiday: HolidayInfo, dd: Int, mm: Int, yy: Int): String = when (mode) {
        "OFF" -> ""
        "DAILY" -> holiday.quote.ifEmpty {
            val folk = getFolkBuddhistObservance(dd, mm, yy)
            quoteFor(folk).ifEmpty { getDailyProverb(dd, mm, yy) }
        }
        else -> holiday.quote.ifEmpty { quoteFor(getFolkBuddhistObservance(dd, mm, yy)) }
    }

    /**
     * Kiểm tra ngày lễ Việt Nam & Quốc tế trong ngày hiện tại
     */
    private fun coreHoliday(dd: Int, mm: Int, yy: Int): HolidayInfo {
        val lunar = convertSolar2Lunar(dd, mm, yy, 7.0)
        val lDay = lunar[0]
        val lMonth = lunar[1]
        val isLeap = lunar[3] == 1

        // Kiểm tra ngày 30 (hoặc 29 thiếu) tháng Chạp (Tất Niên)
        val tomorrow = Calendar.getInstance().apply {
            set(yy, mm - 1, dd)
            add(Calendar.DAY_OF_MONTH, 1)
        }
        val tmrLunar = convertSolar2Lunar(
            tomorrow.get(Calendar.DAY_OF_MONTH),
            tomorrow.get(Calendar.MONTH) + 1,
            tomorrow.get(Calendar.YEAR),
            7.0
        )
        if (!isLeap && lMonth == 12 && tmrLunar[0] == 1 && tmrLunar[1] == 1) {
            return HolidayInfo("🧧 Giao Thừa · Tất Niên", "TET")
        }

        // Lễ theo Âm lịch
        if (!isLeap) {
            when {
                lMonth == 1 && lDay in 1..5 -> return HolidayInfo("🧧 Tết Nguyên Đán (Mùng $lDay)", "TET")
                lMonth == 1 && lDay == 15 -> return HolidayInfo("🏮 Rằm Tháng Giêng", "NONE")
                lMonth == 3 && lDay == 10 -> return HolidayInfo("🏛️ Giỗ Tổ Hùng Vương", "NATIONAL")
                lMonth == 4 && lDay == 15 -> return HolidayInfo("🪷 Lễ Phật Đản", "NONE")
                lMonth == 5 && lDay == 5 -> return HolidayInfo("🌿 Tết Đoan Ngọ", "NONE")
                lMonth == 7 && lDay == 15 -> return HolidayInfo("🌹 Lễ Vu Lan", "NONE")
                lMonth == 8 && lDay == 15 -> return HolidayInfo("🌕 Tết Trung Thu", "MID_AUTUMN")
                lMonth == 12 && lDay == 23 -> return HolidayInfo("🐟 Ông Công Ông Táo", "TET")
                lMonth == 12 && lDay in 25..29 -> return HolidayInfo("🧧 Cận Tết ($lDay tháng Chạp)", "TET")
            }
        }

        // Lễ theo Dương lịch
        return when {
            dd == 1 && mm == 1 -> HolidayInfo("🎉 Tết Dương Lịch", "NEW_YEAR")
            dd == 14 && mm == 2 -> HolidayInfo("💝 Lễ Tình Nhân", "NONE")
            dd == 8 && mm == 3 -> HolidayInfo("💐 Quốc Tế Phụ Nữ", "NONE")
            dd == 30 && mm == 4 -> HolidayInfo("🇻🇳 Giải Phóng Miền Nam", "NATIONAL")
            dd == 1 && mm == 5 -> HolidayInfo("🛠️ Quốc Tế Lao Động", "NATIONAL")
            dd == 1 && mm == 6 -> HolidayInfo("🎈 Quốc Tế Thiếu Nhi", "NONE")
            dd == 2 && mm == 9 -> HolidayInfo("🇻🇳 Quốc Khánh 2/9", "NATIONAL")
            dd == 20 && mm == 10 -> HolidayInfo("🌸 Phụ Nữ Việt Nam", "NONE")
            dd == 20 && mm == 11 -> HolidayInfo("📚 Nhà Giáo Việt Nam", "NONE")
            dd == 24 && mm == 11 -> HolidayInfo("🇻🇳 Ngày Văn Hóa Việt Nam", "NATIONAL")
            dd == 24 && mm == 12 -> HolidayInfo("🎄 Đêm Giáng Sinh", "XMAS")
            dd == 25 && mm == 12 -> HolidayInfo("🎅 Lễ Giáng Sinh", "XMAS")
            else -> HolidayInfo("", "NONE")
        }
    }

    /**
     * Đếm ngược ngày lễ lớn gần nhất trong vòng 15 ngày tới
     */
    fun getNextUpcomingHoliday(dd: Int, mm: Int, yy: Int): String {
        val cal = Calendar.getInstance().apply { set(yy, mm - 1, dd) }
        for (offset in 1..15) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val h = getVietnameseHoliday(
                cal.get(Calendar.DAY_OF_MONTH),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.YEAR)
            )
            if (h.name.isNotEmpty()) {
                val cleanName = h.name.replace(Regex("^[^\\p{L}\\p{N}]+"), "").trim()
                return "Còn $offset ngày tới $cleanName"
            }
        }
        return ""
    }

    // --- Thuật toán thiên văn Âm lịch Việt Nam (Hồ Ngọc Đức) ---

    private fun jdFromDate(dd: Int, mm: Int, yy: Int): Int {
        val a = (14 - mm) / 12
        val y = yy + 4800 - a
        val m = mm + 12 * a - 3
        var jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        if (jd < 2299161) {
            jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083
        }
        return jd
    }

    private fun getNewMoonDay(k: Int, timeZone: Double): Int {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val dr = PI / 180.0
        var jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3
        jd1 += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        var c1 = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * dr * m)
        c1 = c1 - 0.4068 * sin(mpr * dr) + 0.0161 * sin(dr * 2 * mpr)
        c1 -= 0.0004 * sin(dr * 3 * mpr)
        c1 = c1 + 0.0104 * sin(dr * 2 * f) - 0.0051 * sin(dr * (m + mpr))
        c1 = c1 - 0.0074 * sin(dr * (m - mpr)) + 0.0004 * sin(dr * (2 * f + m))
        c1 = c1 - 0.0004 * sin(dr * (2 * f - m)) - 0.0006 * sin(dr * (2 * f + mpr))
        c1 = c1 + 0.0010 * sin(dr * (2 * f - mpr)) + 0.0005 * sin(dr * (2 * mpr + m))
        val deltat = if (t < -11) {
            0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
        } else {
            -0.000278 + 0.000265 * t + 0.000262 * t2
        }
        val jdNew = jd1 + c1 - deltat
        return floor(jdNew + 0.5 + timeZone / 24.0).toInt()
    }

    private fun getSunLongitude(jdn: Int, timeZone: Double): Int {
        val t = (jdn - 2451545.5 - timeZone / 24.0) / 36525.0
        val t2 = t * t
        val dr = PI / 180.0
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl += (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = (l0 + dl) * dr
        l -= PI * 2 * floor(l / (PI * 2))
        return floor(l / PI * 6).toInt()
    }

    private fun getLunarMonth11(yy: Int, timeZone: Double): Int {
        val off = jdFromDate(31, 12, yy) - 2415021
        val k = floor(off / 29.530588853).toInt()
        var nm = getNewMoonDay(k, timeZone)
        val sunLong = getSunLongitude(nm, timeZone)
        if (sunLong >= 9) {
            nm = getNewMoonDay(k - 1, timeZone)
        }
        return nm
    }

    private fun getLeapMonthOffset(a11: Int, timeZone: Double): Int {
        val k = floor((a11 - 2415021.076998695) / 29.530588853 + 0.5).toInt()
        var last: Int
        var i = 1
        var arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        do {
            last = arc
            i++
            arc = getSunLongitude(getNewMoonDay(k + i, timeZone), timeZone)
        } while (arc != last && i < 14)
        return i - 1
    }

    private fun convertSolar2Lunar(dd: Int, mm: Int, yy: Int, timeZone: Double): IntArray {
        val dayNumber = jdFromDate(dd, mm, yy)
        val k = floor((dayNumber - 2415021.076998695) / 29.530588853).toInt()
        var monthStart = getNewMoonDay(k + 1, timeZone)
        if (monthStart > dayNumber) {
            monthStart = getNewMoonDay(k, timeZone)
        }
        var a11 = getLunarMonth11(yy, timeZone)
        var b11 = a11
        var lunarYear: Int
        if (a11 >= monthStart) {
            lunarYear = yy
            a11 = getLunarMonth11(yy - 1, timeZone)
        } else {
            lunarYear = yy + 1
            b11 = getLunarMonth11(yy + 1, timeZone)
        }
        val lunarDay = dayNumber - monthStart + 1
        val diff = floor((monthStart - a11) / 29.0).toInt()
        var lunarLeap = 0
        var lunarMonth = diff + 11
        if (b11 - a11 > 365) {
            val leapMonthDiff = getLeapMonthOffset(a11, timeZone)
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10
                if (diff == leapMonthDiff) {
                    lunarLeap = 1
                }
            }
        }
        if (lunarMonth > 12) {
            lunarMonth -= 12
        }
        if (lunarMonth >= 11 && diff < 4) {
            lunarYear -= 1
        }
        return intArrayOf(lunarDay, lunarMonth, lunarYear, lunarLeap)
    }
}
