package com.custom.liquidwidget

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

object TetScheduleWindow {

    /**
     * Danh sách ngày Mùng 1 Tết Nguyên Đán (Dương lịch).
     * Bạn có thể bổ sung thêm các năm tiếp theo bất cứ lúc nào.
     */
    private val tetNewYearDates: List<LocalDate> = listOf(
        LocalDate.of(2025, 1, 29), // Ất Tỵ
        LocalDate.of(2026, 2, 17), // Bính Ngọ
        LocalDate.of(2027, 2, 6),  // Đinh Mùi
        LocalDate.of(2028, 1, 26), // Mậu Thân
        LocalDate.of(2029, 2, 13), // Kỷ Dậu
        LocalDate.of(2030, 2, 3)   // Canh Tuất
    )

    /**
     * Trả về true nếu thời điểm hiện tại nằm trong khoảng:
     * [18:00 ngày trước Mùng 1 Tết] -> [hết ngày Mùng 5 Tết (tức 23:59:59.999 ngày Mùng 5, hoặc < 00:00 ngày Mùng 6)]
     */
    fun isTetActive(now: LocalDateTime = LocalDateTime.now()): Boolean {
        for (mung1 in tetNewYearDates) {
            val startDt = LocalDateTime.of(mung1.minusDays(1), LocalTime.of(18, 0))
            // Mùng 1 là index 0 -> Mùng 5 là mung1.plusDays(4) -> hết Mùng 5 là đầu ngày mung1.plusDays(5)
            val endExclusiveDt = LocalDateTime.of(mung1.plusDays(5), LocalTime.MIDNIGHT)

            if (!now.isBefore(startDt) && now.isBefore(endExclusiveDt)) {
                return true
            }
        }
        return false
    }

    /**
     * Dùng khi bạn muốn cho phép người dùng ép bật/tắt thủ công nếu cần,
     * mặc định autoMode = true sẽ theo lịch tự động.
     */
    fun shouldShowTetTheme(
        autoBySchedule: Boolean = true,
        manualOverride: Boolean? = null,
        now: LocalDateTime = LocalDateTime.now()
    ): Boolean {
        if (manualOverride != null) return manualOverride
        return if (autoBySchedule) isTetActive(now) else false
    }
}
