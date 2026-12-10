package com.custom.liquidwidget

import android.content.Context
import android.graphics.Bitmap

/**
 * Quyết định cảnh + hiệu ứng nào hiện trên "sân khấu" đứng trên dải lịch kính lỏng.
 *  - TET      : cảnh theo ngày âm lịch (dọn nhà -> giao thừa đủ cả nhà -> mùng 5 buồn hiu) + pháo hoa
 *  - NATIONAL : lá cờ đỏ sao vàng tung bay + pháo hoa Tết (30/4, 1/5, 2/9, 24/11...)
 *  - NEW_YEAR : chữ Happy New Year + pháo hoa Tết (1/1 dương lịch)
 */
object SceneEffects {

    data class State(
        val sceneBitmap: Bitmap? = null,
        val tetDecor: Boolean = false,      // đèn lồng + lì xì đung đưa (toàn widget)
        val fireworks: Boolean = false,
        val lights: Boolean = false,        // dây đèn chớp tắt quanh dải lịch
        val hangings: Boolean = false,      // vật trang trí đung đưa cuối dải lịch
        val petals: Boolean = false,        // hoa mai rơi
        val fire: Boolean = false,          // lửa + hơi nước nồi bánh chưng
        val clean: Boolean = false,         // chổi quét nhà + bụi
        val sad: Boolean = false,           // mây xám + mưa phùn
        val flag: Boolean = false,          // cờ Việt Nam tung bay
        val sparkle: Boolean = false,       // lấp lánh năm mới
        val corners: Boolean = false        // cành mai / đào ở 4 góc
    )

    /** Mọi lớp hiệu ứng chuyển động (trừ dấu hai chấm đồng hồ) - tắt hết khi tiết kiệm pin. */
    val ANIMATED_IDS = intArrayOf(
        R.id.pb_weather_moon,
        R.id.pb_weather_sun,
        R.id.pb_weather_thunder,
        R.id.pb_clouds_light_ltr,
        R.id.pb_clouds_light_rtl,
        R.id.pb_clouds_storm_ltr,
        R.id.pb_clouds_storm_rtl,
        R.id.pb_clouds_tet_ltr,
        R.id.pb_clouds_tet_rtl,
        R.id.pb_weather_mid_autumn,
        R.id.pb_weather_tet,
        R.id.pb_weather_xmas,
        R.id.pb_weather_firework,
        R.id.pb_scene_petals,
        R.id.pb_scene_fire,
        R.id.pb_scene_clean,
        R.id.pb_scene_sad,
        R.id.pb_scene_flag,
        R.id.pb_scene_sparkle,
        R.id.pb_tet_corner_tl,
        R.id.pb_tet_corner_tr,
        R.id.pb_tet_corner_bl,
        R.id.pb_tet_corner_br,
        R.id.pb_glass_shimmer,
        R.id.pb_weather_rain,
        R.id.pb_clock_rain_umbrella,
        R.id.pb_clock_sleep_zzz,
        R.id.pb_clock_rain_umbrella_c,
        R.id.pb_clock_sleep_zzz_c,
        R.id.pb_clock_rain_umbrella_r,
        R.id.pb_clock_sleep_zzz_r,
        R.id.pb_week_rain_splash,
        R.id.pb_tet_lights,
        R.id.pb_tet_hangings
    )

    /**
     * @param animate false = chế độ tiết kiệm pin: giữ lại hình tĩnh, tắt mọi hiệu ứng chuyển động
     */
    fun resolve(context: Context, enabled: Boolean, animate: Boolean, effect: String, dd: Int, mm: Int, yy: Int): State {
        if (!enabled) return State()
        val full = resolveFull(context, effect, dd, mm, yy)
        return if (animate) full else State(sceneBitmap = full.sceneBitmap)
    }

    /** Vùng đặt cảnh (px): tự tránh đồng hồ, có thể thu nhỏ / dịch trái phải. Trả về [trái, trên, phải, dưới]. */
    fun stagePaddingPx(
        context: Context, widgetWdp: Int, widgetHdp: Int, clockSizeSp: Float, layoutMode: Int,
        avoid: Boolean, sizePct: Int, shiftDp: Int
    ): IntArray {
        val d = context.resources.displayMetrics.density
        val regionH = (widgetHdp - 116).coerceAtLeast(40).toFloat()
        val regionW = (widgetWdp - 10).coerceAtLeast(120).toFloat()
        var padL = 0f
        var padR = 0f
        var padT = 0f
        if (avoid) {
            val clockW = clockSizeSp * 2.6f + 14f
            when (layoutMode) {
                1 -> padT = (clockSizeSp * 1.15f + 8f).coerceAtMost(regionH * 0.5f)
                2 -> padR = clockW + 6f
                else -> padL = clockW + 6f
            }
        }
        if (shiftDp >= 0) padL += shiftDp else padR += -shiftDp
        val maxSide = regionW * 0.6f
        padL = padL.coerceAtMost(maxSide)
        padR = padR.coerceAtMost(maxSide)
        if (regionW - padL - padR < 90f) {                 // luôn chừa tối thiểu 90dp cho cảnh
            val over = 90f - (regionW - padL - padR)
            val total = padL + padR
            if (total > 0f) { padL -= over * padL / total; padR -= over * padR / total }
        }
        padT += (1f - sizePct.coerceIn(50, 100) / 100f) * regionH
        return intArrayOf((padL * d).toInt(), (padT * d).toInt(), (padR * d).toInt(), 0)
    }

    private fun resolveFull(context: Context, effect: String, dd: Int, mm: Int, yy: Int): State {
        return when (effect) {
            "TET" -> {
                val scene = LunarCalendar.getTetScene(dd, mm, yy)
                val key = when (scene) {
                    LunarCalendar.SCENE_EMPTY -> "empty"
                    LunarCalendar.SCENE_CLEAN -> "clean"
                    LunarCalendar.SCENE_SAD -> "sad"
                    else -> "full"
                }
                val full = scene == LunarCalendar.SCENE_FULL
                val sad = scene == LunarCalendar.SCENE_SAD
                State(
                    sceneBitmap = TetReunionRenderer.loadScene(context, "tet_scene_$key"),
                    tetDecor = true,
                    fireworks = full,
                    lights = !sad,
                    hangings = !sad,
                    petals = full,
                    fire = full,
                    clean = scene == LunarCalendar.SCENE_CLEAN,
                    sad = sad,
                    corners = !sad
                )
            }
            "NATIONAL" -> State(fireworks = true, flag = true)
            "NEW_YEAR" -> State(
                sceneBitmap = TetReunionRenderer.loadScene(context, "scene_new_year"),
                fireworks = true, lights = true, sparkle = true
            )
            else -> State()
        }
    }
}
