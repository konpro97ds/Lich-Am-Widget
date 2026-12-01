package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import java.io.File
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object WidgetArtRenderer {

    fun loadCustomTypeface(context: Context, fontType: String): Typeface {
        if (fontType == "CUSTOM") {
            val customFile = File(context.filesDir, "custom_font.ttf")
            if (customFile.exists() && customFile.length() > 100) {
                try {
                    val tf = Typeface.createFromFile(customFile)
                    if (tf != null) return tf
                } catch (_: Exception) {}
            }
        }
        return when (fontType) {
            "SERIF" -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            "MONO" -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            "LIGHT" -> Typeface.create("sans-serif-thin", Typeface.NORMAL)
            "ITALIC" -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            else -> Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
    }

    fun drawTextBitmap(context: Context, text: String, spSize: Float, color: Int, tf: Typeface): Bitmap {
        val density = context.resources.displayMetrics.density
        val pxSize = spSize * density
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = pxSize
            this.color = color
            typeface = tf
            setShadowLayer(4f * density, 0f, 1.5f * density, Color.argb(175, 0, 0, 0))
        }
        val width = (paint.measureText(text) + 12 * density).toInt().coerceAtLeast(10)
        val fm = paint.fontMetrics
        val height = (fm.descent - fm.ascent + 4 * density).toInt().coerceAtLeast(10)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawText(text, 2 * density, -fm.ascent + 1 * density, paint)
        return bmp
    }

    fun load3DArtBitmap(context: Context, resName: String): Bitmap? {
        val resId = context.resources.getIdentifier(resName, "drawable", context.packageName)
        if (resId == 0) return null
        return try {
            BitmapFactory.decodeResource(context.resources, resId)
        } catch (_: Exception) {
            null
        }
    }

    fun resolveArtBitmap(
        context: Context,
        effectType: String,
        lunarDay: Int,
        aspectRatio: Float = 2.15f
    ): Bitmap? {
        if (effectType == "MOON") {
            return renderDynamicLunarMoonBitmap(context, lunarDay, withClouds = false, aspectRatio = aspectRatio)
        }
        if (effectType == "MOON_CLOUD") {
            return renderDynamicLunarMoonBitmap(context, lunarDay, withClouds = true, aspectRatio = aspectRatio)
        }
        if (effectType == "MID_AUTUMN") {
            return renderMidAutumnMoonBitmap(aspectRatio = aspectRatio)
        }
        if (effectType == "TET") {
            return renderTetReunionBitmap(context, aspectRatio = aspectRatio)
        }
        if (effectType == "RAIN" || effectType == "THUNDER") {
            return renderStormCloudBitmap(isThunder = (effectType == "THUNDER"), aspectRatio = aspectRatio)
        }

        val resName = when (effectType) {
            "SUN" -> "art_sun"
            "SUN_CLOUD" -> "art_sun_cloud"
            "CLOUD" -> "art_cloud"
            "NATIONAL" -> "art_national"
            "XMAS" -> "art_xmas"
            else -> null
        } ?: return null

        val src = load3DArtBitmap(context, resName) ?: return null
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val scale = (0.86f + tallFactor * 0.24f).coerceIn(0.86f, 1.12f)

        val srcCenterX = src.width * 0.72f
        val srcCenterY = src.height * 0.34f
        val targetCenterX = w * (0.72f - tallFactor * 0.14f)
        val targetCenterY = h * (0.24f + tallFactor * 0.04f)

        val matrix = Matrix().apply {
            postTranslate(-srcCenterX, -srcCenterY)
            postScale(scale, scale)
            postTranslate(targetCenterX, targetCenterY)
        }
        canvas.drawBitmap(src, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return out
    }

    /**
     * Giữ nguyên đồ họa trang trí 3D xung quanh viền widget (art_tet),
     * đồng thời dựng cảnh 3D gia đình ông bà, ba mẹ & bé sum vầy bên nồi bánh chưng,
     * bộ bàn ghế gỗ xưa và chậu mai vàng ở trung tâm.
     */
    fun renderTetReunionBitmap(context: Context, aspectRatio: Float = 2.15f): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val bgScale = (0.86f + tallFactor * 0.24f).coerceIn(0.86f, 1.12f)

        // 1. Giữ nguyên lớp trang trí 3D quanh viền & pháo hoa của art_tet
        val baseTet = load3DArtBitmap(context, "art_tet")
        if (baseTet != null) {
            val srcCenterX = baseTet.width * 0.72f
            val srcCenterY = baseTet.height * 0.34f
            val targetCenterX = w * (0.72f - tallFactor * 0.14f)
            val targetCenterY = h * (0.24f + tallFactor * 0.04f)
            val matrix = Matrix().apply {
                postTranslate(-srcCenterX, -srcCenterY)
                postScale(bgScale, bgScale)
                postTranslate(targetCenterX, targetCenterY)
            }
            canvas.drawBitmap(baseTet, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        val sc = (0.94f + tallFactor * 0.14f).coerceIn(0.94f, 1.08f)
        val cx = w * 0.51f
        val groundY = h * 0.535f

        // 2. Hào quang ấm áp của bếp lửa hồng hắt sáng lên cả gia đình
        val fireGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, groundY - 18f * sc, 155f * sc,
                intArrayOf(
                    Color.argb(150, 253, 186, 116),
                    Color.argb(75, 234, 88, 12),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, groundY - 18f * sc, 155f * sc, fireGlow)

        // Nền sân gạch cổ & bóng đổ tiếp xúc dưới chân các nhân vật
        val floorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - 215f * sc, groundY - 4f * sc, cx + 215f * sc, groundY + 12f * sc,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(170, 120, 53, 15),
                    Color.argb(200, 146, 64, 14),
                    Color.argb(170, 120, 53, 15),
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

        // 3. Chậu hoa mai vàng 3D bên trái cụm sum vầy
        draw3DTetApricotPot(canvas, cx - 128f * sc, groundY, sc)

        // 4. Bộ bàn ghế gỗ xưa & ấm trà Tết 3D bên phải cụm sum vầy
        draw3DAntiqueTableSet(canvas, cx + 130f * sc, groundY, sc)

        // 5. Ông bà (bên trái) và Ba mẹ + bé (bên phải) với khối 3D mềm mại & biểu cảm
        draw3DFamilyAroundPot(canvas, cx, groundY, sc)

        // 6. Nồi bánh chưng đồng 3D đỏ lửa ở trung tâm
        draw3DBanhChungPot(canvas, cx, groundY, sc)

        return out
    }

    private fun draw3DTetApricotPot(canvas: Canvas, x: Float, groundY: Float, sc: Float) {
        // Chậu sứ đỏ men bóng có khối 3D & họa tiết hoa văn vàng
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

        // Viền vàng ánh kim & hoa văn đồng tiền trên chậu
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

        // Thân mai cổ thụ uốn thế 3D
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

        // Lá lộc non xanh mượt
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

        // Bông hoa mai vàng 5 cánh 3D nở rộ
        val blossoms = arrayOf(
            floatArrayOf(-38f, -81f, 6.8f), floatArrayOf(-24f, -68f, 6.0f), floatArrayOf(-26f, -110f, 6.5f),
            floatArrayOf(-10f, -96f, 7.2f), floatArrayOf(0f, -114f, 6.4f), floatArrayOf(17f, -90f, 7.0f),
            floatArrayOf(39f, -93f, 6.5f), floatArrayOf(30f, -76f, 6.0f), floatArrayOf(4f, -72f, 6.4f),
            floatArrayOf(-15f, -79f, 5.8f), floatArrayOf(22f, -112f, 6.2f), floatArrayOf(8f, -104f, 5.6f)
        )
        for (fl in blossoms) {
            draw3DYellowBlossom(canvas, x + fl[0] * sc, groundY + fl[1] * sc, fl[2] * sc)
        }
    }

    private fun draw3DYellowBlossom(canvas: Canvas, bx: Float, by: Float, r: Float) {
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

    private fun draw3DAntiqueTableSet(canvas: Canvas, x: Float, groundY: Float, sc: Float) {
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

        // Ghế đẩu gỗ xưa bên trái bàn
        val s1X = x - 35f * sc
        canvas.drawRect(RectF(s1X - 9f * sc, groundY - 23f * sc, s1X - 6f * sc, groundY), woodDark)
        canvas.drawRect(RectF(s1X + 6f * sc, groundY - 23f * sc, s1X + 9f * sc, groundY), woodDark)
        canvas.drawRoundRect(RectF(s1X - 13f * sc, groundY - 26f * sc, s1X + 13f * sc, groundY - 22f * sc), 2.5f * sc, 2.5f * sc, woodRich)

        // Ghế tựa gỗ xưa chạm trổ bên phải bàn
        val chX = x + 37f * sc
        canvas.drawRect(RectF(chX - 10f * sc, groundY - 24f * sc, chX - 7f * sc, groundY), woodDark)
        canvas.drawRect(RectF(chX + 8f * sc, groundY - 52f * sc, chX + 11.5f * sc, groundY), woodDark)
        canvas.drawRoundRect(RectF(chX - 5f * sc, groundY - 48f * sc, chX + 10f * sc, groundY - 43f * sc), 2f * sc, 2f * sc, woodRich)
        canvas.drawRect(RectF(chX - 3f * sc, groundY - 37f * sc, chX + 9f * sc, groundY - 34f * sc), woodDark)
        canvas.drawRoundRect(RectF(chX - 14f * sc, groundY - 27f * sc, chX + 12f * sc, groundY - 23f * sc), 2.5f * sc, 2.5f * sc, woodRich)

        // Bàn trà gỗ gụ xưa ở giữa
        canvas.drawRect(RectF(x - 21f * sc, groundY - 35f * sc, x - 17f * sc, groundY), woodDark)
        canvas.drawRect(RectF(x + 17f * sc, groundY - 35f * sc, x + 21f * sc, groundY), woodDark)
        canvas.drawRect(RectF(x - 19f * sc, groundY - 30f * sc, x + 19f * sc, groundY - 26f * sc), woodDark)
        canvas.drawRoundRect(RectF(x - 26f * sc, groundY - 40f * sc, x + 26f * sc, groundY - 34f * sc), 3.5f * sc, 3.5f * sc, woodRich)
        canvas.drawRoundRect(RectF(x - 26f * sc, groundY - 40f * sc, x + 26f * sc, groundY - 34f * sc), 3.5f * sc, 3.5f * sc, rimGold)

        // Khay mứt Tết sơn mài đỏ & bình hoa mai nhỏ trên bàn
        val redLacquer = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) }
        canvas.drawRoundRect(RectF(x - 19f * sc, groundY - 43f * sc, x - 3f * sc, groundY - 40f * sc), 2f * sc, 2f * sc, redLacquer)
        canvas.drawCircle(x - 14f * sc, groundY - 45f * sc, 2.6f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(253, 224, 71) })
        canvas.drawCircle(x - 8f * sc, groundY - 45.5f * sc, 2.8f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(251, 146, 60) })

        // Bộ ấm chén sứ men ngọc có khối tròn 3D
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

    private fun draw3DFamilyAroundPot(canvas: Canvas, cx: Float, groundY: Float, sc: Float) {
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

        // ==================== BÊN TRÁI NỒI BÁNH CHƯNG: ÔNG & BÀ ====================
        // 1. ÔNG (cx - 74): Áo dài gấm xanh hoàng gia 3D, tóc bạc, râu bạc hiền hậu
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
        // Họa tiết chữ Thọ vàng trên áo ông
        canvas.drawCircle(ongX + 3f * sc, groundY - 21f * sc, 4.2f * sc, goldTrim)
        // Tay ông hướng về bếp lửa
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

        // 2. BÀ (cx - 43): Áo dài lụa vàng nghệ 3D & búi tóc bạc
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

        // ==================== BÊN PHẢI NỒI BÁNH CHƯNG: BÉ, MẸ & BA ====================
        // 3. BÉ NHỎ (cx + 39): Áo gấm đỏ Tết 3D, má phúng phính vui tươi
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

        // 4. MẸ (cx + 62): Áo dài đỏ thắm 3D cổ cao thanh lịch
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

        // 5. BA (cx + 87): Áo dài gấm vàng đồng 3D khỏe khoắn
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

    private fun draw3DBanhChungPot(canvas: Canvas, cx: Float, groundY: Float, sc: Float) {
        // Mâm bánh chưng xanh gói lá dong buộc lạt 3D đặt cạnh bếp (cx - 24)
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

        // Thanh củi & bếp lửa hồng 3D nhiều tầng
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

        // Nồi luộc bánh chưng bằng đồng ánh kim 3D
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

        // Ánh lửa cam hắt lên đáy nồi
        val potBottomGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(130, 251, 146, 60)
        }
        canvas.drawRoundRect(RectF(cx - 15f * sc, groundY - 18f * sc, cx + 15f * sc, groundY - 12f * sc), 3f * sc, 3f * sc, potBottomGlow)

        // Quai nồi & nắp nồi 3D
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

        // Làn khói trắng ấm tỏa mờ bay lên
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

    fun renderStormCloudBitmap(isThunder: Boolean, aspectRatio: Float = 2.15f): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val scale = (0.90f + tallFactor * 0.18f).coerceIn(0.90f, 1.10f)

        val deepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isThunder) Color.argb(225, 15, 23, 42) else Color.argb(205, 30, 41, 59)
            maskFilter = BlurMaskFilter(13f * scale, BlurMaskFilter.Blur.NORMAL)
        }
        val midPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isThunder) Color.argb(205, 51, 65, 85) else Color.argb(185, 71, 85, 105)
            maskFilter = BlurMaskFilter(10f * scale, BlurMaskFilter.Blur.NORMAL)
        }
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isThunder) Color.argb(145, 148, 163, 184) else Color.argb(165, 203, 213, 225)
            maskFilter = BlurMaskFilter(8f * scale, BlurMaskFilter.Blur.NORMAL)
        }

        if (isThunder) {
            val leftCx = w * 0.28f
            val leftCy = h * 0.15f

            canvas.drawCircle(leftCx - 45f * scale, leftCy - 8f * scale, 30f * scale, rimPaint)
            canvas.drawCircle(leftCx + 5f * scale, leftCy - 14f * scale, 36f * scale, rimPaint)
            canvas.drawCircle(leftCx + 55f * scale, leftCy - 9f * scale, 32f * scale, rimPaint)

            canvas.drawCircle(leftCx - 72f * scale, leftCy + 6f * scale, 28f * scale, midPaint)
            canvas.drawCircle(leftCx - 25f * scale, leftCy - 2f * scale, 38f * scale, midPaint)
            canvas.drawCircle(leftCx + 24f * scale, leftCy - 5f * scale, 40f * scale, midPaint)
            canvas.drawCircle(leftCx + 74f * scale, leftCy + 4f * scale, 34f * scale, midPaint)
            canvas.drawCircle(leftCx + 125f * scale, leftCy + 2f * scale, 36f * scale, midPaint)

            canvas.drawOval(RectF(leftCx - 95f * scale, leftCy - 2f * scale, leftCx + 155f * scale, leftCy + 38f * scale), deepPaint)
        }

        val cx = w * (0.73f - tallFactor * 0.14f)
        val cy = h * (0.16f + tallFactor * 0.03f)

        canvas.drawCircle(cx - 28f * scale, cy - 16f * scale, 34f * scale, rimPaint)
        canvas.drawCircle(cx + 16f * scale, cy - 22f * scale, 40f * scale, rimPaint)
        canvas.drawCircle(cx + 58f * scale, cy - 10f * scale, 32f * scale, rimPaint)

        canvas.drawCircle(cx - 64f * scale, cy + 4f * scale, 32f * scale, midPaint)
        canvas.drawCircle(cx - 22f * scale, cy - 4f * scale, 42f * scale, midPaint)
        canvas.drawCircle(cx + 24f * scale, cy - 8f * scale, 46f * scale, midPaint)
        canvas.drawCircle(cx + 68f * scale, cy + 2f * scale, 36f * scale, midPaint)

        canvas.drawOval(RectF(cx - 96f * scale, cy - 2f * scale, cx + 98f * scale, cy + 44f * scale), deepPaint)

        return out
    }

    fun renderMidAutumnMoonBitmap(aspectRatio: Float = 2.15f): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val scale = (0.92f + tallFactor * 0.18f).coerceIn(0.92f, 1.12f)

        val cx = w * (0.68f - tallFactor * 0.12f)
        val cy = h * (0.20f + tallFactor * 0.03f)
        val r = 56f * scale

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, r * 1.45f,
                intArrayOf(
                    Color.argb(90, 254, 240, 138),
                    Color.argb(30, 250, 204, 21),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0.65f, 0.85f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r * 1.45f, haloPaint)

        val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx - r * 0.22f, cy - r * 0.22f, r * 1.18f,
                intArrayOf(
                    Color.rgb(255, 252, 232),
                    Color.rgb(254, 240, 138),
                    Color.rgb(245, 190, 24)
                ),
                floatArrayOf(0f, 0.70f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r, moonPaint)

        canvas.save()
        val moonClip = Path().apply { addCircle(cx, cy, r - 0.5f, Path.Direction.CW) }
        canvas.clipPath(moonClip)

        val silPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 115, 50, 14)
            style = Paint.Style.FILL
        }

        val hillRect = RectF(cx - r * 1.15f, cy + r * 0.52f, cx + r * 1.15f, cy + r * 1.40f)
        canvas.drawOval(hillRect, silPaint)

        val treeTrunk = Path().apply {
            moveTo(cx + r * 0.24f, cy + r * 0.60f)
            quadTo(cx + r * 0.30f, cy + r * 0.26f, cx + r * 0.14f, cy - r * 0.03f)
            lineTo(cx + r * 0.21f, cy - r * 0.05f)
            quadTo(cx + r * 0.32f, cy + r * 0.14f, cx + r * 0.35f, cy + r * 0.14f)
            quadTo(cx + r * 0.43f, cy + r * 0.02f, cx + r * 0.51f, cy - r * 0.04f)
            lineTo(cx + r * 0.55f, cy - r * 0.01f)
            quadTo(cx + r * 0.44f, cy + r * 0.24f, cx + r * 0.47f, cy + r * 0.60f)
            close()
        }
        canvas.drawPath(treeTrunk, silPaint)

        val canopyPath = Path().apply {
            addOval(RectF(cx - r * 0.12f, cy - r * 0.23f, cx + r * 0.25f, cy - r * 0.01f), Path.Direction.CW)
            addOval(RectF(cx + r * 0.04f, cy - r * 0.41f, cx + r * 0.47f, cy - r * 0.08f), Path.Direction.CW)
            addOval(RectF(cx + r * 0.27f, cy - r * 0.27f, cx + r * 0.68f, cy + r * 0.02f), Path.Direction.CW)
            addOval(RectF(cx - r * 0.02f, cy - r * 0.31f, cx + r * 0.29f, cy - r * 0.06f), Path.Direction.CW)
        }
        canvas.drawPath(canopyPath, silPaint)

        val rootPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 115, 50, 14)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * scale
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx + r * 0.04f, cy - r * 0.03f, cx + r * 0.03f, cy + r * 0.16f, rootPaint)
        canvas.drawLine(cx + r * 0.49f, cy - r * 0.01f, cx + r * 0.50f, cy + r * 0.19f, rootPaint)

        val cuoiX = cx + r * 0.11f
        val cuoiY = cy + r * 0.40f
        canvas.drawCircle(cuoiX, cuoiY - r * 0.08f, r * 0.065f, silPaint)
        canvas.drawCircle(cuoiX + r * 0.045f, cuoiY - r * 0.12f, r * 0.030f, silPaint)
        val cuoiPath = Path().apply {
            moveTo(cuoiX - r * 0.03f, cuoiY - r * 0.02f)
            quadTo(cuoiX + r * 0.08f, cuoiY + r * 0.02f, cuoiX + r * 0.10f, cuoiY + r * 0.15f)
            lineTo(cuoiX - r * 0.13f, cuoiY + r * 0.15f)
            quadTo(cuoiX - r * 0.14f, cuoiY + r * 0.05f, cuoiX - r * 0.06f, cuoiY + r * 0.04f)
            close()
        }
        canvas.drawPath(cuoiPath, silPaint)

        val rx = cx - r * 0.14f
        val ry = cy + r * 0.49f
        canvas.drawOval(RectF(rx - r * 0.055f, ry - r * 0.04f, rx + r * 0.045f, ry + r * 0.05f), silPaint)
        canvas.drawCircle(rx + r * 0.035f, ry - r * 0.055f, r * 0.034f, silPaint)
        canvas.drawOval(RectF(rx + r * 0.01f, ry - r * 0.14f, rx + r * 0.035f, ry - r * 0.06f), silPaint)
        canvas.drawOval(RectF(rx + r * 0.038f, ry - r * 0.135f, rx + r * 0.062f, ry - r * 0.06f), silPaint)

        val hx = cx - r * 0.34f
        val hy = cy - r * 0.24f
        canvas.drawCircle(hx + r * 0.06f, hy - r * 0.11f, r * 0.046f, silPaint)
        canvas.drawCircle(hx + r * 0.03f, hy - r * 0.165f, r * 0.028f, silPaint)
        canvas.drawCircle(hx + r * 0.01f, hy - r * 0.19f, r * 0.018f, silPaint)

        val upperBody = Path().apply {
            moveTo(hx + r * 0.04f, hy - r * 0.065f)
            lineTo(hx + r * 0.08f, hy - r * 0.055f)
            quadTo(hx + r * 0.16f, hy - r * 0.04f, hx + r * 0.21f, hy - r * 0.08f)
            quadTo(hx + r * 0.17f, hy + r * 0.01f, hx + r * 0.08f, hy + r * 0.01f)
            lineTo(hx + r * 0.04f, hy + r * 0.06f)
            lineTo(hx - r * 0.02f, hy + r * 0.05f)
            quadTo(hx - r * 0.10f, hy + r * 0.02f, hx - r * 0.14f, hy - r * 0.03f)
            quadTo(hx - r * 0.07f, hy - r * 0.04f, hx + r * 0.02f, hy - r * 0.065f)
            close()
        }
        canvas.drawPath(upperBody, silPaint)

        val skirtPath = Path().apply {
            moveTo(hx - r * 0.02f, hy + r * 0.05f)
            lineTo(hx + r * 0.04f, hy + r * 0.06f)
            cubicTo(
                hx + r * 0.02f, hy + r * 0.16f,
                hx - r * 0.12f, hy + r * 0.24f,
                hx - r * 0.28f, hy + r * 0.25f
            )
            quadTo(hx - r * 0.23f, hy + r * 0.20f, hx - r * 0.27f, hy + r * 0.17f)
            quadTo(hx - r * 0.20f, hy + r * 0.14f, hx - r * 0.23f, hy + r * 0.10f)
            cubicTo(
                hx - r * 0.13f, hy + r * 0.12f,
                hx - r * 0.06f, hy + r * 0.09f,
                hx - r * 0.02f, hy + r * 0.05f
            )
            close()
        }
        canvas.drawPath(skirtPath, silPaint)

        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 115, 50, 14)
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * scale
            strokeCap = Paint.Cap.ROUND
        }
        val ribbon1 = Path().apply {
            moveTo(hx + r * 0.18f, hy - r * 0.06f)
            cubicTo(
                hx + r * 0.14f, hy - r * 0.22f,
                hx - r * 0.10f, hy - r * 0.25f,
                hx - r * 0.26f, hy - r * 0.10f
            )
        }
        val ribbon2 = Path().apply {
            moveTo(hx - r * 0.12f, hy - r * 0.02f)
            cubicTo(
                hx - r * 0.20f, hy - r * 0.12f,
                hx - r * 0.30f, hy + r * 0.02f,
                hx - r * 0.36f, hy + r * 0.10f
            )
        }
        canvas.drawPath(ribbon1, ribbonPaint)
        canvas.drawPath(ribbon2, ribbonPaint)

        canvas.restore()

        drawMidAutumnCloudSwirl(canvas, cx - r * 0.95f, cy + r * 0.72f, 24f * scale)
        drawMidAutumnCloudSwirl(canvas, cx + r * 0.92f, cy + r * 0.68f, 20f * scale)

        return out
    }

    fun resolveForegroundDecorBitmap(effectType: String, aspectRatio: Float = 2.15f): Bitmap? {
        if (effectType != "MID_AUTUMN") return null

        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val scale = (0.92f + tallFactor * 0.18f).coerceIn(0.92f, 1.12f)

        val cx = w * (0.68f - tallFactor * 0.12f)
        val cy = h * (0.20f + tallFactor * 0.03f)
        val r = 56f * scale

        drawMiniRoundLantern(canvas, w * 0.38f, h * 0.08f, 10f * scale)
        drawMiniStarLantern(canvas, w * 0.45f, h * 0.14f, 11f * scale)

        drawMiniStarLantern(canvas, cx - r * 1.48f, cy + r * 0.12f, 15f * scale)
        drawMiniRoundLantern(canvas, cx - r * 1.15f, cy - r * 0.72f, 10f * scale)
        drawMiniRoundLantern(canvas, cx + r * 1.44f, cy + r * 0.08f, 14f * scale)
        drawMiniStarLantern(canvas, cx + r * 1.16f, cy - r * 0.74f, 10f * scale)

        return out
    }

    private fun drawMidAutumnCloudSwirl(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx, cy - size * 0.4f, cx, cy + size * 0.4f,
                intArrayOf(
                    Color.argb(175, 254, 249, 195),
                    Color.argb(95, 253, 224, 71)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val p = Path().apply {
            addOval(RectF(cx - size, cy - size * 0.25f, cx + size, cy + size * 0.25f), Path.Direction.CW)
            addOval(RectF(cx - size * 0.6f, cy - size * 0.45f, cx + size * 0.35f, cy + size * 0.15f), Path.Direction.CW)
            addOval(RectF(cx - size * 0.1f, cy - size * 0.38f, cx + size * 0.75f, cy + size * 0.18f), Path.Direction.CW)
        }
        canvas.drawPath(p, cloudPaint)
    }

    private fun drawMiniStarLantern(canvas: Canvas, sx: Float, sy: Float, r: Float) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(253, 224, 71)
            strokeWidth = 1.8f
        }
        canvas.drawLine(sx, sy - r * 1.6f, sx, sy - r, linePaint)

        val path = Path()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r else r * 0.42f
            val ang = (i * 36.0 - 90.0) * PI / 180.0
            val px = sx + (cos(ang) * rad).toFloat()
            val py = sy + (sin(ang) * rad).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(239, 68, 68) }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 240, 138)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        canvas.drawPath(path, fillPaint)
        canvas.drawPath(path, strokePaint)
        canvas.drawCircle(sx, sy, r * 0.22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 249, 195) })
    }

    private fun drawMiniRoundLantern(canvas: Canvas, lx: Float, ly: Float, r: Float) {
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(250, 204, 21)
            strokeWidth = 2.0f
        }
        canvas.drawLine(lx, ly - r * 1.6f, lx, ly - r, goldPaint)
        canvas.drawLine(lx, ly + r, lx, ly + r * 1.65f, goldPaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) }
        val ribPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(140, 253, 224, 71)
            style = Paint.Style.STROKE
            strokeWidth = 1.0f
        }
        val bodyRect = RectF(lx - r * 0.88f, ly - r, lx + r * 0.88f, ly + r)
        canvas.drawOval(bodyRect, bodyPaint)
        canvas.drawOval(RectF(lx - r * 0.42f, ly - r, lx + r * 0.42f, ly + r), ribPaint)
        canvas.drawRect(RectF(lx - r * 0.45f, ly - r * 1.12f, lx + r * 0.45f, ly - r * 0.85f), goldPaint)
        canvas.drawRect(RectF(lx - r * 0.45f, ly + r * 0.85f, lx + r * 0.45f, ly + r * 1.12f), goldPaint)
    }

    fun renderDynamicLunarMoonBitmap(
        context: Context,
        lunarDay: Int,
        withClouds: Boolean,
        aspectRatio: Float = 2.15f
    ): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val scale = (0.88f + tallFactor * 0.22f).coerceIn(0.88f, 1.12f)

        val cx = w * (0.73f - tallFactor * 0.15f)
        val cy = h * (0.19f + tallFactor * 0.03f)
        val r = (if (withClouds) 46f else 50f) * scale

        val day = lunarDay.coerceIn(1, 30)
        val isWaxing = (day <= 15)
        val illumination = if (day <= 15) {
            (day - 1) / 14.0
        } else {
            (30 - day) / 15.0
        }.coerceIn(0.0, 1.0)

        val fullMoonDisc = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val mdCanvas = Canvas(fullMoonDisc)

        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(244, 243, 238)
        }
        mdCanvas.drawCircle(cx, cy, r, basePaint)

        val mariaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            maskFilter = BlurMaskFilter(r * 0.22f, BlurMaskFilter.Blur.NORMAL)
        }
        val mariaBlobs = arrayOf(
            floatArrayOf(-0.34f, -0.14f, 0.36f, 95f),
            floatArrayOf(-0.12f, -0.32f, 0.28f, 105f),
            floatArrayOf(0.16f, -0.22f, 0.24f, 95f),
            floatArrayOf(0.28f, -0.04f, 0.25f, 100f),
            floatArrayOf(0.24f, 0.20f, 0.22f, 80f),
            floatArrayOf(-0.22f, 0.22f, 0.26f, 75f)
        )
        for (blob in mariaBlobs) {
            mariaPaint.color = Color.argb(blob[3].toInt(), 148, 154, 165)
            mdCanvas.drawCircle(cx + blob[0] * r, cy + blob[1] * r, blob[2] * r, mariaPaint)
        }

        val rng = Random(20261129L)
        val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            maskFilter = BlurMaskFilter(r * 0.08f, BlurMaskFilter.Blur.NORMAL)
        }
        for (i in 0 until 45) {
            val ang = rng.nextDouble() * 2.0 * PI
            val dist = rng.nextDouble() * 0.85 * r
            val px = (cx + cos(ang) * dist).toFloat()
            val py = (cy + sin(ang) * dist).toFloat()
            val pr = ((0.05 + rng.nextDouble() * 0.11) * r).toFloat()
            val shade = 155 + rng.nextInt(55)
            grainPaint.color = Color.argb(55, shade, shade, shade + 4)
            mdCanvas.drawCircle(px, py, pr, grainPaint)
        }

        val circleClipMask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(circleClipMask).drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        mdCanvas.drawBitmap(circleClipMask, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })

        // Lớp nền khối cầu đặc (che kín 100% sao & sao băng đi phía sau cả nửa tối mặt trăng)
        val solidCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(238, 12, 18, 32)
        }
        canvas.drawCircle(cx, cy, r - 0.5f, solidCorePaint)

        // Phủ vân bề mặt mờ (Earthshine) lên khối cầu tối
        val darkSidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = 68
            colorFilter = PorterDuffColorFilter(Color.argb(185, 30, 41, 59), PorterDuff.Mode.SRC_ATOP)
        }
        canvas.drawBitmap(fullMoonDisc, 0f, 0f, darkSidePaint)

        val rimStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * scale
            color = Color.argb(75, 226, 232, 240)
        }
        canvas.drawCircle(cx, cy, r - 0.5f, rimStroke)

        // Phần được chiếu sáng theo pha âm lịch
        val litMoonDisc = fullMoonDisc.copy(Bitmap.Config.ARGB_8888, true)
        val litCanvas = Canvas(litMoonDisc)
        val litMask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val maskCanvas = Canvas(litMask)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(2.4f * scale, BlurMaskFilter.Blur.NORMAL)
        }

        if (illumination >= 0.98) {
            maskCanvas.drawCircle(cx, cy, r, maskPaint)
        } else if (illumination > 0.02) {
            val path = Path()
            val steps = 84
            val rx = ((2.0 * illumination - 1.0) * r).toFloat()

            if (isWaxing) {
                for (i in 0..steps) {
                    val ang = -PI / 2.0 + PI * i / steps
                    val px = cx + (r * cos(ang)).toFloat()
                    val py = cy + (r * sin(ang)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                for (i in steps downTo 0) {
                    val ang = -PI / 2.0 + PI * i / steps
                    val px = cx - (rx * cos(ang)).toFloat()
                    val py = cy + (r * sin(ang)).toFloat()
                    path.lineTo(px, py)
                }
            } else {
                for (i in 0..steps) {
                    val ang = PI / 2.0 + PI * i / steps
                    val px = cx + (r * cos(ang)).toFloat()
                    val py = cy + (r * sin(ang)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                for (i in steps downTo 0) {
                    val ang = PI / 2.0 + PI * i / steps
                    val px = cx + (rx * cos(ang)).toFloat()
                    val py = cy + (r * sin(ang)).toFloat()
                    path.lineTo(px, py)
                }
            }
            path.close()
            maskCanvas.drawPath(path, maskPaint)
        }

        litCanvas.drawBitmap(litMask, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })
        canvas.drawBitmap(litMoonDisc, 0f, 0f, null)

        if (withClouds) {
            val cloudsBmp = load3DArtBitmap(context, "art_night_clouds")
            if (cloudsBmp != null) {
                val cloudScale = scale * 0.72f
                val m = Matrix().apply {
                    postTranslate(-cloudsBmp.width * 0.72f, -cloudsBmp.height * 0.36f)
                    postScale(cloudScale, cloudScale)
                    postTranslate(cx - 10f * scale, cy + r * 0.85f)
                }
                canvas.drawBitmap(cloudsBmp, m, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            }
        }

        return out
    }

    fun drawLiquidGlassBaseBitmap(
        hexColor: String,
        alphaPercent: Int,
        aspectRatio: Float = 2.15f
    ): Bitmap {
        val h = 360
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val radius = (h * 0.142f)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(2f, 2f, w - 2f, h - 2f)

        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)

        val baseColor = Color.parseColor(hexColor)
        val alpha = (alphaPercent * 255 / 100).coerceIn(0, 255)
        val r = Color.red(baseColor)
        val g = Color.green(baseColor)
        val b = Color.blue(baseColor)

        val glassBasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.argb((alpha * 1.12f).toInt().coerceAtMost(255), (r + 18).coerceAtMost(255), (g + 22).coerceAtMost(255), (b + 30).coerceAtMost(255)),
                    Color.argb(alpha, r, g, b),
                    Color.argb((alpha * 1.15f).toInt().coerceAtMost(255), (r * 0.85f).toInt(), (g * 0.85f).toInt(), (b * 0.9f).toInt())
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, glassBasePaint)

        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w * 0.85f, h * 0.85f,
                intArrayOf(
                    Color.argb(58, 255, 255, 255),
                    Color.argb(12, 255, 255, 255),
                    Color.argb(0, 255, 255, 255),
                    Color.argb(32, 255, 255, 255)
                ),
                floatArrayOf(0f, 0.35f, 0.7f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, sheenPaint)

        val innerRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(Color.argb(95, 255, 255, 255), Color.TRANSPARENT, Color.argb(45, 255, 255, 255)),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(4f, 4f, w - 4f, h - 4f), radius - 2f, radius - 2f, innerRimPaint)

        canvas.restore()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.argb(235, 255, 255, 255),
                    Color.argb(55, 255, 255, 255),
                    Color.argb(165, 255, 255, 255)
                ),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
        return bmp
    }
}
