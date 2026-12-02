package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

object TetSparkleOverlayRenderer {

    private data class ParticleSpec(
        val angleRad: Double,
        val speed: Float,
        val drag: Float,
        val gravity: Float,
        val size: Float,
        val streakFactor: Float,
        val color: Int,
        val twinklePhase: Float
    )

    private data class ShellEvent(
        val cxRatio: Float,
        val cyRatio: Float,
        val startPhase: Float,
        val endPhase: Float,
        val scaleFactor: Float,
        val coreColor: Int,
        val particles: List<ParticleSpec>
    )

    private val palettes = listOf(
        // Vàng kim - hổ phách - trắng nóng
        Triple(Color.rgb(255, 236, 139), Color.rgb(251, 146, 60), Color.rgb(255, 253, 240)),
        // Hồng ngọc - tím hoa cà - trắng sáng
        Triple(Color.rgb(251, 113, 133), Color.rgb(192, 132, 252), Color.rgb(255, 245, 250)),
        // Ngọc lam - vàng ánh trăng - trắng bạc
        Triple(Color.rgb(103, 232, 249), Color.rgb(253, 224, 71), Color.rgb(240, 253, 255)),
        // Đỏ son - vàng kim - kem sáng
        Triple(Color.rgb(248, 113, 113), Color.rgb(250, 204, 21), Color.rgb(255, 251, 235))
    )

    /**
     * @param phase Tiến trình liên tục (ví dụ mỗi tick tăng ~0.008f; 1.0f = 1 chu kỳ pháo hoa dài hơi).
     */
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

        // Bao lì xì đỏ-vàng chữ TẾT 2 bên đung đưa mượt
        val swayRad = wrappedPhase.toDouble() * 2.0 * PI
        val swayAngle = (sin(swayRad) * 6.0).toFloat()
        val swayShiftX = (cos(swayRad) * 2.8 * sc.toDouble()).toFloat()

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

        // Chu kỳ dài hơi với nhiều đợt nổ lớn/nhỏ nối tiếp
        val shells = buildLongCycleShells(cycleIndex)
        for (shell in shells) {
            drawRealisticFireworkShell(canvas, w.toFloat(), h.toFloat(), sc, wrappedPhase, shell)
        }

