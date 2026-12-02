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
        val secondaryColor: Int,
        val sparkColor: Int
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
        val sc = (0.92f + tallFactor * 0.14f).coerceIn(0.92f, 1.06f)

        // 1. Nền đỏ Tết ấm áp bo góc theo khung kính widget
        val cornerR = h * 0.142f
        val bgRect = RectF(1f, 1f, w - 1f, h - 1f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(
                    Color.argb(135, 153, 27, 27),
                    Color.argb(165, 127, 29, 29),
                    Color.argb(205, 69, 26, 3)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(bgRect, cornerR, cornerR, bgPaint)

        val cx = w * 0.51f
        val groundY = h * 0.535f
        val roofY = groundY - 124f * sc

        // 2. Mây (cả mây to lẫn mây nhỏ) nằm SAU cột nhà để tạo chiều sâu ở xa
        drawWeatherSyncedCloudsBehindPillars(canvas, cx, roofY, sc, weatherEffect)

        // 3. Mái hiên, xà ngang, 3 cột trụ & cặp câu đối ĐÈ LÊN mây
        val cols = floatArrayOf(cx - 162f * sc, cx, cx + 162f * sc)
        canvas.drawRect(
            cx - 188f * sc, roofY - 13f * sc, cx + 188f * sc, roofY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(165, 92, 35, 14) }
        )
        canvas.drawRect(
            cx - 178f * sc, roofY, cx + 178f * sc, roofY + 9f * sc,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 120, 53, 15) }
        )
        for (px in cols) {
            canvas.drawRect(
                px - 6.2f * sc, roofY + 9f * sc, px + 6.2f * sc, groundY,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(242, 69, 26, 3) }
            )
            canvas.drawRect(
                px - 3.2f * sc, roofY + 9f * sc, px - 1.2f * sc, groundY,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, 217, 119, 6) }
            )
        }
        for (cqx in floatArrayOf((cols[0] + cols[1]) * 0.5f, (cols[1] + cols[2]) * 0.5f)) {
            val sr = RectF(cqx - 6.8f * sc, roofY + 18f * sc, cqx + 6.8f * sc, roofY + 82f * sc)
            canvas.drawRoundRect(sr, 2f * sc, 2f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 220, 38, 38) })
            canvas.drawRoundRect(sr, 2f * sc, 2f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(253, 224, 71)
                style = Paint.Style.STROKE
                strokeWidth = 1.2f * sc
            })
        }

        // 4. Hào quang bếp lửa & sân gạch nền
        canvas.drawCircle(
            cx, groundY - 18f * sc, 152f * sc,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, groundY - 18f * sc, 152f * sc,
                    intArrayOf(Color.argb(155, 253, 186, 116), Color.argb(75, 234, 88, 12), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawOval(
            RectF(cx - 205f * sc, groundY - 4f * sc, cx + 205f * sc, groundY + 10f * sc),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(195, 146, 64, 14) }
        )

        return out
    }

    fun renderForeground(context: Context, aspectRatio: Float = 2.15f): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val sc = (0.92f + tallFactor * 0.14f).coerceIn(0.92f, 1.06f)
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
            weatherEffect == "THUNDER" -> 210
            weatherEffect == "RAIN" || weatherEffect == "CLOUD" -> 185
            isCloudy -> 145
            else -> 90
        }
        val smallAlpha = if (isCloudy) 170 else 135

        val darkCloud = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(mainAlpha, if (isHeavy) 30 else 51, if (isHeavy) 41 else 65, if (isHeavy) 59 else 85)
            maskFilter = BlurMaskFilter(11f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        val lightRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((mainAlpha * 0.75f).toInt().coerceIn(50, 185), 148, 163, 184)
            maskFilter = BlurMaskFilter(9f * sc, BlurMaskFilter.Blur.NORMAL)
        }

        for (p in arrayOf(
            floatArrayOf(cx - 182f, 8f, 21f),
            floatArrayOf(cx - 158f, 4f, 26f),
            floatArrayOf(cx + 8f, 5f, 27f),
            floatArrayOf(cx + 33f, 9f, 20f)
        )) {
            canvas.drawCircle(p[0] * sc, (roofY + p[1]) * sc, p[2] * sc, darkCloud)
            canvas.drawCircle(p[0] * sc, (roofY + p[1] - 4.5f) * sc, p[2] * 0.78f * sc, lightRim)
        }

        // Giữ đám mây nhỏ bên phải ở xa phía sau cột
        val smallDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(smallAlpha, 100, 116, 139)
            maskFilter = BlurMaskFilter(8f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        val smallBright = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(smallAlpha, 226, 232, 240)
            maskFilter = BlurMaskFilter(7f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle((cx + 144f) * sc, (roofY + 10f) * sc, 14f * sc, smallDark)
        canvas.drawCircle((cx + 161f) * sc, (roofY + 8f) * sc, 17f * sc, smallDark)
        canvas.drawCircle((cx + 159f) * sc, (roofY + 4f) * sc, 13f * sc, smallBright)
    }

    private fun drawDetailedFireworks(canvas: Canvas, w: Float, h: Float, sc: Float) {
        val rng = Random(20261202L)
        val bursts = listOf(
            FireworkBurst(0.24f, 0.17f, 44f, Color.rgb(253, 224, 71), Color.rgb(251, 113, 133), Color.rgb(254, 249, 195)),
            FireworkBurst(0.74f, 0.18f, 42f, Color.rgb(251, 146, 60), Color.rgb(253, 224, 71), Color.rgb(125, 211, 252)),
            FireworkBurst(0.49f, 0.12f, 38f, Color.rgb(244, 114, 182), Color.rgb(250, 204, 21), Color.rgb(254, 240, 138))
        )

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        for (b in bursts) {
            val bx = w * b.xRatio
            val by = h * b.yRatio
            val rMax = b.baseRadius * sc

            // 1. Quầng sáng tỏa rộng 2 lớp
            glowPaint.shader = RadialGradient(
                bx, by, rMax * 1.45f,
                intArrayOf(
                    Color.argb(115, Color.red(b.primaryColor), Color.green(b.primaryColor), Color.blue(b.primaryColor)),
                    Color.argb(45, Color.red(b.secondaryColor), Color.green(b.secondaryColor), Color.blue(b.secondaryColor)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(bx, by, rMax * 1.45f, glowPaint)

            // 2. Chùm tia pháo hoa dày (48 tia) với độ dài, độ cong nhẹ và vệt sáng chuyển sắc
            val rays = 48
            for (i in 0 until rays) {
                val baseAng = (i * (360.0 / rays) + rng.nextFloat() * 4f) * PI / 180.0
                val isLong = (i % 2 == 0)
                val lengthFactor = if (isLong) (0.78f + rng.nextFloat() * 0.26f) else (0.42f + rng.nextFloat() * 0.28f)
                val innerR = rMax * (0.10f + rng.nextFloat() * 0.08f)
                val outerR = rMax * lengthFactor

                val x1 = bx + (cos(baseAng) * innerR).toFloat()
                val y1 = by + (sin(baseAng) * innerR).toFloat()
                val ctrlAng = baseAng + 0.05
                val midR = (innerR + outerR) * 0.55f
                val cx1 = bx + (cos(ctrlAng) * midR).toFloat()
                val cy1 = by + (sin(ctrlAng) * midR).toFloat() + (1.8f * sc)
                val x2 = bx + (cos(baseAng + 0.09) * outerR).toFloat()
                val y2 = by + (sin(baseAng + 0.09) * outerR).toFloat() + (2.4f * sc)

                val col = when (i % 3) {
                    0 -> b.primaryColor
                    1 -> b.secondaryColor
                    else -> b.sparkColor
                }

                rayPaint.strokeWidth = (if (isLong) 1.8f else 1.15f) * sc
                rayPaint.shader = LinearGradient(
                    x1, y1, x2, y2,
                    intArrayOf(
                        Color.argb(245, 255, 255, 255),
                        Color.argb(220, Color.red(col), Color.green(col), Color.blue(col)),
                        Color.argb(30, Color.red(col), Color.green(col), Color.blue(col))
                    ),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
                val trail = Path().apply {
                    moveTo(x1, y1)
                    quadTo(cx1, cy1, x2, y2)
                }
                canvas.drawPath(trail, rayPaint)

                // Hạt tàn lấp lánh ở đầu tia và quanh rìa
                sparkPaint.color = Color.argb(225, Color.red(col), Color.green(col), Color.blue(col))
                canvas.drawCircle(x2, y2, (if (isLong) 1.7f else 1.25f) * sc, sparkPaint)

                if (i % 4 == 0) {
                    val driftR = outerR * (1.08f + rng.nextFloat() * 0.14f)
                    val sx = bx + (cos(baseAng + 0.12) * driftR).toFloat()
                    val sy = by + (sin(baseAng + 0.12) * driftR).toFloat() + (3.5f * sc)
                    sparkPaint.color = Color.argb(165, 254, 249, 195)
                    canvas.drawCircle(sx, sy, 1.1f * sc, sparkPaint)
                }
            }

            // 3. Tâm nổ sáng rực
            canvas.drawCircle(bx, by, 4.2f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(245, 255, 255, 255) })
        }
    }

    private fun drawTopDecor(canvas: Canvas, w: Float, sc: Float) {
        val topEdge = 8f * sc
        val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(92, 43, 18)
            style = Paint.Style.STROKE
            strokeWidth = 3f * sc
            strokeCap = Paint.Cap.ROUND
        }

        // Cành đào & mai bám sát viền trên và hai mép trái/phải
        canvas.drawPath(
            Path().apply {
                moveTo(0f, topEdge + 10f * sc)
                quadTo(44f * sc, topEdge + 2f * sc, 92f * sc, topEdge + 22f * sc)
            },
            bp
        )
        canvas.drawPath(
            Path().apply {
                moveTo(w, topEdge + 8f * sc)
                quadTo(w - 46f * sc, topEdge + 2f * sc, w - 96f * sc, topEdge + 20f * sc)
            },
            bp
        )

        for (p in arrayOf(
            floatArrayOf(14f * sc, topEdge + 8f * sc, 5.8f * sc),
            floatArrayOf(46f * sc, topEdge + 6f * sc, 6.6f * sc),
            floatArrayOf(78f * sc, topEdge + 16f * sc, 5.5f * sc)
        )) {
            drawFlower(canvas, p[0], p[1], p[2], Color.rgb(251, 113, 133))
        }

        for (p in arrayOf(
            floatArrayOf(w - 14f * sc, topEdge + 7f * sc, 6.0f * sc),
            floatArrayOf(w - 48f * sc, topEdge + 5f * sc, 6.8f * sc),
            floatArrayOf(w - 82f * sc, topEdge + 15f * sc, 5.8f * sc)
        )) {
            drawFlower(canvas, p[0], p[1], p[2], Color.rgb(253, 224, 71))
        }

        // Đèn lồng treo sát viền trên
        for (lx in floatArrayOf(w * 0.15f, w * 0.85f)) {
            val cy = topEdge + 12f * sc
            canvas.drawLine(lx, 0f, lx, cy - 9f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 204, 21); strokeWidth = 2f })
            canvas.drawOval(RectF(lx - 10.5f * sc, cy - 10.5f * sc, lx + 10.5f * sc, cy + 10.5f * sc), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) })
        }
    }

    private fun drawMaiAndTable(canvas: Canvas, cx: Float, groundY: Float, sc: Float) {
        val mx = cx - 124f * sc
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

        val tx = cx + 126f * sc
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
