package com.custom.liquidwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar
import java.util.Locale

/**
 * Dựng RemoteViews cho các kiểu widget mới. Một đường code duy nhất: dùng cho cả widget thật
 * lẫn bản xem trước trong ứng dụng (RemoteViews.apply), nên hai bên luôn giống nhau.
 * Các view không có trong layout của kiểu đó sẽ tự bị bỏ qua.
 */
object WidgetKit {

    private val DOW = arrayOf("Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")
    private val DOW_S = arrayOf("CN", "T2", "T3", "T4", "T5", "T6", "T7")

    data class Opts(
        val widgetStyle: String = "LIQUID",      // LIQUID | LIGHT | DARK | CLEAR
        val themeMode: String = "AUTO",
        val bgAlpha: Int = 48,
        val frost: Int = 55,
        val bgColorHex: String = "#0F172A",
        val textColorHex: String = "#FFFFFF",
        val accentColorHex: String = "#FFD54F",
        val clockFormat: String = "24",
        val clockColor: String = "AUTO",
        val clockDate: Boolean = true,
        val lunarScale: Int = 100,
        val countdownMode: String = "SOLAR",     // OFF | SOLAR | LUNAR
        val quoteMode: String = "EVENT",
        val enableEffects: Boolean = true,
        val testEffect: String = "AUTO"
    )

    fun optsFromPrefs(p: SharedPreferences) = Opts(
        widgetStyle = p.getString("widget_style", "LIQUID") ?: "LIQUID",
        themeMode = p.getString("widget_theme", "AUTO") ?: "AUTO",
        bgAlpha = p.getInt("bg_alpha", 48),
        frost = p.getInt("frost", 55),
        bgColorHex = p.getString("bg_color", "#0F172A") ?: "#0F172A",
        textColorHex = p.getString("text_color", "#FFFFFF") ?: "#FFFFFF",
        accentColorHex = p.getString("accent_color", "#FFD54F") ?: "#FFD54F",
        clockFormat = p.getString("clock_format", "24") ?: "24",
        clockColor = p.getString("clock_color", "AUTO") ?: "AUTO",
        clockDate = p.getBoolean("clock_date", true),
        lunarScale = p.getInt("lunar_scale", 100),
        countdownMode = p.getString("countdown_mode", "SOLAR") ?: "SOLAR",
        quoteMode = p.getString("quote_mode", "EVENT") ?: "EVENT",
        enableEffects = p.getBoolean("enable_effects", true),
        testEffect = p.getString("test_effect", "AUTO") ?: "AUTO"
    )

