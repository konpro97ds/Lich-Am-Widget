package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import java.io.File
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object WidgetArtRenderer {

    fun drawLunarWaterLilyBitmap(
        widthPx: Int,
        heightPx: Int,
        lunarDay: Int,
        isNight: Boolean,
        isLightTheme: Boolean,
        phaseMillis: Long = System.currentTimeMillis()
    ): Bitmap {
        val w = widthPx.coerceAtLeast(180)
        val h = heightPx.coerceAtLeast(48)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val clipRect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val cornerRadius = h * 0.32f
        val clipPath = Path().apply {
            addRoundRect(clipRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val waterTop = when {
            isLightTheme -> Color.argb(150, 56, 189, 248)
            isNight -> Color.argb(165, 14, 116, 144)
            else -> Color.argb(155, 34, 211, 238)
        }
        val waterBottom = when {
            isLightTheme -> Color.argb(215, 2, 132, 199)
            isNight -> Color.argb(225, 8, 47, 73)
            else -> Color.argb(215, 6, 182, 212)
        }
        val waterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), waterTop, waterBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(clipRect, waterPaint)

        val wavePhase = (phaseMillis % 6000L) / 6000.0 * (2.0 * PI)
        val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
            strokeCap = Paint.Cap.ROUND
            color = if (isLightTheme) Color.argb(175, 255, 255, 255) else Color.argb(145, 224, 242, 254)
        }
        for (row in 0..2) {
            val baseY = h * (0.28f + row * 0.28f)
            val path = Path()
            var x = 0f
            val step = 12f
            while (x <= w + step) {
                val y = baseY + sin(x * 0.045 + wavePhase + row * 1.3).toFloat() * 2.5f
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += step
            }
            canvas.drawPath(path, ripplePaint)
        }

        val flowerCount = if (lunarDay == 15) 3 else 2
        val driftSpeed = (phaseMillis % 24000L) / 24000f

        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isLightTheme) Color.argb(235, 21, 128, 61) else Color.argb(235, 34, 197, 94)
        }
        val petalOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (lunarDay == 15) Color.argb(248, 244, 114, 182) else Color.argb(248, 251, 207, 232)
        }
        val petalInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (lunarDay == 15) Color.argb(252, 251, 113, 133) else Color.argb(252, 249, 168, 212)
        }
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(255, 250, 204, 21)
        }

        val minSide = minOf(w.toFloat(), h.toFloat())

        for (i in 0 until flowerCount) {
            val rawX = ((i.toFloat() / flowerCount) + driftSpeed) % 1.0f
            val cx = rawX * (w + 60f) - 30f
            val cy = h * (0.48f + (if (i % 2 == 0) -0.08f else 0.10f)) +
                cos(wavePhase + i * 2.1).toFloat() * 2.5f

            val radius = minSide * 0.25f

            canvas.drawOval(
                cx - radius * 1.45f,
                cy - radius * 0.25f,
                cx + radius * 1.45f,
                cy + radius * 0.95f,
                leafPaint
            )

            val petals = 7
            for (p in 0 until petals) {
                val angle = -PI + (p.toDouble() / (petals - 1)) * PI
                val px = cx + cos(angle).toFloat() * radius * 0.65f
                val py = cy + sin(angle).toFloat() * radius * 0.55f
                canvas.drawCircle(px, py, radius * 0.36f, petalOuterPaint)
            }

            canvas.drawCircle(cx, cy - radius * 0.1f, radius * 0.42f, petalInnerPaint)
            canvas.drawCircle(cx, cy - radius * 0.16f, radius * 0.20f, centerPaint)
        }

        canvas.restore()
        return bmp
    }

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

    /** Vẽ chữ thành ảnh. Hỗ trợ nhiều dòng (\n): dòng thứ 2 trở đi nhỏ hơn một chút và nhạt hơn. */
    fun drawTextBitmap(context: Context, text: String, spSize: Float, color: Int, tf: Typeface): Bitmap {
        val density = context.resources.displayMetrics.density
        val lines = text.split("\n")
        fun paintFor(idx: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = spSize * density * (if (idx == 0) 1f else 0.84f)
            this.color = if (idx == 0) color else Color.argb((Color.alpha(color) * 0.9f).toInt(), Color.red(color), Color.green(color), Color.blue(color))
            typeface = tf
            setShadowLayer(4f * density, 0f, 1.5f * density, Color.argb(175, 0, 0, 0))
        }
        val paints = lines.indices.map { paintFor(it) }
        val width = (paints.indices.maxOf { paints[it].measureText(lines[it]) } + 12 * density).toInt().coerceAtLeast(10)
        val heights = paints.map { it.fontMetrics.descent - it.fontMetrics.ascent + 2 * density }
        val height = (heights.sum() + 2 * density).toInt().coerceAtLeast(10)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        var y = 1 * density
        for (i in lines.indices) {
            canvas.drawText(lines[i], 2 * density, y - paints[i].fontMetrics.ascent, paints[i])
            y += heights[i]
        }
        return bmp
    }

    fun load3DArtBitmap(context: Context, resName: String): Bitmap? {
        val resId = context.resources.getIdentifier(resName, "drawable", context.packageName)
        if (resId == 0) return null
        return try {
            val bmp = BitmapFactory.decodeResource(context.resources, resId)
            if (bmp != null && bmp.width >= 32 && bmp.height >= 32) bmp else null
        } catch (_: Exception) {
            null
        }
    }

    fun resolveArtBitmap(
        context: Context,
        effectType: String,
        lunarDay: Int,
        aspectRatio: Float = 2.15f,
        weatherEffect: String = "NONE"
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
        if (effectType == "TET" || effectType == "NATIONAL" || effectType == "NEW_YEAR") {
            return TetReunionRenderer.renderBackground(context, aspectRatio = aspectRatio, weatherEffect = weatherEffect)
        }
        if (effectType == "CLEAR" || effectType == "SUN" || effectType == "SUN_CLOUD") {
            return SunRenderer.render(aspectRatio, SunRenderer.cloudLevel(effectType))
        }
        if (effectType == "RAIN" || effectType == "THUNDER") {
            return renderStormCloudBitmap(isThunder = (effectType == "THUNDER"), aspectRatio = aspectRatio)
        }

        val resName = when (effectType) {
            "SUN" -> "art_sun"
            "CLEAR" -> "art_clear"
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

    fun resolveForegroundDecorBitmap(context: Context, effectType: String, aspectRatio: Float = 2.15f): Bitmap? {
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

        val phase = MoonPhase.compute()
        val isWaxing = phase.waxing
        val illumination = phase.illumination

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

        val solidCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(238, 12, 18, 32)
        }
        canvas.drawCircle(cx, cy, r - 0.5f, solidCorePaint)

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
                    val px = cx - (rx * cos(ang)).toFloat()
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

    private var frostTile: Bitmap? = null

    /** Ô nhiễu hạt mịn lặp lại, tạo cảm giác kính mờ (frosted). */
    private fun frostNoiseTile(): Bitmap {
        frostTile?.let { return it }
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val rng = Random(1234L)
        val px = IntArray(size * size)
        for (i in px.indices) {
            val v = rng.nextInt(256)
            px[i] = if (v > 128) Color.argb((v - 128) / 3, 255, 255, 255) else Color.argb((128 - v) / 5, 0, 0, 0)
        }
        bmp.setPixels(px, 0, size, 0, 0, size, size)
        frostTile = bmp
        return bmp
    }

    /**
     * Kính lỏng mờ: nền màu trong suốt + các đốm sáng bị khúc xạ mờ phía sau + hạt sương mịn
     * + vệt phản chiếu cong như giọt nước + viền sáng. [frostPercent] 0..100 = độ mờ/sương của kính.
     */
    fun drawLiquidGlassBaseBitmap(
        hexColor: String,
        alphaPercent: Int,
        aspectRatio: Float = 2.15f,
        light: Boolean = false,
        frostPercent: Int = 55
    ): Bitmap {
        val frost = (frostPercent / 100f).coerceIn(0f, 1f)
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
                    Color.argb((alpha * 1.15f).toInt().coerceAtMost(255), (r * 0.88f).toInt(), (g * 0.88f).toInt(), (b * 0.92f).toInt())
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, glassBasePaint)

        val blobAlpha = (30 + 70 * frost).toInt()
        val blobs = arrayOf(
            floatArrayOf(0.18f, 0.28f, 0.34f, if (light) 255f else 120f, if (light) 214f else 190f, 255f),
            floatArrayOf(0.82f, 0.72f, 0.38f, 255f, if (light) 200f else 170f, if (light) 220f else 120f),
            floatArrayOf(0.55f, 0.10f, 0.22f, 190f, 255f, 230f)
        )
        for (bl in blobs) {
            val blobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((blobAlpha * if (light) 0.8f else 0.55f).toInt(), bl[3].toInt(), bl[4].toInt(), bl[5].toInt())
                maskFilter = BlurMaskFilter(h * 0.30f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawCircle(w * bl[0], h * bl[1], h * bl[2], blobPaint)
        }

        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w * 0.85f, h * 0.85f,
                intArrayOf(
                    Color.argb(if (light) 120 else 58, 255, 255, 255),
                    Color.argb(12, 255, 255, 255),
                    Color.argb(0, 255, 255, 255),
                    Color.argb(if (light) 70 else 32, 255, 255, 255)
                ),
                floatArrayOf(0f, 0.35f, 0.7f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, sheenPaint)

        val noisePaint = Paint().apply {
            shader = BitmapShader(frostNoiseTile(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            this.alpha = (255 * (0.25f + 0.75f * frost)).toInt()
        }
        canvas.drawRect(rect, noisePaint)

        val dropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h * 0.5f,
                intArrayOf(Color.argb((60 + 70 * frost).toInt(), 255, 255, 255), Color.argb(0, 255, 255, 255)),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawOval(RectF(w * 0.04f, -h * 0.28f, w * 0.78f, h * 0.30f), dropPaint)

        val depthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, h * 0.55f, 0f, h.toFloat(),
                intArrayOf(Color.argb(0, 0, 0, 0), Color.argb(if (light) 26 else 52, 0, 0, 0)),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, depthPaint)

        val innerRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(Color.argb(if (light) 190 else 105, 255, 255, 255), Color.TRANSPARENT, Color.argb(if (light) 90 else 50, 255, 255, 255)),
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
