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

    private enum class BurstPattern {
        CHRYSANTHEMUM,
        GOLDEN_WILLOW,
        CROWN_GLITTER
    }

    private data class RaySpec(
        val angleRad: Double,
        val speed: Float,
        val drag: Float,
        val gravity: Float,
        val strokeWidth: Float,
        val tailRatio: Float,
        val isWillow: Boolean,
        val primaryColor: Int,
        val secondaryColor: Int
    )

    private data class GlitterSpec(
        val angleRad: Double,
        val distScale: Float,
        val speed: Float,
        val gravity: Float,
        val baseSize: Float,
        val blinkSpeed: Float,
        val blinkPhase: Float,
        val color: Int
    )

    private data class BurstShell(
        val id: Long,
        val startSec: Double,
        val durationSec: Double,
        val cxRatio: Float,
        val cyRatio: Float,
        val scale: Float,
        val pattern: BurstPattern,
        val primaryColor: Int,
        val secondaryColor: Int,
        val rays: List<RaySpec>,
        val glitters: List<GlitterSpec>
    )

    private data class MeteorStreak(
        val id: Long,
        val startSec: Double,
        val durationSec: Double,
        val startXRatio: Float,
        val startYRatio: Float,
        val dx: Float,
        val dy: Float,
        val tailLen: Float,
        val width: Float,
        val primaryColor: Int,
        val secondaryColor: Int,
        val seed: Long
    )

    private data class Palette(
        val primary: Int,
        val secondary: Int
    )

    private val palettes = listOf(
        Palette(Color.rgb(255, 215, 64), Color.rgb(255, 79, 139)),   // Vàng kim + Hồng cánh sen
        Palette(Color.rgb(79, 224, 255), Color.rgb(186, 104, 255)),  // Xanh ngọc + Tím sáng
        Palette(Color.rgb(255, 138, 56), Color.rgb(255, 236, 110)),  // Cam rực + Vàng sáng
        Palette(Color.rgb(255, 68, 110), Color.rgb(64, 245, 195))    // Đỏ hồng + Xanh ngọc bích
    )

    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val glitterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val glintRayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val curvePath = Path()
    private val diamondPath = Path()

    private var cachedBitmap: Bitmap? = null

    private fun obtainBitmap(w: Int, h: Int): Bitmap {
        val cur = cachedBitmap
        if (cur != null && !cur.isRecycled && cur.width == w && cur.height == h) {
            cur.eraseColor(Color.TRANSPARENT)
            return cur
        }
        cur?.recycle()
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { cachedBitmap = it }
    }

    fun renderSparkleFrame(
        context: Context,
        aspectRatio: Float = 2.15f,
        phase: Float = 0.0f
    ): Bitmap {
        val h = 440
        val w = (h * aspectRatio).toInt().coerceIn(520, 1080)
        val out = obtainBitmap(w, h)
        val canvas = Canvas(out)

        val nowSec = SystemClock.elapsedRealtime() / 1000.0 + (phase.toDouble() * 0.01)
        val sc = (0.96f + ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f) * 0.14f).coerceIn(0.96f, 1.18f)

        // Bao lì xì 2 bên đung đưa nhẹ
        val swayRad = nowSec * 1.7
        val swayDeg = (sin(swayRad) * 6.0).toFloat()
        val swayX = (cos(swayRad) * 2.8 * sc).toFloat()

        drawHangingLixi(canvas, 54f * sc + swayX, h * 0.43f, swayDeg, sc)
        drawHangingLixi(canvas, w - 54f * sc - swayX, h * 0.43f, -swayDeg, sc)

        // Cụm pháo hoa nổ nối tiếp liên tục: cứ 0.36s 1 cụm, mỗi cụm sống 1.85s -> luôn có ~4-5 chùm ở các pha khác nhau
        val burstStep = 0.36
        val curBurstIdx = floor(nowSec / burstStep).toLong()
        for (idx in (curBurstIdx - 6L)..curBurstIdx) {
            if (idx < 0L) continue
            val shell = buildBurstShell(idx, burstStep)
            if (nowSec >= shell.startSec && nowSec <= shell.startSec + shell.durationSec) {
                val t = ((nowSec - shell.startSec) / shell.durationSec).toFloat().coerceIn(0f, 1f)
                drawBurstShell(canvas, w.toFloat(), h.toFloat(), sc, t, shell)
            }
        }

        // Sao băng lướt chéo kèm bụi kim tuyến
        val meteorStep = 0.65
        val curMeteorIdx = floor(nowSec / meteorStep).toLong()
        for (mIdx in (curMeteorIdx - 3L)..curMeteorIdx) {
            if (mIdx < 0L) continue
            val meteor = buildMeteor(mIdx, meteorStep, sc)
            if (nowSec >= meteor.startSec && nowSec <= meteor.startSec + meteor.durationSec) {
                val t = ((nowSec - meteor.startSec) / meteor.durationSec).toFloat().coerceIn(0f, 1f)
                drawMeteor(canvas, w.toFloat(), h.toFloat(), sc, t, meteor)
            }
        }

        return out
    }

    private fun buildBurstShell(index: Long, stepSec: Double): BurstShell {
        val rng = Random(index * 88237713L + 41928371L + 13L)
        val startSec = index.toDouble() * stepSec
        val durationSec = 1.75 + rng.nextDouble() * 0.30
        val scale = 0.88f + rng.nextFloat() * 0.42f

        // Phân bổ đều khắp chiều ngang để không chụm một góc
        val cxRatio = when ((index % 4L).toInt()) {
            0 -> 0.16f + rng.nextFloat() * 0.16f
            1 -> 0.36f + rng.nextFloat() * 0.14f
            2 -> 0.52f + rng.nextFloat() * 0.14f
            else -> 0.68f + rng.nextFloat() * 0.16f
        }
        val cyRatio = 0.12f + rng.nextFloat() * 0.22f
        val palette = palettes[rng.nextInt(palettes.size)]
        val pattern = BurstPattern.entries[rng.nextInt(BurstPattern.entries.size)]

        val rayCount = 36
        val rays = ArrayList<RaySpec>(rayCount)
        for (i in 0 until rayCount) {
            val ang = (i.toDouble() / rayCount.toDouble()) * 2.0 * PI + (rng.nextFloat() - 0.5f) * 0.10
            val isWillow = pattern == BurstPattern.GOLDEN_WILLOW || (i % 2 == 0)
            val speed = (if (isWillow) 64f else 82f) * (0.78f + rng.nextFloat() * 0.42f) * scale
            val drag = if (isWillow) 1.35f else 1.95f
            val gravity = if (isWillow) 78f else 46f
            val strokeW = (if (isWillow) 2.5f else 2.1f) * (0.85f + rng.nextFloat() * 0.4f) * scale
            val tailRatio = if (isWillow) 0.36f else 0.24f

            rays.add(
                RaySpec(
                    angleRad = ang,
                    speed = speed,
                    drag = drag,
                    gravity = gravity,
                    strokeWidth = strokeW,
                    tailRatio = tailRatio,
                    isWillow = isWillow,
                    primaryColor = palette.primary,
                    secondaryColor = palette.secondary
                )
            )
        }

        // Tạo dày đặc các hạt kim tuyến lấp lánh xung quanh hoa nở
        val glitterCount = 42
        val glitters = ArrayList<GlitterSpec>(glitterCount)
        for (g in 0 until glitterCount) {
            val ang = (g.toDouble() / glitterCount.toDouble()) * 2.0 * PI + (rng.nextFloat() - 0.5f) * 0.25
            val distScale = 0.55f + rng.nextFloat() * 0.75f
            val speed = (52f + rng.nextFloat() * 58f) * distScale * scale
            val gravity = 28f + rng.nextFloat() * 45f
            val baseSize = (3.4f + rng.nextFloat() * 2.8f) * scale
            val blinkSpeed = 14f + rng.nextFloat() * 16f
            val blinkPhase = rng.nextFloat() * 6.28f
            val color = if (g % 2 == 0) palette.primary else palette.secondary

            glitters.add(
                GlitterSpec(
                    angleRad = ang,
                    distScale = distScale,
                    speed = speed,
                    gravity = gravity,
                    baseSize = baseSize,
                    blinkSpeed = blinkSpeed,
                    blinkPhase = blinkPhase,
                    color = color
                )
            )
        }

        return BurstShell(
            id = index,
            startSec = startSec,
            durationSec = durationSec,
            cxRatio = cxRatio,
            cyRatio = cyRatio,
            scale = scale,
            pattern = pattern,
            primaryColor = palette.primary,
            secondaryColor = palette.secondary,
            rays = rays,
            glitters = glitters
        )
    }

    private fun buildMeteor(index: Long, stepSec: Double, sc: Float): MeteorStreak {
        val rng = Random(index * 55109283L + 91827364L + 23L)
        val startSec = index.toDouble() * stepSec
        val durationSec = 1.0 + rng.nextDouble() * 0.25
        val sxRatio = 0.14f + rng.nextFloat() * 0.72f
        val syRatio = 0.06f + rng.nextFloat() * 0.16f
        val deg = if (index % 2L == 0L) 26.0 + rng.nextDouble() * 24.0 else 130.0 + rng.nextDouble() * 24.0
        val rad = deg * PI / 180.0
        val dist = (82f + rng.nextFloat() * 65f) * sc
        val palette = palettes[rng.nextInt(palettes.size)]

        return MeteorStreak(
            id = index,
            startSec = startSec,
            durationSec = durationSec,
            startXRatio = sxRatio,
            startYRatio = syRatio,
            dx = (cos(rad) * dist).toFloat(),
            dy = (sin(rad) * dist).toFloat(),
            tailLen = (48f + rng.nextFloat() * 34f) * sc,
            width = 3.2f * sc,
            primaryColor = palette.primary,
            secondaryColor = palette.secondary,
            seed = rng.nextLong()
        )
    }

    private fun drawBurstShell(
        canvas: Canvas,
        w: Float,
        h: Float,
        sc: Float,
        t: Float,
        shell: BurstShell
    ) {
        val bx = w * shell.cxRatio
        val by = h * shell.cyRatio
        val launchY = h * 0.66f

        // 1. Vệt đạn pháo phóng lên
        if (t < 0.15f) {
            val lt = t / 0.15f
            val ease = 1f - (1f - lt) * (1f - lt)
            val curY = launchY + (by - launchY) * ease
            val len = 42f * sc * shell.scale * lt

            rayPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            rayPaint.strokeWidth = 3.8f * sc
            rayPaint.shader = LinearGradient(
                bx, curY + len, bx, curY,
                intArrayOf(Color.TRANSPARENT, shell.primaryColor, Color.WHITE),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawLine(bx, curY + len, bx, curY, rayPaint)
            rayPaint.shader = null
            return
        }

        val sim = ((t - 0.15f) / 0.85f) * 1.45f
        val fadeInOut = if (sim < 0.12f) sim / 0.12f else ((1.45f - sim) / 1.33f).coerceIn(0f, 1f)
        val masterAlpha = (fadeInOut * fadeInOut * 255f).toInt().coerceIn(0, 255)
        if (masterAlpha <= 5) return

        // 2. Hào quang tỏa rộng quanh tâm hoa nở
        val auraR = (76f * sc * shell.scale * (0.35f + 0.75f * (sim / 0.65f).coerceAtMost(1f))).coerceAtLeast(16f)
        auraPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        auraPaint.shader = RadialGradient(
            bx, by, auraR,
            intArrayOf(
                Color.argb((masterAlpha * 0.78f).toInt(), 255, 252, 232),
                Color.argb((masterAlpha * 0.42f).toInt(), Color.red(shell.primaryColor), Color.green(shell.primaryColor), Color.blue(shell.primaryColor)),
                Color.argb((masterAlpha * 0.18f).toInt(), Color.red(shell.secondaryColor), Color.green(shell.secondaryColor), Color.blue(shell.secondaryColor)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.32f, 0.68f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(bx, by, auraR, auraPaint)
        auraPaint.shader = null

        // 3. Các cánh hoa pháo + vệt liễu rủ
        for (ray in shell.rays) {
            val vx0 = cos(ray.angleRad) * ray.speed
            val vy0 = sin(ray.angleRad) * ray.speed
            val damp = (1.0 - ray.drag * sim * 0.30).coerceAtLeast(0.18)

            val px = (bx + vx0 * sim * damp * sc).toFloat()
            val py = (by + (vy0 * sim * damp + 0.5 * ray.gravity * sim * sim) * sc).toFloat()

            val curVx = (vx0 * damp * sc).toFloat()
            val curVy = ((vy0 * damp + ray.gravity * sim) * sc).toFloat()
            val backX = px - curVx * ray.tailRatio
            val backY = py - curVy * ray.tailRatio

            val col = if (sim > 0.52f) ray.secondaryColor else ray.primaryColor
            val r = Color.red(col)
            val g = Color.green(col)
            val b = Color.blue(col)

            rayPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            rayPaint.strokeWidth = ray.strokeWidth * sc
            rayPaint.shader = LinearGradient(
                backX, backY, px, py,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb((masterAlpha * 0.88f).toInt(), r, g, b),
                    Color.argb(masterAlpha, 255, 254, 240)
                ),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawLine(backX, backY, px, py, rayPaint)
            rayPaint.shader = null

            if (ray.isWillow && sim > 0.15f) {
                val drop = (14f + 22f * sim) * sc
                curvePath.reset()
                curvePath.moveTo(px, py)
                curvePath.quadTo(px + curVx * 0.08f, py + drop * 0.55f, px + curVx * 0.14f, py + drop)
                rayPaint.strokeWidth = (ray.strokeWidth * 0.72f * sc).coerceAtLeast(1.0f)
                rayPaint.color = Color.argb((masterAlpha * 0.68f).toInt(), r, g, b)
                canvas.drawPath(curvePath, rayPaint)
            }
        }

        // 4. Kim tuyến lấp lánh xung quanh hoa nở — nhấp nháy bật/tắt rõ từng hạt
        for (gl in shell.glitters) {
            val gx0 = cos(gl.angleRad) * gl.speed
            val gy0 = sin(gl.angleRad) * gl.speed
            val damp = (1.0 - 1.45 * sim * 0.28).coerceAtLeast(0.22)

            val gx = (bx + gx0 * sim * damp * sc).toFloat()
            val gy = (by + (gy0 * sim * damp + 0.5 * gl.gravity * sim * sim) * sc).toFloat()

            // Sóng nhấp nháy kim tuyến: chỉ bừng sáng mạnh khi qua ngưỡng đỉnh
            val wave = sin(sim * gl.blinkSpeed.toDouble() + gl.blinkPhase.toDouble()).toFloat()
            if (wave < 0.15f) continue // Tắt bớt để tạo nhịp nhấp nháy lấp lánh rõ rệt

            val blinkStrength = ((wave - 0.15f) / 0.85f).coerceIn(0.2f, 1.0f)
            val gAlpha = (masterAlpha * blinkStrength).toInt().coerceIn(0, 255)
            if (gAlpha <= 8) continue

            val gr = gl.baseSize * sc * (0.65f + 0.65f * blinkStrength)
            val r = Color.red(gl.color)
            val g = Color.green(gl.color)
            val b = Color.blue(gl.color)

            // Vệt hào quang kim tuyến nhỏ quanh hạt đang nhấp nháy
            auraPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            auraPaint.color = Color.argb((gAlpha * 0.45f).toInt(), r, g, b)
            canvas.drawCircle(gx, gy, gr * 1.45f, auraPaint)

            // Hình thoi/ngôi sao 4 cánh lấp lánh nổi rõ trên mọi nền
            diamondPath.reset()
            diamondPath.moveTo(gx, gy - gr * 1.35f)
            diamondPath.lineTo(gx + gr * 0.65f, gy)
            diamondPath.lineTo(gx, gy + gr * 1.35f)
            diamondPath.lineTo(gx - gr * 0.65f, gy)
            diamondPath.close()

            glitterPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
            glitterPaint.color = Color.argb(gAlpha, r, g, b)
            canvas.drawPath(diamondPath, glitterPaint)

            // Lõi trắng kim tuyến rực rỡ ở tâm
            glitterPaint.color = Color.argb(gAlpha, 255, 255, 252)
            canvas.drawCircle(gx, gy, (gr * 0.45f).coerceAtLeast(1.6f), glitterPaint)

            // Tia chéo 4 cánh nhấp nháy khi đạt đỉnh sáng cao
            if (blinkStrength > 0.6f) {
                val arm = gr * 1.85f * blinkStrength
                glintRayPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
                glintRayPaint.strokeWidth = (1.5f * sc).coerceAtLeast(1.0f)
                glintRayPaint.color = Color.argb(gAlpha, 255, 255, 250)
                canvas.drawLine(gx - arm, gy - arm, gx + arm, gy + arm, glintRayPaint)
                canvas.drawLine(gx - arm, gy + arm, gx + arm, gy - arm, glintRayPaint)
            }
        }
    }

    private fun drawMeteor(
        canvas: Canvas,
        w: Float,
        h: Float,
        sc: Float,
        t: Float,
        meteor: MeteorStreak
    ) {
        val prog = 1f - (1f - t) * (1f - t)
        val sx = w * meteor.startXRatio
        val sy = h * meteor.startYRatio
        val hx = sx + meteor.dx * prog
        val hy = sy + meteor.dy * prog

        val dist = hypot(meteor.dx.toDouble(), meteor.dy.toDouble()).toFloat().coerceAtLeast(1f)
        val ux = meteor.dx / dist
        val uy = meteor.dy / dist
        val tx = hx - ux * meteor.tailLen
        val ty = hy - uy * meteor.tailLen

        val fade = if (t < 0.15f) t / 0.15f else ((1f - t) / 0.85f).coerceIn(0f, 1f)
        val alpha = (fade * 255f).toInt().coerceIn(0, 255)
        if (alpha <= 5) return

        rayPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        rayPaint.strokeWidth = meteor.width
        rayPaint.shader = LinearGradient(
            tx, ty, hx, hy,
            intArrayOf(Color.TRANSPARENT, meteor.secondaryColor, meteor.primaryColor, Color.WHITE),
            floatArrayOf(0f, 0.4f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawLine(tx, ty, hx, hy, rayPaint)
        rayPaint.shader = null

        val rng = Random(meteor.seed)
        glitterPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
        for (i in 0 until 8) {
            val frac = 0.15f + rng.nextFloat() * 0.85f
            val gx = hx - ux * meteor.tailLen * frac + (rng.nextFloat() - 0.5f) * 12f * sc
            val gy = hy - uy * meteor.tailLen * frac + (rng.nextFloat() - 0.5f) * 12f * sc
            val col = if (i % 2 == 0) meteor.primaryColor else meteor.secondaryColor
            glitterPaint.color = Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col))
            canvas.drawCircle(gx, gy, 2.5f * sc, glitterPaint)
            glitterPaint.color = Color.argb(alpha, 255, 255, 252)
            canvas.drawCircle(gx, gy, 1.2f * sc, glitterPaint)
        }
    }

    private fun drawHangingLixi(
        canvas: Canvas,
        anchorX: Float,
        anchorY: Float,
        angleDeg: Float,
        sc: Float
    ) {
        val cw = 42f * sc
        val ch = 56f * sc
        val cord = 12f * sc

        canvas.save()
        canvas.translate(anchorX, anchorY)
        canvas.rotate(angleDeg)

        glintRayPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
        glintRayPaint.color = Color.argb(235, 253, 224, 71)
        glintRayPaint.strokeWidth = 1.8f * sc
        canvas.drawLine(0f, 0f, 0f, cord, glintRayPaint)

        val rect = RectF(-cw * 0.5f, cord, cw * 0.5f, cord + ch)
        glitterPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
        glitterPaint.shader = LinearGradient(
            0f, cord, 0f, cord + ch,
            intArrayOf(Color.rgb(220, 38, 38), Color.rgb(153, 27, 27)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, 6f * sc, 6f * sc, glitterPaint)
        glitterPaint.shader = null

        glintRayPaint.color = Color.rgb(250, 204, 21)
        glintRayPaint.strokeWidth = 2.4f * sc
        canvas.drawRoundRect(rect, 6f * sc, 6f * sc, glintRayPaint)

        curvePath.reset()
        curvePath.moveTo(-cw * 0.45f, cord + ch * 0.24f)
        curvePath.quadTo(0f, cord + ch * 0.36f, cw * 0.45f, cord + ch * 0.24f)
        glintRayPaint.strokeWidth = 1.6f * sc
        canvas.drawPath(curvePath, glintRayPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 249, 195)
            textSize = 15.5f * sc
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(4f * sc, 0f, 1.5f * sc, Color.argb(200, 90, 10, 10))
        }
        canvas.drawText("TẾT", 0f, cord + ch * 0.68f, textPaint)

        canvas.restore()
    }
}