    private fun updateSwipe(context: Context, mgr: AppWidgetManager, id: Int) {
        val rv = RemoteViews(context.packageName, R.layout.widget_swipe)
        val svc = Intent(context, SwipeService::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        svc.data = android.net.Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME))
        rv.setRemoteAdapter(R.id.stack, svc)
        rv.setEmptyView(R.id.stack, R.id.empty)
        rv.setPendingIntentTemplate(R.id.stack, ActionReceiver.template(context))
        mgr.updateAppWidget(id, rv)
        mgr.notifyAppWidgetViewDataChanged(id, R.id.stack)
    }

    private fun act(context: Context, rv: RemoteViews, viewId: Int, action: String, widgetId: Int, collection: Boolean) {
        if (collection) {
            rv.setOnClickFillInIntent(viewId, Intent().putExtra("act", action).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        } else {
            rv.setOnClickPendingIntent(viewId, ActionReceiver.pending(context, action, widgetId))
        }
    }

    /** Có đang hiện dòng nhạc hay không (để chừa chỗ cho cảnh). */
    fun musicVisible(context: Context): Boolean {
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean("show_music", true) && MusicState.hasAccess(context) && !prefs.getString("music_title", "").isNullOrBlank()
    }

    /** Dòng bài hát đang phát + nút ⏮ ▶/⏸ ⏭ (nếu layout có `row_music`). */
    fun bindMusic(context: Context, rv: RemoteViews, widgetId: Int, collection: Boolean, main: Int, soft: Int) {
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val title = prefs.getString("music_title", "") ?: ""
        val artist = prefs.getString("music_artist", "") ?: ""
        val show = prefs.getBoolean("show_music", true) && MusicState.hasAccess(context) && title.isNotBlank()
        if (!show) {
            rv.setViewVisibility(R.id.row_music, View.GONE)
            return
        }
        rv.setViewVisibility(R.id.row_music, View.VISIBLE)
        rv.setTextViewText(R.id.tv_music, "♪ " + title + if (artist.isNotBlank()) " – $artist" else "")
        rv.setTextColor(R.id.tv_music, soft)
        val playing = prefs.getBoolean("music_playing", false)
        rv.setTextViewText(R.id.btn_music_play, if (playing) "⏸" else "▶")
        for (id in intArrayOf(R.id.btn_music_prev, R.id.btn_music_play, R.id.btn_music_next)) rv.setTextColor(id, main)
        act(context, rv, R.id.btn_music_prev, "music_prev", widgetId, collection)
        act(context, rv, R.id.btn_music_play, "music_toggle", widgetId, collection)
        act(context, rv, R.id.btn_music_next, "music_next", widgetId, collection)
        if (!collection) {
            rv.setOnClickPendingIntent(
                R.id.tv_music,
                PendingIntent.getActivity(context, 9300, Intent(context, MusicOpenActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
        }
    }

    /** Trang "Nhạc" của widget vuốt: tên bài, nghệ sĩ, ứng dụng và nút điều khiển lớn. */
    fun buildMusic(context: Context, widthDp: Int, heightDp: Int, o: Opts, appWidgetId: Int, collection: Boolean): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_music)
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val (mode, alpha, frost) = when (o.widgetStyle) {
            "LIGHT" -> Triple("LIGHT", maxOf(o.bgAlpha, 55), o.frost)
            "DARK" -> Triple("DARK", o.bgAlpha, o.frost)
            "CLEAR" -> Triple("DARK", 10, 0)
            else -> Triple(o.themeMode, o.bgAlpha, o.frost)
        }
        val style = WidgetTheme.resolve(context, mode, "NONE", o.bgColorHex, alpha, o.textColorHex, o.accentColorHex)
        val aspect = (widthDp.toFloat() / heightDp.toFloat()).coerceIn(0.8f, 5f)
        rv.setImageViewBitmap(R.id.iv_glass_bg, WidgetArtRenderer.drawLiquidGlassBaseBitmap(style.bgHex, style.bgAlpha, aspect, style.isLight, frost))
        rv.setViewVisibility(R.id.iv_art, View.GONE)
        val main = style.mainColor
        val soft = (main and 0x00FFFFFF) or (0xCC shl 24)
        val title = prefs.getString("music_title", "") ?: ""
        val artist = prefs.getString("music_artist", "") ?: ""
        val app = prefs.getString("music_app", "") ?: ""
        val playing = prefs.getBoolean("music_playing", false)
        rv.setTextViewText(R.id.tv_music_title, if (title.isNotBlank()) title else "Chưa có nhạc đang phát")
        rv.setTextColor(R.id.tv_music_title, main)
        rv.setTextViewText(R.id.tv_music_artist, artist)
        rv.setTextColor(R.id.tv_music_artist, style.accentColor)
        rv.setTextViewText(R.id.tv_music_app, if (app.isNotBlank()) "Đang phát trên $app" else "Nhạc đang phát")
        rv.setTextColor(R.id.tv_music_app, soft)
        rv.setTextViewText(R.id.btn_music_play, if (playing) "⏸" else "▶")
        for (id in intArrayOf(R.id.btn_music_prev, R.id.btn_music_play, R.id.btn_music_next)) rv.setTextColor(id, main)
        act(context, rv, R.id.btn_music_prev, "music_prev", appWidgetId, collection)
        act(context, rv, R.id.btn_music_play, "music_toggle", appWidgetId, collection)
        act(context, rv, R.id.btn_music_next, "music_next", appWidgetId, collection)
        return rv
    }

    fun update(context: Context, mgr: AppWidgetManager, id: Int, type: WType) {
        if (type == WType.SWIPE) { updateSwipe(context, mgr, id); return }
        val o = mgr.getAppWidgetOptions(id)
        val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, if (type.cols == 2) 110 else 250)
        val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 50 + 65 * (type.rows - 1))
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        mgr.updateAppWidget(id, build(context, type, w, h, optsFromPrefs(prefs), id, prefs.getInt("month_offset_$id", 0)))
    }

    private fun emojiFor(desc: String): String {
        val d = desc.lowercase(Locale("vi"))
        return when {
            d.contains("giông") || d.contains("sấm") -> "⛈️"
            d.contains("mưa") -> "🌧️"
            d.contains("tuyết") -> "❄️"
            d.contains("sương") -> "🌫️"
            d.contains("nắng") || d.contains("quang") -> "☀️"
            d.contains("mây") -> "⛅"
            else -> "🌤️"
        }
    }

    fun build(context: Context, type: WType, widthDp: Int, heightDp: Int, o: Opts, appWidgetId: Int = -1, monthOffset: Int = 0, collection: Boolean = false): RemoteViews {
        val rv = RemoteViews(context.packageName, type.layoutRes)
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)

        val cal = Calendar.getInstance()
        val dd = cal.get(Calendar.DAY_OF_MONTH)
        val mm = cal.get(Calendar.MONTH) + 1
        val yy = cal.get(Calendar.YEAR)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val dowIdx = cal.get(Calendar.DAY_OF_WEEK) - 1
        val isNight = hour >= 18 || hour < 6

        val lunar = LunarCalendar.getLunarInfo(dd, mm, yy)
        val holiday = LunarCalendar.getVietnameseHoliday(dd, mm, yy)
        val desc = prefs.getString("last_desc", "Đang tải...") ?: "Đang tải..."
        val weatherEff = LiquidWidgetProvider.detectWeatherEffect(desc, isNight)
        val active = when {
            !o.enableEffects -> "NONE"
            o.testEffect != "AUTO" -> o.testEffect
            holiday.themeType != "NONE" -> holiday.themeType
            else -> weatherEff
        }

        // ---- kiểu kính: Kính lỏng / Sáng / Tối / Trong suốt ----
        val (mode, alpha, frost) = when (o.widgetStyle) {
            "LIGHT" -> Triple("LIGHT", maxOf(o.bgAlpha, 55), o.frost)
            "DARK" -> Triple("DARK", o.bgAlpha, o.frost)
            "CLEAR" -> Triple("DARK", 10, 0)
            else -> Triple(o.themeMode, o.bgAlpha, o.frost)
        }
        val light = mode == "LIGHT"
        val style = if (type.isIphone)
            WidgetTheme.resolve(context, if (light) "LIGHT" else "DARK", "NONE", if (light) "#FFFFFF" else "#16161A", if (light) 94 else 94, o.textColorHex, o.accentColorHex)
        else WidgetTheme.resolve(context, mode, active, o.bgColorHex, alpha, o.textColorHex, o.accentColorHex)
        val main = style.mainColor
        val accent = style.accentColor
        val soft = (main and 0x00FFFFFF) or (0xCC shl 24)
        val clockColor = WidgetTheme.clockColor(o.clockColor, style)

        val aspect = (widthDp.toFloat() / heightDp.toFloat()).coerceIn(0.8f, 5f)
        rv.setImageViewBitmap(R.id.iv_glass_bg, WidgetArtRenderer.drawLiquidGlassBaseBitmap(style.bgHex, style.bgAlpha, aspect, style.isLight, if (type.isIphone) 8 else frost))
        if (o.enableEffects && active != "NONE" && o.widgetStyle != "CLEAR" && !type.isIphone) {
            val art = LiquidWidgetProvider.resolveArtBitmap(context, active, lunar.first, aspect, weatherEff)
            if (art != null) {
                rv.setImageViewBitmap(R.id.iv_art, art)
                rv.setViewVisibility(R.id.iv_art, View.VISIBLE)
            } else rv.setViewVisibility(R.id.iv_art, View.GONE)
        } else rv.setViewVisibility(R.id.iv_art, View.GONE)

        fun txt(id: Int, text: CharSequence, color: Int = main, sp: Float? = null) {
            rv.setTextViewText(id, text)
            rv.setTextColor(id, color)
            if (sp != null) rv.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, sp)
        }

        // ---- đồng hồ ----
        val hp = when (o.clockFormat) { "12" -> "hh"; "12N" -> "h"; else -> "HH" }
        fun fmt(id: Int, pattern: String, color: Int?) {
            rv.setCharSequence(id, "setFormat24Hour", pattern)
            rv.setCharSequence(id, "setFormat12Hour", pattern)
            if (color != null) rv.setTextColor(id, color)
        }
        fmt(R.id.tc_h, hp, null)
        fmt(R.id.tc_m, "mm", null)
        fmt(R.id.tc_clock, "$hp:mm", clockColor)
        fmt(R.id.tc_sec, "$hp:mm:ss", clockColor)

        // ---- ngày tháng ----
        val dateShort = String.format(Locale.US, "%s %02d/%02d", DOW_S[dowIdx], dd, mm)
        if (o.clockDate) txt(R.id.tv_clock_date, dateShort, main)
        else rv.setViewVisibility(R.id.tv_clock_date, View.GONE)

        val nextEv = if (o.countdownMode != "OFF")
            LunarCalendar.getNextEvent(dd, mm, yy) { c -> LiquidWidgetProvider.gcalEventOn(prefs, c) } else null
        val countdown = nextEv?.let { LunarCalendar.countdownText(it.first, it.second) } ?: ""
        val solarBase = String.format(Locale.US, "%s, %02d/%02d/%d", DOW[dowIdx], dd, mm, yy)
        val twoLineSolar = type == WType.FLIP || type == WType.FLIPFC || type == WType.DUAL || type == WType.STATS
        val solar = if (o.countdownMode == "SOLAR" && countdown.isNotEmpty()) {
            if (twoLineSolar) "$solarBase\n$countdown" else "$solarBase · $countdown"
        } else solarBase
        txt(R.id.tv_solar, solar, main)
        val lunarBase = lunar.third
        val lunarLine = when {
            holiday.name.isNotEmpty() -> "${holiday.name} · $lunarBase"
            o.countdownMode == "LUNAR" && countdown.isNotEmpty() -> "$lunarBase · $countdown"
            else -> lunarBase
        }
        txt(R.id.tv_lunar, lunarLine, accent, 10.5f * o.lunarScale / 100f)

        // ---- lời chào + ca dao ----
        val curTemp = prefs.getInt("last_temp_val", 28)
        val maxTemp = prefs.getInt("last_max_val", 32)
        val festival = if (holiday.name.isNotEmpty()) holiday.name else LiquidWidgetProvider.gcalEventOn(prefs, cal)
        rv.setTextViewText(
            R.id.tv_greeting,
            LiquidWidgetProvider.composeGreeting(
                LiquidWidgetProvider.buildSmartGreeting(hour, active, weatherEff, curTemp, maxTemp), cal, festival, accent, false
            )
        )
        rv.setTextColor(R.id.tv_greeting, main)
        val quote = LunarCalendar.pickQuote(o.quoteMode, holiday, dd, mm, yy)
        if (quote.isNotEmpty()) {
            txt(R.id.tv_quote, "“$quote”", soft)
            rv.setViewVisibility(R.id.tv_quote, View.VISIBLE)
        } else rv.setViewVisibility(R.id.tv_quote, View.GONE)

        // ---- thời tiết ----
        val temp = prefs.getString("last_temp", "--°") ?: "--°"
        txt(R.id.tv_temp, if (type == WType.DUAL) "${temp}C" else temp, main)
        txt(R.id.tv_desc, desc, soft)
        txt(R.id.tv_range, prefs.getString("last_range", "") ?: "", soft)
        txt(R.id.tv_city, (prefs.getString("last_city", "") ?: "").replace("🏙️ ", ""), soft)
        txt(R.id.tv_emoji, emojiFor(desc), main)
        val aqi = prefs.getInt("last_aqi", -1)
        val uv = prefs.getFloat("last_uv", -1f)
        val rain = prefs.getInt("last_rain", -1)
        val windKmh = prefs.getFloat("last_wind_speed", -1f)
        val humidity = prefs.getInt("last_humidity", -1)
        txt(R.id.tv_aqi, if (aqi >= 0) "AQI $aqi" else "AQI --", soft)
        txt(R.id.tv_uv, if (uv >= 0f) String.format(Locale("vi"), "UV %.1f", uv) else "UV --", soft)
        txt(R.id.tv_wind, if (windKmh >= 0f) "Gió ${Math.round(windKmh)} km/h" else "Gió --", soft)
        txt(R.id.tv_rain, if (rain >= 0) "Mưa $rain%" else "Mưa --", soft)

        // ---- pin ----
        val b = PowerPolicy.batteryInfo(context)
        val tempBat = if (b.tempC > 0f) String.format(Locale("vi"), "%.1f°C", b.tempC) else "--"
        rv.setProgressBar(R.id.pb_batt, 100, b.percent.coerceIn(0, 100), false)
        txt(R.id.tv_batt, "Pin ${if (b.percent >= 0) b.percent else "--"}%${if (b.charging) " ⚡" else ""} · $tempBat", soft)
        val stats = listOf(
            "${if (b.percent >= 0) b.percent else "--"}%" to "Pin",
            tempBat to "Nhiệt pin",
            (if (humidity >= 0) "$humidity%" else "--") to "Độ ẩm",
            (if (windKmh >= 0f) "${Math.round(windKmh)} km/h" else "--") to "Gió"
        )
        val statV = intArrayOf(R.id.tv_stat_0_v, R.id.tv_stat_1_v, R.id.tv_stat_2_v, R.id.tv_stat_3_v)
        val statL = intArrayOf(R.id.tv_stat_0_l, R.id.tv_stat_1_l, R.id.tv_stat_2_l, R.id.tv_stat_3_l)
        for (i in 0 until 4) {
            txt(statV[i], stats[i].first, main)
            txt(statL[i], stats[i].second, soft)
        }

        // ---- Đồng hồ iPhone: thứ đỏ, ngày "26 . 8" ----
        txt(R.id.tv_iwd, DOW[dowIdx], android.graphics.Color.parseColor("#FF3B30"))
        txt(R.id.tv_idate, "$dd . $mm", main)
        if (type == WType.ICLOCK) rv.setTextColor(R.id.tc_clock, main)

        // ---- nút ⟳ cập nhật thời tiết ----
        rv.setTextColor(R.id.tv_refresh, main)
        act(context, rv, R.id.tv_refresh, "refresh", appWidgetId, collection)

        // ---- ngày âm gọn ----
        txt(R.id.tv_lunar_day, lunar.first.toString(), accent)
        txt(R.id.tv_lunar_month, "Tháng ${lunar.second} Âm lịch", main, 11f * o.lunarScale / 100f)
        txt(R.id.tv_canchi, lunar.third.substringAfter("· ", lunar.third), soft)
        val holidayLine = if (holiday.name.isNotEmpty()) holiday.name else countdown
        txt(R.id.tv_holiday, holidayLine, accent)

        // ---- dự báo 7 ngày ----
        val fcIds = intArrayOf(R.id.fc_0, R.id.fc_1, R.id.fc_2, R.id.fc_3, R.id.fc_4, R.id.fc_5, R.id.fc_6)
        for (i in 0 until 7) {
            val stored = prefs.getString("fc_$i", "·\n--°\n--°") ?: "·\n--°\n--°"
            txt(fcIds[i], "${DOW_S[(dowIdx + i) % 7]}\n$stored", main)
        }

        // ---- lịch tháng ----
        if (type.hasMonthNav) {
            buildMonth(context, rv, type, cal, monthOffset, main, soft, style.redDayColor, accent)
            act(context, rv, R.id.btn_prev, "month_prev", appWidgetId, collection)
            act(context, rv, R.id.btn_next, "month_next", appWidgetId, collection)
            act(context, rv, R.id.btn_today, "month_today", appWidgetId, collection)
            rv.setTextColor(R.id.btn_prev, main)
            rv.setTextColor(R.id.btn_next, main)
            rv.setTextColor(R.id.btn_today, accent)
        }

        // ---- chạm vào widget để mở ứng dụng ----
        bindMusic(context, rv, appWidgetId, collection, main, soft)

        if (!collection) {
            val pi = PendingIntent.getActivity(
                context, 100 + type.ordinal, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            rv.setOnClickPendingIntent(R.id.widget_root, pi)
        }
        return rv
    }

    private fun buildMonth(
        context: Context, rv: RemoteViews, type: WType, today: Calendar, offset: Int,
        main: Int, soft: Int, red: Int, accent: Int
    ) {
        val tY = today.get(Calendar.YEAR)
        val tM = today.get(Calendar.MONTH) + 1
        val tD = today.get(Calendar.DAY_OF_MONTH)
        val shown = Calendar.getInstance().apply { set(tY, tM - 1, 1); add(Calendar.MONTH, offset) }
        val yy = shown.get(Calendar.YEAR)
        val mm = shown.get(Calendar.MONTH) + 1
        val lunarMid = LunarCalendar.getLunarInfo(15, mm, yy)
        val iphone = type == WType.ICAL

        val title = if (iphone) "THÁNG $mm" + (if (yy != tY) " · $yy" else "") else "Tháng $mm / $yy"
        rv.setTextViewText(R.id.tv_month_title, title)
        rv.setTextColor(R.id.tv_month_title, if (iphone) android.graphics.Color.parseColor("#FF3B30") else main)
        rv.setTextViewText(R.id.tv_month_lunar, "Âm lịch: tháng ${lunarMid.second}")
        rv.setTextColor(R.id.tv_month_lunar, accent)
        val wk = intArrayOf(R.id.wk_0, R.id.wk_1, R.id.wk_2, R.id.wk_3, R.id.wk_4, R.id.wk_5, R.id.wk_6)
        for (i in 0 until 7) rv.setTextColor(wk[i], if (i == 6 && !iphone) red else if (iphone) main else soft)

        val offsetDays = (shown.get(Calendar.DAY_OF_WEEK) + 5) % 7      // T2 = 0
        val start = (shown.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -offsetDays) }
        val cellIds = intArrayOf(
            R.id.cell_0, R.id.cell_1, R.id.cell_2, R.id.cell_3, R.id.cell_4, R.id.cell_5, R.id.cell_6,
            R.id.cell_7, R.id.cell_8, R.id.cell_9, R.id.cell_10, R.id.cell_11, R.id.cell_12, R.id.cell_13,
            R.id.cell_14, R.id.cell_15, R.id.cell_16, R.id.cell_17, R.id.cell_18, R.id.cell_19, R.id.cell_20,
            R.id.cell_21, R.id.cell_22, R.id.cell_23, R.id.cell_24, R.id.cell_25, R.id.cell_26, R.id.cell_27,
            R.id.cell_28, R.id.cell_29, R.id.cell_30, R.id.cell_31, R.id.cell_32, R.id.cell_33, R.id.cell_34,
            R.id.cell_35, R.id.cell_36, R.id.cell_37, R.id.cell_38, R.id.cell_39, R.id.cell_40, R.id.cell_41
        )
        for (i in 0 until 42) {
            val c = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            val d = c.get(Calendar.DAY_OF_MONTH)
            val m = c.get(Calendar.MONTH) + 1
            val y = c.get(Calendar.YEAR)
            val inMonth = m == mm
            val l = LunarCalendar.getLunarInfo(d, m, y)
            val lunarText = if (l.first == 1) "${l.first}/${l.second}" else l.first.toString()
            val isSunday = i % 7 == 6
            val hol = LunarCalendar.getVietnameseHoliday(d, m, y)
            val isToday = d == tD && m == tM && y == tY
            val color = when {
                isToday && iphone -> android.graphics.Color.WHITE
                isSunday || hol.themeType != "NONE" -> red
                else -> main
            }
            val numLen = d.toString().length + 1
            val sb = SpannableStringBuilder("$d\n$lunarText")
            sb.setSpan(RelativeSizeSpan(if (iphone) 0.58f else 0.62f), numLen, sb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(ForegroundColorSpan(if (l.first == 1) accent else soft), numLen, sb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            rv.setTextViewText(cellIds[i], sb)
            rv.setTextColor(cellIds[i], if (inMonth) color else (color and 0x00FFFFFF) or (0x55 shl 24))
            val bg = when {
                isToday && iphone -> R.drawable.bg_today_red
                isToday -> R.drawable.bg_glass_pill
                else -> 0
            }
            rv.setInt(cellIds[i], "setBackgroundResource", bg)
        }
    }
}
