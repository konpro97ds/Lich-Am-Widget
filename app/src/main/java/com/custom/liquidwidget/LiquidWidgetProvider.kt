package com.custom.liquidwidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.io.File
import java.util.Calendar
import java.util.Random
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class LiquidWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, LiquidWidgetProvider::class.java))

        when (intent.action) {
            Intent.ACTION_USER_PRESENT,
            Intent.ACTION_SCREEN_ON,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "com.custom.liquidwidget.PLAY_EFFECT",
            "com.custom.liquidwidget.TICK_CLOCK" -> {
                for (id in ids) updateAppWidget(context, manager, id)
                schedulePeriodicRefresh(context)
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
        scheduleWeatherUpdate(context)
        schedulePeriodicRefresh(context)
    }

    companion object {
        private fun buildClockPendingIntent(context: Context): PendingIntent {
            val clockPackages = listOf(
                "com.coloros.alarmclock",
                "com.oplus.alarmclock",
                "com.oneplus.deskclock",
                "com.google.android.deskclock",
                "com.android.deskclock",
                "com.sec.android.app.clockpackage"
            )
            for (pkg in clockPackages) {
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    return PendingIntent.getActivity(context, 11, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                }
            }
            val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return PendingIntent.getActivity(context, 11, alarmIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun buildCalendarPendingIntent(context: Context): PendingIntent {
            val calPackages = listOf(
                "com.coloros.calendar",
                "com.oplus.calendar",
                "com.google.android.calendar",
                "com.samsung.android.calendar",
                "com.android.calendar"
            )
            for (pkg in calPackages) {
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    return PendingIntent.getActivity(context, 12, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                }
            }
            val catIntent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (catIntent.resolveActivity(context.packageManager) != null) {
                return PendingIntent.getActivity(context, 12, catIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
            ContentUris.appendId(builder, System.currentTimeMillis())
            val calIntent = Intent(Intent.ACTION_VIEW).setData(builder.build()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return PendingIntent.getActivity(context, 12, calIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun buildWeatherPendingIntent(context: Context): PendingIntent {
            val weatherPackages = listOf(
                "com.coloros.weather2",
                "com.coloros.weather",
                "com.oplus.weather",
                "com.heytap.weather",
                "com.google.android.apps.weather",
                "com.miui.weather2",
                "com.sec.android.daemonapp"
            )
            for (pkg in weatherPackages) {
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    return PendingIntent.getActivity(context, 13, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                }
            }
            val catIntent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_WEATHER).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (catIntent.resolveActivity(context.packageManager) != null) {
                return PendingIntent.getActivity(context, 13, catIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=thoi+tiet")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return PendingIntent.getActivity(context, 13, webIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_liquid)
            val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)

            val opts = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320).coerceAtLeast(220)
            val minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 150).coerceAtLeast(110)
            val aspectRatio = (minW.toFloat() / minH.toFloat()).coerceIn(1.05f, 3.0f)

            val clockSize = prefs.getInt("clock_size", 36).toFloat()
            val textScale = prefs.getInt("text_scale", 95) / 100f
            val bgAlpha = prefs.getInt("bg_alpha", 48)
            val bgColorHex = prefs.getString("bg_color", "#0F172A") ?: "#0F172A"
            val textColorHex = prefs.getString("text_color", "#FFFFFF") ?: "#FFFFFF"
            val accentColorHex = prefs.getString("accent_color", "#FFD54F") ?: "#FFD54F"
            val layoutMode = prefs.getInt("layout_mode", 0)
            val fontType = prefs.getString("font_type", "DEFAULT") ?: "DEFAULT"
            val enableEffects = prefs.getBoolean("enable_effects", true)
            val testEffectMode = prefs.getString("test_effect", "AUTO") ?: "AUTO"

            val mainColor = Color.parseColor(textColorHex)
            val accentColor = Color.parseColor(accentColorHex)
            val typeface = loadCustomTypeface(context, fontType)

            val cal = Calendar.getInstance()
            val dd = cal.get(Calendar.DAY_OF_MONTH)
            val mm = cal.get(Calendar.MONTH) + 1
            val yy = cal.get(Calendar.YEAR)
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val isNight = (hour >= 18 || hour < 6)

            val lunarToday = LunarCalendar.getLunarInfo(dd, mm, yy)
            val lunarDay = lunarToday.first
            val holiday = LunarCalendar.getVietnameseHoliday(dd, mm, yy)
            val descStr = prefs.getString("last_desc", "Đang tải...") ?: "Đang tải..."

            val weatherEff = detectWeatherEffect(descStr, isNight)
            val isRealRain = (weatherEff == "RAIN" || weatherEff == "THUNDER")

            val activeEffect = if (!enableEffects) "NONE"
            else if (testEffectMode != "AUTO") testEffectMode
            else if (holiday.themeType != "NONE") holiday.themeType
            else weatherEff

            views.setImageViewBitmap(
                R.id.iv_glass_bg,
                drawLiquidGlassBaseBitmap(bgColorHex, bgAlpha, aspectRatio)
            )
            views.setViewVisibility(R.id.pb_glass_shimmer, if (enableEffects) View.VISIBLE else View.GONE)

            val artBmp = if (!enableEffects) null else resolveArtBitmap(context, activeEffect, lunarDay, aspectRatio)
            if (artBmp != null) {
                views.setImageViewBitmap(R.id.iv_weather_art, artBmp)
                views.setViewVisibility(R.id.iv_weather_art, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.iv_weather_art, View.GONE)
            }

            val showRain = enableEffects && (activeEffect == "RAIN" || activeEffect == "THUNDER" || ((activeEffect == "TET" || activeEffect == "NATIONAL" || activeEffect == "MID_AUTUMN") && isRealRain))
            val showThunder = enableEffects && (activeEffect == "THUNDER" || ((activeEffect == "TET" || activeEffect == "NATIONAL") && weatherEff == "THUNDER"))
            val showTet = enableEffects && (activeEffect == "TET" || activeEffect == "NATIONAL")
            val showMidAutumn = enableEffects && (activeEffect == "MID_AUTUMN")
            val showXmas = enableEffects && (activeEffect == "XMAS")
            val showMoonStars = enableEffects && (activeEffect == "MOON" || activeEffect == "MOON_CLOUD")

            views.setViewVisibility(R.id.pb_weather_rain, if (showRain) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_week_rain_splash, if (showRain) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_weather_thunder, if (showThunder) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_weather_tet, if (showTet) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_weather_mid_autumn, if (showMidAutumn) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_weather_xmas, if (showXmas) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_weather_moon, if (showMoonStars) View.VISIBLE else View.GONE)

            val hourIds = intArrayOf(R.id.tc_hour, R.id.tc_hour_c, R.id.tc_hour_r)
            val minIds = intArrayOf(R.id.tc_minute, R.id.tc_minute_c, R.id.tc_minute_r)

            for (hId in hourIds) {
                views.setTextColor(hId, mainColor)
                views.setTextViewTextSize(hId, TypedValue.COMPLEX_UNIT_SP, clockSize)
                views.setCharSequence(hId, "setFormat24Hour", "HH")
                views.setCharSequence(hId, "setFormat12Hour", "HH")
            }
            for (mId in minIds) {
                views.setTextColor(mId, mainColor)
                views.setTextViewTextSize(mId, TypedValue.COMPLEX_UNIT_SP, clockSize)
                views.setCharSequence(mId, "setFormat24Hour", "mm")
                views.setCharSequence(mId, "setFormat12Hour", "mm")
            }

            views.setViewVisibility(R.id.pb_colon, View.VISIBLE)
            views.setViewVisibility(R.id.pb_colon_c, View.VISIBLE)
            views.setViewVisibility(R.id.pb_colon_r, View.VISIBLE)

            views.setViewVisibility(R.id.layout_header_left, if (layoutMode == 0) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.layout_header_center, if (layoutMode == 1) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.layout_header_right, if (layoutMode == 2) View.VISIBLE else View.GONE)

            val greeting = when (hour) {
                in 5..10 -> "Chào buổi sáng ⚙"
                in 11..13 -> "Chào buổi trưa ⚙"
                in 14..17 -> "Chào buổi chiều ⚙"
                else -> "Chào buổi tối ⚙"
            }
            val dayOfWeek = arrayOf("", "Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")[cal.get(Calendar.DAY_OF_WEEK)]
            val solarStr = "$dayOfWeek, $dd Thg $mm, $yy"
            val baseLunarStr = lunarToday.third
            val upcomingStr = LunarCalendar.getNextUpcomingHoliday(dd, mm, yy)
            val displayLunarOrHoliday = when {
                holiday.name.isNotEmpty() -> "${holiday.name} · $baseLunarStr"
                upcomingStr.isNotEmpty() -> "$baseLunarStr · $upcomingStr"
                else -> baseLunarStr
            }
            val tempStr = prefs.getString("last_temp", "--°") ?: "--°"
            val cityStr = prefs.getString("last_city", "🏙️ TP. Hồ Chí Minh") ?: "🏙️ TP. Hồ Chí Minh"
            val rangeStr = prefs.getString("last_range", "↑--° ↓--°") ?: "↑--° ↓--°"

            views.setTextViewText(R.id.tv_greeting, greeting)
            views.setTextViewTextSize(R.id.tv_greeting, TypedValue.COMPLEX_UNIT_SP, 10.5f * textScale)
            views.setTextColor(R.id.tv_greeting, mainColor)

            views.setImageViewBitmap(R.id.iv_solar_custom, drawTextBitmap(context, solarStr, 12.5f * textScale, mainColor, typeface))
            views.setImageViewBitmap(R.id.iv_lunar_custom, drawTextBitmap(context, displayLunarOrHoliday, 12f * textScale, accentColor, typeface))
            views.setImageViewBitmap(R.id.iv_temp_custom, drawTextBitmap(context, tempStr, 31f * textScale, mainColor, typeface))
            views.setTextViewText(R.id.tv_weather_desc, descStr)
            views.setTextViewText(R.id.tv_city, cityStr)
            views.setTextViewText(R.id.tv_temp_range, rangeStr)
            views.setTextViewTextSize(R.id.tv_weather_desc, TypedValue.COMPLEX_UNIT_SP, 12f * textScale)
            views.setTextViewTextSize(R.id.tv_city, TypedValue.COMPLEX_UNIT_SP, 11f * textScale)
            views.setTextViewTextSize(R.id.tv_temp_range, TypedValue.COMPLEX_UNIT_SP, 11f * textScale)
            views.setTextColor(R.id.tv_weather_desc, mainColor)
            views.setTextColor(R.id.tv_city, mainColor)
            views.setTextColor(R.id.tv_temp_range, mainColor)

            views.setTextViewText(R.id.tv_sub_center, "$solarStr · $displayLunarOrHoliday · $tempStr $descStr")
            views.setTextViewTextSize(R.id.tv_sub_center, TypedValue.COMPLEX_UNIT_SP, 11.5f * textScale)
            views.setTextColor(R.id.tv_sub_center, mainColor)

            views.setTextViewText(R.id.tv_weather_left_r, "$tempStr · $descStr · $cityStr")
            views.setTextViewText(R.id.tv_solar_left_r, solarStr)
            views.setTextViewText(R.id.tv_lunar_left_r, displayLunarOrHoliday)
            views.setTextViewText(R.id.tv_range_right_r, rangeStr)
            views.setTextViewTextSize(R.id.tv_weather_left_r, TypedValue.COMPLEX_UNIT_SP, 12f * textScale)
            views.setTextViewTextSize(R.id.tv_solar_left_r, TypedValue.COMPLEX_UNIT_SP, 11.5f * textScale)
            views.setTextViewTextSize(R.id.tv_lunar_left_r, TypedValue.COMPLEX_UNIT_SP, 11f * textScale)
            views.setTextViewTextSize(R.id.tv_range_right_r, TypedValue.COMPLEX_UNIT_SP, 11f * textScale)
            views.setTextColor(R.id.tv_weather_left_r, mainColor)
            views.setTextColor(R.id.tv_solar_left_r, mainColor)
            views.setTextColor(R.id.tv_lunar_left_r, accentColor)
            views.setTextColor(R.id.tv_range_right_r, mainColor)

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
                val isMajorHoliday = dayHoliday.themeType == "TET" || dayHoliday.themeType == "NATIONAL"

                val baseText = "${labels[i]}\n$d\n${lunar.first}/${lunar.second}"
                if (isGoldDotDay) {
                    val fullText = "$baseText●"
                    val spannable = SpannableString(fullText)
                    val dotStart = fullText.length - 1
                    spannable.setSpan(ForegroundColorSpan(Color.parseColor("#FDE047")), dotStart, fullText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    spannable.setSpan(RelativeSizeSpan(1.35f), dotStart, fullText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    views.setTextViewText(dayIds[i], spannable)
                } else {
                    views.setTextViewText(dayIds[i], baseText)
                }

                views.setTextViewTextSize(dayIds[i], TypedValue.COMPLEX_UNIT_SP, 10.5f * textScale)

                if (i == todayIndexInWeek) {
                    views.setInt(dayIds[i], "setBackgroundResource", R.drawable.bg_glass_pill)
                    views.setTextColor(dayIds[i], accentColor)
                } else {
                    views.setInt(dayIds[i], "setBackgroundResource", 0)
                    val isRedDay = (i == 6) || isMajorHoliday
                    views.setTextColor(dayIds[i], if (isRedDay) Color.parseColor("#FF8A80") else mainColor)
                }
                weekCal.add(Calendar.DAY_OF_MONTH, 1)
            }

            val fcIds = intArrayOf(R.id.fc_0, R.id.fc_1, R.id.fc_2, R.id.fc_3, R.id.fc_4, R.id.fc_5, R.id.fc_6)
            for (i in 0..6) {
                val colHeader = if (i == todayIndexInWeek) "Nay" else labels[i]
                val forecastOffset = i - todayIndexInWeek
                if (forecastOffset >= 0) {
                    val raw = prefs.getString("fc_$forecastOffset", "⛅\n--°\n--°")
                    views.setTextViewText(fcIds[i], "$colHeader\n$raw")
                } else {
                    views.setTextViewText(fcIds[i], "$colHeader\n·\n--°\n--°")
                }
                views.setTextViewTextSize(fcIds[i], TypedValue.COMPLEX_UNIT_SP, 10.5f * textScale)
                views.setTextColor(fcIds[i], if (i == todayIndexInWeek) accentColor else mainColor)
            }

            val playEffectIntent = Intent(context, LiquidWidgetProvider::class.java).apply {
                action = "com.custom.liquidwidget.PLAY_EFFECT"
            }
            val playEffectPi = PendingIntent.getBroadcast(context, 14, playEffectIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val settingsPi = PendingIntent.getActivity(context, 10, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val clockPi = buildClockPendingIntent(context)
            val calPi = buildCalendarPendingIntent(context)
            val weatherPi = buildWeatherPendingIntent(context)

            views.setOnClickPendingIntent(R.id.widget_root, playEffectPi)
            views.setOnClickPendingIntent(R.id.tv_greeting, settingsPi)
            views.setOnClickPendingIntent(R.id.zone_clock_left, clockPi)
            views.setOnClickPendingIntent(R.id.zone_clock_center, clockPi)
            views.setOnClickPendingIntent(R.id.zone_clock_right, clockPi)
            views.setOnClickPendingIntent(R.id.zone_calendar_left, calPi)
            views.setOnClickPendingIntent(R.id.zone_week_calendar, calPi)
            views.setOnClickPendingIntent(R.id.tv_sub_center, calPi)
            views.setOnClickPendingIntent(R.id.zone_info_left_in_right_mode, calPi)
            views.setOnClickPendingIntent(R.id.zone_weather_right, weatherPi)
            views.setOnClickPendingIntent(R.id.zone_forecast_weather, weatherPi)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun detectWeatherEffect(desc: String, isNight: Boolean = false): String = when {
            desc.contains("Giông") || desc.contains("bão") -> "THUNDER"
            desc.contains("mưa") || desc.contains("Mưa") -> "RAIN"
            desc.contains("quang") || desc.contains("nắng") -> if (isNight) "MOON" else "SUN"
            desc.contains("Ít mây") || desc.contains("Có mây") -> if (isNight) "MOON_CLOUD" else "SUN_CLOUD"
            desc.contains("mây") || desc.contains("Sương") -> if (isNight) "MOON_CLOUD" else "CLOUD"
            else -> if (isNight) "MOON" else "NONE"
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

            val resName = when (effectType) {
                "SUN" -> "art_sun"
                "SUN_CLOUD" -> "art_sun_cloud"
                "CLOUD" -> "art_cloud"
                "RAIN" -> "art_rain"
                "THUNDER" -> "art_thunder"
                "TET" -> "art_tet"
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
         * Vẽ cảnh Tết Trung Thu phong cách cắt giấy (Papercut Silhouette) sắc nét, mượt mà:
         * - Trăng rằm vàng ấm sáng mịn
         * - Cây đa cổ thụ nhiều tầng tán sắc nét (không blur thành cây nấm) + rễ buông đặc trưng
         * - Chú Cuội ngồi nghiêng tựa gốc đa ôm gối nhìn lên chị Hằng
         * - Chị Hằng dáng chữ S thướt tha liền mạch với dải lụa mềm bay lượn (không bị tách rời thành hình con mắt)
         */
        fun renderMidAutumnMoonBitmap(aspectRatio: Float = 2.15f): Bitmap {
            val h = 400
            val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)

            val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
            val scale = (0.92f + tallFactor * 0.18f).coerceIn(0.92f, 1.12f)

            val cx = w * (0.72f - tallFactor * 0.15f)
            val cy = h * (0.21f + tallFactor * 0.03f)
            val r = 54f * scale

            // 1. Đĩa trăng rằm vàng ấm sáng mịn
            val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx - r * 0.2f, cy - r * 0.2f, r * 1.15f,
                    intArrayOf(
                        Color.rgb(255, 251, 224),
                        Color.rgb(254, 240, 138),
                        Color.rgb(250, 204, 21)
                    ),
                    floatArrayOf(0f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, r, moonPaint)

            // 2. Cắt toàn bộ cảnh bên trong hình tròn Mặt Trăng
            canvas.save()
            val moonClip = Path().apply { addCircle(cx, cy, r - 0.5f, Path.Direction.CW) }
            canvas.clipPath(moonClip)

            val silPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(210, 120, 53, 15)
                style = Paint.Style.FILL
            }

            // Đồi cỏ tròn mượt mà dưới đáy Mặt Trăng
            val hillRect = RectF(cx - r * 1.15f, cy + r * 0.50f, cx + r * 1.15f, cy + r * 1.40f)
            canvas.drawOval(hillRect, silPaint)

            // Thân cây đa cổ thụ bên phải (gốc bạnh rộng, thân uốn cong chia 2 nhánh)
            val treeTrunk = Path().apply {
                moveTo(cx + r * 0.22f, cy + r * 0.60f)
                quadTo(cx + r * 0.29f, cy + r * 0.25f, cx + r * 0.12f, cy - r * 0.04f)
                lineTo(cx + r * 0.19f, cy - r * 0.06f)
                quadTo(cx + r * 0.31f, cy + r * 0.14f, cx + r * 0.34f, cy + r * 0.14f)
                quadTo(cx + r * 0.42f, cy + r * 0.02f, cx + r * 0.50f, cy - r * 0.04f)
                lineTo(cx + r * 0.54f, cy - r * 0.01f)
                quadTo(cx + r * 0.43f, cy + r * 0.24f, cx + r * 0.46f, cy + r * 0.60f)
                close()
            }
            canvas.drawPath(treeTrunk, silPaint)

            // Tán cây đa nhiều tầng sắc nét (không blur thành cây nấm)
            val canopyPath = Path().apply {
                addOval(RectF(cx - r * 0.14f, cy - r * 0.24f, cx + r * 0.24f, cy - r * 0.01f), Path.Direction.CW)
                addOval(RectF(cx + r * 0.02f, cy - r * 0.42f, cx + r * 0.46f, cy - r * 0.08f), Path.Direction.CW)
                addOval(RectF(cx + r * 0.26f, cy - r * 0.28f, cx + r * 0.68f, cy + r * 0.02f), Path.Direction.CW)
                addOval(RectF(cx - r * 0.04f, cy - r * 0.32f, cx + r * 0.28f, cy - r * 0.06f), Path.Direction.CW)
            }
            canvas.drawPath(canopyPath, silPaint)

            // Rễ phụ cây đa buông rủ mảnh mai đặc trưng
            val rootPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(185, 120, 53, 15)
                style = Paint.Style.STROKE
                strokeWidth = 1.4f * scale
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(cx + r * 0.02f, cy - r * 0.04f, cx + r * 0.01f, cy + r * 0.16f, rootPaint)
            canvas.drawLine(cx + r * 0.48f, cy - r * 0.01f, cx + r * 0.49f, cy + r * 0.20f, rootPaint)

            // Chú Cuội ngồi tựa gốc đa bên trái (đầu ngẩng nhẹ, khăn vấn, lưng tựa gốc cây, đầu gối co)
            val cuoiX = cx + r * 0.09f
            val cuoiY = cy + r * 0.38f
            // Đầu + búi khăn vấn
            canvas.drawCircle(cuoiX, cuoiY - r * 0.08f, r * 0.068f, silPaint)
            canvas.drawCircle(cuoiX + r * 0.05f, cuoiY - r * 0.12f, r * 0.032f, silPaint)
            // Thân liền mạch từ cổ xuống lưng và chân co gối
            val cuoiPath = Path().apply {
                moveTo(cuoiX - r * 0.03f, cuoiY - r * 0.02f)
                quadTo(cuoiX + r * 0.08f, cuoiY + r * 0.02f, cuoiX + r * 0.10f, cuoiY + r * 0.15f)
                lineTo(cuoiX - r * 0.14f, cuoiY + r * 0.15f)
                quadTo(cuoiX - r * 0.15f, cuoiY + r * 0.05f, cuoiX - r * 0.07f, cuoiY + r * 0.04f)
                lineTo(cuoiX - r * 0.03f, cuoiY - r * 0.02f)
                close()
            }
            canvas.drawPath(cuoiPath, silPaint)

            // Chị Hằng bay nghiêng thướt tha liền mạch ở góc trên trái (không rời rạc như con mắt)
            val hx = cx - r * 0.36f
            val hy = cy - r * 0.22f
            // Đầu + búi tóc tiên nữ
            canvas.drawCircle(hx + r * 0.04f, hy - r * 0.10f, r * 0.052f, silPaint)
            canvas.drawCircle(hx + r * 0.01f, hy - r * 0.15f, r * 0.028f, silPaint)
            // Thân áo dài liền cổ, uốn cong chữ S mềm mại từ vai xuống tà váy bay ra sau
            val hangBody = Path().apply {
                moveTo(hx + r * 0.02f, hy - r * 0.05f)
                quadTo(hx + r * 0.08f, hy + r * 0.02f, hx + r * 0.02f, hy + r * 0.10f)
                quadTo(hx - r * 0.06f, hy + r * 0.20f, hx - r * 0.22f, hy + r * 0.24f)
                quadTo(hx - r * 0.14f, hy + r * 0.14f, hx - r * 0.08f, hy + r * 0.06f)
                quadTo(hx - r * 0.04f, hy - r * 0.01f, hx + r * 0.02f, hy - r * 0.05f)
                close()
            }
            canvas.drawPath(hangBody, silPaint)

            // Dải lụa tiên nữ uốn lượn mềm mại nối từ tay chị Hằng bay vòng qua lưng
            val silkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(185, 120, 53, 15)
                style = Paint.Style.STROKE
                strokeWidth = 1.8f * scale
                strokeCap = Paint.Cap.ROUND
            }
            val silkPath = Path().apply {
                moveTo(hx + r * 0.09f, hy - r * 0.01f)
                cubicTo(
                    hx + r * 0.16f, hy - r * 0.14f,
                    hx - r * 0.08f, hy - r * 0.22f,
                    hx - r * 0.24f, hy - r * 0.06f
                )
            }
            canvas.drawPath(silkPath, silkPaint)

            canvas.restore()

            // 3. Đèn ông sao & đèn lồng đỏ treo gọn 2 bên phía trên
            drawMiniStarLantern(canvas, cx - r * 1.45f, cy + r * 0.35f, 14f * scale)
            drawMiniRoundLantern(canvas, cx + r * 1.42f, cy + r * 0.30f, 13f * scale)

            return out
        }

        private fun drawMiniStarLantern(canvas: Canvas, sx: Float, sy: Float, r: Float) {
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(253, 224, 71)
                strokeWidth = 2f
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
                strokeWidth = 1.5f
            }
            canvas.drawPath(path, fillPaint)
            canvas.drawPath(path, strokePaint)
            canvas.drawCircle(sx, sy, r * 0.22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 249, 195) })
        }

        private fun drawMiniRoundLantern(canvas: Canvas, lx: Float, ly: Float, r: Float) {
            val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(250, 204, 21)
                strokeWidth = 2.2f
            }
            canvas.drawLine(lx, ly - r * 1.6f, lx, ly - r, goldPaint)
            canvas.drawLine(lx, ly + r, lx, ly + r * 1.7f, goldPaint)

            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) }
            canvas.drawOval(RectF(lx - r * 0.9f, ly - r, lx + r * 0.9f, ly + r), bodyPaint)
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

            val moonDisc = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val mdCanvas = Canvas(moonDisc)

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

            val litMask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val maskCanvas = Canvas(litMask)
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
                maskFilter = BlurMaskFilter(1.8f, BlurMaskFilter.Blur.NORMAL)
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

            val xfer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            }
            mdCanvas.drawBitmap(litMask, 0f, 0f, xfer)
            canvas.drawBitmap(moonDisc, 0f, 0f, null)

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

        fun scheduleWeatherUpdate(context: Context) {
            val wm = WorkManager.getInstance(context)
            wm.enqueue(OneTimeWorkRequestBuilder<WeatherWorker>().build())
            val periodic = PeriodicWorkRequestBuilder<WeatherWorker>(1, TimeUnit.HOURS).build()
            wm.enqueueUniquePeriodicWork("WeatherSync", ExistingPeriodicWorkPolicy.KEEP, periodic)
        }

        fun schedulePeriodicRefresh(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, LiquidWidgetProvider::class.java).apply {
                action = "com.custom.liquidwidget.TICK_CLOCK"
            }
            val pi = PendingIntent.getBroadcast(context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val nextRefresh = System.currentTimeMillis() + 15 * 60 * 1000L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextRefresh, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextRefresh, pi)
                }
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextRefresh, pi)
            }
        }
    }
}
