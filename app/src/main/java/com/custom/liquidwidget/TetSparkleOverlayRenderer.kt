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
        val outerRayCount: Int,
        val innerRayCount: Int,
        val glitterCount: Int,
        val primaryColor: Int,
        val secondaryColor: Int,
        val accentColor: Int,
        val seed: Long
    )

    private val palettes = listOf(
        // Vàng kim - hồng ánh sao - trắng ngà
        Triple(Color.rgb(253, 224, 71), Color.rgb(244, 114, 182), Color.rgb(255, 251, 235)),
        // Cam lửa - xanh ngọc - vàng sáng
        Triple(Color.rgb(251, 146, 60), Color.rgb(103, 232, 249), Color.rgb(254, 249, 195)),
        // Tím hoa cà - xanh dương - trắng lấp lánh
        Triple(Color.rgb(192, 132, 252), Color.rgb(96, 165, 250), Color.rgb(255, 255, 255)),
        // Đỏ rực - vàng chanh - kem sáng
        Triple(Color.rgb(248, 113, 113), Color.rgb(250, 204, 21), Color.rgb(254, 240, 138)),
        // Vàng chanh - san hô - trắng ngà
        Triple(Color.rgb(254, 240, 138), Color.rgb(251, 113, 133), Color.rgb(255, 255, 255))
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

        // Bao lì xì đỏ-vàng chữ TẾT 2 bên đung đưa nhẹ
        val swayRad = wrappedPhase.toDouble() * 2.0 * PI
        val swayAngle = (sin(swayRad) * 6.5).toFloat()
        val swayShiftX = (cos(swayRad) * 3.0 * sc.toDouble()).toFloat()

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

        // 7 cụm pháo hoa ngẫu nhiên to/nhỏ, vị trí và màu sắc mỗi chu kỳ
        val bursts = buildCycleBursts(cycleIndex)
        for (burst in bursts) {
            drawRichCometBurst(canvas, w.toFloat(), h.toFloat(), sc, wrappedPhase, burst)
        }

        return out
    }

    private fun buildCycleBursts(cycleIndex: Long): List<BurstInstance> {
        val rng = Random(cycleIndex * 73856093L + 19349663L)
        val count = 7
        val out = ArrayList<BurstInstance>(count)

        for (i in 0 until count) {
            val baseStart = (i.toFloat() / count.toFloat()) * 0.76f + rng.nextFloat() * 0.06f
            val span = 0.25f + rng.nextFloat() * 0.14f
            val startP = baseStart.coerceIn(0f, 0.84f)
            val endP = (startP + span).coerceAtMost(0.995f)

            val sizeRoll = rng.nextFloat()
            val radius = when {
                sizeRoll < 0.30f -> 28f + rng.nextFloat() * 12f   // Chùm nhỏ lấp lánh
                sizeRoll < 0.72f -> 42f + rng.nextFloat() * 15f   // Chùm vừa
                else -> 58f + rng.nextFloat() * 16f             // Chùm đại bung rộng
            }

            val cxRatio = 0.15f + rng.nextFloat() * 0.70f
            val cyRatio = 0.11f + rng.nextFloat() * 0.24f
            val pal = palettes[rng.nextInt(palettes.size)]

            out.add(
                BurstInstance(
                    cxRatio = cxRatio,
                    cyRatio = cyRatio,
                    startPhase = startP,
                    endPhase = endP,
                    baseRadius = radius,
                    outerRayCount = (24 + (radius * 0.28f).toInt()).coerceIn(24, 42),
                    innerRayCount = (14 + (radius * 0.18f).toInt()).coerceIn(14, 26),
                    glitterCount = (16 + (radius * 0.25f).toInt()).coerceIn(16, 32),
                    primaryColor = pal.first,
                    secondaryColor = pal.second,
                    accentColor = pal.third,
                    seed = rng.nextLong()
                )
            )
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

    private fun drawRichCometBurst(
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

        // 0.00 -> 0.20: Vệt đạn sao chổi bay lên kèm hạt lửa li ti
        if (t < 0.20f) {
            val lt = t / 0.20f
            val easeOut = 1f - (1f - lt) * (1f - lt)
            val curY = launchStartY + (by - launchStartY) * easeOut
            val tailLen = (26f + burst.baseRadius * 0.4f) * sc * lt

            val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(
                    ((1f - lt * 0.25f) * 240).toInt(),
                    Color.red(burst.primaryColor),
                    Color.green(burst.primaryColor),
                    Color.blue(burst.primaryColor)
                )
                strokeWidth = 2.6f * sc
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(bx, curY + tailLen, bx, curY, trailPaint)

            val sparkRng = Random(burst.seed)
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(225,
                    Color.red(burst.accentColor),
                    Color.green(burst.accentColor),
                    Color.blue(burst.accentColor)
                )
            }
            for (k in 0..5) {
                val jx = (sparkRng.nextFloat() - 0.5f) * 8f * sc
                val jy = sparkRng.nextFloat() * tailLen
                canvas.drawCircle(bx + jx, curY + jy, (1.1f + sparkRng.nextFloat() * 1.1f) * sc, dotPaint)
            }

            canvas.drawCircle(
                bx, curY, 3.8f * sc,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(250, 255, 255, 255) }
            )
            return
        }

        // 0.20 -> 1.00: Nổ nhiều lớp tia + vệt sao chổi + kim tuyến lấp lánh rủ xuống & tan hẳn
        val bt = ((t - 0.20f) / 0.80f).coerceIn(0f, 1f)
        val expand = 1f - (1f - (bt / 0.50f).coerceIn(0f, 1f)).let { it * it }
        val droopY = bt * bt * (16f + burst.baseRadius * 0.24f) * sc
        val alphaFactor = when {
            bt < 0.18f -> bt / 0.18f
            else -> ((1f - bt) / 0.82f).coerceIn(0f, 1f)
        }
        val alpha = (alphaFactor * 250).toInt().coerceIn(0, 255)
        if (alpha <= 4) return

        val centerY = by + droopY
        val curMaxR = burst.baseRadius * sc * (0.20f + 0.80f * expand)

        // 1. Quầng sáng tỏa đều quanh tâm nổ
        canvas.drawCircle(
            bx, centerY, (curMaxR * 0.65f).coerceAtLeast(4f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    bx, centerY, (curMaxR * 0.65f).coerceAtLeast(4f),
                    intArrayOf(
                        Color.argb((alpha * 0.52f).toInt(),
                            Color.red(burst.accentColor),
                            Color.green(burst.accentColor),
                            Color.blue(burst.accentColor)
                        ),
                        Color.argb((alpha * 0.18f).toInt(),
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
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        // 2. Lớp tia trong ngắn & dày màu hơn (tạo độ sâu tâm chùm như ảnh mẫu)
        for (i in 0 until burst.innerRayCount) {
            val ang = (i.toDouble() * (360.0 / burst.innerRayCount.toDouble()) + 7.5) * PI / 180.0
            val cosA = cos(ang).toFloat()
            val sinA = sin(ang).toFloat()

            val rIn = curMaxR * (0.08f + 0.14f * bt)
            val rOut = curMaxR * 0.56f
            val x1 = bx + cosA * rIn
            val y1 = centerY + sinA * rIn
            val x2 = bx + cosA * rOut
            val y2 = centerY + sinA * rOut + (bt * 4f * sc)

            rayPaint.color = Color.argb(
                alpha,
                Color.red(burst.secondaryColor),
                Color.green(burst.secondaryColor),
                Color.blue(burst.secondaryColor)
            )
            rayPaint.strokeWidth = 1.6f * sc * (1f - bt * 0.3f).coerceAtLeast(0.45f)
            canvas.drawLine(x1, y1, x2, y2, rayPaint)
        }

        // 3. Lớp tia ngoài dài + đuôi sao chổi hơi cong rủ + chấm sáng đầu tia
        for (i in 0 until burst.outerRayCount) {
            val ang = i.toDouble() * (360.0 / burst.outerRayCount.toDouble()) * PI / 180.0
            val cosA = cos(ang).toFloat()
            val sinA = sin(ang).toFloat()

            val stagger = if (i % 2 == 0) 1.0f else 0.78f
            val rStart = curMaxR * (0.20f + 0.25f * bt) * stagger
            val rEnd = curMaxR * stagger
            val x1 = bx + cosA * rStart
            val y1 = centerY + sinA * rStart
            val x2 = bx + cosA * rEnd
            val y2 = centerY + sinA * rEnd + (bt * 8f * sc)

            val col = if (i % 2 == 0) burst.primaryColor else burst.secondaryColor
            rayPaint.color = Color.argb(
                alpha,
                Color.red(col),
                Color.green(col),
                Color.blue(col)
            )
            rayPaint.strokeWidth = (if (i % 2 == 0) 1.55f else 1.15f) * sc * (1f - bt * 0.35f).coerceAtLeast(0.4f)
            canvas.drawLine(x1, y1, x2, y2, rayPaint)

            // Đuôi sao chổi kéo dài cong nhẹ ở các tia chẵn
            if (i % 2 == 0) {
                val tailLen = (8f + 15f * bt) * sc
                val xTail = x2 + cosA * (tailLen * 0.3f)
                val yTail = y2 + tailLen
                val midX = (x2 + xTail) * 0.5f + cosA * (2.2f * sc)
                val midY = (y2 + yTail) * 0.5f

                val tailPath = Path().apply {
                    moveTo(x2, y2)
                    quadTo(midX, midY, xTail, yTail)
                }
                rayPaint.color = Color.argb(
                    (alpha * 0.72f).toInt(),
                    Color.red(burst.primaryColor),
                    Color.green(burst.primaryColor),
                    Color.blue(burst.primaryColor)
                )
                rayPaint.strokeWidth = 1.05f * sc
                canvas.drawPath(tailPath, rayPaint)

                dotPaint.color = Color.argb(
                    (alpha * 0.85f).toInt(),
                    Color.red(burst.accentColor),
                    Color.green(burst.accentColor),
                    Color.blue(burst.accentColor)
                )
                canvas.drawCircle(xTail, yTail, 1.35f * sc, dotPaint)
            }

            // Đầu tia sáng lấp lánh
            dotPaint.color = Color.argb(
                alpha,
                Color.red(burst.accentColor),
                Color.green(burst.accentColor),
                Color.blue(burst.accentColor)
            )
            canvas.drawCircle(x2, y2, (if (i % 2 == 0) 1.75f else 1.3f) * sc, dotPaint)
        }

        // 4. Hạt kim tuyến li ti rải quanh chùm nổ & rụng nhẹ
        val gRng = Random(burst.seed xor 0x517CC1B727220A95L)
        for (g in 0 until burst.glitterCount) {
            val gAng = gRng.nextDouble() * 2.0 * PI
            val gDist = curMaxR * (0.45f + gRng.nextFloat() * 0.75f) * (0.4f + 0.6f * expand)
            val gx = bx + (cos(gAng) * gDist).toFloat()
            val gy = centerY + (sin(gAng) * gDist).toFloat() + bt * (10f + gRng.nextFloat() * 14f) * sc

            val twinkle = 0.55f + 0.45f * sin(bt * 18.0 + g.toDouble()).toFloat()
            val gAlpha = (alpha * twinkle).toInt().coerceIn(0, 255)
            dotPaint.color = Color.argb(
                gAlpha,
                Color.red(burst.accentColor),
                Color.green(burst.accentColor),
                Color.blue(burst.accentColor)
            )
            canvas.drawCircle(gx, gy, (1.0f + gRng.nextFloat() * 1.25f) * sc, dotPaint)
        }
    }
}
