package com.custom.liquidwidget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.sin

/**
 * Mặt trời HÀO QUANG vẽ trực tiếp trong ứng dụng (đúng tỉ lệ nên luôn tròn, không bị kéo giãn):
 * vầng sáng lan toả + tia nắng thon dài nhạt dần + các vòng hào quang + lõi nhiều lớp.
 * Dùng cho trời quang (CLEAR), nắng (SUN: có một ít mây) và nắng nhiều mây (SUN_CLOUD).
 */
object SunRenderer {

    /** Tâm mặt trời theo tỉ lệ ảnh nền, bán kính lõi theo chiều cao ảnh. */
    const val FX = 0.74f
    const val FY = 0.28f
    const val R_FRAC = 0.115f

    private const val BASE_H = 400f

    fun cloudLevel(effectType: String): Int = when (effectType) {
        "SUN" -> 1
        "SUN_CLOUD" -> 2
        else -> 0
    }

    fun render(aspectRatio: Float, cloudLevel: Int): Bitmap {
        val h = BASE_H.toInt()
        val w = (BASE_H * aspectRatio).toInt().coerceIn(440, 1020)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = w * FX
        val cy = h * FY
        val r = h * R_FRAC

        // 1) vầng sáng lan toả
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, r * 4.4f,
                intArrayOf(
                    Color.argb(135, 255, 236, 160),
                    Color.argb(80, 255, 214, 110),
                    Color.argb(26, 255, 196, 70),
                    Color.argb(0, 255, 190, 60)
                ),
                floatArrayOf(0f, 0.28f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(cx, cy, r * 4.4f, glow)

        // 2) tia nắng: 16 tia thon, tia dài xen tia ngắn, nhạt dần về phía đầu tia
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, r * 3.0f,
                intArrayOf(
                    Color.argb(0, 255, 236, 140),
                    Color.argb(175, 255, 236, 140),
                    Color.argb(0, 255, 224, 110)
                ),
                floatArrayOf(0f, 0.38f, 1f),
                Shader.TileMode.CLAMP
            )
            maskFilter = BlurMaskFilter(1.8f, BlurMaskFilter.Blur.NORMAL)
        }
        for (i in 0 until 16) {
            val a = 2.0 * Math.PI * i / 16
            val long = i % 2 == 0
            val tip = r * if (long) 2.9f else 2.25f
            val half = if (long) 0.095 else 0.075
            val path = Path().apply {
                moveTo((cx + cos(a - half) * r * 1.15).toFloat(), (cy + sin(a - half) * r * 1.15).toFloat())
                lineTo((cx + cos(a + half) * r * 1.15).toFloat(), (cy + sin(a + half) * r * 1.15).toFloat())
                lineTo((cx + cos(a) * tip).toFloat(), (cy + sin(a) * tip).toFloat())
                close()
            }
            rayPaint.alpha = if (long) 235 else 170
            c.drawPath(path, rayPaint)
        }

        // 3) các vòng hào quang
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            maskFilter = BlurMaskFilter(1.2f, BlurMaskFilter.Blur.NORMAL)
        }
        val rings = arrayOf(floatArrayOf(1.55f, 62f), floatArrayOf(1.95f, 40f), floatArrayOf(2.45f, 24f))
        for (rg in rings) {
            ring.color = Color.argb(rg[1].toInt(), 255, 238, 170)
            c.drawCircle(cx, cy, r * rg[0], ring)
        }

        // 4) lõi mặt trời
        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, r,
                intArrayOf(
                    Color.argb(250, 255, 253, 232),
                    Color.argb(245, 255, 232, 120),
                    Color.argb(235, 255, 190, 40),
                    Color.argb(0, 255, 170, 20)
                ),
                floatArrayOf(0f, 0.55f, 0.92f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(cx, cy, r, core)

        // 5) mây dịu, mờ trong, gọn để không bị chói và không đè chữ thời tiết
        if (cloudLevel == 1) {
            cloud(c, cx - r * 2.2f, cy + r * 1.05f, 0.85f, 115)
        } else if (cloudLevel >= 2) {
            cloud(c, cx - r * 0.25f, cy + r * 0.95f, 1.25f, 125)
            cloud(c, cx - r * 2.0f, cy + r * 1.15f, 1.0f, 105)
        }
        return bmp
    }

    private fun cloud(c: Canvas, x: Float, y: Float, s: Float, alpha: Int) {
        val u = 24f * s
        val parts = arrayOf(
            floatArrayOf(-0.95f, 0.14f, 0.82f),
            floatArrayOf(0f, 0f, 1.02f),
            floatArrayOf(0.95f, 0.16f, 0.82f),
            floatArrayOf(0.15f, 0.34f, 0.84f),
            floatArrayOf(-0.45f, 0.30f, 0.72f)
        )
        val blurRadius = (12f * s).coerceIn(8f, 22f)
        val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.42f).toInt(), 148, 163, 184)
            maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, 241, 245, 249)
            maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
        }
        for (p in parts) c.drawCircle(x + p[0] * u, y + p[1] * u + u * 0.14f, p[2] * u, shade)
        for (p in parts) c.drawCircle(x + p[0] * u, y + p[1] * u, p[2] * u, body)
    }

    /**
     * Khoảng đệm (px) để khung chứa lớp lấp lánh là HÌNH VUÔNG nằm đúng tâm mặt trời trong ảnh nền.
     * Ảnh nền hiển thị kiểu fitCenter trong vùng widget (trừ lề 5dp mỗi cạnh).
     */
    fun overlayPaddingPx(context: Context, widthDp: Int, heightDp: Int, aspectRatio: Float): IntArray {
        val d = context.resources.displayMetrics.density
        val bh = BASE_H
        val bw = (BASE_H * aspectRatio).toInt().coerceIn(440, 1020).toFloat()
        val vw = (widthDp - 10).coerceAtLeast(60).toFloat()
        val vh = (heightDp - 10).coerceAtLeast(40).toFloat()
        val s = minOf(vw / bw, vh / bh)
        val offX = (vw - bw * s) / 2f
        val offY = (vh - bh * s) / 2f
        val cx = 5f + offX + FX * bw * s
        val cy = 5f + offY + FY * bh * s
        val half = 2.9f * R_FRAC * bh * s
        val left = (cx - half).coerceAtLeast(0f)
        val top = (cy - half).coerceAtLeast(0f)
        val right = (widthDp - cx - half).coerceAtLeast(0f)
        val bottom = (heightDp - cy - half).coerceAtLeast(0f)
        return intArrayOf((left * d).toInt(), (top * d).toInt(), (right * d).toInt(), (bottom * d).toInt())
    }
}
