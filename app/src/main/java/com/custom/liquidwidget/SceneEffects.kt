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
        val sparkle: Boolean = false        // lấp lánh năm mới
    )

    fun resolve(context: Context, enabled: Boolean, effect: String, dd: Int, mm: Int, yy: Int): State {
        if (!enabled) return State()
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
                    sad = sad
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
