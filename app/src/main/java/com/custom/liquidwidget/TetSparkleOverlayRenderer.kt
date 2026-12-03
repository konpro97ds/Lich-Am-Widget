package com.custom.liquidwidget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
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
        val progress: Float,
        val primaryColor: Int,
        val secondaryColor: Int,
        val sparkles: List<SparklePoint>
    )

    private val sparklePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
    }

    private val palette = intArrayOf(
        Color.parseColor("#FFD54F"),
        Color.parseColor("#FF80AB"),
        Color.parseColor("#40C4FF"),
        Color.parseColor("#69F0AE"),
        Color.parseColor("#EA80FC"),
        Color.parseColor("#FFFFFF")
    )

    fun renderSparkleFrame(
        width: Int,
        height: Int,
        frameIndex: Long,
        stepSec: Double = 0.13
    ): Bitmap {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val sc = (min(safeW, safeH) / 240f).coerceIn(0.65f, 2.2f)
        val clusters = listOf(
            buildCluster(frameIndex, stepSec, sc, 0.25f, 0.28f, 0L),
            buildCluster(frameIndex, stepSec, sc, 0.75f, 0.25f, 3L),
            buildCluster(frameIndex, stepSec, sc, 0.50f, 0.34f, 6L)
        )

        for (cluster in clusters) {
            drawCluster(canvas, cluster, sc)
        }

        return bitmap
    }

    private fun buildCluster(
        index: Long,
        stepSec: Double,
        sc: Float,
        xRatio: Float,
        yRatio: Float,
        phaseOffset: Long
    ): BurstCluster {
        val cycleFrames = 14L
        val localStep = ((index + phaseOffset) % cycleFrames + cycleFrames) % cycleFrames
        val progress = (localStep.toFloat() / (cycleFrames - 1f)).coerceIn(0f, 1f)

        val baseW = 360f * sc
        val baseH = 160f * sc
        val cx = baseW * xRatio
        val cy = baseH * yRatio

        val colorIdx = (((index + phaseOffset) / cycleFrames) % palette.size).toInt()
        val primaryColor = palette[colorIdx]
        val secondaryColor = palette[(colorIdx + 1) % palette.size]

        val sparkles = mutableListOf<SparklePoint>()
        val rayCount = 8
        val maxRadius = (24f + (localStep % 4L) * 4f) * sc * progress
        val t = (index + phaseOffset) * stepSec

        for (i in 0 until rayCount) {
            val angle = (2.0 * PI * i / rayCount) + (t * 0.35)
            val dist = maxRadius * (0.85f + 0.25f * sin(t * 4.0 + i).toFloat())
            val sx = cx + cos(angle).toFloat() * dist
            val sy = cy + sin(angle).toFloat() * dist

            val twinkle = ((sin(t * 7.0 + i * 1.7) + 1.0) * 0.5)
            val alpha = ((1f - progress * 0.55f) * (110 + (twinkle * 145).toInt()))
                .toInt()
                .coerceIn(0, 255)

            sparkles.add(
                SparklePoint(
                    x = sx,
                    y = sy,
                    radius = (2.6f + twinkle.toFloat() * 2.4f) * sc,
                    color = if (i % 2 == 0) primaryColor else secondaryColor,
                    alpha = alpha,
                    isStar = (i + localStep.toInt()) % 2 == 0
                )
            )
        }

        return BurstCluster(
            cx = cx,
            cy = cy,
            progress = progress,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
            sparkles = sparkles
        )
    }

    private fun drawCluster(canvas: Canvas, cluster: BurstCluster, sc: Float) {
        val rayLen = (14f + cluster.progress * 18f) * sc
        val rayAlpha = ((1f - cluster.progress * 0.65f) * 210f)
            .toInt()
            .coerceIn(0, 255)

        rayPaint.color = cluster.primaryColor
        rayPaint.alpha = rayAlpha
        rayPaint.strokeWidth = (2.0f * sc).coerceAtLeast(1.2f)

        val arms = 8
        for (i in 0 until arms) {
            val angle = 2.0 * PI * i / arms
            val endX = cluster.cx + cos(angle).toFloat() * rayLen
            val endY = cluster.cy + sin(angle).toFloat() * rayLen
            canvas.drawLine(cluster.cx, cluster.cy, endX, endY, rayPaint)
        }

        for (sp in cluster.sparkles) {
            sparklePaint.color = sp.color
            sparklePaint.alpha = sp.alpha
            if (sp.isStar) {
                sparklePaint.style = Paint.Style.FILL
                val path = buildFourPointSparklePath(sp.x, sp.y, sp.radius)
                canvas.drawPath(path, sparklePaint)
            } else {
                sparklePaint.style = Paint.Style.FILL
                canvas.drawCircle(sp.x, sp.y, sp.radius * 0.75f, sparklePaint)
            }
        }
    }

    private fun buildFourPointSparklePath(cx: Float, cy: Float, r: Float): Path {
        val inner = r * 0.32f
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
