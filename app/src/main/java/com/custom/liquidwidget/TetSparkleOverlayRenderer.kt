package com.custom.liquidwidget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object TetSparkleOverlayRenderer {

    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val palette = intArrayOf(
        Color.parseColor("#FFFDE047"),
        Color.parseColor("#FFD54F"),
        Color.parseColor("#FF80AB"),
        Color.parseColor("#80D8FF"),
        Color.parseColor("#69F0AE"),
        Color.parseColor("#FFFFFF")
    )

    /**
     * Vẽ pháo hoa (tia bắn lên + bung tia + kim tuyến nhấp nháy) lên bản sao của [baseBitmap]
     * tại vị trí ngẫu nhiên trên vùng trời phía trên.
     * [shotIndex] xác định lượt bắn (0..19) và [subStep] (0..2) xác định pha trong lượt đó.
     */
    fun drawRandomFireworkOnBitmap(
        baseBitmap: Bitmap?,
        shotIndex: Int,
        subStep: Int,
        seed: Long = 2026L
    ): Bitmap? {
        if (baseBitmap == null || baseBitmap.isRecycled) return baseBitmap

        val out = baseBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()

        // Kích thước gọn gàng, nổi bật trên nền Tết
        val sc = (min(w, h) / 220f).coerceIn(0.6f, 1.5f)

        // Vị trí ngẫu nhiên có kiểm soát theo từng lượt bắn trên dải trời phía trên
        val rng = Random(seed + shotIndex * 9973L)
        val cx = w * (0.14f + rng.nextFloat() * 0.72f)
        val cy = h * (0.12f + rng.nextFloat() * 0.20f)
        val launchStartY = (cy + (26f + rng.nextFloat() * 14f) * sc).coerceAtMost(h * 0.52f)

        val primaryColor = palette[rng.nextInt(palette.size)]
        val secondaryColor = palette[rng.nextInt(palette.size)]

        when (subStep.coerceIn(0, 2)) {
            0 -> {
                // Pha 0: Tia sáng bắn từ dưới lên điểm nổ
                val curY = launchStartY - (launchStartY - cy) * 0.65f
                rayPaint.color = primaryColor
                rayPaint.alpha = 245
                rayPaint.strokeWidth = (2.4f * sc).coerceAtLeast(1.5f)
                canvas.drawLine(cx, launchStartY, cx, curY, rayPaint)

                // Đầu đạn sáng trắng + quầng sáng nhẹ
                fillPaint.color = secondaryColor
                fillPaint.alpha = 110
                canvas.drawCircle(cx, curY, 6.5f * sc, fillPaint)

                fillPaint.color = Color.WHITE
                fillPaint.alpha = 255
                canvas.drawCircle(cx, curY, 2.8f * sc, fillPaint)
            }

            1 -> {
                // Pha 1: Bung tia sáng chính + kim tuyến nhấp nháy dày đặc
                val radius = 16f * sc
                val rays = 12
                rayPaint.strokeWidth = (2.1f * sc).coerceAtLeast(1.3f)

                for (i in 0 until rays) {
                    val angle = 2.0 * PI * i / rays + shotIndex * 0.25
                    val len = if (i % 2 == 0) radius else radius * 0.72f
                    val x2 = cx + cos(angle).toFloat() * len
                    val y2 = cy + sin(angle).toFloat() * len

                    rayPaint.color = if (i % 2 == 0) primaryColor else secondaryColor
                    rayPaint.alpha = 240
                    canvas.drawLine(cx, cy, x2, y2, rayPaint)
                }

                // Tâm sáng
                fillPaint.color = Color.WHITE
                fillPaint.alpha = 245
                canvas.drawCircle(cx, cy, 3.2f * sc, fillPaint)

                // Kim tuyến nhấp nháy quanh vùng bung
                drawGlitterParticles(canvas, cx, cy, radius * 1.25f, sc, rng, primaryColor, secondaryColor, pulse = 0)
            }

            else -> {
                // Pha 2: Tia tỏa rộng hơn + kim tuyến đổi nhịp nhấp nháy
                val radius = 21f * sc
                val rays = 12
                rayPaint.strokeWidth = (1.6f * sc).coerceAtLeast(1.1f)

                for (i in 0 until rays) {
                    val angle = 2.0 * PI * i / rays + shotIndex * 0.25
                    val rStart = radius * 0.35f
                    val rEnd = if (i % 2 == 0) radius else radius * 0.82f
                    val x1 = cx + cos(angle).toFloat() * rStart
                    val y1 = cy + sin(angle).toFloat() * rStart
                    val x2 = cx + cos(angle).toFloat() * rEnd
                    val y2 = cy + sin(angle).toFloat() * rEnd

                    rayPaint.color = if (i % 2 == 0) secondaryColor else Color.WHITE
                    rayPaint.alpha = 185
                    canvas.drawLine(x1, y1, x2, y2, rayPaint)
                }

                // Kim tuyến lấp lánh pha 2 (đổi vị trí & kích thước li ti)
                drawGlitterParticles(canvas, cx, cy, radius * 1.38f, sc, rng, secondaryColor, primaryColor, pulse = 1)
            }
        }

        return out
    }

    private fun drawGlitterParticles(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        spread: Float,
        sc: Float,
        rng: Random,
        colorA: Int,
        colorB: Int,
        pulse: Int
    ) {
        val count = 16
        for (i in 0 until count) {
            val angle = rng.nextDouble() * 2.0 * PI
            val dist = spread * (0.35f + rng.nextFloat() * 0.75f)
            val px = cx + cos(angle).toFloat() * dist
            val py = cy + sin(angle).toFloat() * dist

            val isBright = ((i + pulse) % 2 == 0)
            val r = (if (isBright) 2.2f else 1.4f) * sc
            val alpha = if (isBright) 255 else 145

            fillPaint.color = when (i % 3) {
                0 -> Color.WHITE
                1 -> colorA
                else -> colorB
            }
            fillPaint.alpha = alpha

            if (i % 4 == 0) {
                canvas.drawPath(buildSparkleStar(px, py, r * 1.4f), fillPaint)
            } else {
                canvas.drawCircle(px, py, r, fillPaint)
            }
        }
    }

    private fun buildSparkleStar(cx: Float, cy: Float, r: Float): Path {
        val inner = r * 0.28f
        return Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + inner, cy - inner)
            lineTo(cx + r, cy)
            lineTo(cx + inner, cy + inner)
            lineTo(cx, cy + r)
            lineTo(cx - inner, cy + inner)
            lineTo(cx - r, cy)
            lineTo(cx - inner, cy - inner)
            close()
        }
    }
}
