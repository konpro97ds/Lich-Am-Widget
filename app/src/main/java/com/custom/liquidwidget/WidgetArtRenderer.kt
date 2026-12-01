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
            return renderTetReunionBitmap(aspectRatio = aspectRatio)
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
     * Khung cảnh Tết Sum Vầy: Ông bà, ba mẹ & bé quây quần bên nồi bánh chưng đỏ lửa,
     * bộ bàn ghế gỗ xưa và chậu cây hoa mai vàng nở rộ.
     */
    fun renderTetReunionBitmap(aspectRatio: Float = 2.15f): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val sc = (0.92f + tallFactor * 0.14f).coerceIn(0.92f, 1.08f)

        // 1. Nền ánh ấm Tết sum vầy (đỏ thẫm & vàng cam ấm dịu, không làm chói chữ)
        val warmBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(
                    Color.argb(65, 127, 29, 29),
                    Color.argb(115, 153, 27, 27),
                    Color.argb(145, 69, 26, 3)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), warmBgPaint)

        // Tâm khung cảnh nằm ở khoảng trống giữa widget, ngay trên dải lịch tuần (groundY = h * 0.53)
        val cx = w * 0.50f
        val groundY = h * 0.53f

        // Hào quang lửa bếp hồng tỏa ấm lên cả gia đình
        val fireGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, groundY - 12f * sc, 150f * sc,
                intArrayOf(
                    Color.argb(135, 251, 146, 60),
                    Color.argb(65, 234, 88, 12),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, groundY - 12f * sc, 150f * sc, fireGlowPaint)

        // Sân gạch ấm nhẹ dưới chân
        val floorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - 210f * sc, groundY, cx + 210f * sc, groundY + 12f * sc,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(150, 120, 53, 15),
                    Color.argb(175, 146, 64, 14),
                    Color.argb(150, 120, 53, 15),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawOval(RectF(cx - 215f * sc, groundY - 4f * sc, cx + 215f * sc, groundY + 10f * sc), floorPaint)

        // 2. Chậu cây hoa mai vàng bên trái cụm sum vầy (cx - 126)
        drawTetApricotPot(canvas, cx - 126f * sc, groundY, sc)

        // 3. Bộ bàn ghế gỗ xưa bên phải cụm sum vầy (cx + 128)
        drawAntiqueWoodTableSet(canvas, cx + 128f * sc, groundY, sc)

        // 4. Ông bà ngồi bên trái nồi bánh chưng (cx - 56) & Ba mẹ + bé bên phải (cx + 58)
        drawFamilyMembersAroundPot(canvas, cx, groundY, sc)

        // 5. Nồi bánh chưng đỏ lửa đặt tại trung tâm (cx, groundY)
        drawBanhChungPotAndFire(canvas, cx, groundY, sc)

        return out
    }

    private fun drawTetApricotPot(canvas: Canvas, x: Float, groundY: Float, sc: Float) {
        // Chậu sứ đỏ viền vàng
        val potPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                x - 18f * sc, groundY - 26f * sc, x + 18f * sc, groundY,
                intArrayOf(Color.rgb(220, 38, 38), Color.rgb(153, 27, 27)),
                null, Shader.TileMode.CLAMP
            )
        }
        val potPath = Path().apply {
            moveTo(x - 17f * sc, groundY - 24f * sc)
            lineTo(x + 17f * sc, groundY - 24f * sc)
            lineTo(x + 12f * sc, groundY)
            lineTo(x - 12f * sc, groundY)
            close()
        }
        canvas.drawPath(potPath, potPaint)

        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 204, 21) }
        canvas.drawRoundRect(RectF(x - 19f * sc, groundY - 27f * sc, x + 19f * sc, groundY - 23f * sc), 3f * sc, 3f * sc, rimPaint)

        // Thân và cành mai uốn dáng
        val barkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(92, 45, 22)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 4.2f * sc
        }
        val trunk = Path().apply {
            moveTo(x, groundY - 24f * sc)
            cubicTo(x - 8f * sc, groundY - 46f * sc, x + 10f * sc, groundY - 66f * sc, x - 2f * sc, groundY - 94f * sc)
        }
        canvas.drawPath(trunk, barkPaint)

        barkPaint.strokeWidth = 2.6f * sc
        val branch1 = Path().apply {
            moveTo(x - 2f * sc, groundY - 52f * sc)
            quadTo(x - 22f * sc, groundY - 62f * sc, x - 34f * sc, groundY - 76f * sc)
        }
        val branch2 = Path().apply {
            moveTo(x + 2f * sc, groundY - 64f * sc)
            quadTo(x + 24f * sc, groundY - 74f * sc, x + 36f * sc, groundY - 88f * sc)
        }
        val branch3 = Path().apply {
            moveTo(x - 1f * sc, groundY - 78f * sc)
            quadTo(x - 18f * sc, groundY - 92f * sc, x - 24f * sc, groundY - 104f * sc)
        }
        canvas.drawPath(branch1, barkPaint)
        canvas.drawPath(branch2, barkPaint)
        canvas.drawPath(branch3, barkPaint)

        // Lộc non xanh & Hoa mai vàng 5 cánh nở rộ
        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(74, 222, 128) }
        val buds = arrayOf(
            floatArrayOf(-30f, -72f), floatArrayOf(-16f, -86f), floatArrayOf(12f, -94f),
            floatArrayOf(32f, -82f), floatArrayOf(22f, -66f), floatArrayOf(-12f, -60f)
        )
        for (b in buds) {
            canvas.drawOval(
                RectF(x + (b[0] - 3f) * sc, groundY + (b[1] - 1.8f) * sc, x + (b[0] + 3f) * sc, groundY + (b[1] + 1.8f) * sc),
                leafPaint
            )
        }

        val blossoms = arrayOf(
            floatArrayOf(-34f, -78f, 6.2f), floatArrayOf(-22f, -66f, 5.6f), floatArrayOf(-24f, -104f, 6.0f),
            floatArrayOf(-10f, -92f, 6.5f), floatArrayOf(0f, -108f, 5.8f), floatArrayOf(16f, -86f, 6.4f),
            floatArrayOf(36f, -89f, 6.0f), floatArrayOf(28f, -74f, 5.5f), floatArrayOf(4f, -70f, 5.8f),
            floatArrayOf(-14f, -76f, 5.2f), floatArrayOf(18f, -100f, 5.4f)
        )
        for (fl in blossoms) {
            drawMiniYellowBlossom(canvas, x + fl[0] * sc, groundY + fl[1] * sc, fl[2] * sc)
        }
    }

    private fun drawMiniYellowBlossom(canvas: Canvas, bx: Float, by: Float, r: Float) {
        val petalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(253, 224, 71) }
        for (i in 0 until 5) {
            val ang = (i * 72.0 - 90.0) * PI / 180.0
            val px = bx + (cos(ang) * r * 0.56f).toFloat()
            val py = by + (sin(ang) * r * 0.56f).toFloat()
            canvas.drawCircle(px, py, r * 0.44f, petalPaint)
        }
        canvas.drawCircle(bx, by, r * 0.26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(234, 88, 12) })
    }

    private fun drawAntiqueWoodTableSet(canvas: Canvas, x: Float, groundY: Float, sc: Float) {
        val woodDark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(92, 43, 18) }
        val woodMain = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(124, 58, 24) }
        val woodHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(180, 95, 42)
            strokeWidth = 1.4f * sc
            style = Paint.Style.STROKE
        }

        // Ghế đẩu gỗ xưa bên trái bàn
        val stool1X = x - 34f * sc
        canvas.drawRect(RectF(stool1X - 9f * sc, groundY - 22f * sc, stool1X - 6f * sc, groundY), woodDark)
        canvas.drawRect(RectF(stool1X + 6f * sc, groundY - 22f * sc, stool1X + 9f * sc, groundY), woodDark)
        canvas.drawRoundRect(RectF(stool1X - 12f * sc, groundY - 25f * sc, stool1X + 12f * sc, groundY - 21f * sc), 2f * sc, 2f * sc, woodMain)

        // Ghế tựa gỗ xưa bên phải bàn
        val chairX = x + 36f * sc
        canvas.drawRect(RectF(chairX - 10f * sc, groundY - 23f * sc, chairX - 7f * sc, groundY), woodDark)
        canvas.drawRect(RectF(chairX + 8f * sc, groundY - 48f * sc, chairX + 11f * sc, groundY), woodDark)
        canvas.drawRect(RectF(chairX - 4f * sc, groundY - 44f * sc, chairX + 9f * sc, groundY - 40f * sc), woodMain)
        canvas.drawRect(RectF(chairX - 4f * sc, groundY - 35f * sc, chairX + 9f * sc, groundY - 32f * sc), woodMain)
        canvas.drawRoundRect(RectF(chairX - 13f * sc, groundY - 26f * sc, chairX + 12f * sc, groundY - 22f * sc), 2f * sc, 2f * sc, woodMain)

        // Bàn trà gỗ xưa chạm khắc ở giữa
        canvas.drawRect(RectF(x - 20f * sc, groundY - 34f * sc, x - 16f * sc, groundY), woodDark)
        canvas.drawRect(RectF(x + 16f * sc, groundY - 34f * sc, x + 20f * sc, groundY), woodDark)
        canvas.drawRect(RectF(x - 18f * sc, groundY - 29f * sc, x + 18f * sc, groundY - 25f * sc), woodDark)
        canvas.drawRoundRect(RectF(x - 24f * sc, groundY - 38f * sc, x + 24f * sc, groundY - 33f * sc), 3f * sc, 3f * sc, woodMain)
        canvas.drawRoundRect(RectF(x - 24f * sc, groundY - 38f * sc, x + 24f * sc, groundY - 33f * sc), 3f * sc, 3f * sc, woodHighlight)

        // Bộ ấm trà sứ & đĩa bánh mứt Tết trên mặt bàn
        val porcelainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 249, 195) }
        val redTrayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) }
        canvas.drawRoundRect(RectF(x - 16f * sc, groundY - 41f * sc, x - 2f * sc, groundY - 38f * sc), 2f * sc, 2f * sc, redTrayPaint)
        canvas.drawCircle(x - 11f * sc, groundY - 43f * sc, 2.4f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 204, 21) })
        canvas.drawCircle(x - 6f * sc, groundY - 43f * sc, 2.4f * sc, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(74, 222, 128) })

        // Ấm trà & 2 chén nhỏ
        canvas.drawOval(RectF(x + 4f * sc, groundY - 46f * sc, x + 14f * sc, groundY - 38f * sc), porcelainPaint)
        canvas.drawCircle(x + 9f * sc, groundY - 47f * sc, 2.0f * sc, redTrayPaint)
        canvas.drawRect(RectF(x + 15f * sc, groundY - 41f * sc, x + 18f * sc, groundY - 38f * sc), porcelainPaint)
        canvas.drawRect(RectF(x + 19f * sc, groundY - 41f * sc, x + 22f * sc, groundY - 38f * sc), porcelainPaint)
    }

    private fun drawFamilyMembersAroundPot(canvas: Canvas, cx: Float, groundY: Float, sc: Float) {
        val skinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 215, 170) }
        val whiteHairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(241, 245, 249) }
        val darkHairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(30, 27, 24) }
        val smilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(154, 52, 18)
            style = Paint.Style.STROKE
            strokeWidth = 1.3f * sc
            strokeCap = Paint.Cap.ROUND
        }

        // --- BÊN TRÁI NỒI BÁNH CHƯNG: ÔNG & BÀ ---
        // 1. Ông (cx - 72) mặc áo dài gấm xanh cổ truyền
        val ongX = cx - 72f * sc
        val ongRobe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(29, 78, 216) }
        val ongBody = Path().apply {
            moveTo(ongX - 13f * sc, groundY)
            quadTo(ongX - 15f * sc, groundY - 28f * sc, ongX - 6f * sc, groundY - 36f * sc)
            lineTo(ongX + 7f * sc, groundY - 36f * sc)
            quadTo(ongX + 15f * sc, groundY - 24f * sc, ongX + 16f * sc, groundY)
            close()
        }
        canvas.drawPath(ongBody, ongRobe)
        // Tay ông đưa về phía bếp lửa sưởi ấm
        canvas.drawRoundRect(RectF(ongX + 4f * sc, groundY - 25f * sc, ongX + 20f * sc, groundY - 19f * sc), 3f * sc, 3f * sc, ongRobe)
        canvas.drawCircle(ongX + 21f * sc, groundY - 22f * sc, 2.8f * sc, skinPaint)
        // Đầu & tóc bạc của ông
        canvas.drawCircle(ongX, groundY - 45f * sc, 9.2f * sc, skinPaint)
        canvas.drawArc(RectF(ongX - 9.5f * sc, groundY - 55f * sc, ongX + 9.5f * sc, groundY - 39f * sc), 175f, 195f, true, whiteHairPaint)
        canvas.drawArc(RectF(ongX - 1f * sc, groundY - 45f * sc, ongX + 6f * sc, groundY - 40f * sc), 15f, 140f, false, smilePaint)

        // 2. Bà (cx - 42) mặc áo dài/bà ba vàng ấm & khăn vấn
        val baX = cx - 42f * sc
        val baRobe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(217, 119, 6) }
        val baBody = Path().apply {
            moveTo(baX - 11f * sc, groundY)
            quadTo(baX - 12f * sc, groundY - 24f * sc, baX - 4f * sc, groundY - 32f * sc)
            lineTo(baX + 6f * sc, groundY - 32f * sc)
            quadTo(baX + 13f * sc, groundY - 22f * sc, baX + 13f * sc, groundY)
            close()
        }
        canvas.drawPath(baBody, baRobe)
        canvas.drawCircle(baX, groundY - 40f * sc, 8.2f * sc, skinPaint)
        canvas.drawCircle(baX - 7f * sc, groundY - 42f * sc, 4.2f * sc, whiteHairPaint)
        canvas.drawArc(RectF(baX - 8.5f * sc, groundY - 49f * sc, baX + 8.5f * sc, groundY - 35f * sc), 185f, 175f, true, whiteHairPaint)
        canvas.drawArc(RectF(baX - 1f * sc, groundY - 40f * sc, baX + 5f * sc, groundY - 36f * sc), 15f, 140f, false, smilePaint)

        // --- BÊN PHẢI NỒI BÁNH CHƯNG: BÉ NHỎ, MẸ & BA ---
        // 3. Bé nhỏ (cx + 38) ngồi cạnh bếp lửa mặc áo đỏ Tết
        val beX = cx + 38f * sc
        val beShirt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(239, 68, 68) }
        canvas.drawRoundRect(RectF(beX - 8f * sc, groundY - 22f * sc, beX + 8f * sc, groundY), 5f * sc, 5f * sc, beShirt)
        canvas.drawCircle(beX, groundY - 28f * sc, 6.8f * sc, skinPaint)
        canvas.drawArc(RectF(beX - 7.2f * sc, groundY - 35.5f * sc, beX + 7.2f * sc, groundY - 23f * sc), 175f, 200f, true, darkHairPaint)
        canvas.drawArc(RectF(beX - 4f * sc, groundY - 28f * sc, beX + 1f * sc, groundY - 24.5f * sc), 25f, 140f, false, smilePaint)

        // 4. Mẹ (cx + 60) mặc áo dài đỏ thắm dịu dàng
        val meX = cx + 60f * sc
        val meRobe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) }
        val meBody = Path().apply {
            moveTo(meX - 11f * sc, groundY)
            quadTo(meX - 11f * sc, groundY - 26f * sc, meX - 4f * sc, groundY - 34f * sc)
            lineTo(meX + 6f * sc, groundY - 34f * sc)
            quadTo(meX + 12f * sc, groundY - 24f * sc, meX + 12f * sc, groundY)
            close()
        }
        canvas.drawPath(meBody, meRobe)
        canvas.drawCircle(meX, groundY - 42f * sc, 8.4f * sc, skinPaint)
        canvas.drawArc(RectF(meX - 8.8f * sc, groundY - 51f * sc, meX + 9.2f * sc, groundY - 33f * sc), 185f, 210f, true, darkHairPaint)
        canvas.drawArc(RectF(meX - 5f * sc, groundY - 42f * sc, meX + 1f * sc, groundY - 37.5f * sc), 25f, 140f, false, smilePaint)

        // 5. Ba (cx + 85) mặc áo dài/sơ mi vàng đất ấm áp
        val ba2X = cx + 85f * sc
        val ba2Shirt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(202, 138, 4) }
        val ba2Body = Path().apply {
            moveTo(ba2X - 13f * sc, groundY)
            quadTo(ba2X - 13f * sc, groundY - 28f * sc, ba2X - 5f * sc, groundY - 37f * sc)
            lineTo(ba2X + 7f * sc, groundY - 37f * sc)
            quadTo(ba2X + 14f * sc, groundY - 26f * sc, ba2X + 14f * sc, groundY)
            close()
        }
        canvas.drawPath(ba2Body, ba2Shirt)
        canvas.drawCircle(ba2X, groundY - 46f * sc, 9.2f * sc, skinPaint)
        canvas.drawArc(RectF(ba2X - 9.5f * sc, groundY - 56f * sc, ba2X + 9.5f * sc, groundY - 40f * sc), 180f, 195f, true, darkHairPaint)
        canvas.drawArc(RectF(ba2X - 5.5f * sc, groundY - 46f * sc, ba2X + 1f * sc, groundY - 41f * sc), 25f, 140f, false, smilePaint)
    }

    private fun drawBanhChungPotAndFire(canvas: Canvas, cx: Float, groundY: Float, sc: Float) {
        // Mâm bánh chưng xanh gói lá dong buộc lạt đặt cạnh bếp (cx - 24)
        val leafGreen = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(22, 163, 74) }
        val leafLight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(74, 222, 128) }
        val tiePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 240, 138)
            strokeWidth = 1.0f * sc
        }
        val bcX = cx - 23f * sc
        canvas.drawRoundRect(RectF(bcX - 8f * sc, groundY - 6f * sc, bcX + 4f * sc, groundY), 1.5f * sc, 1.5f * sc, leafGreen)
        canvas.drawRoundRect(RectF(bcX - 6f * sc, groundY - 12f * sc, bcX + 6f * sc, groundY - 6f * sc), 1.5f * sc, 1.5f * sc, leafLight)
        canvas.drawLine(bcX - 2f * sc, groundY - 12f * sc, bcX - 2f * sc, groundY - 6f * sc, tiePaint)
        canvas.drawLine(bcX + 2f * sc, groundY - 12f * sc, bcX + 2f * sc, groundY - 6f * sc, tiePaint)

        // Thanh củi & bếp lửa hồng dưới nồi bánh chưng
        val logPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(67, 20, 7)
            strokeWidth = 3.5f * sc
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx - 17f * sc, groundY - 2f * sc, cx + 17f * sc, groundY - 6f * sc, logPaint)
        canvas.drawLine(cx - 15f * sc, groundY - 6f * sc, cx + 16f * sc, groundY - 2f * sc, logPaint)

        // Ngọn lửa đỏ cam + lõi vàng rực
        val flameOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(249, 115, 22) }
        val flameInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(253, 224, 71) }
        val firePath = Path().apply {
            moveTo(cx - 13f * sc, groundY - 3f * sc)
            quadTo(cx - 16f * sc, groundY - 13f * sc, cx - 7f * sc, groundY - 16f * sc)
            quadTo(cx, groundY - 22f * sc, cx + 7f * sc, groundY - 16f * sc)
            quadTo(cx + 16f * sc, groundY - 13f * sc, cx + 13f * sc, groundY - 3f * sc)
            close()
        }
        canvas.drawPath(firePath, flameOuter)
        canvas.drawOval(RectF(cx - 7f * sc, groundY - 13f * sc, cx + 7f * sc, groundY - 4f * sc), flameInner)

        // Nồi luộc bánh chưng bằng đồng/nhôm lớn đặt trên bếp
        val potBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - 16f * sc, groundY - 32f * sc, cx + 16f * sc, groundY - 12f * sc,
                intArrayOf(
                    Color.rgb(217, 119, 6),
                    Color.rgb(251, 191, 36),
                    Color.rgb(180, 83, 9)
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(cx - 16f * sc, groundY - 33f * sc, cx + 16f * sc, groundY - 12f * sc), 4f * sc, 4f * sc, potBodyPaint)

        // Quai nồi 2 bên & nắp nồi
        val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(146, 64, 14)
            style = Paint.Style.STROKE
            strokeWidth = 2.0f * sc
        }
        canvas.drawArc(RectF(cx - 20f * sc, groundY - 28f * sc, cx - 14f * sc, groundY - 21f * sc), 90f, 180f, false, handlePaint)
        canvas.drawArc(RectF(cx + 14f * sc, groundY - 28f * sc, cx + 20f * sc, groundY - 21f * sc), -90f, 180f, false, handlePaint)

        val lidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(253, 230, 138) }
        canvas.drawRoundRect(RectF(cx - 17.5f * sc, groundY - 35.5f * sc, cx + 17.5f * sc, groundY - 32f * sc), 2f * sc, 2f * sc, lidPaint)
        canvas.drawCircle(cx, groundY - 37.5f * sc, 2.5f * sc, handlePaint)

        // Làn hơi khói trắng ấm bay lên từ nồi bánh chưng
        val steamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(115, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1.8f * sc
            strokeCap = Paint.Cap.ROUND
        }
        val steam1 = Path().apply {
            moveTo(cx - 6f * sc, groundY - 40f * sc)
            quadTo(cx - 11f * sc, groundY - 50f * sc, cx - 5f * sc, groundY - 60f * sc)
        }
        val steam2 = Path().apply {
            moveTo(cx + 5f * sc, groundY - 40f * sc)
            quadTo(cx + 10f * sc, groundY - 52f * sc, cx + 4f * sc, groundY - 63f * sc)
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
