package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import android.os.SystemClock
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

    private data class BurstEvent(
        val eventIndex: Long,
        val startSec: Double,
        val durationSec: Double,
        val cxRatio: Float,
        val cyRatio: Float,
        val scaleFactor: Float,
        val style: ShellStyle,
        val primaryColor: Int,
        val secondaryColor: Int,
        val coreColor: Int,
        val particles: List<ParticleSpec>
    )

    private data class CometEvent(
        val eventIndex: Long,
        val startSec: Double,
        val durationSec: Double,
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
            primary = Color.rgb(255, 226, 112),
            secondary = Color.rgb(255, 114, 165),
            core = Color.rgb(255, 254, 245)
        ),
        Palette(
            primary = Color.rgb(132, 232, 255),
            secondary = Color.rgb(204, 148, 255),
            core = Color.rgb(250, 254, 255)
        ),
        Palette(
            primary = Color.rgb(255, 174, 92),
            secondary = Color.rgb(255, 242, 165),
            core = Color.rgb(255, 255, 248)
        ),
        Palette(
            primary = Color.rgb(255, 102, 134),
            secondary = Color.rgb(120, 250, 218),
            core = Color.rgb(255, 250, 252)
        )
    )

    private val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val willowSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val glintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    }
    private val willowPath = Path()

    private var cachedBitmap: Bitmap? = null

    private fun obtainBitmap(w: Int, h: Int): Bitmap {
        val current = cachedBitmap
        if (current != null && !current.isRecycled && current.width == w && current.height == h) {
            current.eraseColor(Color.TRANSPARENT)
            return current
        }
        current?.recycle()
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { cachedBitmap = it }
    }

    fun renderSparkleFrame(
        context: Context,
        aspectRatio: Float = 2.15f,
        phase: Float = 0.0f
    ): Bitmap {
        val h = 300
        val w = (h * aspectRatio).toInt().coerceIn(360, 780)
        val out = obtainBitmap(w, h)
        val canvas = Canvas(out)

        val nowSec = SystemClock.elapsedRealtime() / 1000.0 + (phase.toDouble() * 0.01)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val sc = (0.86f + tallFactor * 0.12f).coerceIn(0.86f, 0.98f)

        val swayRad = nowSec * 1.6
        val swayAngle = (sin(swayRad) * 6.0).toFloat()
        val swayShiftX = (cos(swayRad) * 2.6 * sc.toDouble()).toFloat()

        drawHangingLixiCard(
            canvas = canvas,
            anchorX = 44f * sc + swayShiftX,
            anchorY = h * 0.44f,
            angleDeg = swayAngle,
            sc = sc
        )
        drawHangingLixiCard(
            canvas = canvas,
            anchorX = w - 44f * sc - swayShiftX,
            anchorY = h * 0.44f,
            angleDeg = -swayAngle,
            sc = sc
        )

        val burstStepSec = 0.26
        val currentBurstIdx = floor(nowSec / burstStepSec).toLong()
        for (idx in (currentBurstIdx - 7L)..currentBurstIdx) {
            if (idx < 0L) continue
            val event = buildBurstEvent(idx, burstStepSec)
            if (nowSec >= event.startSec && nowSec <= event.startSec + event.durationSec) {
                val localT = ((nowSec - event.startSec) / event.durationSec).toFloat().coerceIn(0f, 1f)
                drawModernBurstEvent(canvas, w.toFloat(), h.toFloat(), sc, localT, event)
            }
        }

        val cometStepSec = 0.62
        val currentCometIdx = floor(nowSec / cometStepSec).toLong()
        for (cIdx in (currentCometIdx - 3L)..currentCometIdx) {
            if (cIdx < 0L) continue
            val cEvent = buildCometEvent(cIdx, cometStepSec, sc)
            if (nowSec >= cEvent.startSec && nowSec <= cEvent.startSec + cEvent.durationSec) {
                val localT = ((nowSec - cEvent.startSec) / cEvent.durationSec).toFloat().coerceIn(0f, 1f)
                drawModernCometEvent(canvas, sc, localT, cEvent)
            }
        }

        return out
    }

    private fun buildBurstEvent(index: Long, stepSec: Double): BurstEvent {
        val rng = Random(index * 73856093L + 19349663L + 83492791L)
        val jitterSec = rng.nextDouble() * 0.05
        val startSec = index.toDouble() * stepSec + jitterSec
        val durationSec = 1.65 + rng.nextDouble() * 0.35

        val sizeRoll = rng.nextFloat()
        val scaleFactor = when {
            sizeRoll < 0.28f -> 0.70f + rng.nextFloat() * 0.20f
            sizeRoll < 0.72f -> 0.92f + rng.nextFloat() * 0.28f
            else -> 1.22f + rng.nextFloat() * 0.34f
        }

        val cxRatio = when ((index % 3L).toInt()) {
            0 -> 0.16f + rng.nextFloat() * 0.22f
            1 -> 0.40f + rng.nextFloat() * 0.22f
            else -> 0.64f + rng.nextFloat() * 0.20f
        }
        val cyRatio = 0.12f + rng.nextFloat() * 0.22f
        val palette = modernPalettes[rng.nextInt(modernPalettes.size)]
        val style = ShellStyle.entries[rng.nextInt(ShellStyle.entries.size)]

        val particleCount = (48 * scaleFactor).toInt().coerceIn(32, 76)
        val particles = ArrayList<ParticleSpec>(particleCount)

        for (i in 0 until particleCount) {
            val baseAngle = (i.toDouble() / particleCount.toDouble()) * 2.0 * PI
            val jitter = (rng.nextFloat() - 0.5f) * 0.14
            val ang = baseAngle + jitter

            val isWillow = style == ShellStyle.WILLOW_CASCADE || (i % 2 == 0 && rng.nextFloat() < 0.65f)
            val isRingBoost = style == ShellStyle.DUAL_RING_STAR && i % 2 == 0

            val speed = (if (isRingBoost) 64f else if (isWillow) 48f else 54f) *
                (0.76f + rng.nextFloat() * 0.48f) * scaleFactor
            val drag = if (isWillow) 1.48f + rng.nextFloat() * 0.55f else 2.10f + rng.nextFloat() * 0.95f
            val gravity = if (isWillow) 58f + rng.nextFloat() * 24f else 36f + rng.nextFloat() * 18f
            val size = (if (isRingBoost) 2.3f else if (isWillow) 2.1f else 1.85f) *
                (0.82f + rng.nextFloat() * 0.55f)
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
                    hasStarGlint = i % 3 == 0, // Nhiều hạt kim tuyến nhấp nháy tia sáng hơn
                    isWillow = isWillow
                )
            )
        }

        return BurstEvent(
            eventIndex = index,
            startSec = startSec,
            durationSec = durationSec,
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

    private fun buildCometEvent(index: Long, stepSec: Double, sc: Float): CometEvent {
        val rng = Random(index * 54627819L + 10293847L + 29384756L)
        val startSec = index.toDouble() * stepSec + rng.nextDouble() * 0.12
        val durationSec = 0.95 + rng.nextDouble() * 0.35

        val sxRatio = 0.12f + rng.nextFloat() * 0.76f
        val syRatio = 0.06f + rng.nextFloat() * 0.20f

        val dirRoll = rng.nextFloat()
        val angleDeg = when {
            dirRoll < 0.45f -> 20.0 + rng.nextDouble() * 32.0
            dirRoll < 0.90f -> 128.0 + rng.nextDouble() * 32.0
            else -> -12.0 + rng.nextDouble() * 24.0
        }
        val angRad = angleDeg * PI / 180.0
        val travelDist = (52f + rng.nextFloat() * 68f) * sc
        val dx = (cos(angRad) * travelDist.toDouble()).toFloat()
        val dy = (sin(angRad) * travelDist.toDouble()).toFloat()
        val palette = modernPalettes[rng.nextInt(modernPalettes.size)]

        return CometEvent(
            eventIndex = index,
            startSec = startSec,
            durationSec = durationSec,
            startXRatio = sxRatio,
            startYRatio = syRatio,
            dx = dx,
            dy = dy,
            tailLength = (28f + rng.nextFloat() * 32f) * sc,
            thickness = (1.6f + rng.nextFloat() * 1.25f) * sc,
            headColor = palette.core,
            tailColor = palette.primary,
            accentColor = palette.secondary,
            seed = rng.nextLong()
        )
    }

    private fun drawModernBurstEvent(
        canvas: Canvas,
        w: Float,
        h: Float,
        sc: Float,
        t: Float,
        event: BurstEvent
    ) {
        val bx = w * event.cxRatio
        val by = h * event.cyRatio
        val launchStartY = h * 0.68f

        if (t < 0.17f) {
            val lt = t / 0.17f
            val easeOut = 1f - (1f - lt) * (1f - lt)
            val curY = launchStartY + (by - launchStartY) * easeOut
            val tailLen = 30f * sc * event.scaleFactor * lt

            streakPaint.strokeWidth = 3.0f * sc
            streakPaint.shader = LinearGradient(
                bx, curY + tailLen, bx, curY,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(150, Color.red(event.primaryColor), Color.green(event.primaryColor), Color.blue(event.primaryColor)),
                    Color.argb(255, 255, 253, 245)
                ),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawLine(bx, curY + tailLen, bx, curY, streakPaint)
            streakPaint.shader = null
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

        val outerHaloRadius = (54f * sc * event.scaleFactor * (0.35f + 0.75f * easeExpand)).coerceAtLeast(10f)
        glowPaint.shader = RadialGradient(
            bx, by, outerHaloRadius,
            intArrayOf(
                Color.argb((masterAlpha * 0.72f).toInt(), 255, 254, 246),
                Color.argb((masterAlpha * 0.38f).toInt(), Color.red(event.primaryColor), Color.green(event.primaryColor), Color.blue(event.primaryColor)),
                Color.argb((masterAlpha * 0.18f).toInt(), Color.red(event.secondaryColor), Color.green(event.secondaryColor), Color.blue(event.secondaryColor)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.28f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(bx, by, outerHaloRadius, glowPaint)

        val driftGlowY = by + simTime * 8f * sc
        val driftGlowR = (38f * sc * event.scaleFactor * (0.4f + 0.6f * easeExpand)).coerceAtLeast(8f)
        glowPaint.shader = RadialGradient(
            bx, driftGlowY, driftGlowR,
            intArrayOf(
                Color.argb((masterAlpha * 0.30f).toInt(), Color.red(event.primaryColor), Color.green(event.primaryColor), Color.blue(event.primaryColor)),
                Color.argb((masterAlpha * 0.12f).toInt(), Color.red(event.secondaryColor), Color.green(event.secondaryColor), Color.blue(event.secondaryColor)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(bx, driftGlowY, driftGlowR, glowPaint)
        glowPaint.shader = null

        if (simTime < 0.58f) {
            val ringT = simTime / 0.58f
            val ringRadius = (12f + 40f * event.scaleFactor * ringT) * sc
            val ringAlpha = ((1f - ringT) * masterAlpha * 0.55f).toInt().coerceIn(0, 255)
            if (ringAlpha > 4) {
                ringPaint.strokeWidth = (1.6f * (1f - ringT * 0.55f) * sc).coerceAtLeast(0.7f)
                ringPaint.color = Color.argb(
                    ringAlpha,
                    Color.red(event.secondaryColor),
                    Color.green(event.secondaryColor),
                    Color.blue(event.secondaryColor)
                )
                canvas.drawCircle(bx, by, ringRadius, ringPaint)
            }
        }

        for (pt in event.particles) {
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

            // Nhịp nhấp nháy kim tuyến sáng gắt hơn trên đỉnh sóng
            val rawWave = sin(simTime * 22.0 + pt.twinklePhase.toDouble()).toFloat()
            val twinkle = (0.72f + 0.28f * rawWave).coerceIn(0.4f, 1.0f)
            val pAlpha = (masterAlpha * twinkle).toInt().coerceIn(0, 255)
            if (pAlpha <= 4) continue

            val blend = (simTime / 1.35f).coerceIn(0f, 1f)
            val c1 = pt.primaryColor
            val c2 = pt.secondaryColor
            val r = (Color.red(c1) * (1f - blend) + Color.red(c2) * blend).toInt().coerceIn(0, 255)
            val g = (Color.green(c1) * (1f - blend) + Color.green(c2) * blend).toInt().coerceIn(0, 255)
            val b = (Color.blue(c1) * (1f - blend) + Color.blue(c2) * blend).toInt().coerceIn(0, 255)

            val mainWidth = (pt.size * (if (pt.isWillow) 1.25f else 1.0f) * sc).coerceAtLeast(0.85f)
            streakPaint.strokeWidth = mainWidth
            streakPaint.shader = LinearGradient(
                prevX, prevY, px, py,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb((pAlpha * 0.88f).toInt(), r, g, b),
                    Color.argb(pAlpha, 255, 255, 250)
                ),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawLine(prevX, prevY, px, py, streakPaint)
            streakPaint.shader = null

            if (pt.isWillow && simTime > 0.12f) {
                val tailDrop = (7f + 13f * simTime) * sc
                val curveX = px + curVx * 0.08f
                val curveY = py + tailDrop * 0.55f
                val endWillowX = px + curVx * 0.14f
                val endWillowY = py + tailDrop

                willowPath.reset()
                willowPath.moveTo(px, py)
                willowPath.quadTo(curveX, curveY, endWillowX, endWillowY)
                willowSubPaint.color = Color.argb((pAlpha * 0.64f).toInt(), r, g, b)
                willowSubPaint.strokeWidth = (mainWidth * 0.68f).coerceAtLeast(0.65f)
                canvas.drawPath(willowPath, willowSubPaint)
            }

            // Hạt kim tuyến sáng trắng rực ở đầu tia
            val dotR = (pt.size * 0.76f * sc).coerceAtLeast(1.15f)
            val sparkleHeadAlpha = (pAlpha * 1.15f).toInt().coerceIn(0, 255)
            headPaint.color = Color.argb(sparkleHeadAlpha, 255, 255, 252)
            canvas.drawCircle(px, py, dotR, headPaint)

            // Hạt kim tuyến phụ rụng nhẹ quanh hạt chính cho độ lấp lánh dày hơn
            if (pt.hasStarGlint) {
                val glitterR = (dotR * 0.68f).coerceAtLeast(0.8f)
                headPaint.color = Color.argb((pAlpha * 0.92f).toInt(), r, g, b)
                canvas.drawCircle(px - curVx * 0.06f, py + 2.5f * sc, glitterR, headPaint)
            }

            // Tia lấp lánh 4 cánh chéo sáng rõ hơn
            if (pt.hasStarGlint && rawWave > 0.15f) {
                val boost = ((rawWave - 0.15f) / 0.85f).coerceIn(0.25f, 1.0f)
                val arm = (5.4f * sc * boost).coerceAtLeast(1.6f)
                glintPaint.color = Color.argb((pAlpha * 0.96f).toInt(), 255, 255, 250)
                glintPaint.strokeWidth = (1.25f * sc).coerceAtLeast(0.75f)
                canvas.drawLine(px - arm, py - arm, px + arm, py + arm, glintPaint)
                canvas.drawLine(px - arm, py + arm, px + arm, py - arm, glintPaint)

                // Tia ngang/dọc mảnh tạo hiệu ứng kim tuyến 8 tia khi đạt đỉnh sáng
                if (rawWave > 0.65f) {
                    val subArm = arm * 0.75f
                    glintPaint.color = Color.argb((pAlpha * 0.85f).toInt(), r, g, b)
                    glintPaint.strokeWidth = (0.95f * sc).coerceAtLeast(0.6f)
                    canvas.drawLine(px - subArm, py, px + subArm, py, glintPaint)
                    canvas.drawLine(px, py - subArm, px, py + subArm, glintPaint)
                }
            }
        }
    }

    private fun drawModernCometEvent(
        canvas: Canvas,
        sc: Float,
        t: Float,
        comet: CometEvent
    ) {
        val headProgress = 1f - (1f - t) * (1f - t)
        val tailShrink = ((t - 0.15f) / 0.85f).coerceIn(0f, 1f).let { it * it }

        val originX = canvas.width * comet.startXRatio
        val originY = canvas.height * comet.startYRatio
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

        val glowR = (14f + comet.thickness * 3.4f).coerceAtLeast(8f)
        glowPaint.shader = RadialGradient(
            hx, hy, glowR,
            intArrayOf(
                Color.argb((alpha * 0.85f).toInt(), 255, 255, 255),
                Color.argb((alpha * 0.40f).toInt(), Color.red(comet.tailColor), Color.green(comet.tailColor), Color.blue(comet.tailColor)),
                Color.argb((alpha * 0.16f).toInt(), Color.red(comet.accentColor), Color.green(comet.accentColor), Color.blue(comet.accentColor)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.38f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(hx, hy, glowR, glowPaint)
        glowPaint.shader = null

        streakPaint.strokeWidth = comet.thickness * 1.15f
        streakPaint.shader = LinearGradient(
            tx, ty, hx, hy,
            intArrayOf(
                Color.TRANSPARENT,
                Color.argb((alpha * 0.52f).toInt(), Color.red(comet.accentColor), Color.green(comet.accentColor), Color.blue(comet.accentColor)),
                Color.argb((alpha * 0.88f).toInt(), Color.red(comet.tailColor), Color.green(comet.tailColor), Color.blue(comet.tailColor)),
                Color.argb(alpha, Color.red(comet.headColor), Color.green(comet.headColor), Color.blue(comet.headColor))
            ),
            floatArrayOf(0f, 0.35f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawLine(tx, ty, hx, hy, streakPaint)
        streakPaint.shader = null

        // Hạt kim tuyến sáng lấp lánh rải dọc đuôi sao chổi
        val sRng = Random(comet.seed)
        for (i in 0 until 10) {
            val backFrac = 0.10f + sRng.nextFloat() * 0.90f
            val perpX = -uy * ((sRng.nextFloat() - 0.5f) * 8f * sc)
            val perpY = ux * ((sRng.nextFloat() - 0.5f) * 8f * sc)
            val sx = hx - ux * actualTailLen * backFrac + perpX
            val sy = hy - uy * actualTailLen * backFrac + perpY + t * 3.5f * sc
            val sparkAlpha = (alpha * (1f - backFrac * 0.45f)).toInt().coerceIn(0, 255)
            val useWhiteCore = i % 3 == 0
            if (useWhiteCore) {
                headPaint.color = Color.argb(sparkAlpha, 255, 255, 252)
            } else {
                val col = if (i % 2 == 0) comet.tailColor else comet.accentColor
                headPaint.color = Color.argb(sparkAlpha, Color.red(col), Color.green(col), Color.blue(col))
            }
            canvas.drawCircle(sx, sy, (1.15f + sRng.nextFloat() * 1.35f) * sc, headPaint)
        }

        headPaint.color = Color.argb(alpha, 255, 255, 255)
        canvas.drawCircle(hx, hy, (comet.thickness * 1.0f).coerceAtLeast(1.6f), headPaint)
    }

    private fun drawHangingLixiCard(
        canvas: Canvas,
        anchorX: Float,
        anchorY: Float,
        angleDeg: Float,
        sc: Float
    ) {
        val cardW = 38f * sc
        val cardH = 50f * sc
        val cordLen = 10f * sc

        canvas.save()
        canvas.translate(anchorX, anchorY)
        canvas.rotate(angleDeg)

        canvas.drawLine(
            0f, 0f, 0f, cordLen,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(220, 253, 224, 71)
                strokeWidth = 1.5f * sc
                strokeCap = Paint.Cap.ROUND
            }
        )

        val rect = RectF(-cardW * 0.5f, cordLen, cardW * 0.5f, cordLen + cardH)
        val r = 5.5f * sc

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
                strokeWidth = 2.2f * sc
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
                strokeWidth = 1.6f * sc
            }
        )

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 249, 195)
            textSize = 14f * sc
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(3.5f * sc, 0f, 1.5f * sc, Color.argb(180, 69, 10, 10))
        }
        canvas.drawText("TẾT", 0f, cordLen + cardH * 0.67f, textPaint)

        canvas.restore()
    }
}
