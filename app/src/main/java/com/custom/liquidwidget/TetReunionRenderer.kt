package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object TetReunionRenderer {

    private data class FireworkBurst(
        val xRatio: Float,
        val yRatio: Float,
        val baseRadius: Float,
        val primaryColor: Int,
        val secondaryColor: Int
    )

    fun renderBackground(
        context: Context,
        aspectRatio: Float = 2.15f,
        weatherEffect: String = "NONE"
    ): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val sc = (0.90f + tallFactor * 0.14f).coerceIn(0.90f, 1.04f)

        val cx = w * 0.51f
        val groundY = h * 0.535f
        val roofY = groundY - 122f * sc

        // 1. Mây (cả mây lớn và mây nhỏ bên phải) nằm SAU cột nhà để tạo cảm giác ở xa
        drawWeatherSyncedCloudsBehindPillars(canvas, cx, roofY, sc, weatherEffect)

        // 2. Mái hiên, xà ngang, 3 cột trụ & cặp câu đối ĐÈ LÊN mây (thu gọn vào giữa, không tràn viền)
        val cols = floatArrayOf(cx - 156f * sc, cx, cx + 156f * sc)
        canvas.drawRect(
            cx - 180f * sc, roofY - 12f * sc, cx + 180f * sc, roofY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(155, 92, 35, 14) }
        )
        canvas.drawRect(
            cx - 170f * sc, roofY, cx + 170f * sc, roofY + 8.5f * sc,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(225, 120, 53, 15) }
        )
        for (px in cols) {
            canvas.drawRect(
                px - 6f * sc, roofY + 8.5f * sc, px + 6f * sc, groundY,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 69, 26, 3) }
            )
            canvas.drawRect(
                px - 3f * sc, roofY + 8.5f * sc, px - 1.2f * sc, groundY,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(90, 217, 119, 6) }
            )
        }
        for (cqx in floatArrayOf((cols[0] + cols[1]) * 0.5f, (cols[1] + cols[2]) * 0.5f)) {
            val sr = RectF(cqx - 6.5f * sc, roofY + 17f * sc, cqx + 6.5f * sc, roofY + 80f * sc)
            canvas.drawRoundRect(sr, 2f * sc, 2f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(225, 220, 38, 38) })
            canvas.drawRoundRect(sr, 2f * sc, 2f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(253, 224, 71)
                style = Paint.Style.STROKE
                strokeWidth = 1.2f * sc
            })
        }

        // 3. Quầng sáng ấm dịu quanh bếp & sân gạch (không phủ nền đỏ đặc tràn viền)
        canvas.drawCircle(
            cx, groundY - 18f * sc, 150f * sc,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, groundY - 18f * sc, 150f * sc,
                    intArrayOf(Color.argb(140, 253, 186, 116), Color.argb(65, 234, 88, 12), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawOval(
            RectF(cx - 195f * sc, groundY - 4f * sc, cx + 195f * sc, groundY + 9f * sc),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(185, 146, 64, 14) }
        )

        return out
    }

    fun renderForeground(context: Context, aspectRatio: Float = 2.15f): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val sc = (0.90f + tallFactor * 0.14f).coerceIn(0.90f, 1.04f)
        val cx = w * 0.51f
        val groundY = h * 0.535f

        drawDetailedFireworks(canvas, w.toFloat(), h.toFloat(), sc)
        drawTopDecor(canvas, w.toFloat(), sc)
        drawMaiAndTable(canvas, cx, groundY, sc)
        drawFamilyAndPot(canvas, cx, groundY, sc)

        return out
    }

    private fun drawWeatherSyncedCloudsBehindPillars(
        canvas: Canvas,
        cx: Float,
        roofY: Float,
        sc: Float,
        weatherEffect: String
    ) {
        val isHeavy = (weatherEffect == "RAIN" || weatherEffect == "THUNDER" || weatherEffect == "CLOUD")
        val isCloudy = isHeavy || (weatherEffect == "SUN_CLOUD" || weatherEffect == "MOON_CLOUD")

        val mainAlpha = when {
            weatherEffect == "THUNDER" -> 200
            weatherEffect == "RAIN" || weatherEffect == "CLOUD" -> 175
            isCloudy -> 140
            else -> 85
        }
        val smallAlpha = if (isCloudy) 165 else 130

        val darkCloud = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(mainAlpha, if (isHeavy) 30 else 51, if (isHeavy) 41 else 65, if (isHeavy) 59 else 85)
            maskFilter = BlurMaskFilter(11f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        val lightRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((mainAlpha * 0.75f).toInt().coerceIn(50, 180), 148, 163, 184)
            maskFilter = BlurMaskFilter(9f * sc, BlurMaskFilter.Blur.NORMAL)
        }

        for (p in arrayOf(
            floatArrayOf(cx - 172f, 8f, 20f),
            floatArrayOf(cx - 150f, 4f, 25f),
            floatArrayOf(cx + 8f, 5f, 26f),
            floatArrayOf(cx + 32f, 9f, 19f)
        )) {
            canvas.drawCircle(p[0] * sc, (roofY + p[1]) * sc, p[2] * sc, darkCloud)
            canvas.drawCircle(p[0] * sc, (roofY + p[1] - 4.5f) * sc, p[2] * 0.78f * sc, lightRim)
        }

        // Đám mây nhỏ bên phải ở xa phía sau cột
        val smallDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(smallAlpha, 100, 116, 139)
            maskFilter = BlurMaskFilter(8f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        val smallBright = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(smallAlpha, 226, 232, 240)
            maskFilter = BlurMaskFilter(7f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle((cx + 136f) * sc, (roofY + 10f) * sc, 13.5f * sc, smallDark)
        canvas.drawCircle((cx + 152f) * sc, (roofY + 8f) * sc, 16f * sc, smallDark)
        canvas.drawCircle((cx + 150f) * sc, (roofY + 4f) * sc, 12.5f * sc, smallBright)
    }

    private fun drawDetailedFireworks(canvas: Canvas, w: Float, h: Float, sc: Float) {
        val rng = Random(20261202L)
        val bursts = listOf(
            FireworkBurst(0.28f, 0.17f, 32f, Color.rgb(253, 224, 71), Color.rgb(248, 113, 113)),
            FireworkBurst(0.72f, 0.18f, 30f, Color.rgb(251, 146, 60), Color.rgb(254, 240, 138)),
            FireworkBurst(0.50f, 0.12f, 27f, Color.rgb(244, 114, 182), Color.rgb(254, 249, 195))
        )

        for (b in bursts) {
            val bx = w * b.xRatio
            val by = h * b.yRatio
            val rMax = b.baseRadius * sc
            val c1 = b.primaryColor
            val c2 = b.secondaryColor

            canvas.drawCircle(
                bx, by, rMax * 1.15f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        bx, by, rMax * 1.15f,
                        intArrayOf(Color.argb(65, Color.red(c1), Color.green(c1), Color.blue(c1)), Color.TRANSPARENT),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
            )

            val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
            val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rays = 24
            for (i in 0 until rays) {
                val ang = (i * (360.0 / rays)) * PI / 180.0
                val ratio = if (i % 2 == 0) (0.72f + rng.nextFloat() * 0.28f) else (0.45f + rng.nextFloat() * 0.25f)
                val innerR = rMax * 0.18f
                val outerR = rMax * ratio
                val x1 = bx + (cos(ang) * innerR).toFloat()
                val y1 = by + (sin(ang) * innerR).toFloat()
                val x2 = bx + (cos(ang) * outerR).toFloat()
                val y2 = by + (sin(ang) * outerR).toFloat()

                val col = if (i % 3 == 0) c2 else c1
                rayPaint.strokeWidth = (if (i % 2 == 0) 1.5f else 1.0f) * sc
                rayPaint.shader = LinearGradient(
                    x1, y1, x2, y2,
                    intArrayOf(Color.argb(220, 255, 255, 255), col, Color.argb(40, Color.red(col), Color.green(col), Color.blue(col))),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawLine(x1, y1, x2, y2, rayPaint)

                tipPaint.color = Color.argb(210, Color.red(col), Color.green(col), Color.blue(col))
                canvas.drawCircle(x2, y2, 1.35f * sc, tipPaint)
            }

            canvas.drawCircle(bx, by, 3.0f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 255, 251, 235) })
        }
    }

    private fun drawTopDecor(canvas: Canvas, w: Float, sc: Float) {
        val leftPad = w * 0.08f
        val rightPad = w * 0.92f
        val topPad = 24f * sc

        val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(92, 43, 18)
            style = Paint.Style.STROKE
            strokeWidth = 2.6f * sc
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(
            Path().apply {
                moveTo(leftPad, topPad + 6f * sc)
                quadTo(leftPad + 36f * sc, topPad + 2f * sc, leftPad + 74f * sc, topPad + 18f * sc)
            },
            bp
        )
        canvas.drawPath(
            Path().apply {
                moveTo(rightPad, topPad + 4f * sc)
                quadTo(rightPad - 38f * sc, topPad, rightPad - 78f * sc, topPad + 16f * sc)
            },
            bp
        )

        for (p in arrayOf(
            floatArrayOf(leftPad + 24f * sc, topPad + 4f * sc, 5.2f * sc),
            floatArrayOf(leftPad + 50f * sc, topPad + 8f * sc, 5.8f * sc),
            floatArrayOf(leftPad + 72f * sc, topPad + 17f * sc, 4.8f * sc)
        )) {
            drawFlower(canvas, p[0], p[1], p[2], Color.rgb(251, 113, 133))
        }

        for (p in arrayOf(
            floatArrayOf(rightPad - 24f * sc, topPad + 3f * sc, 5.5f * sc),
            floatArrayOf(rightPad - 52f * sc, topPad + 7f * sc, 6.0f * sc),
            floatArrayOf(rightPad - 76f * sc, topPad + 15f * sc, 5.0f * sc)
        )) {
            drawFlower(canvas, p[0], p[1], p[2], Color.rgb(253, 224, 71))
        }

        for (lx in floatArrayOf(w * 0.21f, w * 0.79f)) {
            val cy = topPad + 6f * sc
            canvas.drawLine(lx, topPad - 8f * sc, lx, cy - 9f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 204, 21); strokeWidth = 1.8f })
            canvas.drawOval(RectF(lx - 9.5f * sc, cy - 9.5f * sc, lx + 9.5f * sc, cy + 9.5f * sc), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) })
        }
    }

    private fun drawMaiAndTable(canvas: Canvas, cx: Float, groundY: Float, sc: Float) {
        val mx = cx - 122f * sc
        canvas.drawPath(
            Path().apply {
                moveTo(mx - 17f * sc, groundY - 25f * sc)
                lineTo(mx + 17f * sc, groundY - 25f * sc)
                lineTo(mx + 12.5f * sc, groundY)
                lineTo(mx - 12.5f * sc, groundY)
                close()
            },
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) }
        )
        canvas.drawRoundRect(RectF(mx - 19f * sc, groundY - 28f * sc, mx + 19f * sc, groundY - 24f * sc), 3f * sc, 3f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 204, 21) })
        val trunk = Path().apply {
            moveTo(mx, groundY - 25f * sc)
            cubicTo(mx - 10f * sc, groundY - 46f * sc, mx + 11f * sc, groundY - 68f * sc, mx - 3f * sc, groundY - 96f * sc)
        }
        canvas.drawPath(trunk, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(92, 45, 22); style = Paint.Style.STROKE; strokeWidth = 4.2f * sc; strokeCap = Paint.Cap.ROUND })
        for (fl in arrayOf(
            floatArrayOf(-35f, -78f, 6f), floatArrayOf(-22f, -65f, 5.4f), floatArrayOf(-24f, -105f, 5.8f),
            floatArrayOf(-9f, -92f, 6.5f), floatArrayOf(0f, -109f, 5.8f), floatArrayOf(16f, -86f, 6.2f),
            floatArrayOf(35f, -89f, 5.8f), floatArrayOf(27f, -73f, 5.4f)
        )) {
            drawFlower(canvas, mx + fl[0] * sc, groundY + fl[1] * sc, fl[2] * sc, Color.rgb(253, 224, 71))
        }

        val tx = cx + 124f * sc
        val wp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(120, 53, 15) }
        canvas.drawRect(RectF(tx - 20f * sc, groundY - 34f * sc, tx - 16f * sc, groundY), wp)
        canvas.drawRect(RectF(tx + 16f * sc, groundY - 34f * sc, tx + 20f * sc, groundY), wp)
        canvas.drawRoundRect(RectF(tx - 25f * sc, groundY - 39f * sc, tx + 25f * sc, groundY - 33f * sc), 3.5f * sc, 3.5f * sc, wp)
        canvas.drawRect(RectF(tx + 31f * sc, groundY - 48f * sc, tx + 35f * sc, groundY), wp)
        canvas.drawRoundRect(RectF(tx + 22f * sc, groundY - 25f * sc, tx + 44f * sc, groundY - 21f * sc), 2f * sc, 2f * sc, wp)
        canvas.drawOval(RectF(tx + 3f * sc, groundY - 46f * sc, tx + 13f * sc, groundY - 39f * sc), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(209, 250, 229) })
    }

    private fun drawFamilyAndPot(canvas: Canvas, cx: Float, groundY: Float, sc: Float) {
        val members = arrayOf(
            floatArrayOf(-72f, 37f, 9.2f, Color.rgb(29, 78, 216).toFloat(), Color.rgb(241, 245, 249).toFloat(), 1f),
            floatArrayOf(-42f, 33f, 8.2f, Color.rgb(217, 119, 6).toFloat(), Color.rgb(241, 245, 249).toFloat(), 1f),
            floatArrayOf(38f, 22.5f, 6.8f, Color.rgb(239, 68, 68).toFloat(), Color.rgb(30, 27, 24).toFloat(), -1f),
            floatArrayOf(60f, 35f, 8.2f, Color.rgb(220, 38, 38).toFloat(), Color.rgb(30, 27, 24).toFloat(), -1f),
            floatArrayOf(84f, 38f, 9.2f, Color.rgb(202, 138, 4).toFloat(), Color.rgb(30, 27, 24).toFloat(), -1f)
        )
        for (m in members) {
            val px = cx + m[0] * sc
            val bh = m[1] * sc
            val hr = m[2] * sc
            canvas.drawRoundRect(RectF(px - hr * 1.3f, groundY - bh, px + hr * 1.3f, groundY), 6f * sc, 6f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = m[3].toInt() })
            val hy = groundY - bh - hr * 0.85f
            canvas.drawCircle(px, hy, hr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 215, 170) })
            canvas.drawArc(RectF(px - hr, hy - hr, px + hr, hy + hr * 0.6f), 180f, 180f, true, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = m[4].toInt() })
            val ex = px + m[5] * hr * 0.42f
            canvas.drawCircle(ex, hy - 1f * sc, 1.1f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(30, 27, 24) })
            canvas.drawArc(RectF(ex - 3f * sc, hy + 0.5f * sc, ex + 3f * sc, hy + 4.5f * sc), 15f, 150f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(180, 45, 24)
                style = Paint.Style.STROKE
                strokeWidth = 1.3f * sc
                strokeCap = Paint.Cap.ROUND
            })
        }

        canvas.drawRoundRect(RectF(cx - 30f * sc, groundY - 12.5f * sc, cx - 16.5f * sc, groundY), 2f * sc, 2f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 197, 94) })
        canvas.drawPath(
            Path().apply {
                moveTo(cx - 13.5f * sc, groundY - 3f * sc)
                quadTo(cx, groundY - 21f * sc, cx + 13.5f * sc, groundY - 3f * sc)
                close()
            },
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(249, 115, 22) }
        )
        canvas.drawRoundRect(RectF(cx - 16.5f * sc, groundY - 34f * sc, cx + 16.5f * sc, groundY - 11.5f * sc), 4.5f * sc, 4.5f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(234, 179, 8) })
        canvas.drawRoundRect(RectF(cx - 18f * sc, groundY - 36.5f * sc, cx + 18f * sc, groundY - 33f * sc), 2.5f * sc, 2.5f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 249, 195) })
    }

    private fun drawFlower(canvas: Canvas, bx: Float, by: Float, r: Float, color: Int) {
        val pp = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        for (i in 0 until 5) {
            val ang = (i * 72.0 - 90.0) * PI / 180.0
            canvas.drawCircle(bx + (cos(ang) * r * 0.56f).toFloat(), by + (sin(ang) * r * 0.56f).toFloat(), r * 0.45f, pp)
        }
        canvas.drawCircle(bx, by, r * 0.25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.rgb(220, 38, 38) })
    }
}
