package com.custom.liquidwidget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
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

    fun drawSilkFireworkBitmap(
        width: Int = 540,
        height: Int = 220,
        shotIndex: Int = 0,
        stepInShot: Int = 3,
        stepsPerShot: Int = 10,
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
        val sc = (min(wf, hf) / 200f).coerceIn(0.75f, 1.75f)

        // Sinh tọa độ, độ cao & màu ngẫu nhiên riêng cho từng phát
        val shotRng = Random(seed xor (shotIndex * -7046029254386353131L))
        val cx = wf * shotRng.nextFloat().coerceIn(0.10f, 0.90f)
        val cy = hf * (0.10f + shotRng.nextFloat() * 0.28f)
        val launchBottomY = (cy + (30f + shotRng.nextFloat() * 26f) * sc).coerceAtMost(hf * 0.68f)
        val tilt = (shotRng.nextFloat() - 0.5f) * 0.28f
        val scaleJitter = 0.82f + shotRng.nextFloat() * 0.36f

        val mainColor = silkColors[shotRng.nextInt(silkColors.size)]
        val subColor = silkColors[shotRng.nextInt(silkColors.size)]

        val safeSteps = stepsPerShot.coerceAtLeast(5)
        val p = stepInShot.coerceIn(0, safeSteps - 1).toFloat() / (safeSteps - 1).toFloat()

        // Pha phóng lên: 15% - 30% đầu của mỗi phát (ngẫu nhiên theo shotRng)
        val launchEnd = 0.15f + shotRng.nextFloat() * 0.15f
        if (p < launchEnd) {
            val lp = p / launchEnd
            val tailY = launchBottomY - (launchBottomY - cy) * (lp * 0.55f)
            val headY = launchBottomY - (launchBottomY - cy) * lp

            silkPaint.color = mainColor
            silkPaint.alpha = 245
            silkPaint.strokeWidth = (2.3f * sc).coerceAtLeast(1.4f)
            canvas.drawLine(cx, tailY, cx, headY, silkPaint)

            glitterPaint.color = subColor
            glitterPaint.alpha = 120
            canvas.drawCircle(cx, headY, 6.8f * sc * scaleJitter, glitterPaint)

            glitterPaint.color = Color.WHITE
            glitterPaint.alpha = 255
            canvas.drawCircle(cx, headY, 2.9f * sc * scaleJitter, glitterPaint)
            return out
        }

        val bp = ((p - launchEnd) / (1f - launchEnd)).coerceIn(0f, 1f)
        val bloom = 1f - (1f - min(bp * 1.35f, 1f)) * (1f - min(bp * 1.35f, 1f))
        val droop = bp * bp

        val spreadX = (13f + 27f * bloom) * sc * scaleJitter
        val droopY = (9f + 30f * (0.4f * bloom + 0.6f * droop)) * sc * scaleJitter
        val fadeAlpha = if (bp > 0.72f) {
            ((1f - (bp - 0.72f) / 0.28f) * 0.78f + 0.22f).coerceIn(0.22f, 1f)
        } else {
            1f
        }

        drawSilkBouquet(
            canvas = canvas,
            cx = cx,
            cy = cy + droopY * 0.18f,
            spreadX = spreadX,
            droopY = droopY,
            sc = sc,
            tilt = tilt,
            mainColor = mainColor,
            subColor = subColor,
            alphaScale = fadeAlpha
        )

        // Kim tuyến nhấp nháy ngẫu nhiên mỗi bước
        val glitterRng = Random(seed + shotIndex * 7919L + stepInShot * 977L)
        drawGlitterField(
            canvas = canvas,
            cx = cx,
            cy = cy + droopY * 0.58f,
            radiusX = spreadX * 1.28f,
            radiusY = droopY * 1.38f,
            sc = sc,
            rng = glitterRng,
            colorA = mainColor,
            colorB = subColor,
            stepInShot = stepInShot,
            alphaScale = fadeAlpha
        )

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
        val strands = 16
        for (i in 0 until strands) {
            val t = (i.toFloat() / (strands - 1)) * 2f - 1f
            val angle = t * (PI * 0.52).toFloat() + tilt
            val endX = cx + sin(angle) * spreadX
            val arcTop = -cos(angle) * (spreadX * 0.65f)
            val endY = cy + arcTop + droopY * (0.55f + 0.45f * (1f - abs(t) * 0.25f))

            val ctrlX = (cx + endX) * 0.5f + sin(angle) * (spreadX * 0.22f)
            val ctrlY = (cy + endY) * 0.5f + droopY * 0.48f

            val path = Path().apply {
                moveTo(cx, cy)
                quadTo(ctrlX, ctrlY, endX, endY)
            }

            silkPaint.color = when (i % 3) {
                0 -> mainColor
                1 -> subColor
                else -> Color.WHITE
            }
            silkPaint.alpha = ((if (i % 2 == 0) 235 else 185) * alphaScale).toInt().coerceIn(35, 255)
            silkPaint.strokeWidth = ((if (i % 2 == 0) 2.0f else 1.4f) * sc).coerceAtLeast(1.1f)
            canvas.drawPath(path, silkPaint)
        }

        glitterPaint.color = Color.WHITE
        glitterPaint.alpha = (245 * alphaScale).toInt().coerceIn(40, 255)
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
        stepInShot: Int,
        alphaScale: Float
    ) {
        val count = 22
        for (i in 0 until count) {
            val a = rng.nextDouble() * 2.0 * PI
            val rFactor = 0.25f + rng.nextFloat() * 0.85f
            val px = cx + cos(a).toFloat() * radiusX * rFactor
            val py = cy + sin(a).toFloat() * radiusY * rFactor

            val twinkleOn = rng.nextBoolean() || ((i + stepInShot) % 2 == 0)
            glitterPaint.color = when (i % 3) {
                0 -> Color.WHITE
                1 -> colorA
                else -> colorB
            }
            glitterPaint.alpha = ((if (twinkleOn) 255 else 110) * alphaScale).toInt().coerceIn(30, 255)
            val dotR = (if (twinkleOn) 2.1f else 1.3f) * sc

            if (i % 4 == 0) {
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
