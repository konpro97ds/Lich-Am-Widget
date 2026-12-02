package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object TetReunionRenderer {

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
        val sc = (0.90f + tallFactor * 0.12f).coerceIn(0.90f, 1.02f)

        val cornerR = h * 0.142f
        val bgRect = RectF(1f, 1f, w - 1f, h - 1f)
        canvas.drawRoundRect(
            bgRect, cornerR, cornerR,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(
                        Color.argb(145, 153, 27, 27),
                        Color.argb(175, 127, 29, 29),
                        Color.argb(215, 69, 26, 3)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )

        val cx = w * 0.51f
        val groundY = h * 0.535f
        val roofY = groundY - 118f * sc

        // Mây đa tầng có chiều sâu, nằm dưới lớp mây trôi XML và cột nhà
        drawLayeredCloudsBehindPillars(canvas, w.toFloat(), cx, roofY, sc, weatherEffect)

        canvas.drawCircle(
            cx, groundY - 18f * sc, 148f * sc,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, groundY - 18f * sc, 148f * sc,
                    intArrayOf(Color.argb(150, 253, 186, 116), Color.argb(70, 234, 88, 12), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawOval(
            RectF(cx - 196f * sc, groundY - 4f * sc, cx + 196f * sc, groundY + 9f * sc),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 146, 64, 14) }
        )

        return out
    }

    fun renderForeground(context: Context, aspectRatio: Float = 2.15f): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val sc = (0.90f + tallFactor * 0.12f).coerceIn(0.90f, 1.02f)
        val cx = w * 0.51f
        val groundY = h * 0.535f
        val roofY = groundY - 118f * sc

        drawHousePillarsAndCouplets(canvas, cx, roofY, groundY, sc)
        drawFourCornersBranches(canvas, w.toFloat(), h.toFloat(), sc)
        drawMaiAndTable(canvas, cx, groundY, sc)
        drawFamilyAndPot(canvas, cx, groundY, sc)

        return out
    }

    private fun drawHousePillarsAndCouplets(
        canvas: Canvas,
        cx: Float,
        roofY: Float,
        groundY: Float,
        sc: Float
    ) {
        val cols = floatArrayOf(cx - 154f * sc, cx, cx + 154f * sc)
        canvas.drawRect(
            cx - 178f * sc, roofY - 12f * sc, cx + 178f * sc, roofY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(185, 92, 35, 14) }
        )
        canvas.drawRect(
            cx - 168f * sc, roofY, cx + 168f * sc, roofY + 8.5f * sc,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(245, 120, 53, 15) }
        )
        for (px in cols) {
            canvas.drawRect(
                px - 6f * sc, roofY + 8.5f * sc, px + 6f * sc, groundY,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(250, 69, 26, 3) }
            )
            canvas.drawRect(
                px - 3f * sc, roofY + 8.5f * sc, px - 1.2f * sc, groundY,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(105, 217, 119, 6) }
            )
        }
        for (cqx in floatArrayOf((cols[0] + cols[1]) * 0.5f, (cols[1] + cols[2]) * 0.5f)) {
            val sr = RectF(cqx - 6.5f * sc, roofY + 17f * sc, cqx + 6.5f * sc, roofY + 78f * sc)
            canvas.drawRoundRect(sr, 2f * sc, 2f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(240, 220, 38, 38) })
            canvas.drawRoundRect(sr, 2f * sc, 2f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(253, 224, 71)
                style = Paint.Style.STROKE
                strokeWidth = 1.2f * sc
            })
        }
    }

    private fun drawLayeredCloudsBehindPillars(
        canvas: Canvas,
        w: Float,
        cx: Float,
        roofY: Float,
        sc: Float,
        weatherEffect: String
    ) {
        val isHeavy = (weatherEffect == "RAIN" || weatherEffect == "THUNDER" || weatherEffect == "CLOUD")
        val isCloudy = isHeavy || (weatherEffect == "SUN_CLOUD" || weatherEffect == "MOON_CLOUD")

        val baseAlpha = when {
            weatherEffect == "THUNDER" -> 215
            weatherEffect == "RAIN" || weatherEffect == "CLOUD" -> 190
            isCloudy -> 160
            else -> 115
        }

        val backShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((baseAlpha * 0.72f).toInt(), 30, 41, 59)
            maskFilter = BlurMaskFilter(11f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        val midCloud = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(baseAlpha, 71, 85, 105)
            maskFilter = BlurMaskFilter(7f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        val warmHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((baseAlpha * 0.85f).toInt(), 254, 215, 170)
            maskFilter = BlurMaskFilter(5f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        val coolHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((baseAlpha * 0.9f).toInt(), 226, 232, 240)
            maskFilter = BlurMaskFilter(5f * sc, BlurMaskFilter.Blur.NORMAL)
        }

        // Tầng mây xa phía sau mái hiên
        for (p in arrayOf(
            floatArrayOf(cx - 185f, 12f, 22f),
            floatArrayOf(cx - 155f, 5f, 28f),
            floatArrayOf(cx - 65f, 10f, 20f),
            floatArrayOf(cx + 12f, 4f, 28f),
            floatArrayOf(cx + 42f, 11f, 21f)
        )) {
            canvas.drawCircle(p[0] * sc, (roofY + p[1] + 3f) * sc, p[2] * sc, backShadow)
            canvas.drawCircle(p[0] * sc, (roofY + p[1]) * sc, p[2] * 0.9f * sc, midCloud)
            canvas.drawCircle(p[0] * sc, (roofY + p[1] - 4f) * sc, p[2] * 0.65f * sc, warmHighlight)
        }

        // Cụm mây cuộn nhỏ bên phải có ánh bạc nhẹ
        val rx = cx + 138f
        val ry = roofY + 9f
        canvas.drawCircle((rx - 12f) * sc, (ry + 2f) * sc, 13f * sc, midCloud)
        canvas.drawCircle((rx + 8f) * sc, (ry + 1f) * sc, 16f * sc, midCloud)
        canvas.drawCircle((rx + 22f) * sc, (ry + 4f) * sc, 11f * sc, backShadow)
        canvas.drawCircle((rx + 5f) * sc, (ry - 3f) * sc, 11.5f * sc, coolHighlight)

        // Gợn mây mờ nhẹ sát rìa 2 bên tăng độ dày lớp không khí
        canvas.drawOval(
            RectF(-24f * sc, (roofY - 10f) * sc, w * 0.22f, (roofY + 26f) * sc),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((baseAlpha * 0.45f).toInt(), 148, 163, 184)
                maskFilter = BlurMaskFilter(14f * sc, BlurMaskFilter.Blur.NORMAL)
            }
        )
    }

    private fun drawFourCornersBranches(canvas: Canvas, w: Float, h: Float, sc: Float) {
        val leftX = 6f * sc
        val rightX = w - 6f * sc
        val topY = 8f * sc
        val midLowY = h * 0.62f

        val branchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(92, 43, 18)
            style = Paint.Style.STROKE
            strokeWidth = 3.2f * sc
            strokeCap = Paint.Cap.ROUND
        }

        // 2 góc trên
        canvas.drawPath(
            Path().apply {
                moveTo(leftX, topY + 26f * sc)
                quadTo(leftX + 18f * sc, topY + 6f * sc, leftX + 64f * sc, topY + 10f * sc)
            },
            branchPaint
        )
        drawFlower(canvas, leftX + 14f * sc, topY + 14f * sc, 7.5f * sc, Color.rgb(251, 113, 133))
        drawFlower(canvas, leftX + 38f * sc, topY + 9f * sc, 8.2f * sc, Color.rgb(251, 113, 133))
        drawFlower(canvas, leftX + 60f * sc, topY + 11f * sc, 7.0f * sc, Color.rgb(253, 224, 71))

        canvas.drawPath(
            Path().apply {
                moveTo(rightX, topY + 26f * sc)
                quadTo(rightX - 18f * sc, topY + 6f * sc, rightX - 64f * sc, topY + 10f * sc)
            },
            branchPaint
        )
        drawFlower(canvas, rightX - 14f * sc, topY + 14f * sc, 7.6f * sc, Color.rgb(253, 224, 71))
        drawFlower(canvas, rightX - 38f * sc, topY + 9f * sc, 8.4f * sc, Color.rgb(253, 224, 71))
        drawFlower(canvas, rightX - 60f * sc, topY + 11f * sc, 7.2f * sc, Color.rgb(251, 113, 133))

        // Nhánh hoa nhỏ 2 góc dưới (khu vực ngay dưới âm lịch / phía trên dải lịch tuần)
        canvas.drawPath(
            Path().apply {
                moveTo(leftX, midLowY)
                quadTo(leftX + 16f * sc, midLowY - 10f * sc, leftX + 46f * sc, midLowY - 6f * sc)
            },
            branchPaint
        )
        drawFlower(canvas, leftX + 14f * sc, midLowY - 5f * sc, 6.2f * sc, Color.rgb(253, 224, 71))
        drawFlower(canvas, leftX + 36f * sc, midLowY - 7f * sc, 6.6f * sc, Color.rgb(251, 113, 133))

        canvas.drawPath(
            Path().apply {
                moveTo(rightX, midLowY)
                quadTo(rightX - 16f * sc, midLowY - 10f * sc, rightX - 46f * sc, midLowY - 6f * sc)
            },
            branchPaint
        )
        drawFlower(canvas, rightX - 14f * sc, midLowY - 5f * sc, 6.2f * sc, Color.rgb(251, 113, 133))
        drawFlower(canvas, rightX - 36f * sc, midLowY - 7f * sc, 6.6f * sc, Color.rgb(253, 224, 71))
    }

    private fun drawMaiAndTable(canvas: Canvas, cx: Float, groundY: Float, sc: Float) {
        val mx = cx - 118f * sc
        canvas.drawPath(
            Path().apply {
                moveTo(mx - 16f * sc, groundY - 24f * sc)
                lineTo(mx + 16f * sc, groundY - 24f * sc)
                lineTo(mx + 12f * sc, groundY)
                lineTo(mx - 12f * sc, groundY)
                close()
            },
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) }
        )
        canvas.drawRoundRect(RectF(mx - 18f * sc, groundY - 27f * sc, mx + 18f * sc, groundY - 23f * sc), 3f * sc, 3f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 204, 21) })
        val trunk = Path().apply {
            moveTo(mx, groundY - 24f * sc)
            cubicTo(mx - 9f * sc, groundY - 44f * sc, mx + 10f * sc, groundY - 64f * sc, mx - 3f * sc, groundY - 90f * sc)
        }
        canvas.drawPath(trunk, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(92, 45, 22); style = Paint.Style.STROKE; strokeWidth = 4f * sc; strokeCap = Paint.Cap.ROUND })
        for (fl in arrayOf(
            floatArrayOf(-33f, -73f, 5.6f), floatArrayOf(-20f, -61f, 5f), floatArrayOf(-22f, -98f, 5.4f),
            floatArrayOf(-8f, -86f, 6f), floatArrayOf(0f, -102f, 5.4f), floatArrayOf(15f, -81f, 5.8f),
            floatArrayOf(33f, -84f, 5.4f), floatArrayOf(25f, -69f, 5f)
        )) {
            drawFlower(canvas, mx + fl[0] * sc, groundY + fl[1] * sc, fl[2] * sc, Color.rgb(253, 224, 71))
        }

        val tx = cx + 120f * sc
        val wp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(120, 53, 15) }
        canvas.drawRect(RectF(tx - 19f * sc, groundY - 32f * sc, tx - 15f * sc, groundY), wp)
        canvas.drawRect(RectF(tx + 15f * sc, groundY - 32f * sc, tx + 19f * sc, groundY), wp)
        canvas.drawRoundRect(RectF(tx - 24f * sc, groundY - 37f * sc, tx + 24f * sc, groundY - 31f * sc), 3.5f * sc, 3.5f * sc, wp)
        canvas.drawRect(RectF(tx + 29f * sc, groundY - 45f * sc, tx + 33f * sc, groundY), wp)
        canvas.drawRoundRect(RectF(tx + 21f * sc, groundY - 24f * sc, tx + 41f * sc, groundY - 20f * sc), 2f * sc, 2f * sc, wp)
        canvas.drawOval(RectF(tx + 3f * sc, groundY - 43f * sc, tx + 12f * sc, groundY - 36f * sc), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(209, 250, 229) })
    }

    private fun drawFamilyAndPot(canvas: Canvas, cx: Float, groundY: Float, sc: Float) {
        val members = arrayOf(
            floatArrayOf(-68f, 35f, 8.8f, Color.rgb(29, 78, 216).toFloat(), Color.rgb(241, 245, 249).toFloat(), 1f),
            floatArrayOf(-40f, 31f, 7.8f, Color.rgb(217, 119, 6).toFloat(), Color.rgb(241, 245, 249).toFloat(), 1f),
            floatArrayOf(36f, 21.5f, 6.5f, Color.rgb(239, 68, 68).toFloat(), Color.rgb(30, 27, 24).toFloat(), -1f),
            floatArrayOf(57f, 33f, 7.8f, Color.rgb(220, 38, 38).toFloat(), Color.rgb(30, 27, 24).toFloat(), -1f),
            floatArrayOf(80f, 36f, 8.8f, Color.rgb(202, 138, 4).toFloat(), Color.rgb(30, 27, 24).toFloat(), -1f)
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

        canvas.drawRoundRect(RectF(cx - 28f * sc, groundY - 12f * sc, cx - 15f * sc, groundY), 2f * sc, 2f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 197, 94) })
        canvas.drawPath(
            Path().apply {
                moveTo(cx - 13f * sc, groundY - 3f * sc)
                quadTo(cx, groundY - 20f * sc, cx + 13f * sc, groundY - 3f * sc)
                close()
            },
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(249, 115, 22) }
        )
        canvas.drawRoundRect(RectF(cx - 15.5f * sc, groundY - 32f * sc, cx + 15.5f * sc, groundY - 11f * sc), 4.5f * sc, 4.5f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(234, 179, 8) })
        canvas.drawRoundRect(RectF(cx - 17f * sc, groundY - 34.5f * sc, cx + 17f * sc, groundY - 31f * sc), 2.5f * sc, 2.5f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 249, 195) })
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
