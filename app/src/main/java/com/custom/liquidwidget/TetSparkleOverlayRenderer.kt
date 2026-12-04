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

    private val silkPath = Path()
    private val sparklePath = Path()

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
        stepInShot: Int = 2,
        stepsPerShot: Int = 7,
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
        val sc = (min(wf, hf) / 200f).coerceIn(0.75f, 1.65f)

        val shotRng = Random(seed xor (shotIndex * -7046029254386353131L))
        val cx = wf * (0.14f + shotRng.nextFloat() * 0.72f)
        val cy = hf * (0.13f + shotRng.nextFloat() * 0.22f)
        val launchBottomY = (cy + (34f + shotRng.nextFloat() * 20f) * sc).coerceAtMost(hf * 0.62f)
        val tilt = (shotRng.nextFloat() - 0.5f) * 0.22f
        val scaleJitter = 0.85f + shotRng.nextFloat() * 0.30f

        val mainColor = silkColors[shotRng.nextInt(silkColors.size)]
        val subColor = silkColors[shotRng.nextInt(silkColors.size)]

        val safeSteps = stepsPerShot.coerceAtLeast(4)
        val p = stepInShot.coerceIn(0, safeSteps - 1).toFloat() / (safeSteps - 1).toFloat()

        // Pha 1: Tia phóng lên mượt từ dưới lên điểm nổ
        val launchEnd = 0.24f
        if (p < launchEnd) {
            val lp = p / launchEnd
            val tailY = launchBottomY - (launchBottomY - cy) * (lp * 0.5f)
            val headY = launchBottomY - (launchBottomY - cy) * lp

            silkPaint.color = mainColor
            silkPaint.alpha = 240
            silkPaint.strokeWidth = (2.2f * sc).coerceAtLeast(1.4f)
            canvas.drawLine(cx, tailY, cx, headY, silkPaint)

            glitterPaint.color = subColor
            glitterPaint.alpha = 110
            canvas.drawCircle(cx, headY, 6.2f * sc * scaleJitter, glitterPaint)

            glitterPaint.color = Color.WHITE
            glitterPaint.alpha = 255
            canvas.drawCircle(cx, headY, 2.7f * sc * scaleJitter, glitterPaint)
            return out
        }

        // Pha 2: Bung lụa xòe đều và rủ xuống khớp nhau theo một nhịp tiến triển chung
        val bp = ((p - launchEnd) / (1f - launchEnd)).coerceIn(0f, 1f)
        val bloom = 1f - (1f - min(bp * 1.4f, 1f)) * (1f - min(bp * 1.4f, 1f))
        val droop = bp * bp

        val spreadX = (12f + 26f * bloom) * sc * scaleJitter
        val riseY = (10f + 12f * bloom) * sc * scaleJitter
        val droopY = (8f + 28f * droop) * sc * scaleJitter
        val fadeAlpha = if (bp > 0.75f) {
            ((1f - (bp - 0.75f) / 0.25f) * 0.75f + 0.25f).coerceIn(0.25f, 1f)
        } else {
            1f
        }

        drawUnifiedSilkBouquet(
            canvas = canvas,
            cx = cx,
            cy = cy + droopY * 0.15f,
            spreadX = spreadX,
            riseY = riseY,
            droopY = droopY,
            sc = sc,
            tilt = tilt,
            mainColor = mainColor,
            subColor = subColor,
            alphaScale = fadeAlpha
        )

        val glitterRng = Random(seed + shotIndex * 7919L + stepInShot * 977L)
        drawGlitterField(
            canvas = canvas,
            cx = cx,
            cy = cy + droopY * 0.55f,
            radiusX = spreadX * 1.2f,
            radiusY = droopY * 1.25f,
            sc = sc,
            rng = glitterRng,
            colorA = mainColor,
            colorB = subColor,
            stepInShot = stepInShot,
            alphaScale = fadeAlpha
        )

        return out
    }

    private fun drawUnifiedSilkBouquet(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        spreadX: Float,
        riseY: Float,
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
            val angle = t * (PI * 0.5).toFloat() + tilt
            val horizDir = sin(angle)
            val vertLift = cos(angle)

            // Đỉnh cung vút lên theo cos(angle), sau đó rủ đều xuống theo (1 - 0.35*|t|)
            val endX = cx + horizDir * spreadX
            val peakY = cy - vertLift * riseY
            val endY = peakY + droopY * (0.65f + 0.35f * (1f - abs(t)))

            // Điểm uốn nằm ngay trên đường nối tâm -> đỉnh -> đuôi rủ để đường lụa không bị gãy góc
            val ctrlX = cx + horizDir * (spreadX * 0.68f)
            val ctrlY = peakY + droopY * 0.18f

            silkPath.reset()
            silkPath.moveTo(cx, cy)
            silkPath.quadTo(ctrlX, ctrlY, endX, endY)

            silkPaint.color = when (i % 3) {
                0 -> mainColor
                1 -> subColor
                else -> Color.WHITE
            }
            silkPaint.alpha = ((if (i % 2 == 0) 230 else 180) * alphaScale).toInt().coerceIn(35, 255)
            silkPaint.strokeWidth = ((if (i % 2 == 0) 1.9f else 1.35f) * sc).coerceAtLeast(1.1f)
            canvas.drawPath(silkPath, silkPaint)
        }

        glitterPaint.color = Color.WHITE
        glitterPaint.alpha = (240 * alphaScale).toInt().coerceIn(40, 255)
        canvas.drawCircle(cx, cy, 2.5f * sc, glitterPaint)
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
        val count = 14
        for (i in 0 until count) {
            val a = rng.nextDouble() * 2.0 * PI
            val rFactor = 0.25f + rng.nextFloat() * 0.85f
            val px = cx + cos(a).toFloat() * radiusX * rFactor
            val py = cy + sin(a).toFloat() * radiusY * rFactor

            val twinkleOn = ((i + stepInShot) % 2 == 0)
            glitterPaint.color = when (i % 3) {
                0 -> Color.WHITE
                1 -> colorA
                else -> colorB
            }
            glitterPaint.alpha = ((if (twinkleOn) 255 else 115) * alphaScale).toInt().coerceIn(30, 255)
            val dotR = (if (twinkleOn) 1.9f else 1.25f) * sc

            if (i % 4 == 0) {
                buildDiamondSparkle(sparklePath, px, py, dotR * 1.45f)
                canvas.drawPath(sparklePath, glitterPaint)
            } else {
                canvas.drawCircle(px, py, dotR, glitterPaint)
            }
        }
    }

    private fun buildDiamondSparkle(path: Path, cx: Float, cy: Float, r: Float) {
        val w = r * 0.45f
        path.reset()
        path.moveTo(cx, cy - r)
        path.lineTo(cx + w, cy)
        path.lineTo(cx, cy + r)
        path.lineTo(cx - w, cy)
        path.close()
    }
}
