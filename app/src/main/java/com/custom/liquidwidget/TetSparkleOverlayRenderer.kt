package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object TetSparkleOverlayRenderer {

    private data class BurstInstance(
        val cxRatio: Float,
        val cyRatio: Float,
        val startPhase: Float,
        val endPhase: Float,
        val baseRadius: Float,
        val rayCount: Int,
        val cometTailCount: Int,
        val primaryColor: Int,
        val secondaryColor: Int,
        val sparkColor: Int
    )

    private val palettePairs = listOf(
        Triple(Color.rgb(253, 224, 71), Color.rgb(251, 113, 133), Color.rgb(255, 251, 235)),
        Triple(Color.rgb(251, 146, 60), Color.rgb(125, 211, 252), Color.rgb(254, 249, 195)),
        Triple(Color.rgb(254, 240, 138), Color.rgb(192, 132, 252), Color.rgb(255, 255, 255)),
        Triple(Color.rgb(248, 113, 113), Color.rgb(250, 204, 21), Color.rgb(254, 240, 138)),
        Triple(Color.rgb(103, 232, 249), Color.rgb(251, 191, 36), Color.rgb(255, 255, 255)),
        Triple(Color.rgb(244, 114, 182), Color.rgb(253, 224, 71), Color.rgb(254, 249, 195))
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

        val wrappedPhase = ((phase % 1f) + 1f) % 1f
        val cycleIndex = kotlin.math.floor(phase.toDouble()).toLong()

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val sc = (0.90f + tallFactor * 0.12f).coerceIn(0.90f, 1.02f)

        // Bao lì xì đỏ-vàng chữ TẾT treo 2 bên, đung đưa mượt
        val swayRad = wrappedPhase.toDouble() * 2.0 * PI
        val swayAngle = (sin(swayRad) * 6.5).toFloat()
        val swayShiftX = (cos(swayRad) * 3.2 * sc.toDouble()).toFloat()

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

        // Sinh 6 cụm pháo hoa lệch pha, kích thước & vị trí ngẫu nhiên theo từng chu kỳ
        val bursts = buildCycleBursts(cycleIndex)
        for (burst in bursts) {
            drawCometFireworkBurst(canvas, w.toFloat(), h.toFloat(), sc, wrappedPhase, burst)
        }

        return out
    }

    private fun buildCycleBursts(cycleIndex: Long): List<BurstInstance> {
        val rng = Random(cycleIndex * 73856093L + 19349663L)
        val slotCount = 6
        val list = ArrayList<BurstInstance>(slotCount)

        for (i in 0 until slotCount) {
            // Chia 6 vùng lệch pha để xuất hiện liên tục, dày đặc
            val baseStart = (i.toFloat() / slotCount.toFloat()) * 0.78f + rng.nextFloat() * 0.06f
            val span = 0.24f + rng.nextFloat() * 0.14f
            val startP = baseStart.coerceIn(0f, 0.85f)
            val endP = (startP + span).coerceAtMost(0.995f)

            // Không cố định to nhỏ: từ chùm nhỏ (26) tới chùm lớn (68)
            val sizeRoll = rng.nextFloat()
            val radius = when {
                sizeRoll < 0.35f -> 26f + rng.nextFloat() * 12f
                sizeRoll < 0.75f -> 40f + rng.nextFloat() * 14f
                else -> 55f + rng.nextFloat() * 14f
            }

            // Vị trí ngẫu nhiên trên vùng trời phía trên widget, tránh đè quá sát 2 bao lì xì biên
            val cxRatio = 0.16f + rng.nextFloat() * 0.68f
            val cyRatio = 0.12f + rng.nextFloat() * 0.22f

            val rays = (18 + (radius * 0.25f).toInt()).coerceIn(18, 34)
            val tails = (6 + (radius * 0.12f).toInt()).coerceIn(6, 14)

            val colors = palettePairs[rng.nextInt(palettePairs.size)]
            list.add(
                BurstInstance(
                    cxRatio = cxRatio,
                    cyRatio = cyRatio,
                    startPhase = startP,
                    endPhase = endP,
                    baseRadius = radius,
                    rayCount = rays,
                    cometTailCount = tails,
                    primaryColor = colors.first,
                    secondaryColor = colors.second,
                    sparkColor = colors.third
                )
            )
        }
        return list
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

        canvas.drawRoundRect(
            rect, r, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(250, 204, 21)
                style = Paint.Style.STROKE
                strokeWidth = 2.4f * sc
            }
        )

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

    private fun drawCometFireworkBurst(
        canvas: Canvas,
        w: Float,
        h: Float,
        sc: Float,
        wrappedPhase: Float,
        burst: BurstInstance
    ) {
        val span = burst.endPhase - burst.startPhase
        if (span <= 0f) return
        if (wrappedPhase < burst.startPhase || wrappedPhase > burst.endPhase) return

        val t = ((wrappedPhase - burst.startPhase) / span).coerceIn(0f, 1f)
        val bx = w * burst.cxRatio
        val by = h * burst.cyRatio
        val launchStartY = h * 0.66f

        // 0.00 -> 0.22: Vệt phóng sao chổi bay lên
        if (t < 0.22f) {
            val lt = t / 0.22f
            val easeOut = 1f - (1f - lt) * (1f - lt)
            val curY = launchStartY + (by - launchStartY) * easeOut
            val tailLen = (24f + burst.baseRadius * 0.35f) * sc * lt

            val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(((1f - lt * 0.3f) * 235).toInt(),
                    Color.red(burst.primaryColor),
                    Color.green(burst.primaryColor),
                    Color.blue(burst.primaryColor)
                )
                strokeWidth = 2.4f * sc
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(bx, curY + tailLen, bx, curY, trailPaint)

            // Hạt kim tuyến nhỏ rải dọc vệt phóng
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(220,
                    Color.red(burst.sparkColor),
                    Color.green(burst.sparkColor),
                    Color.blue(burst.sparkColor)
                )
            }
            for (k in 1..3) {
                val frac = k / 4f
                canvas.drawCircle(bx, curY + tailLen * frac, 1.4f * sc, dotPaint)
            }

            canvas.drawCircle(
                bx, curY, 3.6f * sc,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(245, 255, 255, 255) }
            )
            return
        }

        // 0.22 -> 1.00: Bung tia nhiều lớp + đuôi sao chổi kéo dài + rơi rủ & tan dần sạch sẽ
        val bt = ((t - 0.22f) / 0.78f).coerceIn(0f, 1f)
        val expand = 1f - (1f - (bt / 0.52f).coerceIn(0f, 1f)).let { it * it }
        val droopY = bt * bt * (16f + burst.baseRadius * 0.22f) * sc
        val alphaFactor = when {
            bt < 0.20f -> bt / 0.20f
            else -> ((1f - bt) / 0.80f).coerceIn(0f, 1f)
        }
        val alpha = (alphaFactor * 245).toInt().coerceIn(0, 255)
        if (alpha <= 4) return

        val centerY = by + droopY
        val curMaxR = burst.baseRadius * sc * (0.22f + 0.78f * expand)

        // Quầng sáng mềm quanh tâm
        canvas.drawCircle(
            bx, centerY, (curMaxR * 0.52f).coerceAtLeast(4f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    bx, centerY, (curMaxR * 0.52f).coerceAtLeast(4f),
                    intArrayOf(
                        Color.argb((alpha * 0.42f).toInt(),
                            Color.red(burst.sparkColor),
                            Color.green(burst.sparkColor),
                            Color.blue(burst.sparkColor)
                        ),
                        Color.argb((alpha * 0.14f).toInt(),
                            Color.red(burst.primaryColor),
                            Color.green(burst.primaryColor),
                            Color.blue(burst.primaryColor)
                        ),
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
        val headDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        // Các tia chính + đuôi sao chổi cong rủ
        for (i in 0 until burst.rayCount) {
            val ang = i.toDouble() * (360.0 / burst.rayCount.toDouble()) * PI / 180.0
            val cosA = cos(ang).toFloat()
            val sinA = sin(ang).toFloat()

            val isLong = i % 2 == 0
            val lenFactor = if (isLong) 1.0f else 0.70f
            val rEnd = curMaxR * lenFactor
            val rStart = rEnd * (0.16f + 0.24f * bt)

            val x1 = bx + cosA * rStart
            val y1 = centerY + sinA * rStart
            val x2 = bx + cosA * rEnd
            val y2 = centerY + sinA * rEnd + (bt * 7.5f * sc)

            // Nếu tia nằm trong nhóm đuôi sao chổi thì vẽ thêm vệt kéo dài cong xuống
            if (i % (burst.rayCount / burst.cometTailCount.coerceAtLeast(1)).coerceAtLeast(1) == 0) {
                val tailLen = (10f + 16f * bt) * sc
                val xTail = x2 + cosA * (tailLen * 0.35f)
                val yTail = y2 + tailLen
                val midX = (x2 + xTail) * 0.5f + cosA * (2.5f * sc)
                val midY = (y2 + yTail) * 0.5f

                val tailPath = Path().apply {
                    moveTo(x2, y2)
                    quadTo(midX, midY, xTail, yTail)
                }
                rayPaint.color = Color.argb(
                    (alpha * 0.78f).toInt(),
                    Color.red(burst.primaryColor),
                    Color.green(burst.primaryColor),
                    Color.blue(burst.primaryColor)
                )
                rayPaint.strokeWidth = 1.25f * sc
                canvas.drawPath(tailPath, rayPaint)

                // Hạt kim tuyến lấp lánh ở cuối đuôi sao chổi
                headDotPaint.color = Color.argb(
                    (alpha * 0.9f).toInt(),
                    Color.red(burst.sparkColor),
                    Color.green(burst.sparkColor),
                    Color.blue(burst.sparkColor)
                )
                canvas.drawCircle(xTail, yTail, 1.55f * sc, headDotPaint)
            }

            val baseColor = if (isLong) burst.primaryColor else burst.secondaryColor
            rayPaint.color = Color.argb(
                alpha,
                Color.red(baseColor),
                Color.green(baseColor),
                Color.blue(baseColor)
            )
            rayPaint.strokeWidth = (if (isLong) 1.75f else 1.25f) * sc * (1f - bt * 0.35f).coerceAtLeast(0.4f)
            canvas.drawLine(x1, y1, x2, y2, rayPaint)

            headDotPaint.color = Color.argb(
                alpha,
                Color.red(burst.sparkColor),
                Color.green(burst.sparkColor),
                Color.blue(burst.sparkColor)
            )
            canvas.drawCircle(x2, y2, (if (isLong) 1.9f else 1.4f) * sc, headDotPaint)
        }
    }
}
