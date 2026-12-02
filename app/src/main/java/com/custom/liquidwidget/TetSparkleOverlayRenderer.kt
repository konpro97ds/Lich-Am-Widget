package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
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

    private data class BurstSlot(
        val startP: Double,
        val endP: Double,
        val cxRatio: Float,
        val cyRatio: Float,
        val scaleFactor: Float,
        val coreColor: Int,
        val particles: List<ParticleSpec>
    )

    private data class CometSlot(
        val startP: Double,
        val endP: Double,
        val startXRatio: Float,
        val startYRatio: Float,
        val dx: Float,
        val dy: Float,
        val tailLength: Float,
        val thickness: Float,
        val headColor: Int,
        val tailColor: Int,
        val seed: Long
    )

    private val palettes = listOf(
        Triple(Color.rgb(255, 236, 139), Color.rgb(251, 146, 60), Color.rgb(255, 253, 240)),
        Triple(Color.rgb(251, 113, 133), Color.rgb(192, 132, 252), Color.rgb(255, 245, 250)),
        Triple(Color.rgb(103, 232, 249), Color.rgb(253, 224, 71), Color.rgb(240, 253, 255)),
        Triple(Color.rgb(248, 113, 113), Color.rgb(250, 204, 21), Color.rgb(255, 251, 235))
    )

    /**
     * @param phase Giá trị tăng liên tục (không bị giới hạn trong 0..1 để tránh đứt quãng/tịt giữa chừng).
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

        val p = if (phase.isNaN() || phase.isInfinite()) 0.0 else phase.toDouble().coerceAtLeast(0.0)
        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val sc = (0.90f + tallFactor * 0.12f).coerceIn(0.90f, 1.02f)

        // Bao lì xì đỏ-vàng chữ TẾT 2 bên đung đưa đều
        val swayRad = p * 2.0 * PI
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

        // 6 làn pháo hoa chạy nối tiếp vô tận, hết làn là tự sinh làn mới ngay
        val laneCount = 6
        for (lane in 0 until laneCount) {
            val slot = getActiveBurstSlot(p, lane)
            drawBurstSlot(canvas, w.toFloat(), h.toFloat(), sc, p, slot)
        }

        // 4 làn sao chổi lướt ngẫu nhiên nối tiếp vô tận
        val cometLaneCount = 4
        for (cLane in 0 until cometLaneCount) {
            val cSlot = getActiveCometSlot(p, cLane, w.toFloat(), h.toFloat(), sc)
            drawCometSlot(canvas, w.toFloat(), h.toFloat(), sc, p, cSlot)
        }

        return out
    }

    private fun getActiveBurstSlot(p: Double, lane: Int): BurstSlot {
        // Mỗi làn có bước pha trung bình ~0.22 để các làn đan xen, bắn liên tục không khoảng trống
        val baseStep = 0.22
        val laneOffset = lane * 0.037
        val shifted = (p + laneOffset).coerceAtLeast(0.0)
        val rawIndex = floor(shifted / baseStep).toLong()

        // Kiểm tra slot hiện tại và slot liền trước (nếu slot trước kéo đuôi dài hơn baseStep)
        for (candidateIdx in listOf(rawIndex - 1L, rawIndex)) {
            if (candidateIdx < 0L) continue
            val slot = buildBurstSlotForIndex(candidateIdx, lane, baseStep, laneOffset)
            if (p >= slot.startP && p <= slot.endP) {
                return slot
            }
        }
        return buildBurstSlotForIndex(rawIndex, lane, baseStep, laneOffset)
    }

    private fun buildBurstSlotForIndex(
        index: Long,
        lane: Int,
        baseStep: Double,
        laneOffset: Double
    ): BurstSlot {
        val rng = Random(index * 73856093L + lane * 19349663L + 83492791L)
        val startP = (index.toDouble() * baseStep - laneOffset) + (rng.nextFloat() * 0.04)
        val durationP = 0.24 + rng.nextFloat() * 0.14
        val endP = startP + durationP

        // Kích thước ngẫu nhiên đa dạng: nhỏ, vừa, lớn
        val sizeRoll = rng.nextFloat()
        val scaleFactor = when {
            sizeRoll < 0.30f -> 0.62f + rng.nextFloat() * 0.22f
            sizeRoll < 0.72f -> 0.88f + rng.nextFloat() * 0.28f
            else -> 1.18f + rng.nextFloat() * 0.32f
        }

        val cxRatio = 0.15f + rng.nextFloat() * 0.70f
        val cyRatio = 0.11f + rng.nextFloat() * 0.24f
        val pal = palettes[rng.nextInt(palettes.size)]

        val particleCount = (34 * scaleFactor).toInt().coerceIn(22, 56)
        val particles = ArrayList<ParticleSpec>(particleCount)

        for (i in 0 until particleCount) {
            val jitter = (rng.nextFloat() - 0.5f) * 0.18
            val ang = (i.toDouble() / particleCount.toDouble()) * 2.0 * PI + jitter
            val isOuter = i % 2 == 0
            val speed = (if (isOuter) 66f else 42f) * (0.75f + rng.nextFloat() * 0.5f) * scaleFactor
            val drag = 2.0f + rng.nextFloat() * 1.1f
            val gravity = 44f + rng.nextFloat() * 24f
            val size = (if (isOuter) 2.1f else 1.55f) * (0.75f + rng.nextFloat() * 0.6f)
            val streakFactor = 0.14f + rng.nextFloat() * 0.12f
            val col = when (i % 3) {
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

        return BurstSlot(
            startP = startP,
            endP = endP,
            cxRatio = cxRatio,
            cyRatio = cyRatio,
            scaleFactor = scaleFactor,
            coreColor = pal.third,
            particles = particles
        )
    }

    private fun getActiveCometSlot(p: Double, lane: Int, w: Float, h: Float, sc: Float): CometSlot {
        val baseStep = 0.34
        val laneOffset = lane * 0.085
        val shifted = (p + laneOffset).coerceAtLeast(0.0)
        val idx = floor(shifted / baseStep).toLong()
        val rng = Random(idx * 54627819L + lane * 10293847L + 29384756L)

        val startP = (idx.toDouble() * baseStep - laneOffset) + (rng.nextFloat() * 0.06)
        val spanP = 0.14 + rng.nextFloat() * 0.10
        val endP = startP + spanP

        val sxRatio = 0.12f + rng.nextFloat() * 0.76f
        val syRatio = 0.05f + rng.nextFloat() * 0.22f

        val dirRoll = rng.nextFloat()
        val angleDeg = when {
            dirRoll < 0.45f -> 22.0 + rng.nextDouble() * 32.0
            dirRoll < 0.90f -> 125.0 + rng.nextDouble() * 32.0
            else -> -12.0 + rng.nextDouble() * 24.0
        }
        val angRad = angleDeg * PI / 180.0
        val travelDist = (56f + rng.nextFloat() * 76f) * sc
        val dx = (cos(angRad) * travelDist.toDouble()).toFloat()
        val dy = (sin(angRad) * travelDist.toDouble()).toFloat()
        val pal = palettes[rng.nextInt(palettes.size)]

        return CometSlot(
            startP = startP,
            endP = endP,
            startXRatio = sxRatio,
            startYRatio = syRatio,
            dx = dx,
            dy = dy,
            tailLength = (26f + rng.nextFloat() * 32f) * sc,
            thickness = (1.5f + rng.nextFloat() * 1.3f) * sc,
            headColor = pal.third,
            tailColor = pal.first,
            seed = rng.nextLong()
        )
    }

    private fun drawBurstSlot(
        canvas: Canvas,
        w: Float,
        h: Float,
        sc: Float,
        p: Double,
        slot: BurstSlot
    ) {
        val span = slot.endP - slot.startP
        if (span <= 0.0 || p < slot.startP || p > slot.endP) return

        val t = ((p - slot.startP) / span).toFloat().coerceIn(0f, 1f)
        val bx = w * slot.cxRatio
        val by = h * slot.cyRatio
        val launchStartY = h * 0.68f

        if (t < 0.18f) {
            val lt = t / 0.18f
            val easeOut = 1f - (1f - lt) * (1f - lt)
            val curY = launchStartY + (by - launchStartY) * easeOut
            val tailLen = 32f * sc * slot.scaleFactor * lt

            val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = 3.0f * sc
                strokeCap = Paint.Cap.ROUND
                shader = LinearGradient(
                    bx, curY + tailLen, bx, curY,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb(130, Color.red(slot.coreColor), Color.green(slot.coreColor), Color.blue(slot.coreColor)),
                        Color.argb(245, 255, 255, 255)
                    ),
                    floatArrayOf(0f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawLine(bx, curY + tailLen, bx, curY, trailPaint)
            return
        }

        val simTime = ((t - 0.18f) / 0.82f) * 1.4f
        val fadeAlpha = when {
            simTime < 0.15f -> simTime / 0.15f
            else -> ((1.4f - simTime) / 1.25f).coerceIn(0f, 1f)
        }
        val masterAlpha = (fadeAlpha * fadeAlpha * 255f).toInt().coerceIn(0, 255)
        if (masterAlpha <= 3) return

        val glowRadius = (34f * sc * slot.scaleFactor * (0.4f + 0.6f * (simTime / 0.6f).coerceAtMost(1f))).coerceAtLeast(6f)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            shader = RadialGradient(
                bx, by, glowRadius,
                intArrayOf(
                    Color.argb((masterAlpha * 0.42f).toInt(), 255, 250, 230),
                    Color.argb((masterAlpha * 0.16f).toInt(), Color.red(slot.coreColor), Color.green(slot.coreColor), Color.blue(slot.coreColor)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(bx, by, glowRadius, glowPaint)

        val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }

        for (pt in slot.particles) {
            val vx0 = (cos(pt.angleRad) * pt.speed.toDouble()).toFloat()
            val vy0 = (sin(pt.angleRad) * pt.speed.toDouble()).toFloat()

            val damp = (1f - pt.drag * simTime * 0.35f).coerceAtLeast(0.15f)
            val px = bx + vx0 * simTime * damp * sc
            val py = by + (vy0 * simTime * damp + 0.5f * pt.gravity * simTime * simTime) * sc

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

    private fun drawCometSlot(
        canvas: Canvas,
        w: Float,
        h: Float,
        sc: Float,
        p: Double,
        comet: CometSlot
    ) {
        val span = comet.endP - comet.startP
        if (span <= 0.0 || p < comet.startP || p > comet.endP) return

        val t = ((p - comet.startP) / span).toFloat().coerceIn(0f, 1f)
        val headProgress = 1f - (1f - t) * (1f - t)
        val tailProgress = ((t - 0.12f) / 0.88f).coerceIn(0f, 1f).let { it * it }

        val originX = w * comet.startXRatio
        val originY = h * comet.startYRatio
        val hx = originX + comet.dx * headProgress
        val hy = originY + comet.dy * headProgress

        val dist = kotlin.math.hypot(comet.dx.toDouble(), comet.dy.toDouble()).toFloat().coerceAtLeast(1f)
        val ux = comet.dx / dist
        val uy = comet.dy / dist

        val actualTailLen = comet.tailLength * (1f - tailProgress * 0.55f)
        val tx = hx - ux * actualTailLen
        val ty = hy - uy * actualTailLen

        val fade = when {
            t < 0.15f -> t / 0.15f
            else -> ((1f - t) / 0.85f).coerceIn(0f, 1f)
        }
        val alpha = (fade * 250f).toInt().coerceIn(0, 255)
        if (alpha <= 4) return

        val glowR = (9f + comet.thickness * 2.8f).coerceAtLeast(5f)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            shader = RadialGradient(
                hx, hy, glowR,
                intArrayOf(
                    Color.argb((alpha * 0.65f).toInt(), 255, 255, 255),
                    Color.argb((alpha * 0.25f).toInt(), Color.red(comet.tailColor), Color.green(comet.tailColor), Color.blue(comet.tailColor)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(hx, hy, glowR, glowPaint)

        val tailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = comet.thickness
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            shader = LinearGradient(
                tx, ty, hx, hy,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb((alpha * 0.7f).toInt(), Color.red(comet.tailColor), Color.green(comet.tailColor), Color.blue(comet.tailColor)),
                    Color.argb(alpha, Color.red(comet.headColor), Color.green(comet.headColor), Color.blue(comet.headColor))
                ),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawLine(tx, ty, hx, hy, tailPaint)

        val sRng = Random(comet.seed)
        val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }
        for (i in 0 until 6) {
            val backFrac = 0.15f + sRng.nextFloat() * 0.85f
            val perpX = -uy * ((sRng.nextFloat() - 0.5f) * 6.5f * sc)
            val perpY = ux * ((sRng.nextFloat() - 0.5f) * 6.5f * sc)
            val sx = hx - ux * actualTailLen * backFrac + perpX
            val sy = hy - uy * actualTailLen * backFrac + perpY + t * 3.5f * sc
            val sparkAlpha = (alpha * (1f - backFrac * 0.6f) * 0.85f).toInt().coerceIn(0, 255)
            sparkPaint.color = Color.argb(sparkAlpha, Color.red(comet.tailColor), Color.green(comet.tailColor), Color.blue(comet.tailColor))
            canvas.drawCircle(sx, sy, (0.9f + sRng.nextFloat() * 1.1f) * sc, sparkPaint)
        }

        canvas.drawCircle(
            hx, hy, (comet.thickness * 0.85f).coerceAtLeast(1.4f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
                color = Color.argb(alpha, 255, 255, 255)
            }
        )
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
}
