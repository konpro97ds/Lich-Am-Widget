package com.custom.liquidwidget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object TetSparkleOverlayRenderer {

    private data class SparklePoint(
        val x: Float,
        val y: Float,
        val radius: Float,
        val color: Int,
        val alpha: Int,
        val isStar: Boolean
    )

    private data class BurstCluster(
        val cx: Float,
        val cy: Float,
        val launchProgress: Float,
        val burstProgress: Float,
        val primaryColor: Int,
        val secondaryColor: Int,
        val sparkles: List<SparklePoint>
    )

    private val sparklePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val palette = intArrayOf(
        Color.parseColor("#FFD54F"),
        Color.parseColor("#FF8A80"),
        Color.parseColor("#80D8FF"),
        Color.parseColor("#FFCC80"),
        Color.parseColor("#EA80FC"),
        Color.parseColor("#FFFFFF")
    )

    fun renderSparkleFrame(
        width: Int,
        height: Int,
        frameIndex: Long,
        stepSec: Double = 0.085
    ): Bitmap {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Tỉ lệ thu gọn cỡ đám mây trên vùng trời phía trên
        val sc = (min(safeW, safeH) / 160f).coerceIn(0.55f, 1.35f)
        val clusters = listOf(
            buildCluster(safeW.toFloat(), safeH.toFloat(), frameIndex, stepSec, sc, 0.24f, 0.22f, 0L),
            buildCluster(safeW.toFloat(), safeH.toFloat(), frameIndex, stepSec, sc, 0.76f, 0.20f, 5L),
            buildCluster(safeW.toFloat(), safeH.toFloat(), frameIndex, stepSec, sc, 0.50f, 0.25f, 10L)
        )

        for (cluster in clusters) {
            drawCluster(canvas, cluster, sc)
        }

        return bitmap
    }

    private fun buildCluster(
        w: Float,
        h: Float,
        index: Long,
        stepSec: Double,
        sc: Float,
        xRatio: Float,
        yRatio: Float,
        phaseOffset: Long
    ): BurstCluster {
        val cycleFrames = 16L
        val localStep = ((index + phaseOffset) % cycleFrames + cycleFrames) % cycleFrames

        val launchProgress = (localStep / 4f).coerceIn(0f, 1f)
        val burstProgress = when {
            localStep < 3L -> 0f
            localStep <= 10L -> ((localStep - 3L) / 7f).coerceIn(0f, 1f)
            else -> (1f - (localStep - 10L) / 5f).coerceIn(0f, 1f)
        }

        val cx = w * xRatio
        val cy = h * yRatio

        val colorIdx = (((index + phaseOffset) / cycleFrames) % palette.size).toInt()
        val primaryColor = palette[colorIdx]
        val secondaryColor = palette[(colorIdx + 1) % palette.size]

        val sparkles = mutableListOf<SparklePoint>()
        if (burstProgress > 0.02f) {
            val rayCount = 24
            val maxRadius = 21f * sc * burstProgress
            val t = (index + phaseOffset) * stepSec

            for (i in 0 until rayCount) {
                val angle = (2.0 * PI * i / rayCount) + sin(t * 2.0 + i).toDouble() * 0.04
                val outerFactor = if (i % 2 == 0) 1.0f else 0.78f
                val dist = maxRadius * outerFactor
                val sx = cx + cos(angle).toFloat() * dist
                val sy = cy + sin(angle).toFloat() * dist

                val twinkle = ((sin(t * 6.5 + i * 1.4) + 1.0) * 0.5)
                val alpha = (burstProgress * (120 + (twinkle * 135).toInt()))
                    .toInt()
                    .coerceIn(0, 255)

                sparkles.add(
                    SparklePoint(
                        x = sx,
                        y = sy,
                        radius = (1.6f + twinkle.toFloat() * 1.3f) * sc,
                        color = if (i % 3 == 0) Color.WHITE else if (i % 2 == 0) primaryColor else secondaryColor,
                        alpha = alpha,
                        isStar = (i % 6 == 0)
                    )
                )
            }
        }

        return BurstCluster(
            cx = cx,
            cy = cy,
            launchProgress = launchProgress,
            burstProgress = burstProgress,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
            sparkles = sparkles
        )
    }

    private fun drawCluster(canvas: Canvas, cluster: BurstCluster, sc: Float) {
        // 1. Vệt phóng lên từ dưới cụm nổ
        if (cluster.launchProgress > 0f && cluster.burstProgress < 0.85f) {
            val startY = (cluster.cy + 22f * sc).coerceAtMost(canvas.height - 2f)
            val endY = startY - (startY - cluster.cy) * cluster.launchProgress
            val trailAlpha = ((1f - cluster.burstProgress) * 210f).toInt().coerceIn(0, 255)

            rayPaint.color = cluster.primaryColor
            rayPaint.alpha = trailAlpha
            rayPaint.strokeWidth = (1.8f * sc).coerceAtLeast(1.1f)
            canvas.drawLine(cluster.cx, startY, cluster.cx, endY, rayPaint)

            if (cluster.burstProgress < 0.25f) {
                sparklePaint.style = Paint.Style.FILL
                sparklePaint.color = Color.WHITE
                sparklePaint.alpha = trailAlpha
                canvas.drawCircle(cluster.cx, endY, (2.2f * sc).coerceAtLeast(1.3f), sparklePaint)
            }
        }

        if (cluster.burstProgress <= 0.02f) return

        // 2. Tâm tỏa sáng mềm (Radial glow)
        val glowRadius = (16f * sc * (0.45f + 0.65f * cluster.burstProgress)).coerceAtLeast(4f)
        val glowAlpha = (cluster.burstProgress * 150f).toInt().coerceIn(0, 255)
        val centerCol = Color.argb(glowAlpha, 255, 253, 231)
        val midCol = Color.argb((glowAlpha * 0.55f).toInt(), Color.red(cluster.primaryColor), Color.green(cluster.primaryColor), Color.blue(cluster.primaryColor))
        glowPaint.shader = RadialGradient(
            cluster.cx,
            cluster.cy,
            glowRadius,
            intArrayOf(centerCol, midCol, Color.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cluster.cx, cluster.cy, glowRadius, glowPaint)
        glowPaint.shader = null

        // 3. Chùm tia xếp dày nhiều hướng
        val rayCount = 24
        val innerR = 3f * sc
        val outerR = (19f * sc * cluster.burstProgress).coerceAtLeast(innerR + 1f)
        val rayAlpha = (cluster.burstProgress * 220f).toInt().coerceIn(0, 255)

        for (i in 0 until rayCount) {
            val angle = 2.0 * PI * i / rayCount
            val lenScale = if (i % 2 == 0) 1.0f else 0.76f
            val rEnd = innerR + (outerR - innerR) * lenScale
            val rStart = rEnd * 0.35f

            val x1 = cluster.cx + cos(angle).toFloat() * rStart
            val y1 = cluster.cy + sin(angle).toFloat() * rStart
            val x2 = cluster.cx + cos(angle).toFloat() * rEnd
            val y2 = cluster.cy + sin(angle).toFloat() * rEnd

            rayPaint.color = if (i % 2 == 0) cluster.primaryColor else cluster.secondaryColor
            rayPaint.alpha = rayAlpha
            rayPaint.strokeWidth = ((if (i % 2 == 0) 1.6f else 1.2f) * sc).coerceAtLeast(1.0f)
            canvas.drawLine(x1, y1, x2, y2, rayPaint)
        }

        // 4. Đầu tia sáng / hạt lấp lánh
        for (sp in cluster.sparkles) {
            sparklePaint.style = Paint.Style.FILL
            sparklePaint.color = sp.color
            sparklePaint.alpha = sp.alpha
            if (sp.isStar) {
                canvas.drawPath(buildFourPointSparklePath(sp.x, sp.y, sp.radius * 1.25f), sparklePaint)
            } else {
                canvas.drawCircle(sp.x, sp.y, sp.radius, sparklePaint)
            }
        }
    }

    private fun buildFourPointSparklePath(cx: Float, cy: Float, r: Float): Path {
        val inner = r * 0.3f
        return Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + inner, cy - inner)
            lineTo(cx + r, cy)
            lineTo(cx + inner, cy + inner)
            lineTo(cx, cy + r)
            lineTo(cx - inner, cy + inner)
            lineTo(cx - r, cy)
            lineTo(cx - inner, cy - inner)
            close()
        }
    }
}
