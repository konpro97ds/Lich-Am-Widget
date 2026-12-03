package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

object TetSparkleOverlayRenderer {

    private enum class ShellStyle {
        PEONY_GLINT,
        WILLOW_CASCADE,
        DUAL_RING_STAR
    }

    private data class ParticleSpec(
        val angleRad: Double,
        val speed: Float,
        val drag: Float,
        val gravity: Float,
        val size: Float,
        val streakFactor: Float,
        val primaryColor: Int,
        val secondaryColor: Int,
        val twinklePhase: Float,
        val hasStarGlint: Boolean,
        val isWillow: Boolean
    )

    private data class BurstSlot(
        val startP: Double,
        val endP: Double,
        val cxRatio: Float,
        val cyRatio: Float,
        val scaleFactor: Float,
        val style: ShellStyle,
        val primaryColor: Int,
        val secondaryColor: Int,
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
        val accentColor: Int,
        val seed: Long
    )

    private data class Palette(
        val primary: Int,
        val secondary: Int,
        val core: Int
    )

    private val modernPalettes = listOf(
        Palette(
            primary = Color.rgb(255, 223, 107),   // Vàng champagne hiện đại
            secondary = Color.rgb(255, 107, 157), // Hồng san hô rực
            core = Color.rgb(255, 252, 240)
        ),
        Palette(
            primary = Color.rgb(125, 227, 255),   // Ngọc lam ánh sáng
            secondary = Color.rgb(196, 138, 255), // Tím oải hương
            core = Color.rgb(245, 252, 255)
        ),
        Palette(
            primary = Color.rgb(255, 166, 86),    // Cam hổ phách
            secondary = Color.rgb(255, 238, 153), // Vàng kem
            core = Color.rgb(255, 254, 245)
        ),
        Palette(
            primary = Color.rgb(255, 94, 126),    // Đỏ hồng lễ hội
            secondary = Color.rgb(110, 247, 212), // Xanh bạc hà sáng
            core = Color.rgb(255, 248, 250)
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

        val p = if (phase.isNaN() || phase.isInfinite()) 0.0 else phase.toDouble().coerceAtLeast(0.0)
        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val sc = (0.90f + tallFactor * 0.12f).coerceIn(0.90f, 1.02f)

        // Bao lì xì đỏ-vàng chữ TẾT 2 bên đung đưa nhẹ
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

        // Các đợt pháo hoa đa phong cách nối tiếp vô tận
        val burstLaneCount = 6
        for (lane in 0 until burstLaneCount) {
            val slot = getActiveBurstSlot(p, lane)
            drawModernBurstSlot(canvas, w.toFloat(), h.toFloat(), sc, p, slot)
        }

        // Các vệt sao chổi lướt chéo / ngang kèm ánh sáng lấp lánh nối tiếp vô tận
        val cometLaneCount = 4
        for (cLane in 0 until cometLaneCount) {
            val cSlot = getActiveCometSlot(p, cLane, w.toFloat(), h.toFloat(), sc)
            drawModernCometSlot(canvas, w.toFloat(), h.toFloat(), sc, p, cSlot)
        }

        return out
    }

    private fun getActiveBurstSlot(p: Double, lane: Int): BurstSlot {
        val baseStep = 0.21
        val laneOffset = lane * 0.035
        val shifted = (p + laneOffset).coerceAtLeast(0.0)
        val rawIndex = floor(shifted / baseStep).toLong()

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
        val startP = (index.toDouble() * baseStep - laneOffset) + (rng.nextFloat() * 0.035)
        val durationP = 0.26 + rng.nextFloat() * 0.15
        val endP = startP + durationP

        val sizeRoll = rng.nextFloat()
        val scaleFactor = when {
            sizeRoll < 0.28f -> 0.68f + rng.nextFloat() * 0.20f
            sizeRoll < 0.72f -> 0.92f + rng.nextFloat() * 0.28f
            else -> 1.22f + rng.nextFloat() * 0.34f
        }

        val cxRatio = 0.15f + rng.nextFloat() * 0.70f
        val cyRatio = 0.11f + rng.nextFloat() * 0.23f
        val palette = modernPalettes[rng.nextInt(modernPalettes.size)]
        val style = ShellStyle.entries[rng.nextInt(ShellStyle.entries.size)]

        // Tăng mật độ hạt để chùm nổ và vệt liễu dày dặn hơn
        val particleCount = (48 * scaleFactor).toInt().coerceIn(32, 76)
        val particles = ArrayList<ParticleSpec>(particleCount)

        for (i in 0 until particleCount) {
            val baseAngle = (i.toDouble() / particleCount.toDouble()) * 2.0 * PI
            val jitter = (rng.nextFloat() - 0.5f) * 0.14
            val ang = baseAngle + jitter

            // Tỷ lệ vệt liễu cao hơn hẳn để rủ xuống dày mượt
            val isWillow = style == ShellStyle.WILLOW_CASCADE || (i % 2 == 0 && rng.nextFloat() < 0.65f)
            val isRingBoost = style == ShellStyle.DUAL_RING_STAR && i % 2 == 0

            val speed = (if (isRingBoost) 78f else if (isWillow) 60f else 66f) *
                (0.76f + rng.nextFloat() * 0.48f) * scaleFactor
            val drag = if (isWillow) 1.48f + rng.nextFloat() * 0.55f else 2.10f + rng.nextFloat() * 0.95f
            val gravity = if (isWillow) 72f + rng.nextFloat() * 28f else 44f + rng.nextFloat() * 22f
            val size = (if (isRingBoost) 2.4f else if (isWillow) 2.15f else 1.9f) *
                (0.80f + rng.nextFloat() * 0.58f)
            val streakFactor = if (isWillow) 0.30f + rng.nextFloat() * 0.14f else 0.16f + rng.nextFloat() * 0.11f

            particles.add(
                ParticleSpec(
                    angleRad = ang,
                    speed = speed,
                    drag = drag,
                    gravity = gravity,
                    size = size,
                    streakFactor = streakFactor,
                    primaryColor = palette.primary,
                    secondaryColor = palette.secondary,
                    twinklePhase = rng.nextFloat() * 6.28f,
                    hasStarGlint = i % 5 == 0,
                    isWillow = isWillow
                )
            )
        }

        return BurstSlot(
            startP = startP,
            endP = endP,
            cxRatio = cxRatio,
            cyRatio = cyRatio,
            scaleFactor = scaleFactor,
            style = style,
            primaryColor = palette.primary,
            secondaryColor = palette.secondary,
            coreColor = palette.core,
            particles = particles
        )
    }

    private fun getActiveCometSlot(p: Double, lane: Int, w: Float, h: Float, sc: Float): CometSlot {
        val baseStep = 0.32
        val laneOffset = lane * 0.08
        val shifted = (p + laneOffset).coerceAtLeast(0.0)
        val idx = floor(shifted / baseStep).toLong()
        val rng = Random(idx * 54627819L + lane * 10293847L + 29384756L)

        val startP = (idx.toDouble() * baseStep - laneOffset) + (rng.nextFloat() * 0.05)
        val spanP = 0.14 + rng.nextFloat() * 0.10
        val endP = startP + spanP

        val sxRatio = 0.12f + rng.nextFloat() * 0.76f
        val syRatio = 0.05f + rng.nextFloat() * 0.22f

        val dirRoll = rng.nextFloat()
        val angleDeg = when {
            dirRoll < 0.45f -> 20.0 + rng.nextDouble() * 32.0
            dirRoll < 0.90f -> 128.0 + rng.nextDouble() * 32.0
            else -> -12.0 + rng.nextDouble() * 24.0
        }
        val angRad = angleDeg * PI / 180.0
        val travelDist = (62f + rng.nextFloat() * 82f) * sc
        val dx = (cos(angRad) * travelDist.toDouble()).toFloat()
        val dy = (sin(angRad) * travelDist.toDouble()).toFloat()
        val palette = modernPalettes[rng.nextInt(modernPalettes.size)]

        return CometSlot(
            startP = startP,
            endP = endP,
            startXRatio = sxRatio,
            startYRatio = syRatio,
            dx = dx,
            dy = dy,
            tailLength = (32f + rng.nextFloat() * 38f) * sc,
            thickness = (1.75f + rng.nextFloat() * 1.4f) * sc,
            headColor = palette.core,
            tailColor = palette.primary,
            accentColor = palette.secondary,
            seed = rng.nextLong()
        )
    }

    private fun drawModernBurstSlot(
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

        if (t < 0.17f) {
            val lt = t / 0.17f
            val easeOut = 1f - (1f - lt) * (1f - lt)
            val curY = launchStartY + (by - launchStartY) * easeOut
            val tailLen = 38f * sc * slot.scaleFactor * lt

            val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = 3.4f * sc
                strokeCap = Paint.Cap.ROUND
                xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
                shader = LinearGradient(
                    bx, curY + tailLen, bx, curY,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb(150, Color.red(slot.primaryColor), Color.green(slot.primaryColor), Color.blue(slot.primaryColor)),
                        Color.argb(255, 255, 253, 245)
                    ),
                    floatArrayOf(0f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawLine(bx, curY + tailLen, bx, curY, trailPaint)
            return
        }

        val simTime = ((t - 0.17f) / 0.83f) * 1.50f
        val fadeAlpha = when {
            simTime < 0.14f -> simTime / 0.14f
            else -> ((1.50f - simTime) / 1.36f).coerceIn(0f, 1f)
        }
        val masterAlpha = (fadeAlpha * fadeAlpha * 255f).toInt().coerceIn(0, 255)
        if (masterAlpha <= 3) return

        val progressRatio = (simTime / 0.65f).coerceIn(0f, 1f)
        val easeExpand = 1f - (1f - progressRatio) * (1f - progressRatio)

        // 1. Quầng sáng hào quang tỏa rộng đa lớp (cộng sáng mịn & rực hơn)
        val outerHaloRadius = (64f * sc * slot.scaleFactor * (0.35f + 0.75f * easeExpand)).coerceAtLeast(12f)
        val outerHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            shader = RadialGradient(
                bx, by, outerHaloRadius,
                intArrayOf(
                    Color.argb((masterAlpha * 0.68f).toInt(), 255, 253, 242),
                    Color.argb((masterAlpha * 0.36f).toInt(), Color.red(slot.primaryColor), Color.green(slot.primaryColor), Color.blue(slot.primaryColor)),
                    Color.argb((masterAlpha * 0.18f).toInt(), Color.red(slot.secondaryColor), Color.green(slot.secondaryColor), Color.blue(slot.secondaryColor)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.28f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(bx, by, outerHaloRadius, outerHaloPaint)

        // Lớp hào quang thứ hai hơi lệch xuống theo hướng vệt liễu rủ
        val driftGlowY = by + simTime * 10f * sc
        val driftGlowR = (44f * sc * slot.scaleFactor * (0.4f + 0.6f * easeExpand)).coerceAtLeast(8f)
        val driftGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            shader = RadialGradient(
                bx, driftGlowY, driftGlowR,
                intArrayOf(
                    Color.argb((masterAlpha * 0.28f).toInt(), Color.red(slot.primaryColor), Color.green(slot.primaryColor), Color.blue(slot.primaryColor)),
                    Color.argb((masterAlpha * 0.10f).toInt(), Color.red(slot.secondaryColor), Color.green(slot.secondaryColor), Color.blue(slot.secondaryColor)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(bx, driftGlowY, driftGlowR, driftGlowPaint)

        // 2. Vòng sáng xung kích mảnh lan tỏa khi pháo vừa bung
        if (simTime < 0.58f) {
            val ringT = simTime / 0.58f
            val ringRadius = (14f + 50f * slot.scaleFactor * ringT) * sc
            val ringAlpha = ((1f - ringT) * masterAlpha * 0.52f).toInt().coerceIn(0, 255)
            if (ringAlpha > 4) {
                canvas.drawCircle(
                    bx, by, ringRadius,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = (1.8f * (1f - ringT * 0.55f) * sc).coerceAtLeast(0.7f)
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
                        color = Color.argb(
                            ringAlpha,
                            Color.red(slot.secondaryColor),
                            Color.green(slot.secondaryColor),
                            Color.blue(slot.secondaryColor)
                        )
                    }
                )
            }
        }

        // 3. Vệt liễu dày + tia lửa + ngôi sao 4 cánh lấp lánh
        val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }
        val willowSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }
        val glintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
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
            val streakScale = if (pt.isWillow) pt.streakFactor * 1.75f else pt.streakFactor
            val prevX = px - curVx * streakScale
            val prevY = py - curVy * streakScale

            val twinkle = 0.65f + 0.35f * sin(simTime * 18.0 + pt.twinklePhase.toDouble()).toFloat()
            val pAlpha = (masterAlpha * twinkle).toInt().coerceIn(0, 255)
            if (pAlpha <= 4) continue

            val blend = (simTime / 1.35f).coerceIn(0f, 1f)
            val c1 = pt.primaryColor
            val c2 = pt.secondaryColor
            val r = (Color.red(c1) * (1f - blend) + Color.red(c2) * blend).toInt().coerceIn(0, 255)
            val g = (Color.green(c1) * (1f - blend) + Color.green(c2) * blend).toInt().coerceIn(0, 255)
            val b = (Color.blue(c1) * (1f - blend) + Color.blue(c2) * blend).toInt().coerceIn(0, 255)

            val mainWidth = (pt.size * (if (pt.isWillow) 1.25f else 1.0f) * sc).coerceAtLeast(0.9f)
            streakPaint.strokeWidth = mainWidth
            streakPaint.shader = LinearGradient(
                prevX, prevY, px, py,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb((pAlpha * 0.85f).toInt(), r, g, b),
                    Color.argb(pAlpha, 255, 253, 245)
                ),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawLine(prevX, prevY, px, py, streakPaint)

            // Vệt liễu phụ cong rủ mảnh nối tiếp để chùm liễu dày & mượt hơn
            if (pt.isWillow && simTime > 0.12f) {
                val tailDrop = (9f + 16f * simTime) * sc
                val curveX = px + curVx * 0.08f
                val curveY = py + tailDrop * 0.55f
                val endWillowX = px + curVx * 0.14f
                val endWillowY = py + tailDrop

                val willowPath = Path().apply {
                    moveTo(px, py)
                    quadTo(curveX, curveY, endWillowX, endWillowY)
                }
                willowSubPaint.color = Color.argb((pAlpha * 0.58f).toInt(), r, g, b)
                willowSubPaint.strokeWidth = (mainWidth * 0.65f).coerceAtLeast(0.65f)
                canvas.drawPath(willowPath, willowSubPaint)
            }

            val dotR = (pt.size * 0.65f * sc).coerceAtLeast(1.0f)
            headPaint.color = Color.argb(pAlpha, 255, 253, 245)
            canvas.drawCircle(px, py, dotR, headPaint)

            if (pt.hasStarGlint && twinkle > 0.72f) {
                val arm = (4.5f * sc * ((twinkle - 0.72f) / 0.28f)).coerceAtLeast(1.3f)
                glintPaint.color = Color.argb((pAlpha * 0.82f).toInt(), r, g, b)
                glintPaint.strokeWidth = (1.0f * sc).coerceAtLeast(0.65f)
                canvas.drawLine(px - arm, py - arm, px + arm, py + arm, glintPaint)
                canvas.drawLine(px - arm, py + arm, px + arm, py - arm, glintPaint)
            }
        }
    }

    private fun drawModernCometSlot(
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
        val tailShrink = ((t - 0.15f) / 0.85f).coerceIn(0f, 1f).let { it * it }

        val originX = w * comet.startXRatio
        val originY = h * comet.startYRatio
        val hx = originX + comet.dx * headProgress
        val hy = originY + comet.dy * headProgress

        val dist = hypot(comet.dx.toDouble(), comet.dy.toDouble()).toFloat().coerceAtLeast(1f)
        val ux = comet.dx / dist
        val uy = comet.dy / dist

        val actualTailLen = comet.tailLength * (1f - tailShrink * 0.55f)
        val tx = hx - ux * actualTailLen
        val ty = hy - uy * actualTailLen

        val fade = when {
            t < 0.14f -> t / 0.14f
            else -> ((1f - t) / 0.86f).coerceIn(0f, 1f)
        }
        val alpha = (fade * 255f).toInt().coerceIn(0, 255)
        if (alpha <= 4) return

        val glowR = (15f + comet.thickness * 3.6f).coerceAtLeast(8f)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            shader = RadialGradient(
                hx, hy, glowR,
                intArrayOf(
                    Color.argb((alpha * 0.78f).toInt(), 255, 255, 255),
                    Color.argb((alpha * 0.36f).toInt(), Color.red(comet.tailColor), Color.green(comet.tailColor), Color.blue(comet.tailColor)),
                    Color.argb((alpha * 0.14f).toInt(), Color.red(comet.accentColor), Color.green(comet.accentColor), Color.blue(comet.accentColor)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.38f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(hx, hy, glowR, glowPaint)

        val tailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = comet.thickness * 1.15f
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            shader = LinearGradient(
                tx, ty, hx, hy,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb((alpha * 0.48f).toInt(), Color.red(comet.accentColor), Color.green(comet.accentColor), Color.blue(comet.accentColor)),
                    Color.argb((alpha * 0.84f).toInt(), Color.red(comet.tailColor), Color.green(comet.tailColor), Color.blue(comet.tailColor)),
                    Color.argb(alpha, Color.red(comet.headColor), Color.green(comet.headColor), Color.blue(comet.headColor))
                ),
                floatArrayOf(0f, 0.35f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawLine(tx, ty, hx, hy, tailPaint)

        val sRng = Random(comet.seed)
        val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        }
        for (i in 0 until 9) {
            val backFrac = 0.12f + sRng.nextFloat() * 0.88f
            val perpX = -uy * ((sRng.nextFloat() - 0.5f) * 8f * sc)
            val perpY = ux * ((sRng.nextFloat() - 0.5f) * 8f * sc)
            val sx = hx - ux * actualTailLen * backFrac + perpX
            val sy = hy - uy * actualTailLen * backFrac + perpY + t * 4f * sc
            val sparkAlpha = (alpha * (1f - backFrac * 0.55f) * 0.88f).toInt().coerceIn(0, 255)
            val col = if (i % 2 == 0) comet.tailColor else comet.accentColor
            sparkPaint.color = Color.argb(sparkAlpha, Color.red(col), Color.green(col), Color.blue(col))
            canvas.drawCircle(sx, sy, (1.0f + sRng.nextFloat() * 1.3f) * sc, sparkPaint)
        }

        canvas.drawCircle(
            hx, hy, (comet.thickness * 0.95f).coerceAtLeast(1.6f),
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
