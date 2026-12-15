package com.custom.liquidwidget

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.util.TypedValue
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextClock
import android.widget.TextView
import java.util.Calendar
import java.util.Locale

data class WidgetPreviewConfig(
    val clockSize: Float = 46f,
    val textScale: Float = 0.95f,
    val bgAlpha: Int = 48,
    val bgColorHex: String = "#0F172A",
    val textColorHex: String = "#FFFFFF",
    val accentColorHex: String = "#FFD54F",
    val layoutMode: Int = 0,
    val fontType: String = "DEFAULT",
    val enableEffects: Boolean = true,
    val testEffectMode: String = "AUTO",
    val overrideCity: String? = null,
    val widgetTheme: String = "AUTO",
    val frost: Int = 55,
    val clockFormat: String = "24",
    val clockColor: String = "AUTO",
    val clockBg: String = "NONE",
    val clockColon: String = "BLINK",
    val quoteMode: String = "EVENT",
    val animate: Boolean = true,
    val countdownMode: String = "SOLAR",
    val lunarScale: Int = 100,
    val clockDate: Boolean = true,
    val sceneAvoid: Boolean = true,
    val sceneSize: Int = 100,
    val sceneShift: Int = 0,
    val previewWidthDp: Int = 340,
    val previewHeightDp: Int = 245
)

object WidgetPreviewHelper {

