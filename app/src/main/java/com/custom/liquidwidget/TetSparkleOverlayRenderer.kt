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

    private enum class ShellType {
        PEONY,
        WILLOW,
        STARBURST
    }

    private data class SparkSpec(
        val angle: Double,
        val speed: Float,
        val drag: Float,
        val gravity: Float,
        val radius: Float,
        val trailLen: Float,
        val colorMain: Int,
        val colorAccent: Int,
        val phaseOffset: Float,
        val isGlitter: Boolean,
        val isWillow: Boolean
    )

    private data class FireworkBurst(
        val id: Long,
        val startSec: Double,
        val durationSec: Double,
        val cxRatio: Float,
        val cyRatio: Float,
        val scale: Float,
        val type: ShellType,
        val mainColor: Int,
        val accentColor: Int,
        val sparks: List<SparkSpec>
    )

    private data class ShootingStar(
        val id: Long,
        val startSec: Double,
        val durationSec: Double,
        val startXRatio: Float,
        val startYRatio: Float,
        val dx: Float,
        val dy: Float,
        val tailLen: Float,
        val strokeW: Float,
        val mainColor: Int,
        val accentColor: Int,
        val seed: Long
    )

    private data class ColorTheme(
        val main: Int,
        val accent: Int
    )

    private val themes = listOf(
        ColorTheme(Color.rgb(255, 204, 20), Color.rgb(255, 64, 129)),   // Vàng kim + Hồng rực
        ColorTheme(Color.rgb(0, 229, 255), Color.rgb(170, 71, 255)),   // Xanh ngọc + Tím sáng
        ColorTheme(Color.rgb(255, 110, 20), Color.rgb(255, 230, 80)),   // Cam lửa + Vàng sáng
        ColorTheme(Color.rgb(255, 56, 100), Color.rgb(20, 245, 185))    // Đỏ hồng + Xanh bạc hà
    )

    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val glitterFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val glitterStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val starPath = Path()
    private val willowCurvePath = Path()

    private var bitmapCache: Bitmap? = null

    private fun acquireBitmap(width: Int, height: Int): Bitmap {
        val existing = bitmapCache
        if (existing != null && !existing.isRecycled && existing.width == width && existing.height == height) {
            existing.eraseColor(Color.TRANSPARENT)
            return existing
        }
        existing?.recycle()
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmapCache = it }
    }

    fun renderSparkleFrame(
        context: Context,
        aspectRatio: Float = 2.15f,
        phase: Float = 0.0f
    ): Bitmap {
        val h = 440
        val w = (h * aspectRatio).toInt().coerceIn(520, 1080)
        val out = acquireBitmap(w, h)
        val canvas = Canvas(out)

        val nowSec = SystemClock.elapsedRealtime() / 1000.0 + (phase.toDouble() * 0.01)
        val sc = ((h / 400f) * ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f) * 0.12f + (h / 400f) * 0.90f)
            .coerceIn(0.95f, 1.25f)

        // Bao lì xì 2 bên đung đưa nhẹ
        val sway = sin(nowSec * 1.8)
        val swayDeg = (sway * 6.5).toFloat()
        val swayX = (cos(nowSec * 1.8) * 3.0 * sc).toFloat()

        drawLixi(canvas, 54f * sc + swayX, h * 0.43f, swayDeg, sc)
        drawLixi(canvas, w - 54f * sc - swayX, h * 0.43f, -swayDeg, sc)

        // Cụm pháo hoa nổ nối tiếp liên tục mỗi 0.42s
        val burstInterval = 0.42
        val curBurstIdx = floor(nowSec / burstInterval).toLong()
        for (i in (curBurstIdx - 5L)..curBurstIdx) {
            if (i < 0L) continue
            val burst = createBurst(i, burstInterval)
            if (nowSec >= burst.startSec && nowSec <= burst.startSec + burst.durationSec) {
                val t = ((nowSec - burst.startSec) / burst.durationSec).toFloat().coerceIn(0f, 1f)
                drawBurst(canvas, w.toFloat(), h.toFloat(), sc, t, burst)
            }
        }

        // Sao băng + vệt kim tuyến lướt ngang/chéo
        val starInterval = 0.70
        val curStarIdx = floor(nowSec / starInterval).toLong()
        for (j in (curStarIdx - 3L)..curStarIdx) {
            if (j < 0L) continue
            val star = createShootingStar(j, starInterval, sc)
            if (nowSec >= star.startSec && nowSec <= star.startSec + star.durationSec) {
                val t = ((nowSec - star.startSec) / star.durationSec).toFloat().coerceIn(0f, 1f)
                drawShootingStar(canvas, w.toFloat(), h.toFloat(), sc, t, star)
            }
        }

        return out
    }

    private fun createBurst(index: Long, interval: Double): FireworkBurst {
        val rng = Random(index * 91872341L + 38291047L + 17L)
        val startSec = index.toDouble() * interval
        val durationSec = 1.65 + rng.nextDouble() * 0.30
        val scale = 0.85f + rng.nextFloat() * 0.45f

        val cxRatio = when ((index % 3L).toInt()) {
            0 -> 0.18f + rng.nextFloat() * 0.20f
            1 -> 0.40f + rng.nextFloat() * 0.20f
            else -> 0.62f + rng.nextFloat() * 0.20f
        }
        val cyRatio = 0.13f + rng.nextFloat() * 0.22f
        val theme = themes[rng.nextInt(themes.size)]
        val type = ShellType.entries[rng.nextInt(ShellType.entries.size)]

        val count = 44
        val sparks = ArrayList<SparkSpec>(count)
        for (k in 0 until count) {
            val ang = (k.toDouble() / count.toDouble()) * 2.0 * PI + (rng.nextFloat() - 0.5f) * 0.12
            val isWillow = type == ShellType.WILLOW || (k % 2 == 0)
            val isGlitter = k % 2 == 0 // Tăng mật độ hạt kim tuyến lấp lánh
            val speed = (if (isWillow) 66f else 78f) * (0.78f + rng.nextFloat() * 0.45f) * scale
            val drag = if (isWillow) 1.4f else 2.0f
            val gravity = if (isWillow) 76f else 48f
            val radius = (if (isGlitter) 3.2f else 2.5f) * (0.85f + rng.nextFloat() * 0.45f)
            val trailLen = if (isWillow) 34f * scale else 22f * scale

            sparks.add(
                SparkSpec(
                    angle = ang,
                    speed = speed,
                    drag = drag,
                    gravity = gravity,
                    radius = radius,
                    trailLen = trailLen,
                    colorMain = theme.main,
                    colorAccent = theme.accent,
                    phaseOffset = rng.nextFloat() * 6.28f,
                    isGlitter = isGlitter,
                    isWillow = isWillow
                )
            )
        }

        return FireworkBurst(
            id = index,
            startSec = startSec,
            durationSec = durationSec,
            cxRatio = cxRatio,
            cyRatio = cyRatio,
            scale = scale,
            type = type,
            mainColor = theme.main,
            accentColor = theme.accent,
            sparks = sparks
        )
    }

    private fun createShootingStar(index: Long, interval: Double, sc: Float): ShootingStar {
        val rng = Random(index * 66192837L + 49182731L + 29L)
        val startSec = index.toDouble() * interval
        val durationSec = 1.05 + rng.nextDouble() * 0.25
        val sxRatio = 0.14f + rng.nextFloat() * 0.72f
        val syRatio = 0.06f + rng.nextFloat() * 0.18f
        val dirDeg = if (index % 2L == 0L) 28.0 + rng.nextDouble() * 24.0 else 128.0 + rng.nextDouble() * 24.0
        val rad = dirDeg * PI / 180.0
        val dist = (78f + rng.nextFloat() * 64f) * sc
        val theme = themes[rng.nextInt(themes.size)]

        return ShootingStar(
            id = index,
            startSec = startSec,
            durationSec = durationSec,
            startXRatio = sxRatio,
            startYRatio = syRatio,
            dx = (cos(rad) * dist).toFloat(),
            dy = (sin(rad) * dist).toFloat(),
            tailLen = (44f + rng.nextFloat() * 32f) * sc,
            strokeW = 3.0f * sc,
            mainColor = theme.main,
            accentColor = theme.accent,
            seed = rng.nextLong()
        )
    }

    private fun drawBurst(
        canvas: Canvas,
        w: Float,
        h: Float,
        sc: Float,
        t: Float,
        burst: FireworkBurst
    ) {
        val bx = w * burst.cxRatio
        val by = h * burst.cyRatio
        val launchY = h * 0.68f

        // Giai đoạn phóng lên
        if (t < 0.16f) {
            val lt = t / 0.16f
            val curY = launchY + (by - launchY) * (1f - (1f - lt) * (1f - lt))
            val len = 36f * sc * burst.scale * lt
            trailPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            trailPaint.strokeWidth = 4.0f * sc
            trailPaint.shader = LinearGradient(
                bx, curY + len, bx, curY,
                intArrayOf(Color.TRANSPARENT, burst.mainColor, Color.WHITE),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawLine(bx, curY + len, bx, curY, trailPaint)
            trailPaint.shader = null
            return
        }

        val sim = ((t - 0.16f) / 0.84f) * 1.45f
        val alphaFactor = if (sim < 0.12f) sim / 0.12f else ((1.45f - sim) / 1.33f).coerceIn(0f, 1f)
        val alpha = (alphaFactor * alphaFactor * 255f).toInt().coerceIn(0, 255)
        if (alpha <= 5) return

        // Quầng hào quang tỏa rộng quanh tâm nổ
        val haloR = (68f * sc * burst.scale * (0.35f + 0.75f * (sim / 0.7f).coerceAtMost(1f))).coerceAtLeast(14f)
        haloPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        haloPaint.shader = RadialGradient(
            bx, by, haloR,
            intArrayOf(
                Color.argb((alpha * 0.75f).toInt(), 255, 252, 235),
                Color.argb((alpha * 0.42f).toInt(), Color.red(burst.mainColor), Color.green(burst.mainColor), Color.blue(burst.mainColor)),
                Color.argb((alpha * 0.18f).toInt(), Color.red(burst.accentColor), Color.green(burst.accentColor), Color.blue(burst.accentColor)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.35f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(bx, by, haloR, haloPaint)
        haloPaint.shader = null

        // Vòng ánh sáng khi vừa bung
        if (sim < 0.55f) {
            val rt = sim / 0.55f
            ringPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            ringPaint.strokeWidth = 2.2f * sc * (1f - rt * 0.5f)
            ringPaint.color = Color.argb(
                ((1f - rt) * alpha * 0.65f).toInt().coerceIn(0, 255),
                Color.red(burst.accentColor),
                Color.green(burst.accentColor),
                Color.blue(burst.accentColor)
            )
            canvas.drawCircle(bx, by, (16f + 54f * burst.scale * rt) * sc, ringPaint)
        }

        // Các tia pháo, vệt liễu rủ và kim tuyến lấp lánh
        for (sp in burst.sparks) {
            val vx0 = cos(sp.angle) * sp.speed
            val vy0 = sin(sp.angle) * sp.speed
            val damp = (1.0 - sp.drag * sim * 0.32).coerceAtLeast(0.18)

            val px = (bx + vx0 * sim * damp * sc).toFloat()
            val py = (by + (vy0 * sim * damp + 0.5 * sp.gravity * sim * sim) * sc).toFloat()

            val curVx = (vx0 * damp * sc).toFloat()
            val curVy = ((vy0 * damp + sp.gravity * sim) * sc).toFloat()
            val mag = hypot(curVx.toDouble(), curVy.toDouble()).toFloat().coerceAtLeast(1f)
            val ux = curVx / mag
            val uy = curVy / mag

            val backX = px - ux * sp.trailLen
            val backY = py - uy * sp.trailLen

            val blinkWave = sin(sim * 24.0 + sp.phaseOffset.toDouble()).toFloat()
            val sparkleAlpha = (alpha * (0.72f + 0.28f * blinkWave)).toInt().coerceIn(0, 255)
            if (sparkleAlpha <= 5) continue

            val useAccent = sim > 0.55f
            val col = if (useAccent) sp.colorAccent else sp.colorMain
            val r = Color.red(col)
            val g = Color.green(col)
            val b = Color.blue(col)

            // Tia sáng / vệt liễu
            trailPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            trailPaint.strokeWidth = (sp.radius * (if (sp.isWillow) 1.35f else 1.0f) * sc).coerceAtLeast(1.4f)
            trailPaint.shader = LinearGradient(
                backX, backY, px, py,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb((sparkleAlpha * 0.9f).toInt(), r, g, b),
                    Color.argb(sparkleAlpha, 255, 255, 245)
                ),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawLine(backX, backY, px, py, trailPaint)
            trailPaint.shader = null

            // Vệt liễu cong rủ xuống
            if (sp.isWillow && sim > 0.14f) {
                val drop = (12f + 18f * sim) * sc
                willowCurvePath.reset()
                willowCurvePath.moveTo(px, py)
                willowCurvePath.quadTo(px + curVx * 0.08f, py + drop * 0.55f, px + curVx * 0.14f, py + drop)
                trailPaint.strokeWidth = (sp.radius * 0.85f * sc).coerceAtLeast(1.0f)
                trailPaint.color = Color.argb((sparkleAlpha * 0.72f).toInt(), r, g, b)
                canvas.drawPath(willowCurvePath, trailPaint)
            }

            // Hạt kim tuyến lấp lánh (vẽ normal blend + lõi trắng sáng để không bị chìm trên nền sáng)
            if (sp.isGlitter) {
                val gSize = (sp.radius * 1.35f * sc).coerceAtLeast(3.2f)

                // Viền màu đậm giúp kim tuyến nổi rõ trên nền sáng
                glitterFillPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
                glitterFillPaint.color = Color.argb(sparkleAlpha, r, g, b)
                canvas.drawCircle(px, py, gSize * 0.65f, glitterFillPaint)

                // Lõi trắng kim tuyến rực rỡ
                glitterFillPaint.color = Color.argb(sparkleAlpha, 255, 255, 252)
                canvas.drawCircle(px, py, gSize * 0.36f, glitterFillPaint)

                // Tia 4 cánh kim tuyến nhấp nháy
                if (blinkWave > 0.05f) {
                    val arm = (6.5f * sc * (0.55f + 0.45f * blinkWave)).coerceAtLeast(2.5f)
                    glitterStrokePaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
                    glitterStrokePaint.strokeWidth = (1.8f * sc).coerceAtLeast(1.1f)
                    glitterStrokePaint.color = Color.argb(sparkleAlpha, r, g, b)
                    canvas.drawLine(px - arm, py, px + arm, py, glitterStrokePaint)
                    canvas.drawLine(px, py - arm, px, py + arm, glitterStrokePaint)

                    glitterStrokePaint.color = Color.argb(sparkleAlpha, 255, 255, 250)
                    glitterStrokePaint.strokeWidth = (1.2f * sc).coerceAtLeast(0.8f)
                    canvas.drawLine(px - arm * 0.75f, py - arm * 0.75f, px + arm * 0.75f, py + arm * 0.75f, glitterStrokePaint)
                    canvas.drawLine(px - arm * 0.75f, py + arm * 0.75f, px + arm * 0.75f, py - arm * 0.75f, glitterStrokePaint)
                }
            }
        }
    }

    private fun drawShootingStar(
        canvas: Canvas,
        w: Float,
        h: Float,
        sc: Float,
        t: Float,
        star: ShootingStar
    ) {
        val prog = 1f - (1f - t) * (1f - t)
        val sx = w * star.startXRatio
        val sy = h * star.startYRatio
        val hx = sx + star.dx * prog
        val hy = sy + star.dy * prog

        val dist = hypot(star.dx.toDouble(), star.dy.toDouble()).toFloat().coerceAtLeast(1f)
        val ux = star.dx / dist
        val uy = star.dy / dist
        val tx = hx - ux * star.tailLen
        val ty = hy - uy * star.tailLen

        val fade = if (t < 0.15f) t / 0.15f else ((1f - t) / 0.85f).coerceIn(0f, 1f)
        val alpha = (fade * 255f).toInt().coerceIn(0, 255)
        if (alpha <= 5) return

        trailPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        trailPaint.strokeWidth = star.strokeW
        trailPaint.shader = LinearGradient(
            tx, ty, hx, hy,
            intArrayOf(Color.TRANSPARENT, star.accentColor, star.mainColor, Color.WHITE),
            floatArrayOf(0f, 0.4f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawLine(tx, ty, hx, hy, trailPaint)
        trailPaint.shader = null

        // Hạt kim tuyến dọc vệt sao băng
        val rng = Random(star.seed)
        glitterFillPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
        for (i in 0 until 7) {
            val frac = 0.15f + rng.nextFloat() * 0.85f
            val gx = hx - ux * star.tailLen * frac + (rng.nextFloat() - 0.5f) * 10f * sc
            val gy = hy - uy * star.tailLen * frac + (rng.nextFloat() - 0.5f) * 10f * sc
            val col = if (i % 2 == 0) star.mainColor else star.accentColor
            glitterFillPaint.color = Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col))
            canvas.drawCircle(gx, gy, 2.4f * sc, glitterFillPaint)
            glitterFillPaint.color = Color.argb(alpha, 255, 255, 252)
            canvas.drawCircle(gx, gy, 1.2f * sc, glitterFillPaint)
        }
    }

    private fun drawLixi(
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

        glitterStrokePaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
        glitterStrokePaint.color = Color.argb(235, 253, 224, 71)
        glitterStrokePaint.strokeWidth = 1.8f * sc
        canvas.drawLine(0f, 0f, 0f, cord, glitterStrokePaint)

        val rect = RectF(-cw * 0.5f, cord, cw * 0.5f, cord + ch)
        glitterFillPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
        glitterFillPaint.shader = LinearGradient(
            0f, cord, 0f, cord + ch,
            intArrayOf(Color.rgb(220, 38, 38), Color.rgb(153, 27, 27)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, 6f * sc, 6f * sc, glitterFillPaint)
        glitterFillPaint.shader = null

        glitterStrokePaint.color = Color.rgb(250, 204, 21)
        glitterStrokePaint.strokeWidth = 2.4f * sc
        canvas.drawRoundRect(rect, 6f * sc, 6f * sc, glitterStrokePaint)

        starPath.reset()
        starPath.moveTo(-cw * 0.45f, cord + ch * 0.24f)
        starPath.quadTo(0f, cord + ch * 0.36f, cw * 0.45f, cord + ch * 0.24f)
        glitterStrokePaint.strokeWidth = 1.6f * sc
        canvas.drawPath(starPath, glitterStrokePaint)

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
