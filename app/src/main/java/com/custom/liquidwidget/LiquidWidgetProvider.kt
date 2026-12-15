package com.custom.liquidwidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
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
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class LiquidWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, LiquidWidgetProvider::class.java))

        when (intent.action) {
            "com.custom.liquidwidget.PLAY_EFFECT",
            Intent.ACTION_USER_PRESENT,
            Intent.ACTION_SCREEN_ON,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "com.custom.liquidwidget.TICK_CLOCK" -> {
                for (id in ids) updateAppWidget(context, manager, id)
                scheduleWeatherUpdate(context)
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
                "com.coloros.alarmclock", "com.oplus.alarmclock", "com.oneplus.deskclock",
                "com.google.android.deskclock", "com.android.deskclock", "com.sec.android.app.clockpackage"
            )
            for (pkg in clockPackages) {
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    return PendingIntent.getActivity(context, 11, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                }
            }
            val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            return PendingIntent.getActivity(context, 11, alarmIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun buildCalendarPendingIntent(context: Context): PendingIntent {
            val calPackages = listOf(
                "com.coloros.calendar", "com.oplus.calendar", "com.google.android.calendar",
                "com.samsung.android.calendar", "com.android.calendar"
            )
            for (pkg in calPackages) {
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    return PendingIntent.getActivity(context, 12, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                }
            }
            val catIntent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (catIntent.resolveActivity(context.packageManager) != null) {
                return PendingIntent.getActivity(context, 12, catIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
            ContentUris.appendId(builder, System.currentTimeMillis())
            val calIntent = Intent(Intent.ACTION_VIEW).setData(builder.build()).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            return PendingIntent.getActivity(context, 12, calIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun buildWeatherPendingIntent(context: Context): PendingIntent {
            val weatherPackages = listOf(
                "com.coloros.weather2", "com.coloros.weather", "com.oplus.weather",
                "com.heytap.weather", "com.google.android.apps.weather", "com.miui.weather2", "com.sec.android.daemonapp"
            )
            for (pkg in weatherPackages) {
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    return PendingIntent.getActivity(context, 13, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                }
            }
            val catIntent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_WEATHER).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (catIntent.resolveActivity(context.packageManager) != null) {
                return PendingIntent.getActivity(context, 13, catIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=thoi+tiet")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            return PendingIntent.getActivity(context, 13, webIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        fun composeGreeting(base: String, cal: Calendar, festival: String, accentColor: Int, showDate: Boolean = true): CharSequence {
            val dow = arrayOf("CN", "T2", "T3", "T4", "T5", "T6", "T7")[cal.get(Calendar.DAY_OF_WEEK) - 1]
            val date = String.format(Locale.US, "%s %02d/%02d", dow, cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1)
            val line1 = if (showDate) "$base · $date" else base
            if (festival.isBlank()) return line1
            val sb = android.text.SpannableStringBuilder(line1).append("\n")
            val start = sb.length
            sb.append(festival)
            sb.setSpan(android.text.style.ForegroundColorSpan(accentColor), start, sb.length, android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(android.text.style.RelativeSizeSpan(1.12f), start, sb.length, android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            return sb
        }

        fun buildSmartGreeting(hour: Int, activeEffect: String, weatherEff: String, curTemp: Int, maxTemp: Int): String {
            val isSleepTime = (hour >= 22 || hour < 5)
            if (isSleepTime) {
                return when {
                    activeEffect == "THUNDER" || weatherEff == "THUNDER" ->
                        "Chúc ngủ ngon 💤 · Mưa bão lớn, hạn chế ra ngoài ⚙"
                    activeEffect == "RAIN" || weatherEff == "RAIN" ->
                        "Chúc ngủ ngon 💤 · Ngoài trời đang mưa, nhớ đóng kín cửa ⚙"
                    else ->
                        "Chúc ngủ ngon 💤 · Nghỉ ngơi sớm nhé ⚙"
                }
            }
            val baseGreeting = when (hour) {
                in 5..10 -> "Chào buổi sáng"
                in 11..13 -> "Chào buổi trưa"
                in 14..17 -> "Chào buổi chiều"
                else -> "Chào buổi tối"
            }
            val isDaytimeSun = hour in 9..16
            val weatherAdvice = when {
                activeEffect == "THUNDER" || weatherEff == "THUNDER" ->
                    "Mưa bão lớn, hạn chế ra ngoài khi không cần thiết"
                activeEffect == "RAIN" || weatherEff == "RAIN" ->
                    "Trời đang mưa, nhớ mang theo ô khi ra ngoài nhé"
                isDaytimeSun && curTemp >= 34 ->
                    "Trời nắng gắt ${curTemp}°C, nhớ che chắn & uống đủ nước"
                !isDaytimeSun && curTemp >= 31 ->
                    "Thời tiết khá oi bức ${curTemp}°C"
                else -> ""
            }
            return if (weatherAdvice.isNotEmpty()) "$baseGreeting · $weatherAdvice ⚙" else "$baseGreeting ⚙"
        }

        fun gcalEventOn(prefs: android.content.SharedPreferences, cal: Calendar): String {
            val key = String.format(Locale.US, "gcal_vn_%04d%02d%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
            return prefs.getString(key, null)?.trim().orEmpty()
        }

        fun resolveGoogleCalendarEvent(prefs: android.content.SharedPreferences, cal: Calendar): String {
            val todayKey = String.format(Locale.US, "gcal_vn_%04d%02d%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
            val todayEvent = prefs.getString(todayKey, null)
            if (!todayEvent.isNullOrBlank()) return todayEvent

            val checkCal = cal.clone() as Calendar
            for (offset in 1..14) {
                checkCal.add(Calendar.DAY_OF_MONTH, 1)
                val key = String.format(Locale.US, "gcal_vn_%04d%02d%02d", checkCal.get(Calendar.YEAR), checkCal.get(Calendar.MONTH) + 1, checkCal.get(Calendar.DAY_OF_MONTH))
                val ev = prefs.getString(key, null)
                if (!ev.isNullOrBlank()) return "Còn $offset ngày: $ev"
            }
            return ""
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_liquid)
            val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)

            val opts = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320).coerceAtLeast(220)
            val minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 150).coerceAtLeast(110)
            val aspectRatio = (minW.toFloat() / minH.toFloat()).coerceIn(1.05f, 3.0f)

            val rawClockSize = prefs.getInt("clock_size", 46)
            val clockSize = if (rawClockSize == 36) 46f else rawClockSize.toFloat()
            val textScale = prefs.getInt("text_scale", 95) / 100f
            val bgAlpha = prefs.getInt("bg_alpha", 48)
            val bgColorHex = prefs.getString("bg_color", "#0F172A") ?: "#0F172A"
            val textColorHex = prefs.getString("text_color", "#FFFFFF") ?: "#FFFFFF"
            val accentColorHex = prefs.getString("accent_color", "#FFD54F") ?: "#FFD54F"
            val layoutMode = prefs.getInt("layout_mode", 0)
            val fontType = prefs.getString("font_type", "DEFAULT") ?: "DEFAULT"
            val enableEffects = prefs.getBoolean("enable_effects", true)
            val testEffectMode = prefs.getString("test_effect", "AUTO") ?: "AUTO"

            val typeface = WidgetArtRenderer.loadCustomTypeface(context, fontType)

            val cal = Calendar.getInstance()
            val dd = cal.get(Calendar.DAY_OF_MONTH)
            val mm = cal.get(Calendar.MONTH) + 1
            val yy = cal.get(Calendar.YEAR)
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val isNight = (hour >= 18 || hour < 6)
            val isSleepTime = (hour >= 22 || hour < 5)

            val lunarToday = LunarCalendar.getLunarInfo(dd, mm, yy)
            val holiday = LunarCalendar.getVietnameseHoliday(dd, mm, yy)
            val descStr = prefs.getString("last_desc", "Đang tải...") ?: "Đang tải..."

            val weatherEff = detectWeatherEffect(descStr, isNight)
            val isRealRain = (weatherEff == "RAIN" || weatherEff == "THUNDER")
            val isCloudyWeather = (weatherEff == "SUN_CLOUD" || weatherEff == "MOON_CLOUD" || weatherEff == "CLOUD" || isRealRain)

            val activeEffect = if (!enableEffects) "NONE"
            else if (testEffectMode != "AUTO") testEffectMode
            else if (holiday.themeType != "NONE") holiday.themeType
            else weatherEff

            val styleKey = prefs.getString("widget_style", "LIQUID") ?: "LIQUID"
            val themeMode = when (styleKey) {
                "LIGHT" -> "LIGHT"
                "DARK", "CLEAR" -> "DARK"
                else -> prefs.getString("widget_theme", "AUTO") ?: "AUTO"
            }
            val frostPct = if (styleKey == "CLEAR") 0 else prefs.getInt("frost", 55)
            val alphaPct = when (styleKey) { "CLEAR" -> 10; "LIGHT" -> maxOf(bgAlpha, 55); else -> bgAlpha }
            val style = WidgetTheme.resolve(context, themeMode, activeEffect, bgColorHex, alphaPct, textColorHex, accentColorHex)
            val mainColor = style.mainColor
            val accentColor = style.accentColor

            views.setImageViewBitmap(R.id.iv_glass_bg, WidgetArtRenderer.drawLiquidGlassBaseBitmap(style.bgHex, style.bgAlpha, aspectRatio, style.isLight, frostPct))
            views.setViewVisibility(R.id.pb_glass_shimmer, if (enableEffects) View.VISIBLE else View.GONE)

            val rawArtBmp = if (!enableEffects) null else WidgetArtRenderer.resolveArtBitmap(context, activeEffect, lunarToday.first, aspectRatio, weatherEff)
            val showRain = enableEffects && (activeEffect == "RAIN" || activeEffect == "THUNDER" || ((activeEffect == "TET" || activeEffect == "NATIONAL" || activeEffect == "NEW_YEAR" || activeEffect == "MID_AUTUMN") && isRealRain))
            val showThunder = enableEffects && (activeEffect == "THUNDER" || ((activeEffect == "TET" || activeEffect == "NATIONAL") && weatherEff == "THUNDER"))
            val animate = PowerPolicy.animationsAllowed(context, prefs)
            val scene = SceneEffects.resolve(context, enableEffects, animate, activeEffect, dd, mm, yy)
            val showMidAutumn = enableEffects && (activeEffect == "MID_AUTUMN")
            val showXmas = enableEffects && (activeEffect == "XMAS")
            val showMoonStars = enableEffects && (activeEffect == "MOON" || activeEffect == "MOON_CLOUD")

            if (rawArtBmp != null) {
                views.setImageViewBitmap(R.id.iv_weather_art, rawArtBmp)
                views.setInt(R.id.iv_weather_art, "setImageAlpha", if (activeEffect == "CLOUD" || activeEffect == "SUN_CLOUD" || activeEffect == "MOON_CLOUD") 185 else 245)
                views.setViewVisibility(R.id.iv_weather_art, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.iv_weather_art, View.GONE)
            }

            val decorBmp = if (!enableEffects) null else WidgetArtRenderer.resolveForegroundDecorBitmap(context, activeEffect, aspectRatio)
            if (decorBmp != null) {
                views.setImageViewBitmap(R.id.iv_weather_decor, decorBmp)
                views.setViewVisibility(R.id.iv_weather_decor, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.iv_weather_decor, View.GONE)
            }

            val windDir = prefs.getFloat("last_wind_dir", 225f)
            val isWestWind = (windDir > 180f && windDir < 360f)
            val isTetScene = (activeEffect == "TET")

            val isLightCloudy = enableEffects && !isTetScene && (activeEffect == "SUN_CLOUD" || activeEffect == "MOON_CLOUD")
            val isStormCloudy = enableEffects && !isTetScene && (
                activeEffect == "CLOUD" || activeEffect == "RAIN" || activeEffect == "THUNDER" ||
                ((activeEffect == "NATIONAL" || activeEffect == "MID_AUTUMN") && isRealRain)
            )
            val isTetCloudy = enableEffects && isTetScene && isCloudyWeather

            views.setViewVisibility(R.id.pb_clouds_light_ltr, if (isLightCloudy && isWestWind) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_clouds_light_rtl, if (isLightCloudy && !isWestWind) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_clouds_storm_ltr, if (isStormCloudy && isWestWind) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_clouds_storm_rtl, if (isStormCloudy && !isWestWind) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_clouds_tet_ltr, if (isTetCloudy && isWestWind) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_clouds_tet_rtl, if (isTetCloudy && !isWestWind) View.VISIBLE else View.GONE)
            val showSun = enableEffects && !isTetScene && (activeEffect == "SUN" || activeEffect == "SUN_CLOUD" || activeEffect == "CLEAR")
            views.setViewVisibility(R.id.pb_weather_sun, if (showSun) View.VISIBLE else View.GONE)
            if (showSun) {
                val sp = SunRenderer.overlayPaddingPx(context, minW, minH, aspectRatio)
                views.setViewPadding(R.id.frame_sun, sp[0], sp[1], sp[2], sp[3])
            }

            fun vis(on: Boolean) = if (on) View.VISIBLE else View.GONE
            views.setViewVisibility(R.id.pb_weather_firework, vis(scene.fireworks))
            views.setViewVisibility(R.id.pb_weather_rain, if (showRain) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_week_rain_splash, if (showRain) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_weather_thunder, if (showThunder) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_weather_tet, vis(scene.tetDecor))
            views.setViewVisibility(R.id.pb_tet_lights, vis(scene.lights))
            views.setViewVisibility(R.id.pb_tet_hangings, vis(scene.hangings))
            if (scene.sceneBitmap != null) {
                views.setImageViewBitmap(R.id.iv_scene_stage, scene.sceneBitmap)
                views.setViewVisibility(R.id.iv_scene_stage, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.iv_scene_stage, View.GONE)
            }
            views.setViewVisibility(R.id.pb_scene_petals, vis(scene.petals))
            views.setViewVisibility(R.id.pb_scene_fire, vis(scene.fire))
            views.setViewVisibility(R.id.pb_scene_clean, vis(scene.clean))
            views.setViewVisibility(R.id.pb_scene_sad, vis(scene.sad))
            views.setViewVisibility(R.id.pb_scene_flag, vis(scene.flag))
            views.setViewVisibility(R.id.pb_scene_sparkle, vis(scene.sparkle))
            for (cid in intArrayOf(R.id.pb_tet_corner_tl, R.id.pb_tet_corner_tr, R.id.pb_tet_corner_bl, R.id.pb_tet_corner_br)) {
                views.setViewVisibility(cid, vis(scene.corners))
            }
            val stagePad = SceneEffects.stagePaddingPx(
                context, minW, minH, clockSize, layoutMode,
                prefs.getBoolean("scene_avoid", true), prefs.getInt("scene_size", 100), prefs.getInt("scene_shift", 0)
            )
            val musicPx = if (WidgetKit.musicVisible(context)) (28 * context.resources.displayMetrics.density).toInt() else 0
            views.setViewPadding(R.id.frame_scene_stage, stagePad[0], stagePad[1], stagePad[2], stagePad[3] + musicPx)
            views.setViewVisibility(R.id.pb_weather_mid_autumn, if (showMidAutumn) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_weather_xmas, if (showXmas) View.VISIBLE else View.GONE)

            if (showMoonStars) {
                views.setViewVisibility(R.id.pb_weather_moon, View.GONE)
                views.setViewVisibility(R.id.pb_weather_moon, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.pb_weather_moon, View.GONE)
            }

            val umbrellaIds = intArrayOf(R.id.pb_clock_rain_umbrella, R.id.pb_clock_rain_umbrella_c, R.id.pb_clock_rain_umbrella_r)
            val zzzIds = intArrayOf(R.id.pb_clock_sleep_zzz, R.id.pb_clock_sleep_zzz_c, R.id.pb_clock_sleep_zzz_r)
            for (uId in umbrellaIds) views.setViewVisibility(uId, if (showRain) View.VISIBLE else View.GONE)
            for (zId in zzzIds) views.setViewVisibility(zId, if (enableEffects && isSleepTime) View.VISIBLE else View.GONE)

            val hourIds = intArrayOf(R.id.tc_hour, R.id.tc_hour_c, R.id.tc_hour_r)
            val minIds = intArrayOf(R.id.tc_minute, R.id.tc_minute_c, R.id.tc_minute_r)
            val hourPattern = when (prefs.getString("clock_format", "24")) { "12" -> "hh"; "12N" -> "h"; else -> "HH" }
            val clockColor = WidgetTheme.clockColor(prefs.getString("clock_color", "AUTO") ?: "AUTO", style)
            for (hId in hourIds) {
                views.setTextColor(hId, clockColor)
                views.setTextViewTextSize(hId, TypedValue.COMPLEX_UNIT_SP, clockSize)
                views.setCharSequence(hId, "setFormat24Hour", hourPattern)
                views.setCharSequence(hId, "setFormat12Hour", hourPattern)
            }
            for (mId in minIds) {
                views.setTextColor(mId, clockColor)
                views.setTextViewTextSize(mId, TypedValue.COMPLEX_UNIT_SP, clockSize)
                views.setCharSequence(mId, "setFormat24Hour", "mm")
                views.setCharSequence(mId, "setFormat12Hour", "mm")
            }
            val clockGlass = prefs.getString("clock_bg", "NONE") == "GLASS"
            for (zId in intArrayOf(R.id.zone_clock_left, R.id.zone_clock_center, R.id.zone_clock_right)) {
                views.setInt(zId, "setBackgroundResource", if (clockGlass) R.drawable.bg_glass_pill else 0)
            }
            val colonVis = if (prefs.getString("clock_colon", "BLINK") == "HIDDEN") View.GONE else View.VISIBLE
            for (cId in intArrayOf(R.id.pb_colon, R.id.pb_colon_c, R.id.pb_colon_r)) {
                views.setViewVisibility(cId, colonVis)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setViewLayoutWidth(cId, clockSize * 0.34f, TypedValue.COMPLEX_UNIT_SP)
                }
                if (clockColor != Color.WHITE) {
                    views.setColorStateList(cId, "setIndeterminateTintList", ColorStateList.valueOf(clockColor))
                }
            }

            views.setViewVisibility(R.id.layout_header_left, if (layoutMode == 0) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.layout_header_center, if (layoutMode == 1) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.layout_header_right, if (layoutMode == 2) View.VISIBLE else View.GONE)

            val curTempVal = prefs.getInt("last_temp_val", 28)
            val maxTempVal = prefs.getInt("last_max_val", 32)
            val quote = LunarCalendar.pickQuote(prefs.getString("quote_mode", "EVENT") ?: "EVENT", holiday, dd, mm, yy)
            val festival = if (holiday.name.isNotEmpty()) holiday.name else gcalEventOn(prefs, cal)
            val greeting = composeGreeting(buildSmartGreeting(hour, activeEffect, weatherEff, curTempVal, maxTempVal), cal, festival, accentColor, false)

            val dayOfWeek = arrayOf("", "Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")[cal.get(Calendar.DAY_OF_WEEK)]
            val cdMode = prefs.getString("countdown_mode", "SOLAR") ?: "SOLAR"
            val nextEv = if (cdMode != "OFF") LunarCalendar.getNextEvent(dd, mm, yy) { c -> gcalEventOn(prefs, c) } else null
            val countdownStr = nextEv?.let { LunarCalendar.countdownText(it.first, it.second) } ?: ""
            val lunarScale = prefs.getInt("lunar_scale", 100) / 100f
            val solarBase = "$dayOfWeek,$dd tháng $mm,$yy"
            val solarStr = if (cdMode == "SOLAR" && countdownStr.isNotEmpty()) "$solarBase · $countdownStr" else solarBase
            val solarBitmapStr = if (cdMode == "SOLAR" && countdownStr.isNotEmpty()) "$solarBase\n$countdownStr" else solarBase
            val baseLunarStr = lunarToday.third

            val gcalEvent = gcalEventOn(prefs, cal)
            val folkEvent = LunarCalendar.getFolkBuddhistObservance(dd, mm, yy)
            val lunarCountdown = if (cdMode == "LUNAR") countdownStr else ""
            val displayLunarOrHoliday = LunarCalendar.formatLunarDisplay(
                baseLunarStr = baseLunarStr,
                holidayName = holiday.name,
                gcalEvent = gcalEvent,
                folkBuddhistEvent = folkEvent,
                countdownStr = lunarCountdown
            )
            val compactLunarOrHoliday = displayLunarOrHoliday.replace("\n", " · ")
            val tempStr = prefs.getString("last_temp", "--°") ?: "--°"
            val cityStr = prefs.getString("last_city", "🏙️ TP. Hồ Chí Minh") ?: "🏙️ TP. Hồ Chí Minh"
            val rangeStr = prefs.getString("last_range", "↑--° ↓--°") ?: "↑--° ↓--°"

            views.setTextViewText(R.id.tv_greeting, greeting)
            views.setTextViewTextSize(R.id.tv_greeting, TypedValue.COMPLEX_UNIT_SP, 12.5f * textScale)
            views.setTextColor(R.id.tv_greeting, mainColor)
            views.setTextColor(R.id.tv_refresh, mainColor)
            WidgetKit.bindMusic(context, views, appWidgetId, false, mainColor, (mainColor and 0x00FFFFFF) or (0xCC shl 24))
            views.setOnClickPendingIntent(
                R.id.tv_refresh,
                PendingIntent.getBroadcast(context, 8001, Intent(context, RefreshReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            if (quote.isNotEmpty()) {
                views.setTextViewText(R.id.tv_quote, "“$quote”")
                views.setTextViewTextSize(R.id.tv_quote, TypedValue.COMPLEX_UNIT_SP, 10.5f * textScale)
                views.setTextColor(R.id.tv_quote, (mainColor and 0x00FFFFFF) or (0xE0 shl 24))
                views.setViewVisibility(R.id.tv_quote, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.tv_quote, View.GONE)
            }

            views.setImageViewBitmap(R.id.iv_solar_custom, WidgetArtRenderer.drawTextBitmap(context, solarBitmapStr, 12.5f * textScale, mainColor, typeface))
            views.setImageViewBitmap(R.id.iv_lunar_custom, WidgetArtRenderer.drawTextBitmap(context, displayLunarOrHoliday, 12f * textScale * lunarScale, accentColor, typeface))

            // Dải hoa súng trôi trên nước khi tới Mùng 1 hoặc Rằm (15 Âm lịch)
            val showLunarWaterLily = enableEffects && animate && (lunarToday.first == 1 || lunarToday.first == 15)
            if (showLunarWaterLily) {
                val lilyW = (minW * 0.52f * context.resources.displayMetrics.density).toInt().coerceAtLeast(220)
                val lilyH = (30f * context.resources.displayMetrics.density).toInt().coerceAtLeast(56)
                views.setImageViewBitmap(
                    R.id.iv_lunar_water_lily,
                    WidgetArtRenderer.drawLunarWaterLilyBitmap(
                        widthPx = lilyW,
                        heightPx = lilyH,
                        lunarDay = lunarToday.first,
                        isNight = isNight,
                        isLightTheme = style.isLight
                    )
                )
                views.setViewVisibility(R.id.iv_lunar_water_lily, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.iv_lunar_water_lily, View.GONE)
            }

            views.setImageViewBitmap(R.id.iv_temp_custom, WidgetArtRenderer.drawTextBitmap(context, tempStr, 31f * textScale, mainColor, typeface))
            views.setTextViewText(R.id.tv_weather_desc, descStr)
            views.setTextViewText(R.id.tv_city, cityStr)
            views.setTextViewText(R.id.tv_temp_range, rangeStr)
            views.setTextViewTextSize(R.id.tv_weather_desc, TypedValue.COMPLEX_UNIT_SP, 12f * textScale)
            views.setTextViewTextSize(R.id.tv_city, TypedValue.COMPLEX_UNIT_SP, 11f * textScale)
            views.setTextViewTextSize(R.id.tv_temp_range, TypedValue.COMPLEX_UNIT_SP, 11f * textScale)
            views.setTextColor(R.id.tv_weather_desc, mainColor)
            views.setTextColor(R.id.tv_city, mainColor)
            views.setTextColor(R.id.tv_temp_range, mainColor)

            views.setTextViewText(R.id.tv_sub_center, "$solarStr · $compactLunarOrHoliday · $tempStr$descStr")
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
                val gcalDayKey = String.format(Locale.US, "gcal_vn_%04d%02d%02d", y, m, d)
                val isMajorHoliday = dayHoliday.themeType == "TET" || dayHoliday.themeType == "NATIONAL" || dayHoliday.themeType == "NEW_YEAR" || !prefs.getString(gcalDayKey, null).isNullOrBlank()

                val baseText = "${labels[i]}\n$d\n${lunar.first}/${lunar.second}"
                if (isGoldDotDay) {
                    val fullText = "$baseText●"
                    val spannable = SpannableString(fullText)
                    val dotStart = fullText.length - 1
                    spannable.setSpan(ForegroundColorSpan(if (style.isLight) Color.parseColor("#B45309") else Color.parseColor("#FDE047")), dotStart, fullText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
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
                    views.setTextColor(dayIds[i], if (isRedDay) style.redDayColor else mainColor)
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

            val playEffectIntent = Intent(context, LiquidWidgetProvider::class.java).apply { action = "com.custom.liquidwidget.PLAY_EFFECT" }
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

            if (!animate) for (aid in SceneEffects.ANIMATED_IDS) views.setViewVisibility(aid, View.GONE)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun detectWeatherEffect(desc: String, isNight: Boolean = false): String = when {
            desc.contains("Giông") || desc.contains("bão") -> "THUNDER"
            desc.contains("mưa") || desc.contains("Mưa") -> "RAIN"
            desc.contains("quang") -> if (isNight) "MOON" else "CLEAR"
            desc.contains("nắng") -> if (isNight) "MOON" else "SUN"
            desc.contains("Ít mây") || desc.contains("Có mây") -> if (isNight) "MOON_CLOUD" else "SUN_CLOUD"
            desc.contains("mây") || desc.contains("Sương") -> if (isNight) "MOON_CLOUD" else "CLOUD"
            else -> if (isNight) "MOON" else "NONE"
        }

        fun loadCustomTypeface(context: Context, fontType: String): Typeface =
            WidgetArtRenderer.loadCustomTypeface(context, fontType)

        fun drawTextBitmap(context: Context, text: String, spSize: Float, color: Int, tf: Typeface): Bitmap =
            WidgetArtRenderer.drawTextBitmap(context, text, spSize, color, tf)

        fun resolveArtBitmap(context: Context, effectType: String, lunarDay: Int, aspectRatio: Float = 2.15f, weatherEffect: String = "NONE"): Bitmap? =
            WidgetArtRenderer.resolveArtBitmap(context, effectType, lunarDay, aspectRatio, weatherEffect)

        fun resolveForegroundDecorBitmap(context: Context, effectType: String, aspectRatio: Float = 2.15f): Bitmap? =
            WidgetArtRenderer.resolveForegroundDecorBitmap(context, effectType, aspectRatio)

        fun drawLiquidGlassBaseBitmap(hexColor: String, alphaPercent: Int, aspectRatio: Float = 2.15f, light: Boolean = false, frostPercent: Int = 55): Bitmap =
            WidgetArtRenderer.drawLiquidGlassBaseBitmap(hexColor, alphaPercent, aspectRatio, light, frostPercent)

        fun scheduleWeatherUpdate(context: Context) {
            val wm = WorkManager.getInstance(context)
            wm.enqueue(OneTimeWorkRequestBuilder<WeatherWorker>().build())
            val periodic = PeriodicWorkRequestBuilder<WeatherWorker>(1, TimeUnit.HOURS).build()
            wm.enqueueUniquePeriodicWork("WeatherSync", ExistingPeriodicWorkPolicy.KEEP, periodic)
        }

        fun schedulePeriodicRefresh(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, LiquidWidgetProvider::class.java).apply { action = "com.custom.liquidwidget.TICK_CLOCK" }
            val pi = PendingIntent.getBroadcast(context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val nextRefresh = System.currentTimeMillis() + 15 * 60 * 1000L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextRefresh, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextRefresh, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextRefresh, pi)
            }
        }
    }
}
