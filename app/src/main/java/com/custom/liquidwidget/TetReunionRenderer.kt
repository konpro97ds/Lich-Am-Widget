package com.custom.liquidwidget

import android.content.Context
import android.graphics.*

object TetReunionRenderer {

    fun renderBackground(context: Context, aspectRatio: Float = 2.15f): Bitmap? {
        return drawScaledAsset(context, "art_tet_bg", aspectRatio)
    }

    fun renderForeground(context: Context, aspectRatio: Float = 2.15f): Bitmap? {
        return drawScaledAsset(context, "art_tet_fg", aspectRatio)
    }

    private fun drawScaledAsset(context: Context, resName: String, aspectRatio: Float): Bitmap? {
        val src = WidgetArtRenderer.load3DArtBitmap(context, resName) ?: return null
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Căn khớp chính xác tỷ lệ khung hình widget mà không làm méo nhân vật hay chậu mai
        val scale = minOf(w.toFloat() / src.width.toFloat(), h.toFloat() / src.height.toFloat())
        val dx = (w - src.width * scale) * 0.5f
        val dy = (h - src.height * scale) * 0.5f

        val matrix = Matrix().apply {
            postScale(scale, scale)
            postTranslate(dx, dy)
        }
        canvas.drawBitmap(src, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return out
    }
}
