package com.custom.liquidwidget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color

/**
 * Giao diện SÁNG / TỐI của widget.
 *  - AUTO  : theo chế độ tối của hệ thống
 *  - LIGHT : kính sáng, chữ tối
 *  - DARK  : kính tối, chữ sáng
 * Các cảnh đêm / lễ hội (trăng, giông, Tết, Quốc khánh, Năm mới, Giáng sinh, Trung thu) có nền tranh tối
 * nên luôn dùng kính tối để chữ và hình đọc rõ.
 */
object WidgetTheme {

    data class Resolved(
        val isLight: Boolean,
        val bgHex: String,
        val bgAlpha: Int,
        val mainColor: Int,
        val accentColor: Int,
        val redDayColor: Int
    )

    private val ALWAYS_DARK = setOf("MOON", "MOON_CLOUD", "THUNDER", "TET", "NATIONAL", "NEW_YEAR", "XMAS", "MID_AUTUMN")

    fun systemIsNight(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    fun resolve(
        context: Context,
        mode: String,
        activeEffect: String,
        bgHex: String,
        bgAlpha: Int,
        textHex: String,
        accentHex: String
    ): Resolved {
        val wantLight = when (mode) {
            "LIGHT" -> true
            "DARK" -> false
            else -> !systemIsNight(context)
        }
        val light = wantLight && activeEffect !in ALWAYS_DARK
        val accent = Color.parseColor(accentHex)
        if (!light) {
            return Resolved(false, bgHex, bgAlpha, Color.parseColor(textHex), accent, Color.parseColor("#FF8A80"))
        }
        val base = Color.parseColor(bgHex)
        val frosted = mix(base, Color.WHITE, 0.86f)
        val hex = String.format("#%06X", 0xFFFFFF and frosted)
        val main = if (textHex.equals("#FFFFFF", true)) Color.parseColor("#0F172A") else Color.parseColor(textHex)
        val acc = if (accentHex.equals("#FFFFFF", true)) Color.parseColor("#1D4ED8") else mix(accent, Color.BLACK, 0.50f)
        return Resolved(true, hex, (bgAlpha + 22).coerceAtMost(100), main, acc, Color.parseColor("#C62828"))
    }

    /** Màu chữ đồng hồ theo lựa chọn; nền sáng thì tự đậm màu lại cho dễ đọc. */
    fun clockColor(mode: String, style: Resolved): Int {
        val raw = when (mode) {
            "ACCENT" -> return style.accentColor
            "GOLD" -> Color.parseColor("#FFD54F")
            "ICE" -> Color.parseColor("#7DD3FC")
            "ROSE" -> Color.parseColor("#FDA4AF")
            "MINT" -> Color.parseColor("#6EE7B7")
            else -> return style.mainColor
        }
        return if (style.isLight) mix(raw, Color.BLACK, 0.45f) else raw
    }

    private fun mix(a: Int, b: Int, t: Float): Int {
        val r = (Color.red(a) * (1 - t) + Color.red(b) * t).toInt()
        val g = (Color.green(a) * (1 - t) + Color.green(b) * t).toInt()
        val bl = (Color.blue(a) * (1 - t) + Color.blue(b) * t).toInt()
        return Color.rgb(r, g, bl)
    }
}
