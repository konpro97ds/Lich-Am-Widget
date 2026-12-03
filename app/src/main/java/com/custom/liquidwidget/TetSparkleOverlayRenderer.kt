package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

object TetSparkleOverlayRenderer {

    private data class SparkRay(
        val angle: Double,
        val speed: Float,
        val drag: Float,
        val gravity: Float,
        val strokeW: Float,
        val isWillow: Boolean,
        val colorMain: Int,
        val colorAccent: Int
    )

    private data class GlitterDot(
        val angle: Double,
        val speed: Float,
        val gravity: Float,
        val size: Float,
        val blinkPhase: Float,
        val color: Int
    )

    private data class BurstCluster(
        val index: Long,
        val startSec: Double,
        val durationSec: Double,
        val cxRatio: Float,
        val cyRatio: Float,
        val scale: Float,
        val colorMain: Int,
        val colorAccent: Int,
        val rays: List<SparkRay>,
        val glitters: List<GlitterDot>
    )

    private data class Palette(
        val main: Int,
        val accent: Int
    )

    private val palettes = listOf(
        Palette(Color.rgb(255, 214, 51), Color.rgb(255, 77, 136)),
        Palette(Color.rgb(64, 224, 255), Color.rgb(180, 96, 255)),
        Palette(Color.rgb(255, 132, 48), Color.rgb(255, 235, 105)),
        Palette(Color.rgb(255, 64, 105), Color.rgb(56, 245, 190))
    )

    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val glitterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val glintCrossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val curvePath = Path()
    private val diamondPath = Path()

    fun renderSparkleFrame(
        context: Context,
        aspectRatio: Float = 2.15f,
        phase: Float = 0.0f
    ): Bitmap {
        val h = 300
        val w = (h * aspectRatio).toInt().coerceIn(360, 720)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val nowSec = SystemClock.elapsedRealtime() / 1000.0 + (phase.toDouble() * 0.01)
        val sc = (0.88f + ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f) * 0.12f).coerceIn(0.88f, 1.02f)

        // Bao lì xì 2 bên đung đưa nhẹ
        val swayDeg = (sin(nowSec * 1.7) * 6.0).toFloat()
        val swayX = (cos(nowSec * 1.7) * 2.5 * sc).toFloat()
        drawLixi(canvas, 44f * sc + swayX, h * 0.43f, swayDeg, sc)
        drawLixi(canvas, w - 44f * sc - swayX, h * 0.43f, -swayDeg, sc)

        // Cụm pháo hoa nối tiếp liên tục mỗi 0.40s, giữ tối đa 4 cụm gần nhất để nhẹ máy
        val stepSec = 0.40
        val curIdx = floor(nowSec / stepSec).toLong()
        for (idx in (curIdx - 3L)..curIdx) {
            if (idx < 0L) continue
            val cluster = buildCluster(idx, stepSec)
            if (nowSec >= cluster.startSec && nowSec <= cluster.startSec + cluster.durationSec) {
                val t = ((nowSec - cluster.startSec) / cluster.durationSec).toFloat().coerceIn(0f, 1f)
                drawCluster(canvas, w.toFloat(), h.toFloat(), sc, t, cluster)
            }
        }

