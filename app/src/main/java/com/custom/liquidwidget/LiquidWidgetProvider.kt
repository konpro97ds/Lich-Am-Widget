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
            val density = context.resources.displayMetrics.density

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
            val musicPx = if (WidgetKit.musicVisible(context)) (28 * density).toInt() else 0
            views.setViewPadding(R.id.frame_scene_stage, stagePad[0], stagePad[1], stagePad[2], stagePad[3] + musicPx)
            views.setViewVisibility(R.id.pb_weather_mid_autu
