package com.custom.liquidwidget

import kotlin.math.cos
import kotlin.math.sin

/**
 * Pha mặt trăng tính theo thiên văn (không dựa vào "ngày âm lịch" nên không bị lệch ±1 ngày).
 * Dùng chuỗi lượng giác rút gọn của Jean Meeus: kinh độ Mặt Trăng và Mặt Trời -> góc cách (elongation).
 * Phần sáng k = (1 - cos(elongation)) / 2. Sai số < 1% là quá đủ để vẽ.
 */
object MoonPhase {

    data class Phase(
        val illumination: Double,   // 0.0 (trăng non) .. 1.0 (trăng tròn)
        val waxing: Boolean,        // true: đang tròn dần (sáng bên phải, bán cầu Bắc)
        val ageDays: Double,        // tuổi trăng (ngày) kể từ trăng non
        val elongationDeg: Double
    ) {
        val name: String
            get() = when {
                elongationDeg < 6 || elongationDeg >= 354 -> "Trăng non"
                elongationDeg < 84 -> "Trăng lưỡi liềm đầu tháng"
                elongationDeg < 96 -> "Trăng bán nguyệt đầu tháng"
                elongationDeg < 174 -> "Trăng khuyết (tròn dần)"
                elongationDeg < 186 -> "Trăng tròn"
                elongationDeg < 264 -> "Trăng khuyết (khuyết dần)"
                elongationDeg < 276 -> "Trăng bán nguyệt cuối tháng"
                else -> "Trăng lưỡi liềm cuối tháng"
            }
    }

    private fun norm(deg: Double): Double {
        var x = deg % 360.0
        if (x < 0) x += 360.0
        return x
    }

    private fun s(deg: Double) = sin(Math.toRadians(deg))

    fun compute(timeMillis: Long = System.currentTimeMillis()): Phase {
        val jd = timeMillis / 86400000.0 + 2440587.5
        val t = (jd - 2451545.0) / 36525.0

        val lp = norm(218.3164477 + 481267.88123421 * t)   // kinh độ trung bình của Mặt Trăng
        val d = norm(297.8501921 + 445267.1114034 * t)     // góc cách trung bình
        val m = norm(357.5291092 + 35999.0502909 * t)      // dị thường trung bình của Mặt Trời
        val mp = norm(134.9633964 + 477198.8675055 * t)    // dị thường trung bình của Mặt Trăng
        val f = norm(93.2720950 + 483202.0175233 * t)      // đối số vĩ độ

        val lonMoon = lp +
            6.289 * s(mp) + 1.274 * s(2 * d - mp) + 0.658 * s(2 * d) + 0.214 * s(2 * mp) -
            0.186 * s(m) - 0.114 * s(2 * f) + 0.059 * s(2 * d - 2 * mp) + 0.057 * s(2 * d - m - mp) +
            0.053 * s(2 * d + mp) + 0.046 * s(2 * d - m) + 0.041 * s(mp - m) - 0.035 * s(d) - 0.031 * s(m + mp)

        val l0 = norm(280.46646 + 36000.76983 * t)
        val lonSun = l0 + 1.914602 * s(m) + 0.019993 * s(2 * m)

        val elong = norm(lonMoon - lonSun)
        val illum = (1.0 - cos(Math.toRadians(elong))) / 2.0
        return Phase(
            illumination = illum.coerceIn(0.0, 1.0),
            waxing = elong < 180.0,
            ageDays = elong / 360.0 * 29.530588853,
            elongationDeg = elong
        )
    }
}