        return out
    }

    private fun buildLongCycleShells(cycleIndex: Long): List<ShellEvent> {
        val rng = Random(cycleIndex * 91872341L + 49827163L)
        val shellCount = 8
        val result = ArrayList<ShellEvent>(shellCount)

        for (i in 0 until shellCount) {
            // Trải đều suốt chu kỳ dài, mỗi quả có thời gian cháy & rụng kim tuyến riêng
            val baseStart = (i.toFloat() / shellCount.toFloat()) * 0.82f + rng.nextFloat() * 0.04f
            val span = 0.22f + rng.nextFloat() * 0.12f
            val startP = baseStart.coerceIn(0f, 0.85f)
            val endP = (startP + span).coerceAtMost(0.995f)

            val sizeRoll = rng.nextFloat()
            val scaleFactor = when {
                sizeRoll < 0.28f -> 0.65f + rng.nextFloat() * 0.20f
                sizeRoll < 0.72f -> 0.90f + rng.nextFloat() * 0.25f
                else -> 1.20f + rng.nextFloat() * 0.30f
            }

            val cxRatio = 0.16f + rng.nextFloat() * 0.68f
            val cyRatio = 0.11f + rng.nextFloat() * 0.23f
            val pal = palettes[rng.nextInt(palettes.size)]

            val particleCount = (36 * scaleFactor).toInt().coerceIn(24, 58)
            val particles = ArrayList<ParticleSpec>(particleCount)

            for (pIdx in 0 until particleCount) {
                // Góc tỏa đều có nhiễu nhẹ để giống chùm pháo hoa tự nhiên
                val jitter = (rng.nextFloat() - 0.5f) * 0.18
                val ang = (pIdx.toDouble() / particleCount.toDouble()) * 2.0 * PI + jitter
                val isOuter = pIdx % 2 == 0
                val speed = (if (isOuter) 68f else 44f) * (0.75f + rng.nextFloat() * 0.5f) * scaleFactor
                val drag = 2.1f + rng.nextFloat() * 1.1f
                val gravity = 46f + rng.nextFloat() * 24f
                val size = (if (isOuter) 2.2f else 1.6f) * (0.75f + rng.nextFloat() * 0.6f)
                val streakFactor = 0.14f + rng.nextFloat() * 0.12f
                val col = when (pIdx % 3) {
                    0 -> pal.first
                    1 -> pal.second
                    else -> pal.third
                }
                particles.add(
                    ParticleSpec(
                        angleRad = ang,
                        speed = speed,
                        drag = drag,
                        gravity = gravity,
                        size = size,
                        streakFactor = streakFactor,
                        color = col,
                        twinklePhase = rng.nextFloat() * 6.28f
                    )
                )
            }

            result.add(
                ShellEvent(
                    cxRatio = cxRatio,
                    cyRatio = cyRatio,
                    startPhase = startP,
                    endPhase = endP,
                    scaleFactor = scaleFactor,
                    coreColor = pal.third,
                    particles = particles
                )
            )
        }
        return result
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

    private fun drawRealisticFireworkShell(
        canvas: Canvas,
        w: Float,
        h: Float,
        sc: Float,
        wrappedPhase: Float,
        shell: ShellEvent
    ) {
        val span = shell.endPhase - shell.startPhase
        if (span <= 0f) return
        if (wrappedPhase < shell.startPhase || wrappedPhase > shell.endPhase) return

        val t = ((wrappedPhase - shell.startPhase) / span).coerceIn(0f, 1f)
        val bx = w * shell.cxRatio
        val by = h * shell.cyRatio
        val launchStartY = h * 0.68f

        // 0.00 -> 0.18: Vệt phóng sao chổi có quầng sáng mờ
        if (t < 0.18f) {
            val lt = t / 0.18f
            val easeOut = 1f - (1f - lt) * (1f - lt)
            val curY = launchStartY + (by - launchStartY) * easeOut
            val tailLen = 34f * sc * shell.scaleFactor * lt

            val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = 3.2f * sc
                strokeCap = Paint.Cap.ROUND
                shader = LinearGradient(
                    bx, curY + tailLen, bx, curY,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb(130, Color.red(shell.coreColor), Color.green(shell.coreColor), Color.blue(shell.coreColor)),
                        Color.argb(245, 255, 255, 255)
                    ),
                    floatArrayOf(0f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawLine(bx, curY + tailLen, bx, curY, trailPaint)
            return
        }

        // 0.18 -> 1.00: Thời gian vật lý (giây) để hạt bung, rơi rủ theo trọng lực & tản mịn
        val simTime = ((t - 0.18f) / 0.82f) * 1.45f
        val fadeAlpha = when {
            simTime < 0.15f -> simTime / 0.15f
            else -> ((1.45f - simTime) / 1.30f).coerceIn(0f, 1f)
        }
        val masterAlpha = (fadeAlpha * fadeAlpha * 255f).toInt().coerceIn(0, 255)
        if (masterAlpha <= 3) return

        // Quầng sáng tỏa mềm (additive) quanh tâm nổ
        val glowRadius = (36f * sc * shell.scaleFactor * (0.4f + 0.6f * (simTime / 0.6f).coerceAtMost(1f))).coerceAtLeast(6f)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            shader = RadialGradient(
                bx, by, glowRadius,
                intArrayOf(
                    Color.argb((masterAlpha * 0.42f).toInt(), 255, 250, 230),
                    Color.argb((masterAlpha * 0.16f).toInt(),
                        Color.red(shell.coreColor),
                        Color.green(shell.coreColor),
                        Color.blue(shell.coreColor)
                    ),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(bx, by, glowRadius, glowPaint)

        // Vẽ từng hạt kim tuyến với vệt đuôi kéo dài theo vận tốc + trọng lực
        val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }

        for (pt in shell.particles) {
            val vx0 = (cos(pt.angleRad) * pt.speed.toDouble()).toFloat()
            val vy0 = (sin(pt.angleRad) * pt.speed.toDouble()).toFloat()

            val damp = (1f - pt.drag * simTime * 0.35f).coerceAtLeast(0.15f)
            val px = bx + vx0 * simTime * damp * sc
            val py = by + (vy0 * simTime * damp + 0.5f * pt.gravity * simTime * simTime) * sc

            // Vận tốc tức thời để hướng đuôi hạt ngược chiều chuyển động
            val curVx = vx0 * damp * sc
            val curVy = (vy0 * damp + pt.gravity * simTime) * sc
            val prevX = px - curVx * pt.streakFactor
            val prevY = py - curVy * pt.streakFactor

            val twinkle = 0.65f + 0.35f * sin(simTime * 16.0 + pt.twinklePhase.toDouble()).toFloat()
            val pAlpha = (masterAlpha * twinkle).toInt().coerceIn(0, 255)
            if (pAlpha <= 4) continue

            val r = Color.red(pt.color)
            val g = Color.green(pt.color)
            val b = Color.blue(pt.color)

            streakPaint.strokeWidth = (pt.size * sc).coerceAtLeast(0.8f)
            streakPaint.shader = LinearGradient(
                prevX, prevY, px, py,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb((pAlpha * 0.75f).toInt(), r, g, b),
                    Color.argb(pAlpha, 255, 253, 240)
                ),
                floatArrayOf(0f, 0.7f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawLine(prevX, prevY, px, py, streakPaint)

            headPaint.color = Color.argb(pAlpha, 255, 253, 240)
            canvas.drawCircle(px, py, (pt.size * 0.65f * sc).coerceAtLeast(1.0f), headPaint)
        }
    }
}
