package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object TetReunionRenderer {

    /**
     * LỚP NỀN PHÍA SAU (nằm dưới mây):
     * Bầu trời xuân ấm áp, mái hiên gỗ cổ truyền, câu đối đỏ chúc Tết & cành mai/đào viền trên.
     */
    fun renderBackground(aspectRatio: Float = 2.15f): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val sc = (0.94f + tallFactor * 0.14f).coerceIn(0.94f, 1.08f)

        // 1. Nền trời xuân hoàng hôn / đêm giao thừa ấm áp (không pháo hoa)
        val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(
                    Color.argb(120, 127, 29, 29),
                    Color.argb(155, 153, 27, 27),
                    Color.argb(185, 69, 26, 3)
                ),
                floatArrayOf(0f, 0.50f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), skyPaint)

        // 2. Mái hiên nhà cổ & cột gỗ ấm cúng ở hậu cảnh
        val cx = w * 0.51f
        val groundY = h * 0.535f
        val roofY = groundY - 128f * sc

        // Xà ngang mái hiên gỗ nâu trầm
        val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, roofY - 12f * sc, 0f, roofY + 8f * sc,
                intArrayOf(Color.argb(190, 69, 26, 3), Color.argb(210, 120, 53, 15)),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(cx - 185f * sc, roofY, cx + 185f * sc, roofY + 9f * sc, beamPaint)

        // Ngói âm dương mờ phía trên xà ngang
        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(135, 92, 35, 14)
        }
        canvas.drawRect(cx - 195f * sc, roofY - 14f * sc, cx + 195f * sc, roofY, tilePaint)

        // 2 cột gỗ cổ 2 bên hiên nhà + cặp câu đối đỏ viền vàng
        val pillarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(165, 69, 26, 3)
        }
        val leftPillarX = cx - 168f * sc
        val rightPillarX = cx + 168f * sc
        canvas.drawRect(leftPillarX - 6f * sc, roofY + 9f * sc, leftPillarX + 6f * sc, groundY, pillarPaint)
        canvas.drawRect(rightPillarX - 6f * sc, roofY + 9f * sc, rightPillarX + 6f * sc, groundY, pillarPaint)

        drawCoupletScroll(canvas, leftPillarX, roofY + 18f * sc, 64f * sc, sc)
        drawCoupletScroll(canvas, rightPillarX, roofY + 18f * sc, 64f * sc, sc)

        // 3. Cành đào góc trái trên & cành mai vàng góc phải trên
        drawTopCornerDecor(canvas, w.toFloat(), sc)

        return out
    }

    /**
     * LỚP TIỀN CẢNH (nằm TRÊN mây):
     * Gia đình ông bà, ba mẹ & bé sum vầy bên nồi bánh chưng đỏ lửa,
     * chậu hoa mai vàng 3D và bộ bàn ghế gỗ xưa.
     */
    fun renderForeground(aspectRatio: Float = 2.15f): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val sc = (0.94f + tallFactor * 0.14f).coerceIn(0.94f, 1.08f)

        val cx = w * 0.51f
        val groundY = h * 0.535f

        // Hào quang ấm áp của bếp lửa hồng hắt sáng lên gia đình
        val fireGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, groundY - 18f * sc, 150f * sc,
                intArrayOf(
                    Color.argb(145, 253, 186, 116),
                    Color.argb(70, 234, 88, 12),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, groundY - 18f * sc, 150f * sc, fireGlow)

        // Nền sân gạch cổ & bóng đổ tiếp xúc
        val floorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - 215f * sc, groundY - 4f * sc, cx + 215f * sc, groundY + 12f * sc,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(175, 120, 53, 15),
                    Color.argb(205, 146, 64, 14),
                    Color.argb(175, 120, 53, 15),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawOval(RectF(cx - 220f * sc, groundY - 5f * sc, cx + 220f * sc, groundY + 11f * sc), floorPaint)

        val contactShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(115, 28, 10, 0)
            maskFilter = BlurMaskFilter(4f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawOval(RectF(cx - 150f * sc, groundY - 2f * sc, cx + 165f * sc, groundY + 5f * sc), contactShadow)

        drawApricotPot(canvas, cx - 128f * sc, groundY, sc)
        drawAntiqueTableSet(canvas, cx + 130f * sc, groundY, sc)
        drawFamilyAroundPot(canvas, cx, groundY, sc)
        drawBanhChungPot(canvas, cx, groundY, sc)

        return out
    }

    private fun drawCoupletScroll(canvas: Canvas, x: Float, topY: Float, len: Float, sc: Float) {
        val scrollRed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 220, 38, 38)
        }
        val scrollGold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(253, 224, 71)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * sc
        }
        val rect = RectF(x - 6.5f * sc, topY, x + 6.5f * sc, topY + len)
        canvas.drawRoundRect(rect, 2f * sc, 2f * sc, scrollRed)
        canvas.drawRoundRect(rect, 2f * sc, 2f * sc, scrollGold)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 240, 138) }
        for (i in 1..4) {
            val cy = topY + (len * i / 5f)
            canvas.drawCircle(x, cy, 1.6f * sc, dotPaint)
        }
    }

    private fun drawTopCornerDecor(canvas: Canvas, w: Float, sc: Float) {
        val branchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(92, 43, 18)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 3.2f * sc
        }

        // Cành đào góc trên bên trái
        val peachBranch = Path().apply {
            moveTo(0f, 26f * sc)
            quadTo(48f * sc, 22f * sc, 96f * sc, 42f * sc)
        }
        canvas.drawPath(peachBranch, branchPaint)
        drawPinkBlossom(canvas, 34f * sc, 24f * sc, 6.2f * sc)
        drawPinkBlossom(canvas, 64f * sc, 29f * sc, 7.0f * sc)
        drawPinkBlossom(canvas, 92f * sc, 41f * sc, 5.8f * sc)

        // Cành mai vàng góc trên bên phải
        val apricotBranch = Path().apply {
            moveTo(w, 24f * sc)
            quadTo(w - 52f * sc, 20f * sc, w - 104f * sc, 40f * sc)
        }
        canvas.drawPath(apricotBranch, branchPaint)
        drawYellowBlossom(canvas, w - 32f * sc, 23f * sc, 6.8f * sc)
        drawYellowBlossom(canvas, w - 66f * sc, 28f * sc, 7.4f * sc)
        drawYellowBlossom(canvas, w - 98f * sc, 39f * sc, 6.0f * sc)

        // Lồng đèn đỏ treo 2 bên mép trên
        drawHangingLantern(canvas, 118f * sc, 6f * sc, 12f * sc)
        drawHangingLantern(canvas, w - 124f * sc, 6f * sc, 12f * sc)
    }

    private fun drawHangingLantern(canvas: Canvas, lx: Float, topY: Float, r: Float) {
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(250, 204, 21)
            strokeWidth = 2.0f
        }
        val cy = topY + r * 1.45f
        canvas.drawLine(lx, topY, lx, cy - r, goldPaint)
        canvas.drawLine(lx, cy + r, lx, cy + r * 1.65f, goldPaint)

        val lanternPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                lx - r * 0.25f, cy - r * 0.25f, r * 1.2f,
                intArrayOf(Color.rgb(254, 202, 202), Color.rgb(220, 38, 38), Color.rgb(127, 29, 29)),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawOval(RectF(lx - r * 0.92f, cy - r, lx + r * 0.92f, cy + r), lanternPaint)
        canvas.drawRect(RectF(lx - r * 0.45f, cy - r * 1.12f, lx + r * 0.45f, cy - r * 0.86f), goldPaint)
        canvas.drawRect(RectF(lx - r * 0.45f, cy + r * 0.86f, lx + r * 0.45f, cy + r * 1.12f), goldPaint)
    }

    private fun drawPinkBlossom(canvas: Canvas, bx: Float, by: Float, r: Float) {
        val petalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                bx, by, r,
                intArrayOf(Color.rgb(255, 241, 242), Color.rgb(251, 113, 133), Color.rgb(225, 29, 72)),
                floatArrayOf(0.2f, 0.75f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        for (i in 0 until 5) {
            val ang = (i * 72.0 - 90.0) * PI / 180.0
            val px = bx + (cos(ang) * r * 0.56f).toFloat()
            val py = by + (sin(ang) * r * 0.56f).toFloat()
            canvas.drawCircle(px, py, r * 0.46f, petalPaint)
        }
        canvas.drawCircle(bx, by, r * 0.26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(253, 224, 71) })
    }

    private fun drawApricotPot(canvas: Canvas, x: Float, groundY: Float, sc: Float) {
        val potPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                x - 19f * sc, groundY - 26f * sc, x + 19f * sc, groundY,
                intArrayOf(Color.rgb(248, 113, 113), Color.rgb(220, 38, 38), Color.rgb(127, 29, 29)),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val potPath = Path().apply {
            moveTo(x - 18f * sc, groundY - 26f * sc)
            lineTo(x + 18f * sc, groundY - 26f * sc)
            lineTo(x + 13f * sc, groundY)
            lineTo(x - 13f * sc, groundY)
            close()
        }
        canvas.drawPath(potPath, potPaint)

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                x - 20f * sc, groundY - 29f * sc, x + 20f * sc, groundY - 25f * sc,
                intArrayOf(Color.rgb(254, 240, 138), Color.rgb(234, 179, 8), Color.rgb(161, 98, 7)),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(x - 20f * sc, groundY - 29f * sc, x + 20f * sc, groundY - 25f * sc), 3f * sc, 3f * sc, goldPaint)
        val motifPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 253, 224, 71)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * sc
        }
        canvas.drawCircle(x, groundY - 13f * sc, 5.2f * sc, motifPaint)

        val barkShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(67, 28, 12)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 5.0f * sc
        }
        val barkLight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(133, 66, 30)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 2.4f * sc
        }
        val trunk = Path().apply {
            moveTo(x, groundY - 26f * sc)
            cubicTo(x - 10f * sc, groundY - 48f * sc, x + 12f * sc, groundY - 70f * sc, x - 3f * sc, groundY - 100f * sc)
        }
        canvas.drawPath(trunk, barkShadow)
        canvas.drawPath(trunk, barkLight)

        barkShadow.strokeWidth = 3.0f * sc
        val branches = listOf(
            Path().apply {
                moveTo(x - 2f * sc, groundY - 54f * sc)
                quadTo(x - 24f * sc, groundY - 64f * sc, x - 38f * sc, groundY - 80f * sc)
            },
            Path().apply {
                moveTo(x + 3f * sc, groundY - 66f * sc)
                quadTo(x + 26f * sc, groundY - 76f * sc, x + 39f * sc, groundY - 92f * sc)
            },
            Path().apply {
                moveTo(x - 1f * sc, groundY - 82f * sc)
                quadTo(x - 20f * sc, groundY - 96f * sc, x - 26f * sc, groundY - 110f * sc)
            },
            Path().apply {
                moveTo(x + 1f * sc, groundY - 88f * sc)
                quadTo(x + 18f * sc, groundY - 100f * sc, x + 24f * sc, groundY - 112f * sc)
            }
        )
        for (br in branches) canvas.drawPath(br, barkShadow)

        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(74, 222, 128) }
        val leaves = arrayOf(
            floatArrayOf(-34f, -75f), floatArrayOf(-18f, -90f), floatArrayOf(14f, -98f),
            floatArrayOf(35f, -86f), floatArrayOf(24f, -68f), floatArrayOf(-12f, -62f),
            floatArrayOf(6f, -112f)
        )
        for (lf in leaves) {
            canvas.drawOval(
                RectF(x + (lf[0] - 3.4f) * sc, groundY + (lf[1] - 2.0f) * sc, x + (lf[0] + 3.4f) * sc, groundY + (lf[1] + 2.0f) * sc),
                leafPaint
            )
        }

        val blossoms = arrayOf(
            floatArrayOf(-38f, -81f, 6.8f), floatArrayOf(-24f, -68f, 6.0f), floatArrayOf(-26f, -110f, 6.5f),
            floatArrayOf(-10f, -96f, 7.2f), floatArrayOf(0f, -114f, 6.4f), floatArrayOf(17f, -90f, 7.0f),
            floatArrayOf(39f, -93f, 6.5f), floatArrayOf(30f, -76f, 6.0f), floatArrayOf(4f, -72f, 6.4f),
            floatArrayOf(-15f, -79f, 5.8f), floatArrayOf(22f, -112f, 6.2f), floatArrayOf(8f, -104f, 5.6f)
        )
        for (fl in blossoms) {
            drawYellowBlossom(canvas, x + fl[0] * sc, groundY + fl[1] * sc, fl[2] * sc)
        }
    }

    private fun drawYellowBlossom(canvas: Canvas, bx: Float, by: Float, r: Float) {
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(90, 120, 53, 15) }
        canvas.drawCircle(bx, by + r * 0.18f, r * 0.85f, shadow)

        val petalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                bx, by, r,
                intArrayOf(Color.rgb(254, 249, 195), Color.rgb(253, 224, 71), Color.rgb(234, 179, 8)),
                floatArrayOf(0.2f, 0.75f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        for (i in 0 until 5) {
            val ang = (i * 72.0 - 90.0) * PI / 180.0
            val px = bx + (cos(ang) * r * 0.56f).toFloat()
            val py = by + (sin(ang) * r * 0.56f).toFloat()
            canvas.drawCircle(px, py, r * 0.46f, petalPaint)
        }
        canvas.drawCircle(bx, by, r * 0.28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) })
        canvas.drawCircle(bx - r * 0.08f, by - r * 0.08f, r * 0.12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 240, 138) })
    }

    private fun drawAntiqueTableSet(canvas: Canvas, x: Float, groundY: Float, sc: Float) {
        val woodDark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(69, 26, 3) }
        val woodRich = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                x - 26f * sc, groundY - 40f * sc, x + 26f * sc, groundY,
                intArrayOf(Color.rgb(180, 83, 9), Color.rgb(120, 53, 15), Color.rgb(69, 26, 3)),
                null, Shader.TileMode.CLAMP
            )
        }
        val rimGold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 251, 191, 36)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * sc
        }

        val s1X = x - 35f * sc
        canvas.drawRect(RectF(s1X - 9f * sc, groundY - 23f * sc, s1X - 6f * sc, groundY), woodDark)
        canvas.drawRect(RectF(s1X + 6f * sc, groundY - 23f * sc, s1X + 9f * sc, groundY), woodDark)
        canvas.drawRoundRect(RectF(s1X - 13f * sc, groundY - 26f * sc, s1X + 13f * sc, groundY - 22f * sc), 2.5f * sc, 2.5f * sc, woodRich)

        val chX = x + 37f * sc
        canvas.drawRect(RectF(chX - 10f * sc, groundY - 24f * sc, chX - 7f * sc, groundY), woodDark)
        canvas.drawRect(RectF(chX + 8f * sc, groundY - 52f * sc, chX + 11.5f * sc, groundY), woodDark)
        canvas.drawRoundRect(RectF(chX - 5f * sc, groundY - 48f * sc, chX + 10f * sc, groundY - 43f * sc), 2f * sc, 2f * sc, woodRich)
        canvas.drawRect(RectF(chX - 3f * sc, groundY - 37f * sc, chX + 9f * sc, groundY - 34f * sc), woodDark)
        canvas.drawRoundRect(RectF(chX - 14f * sc, groundY - 27f * sc, chX + 12f * sc, groundY - 23f * sc), 2.5f * sc, 2.5f * sc, woodRich)

        canvas.drawRect(RectF(x - 21f * sc, groundY - 35f * sc, x - 17f * sc, groundY), woodDark)
        canvas.drawRect(RectF(x + 17f * sc, groundY - 35f * sc, x + 21f * sc, groundY), woodDark)
        canvas.drawRect(RectF(x - 19f * sc, groundY - 30f * sc, x + 19f * sc, groundY - 26f * sc), woodDark)
        canvas.drawRoundRect(RectF(x - 26f * sc, groundY - 40f * sc, x + 26f * sc, groundY - 34f * sc), 3.5f * sc, 3.5f * sc, woodRich)
        canvas.drawRoundRect(RectF(x - 26f * sc, groundY - 40f * sc, x + 26f * sc, groundY - 34f * sc), 3.5f * sc, 3.5f * sc, rimGold)

        val redLacquer = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) }
        canvas.drawRoundRect(RectF(x - 19f * sc, groundY - 43f * sc, x - 3f * sc, groundY - 40f * sc), 2f * sc, 2f * sc, redLacquer)
        canvas.drawCircle(x - 14f * sc, groundY - 45f * sc, 2.6f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(253, 224, 71) })
        canvas.drawCircle(x - 8f * sc, groundY - 45.5f * sc, 2.8f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(251, 146, 60) })

        val jadePot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                x + 8f * sc, groundY - 45f * sc, 7f * sc,
                intArrayOf(Color.rgb(255, 255, 255), Color.rgb(209, 250, 229), Color.rgb(110, 231, 183)),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawOval(RectF(x + 3f * sc, groundY - 48f * sc, x + 14f * sc, groundY - 40f * sc), jadePot)
        canvas.drawCircle(x + 8.5f * sc, groundY - 49f * sc, 2.0f * sc, redLacquer)
        canvas.drawRoundRect(RectF(x + 15f * sc, groundY - 43f * sc, x + 18.5f * sc, groundY - 40f * sc), 1f * sc, 1f * sc, jadePot)
        canvas.drawRoundRect(RectF(x + 19.5f * sc, groundY - 43f * sc, x + 23f * sc, groundY - 40f * sc), 1f * sc, 1f * sc, jadePot)
    }

    private fun drawFamilyAroundPot(canvas: Canvas, cx: Float, groundY: Float, sc: Float) {
        val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(30, 27, 24) }
        val cheekPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, 244, 63, 94) }
        val smilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(180, 45, 24)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * sc
            strokeCap = Paint.Cap.ROUND
        }
        val goldTrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(253, 224, 71)
            style = Paint.Style.STROKE
            strokeWidth = 1.3f * sc
        }

        fun makeSkinPaint(hx: Float, hy: Float, r: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                hx - r * 0.25f, hy - r * 0.25f, r * 1.25f,
                intArrayOf(Color.rgb(255, 237, 213), Color.rgb(253, 186, 116), Color.rgb(234, 138, 76)),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        // 1. ÔNG (cx - 74)
        val ongX = cx - 74f * sc
        val ongRobe = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                ongX - 15f * sc, groundY - 38f * sc, ongX + 16f * sc, groundY,
                intArrayOf(Color.rgb(96, 165, 250), Color.rgb(29, 78, 216), Color.rgb(30, 58, 138)),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val ongBody = Path().apply {
            moveTo(ongX - 14f * sc, groundY)
            quadTo(ongX - 16f * sc, groundY - 30f * sc, ongX - 6f * sc, groundY - 38f * sc)
            lineTo(ongX + 7f * sc, groundY - 38f * sc)
            quadTo(ongX + 16f * sc, groundY - 25f * sc, ongX + 17f * sc, groundY)
            close()
        }
        canvas.drawPath(ongBody, ongRobe)
        canvas.drawCircle(ongX + 3f * sc, groundY - 21f * sc, 4.2f * sc, goldTrim)
        canvas.drawRoundRect(RectF(ongX + 5f * sc, groundY - 27f * sc, ongX + 21f * sc, groundY - 21f * sc), 3.5f * sc, 3.5f * sc, ongRobe)
        canvas.drawCircle(ongX + 22f * sc, groundY - 24f * sc, 3.0f * sc, makeSkinPaint(ongX + 22f * sc, groundY - 24f * sc, 3.0f * sc))

        val ongHy = groundY - 47f * sc
        canvas.drawCircle(ongX, ongHy, 9.8f * sc, makeSkinPaint(ongX, ongHy, 9.8f * sc))
        val silverHair = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(ongX - 3f * sc, ongHy - 5f * sc, 12f * sc, intArrayOf(Color.WHITE, Color.rgb(203, 213, 225)), null, Shader.TileMode.CLAMP)
        }
        canvas.drawArc(RectF(ongX - 10.2f * sc, ongHy - 10.5f * sc, ongX + 10.2f * sc, ongHy + 6f * sc), 175f, 195f, true, silverHair)
        canvas.drawCircle(ongX + 4.2f * sc, ongHy - 1.2f * sc, 1.1f * sc, eyePaint)
        canvas.drawCircle(ongX + 4.5f * sc, ongHy + 1.8f * sc, 2.2f * sc, cheekPaint)
        canvas.drawArc(RectF(ongX, ongHy + 0.5f * sc, ongX + 6.5f * sc, ongHy + 5.2f * sc), 15f, 145f, false, smilePaint)

        // 2. BÀ (cx - 43)
        val baX = cx - 43f * sc
        val baRobe = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                baX - 12f * sc, groundY - 34f * sc, baX + 13f * sc, groundY,
                intArrayOf(Color.rgb(252, 211, 77), Color.rgb(217, 119, 6), Color.rgb(146, 64, 14)),
                null, Shader.TileMode.CLAMP
            )
        }
        val baBody = Path().apply {
            moveTo(baX - 12f * sc, groundY)
            quadTo(baX - 13f * sc, groundY - 26f * sc, baX - 4f * sc, groundY - 34f * sc)
            lineTo(baX + 6f * sc, groundY - 34f * sc)
            quadTo(baX + 14f * sc, groundY - 22f * sc, baX + 14f * sc, groundY)
            close()
        }
        canvas.drawPath(baBody, baRobe)
        canvas.drawLine(baX + 2f * sc, groundY - 33f * sc, baX + 5f * sc, groundY - 12f * sc, goldTrim)

        val baHy = groundY - 42f * sc
        canvas.drawCircle(baX, baHy, 8.8f * sc, makeSkinPaint(baX, baHy, 8.8f * sc))
        canvas.drawCircle(baX - 7.5f * sc, baHy - 2f * sc, 4.5f * sc, silverHair)
        canvas.drawArc(RectF(baX - 9.2f * sc, baHy - 9.5f * sc, baX + 9.2f * sc, baHy + 5f * sc), 185f, 175f, true, silverHair)
        canvas.drawCircle(baX + 3.8f * sc, baHy - 1.0f * sc, 1.05f * sc, eyePaint)
        canvas.drawCircle(baX + 4.0f * sc, baHy + 1.6f * sc, 2.0f * sc, cheekPaint)
        canvas.drawArc(RectF(baX, baHy + 0.5f * sc, baX + 5.8f * sc, baHy + 4.8f * sc), 15f, 145f, false, smilePaint)

        // 3. BÉ NHỎ (cx + 39)
        val beX = cx + 39f * sc
        val beShirt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                beX - 9f * sc, groundY - 23f * sc, beX + 9f * sc, groundY,
                intArrayOf(Color.rgb(248, 113, 113), Color.rgb(220, 38, 38), Color.rgb(153, 27, 27)),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(beX - 8.5f * sc, groundY - 23f * sc, beX + 8.5f * sc, groundY), 5.5f * sc, 5.5f * sc, beShirt)
        canvas.drawCircle(beX - 2f * sc, groundY - 13f * sc, 2.8f * sc, goldTrim)

        val beHy = groundY - 29.5f * sc
        val darkHair = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(beX, beHy - 4f * sc, 10f * sc, intArrayOf(Color.rgb(68, 64, 60), Color.rgb(24, 24, 27)), null, Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(beX, beHy, 7.2f * sc, makeSkinPaint(beX, beHy, 7.2f * sc))
        canvas.drawArc(RectF(beX - 7.6f * sc, beHy - 8.0f * sc, beX + 7.6f * sc, beHy + 5.5f * sc), 175f, 200f, true, darkHair)
        canvas.drawCircle(beX - 3.2f * sc, beHy - 0.8f * sc, 1.0f * sc, eyePaint)
        canvas.drawCircle(beX - 3.4f * sc, beHy + 1.4f * sc, 1.9f * sc, cheekPaint)
        canvas.drawArc(RectF(beX - 4.8f * sc, beHy + 0.4f * sc, beX + 0.5f * sc, beHy + 4.0f * sc), 20f, 145f, false, smilePaint)

        // 4. MẸ (cx + 62)
        val meX = cx + 62f * sc
        val meRobe = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                meX - 12f * sc, groundY - 36f * sc, meX + 13f * sc, groundY,
                intArrayOf(Color.rgb(248, 113, 113), Color.rgb(220, 38, 38), Color.rgb(153, 27, 27)),
                null, Shader.TileMode.CLAMP
            )
        }
        val meBody = Path().apply {
            moveTo(meX - 12f * sc, groundY)
            quadTo(meX - 12f * sc, groundY - 28f * sc, meX - 4f * sc, groundY - 36f * sc)
            lineTo(meX + 6f * sc, groundY - 36f * sc)
            quadTo(meX + 13f * sc, groundY - 25f * sc, meX + 13f * sc, groundY)
            close()
        }
        canvas.drawPath(meBody, meRobe)
        canvas.drawLine(meX - 2f * sc, groundY - 35f * sc, meX - 5f * sc, groundY - 12f * sc, goldTrim)

        val meHy = groundY - 44f * sc
        canvas.drawCircle(meX, meHy, 8.8f * sc, makeSkinPaint(meX, meHy, 8.8f * sc))
        canvas.drawArc(RectF(meX - 9.4f * sc, meHy - 9.8f * sc, meX + 9.8f * sc, meHy + 9.0f * sc), 185f, 215f, true, darkHair)
        canvas.drawCircle(meX - 3.8f * sc, meHy - 1.0f * sc, 1.05f * sc, eyePaint)
        canvas.drawCircle(meX - 4.0f * sc, meHy + 1.6f * sc, 2.0f * sc, cheekPaint)
        canvas.drawArc(RectF(meX - 5.6f * sc, meHy + 0.5f * sc, meX + 0.4f * sc, meHy + 4.8f * sc), 20f, 145f, false, smilePaint)

        // 5. BA (cx + 87)
        val ba2X = cx + 87f * sc
        val ba2Shirt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                ba2X - 14f * sc, groundY - 39f * sc, ba2X + 15f * sc, groundY,
                intArrayOf(Color.rgb(253, 224, 71), Color.rgb(202, 138, 4), Color.rgb(133, 77, 14)),
                null, Shader.TileMode.CLAMP
            )
        }
        val ba2Body = Path().apply {
            moveTo(ba2X - 14f * sc, groundY)
            quadTo(ba2X - 14f * sc, groundY - 30f * sc, ba2X - 5f * sc, groundY - 39f * sc)
            lineTo(ba2X + 7f * sc, groundY - 39f * sc)
            quadTo(ba2X + 15f * sc, groundY - 27f * sc, ba2X + 15f * sc, groundY)
            close()
        }
        canvas.drawPath(ba2Body, ba2Shirt)
        canvas.drawCircle(ba2X - 3f * sc, groundY - 22f * sc, 4.0f * sc, goldTrim)

        val ba2Hy = groundY - 48f * sc
        canvas.drawCircle(ba2X, ba2Hy, 9.6f * sc, makeSkinPaint(ba2X, ba2Hy, 9.6f * sc))
        canvas.drawArc(RectF(ba2X - 10.0f * sc, ba2Hy - 10.4f * sc, ba2X + 10.0f * sc, ba2Hy + 6f * sc), 180f, 195f, true, darkHair)
        canvas.drawCircle(ba2X - 4.2f * sc, ba2Hy - 1.2f * sc, 1.1f * sc, eyePaint)
        canvas.drawCircle(ba2X - 4.4f * sc, ba2Hy + 1.8f * sc, 2.1f * sc, cheekPaint)
        canvas.drawArc(RectF(ba2X - 6.0f * sc, ba2Hy + 0.5f * sc, ba2X + 0.5f * sc, ba2Hy + 5.0f * sc), 20f, 145f, false, smilePaint)
    }

    private fun drawBanhChungPot(canvas: Canvas, cx: Float, groundY: Float, sc: Float) {
        val bcX = cx - 24f * sc
        val leafDark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(21, 128, 61) }
        val leafBright = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(74, 222, 128) }
        val tiePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 240, 138)
            strokeWidth = 1.1f * sc
        }
        canvas.drawRoundRect(RectF(bcX - 9f * sc, groundY - 6.5f * sc, bcX + 5f * sc, groundY), 2f * sc, 2f * sc, leafDark)
        canvas.drawRoundRect(RectF(bcX - 7f * sc, groundY - 13f * sc, bcX + 7f * sc, groundY - 6.5f * sc), 2f * sc, 2f * sc, leafBright)
        canvas.drawLine(bcX - 2.5f * sc, groundY - 13f * sc, bcX - 2.5f * sc, groundY - 6.5f * sc, tiePaint)
        canvas.drawLine(bcX + 2.5f * sc, groundY - 13f * sc, bcX + 2.5f * sc, groundY - 6.5f * sc, tiePaint)

        val logPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(67, 20, 7)
            strokeWidth = 3.8f * sc
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx - 18f * sc, groundY - 2f * sc, cx + 18f * sc, groundY - 6.5f * sc, logPaint)
        canvas.drawLine(cx - 16f * sc, groundY - 6.5f * sc, cx + 17f * sc, groundY - 2f * sc, logPaint)

        val emberGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 239, 68, 68)
            maskFilter = BlurMaskFilter(5f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawOval(RectF(cx - 16f * sc, groundY - 10f * sc, cx + 16f * sc, groundY), emberGlow)

        val flameOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(249, 115, 22) }
        val flameInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 240, 138) }
        val firePath = Path().apply {
            moveTo(cx - 14f * sc, groundY - 3f * sc)
            quadTo(cx - 17f * sc, groundY - 14f * sc, cx - 7f * sc, groundY - 17f * sc)
            quadTo(cx, groundY - 24f * sc, cx + 7f * sc, groundY - 17f * sc)
            quadTo(cx + 17f * sc, groundY - 14f * sc, cx + 14f * sc, groundY - 3f * sc)
            close()
        }
        canvas.drawPath(firePath, flameOuter)
        canvas.drawOval(RectF(cx - 7.5f * sc, groundY - 14f * sc, cx + 7.5f * sc, groundY - 4f * sc), flameInner)

        val potBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - 17f * sc, groundY - 35f * sc, cx + 17f * sc, groundY - 12f * sc,
                intArrayOf(
                    Color.rgb(180, 83, 9),
                    Color.rgb(253, 224, 71),
                    Color.rgb(217, 119, 6),
                    Color.rgb(120, 53, 15)
                ),
                floatArrayOf(0f, 0.35f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(cx - 17f * sc, groundY - 35f * sc, cx + 17f * sc, groundY - 12f * sc), 4.5f * sc, 4.5f * sc, potBody)

        val potBottomGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(130, 251, 146, 60)
        }
        canvas.drawRoundRect(RectF(cx - 15f * sc, groundY - 18f * sc, cx + 15f * sc, groundY - 12f * sc), 3f * sc, 3f * sc, potBottomGlow)

        val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(120, 53, 15)
            style = Paint.Style.STROKE
            strokeWidth = 2.2f * sc
        }
        canvas.drawArc(RectF(cx - 21f * sc, groundY - 30f * sc, cx - 15f * sc, groundY - 22f * sc), 90f, 180f, false, handlePaint)
        canvas.drawArc(RectF(cx + 15f * sc, groundY - 30f * sc, cx + 21f * sc, groundY - 22f * sc), -90f, 180f, false, handlePaint)

        val lidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - 18.5f * sc, groundY - 37.5f * sc, cx + 18.5f * sc, groundY - 34f * sc,
                intArrayOf(Color.rgb(254, 249, 195), Color.rgb(234, 179, 8)),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(cx - 18.5f * sc, groundY - 37.5f * sc, cx + 18.5f * sc, groundY - 34f * sc), 2.5f * sc, 2.5f * sc, lidPaint)
        canvas.drawCircle(cx, groundY - 39.5f * sc, 2.8f * sc, handlePaint)

        val steamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(130, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2.4f * sc
            strokeCap = Paint.Cap.ROUND
            maskFilter = BlurMaskFilter(2.2f * sc, BlurMaskFilter.Blur.NORMAL)
        }
        val steam1 = Path().apply {
            moveTo(cx - 6f * sc, groundY - 42f * sc)
            quadTo(cx - 12f * sc, groundY - 53f * sc, cx - 5f * sc, groundY - 64f * sc)
        }
        val steam2 = Path().apply {
            moveTo(cx + 5f * sc, groundY - 42f * sc)
            quadTo(cx + 11f * sc, groundY - 55f * sc, cx + 4f * sc, groundY - 67f * sc)
        }
        canvas.drawPath(steam1, steamPaint)
        canvas.drawPath(steam2, steamPaint)
    }
}