        return out
    }

    private fun buildCluster(index: Long, stepSec: Double): BurstCluster {
        val rng = Random(index * 73856093L + 19349663L + 11L)
        val startSec = index.toDouble() * stepSec
        val durationSec = 1.55 + rng.nextDouble() * 0.25
        val scale = 0.85f + rng.nextFloat() * 0.35f

        val cxRatio = when ((index % 3L).toInt()) {
            0 -> 0.20f + rng.nextFloat() * 0.18f
            1 -> 0.42f + rng.nextFloat() * 0.16f
            else -> 0.62f + rng.nextFloat() * 0.18f
        }
        val cyRatio = 0.14f + rng.nextFloat() * 0.20f
        val palette = palettes[rng.nextInt(palettes.size)]

        val rayCount = 22
        val rays = ArrayList<SparkRay>(rayCount)
        for (i in 0 until rayCount) {
            val ang = (i.toDouble() / rayCount.toDouble()) * 2.0 * PI + (rng.nextFloat() - 0.5f) * 0.12
            val isWillow = i % 2 == 0
            rays.add(
                SparkRay(
                    angle = ang,
                    speed = (if (isWillow) 46f else 56f) * (0.80f + rng.nextFloat() * 0.38f) * scale,
                    drag = if (isWillow) 1.35f else 1.9f,
                    gravity = if (isWillow) 62f else 38f,
                    strokeW = (if (isWillow) 2.1f else 1.7f) * sc,
                    isWillow = isWillow,
                    colorMain = palette.main,
                    colorAccent = palette.accent
                )
            )
        }

        // Hạt kim tuyến xung quanh hoa nở, nhấp nháy luân phiên
        val glitterCount = 24
        val glitters = ArrayList<GlitterDot>(glitterCount)
        for (g in 0 until glitterCount) {
            val ang = (g.toDouble() / glitterCount.toDouble()) * 2.0 * PI + (rng.nextFloat() - 0.5f) * 0.25
            glitters.add(
                GlitterDot(
                    angle = ang,
                    speed = (34f + rng.nextFloat() * 42f) * scale,
                    gravity = 24f + rng.nextFloat() * 32f,
                    size = (2.8f + rng.nextFloat() * 2.0f) * sc,
                    blinkPhase = g * 1.15f + rng.nextFloat() * 2.0f,
                    color = if (g % 2 == 0) palette.main else palette.accent
                )
            )
        }

        return BurstCluster(
            index = index,
            startSec = startSec,
            durationSec = durationSec,
            cxRatio = cxRatio,
            cyRatio = cyRatio,
            scale = scale,
            colorMain = palette.main,
            colorAccent = palette.accent,
            rays = rays,
            glitters = glitters
        )
    }

    private fun drawCluster(
        canvas: Canvas,
        w: Float,
        h: Float,
        sc: Float,
        t: Float,
        cluster: BurstCluster
    ) {
        val bx = w * cluster.cxRatio
        val by = h * cluster.cyRatio
        val launchY = h * 0.66f

        if (t < 0.16f) {
            val lt = t / 0.16f
            val curY = launchY + (by - launchY) * (1f - (1f - lt) * (1f - lt))
            val len = 28f * sc * cluster.scale * lt
            rayPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            rayPaint.strokeWidth = 2.8f * sc
            rayPaint.color = cluster.colorMain
            canvas.drawLine(bx, curY + len, bx, curY, rayPaint)
            return
        }

        val sim = ((t - 0.16f) / 0.84f) * 1.35f
        val fade = if (sim < 0.12f) sim / 0.12f else ((1.35f - sim) / 1.23f).coerceIn(0f, 1f)
        val alpha = (fade * fade * 255f).toInt().coerceIn(0, 255)
        if (alpha <= 5) return

        // Quầng sáng nhẹ quanh tâm hoa nở
        val glowR = (42f * sc * cluster.scale * (0.4f + 0.6f * (sim / 0.65f).coerceAtMost(1f))).coerceAtLeast(10f)
        glowPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        glowPaint.color = Color.argb(
            (alpha * 0.28f).toInt().coerceIn(0, 255),
            Color.red(cluster.colorMain),
            Color.green(cluster.colorMain),
            Color.blue(cluster.colorMain)
        )
        canvas.drawCircle(bx, by, glowR, glowPaint)

        // Cánh hoa nở & đuôi liễu
        for (ray in cluster.rays) {
            val vx0 = cos(ray.angle) * ray.speed
            val vy0 = sin(ray.angle) * ray.speed
            val damp = (1.0 - ray.drag * sim * 0.30).coerceAtLeast(0.20)

            val px = (bx + vx0 * sim * damp * sc).toFloat()
            val py = (by + (vy0 * sim * damp + 0.5 * ray.gravity * sim * sim) * sc).toFloat()

            val curVx = (vx0 * damp * sc).toFloat()
            val curVy = ((vy0 * damp + ray.gravity * sim) * sc).toFloat()
            val backX = px - curVx * 0.22f
            val backY = py - curVy * 0.22f

            val col = if (sim > 0.5f) ray.colorAccent else ray.colorMain
            rayPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            rayPaint.strokeWidth = ray.strokeW
            rayPaint.color = Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col))
            canvas.drawLine(backX, backY, px, py, rayPaint)

            if (ray.isWillow && sim > 0.15f) {
                val drop = (10f + 14f * sim) * sc
                curvePath.reset()
                curvePath.moveTo(px, py)
                curvePath.quadTo(px + curVx * 0.06f, py + drop * 0.5f, px + curVx * 0.10f, py + drop)
                rayPaint.strokeWidth = (ray.strokeW * 0.7f).coerceAtLeast(0.9f)
                rayPaint.color = Color.argb((alpha * 0.65f).toInt(), Color.red(col), Color.green(col), Color.blue(col))
                canvas.drawPath(curvePath, rayPaint)
            }
        }

        // Kim tuyến lấp lánh xung quanh hoa nở — nhấp nháy bật/tắt rõ rệt
        for (gl in cluster.glitters) {
            val gx0 = cos(gl.angle) * gl.speed
            val gy0 = sin(gl.angle) * gl.speed
            val damp = (1.0 - 1.4 * sim * 0.28).coerceAtLeast(0.24)

            val gx = (bx + gx0 * sim * damp * sc).toFloat()
            val gy = (by + (gy0 * sim * damp + 0.5 * gl.gravity * sim * sim) * sc).toFloat()

            val wave = sin(sim * 18.0 + gl.blinkPhase.toDouble()).toFloat()
            if (wave < 0.2f) continue

            val blink = ((wave - 0.2f) / 0.8f).coerceIn(0.25f, 1.0f)
            val gAlpha = (alpha * blink).toInt().coerceIn(0, 255)
            if (gAlpha <= 8) continue

            val r = Color.red(gl.color)
            val g = Color.green(gl.color)
            val b = Color.blue(gl.color)
            val sz = gl.size * (0.7f + 0.5f * blink)

            diamondPath.reset()
            diamondPath.moveTo(gx, gy - sz * 1.25f)
            diamondPath.lineTo(gx + sz * 0.65f, gy)
            diamondPath.lineTo(gx, gy + sz * 1.25f)
            diamondPath.lineTo(gx - sz * 0.65f, gy)
            diamondPath.close()

            glitterPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
            glitterPaint.color = Color.argb(gAlpha, r, g, b)
            canvas.drawPath(diamondPath, glitterPaint)

            glitterPaint.color = Color.argb(gAlpha, 255, 255, 252)
            canvas.drawCircle(gx, gy, (sz * 0.42f).coerceAtLeast(1.3f), glitterPaint)

            if (blink > 0.65f) {
                val arm = sz * 1.65f * blink
                glintCrossPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
                glintCrossPaint.strokeWidth = (1.3f * sc).coerceAtLeast(0.9f)
                glintCrossPaint.color = Color.argb(gAlpha, 255, 255, 250)
                canvas.drawLine(gx - arm, gy, gx + arm, gy, glintCrossPaint)
                canvas.drawLine(gx, gy - arm, gx, gy + arm, glintCrossPaint)
            }
        }
    }

    private fun drawLixi(
        canvas: Canvas,
        anchorX: Float,
        anchorY: Float,
        angleDeg: Float,
        sc: Float
    ) {
        val cw = 36f * sc
        val ch = 48f * sc
        val cord = 10f * sc

        canvas.save()
        canvas.translate(anchorX, anchorY)
        canvas.rotate(angleDeg)

        glintCrossPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
        glintCrossPaint.color = Color.argb(235, 253, 224, 71)
        glintCrossPaint.strokeWidth = 1.6f * sc
        canvas.drawLine(0f, 0f, 0f, cord, glintCrossPaint)

        val rect = RectF(-cw * 0.5f, cord, cw * 0.5f, cord + ch)
        glitterPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
        glitterPaint.color = Color.rgb(200, 32, 32)
        canvas.drawRoundRect(rect, 5.5f * sc, 5.5f * sc, glitterPaint)

        glintCrossPaint.color = Color.rgb(250, 204, 21)
        glintCrossPaint.strokeWidth = 2.1f * sc
        canvas.drawRoundRect(rect, 5.5f * sc, 5.5f * sc, glintCrossPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 249, 195)
            textSize = 14f * sc
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("TẾT", 0f, cord + ch * 0.68f, textPaint)

        canvas.restore()
    }
}
