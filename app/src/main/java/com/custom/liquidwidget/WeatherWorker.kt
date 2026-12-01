package com.custom.liquidwidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class WeatherWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = appContext.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        try {
            var lat = prefs.getFloat("lat", 10.7769f).toDouble()
            var lon = prefs.getFloat("lon", 106.7009f).toDouble()

            if (prefs.getBoolean("use_gps", true)) {
                val loc = getLastKnownLocation(appContext)
                if (loc != null) {
                    lat = loc.latitude
                    lon = loc.longitude
                    prefs.edit()
                        .putFloat("lat", lat.toFloat())
                        .putFloat("lon", lon.toFloat())
                        .apply()

                    val cityName = resolveCityName(appContext, lat, lon)
                    if (!cityName.isNullOrBlank()) {
                        prefs.edit().putString("last_city", "🏙️ $cityName").apply()
                    }
                }
            }

            // 1. Đồng bộ sự kiện & ngày lễ Việt Nam từ Google Calendar công khai
            syncVietnameseGoogleCalendarEvents(prefs)

            // 2. Đồng bộ thời tiết Open-Meteo
            val urlStr = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,weather_code,wind_speed_10m,wind_direction_10m" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=7"

            val conn = URL(urlStr).openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            val json = JSONObject(conn.inputStream.bufferedReader().readText())

            val current = json.getJSONObject("current")
            val curTemp = Math.round(current.getDouble("temperature_2m")).toInt()
            val curCode = current.getInt("weather_code")
            val windSpeed = current.optDouble("wind_speed_10m", 10.0).toFloat()
            val windDir = current.optDouble("wind_direction_10m", 225.0).toFloat()

            val daily = json.getJSONObject("daily")
            val codes = daily.getJSONArray("weather_code")
            val maxs = daily.getJSONArray("temperature_2m_max")
            val mins = daily.getJSONArray("temperature_2m_min")

            val editor = prefs.edit()
            val todayMax = Math.round(maxs.getDouble(0)).toInt()
            val todayMin = Math.round(mins.getDouble(0)).toInt()

            editor.putInt("last_temp_val", curTemp)
            editor.putInt("last_max_val", todayMax)
            editor.putString("last_temp", "$curTemp°")
            editor.putString("last_desc", mapWmoToDesc(curCode))
            editor.putString("last_range", "↑$todayMax° ↓$todayMin°")
            editor.putFloat("last_wind_speed", windSpeed)
            editor.putFloat("last_wind_dir", windDir)

            for (i in 0 until minOf(7, codes.length())) {
                val c = codes.getInt(i)
                val mx = Math.round(maxs.getDouble(i)).toInt()
                val mn = Math.round(mins.getDouble(i)).toInt()
                editor.putString("fc_$i", "${mapWmoToEmoji(c)}\n$mx°\n$mn°")
            }
            editor.apply()

            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, LiquidWidgetProvider::class.java))
            for (id in ids) {
                LiquidWidgetProvider.updateAppWidget(appContext, manager, id)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun syncVietnameseGoogleCalendarEvents(prefs: android.content.SharedPreferences) {
        try {
            val icsUrl = "https://calendar.google.com/calendar/ical/vi.vietnamese%23holiday%40group.v.calendar.google.com/public/basic.ics"
            val conn = URL(icsUrl).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            val text = conn.inputStream.bufferedReader().readText()

            val unfolded = text.replace("\r\n ", "").replace("\n ", "")
            val lines = unfolded.lines()

            var curDate = ""
            var curSummary = ""
            val editor = prefs.edit()

            for (line in lines) {
                when {
                    line.startsWith("BEGIN:VEVENT") -> {
                        curDate = ""
                        curSummary = ""
                    }
                    line.startsWith("DTSTART") -> {
                        val rawDate = line.substringAfter(":").trim().take(8)
                        if (rawDate.length == 8 && rawDate.all { it.isDigit() }) {
                            curDate = rawDate // yyyyMMdd
                        }
                    }
                    line.startsWith("SUMMARY") -> {
                        curSummary = line.substringAfter(":")
                            .replace("\\,", ",")
                            .replace("\\;", ";")
                            .trim()
                    }
                    line.startsWith("END:VEVENT") -> {
                        if (curDate.length == 8 && curSummary.isNotEmpty()) {
                            editor.putString("gcal_vn_$curDate", curSummary)
                        }
                    }
                }
            }
            editor.apply()
        } catch (_: Exception) {
            // Giữ dữ liệu đã cache nếu offline
        }
    }

    @Suppress("MissingPermission")
    private fun getLastKnownLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        var best: Location? = null
        for (p in providers) {
            try {
                val l = lm.getLastKnownLocation(p)
                if (l != null && (best == null || l.accuracy < best.accuracy)) best = l
            } catch (_: Exception) {}
        }
        return best
    }

    @Suppress("DEPRECATION")
    private fun resolveCityName(context: Context, lat: Double, lon: Double): String? {
        return try {
            val geocoder = Geocoder(context, Locale("vi", "VN"))
            val list = geocoder.getFromLocation(lat, lon, 1)
            val addr = list?.firstOrNull()
            addr?.adminArea ?: addr?.subAdminArea ?: addr?.locality
        } catch (_: Exception) {
            null
        }
    }

    private fun mapWmoToDesc(code: Int): String = when (code) {
        0 -> "Trời quang"
        1, 2 -> "Ít mây"
        3 -> "Nhiều mây"
        45, 48 -> "Sương mù"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "Có mưa"
        95, 96, 99 -> "Giông bão"
        else -> "Có mây"
    }

    private fun mapWmoToEmoji(code: Int): String = when (code) {
        0 -> "☀️"
        1, 2 -> "⛅"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "🌧️"
        95, 96, 99 -> "⛈️"
        else -> "🌤️"
    }
}
