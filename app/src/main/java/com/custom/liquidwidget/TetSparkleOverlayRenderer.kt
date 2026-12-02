package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object TetSparkleOverlayRenderer {

    private data class BurstSpec(
        val cxRatio: Float,
        val cyRatio: Float,
        val startPhase: Float,
        val endPhase: Float,
        val maxRadius: Float,
        val rayCount: Int,
        val primaryColor: Int,
        val secondaryColor: Int
    )

    private val bursts = listOf(
        BurstSpec(
            cxRatio = 0.28f,
            cyRatio = 0.24f,
            startPhase = 0.02f,
            endPhase = 0.52f,
            maxRadius = 56f,
            rayCount = 24,
            primaryColor = Color.rgb(253, 224, 71),
            secondaryColor = Color.rgb(251, 113, 133)
        ),
        BurstSpec(
            cxRatio = 0.72f,
            cyRatio = 0.26f,
            startPhase = 0.36f,
            endPhase = 0.88f,
            maxRadius = 52f,
            rayCount = 22,
            primaryColor = Color.rgb(251, 146, 60),
            secondaryColor = Color.rgb(125, 211, 252)
        ),
        BurstSpec(
            cxRatio = 0.50f,
            cyRatio = 0.17f,
            startPhase = 0.55f,
            endPhase = 0.98f,
            maxRadius = 40f,
            rayCount = 18,
            primaryColor = Color.rgb(254, 240, 138),
            secondaryColor = Color.rgb(244, 114, 182)
        )
    )

    fun renderSparkleFrame(
        context: Context,
        aspectRatio: Float = 2.15f,
        phase: Float = 0.0f
    ): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val p = ((phase % 1f) + 1f) % 1f
        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val sc = (0.90f + tallFactor * 0.12f).coerceIn(0.90f, 1.02f)

        // Đung đưa nhẹ nhàng theo nhịp sine mượt (không giật, không treo)
        val swayAngle = (sin(p * 2.0 * PI) * 6.5).toFloat()
        val swayShiftX = (cos(p * 2.0 * PI) * 3.0f * sc)

        drawHangingLixiCard(
            canvas = canvas,
            anchorX = 48f * sc + swayShiftX,
            anchorY = h * 0.44f,
            angleDeg = swayAngle,
            sc = sc
        )
        drawHangingLixiCard(
            canvas = canvas,
            anchorX = w - 48f * sc - swayShiftX,
            anchorY = h * 0.44f,
            angleDeg = -swayAngle,
            sc = sc
        )

        for (spec in bursts) {
            drawSingleCometBurst(canvas, w.toFloat(), h.toFloat(), sc, p, spec)
        }

        return out
    }

    private fun drawHangingLixiCard(
        canvas: Canvas,
        anchorX: Float,
        anchorY: Float,
        angleDeg: Float,
        sc: Float
    ) {
        val cardW = 42f * sc
        val cardH = 56f * sc
        val cordLen = 12f * sc

        canvas.save()
        canvas.translate(anchorX, anchorY)
        canvas.rotate(angleDeg)

        // Dây treo mảnh ánh vàng
        canvas.drawLine(
            0f, 0f, 0f, cordLen,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(220, 253, 224, 71)
                strokeWidth = 1.6f * sc
                strokeCap = Paint.Cap.ROUND
            }
        )

        val rect = RectF(-cardW * 0.5f, cordLen, cardW * 0.5f, cordLen + cardH)
        val r = 6f * sc

        // Nền đỏ chuyển sắc ấm kiểu bao lì xì Tết
        canvas.drawRoundRect(
            rect, r, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, cordLen, 0f, cordLen + cardH,
                    intArrayOf(
                        Color.rgb(220, 38, 38),
                        Color.rgb(185, 28, 28),
                        Color.rgb(127, 29, 29)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Viền vàng kim
        canvas.drawRoundRect(
            rect, r, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(250, 204, 21)
                style = Paint.Style.STROKE
                strokeWidth = 2.4f * sc
            }
        )

        // Nắp bao lì xì cong nhẹ
        val flapPath = Path().apply {
            moveTo(-cardW * 0.46f, cordLen + cardH * 0.22f)
            quadTo(0f, cordLen + cardH * 0.34f, cardW * 0.46f, cordLen + cardH * 0.22f)
        }
        canvas.drawPath(
            flapPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(210, 253, 224, 71)
                style = Paint.Style.STROKE
                strokeWidth = 1.8f * sc
            }
        )

        // Chữ "TẾT" nổi bật màu vàng kem
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 249, 195)
            textSize = 15.5f * sc
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(4f * sc, 0f, 1.5f * sc, Color.argb(180, 69, 10, 10))
        }
        canvas.drawText("TẾT", 0f, cordLen + cardH * 0.67f, textPaint)

        canvas.restore()
    }

    private fun drawSingleCometBurst(
        canvas: Canvas,
        w: Float,
        h: Float,
        sc: Float,
        phase: Float,
        spec: BurstSpec
    ) {
        val span = spec.endPhase - spec.startPhase
        if (span <= 0f) return

        // Xử lý vòng wrap-around nếu cần, hiện tại giữ trong [startPhase, endPhase] để tắt sạch
        if (phase < spec.startPhase || phase > spec.endPhase) return

        val t = ((phase - spec.startPhase) / span).coerceIn(0f, 1f)
        val bx = w * spec.cxRatio
        val by = h * spec.cyRatio
        val launchStartY = h * 0.64f

        // 0.00 -> 0.24: Vệt sáng phóng lên
        if (t < 0.24f) {
            val lt = t / 0.24f
            val curY = launchStartY + (by - launchStartY) * (1f - (1f - lt) * (1f - lt))
            val tailLen = 28f * sc * lt

            val rocketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(((1f - lt * 0.35f) * 240).toInt(), 254, 240, 138)
                strokeWidth = 2.6f * sc
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(bx, curY + tailLen, bx, curY, rocketPaint)

            canvas.drawCircle(
                bx, curY, 4.2f * sc,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 255, 255, 255) }
            )
            return
        }

        // 0.24 -> 1.00: Nở tia nhiều lớp + rủ nhẹ theo trọng lực + tan dần sạch sẽ về 0
        val bt = ((t - 0.24f) / 0.76f).coerceIn(0f, 1f)
        val expand = 1f - (1f - (bt / 0.55f).coerceIn(0f, 1f)).let { it * it }
        val droopY = bt * bt * 18f * sc
        val alphaFactor = when {
            bt < 0.25f -> (bt / 0.25f)
            else -> ((1f - bt) / 0.75f).coerceIn(0f, 1f)
        }
        val alpha = (alphaFactor * 245).toInt().coerceIn(0, 255)
        if (alpha <= 4) return

        val centerY = by + droopY
        val maxR = spec.maxRadius * sc * (0.25f + 0.75f * expand)

        // Quầng sáng mềm quanh tâm nổ
        canvas.drawCircle(
            bx, centerY, maxR * 0.55f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    bx, centerY, (maxR * 0.55f).coerceAtLeast(4f),
                    intArrayOf(
                        Color.argb((alpha * 0.45f).toInt(), 254, 249, 195),
                        Color.argb((alpha * 0.16f).toInt(), 251, 146, 60),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        for (i in 0 until spec.rayCount) {
            val ang = (i * (360.0 / spec.rayCount)) * PI / 180.0
            val isLong = i % 2 == 0
            val lenFactor = if (isLong) 1.0f else 0.72f
            val rEnd = maxR * lenFactor
            val rStart = rEnd * (0.18f + 0.22f * bt)

            val x1 = bx + (cos(ang) * rStart).toFloat()
            val y1 = centerY + (sin(ang) * rStart).toFloat()
            // Đầu tia hơi cong rủ xuống như kim tuyến sao chổi
            val x2 = bx + (cos(ang) * rEnd).toFloat()
            val y2 = centerY + (sin(ang) * rEnd).toFloat() + (bt * 7f * sc)

            val baseColor = if (isLong) spec.primaryColor else spec.secondaryColor
            rayPaint.color = Color.argb(
                alpha,
                Color.red(baseColor),
                Color.green(baseColor),
                Color.blue(baseColor)
            )
            rayPaint.strokeWidth = (if (isLong) 1.8f else 1.35f) * sc * (1f - bt * 0.35f).coerceAtLeast(0.4f)
            canvas.drawLine(x1, y1, x2, y2, rayPaint)

            // Đầu chấm kim tuyến sáng lấp lánh ở đầu tia
            sparkPaint.color = Color.argb(
                alpha,
                if (i % 3 == 0) 255 else Color.red(spec.primaryColor),
                if (i % 3 == 0) 251 else Color.green(spec.primaryColor),
                if (i % 3 == 0) 235 else Color.blue(spec.primaryColor)
            )
            canvas.drawCircle(x2, y2, (if (isLong) 2.1f else 1.55f) * sc, sparkPaint)
        }
    }
}