    fun renderPreview(context: Context, root: View, cfg: WidgetPreviewConfig) {
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val typeface = LiquidWidgetProvider.loadCustomTypeface(context, cfg.fontType)

        val cal = Calendar.getInstance()
        val dd = cal.get(Calendar.DAY_OF_MONTH)
        val mm = cal.get(Calendar.MONTH) + 1
        val yy = cal.get(Calendar.YEAR)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val isNight = (hour >= 18 || hour < 6)
        val isSleepTime = (hour >= 22 || hour < 5)

        val lunarToday = LunarCalendar.getLunarInfo(dd, mm, yy)
        val holiday = LunarCalendar.getVietnameseHoliday(dd, mm, yy)
        val descStr = prefs.getString("last_desc", "Ít mây") ?: "Ít mây"

        val weatherEff = LiquidWidgetProvider.detectWeatherEffect(descStr, isNight)
        val isRealRain = (weatherEff == "RAIN" || weatherEff == "THUNDER")
        val isCloudyWeather = (weatherEff == "SUN_CLOUD" || weatherEff == "MOON_CLOUD" || weatherEff == "CLOUD" || isRealRain)

        val activeEffect = if (!cfg.enableEffects) "NONE"
        else if (cfg.testEffectMode != "AUTO") cfg.testEffectMode
        else if (holiday.themeType != "NONE") holiday.themeType
        else weatherEff

        val style = WidgetTheme.resolve(context, cfg.widgetTheme, activeEffect, cfg.bgColorHex, cfg.bgAlpha, cfg.textColorHex, cfg.accentColorHex)
        val mainColor = style.mainColor
        val accentColor = style.accentColor

        val aspectRatio = if (root.width > 0 && root.height > 0) {
            (root.width.toFloat() / root.height.toFloat()).coerceIn(1.05f, 3.0f)
        } else 2.15f

        root.findViewById<ImageView>(R.id.iv_glass_bg)?.setImageBitmap(
            LiquidWidgetProvider.drawLiquidGlassBaseBitmap(style.bgHex, style.bgAlpha, aspectRatio, style.isLight, cfg.frost)
        )
        root.findViewById<ProgressBar>(R.id.pb_glass_shimmer)?.visibility = if (cfg.enableEffects) View.VISIBLE else View.GONE

        val artBmp = if (!cfg.enableEffects) null else LiquidWidgetProvider.resolveArtBitmap(context, activeEffect, lunarToday.first, aspectRatio, weatherEff)
        root.findViewById<ImageView>(R.id.iv_weather_art)?.apply {
            if (artBmp != null) {
                setImageBitmap(artBmp)
                visibility = View.VISIBLE
            } else {
                visibility = View.GONE
            }
        }

        val decorBmp = if (!cfg.enableEffects) null else WidgetArtRenderer.resolveForegroundDecorBitmap(context, activeEffect, aspectRatio)
        root.findViewById<ImageView>(R.id.iv_weather_decor)?.apply {
            if (decorBmp != null) {
                setImageBitmap(decorBmp)
                visibility = View.VISIBLE
            } else {
                visibility = View.GONE
            }
        }

        val windDir = prefs.getFloat("last_wind_dir", 225f)
        val isWestWind = (windDir > 180f && windDir < 360f)
        val isTetScene = (activeEffect == "TET")

        val isLightCloudy = cfg.enableEffects && !isTetScene && (
            activeEffect == "SUN_CLOUD" ||
            activeEffect == "MOON_CLOUD"
        )
        val isStormCloudy = cfg.enableEffects && !isTetScene && (
            activeEffect == "CLOUD" ||
            activeEffect == "RAIN" ||
            activeEffect == "THUNDER" ||
            ((activeEffect == "NATIONAL" || activeEffect == "MID_AUTUMN") && isRealRain)
        )
        val isTetCloudy = cfg.enableEffects && isTetScene && isCloudyWeather

        root.findViewById<View>(R.id.pb_clouds_light_ltr)?.visibility = if (isLightCloudy && isWestWind) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_clouds_light_rtl)?.visibility = if (isLightCloudy && !isWestWind) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_clouds_storm_ltr)?.visibility = if (isStormCloudy && isWestWind) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_clouds_storm_rtl)?.visibility = if (isStormCloudy && !isWestWind) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_clouds_tet_ltr)?.visibility = if (isTetCloudy && isWestWind) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_clouds_tet_rtl)?.visibility = if (isTetCloudy && !isWestWind) View.VISIBLE else View.GONE

        val showRain = cfg.enableEffects && (activeEffect == "RAIN" || activeEffect == "THUNDER" || ((activeEffect == "TET" || activeEffect == "NATIONAL" || activeEffect == "NEW_YEAR" || activeEffect == "MID_AUTUMN") && isRealRain))
        val showThunder = cfg.enableEffects && (activeEffect == "THUNDER" || ((activeEffect == "TET" || activeEffect == "NATIONAL") && weatherEff == "THUNDER"))
        val todayCal = Calendar.getInstance()
        val scene = SceneEffects.resolve(
            context, cfg.enableEffects, cfg.animate, activeEffect,
            todayCal.get(Calendar.DAY_OF_MONTH), todayCal.get(Calendar.MONTH) + 1, todayCal.get(Calendar.YEAR)
        )
        fun vis(on: Boolean) = if (on) View.VISIBLE else View.GONE
        val showMidAutumn = cfg.enableEffects && (activeEffect == "MID_AUTUMN")
        val showXmas = cfg.enableEffects && (activeEffect == "XMAS")
        val showMoonStars = cfg.enableEffects && (activeEffect == "MOON" || activeEffect == "MOON_CLOUD")

        root.findViewById<View>(R.id.pb_weather_rain)?.visibility = if (showRain) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_week_rain_splash)?.visibility = if (showRain) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_weather_thunder)?.visibility = if (showThunder) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_weather_tet)?.visibility = vis(scene.tetDecor)
        root.findViewById<View>(R.id.pb_weather_firework)?.visibility = vis(scene.fireworks)
        root.findViewById<View>(R.id.pb_tet_lights)?.visibility = vis(scene.lights)
        root.findViewById<View>(R.id.pb_tet_hangings)?.visibility = vis(scene.hangings)
        root.findViewById<ImageView>(R.id.iv_scene_stage)?.apply {
            if (scene.sceneBitmap != null) { setImageBitmap(scene.sceneBitmap); visibility = View.VISIBLE } else visibility = View.GONE
        }
        root.findViewById<View>(R.id.pb_scene_petals)?.visibility = vis(scene.petals)
        root.findViewById<View>(R.id.pb_scene_fire)?.visibility = vis(scene.fire)
        root.findViewById<View>(R.id.pb_scene_clean)?.visibility = vis(scene.clean)
        root.findViewById<View>(R.id.pb_scene_sad)?.visibility = vis(scene.sad)
        root.findViewById<View>(R.id.pb_scene_flag)?.visibility = vis(scene.flag)
        root.findViewById<View>(R.id.pb_scene_sparkle)?.visibility = vis(scene.sparkle)
        intArrayOf(R.id.pb_tet_corner_tl, R.id.pb_tet_corner_tr, R.id.pb_tet_corner_bl, R.id.pb_tet_corner_br).forEach {
            root.findViewById<View>(it)?.visibility = vis(scene.corners)
        }
        val stagePad = SceneEffects.stagePaddingPx(
            context, cfg.previewWidthDp, cfg.previewHeightDp,
            if (cfg.clockSize == 36f) 46f else cfg.clockSize, cfg.layoutMode, cfg.sceneAvoid, cfg.sceneSize, cfg.sceneShift
        )
        root.findViewById<View>(R.id.frame_scene_stage)?.setPadding(stagePad[0], stagePad[1], stagePad[2], stagePad[3])
        root.findViewById<View>(R.id.pb_weather_mid_autumn)?.visibility = if (showMidAutumn) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_weather_xmas)?.visibility = if (showXmas) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_weather_moon)?.visibility = if (showMoonStars) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.frame_sun)?.let { fs ->
            val sp = SunRenderer.overlayPaddingPx(context, cfg.previewWidthDp, cfg.previewHeightDp, aspectRatio)
            fs.setPadding(sp[0], sp[1], sp[2], sp[3])
        }
        root.findViewById<View>(R.id.pb_weather_sun)?.visibility = if (cfg.enableEffects && (activeEffect == "SUN" || activeEffect == "SUN_CLOUD" || activeEffect == "CLEAR")) View.VISIBLE else View.GONE

        intArrayOf(R.id.pb_clock_rain_umbrella, R.id.pb_clock_rain_umbrella_c, R.id.pb_clock_rain_umbrella_r).forEach { id ->
            root.findViewById<View>(id)?.visibility = if (showRain) View.VISIBLE else View.GONE
        }
        intArrayOf(R.id.pb_clock_sleep_zzz, R.id.pb_clock_sleep_zzz_c, R.id.pb_clock_sleep_zzz_r).forEach { id ->
            root.findViewById<View>(id)?.visibility = if (cfg.enableEffects && isSleepTime) View.VISIBLE else View.GONE
        }

        val effectiveClockSize = if (cfg.clockSize == 36f) 46f else cfg.clockSize
        val hourPattern = when (cfg.clockFormat) { "12" -> "hh"; "12N" -> "h"; else -> "HH" }
        val clockColor = WidgetTheme.clockColor(cfg.clockColor, style)
        val hourIds = setOf(R.id.tc_hour, R.id.tc_hour_c, R.id.tc_hour_r)
        intArrayOf(R.id.tc_hour, R.id.tc_hour_c, R.id.tc_hour_r, R.id.tc_minute, R.id.tc_minute_c, R.id.tc_minute_r).forEach { id ->
            root.findViewById<TextClock>(id)?.apply {
                setTextColor(clockColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, effectiveClockSize)
                this.typeface = typeface
                if (id in hourIds) {
                    format12Hour = hourPattern
                    format24Hour = hourPattern
                }
            }
        }
        intArrayOf(R.id.zone_clock_left, R.id.zone_clock_center, R.id.zone_clock_right).forEach { id ->
            root.findViewById<View>(id)?.setBackgroundResource(if (cfg.clockBg == "GLASS") R.drawable.bg_glass_pill else 0)
        }
        val colonVis = if (cfg.clockColon == "HIDDEN") View.GONE else View.VISIBLE
        val colonW = (effectiveClockSize * 0.34f * context.resources.displayMetrics.density).toInt()
        for (id in intArrayOf(R.id.pb_colon, R.id.pb_colon_c, R.id.pb_colon_r)) {
            root.findViewById<ProgressBar>(id)?.let { pb ->
                pb.visibility = colonVis
                pb.layoutParams = pb.layoutParams.apply { width = colonW }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    pb.indeterminateTintList = ColorStateList.valueOf(clockColor)
                }
            }
        }

        root.findViewById<View>(R.id.layout_header_left)?.visibility = if (cfg.layoutMode == 0) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.layout_header_center)?.visibility = if (cfg.layoutMode == 1) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.layout_header_right)?.visibility = if (cfg.layoutMode == 2) View.VISIBLE else View.GONE

        val curTempVal = prefs.getInt("last_temp_val", 28)
        val maxTempVal = prefs.getInt("last_max_val", 32)
        val quote = LunarCalendar.pickQuote(cfg.quoteMode, holiday, dd, mm, yy)
        val festival = if (holiday.name.isNotEmpty()) holiday.name else LiquidWidgetProvider.gcalEventOn(prefs, cal)
        val greeting = LiquidWidgetProvider.composeGreeting(
            LiquidWidgetProvider.buildSmartGreeting(hour, activeEffect, weatherEff, curTempVal, maxTempVal), cal, festival, accentColor, false
        )
        root.findViewById<TextView>(R.id.tv_quote)?.apply {
            if (quote.isNotEmpty()) {
                text = "“$quote”"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f * cfg.textScale)
                setTextColor((mainColor and 0x00FFFFFF) or (0xE0 shl 24))
                visibility = View.VISIBLE
            } else visibility = View.GONE
        }

        val dayOfWeek = arrayOf("", "Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")[cal.get(Calendar.DAY_OF_WEEK)]
        val nextEv = if (cfg.countdownMode != "OFF") LunarCalendar.getNextEvent(dd, mm, yy) { c -> LiquidWidgetProvider.gcalEventOn(prefs, c) } else null
        val countdownStr = nextEv?.let { LunarCalendar.countdownText(it.first, it.second) } ?: ""
        val solarBase = "$dayOfWeek, $dd tháng $mm, $yy"
        val solarStr = if (cfg.countdownMode == "SOLAR" && countdownStr.isNotEmpty()) "$solarBase · $countdownStr" else solarBase
        val solarBitmapStr = if (cfg.countdownMode == "SOLAR" && countdownStr.isNotEmpty()) "$solarBase\n$countdownStr" else solarBase
        val baseLunarStr = lunarToday.third

        val gcalEvent = LiquidWidgetProvider.gcalEventOn(prefs, cal)
        val folkEvent = LunarCalendar.getFolkBuddhistObservance(dd, mm, yy)
        val lunarCountdown = if (cfg.countdownMode == "LUNAR") countdownStr else ""
        val displayLunarOrHoliday = LunarCalendar.formatLunarDisplay(
            baseLunarStr = baseLunarStr,
            holidayName = holiday.name,
            gcalEvent = gcalEvent,
            folkBuddhistEvent = folkEvent,
            countdownStr = lunarCountdown
        )
        val compactLunarOrHoliday = displayLunarOrHoliday.replace("\n", " · ")
        val tempStr = prefs.getString("last_temp", "28°") ?: "28°"
        val cityStr = cfg.overrideCity ?: (prefs.getString("last_city", "🏙️ TP. Hồ Chí Minh") ?: "🏙️ TP. Hồ Chí Minh")
        val rangeStr = prefs.getString("last_range", "↑32° ↓24°") ?: "↑32° ↓24°"

        root.findViewById<TextView>(R.id.tv_greeting)?.apply {
            text = greeting
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f * cfg.textScale)
            setTextColor(mainColor)
            this.typeface = typeface
        }

        root.findViewById<ImageView>(R.id.iv_solar_custom)?.setImageBitmap(LiquidWidgetProvider.drawTextBitmap(context, solarBitmapStr, 12.5f * cfg.textScale, mainColor, typeface))
        root.findViewById<ImageView>(R.id.iv_lunar_custom)?.setImageBitmap(LiquidWidgetProvider.drawTextBitmap(context, displayLunarOrHoliday, 12f * cfg.textScale * (cfg.lunarScale / 100f), accentColor, typeface))

        // Dải hoa súng trôi trên nước khi tới Mùng 1 hoặc Rằm (15 Âm lịch)
        val showLunarWaterLily = cfg.enableEffects && cfg.animate && (lunarToday.first == 1 || lunarToday.first == 15)
        root.findViewById<ImageView>(R.id.iv_lunar_water_lily)?.apply {
            if (showLunarWaterLily) {
                val density = context.resources.displayMetrics.density
                val lilyW = if (width > 0) width else (cfg.previewWidthDp * 0.5f * density).toInt().coerceAtLeast(220)
                val lilyH = if (height > 0) height else (30f * density).toInt().coerceAtLeast(56)
                setImageBitmap(
                    WidgetArtRenderer.drawLunarWaterLilyBitmap(
                        widthPx = lilyW,
                        heightPx = lilyH,
                        lunarDay = lunarToday.first,
                        isNight = isNight,
                        isLightTheme = style.isLight
                    )
                )
                visibility = View.VISIBLE
            } else {
                visibility = View.GONE
            }
        }

        root.findViewById<ImageView>(R.id.iv_temp_custom)?.setImageBitmap(LiquidWidgetProvider.drawTextBitmap(context, tempStr, 31f * cfg.textScale, mainColor, typeface))

        fun bindTv(id: Int, txt: String, sp: Float, col: Int) {
            root.findViewById<TextView>(id)?.apply {
                text = txt
                setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * cfg.textScale)
                setTextColor(col)
                this.typeface = typeface
            }
        }

        bindTv(R.id.tv_weather_desc, descStr, 12f, mainColor)
        bindTv(R.id.tv_city, cityStr, 11f, mainColor)
        bindTv(R.id.tv_temp_range, rangeStr, 11f, mainColor)
        bindTv(R.id.tv_sub_center, "$solarStr · $compactLunarOrHoliday · $tempStr $descStr", 11.5f, mainColor)
        bindTv(R.id.tv_weather_left_r, "$tempStr · $descStr · $cityStr", 12f, mainColor)
        bindTv(R.id.tv_solar_left_r, solarStr, 11.5f, mainColor)
        bindTv(R.id.tv_lunar_left_r, displayLunarOrHoliday, 11f, accentColor)
        bindTv(R.id.tv_range_right_r, rangeStr, 11f, mainColor)

        val weekCal = Calendar.getInstance()
        val currentDow = weekCal.get(Calendar.DAY_OF_WEEK)
        val offsetToMon = if (currentDow == Calendar.SUNDAY) -6 else Calendar.MONDAY - currentDow
        val todayIndexInWeek = if (currentDow == Calendar.SUNDAY) 6 else currentDow - Calendar.MONDAY
        weekCal.add(Calendar.DAY_OF_MONTH, offsetToMon)

        val dayIds = intArrayOf(R.id.day_0, R.id.day_1, R.id.day_2, R.id.day_3, R.id.day_4, R.id.day_5, R.id.day_6)
        val labels = arrayOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

        for (i in 0..6) {
            val d = weekCal.get(Calendar.DAY_OF_MONTH)
            val m = weekCal.get(Calendar.MONTH) + 1
            val y = weekCal.get(Calendar.YEAR)
            val lunar = LunarCalendar.getLunarInfo(d, m, y)

            val nextCal = (weekCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
            val nextLunar = LunarCalendar.getLunarInfo(nextCal.get(Calendar.DAY_OF_MONTH), nextCal.get(Calendar.MONTH) + 1, nextCal.get(Calendar.YEAR))
            val isGoldDotDay = (lunar.first == 14 || lunar.first == 15 || lunar.first == 1 || nextLunar.first == 1)
            val dayHoliday = LunarCalendar.getVietnameseHoliday(d, m, y)
            val gcalDayKey = String.format(Locale.US, "gcal_vn_%04d%02d%02d", y, m, d)
            val isMajorHoliday = dayHoliday.themeType == "TET" || dayHoliday.themeType == "NATIONAL" || dayHoliday.themeType == "NEW_YEAR" || !prefs.getString(gcalDayKey, null).isNullOrBlank()

            val baseText = "${labels[i]}\n$d\n${lunar.first}/${lunar.second}"
            root.findViewById<TextView>(dayIds[i])?.apply {
                if (isGoldDotDay) {
                    val fullText = "$baseText●"
                    val spannable = SpannableString(fullText)
                    val dotStart = fullText.length - 1
                    spannable.setSpan(ForegroundColorSpan(Color.parseColor("#FDE047")), dotStart, fullText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    spannable.setSpan(RelativeSizeSpan(1.35f), dotStart, fullText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    text = spannable
                } else {
                    text = baseText
                }
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f * cfg.textScale)
                this.typeface = typeface
                if (i == todayIndexInWeek) {
                    setBackgroundResource(R.drawable.bg_glass_pill)
                    setTextColor(accentColor)
                } else {
                    setBackgroundResource(0)
                    val isRedDay = (i == 6) || isMajorHoliday
                    setTextColor(if (isRedDay) style.redDayColor else mainColor)
                }
            }
            weekCal.add(Calendar.DAY_OF_MONTH, 1)
        }

        val fcIds = intArrayOf(R.id.fc_0, R.id.fc_1, R.id.fc_2, R.id.fc_3, R.id.fc_4, R.id.fc_5, R.id.fc_6)
        for (i in 0..6) {
            val colHeader = if (i == todayIndexInWeek) "Nay" else labels[i]
            val forecastOffset = i - todayIndexInWeek
            val content = if (forecastOffset >= 0) {
                val raw = prefs.getString("fc_$forecastOffset", "⛅\n32°\n24°")
                "$colHeader\n$raw"
            } else {
                "$colHeader\n·\n--°\n--°"
            }
            root.findViewById<TextView>(fcIds[i])?.apply {
                text = content
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f * cfg.textScale)
                setTextColor(if (i == todayIndexInWeek) accentColor else mainColor)
                this.typeface = typeface
            }
        }
        if (!cfg.animate) SceneEffects.ANIMATED_IDS.forEach { root.findViewById<View>(it)?.visibility = View.GONE }
    }
}
