package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object TetReunionRenderer {

    fun renderBackground(context: Context, aspectRatio: Float = 2.15f): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val cached = WidgetArtRenderer.load3DArtBitmap(context, "art_tet_bg")
        if (cached != null) return fitBitmap(cached, w, h)

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val sc = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f).let { (0.94f + it * 0.14f).coerceIn(0.94f, 1.08f) }

        // 1. Nền bầu trời xuân ấm áp
        canvas.drawRect(
            0f, 0f, w.toFloat(), h.toFloat(),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(Color.argb(125, 127, 29, 29), Color.argb(160, 153, 27, 27), Color.argb(195, 69, 26, 3)),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                )
            }
        )

        val cx = w * 0.51f
        val groundY = h * 0.535f
        val roofY = groundY - 128f * sc

        // 2. Vẽ mây (cả mây lớn và mây nhỏ bên phải) ở xa — nằm SAU cột nhà
        drawSoftCloudsBehindPillars(canvas, cx, roofY, sc)

        // 3. Vẽ mái hiên, xà ngang, 3 cột trụ & câu đối ĐÈ LÊN mây
        val cols = floatArrayOf(cx - 168f * sc, cx, cx + 168f * sc)
        canvas.drawRect(cx - 195f * sc, roofY - 14f * sc, cx + 195f * sc, roofY, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 92, 35, 14) })
        canvas.drawRect(cx - 185f * sc, roofY, cx + 185f * sc, roofY + 9f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(230, 120, 53, 15) })
        for (px in cols) {
            canvas.drawRect(px - 6.5f * sc, roofY + 9f * sc, px + 6.5f * sc, groundY, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 69, 26, 3) })
        }
        for (cqx in floatArrayOf((cols[0] + cols[1]) * 0.5f, (cols[1] + cols[2]) * 0.5f)) {
            val sr = RectF(cqx - 7f * sc, roofY + 18f * sc, cqx + 7f * sc, roofY + 84f * sc)
            canvas.drawRoundRect(sr, 2f * sc, 2f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(230, 220, 38, 38) })
            canvas.drawRoundRect(sr, 2f * sc, 2f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(253, 224, 71); style = Paint.Style.STROKE; strokeWidth = 1.2f * sc })
        }

        // 4. Hào quang bếp lửa, sân gạch & tiền cảnh
        canvas.drawCircle(
            cx, groundY - 18f * sc, 150f * sc,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, groundY - 18f * sc, 150f * sc,
                    intArrayOf(Color.argb(150, 253, 186, 116), Color.argb(75, 234, 88, 12), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawOval(RectF(cx - 215f * sc, groundY - 4f * sc, cx + 215f * sc, groundY + 10f * sc), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 146, 64, 14) })
        drawTopDecor(canvas, w.toFloat(), sc)
        drawMaiAndTable(canvas, cx, groundY, sc)
        drawFamilyAndPot(canvas, cx, groundY, sc)

        return out
    }

    fun renderForeground(context: Context, aspectRatio: Float = 2.15f): Bitmap? {
        return WidgetArtRenderer.load3DArtBitmap(context, "art_tet_fg")?.let {
            val h = 400
            val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
            fitBitmap(it, w, h)
        }
    }

    private fun drawSoftCloudsBehindPillars(canvas: Canvas, cx: Float, roofY: Float, sc: Float) {
        val stormBase = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 51, 65, 85)
            maskFilter = BlurMaskFilter(11f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        val stormTop = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(145, 148, 163, 184)
            maskFilter = BlurMaskFilter(9f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        // Cụm mây trái & giữa ở xa
        for (pair in arrayOf(floatArrayOf(cx - 188f, 8f, 22f), floatArrayOf(cx - 165f, 4f, 27f), floatArrayOf(cx + 8f, 5f, 28f))) {
            canvas.drawCircle(pair[0] * sc, (roofY + pair[1]) * sc, pair[2] * sc, stormBase)
            canvas.drawCircle(pair[0] * sc, (roofY + pair[1] - 5f) * sc, pair[2] * 0.78f * sc, stormTop)
        }
        // Đám mây nhỏ bên phải giữ lại ở xa sau cột
        val smallBase = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 100, 116, 139)
            maskFilter = BlurMaskFilter(8f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        val smallTop = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(165, 226, 232, 240)
            maskFilter = BlurMaskFilter(7f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle((cx + 150f) * sc, (roofY + 10f) * sc, 15f * sc, smallBase)
        canvas.drawCircle((cx + 168f) * sc, (roofY + 8f) * sc, 18f * sc, smallBase)
        canvas.drawCircle((cx + 166f) * sc, (roofY + 4f) * sc, 14f * sc, smallTop)
    }

    private fun fitBitmap(src: Bitmap, w: Int, h: Int): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val scale = minOf(w.toFloat() / src.width.toFloat(), h.toFloat() / src.height.toFloat())
        val m = Matrix().apply {
            postScale(scale, scale)
            postTranslate((w - src.width * scale) * 0.5f, (h - src.height * scale) * 0.5f)
        }
        Canvas(out).drawBitmap(src, m, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return out
    }

    private fun drawTopDecor(canvas: Canvas, w: Float, sc: Float) {
        val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(92, 43, 18); style = Paint.Style.STROKE; strokeWidth = 3f * sc; strokeCap = Paint.Cap.ROUND }
        canvas.drawPath(Path().apply { moveTo(0f, 26f * sc); quadTo(48f * sc, 22f * sc, 96f * sc, 42f * sc) }, bp)
        canvas.drawPath(Path().apply { moveTo(w, 24f * sc); quadTo(w - 52f * sc, 20f * sc, w - 104f * sc, 40f * sc) }, bp)
        for (p in arrayOf(floatArrayOf(34f, 24f, 6f), floatArrayOf(64f, 29f, 7f), floatArrayOf(92f, 41f, 5.5f))) {
            drawFlower(canvas, p[0] * sc, p[1] * sc, p[2] * sc, Color.rgb(251, 113, 133))
        }
        for (p in arrayOf(floatArrayOf(w - 32f, 23f, 6.5f), floatArrayOf(w - 66f, 28f, 7.2f), floatArrayOf(w - 98f, 39f, 6f))) {
            drawFlower(canvas, p[0] * sc, p[1] * sc, p[2] * sc, Color.rgb(253, 224, 71))
        }
        for (lx in floatArrayOf(118f * sc, w - 124f * sc)) {
            val cy = 22f * sc
            canvas.drawLine(lx, 6f * sc, lx, cy - 11f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 204, 21); strokeWidth = 2f })
            canvas.drawOval(RectF(lx - 11f * sc, cy - 11f * sc, lx + 11f * sc, cy + 11f * sc), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) })
        }
    }

    private fun drawMaiAndTable(canvas: Canvas, cx: Float, groundY: Float, sc: Float) {
        val mx = cx - 128f * sc
        canvas.drawPath(Path().apply { moveTo(mx - 18f * sc, groundY - 26f * sc); lineTo(mx + 18f * sc, groundY - 26f * sc); lineTo(mx + 13f * sc, groundY); lineTo(mx - 13f * sc, groundY); close() }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) })
        canvas.drawRoundRect(RectF(mx - 20f * sc, groundY - 29f * sc, mx + 20f * sc, groundY - 25f * sc), 3f * sc, 3f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 204, 21) })
        val trunk = Path().apply { moveTo(mx, groundY - 26f * sc); cubicTo(mx - 10f * sc, groundY - 48f * sc, mx + 12f * sc, groundY - 70f * sc, mx - 3f * sc, groundY - 100f * sc) }
        canvas.drawPath(trunk, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(92, 45, 22); style = Paint.Style.STROKE; strokeWidth = 4.5f * sc; strokeCap = Paint.Cap.ROUND })
        for (fl in arrayOf(floatArrayOf(-38f, -81f, 6.5f), floatArrayOf(-24f, -68f, 5.8f), floatArrayOf(-26f, -110f, 6.2f), floatArrayOf(-10f, -96f, 7f), floatArrayOf(0f, -114f, 6.2f), floatArrayOf(17f, -90f, 6.8f), floatArrayOf(39f, -93f, 6.2f), floatArrayOf(30f, -76f, 5.8f))) {
            drawFlower(canvas, mx + fl[0] * sc, groundY + fl[1] * sc, fl[2] * sc, Color.rgb(253, 224, 71))
        }

        val tx = cx + 130f * sc
        val wp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(120, 53, 15) }
        canvas.drawRect(RectF(tx - 21f * sc, groundY - 35f * sc, tx - 17f * sc, groundY), wp)
        canvas.drawRect(RectF(tx + 17f * sc, groundY - 35f * sc, tx + 21f * sc, groundY), wp)
        canvas.drawRoundRect(RectF(tx - 26f * sc, groundY - 40f * sc, tx + 26f * sc, groundY - 34f * sc), 3.5f * sc, 3.5f * sc, wp)
        canvas.drawRect(RectF(tx + 33f * sc, groundY - 50f * sc, tx + 37f * sc, groundY), wp)
        canvas.drawRoundRect(RectF(tx + 24f * sc, groundY - 26f * sc, tx + 46f * sc, groundY - 22f * sc), 2f * sc, 2f * sc, wp)
        canvas.drawOval(RectF(tx + 3f * sc, groundY - 48f * sc, tx + 14f * sc, groundY - 40f * sc), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(209, 250, 229) })
    }

    private fun drawFamilyAndPot(canvas: Canvas, cx: Float, groundY: Float, sc: Float) {
        val members = arrayOf(
            floatArrayOf(-74f, 38f, 9.5f, Color.rgb(29, 78, 216).toFloat(), Color.rgb(241, 245, 249).toFloat(), 1f),
            floatArrayOf(-43f, 34f, 8.5f, Color.rgb(217, 119, 6).toFloat(), Color.rgb(241, 245, 249).toFloat(), 1f),
            floatArrayOf(39f, 23f, 7.0f, Color.rgb(239, 68, 68).toFloat(), Color.rgb(30, 27, 24).toFloat(), -1f),
            floatArrayOf(62f, 36f, 8.5f, Color.rgb(220, 38, 38).toFloat(), Color.rgb(30, 27, 24).toFloat(), -1f),
            floatArrayOf(87f, 39f, 9.5f, Color.rgb(202, 138, 4).toFloat(), Color.rgb(30, 27, 24).toFloat(), -1f)
        )
        for (m in members) {
            val px = cx + m[0] * sc
            val bh = m[1] * sc
            val hr = m[2] * sc
            canvas.drawRoundRect(RectF(px - hr * 1.3f, groundY - bh, px + hr * 1.3f, groundY), 6f * sc, 6f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = m[3].toInt() })
            val hy = groundY - bh - hr * 0.85f
            canvas.drawCircle(px, hy, hr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 215, 170) })
            canvas.drawArc(RectF(px - hr, hy - hr, px + hr, hy + hr * 0.6f), 180f, 180f, true, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = m[4].toInt() })
            val ex = px + m[5] * hr * 0.42f
            canvas.drawCircle(ex, hy - 1f * sc, 1.1f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(30, 27, 24) })
            canvas.drawArc(RectF(ex - 3f * sc, hy + 0.5f * sc, ex + 3f * sc, hy + 4.5f * sc), 15f, 150f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(180, 45, 24); style = Paint.Style.STROKE; strokeWidth = 1.3f * sc; strokeCap = Paint.Cap.ROUND })
        }

        canvas.drawRoundRect(RectF(cx - 31f * sc, groundY - 13f * sc, cx - 17f * sc, groundY), 2f * sc, 2f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 197, 94) })
        canvas.drawPath(Path().apply { moveTo(cx - 14f * sc, groundY - 3f * sc); quadTo(cx, groundY - 22f * sc, cx + 14f * sc, groundY - 3f * sc); close() }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(249, 115, 22) })
        canvas.drawRoundRect(RectF(cx - 17f * sc, groundY - 35f * sc, cx + 17f * sc, groundY - 12f * sc), 4.5f * sc, 4.5f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(234, 179, 8) })
        canvas.drawRoundRect(RectF(cx - 18.5f * sc, groundY - 37.5f * sc, cx + 18.5f * sc, groundY - 34f * sc), 2.5f * sc, 2.5f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 249, 195) })
    }

    private fun drawFlower(canvas: Canvas, bx: Float, by: Float, r: Float, color: Int) {
        val pp = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        for (i in 0 until 5) {
            val ang = (i * 72.0 - 90.0) * PI / 180.0
            canvas.drawCircle(bx + (cos(ang) * r * 0.56f).toFloat(), by + (sin(ang) * r * 0.56f).toFloat(), r * 0.45f, pp)
        }
        canvas.drawCircle(bx, by, r * 0.25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.rgb(220, 38, 38) })
    }
}
