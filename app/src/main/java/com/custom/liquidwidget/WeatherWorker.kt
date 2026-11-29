package com.custom.liquidwidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

class WeatherWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val lat = prefs.getFloat("lat", 10.8231f)
        val lon = prefs.getFloat("lon", 106.6297f)

        return try {
            val urlStr = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code,wind_speed_10m,wind_direction_10m" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
                "&timezone=auto&forecast_days=7"

            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 10000
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)

            val current = json.getJSONObject("current")
            val temp = current.getDouble("temperature_2m").roundToInt()
            val code = current.getInt("weather_code")
            val windSpeed = current.optDouble("wind_speed_10m", 10.0).toFloat()
            val windDir = current.optDouble("wind_direction_10m", 225.0).toFloat()

            val daily = json.getJSONObject("daily")
            val codes = daily.getJSONArray("weather_code")
            val maxArr = daily.getJSONArray("temperature_2m_max")
            val minArr = daily.getJSONArray("temperature_2m_min")

            val editor = prefs.edit()
            editor.putString("last_temp", "${temp}°")
            editor.putString("last_desc", mapWeatherDesc(code))
            editor.putFloat("last_wind_speed", windSpeed)
            editor.putFloat("last_wind_dir", windDir)

            val todayMax = maxArr.getDouble(0).roundToInt()
            val todayMin = minArr.getDouble(0).roundToInt()
            editor.putString("last_range", "↑${todayMax}° ↓${todayMin}°")

            for (i in 0 until minOf(7, codes.length())) {
                val icon = mapWeatherEmoji(codes.getInt(i))
                val hi = maxArr.getDouble(i).roundToInt()
                val lo = minArr.getDouble(i).roundToInt()
                editor.putString("fc_$i", "$icon\n${hi}°\n${lo}°")
            }
            editor.apply()

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LiquidWidgetProvider::class.java))
            for (id in ids) {
                LiquidWidgetProvider.updateAppWidget(context, manager, id)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun mapWeatherDesc(code: Int): String = when (code) {
        0 -> "Trời quang"
        1 -> "Ít mây"
        2 -> "Có mây"
        3 -> "Nhiều mây"
        45, 48 -> "Sương mù"
        51, 53, 55, 61 -> "Mưa phùn"
        63, 65, 80, 81, 82 -> "Mưa rào"
        95, 96, 99 -> "Giông bão"
        else -> "Có mây"
    }

    private fun mapWeatherEmoji(code: Int): String = when (code) {
        0 -> "☀️"
        1, 2 -> "⛅"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "🌧️"
        95, 96, 99 -> "⛈️"
        else -> "⛅"
    }
}
