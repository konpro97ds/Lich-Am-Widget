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

        drawStaticClouds(canvas, cx, roofY, sc, weatherEffect)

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

    /**
     * @param familyStage 0 = chỉ cây mai + đèn lồng, 1 = có ông bà, 2 = đủ cả nhà
     */
    fun renderForeground(context: Context, aspectRatio: Float = 2.15f, familyStage: Int = 2): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val sc = (0.90f + tallFactor * 0.12f).coerceIn(0.90f, 1.02f)
        val cx = w * 0.51f
        val groundY = h * 0.535f
        val roofY = groundY - 118f * sc

        drawFourCornersBranches(canvas, w.toFloat(), h.toFloat(), sc)

        val scene = loadFamilyScene(context, familyStage)
        if (scene != null) {
            // Cảnh gia đình (ảnh trong suốt): vừa chiều cao, đặt giữa widget
            val targetH = h * 0.97f
            val targetW = targetH * scene.width / scene.height
            val left = cx - targetW / 2f
            val top = (h - targetH) / 2f
            canvas.drawBitmap(
                scene, null, RectF(left, top, left + targetW, top + targetH),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            scene.recycle()
        } else {
            // Dự phòng: cảnh vẽ bằng code nếu thiếu ảnh
            drawHousePillarsAndCouplets(canvas, cx, roofY, groundY, sc)
            drawMaiAndTable(canvas, cx, groundY, sc)
            drawFamilyAndPot(canvas, cx, groundY, sc)
        }

        return out
    }

    private fun loadFamilyScene(context: Context, stage: Int): Bitmap? {
        val name = "tet_family_stage${stage.coerceIn(0, 2)}"
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id == 0) return null
        val opts = BitmapFactory.Options().apply { inScaled = false }
        return BitmapFactory.decodeResource(context.resources, id, opts)
    }

    private fun drawStaticClouds(
        canvas: Canvas,
        cx: Float,
        roofY: Float,
        sc: Float,
        weatherEffect: String
    ) {
        val isHeavy = (weatherEffect == "RAIN" || weatherEffect == "THUNDER" || weatherEffect == "CLOUD")
        val isCloudy = isHeavy || (weatherEffect == "SUN_CLOUD" || weatherEffect == "MOON_CLOUD")

        val mainAlpha = when {
            weatherEffect == "THUNDER" -> 215
            weatherEffect == "RAIN" || weatherEffect == "CLOUD" -> 190
            isCloudy -> 155
            else -> 115
        }
        val smallAlpha = if (isCloudy) 180 else 145

        val darkCloud = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(mainAlpha, if (isHeavy) 30 else 51, if (isHeavy) 41 else 65, if (isHeavy) 59 else 85)
            maskFilter = BlurMaskFilter(7f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        val lightRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((mainAlpha * 0.85f).toInt().coerceIn(70, 210), 203, 213, 225)
            maskFilter = BlurMaskFilter(5f * sc, BlurMaskFilter.Blur.NORMAL)
        }

        for (p in arrayOf(
            floatArrayOf(cx - 172f, 8f, 20f),
            floatArrayOf(cx - 148f, 4f, 26f),
            floatArrayOf(cx + 8f, 5f, 27f),
            floatArrayOf(cx + 32f, 9f, 19f)
        )) {
            canvas.drawCircle(p[0] * sc, (roofY + p[1]) * sc, p[2] * sc, darkCloud)
            canvas.drawCircle(p[0] * sc, (roofY + p[1] - 4f) * sc, p[2] * 0.76f * sc, lightRim)
        }

        val smallDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(smallAlpha, 100, 116, 139)
            maskFilter = BlurMaskFilter(5f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        val smallBright = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(smallAlpha, 241, 245, 249)
            maskFilter = BlurMaskFilter(4f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle((cx + 132f) * sc, (roofY + 10f) * sc, 13f * sc, smallDark)
        canvas.drawCircle((cx + 148f) * sc, (roofY + 8f) * sc, 16f * sc, smallDark)
        canvas.drawCircle((cx + 146f) * sc, (roofY + 4f) * sc, 12f * sc, smallBright)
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

    private fun drawFourCornersBranches(canvas: Canvas, w: Float, h: Float, sc: Float) {
        val leftX = 6f * sc
        val rightX = w - 6f * sc
        val topY = 8f * sc
        val midLowY = h * 0.60f

        val branchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(92, 43, 18)
            style = Paint.Style.STROKE
            strokeWidth = 3.2f * sc
            strokeCap = Paint.Cap.ROUND
        }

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
            val ang = (i.toDouble() * 72.0 - 90.0) * PI / 180.0
            canvas.drawCircle(
                bx + (cos(ang) * r.toDouble() * 0.56).toFloat(),
                by + (sin(ang) * r.toDouble() * 0.56).toFloat(),
                r * 0.45f,
                pp
            )
        }
        canvas.drawCircle(bx, by, r * 0.25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.rgb(220, 38, 38) })
    }
}
