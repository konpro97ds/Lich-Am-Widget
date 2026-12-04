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

    private val silkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val glitterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val silkColors = intArrayOf(
        Color.parseColor("#FFFDE047"),
        Color.parseColor("#FFD54F"),
        Color.parseColor("#FF8A80"),
        Color.parseColor("#FF80AB"),
        Color.parseColor("#80D8FF"),
        Color.parseColor("#FFFFFF")
    )

    /**
     * Vẽ pháo hoa bung lụa có độ phủ rủ xuống + kim tuyến nhấp nháy
     * tại vị trí ngẫu nhiên trên vùng trời phía sau widget.
     */
    fun drawSilkFireworkBitmap(
        width: Int = 540,
        height: Int = 220,
        shotIndex: Int = 0,
        subStep: Int = 1,
        seed: Long = 2026L,
        baseBitmap: Bitmap? = null
    ): Bitmap {
        val w = width.coerceAtLeast(120)
        val h = height.coerceAtLeast(80)

        val out: Bitmap = if (baseBitmap != null && !baseBitmap.isRecycled) {
            baseBitmap.copy(Bitmap.Config.ARGB_8888, true)
        } else {
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        }

        val canvas = Canvas(out)
        val wf = out.width.toFloat()
        val hf = out.height.toFloat()
        val sc = (min(wf, hf) / 220f).coerceIn(0.65f, 1.6f)

        val rng = Random(seed + shotIndex * 104729L)
        // Phủ ngẫu nhiên trải rộng phía sau các cột trên vùng trời phía trên
        val cx = wf * (0.12f + rng.nextFloat() * 0.76f)
        val cy = hf * (0.14f + rng.nextFloat() * 0.24f)
        val launchBottomY = (cy + (34f + rng.nextFloat() * 18f) * sc).coerceAtMost(hf * 0.65f)

        val mainColor = silkColors[rng.nextInt(silkColors.size)]
        val subColor = silkColors[rng.nextInt(silkColors.size)]

        when (subStep.coerceIn(0, 2)) {
            0 -> {
                // Tia phóng lên có vệt sáng dẫn đường
                val curY = launchBottomY - (launchBottomY - cy) * 0.72f
                silkPaint.color = mainColor
                silkPaint.alpha = 235
                silkPaint.strokeWidth = (2.2f * sc).coerceAtLeast(1.4f)
                canvas.drawLine(cx, launchBottomY, cx, curY, silkPaint)

                glitterPaint.color = subColor
                glitterPaint.alpha = 115
                canvas.drawCircle(cx, curY, 6.5f * sc, glitterPaint)

                glitterPaint.color = Color.WHITE
                glitterPaint.alpha = 255
                canvas.drawCircle(cx, curY, 2.8f * sc, glitterPaint)
            }

            1 -> {
                // Bung lụa bắt đầu xòe & rủ nhẹ xuống
                val spreadX = 24f * sc
                val droopY = 14f * sc
                drawSilkBouquet(
                    canvas = canvas,
                    cx = cx,
                    cy = cy,
                    spreadX = spreadX,
                    droopY = droopY,
                    sc = sc,
                    tilt = (shotIndex % 5 - 2) * 0.06f,
                    mainColor = mainColor,
                    subColor = subColor,
                    alphaScale = 1.0f
                )
                drawGlitterField(
                    canvas = canvas,
                    cx = cx,
                    cy = cy + droopY * 0.45f,
                    radiusX = spreadX * 1.15f,
                    radiusY = droopY * 1.35f,
                    sc = sc,
                    rng = rng,
                    colorA = mainColor,
                    colorB = subColor,
                    phase = 0
                )
            }

            else -> {
                // Bung lụa mở rộng + rủ xuống mềm mại + kim tuyến nhấp nháy pha 2
                val spreadX = 32f * sc
                val droopY = 22f * sc
                drawSilkBouquet(
                    canvas = canvas,
                    cx = cx,
                    cy = cy,
                    spreadX = spreadX,
                    droopY = droopY,
                    sc = sc,
                    tilt = (shotIndex % 5 - 2) * 0.06f,
                    mainColor = subColor,
                    subColor = mainColor,
                    alphaScale = 0.78f
                )
                drawGlitterField(
                    canvas = canvas,
                    cx = cx,
                    cy = cy + droopY * 0.55f,
                    radiusX = spreadX * 1.25f,
                    radiusY = droopY * 1.5f,
                    sc = sc,
                    rng = rng,
                    colorA = subColor,
                    colorB = mainColor,
                    phase = 1
                )
            }
        }

        return out
    }

    private fun drawSilkBouquet(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        spreadX: Float,
        droopY: Float,
        sc: Float,
        tilt: Float,
        mainColor: Int,
        subColor: Int,
        alphaScale: Float
    ) {
        val strands = 14
        for (i in 0 until strands) {
            val t = (i.toFloat() / (strands - 1)) * 2f - 1f // -1.0 .. +1.0
            val angle = t * (PI * 0.48).toFloat() + tilt
            val endX = cx + sin(angle) * spreadX
            // Đỉnh tia tỏa lên trên, phần ngang và dưới rủ xuống tạo dáng lụa
            val rawY = -cos(angle) * (spreadX * 0.78f)
            val endY = cy + rawY + droopY * (0.4f + 0.6f * (1f - kotlin.math.abs(t) * 0.35f))

            val ctrlX = (cx + endX) * 0.5f + sin(angle) * (spreadX * 0.15f)
            val ctrlY = (cy + endY) * 0.5f + droopY * 0.35f

            val path = Path().apply {
                moveTo(cx, cy)
                quadTo(ctrlX, ctrlY, endX, endY)
            }

            silkPaint.color = when (i % 3) {
                0 -> mainColor
                1 -> subColor
                else -> Color.WHITE
            }
            silkPaint.alpha = ((if (i % 2 == 0) 230 else 185) * alphaScale).toInt().coerceIn(40, 255)
            silkPaint.strokeWidth = ((if (i % 2 == 0) 1.9f else 1.35f) * sc).coerceAtLeast(1.0f)
            canvas.drawPath(path, silkPaint)
        }

        // Hạt sáng đầu lụa + tâm bung
        glitterPaint.color = Color.WHITE
        glitterPaint.alpha = (240 * alphaScale).toInt().coerceIn(50, 255)
        canvas.drawCircle(cx, cy, 2.6f * sc, glitterPaint)
    }

    private fun drawGlitterField(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radiusX: Float,
        radiusY: Float,
        sc: Float,
        rng: Random,
        colorA: Int,
        colorB: Int,
        phase: Int
    ) {
        val count = 22
        for (i in 0 until count) {
            val a = rng.nextDouble() * 2.0 * PI
            val rFactor = 0.25f + rng.nextFloat() * 0.85f
            val px = cx + cos(a).toFloat() * radiusX * rFactor
            val py = cy + sin(a).toFloat() * radiusY * rFactor

            val twinkle = ((i + phase) % 2 == 0)
            glitterPaint.color = when (i % 3) {
                0 -> Color.WHITE
                1 -> colorA
                else -> colorB
            }
            glitterPaint.alpha = if (twinkle) 255 else 135
            val dotR = (if (twinkle) 1.9f else 1.25f) * sc

            if (i % 5 == 0) {
                canvas.drawPath(buildDiamondSparkle(px, py, dotR * 1.5f), glitterPaint)
            } else {
                canvas.drawCircle(px, py, dotR, glitterPaint)
            }
        }
    }

    private fun buildDiamondSparkle(cx: Float, cy: Float, r: Float): Path {
        val w = r * 0.45f
        return Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + w, cy)
            lineTo(cx, cy + r)
            lineTo(cx - w, cy)
            close()
        }
    }
}
