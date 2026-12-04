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

    /**
     * Vẽ 1 phát pháo hoa kéo dài ~3 giây (stepsPerShot bước) tại 1 vị trí ngẫu nhiên
     * trên dải trời phía trên, có tia phóng lên, bung lụa rủ xuống và kim tuyến nhấp nháy.
     *
     * @param shotIndex Chỉ số phát pháo hoa (đổi tọa độ ngẫu nhiên theo từng phát)
     * @param stepInShot Bước hiện tại trong phát (0 .. stepsPerShot - 1)
     * @param stepsPerShot Tổng số bước cho 1 phát (~3 giây)
     */
    fun drawSilkFireworkBitmap(
        width: Int = 540,
        height: Int = 220,
        shotIndex: Int = 0,
        stepInShot: Int = 4,
        stepsPerShot: Int = 15,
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
        val sc = (min(wf, hf) / 220f).coerceIn(0.65f, 1.55f)

        // Giữ nguyên vị trí & màu của phát pháo hoa trong suốt ~3 giây của 1 shot
        val rng = Random(seed + shotIndex * 104729L)
        val cx = wf * (0.14f + rng.nextFloat() * 0.72f)
        val cy = hf * (0.13f + rng.nextFloat() * 0.22f)
        val launchBottomY = (cy + (36f + rng.nextFloat() * 18f) * sc).coerceAtMost(hf * 0.62f)

        val mainColor = silkColors[rng.nextInt(silkColors.size)]
        val subColor = silkColors[rng.nextInt(silkColors.size)]

        val safeSteps = stepsPerShot.coerceAtLeast(6)
        val p = stepInShot.coerceIn(0, safeSteps - 1).toFloat() / (safeSteps - 1).toFloat()

        // Giai đoạn 1 (0.0 .. 0.22): Tia phóng lên từ dưới lên điểm nổ
        val launchEnd = 0.22f
        if (p < launchEnd) {
            val lp = p / launchEnd
            val trailTailY = launchBottomY - (launchBottomY - cy) * (lp * 0.65f).coerceAtMost(0.65f)
            val headY = launchBottomY - (launchBottomY - cy) * lp

            silkPaint.color = mainColor
            silkPaint.alpha = 235
            silkPaint.strokeWidth = (2.1f * sc).coerceAtLeast(1.3f)
            canvas.drawLine(cx, trailTailY, cx, headY, silkPaint)

            glitterPaint.color = subColor
            glitterPaint.alpha = 115
            canvas.drawCircle(cx, headY, 6.0f * sc, glitterPaint)

            glitterPaint.color = Color.WHITE
            glitterPaint.alpha = 255
            canvas.drawCircle(cx, headY, 2.7f * sc, glitterPaint)
            return out
        }

        // Giai đoạn 2 (0.22 .. 1.0): Bung lụa rủ xuống mềm mại + kim tuyến nhấp nháy suốt ~2.3s còn lại
        val bp = ((p - launchEnd) / (1f - launchEnd)).coerceIn(0f, 1f)
        val expandEase = 1f - (1f - min(bp * 1.45f, 1f)) * (1f - min(bp * 1.45f, 1f))
        val fallEase = bp * bp

        val spreadX = (10f + 24f * expandEase) * sc
        val droopY = (6f + 22f * (0.45f * expandEase + 0.55f * fallEase)) * sc
        val fadeAlpha = if (bp > 0.72f) ((1f - (bp - 0.72f) / 0.28f) * 0.85f + 0.15f).coerceIn(0.15f, 1f) else 1f

        drawSilkBouquet(
            canvas = canvas,
            cx = cx,
            cy = cy + droopY * 0.22f,
            spreadX = spreadX,
            droopY = droopY,
            sc = sc,
            tilt = (shotIndex % 5 - 2) * 0.05f,
            mainColor = mainColor,
            subColor = subColor,
            alphaScale = fadeAlpha
        )

        // Kim tuyến nhấp nháy liên tục theo từng bước stepInShot
        val glitterRng = Random(seed + shotIndex * 7919L + (stepInShot / 2) * 31L)
        drawGlitterField(
            canvas = canvas,
            cx = cx,
            cy = cy + droopY * 0.55f,
            radiusX = spreadX * 1.25f,
            radiusY = droopY * 1.45f,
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
        val strands = 14
        for (i in 0 until strands) {
            val t = (i.toFloat() / (strands - 1)) * 2f - 1f
            val angle = t * (PI * 0.48).toFloat() + tilt
            val endX = cx + sin(angle) * spreadX
            val rawY = -cos(angle) * (spreadX * 0.72f)
            val endY = cy + rawY + droopY * (0.45f + 0.55f * (1f - abs(t) * 0.3f))

            val ctrlX = (cx + endX) * 0.5f + sin(angle) * (spreadX * 0.18f)
            val ctrlY = (cy + endY) * 0.5f + droopY * 0.4f

            val path = Path().apply {
                moveTo(cx, cy)
                quadTo(ctrlX, ctrlY, endX, endY)
            }

            silkPaint.color = when (i % 3) {
                0 -> mainColor
                1 -> subColor
                else -> Color.WHITE
            }
            silkPaint.alpha = ((if (i % 2 == 0) 225 else 175) * alphaScale).toInt().coerceIn(30, 255)
            silkPaint.strokeWidth = ((if (i % 2 == 0) 1.8f else 1.3f) * sc).coerceAtLeast(1.0f)
            canvas.drawPath(path, silkPaint)
        }

        glitterPaint.color = Color.WHITE
        glitterPaint.alpha = (235 * alphaScale).toInt().coerceIn(35, 255)
        canvas.drawCircle(cx, cy, 2.4f * sc, glitterPaint)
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
        val count = 20
        for (i in 0 until count) {
            val a = rng.nextDouble() * 2.0 * PI
            val rFactor = 0.25f + rng.nextFloat() * 0.85f
            val px = cx + cos(a).toFloat() * radiusX * rFactor
            val py = cy + sin(a).toFloat() * radiusY * rFactor

            // Nhấp nháy đổi sáng/tối nhẹ theo stepInShot để không đứng yên
            val twinkleOn = ((i + stepInShot) % 2 == 0)
            glitterPaint.color = when (i % 3) {
                0 -> Color.WHITE
                1 -> colorA
                else -> colorB
            }
            glitterPaint.alpha = ((if (twinkleOn) 255 else 115) * alphaScale).toInt().coerceIn(25, 255)
            val dotR = (if (twinkleOn) 1.95f else 1.2f) * sc

            if (i % 4 == 0) {
                canvas.drawPath(buildDiamondSparkle(px, py, dotR * 1.45f), glitterPaint)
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
