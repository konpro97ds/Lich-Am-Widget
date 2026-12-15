package com.custom.liquidwidget

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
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

            // Vị trí: chọn thành phố thủ công thì dùng đúng toạ độ đó, ngược lại dùng GPS
            if (prefs.getString("location_mode", "AUTO") == "MANUAL") {
                lat = prefs.getFloat("manual_lat", lat.toFloat()).toDouble()
                lon = prefs.getFloat("manual_lon", lon.toFloat()).toDouble()
                val manualName = prefs.getString("manual_city_name", "") ?: ""
                if (manualName.isNotBlank()) prefs.edit().putString("last_city", "🏙️ $manualName").apply()
            } else if (prefs.getBoolean("use_gps", true)) {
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

            // 2. Đồng bộ thời tiết theo NGUỒN người dùng chọn (lỗi thì tự lùi về Open-Meteo)
            val wanted = prefs.getString("weather_source", WeatherSources.OPEN_METEO) ?: WeatherSources.OPEN_METEO
            var used = wanted
            var errorMsg = ""
            val data: WeatherSources.Data = try {
                WeatherSources.fetch(wanted, lat, lon, prefs)
            } catch (e: Exception) {
                errorMsg = "${WeatherSources.label(wanted)}: ${e.message ?: e.javaClass.simpleName}"
                if (wanted == WeatherSources.OPEN_METEO) throw e
                used = WeatherSources.OPEN_METEO
                WeatherSources.fetch(WeatherSources.OPEN_METEO, lat, lon, prefs)
            }

            val editor = prefs.edit()
            val today = data.daily.firstOrNull()
            val todayMax = today?.max ?: data.temp
            val todayMin = today?.min ?: data.temp

            editor.putInt("last_temp_val", data.temp)
            editor.putInt("last_max_val", todayMax)
            editor.putString("last_temp", "${data.temp}°")
            editor.putString("last_desc", mapWmoToDesc(data.code))
            editor.putString("last_range", "↑$todayMax° ↓$todayMin°")
            editor.putFloat("last_wind_speed", data.windSpeed)
            editor.putFloat("last_wind_dir", data.windDir)
            editor.putInt("last_humidity", data.humidity)
            editor.putInt("last_feels", data.feels)
            editor.putFloat("last_uv", data.uv.toFloat())
            editor.putInt("last_rain", data.rainProb)
            editor.putInt("last_aqi", data.aqi)
            editor.putString("weather_source_used", used)
            editor.putString("weather_error", errorMsg)
            editor.putLong("weather_updated_at", System.currentTimeMillis())

            for (i in 0 until 7) {
                val d = data.daily.getOrNull(i)
                if (d != null) editor.putString("fc_$i", "${mapWmoToEmoji(d.code)}\n${d.max}°\n${d.min}°")
                else editor.putString("fc_$i", "·\n--°\n--°")
            }
            editor.apply()

            WidgetUpdater.updateAll(appContext)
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
            var eventCount = 0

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
                            eventCount++
                        }
                    }
                }
            }
            if (eventCount > 0) {
                editor.putLong("gcal_synced_at", System.currentTimeMillis()).putInt("gcal_count", eventCount).putString("gcal_error", "")
            }
            editor.apply()
        } catch (e: Exception) {
            // Giữ dữ liệu đã cache nếu offline
            prefs.edit().putString("gcal_error", e.message ?: e.javaClass.simpleName).apply()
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
            val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull() ?: return null
            formatDetailedAddress(addr).ifBlank {
                normalizeProvinceName(addr.adminArea ?: addr.subAdminArea ?: addr.locality)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun stripAdministrativePrefix(value: String): String {
        return value.trim()
            .replace(Regex("^(thành phố|tp\\.?|tỉnh)\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private fun normalizeKey(value: String): String {
        val noPrefix = stripAdministrativePrefix(value)
        val normalized = Normalizer.normalize(noPrefix, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return normalized
    }

    private fun isSamePlace(a: String, b: String): Boolean {
        val ka = normalizeKey(a)
        val kb = normalizeKey(b)
        if (ka.isEmpty() || kb.isEmpty()) return false
        return ka == kb || ka.contains(kb) || kb.contains(ka)
    }

    private fun normalizeProvinceName(rawProvince: String?): String {
        val p = rawProvince?.trim().orEmpty()
        if (p.isEmpty()) return ""
        val key = normalizeKey(p)
        return when {
            key == "ho chi minh" || key == "thanh pho ho chi minh" -> "TP. Hồ Chí Minh"
            key == "ha noi" || key == "thanh pho ha noi" -> "Hà Nội"
            key == "da nang" || key == "thanh pho da nang" -> "Đà Nẵng"
            key == "hai phong" || key == "thanh pho hai phong" -> "Hải Phòng"
            key == "can tho" || key == "thanh pho can tho" -> "Cần Thơ"
            else -> p
        }
    }

    private fun formatDetailedAddress(addr: Address): String {
        val provinceRaw = addr.adminArea?.trim().orEmpty()
        val provinceDisplay = normalizeProvinceName(provinceRaw)
        val rawParts = mutableListOf<String>()

        listOfNotNull(
            addr.subLocality?.trim(),
            addr.locality?.trim(),
            addr.subAdminArea?.trim()
        ).forEach { part ->
            if (part.isNotBlank() && !part.matches(Regex("^\\d+$")) && !isSamePlace(part, provinceRaw)) {
                rawParts += part
            }
        }

        // Bóc thêm cấp ấp/thôn/xóm/phường/xã/quận/huyện từ dòng địa chỉ nếu các trường trên thiếu hoặc trùng tỉnh/thành
        if (rawParts.isEmpty()) {
            val line0 = addr.getAddressLine(0)?.trim().orEmpty()
            if (line0.isNotBlank()) {
                val segments = line0.split(",").map { it.trim() }.filter { it.isNotBlank() }
                for (seg in segments) {
                    val segKey = normalizeKey(seg)
                    if (provinceRaw.isNotBlank() && isSamePlace(seg, provinceRaw)) continue
                    if (segKey == "viet nam") continue
                    if (segKey.startsWith("duong ") || segKey.startsWith("so ") || seg.matches(Regex("^\\d+.*"))) continue
                    rawParts += seg
                }
            }
        }

        val uniqueParts = mutableListOf<String>()
        for (p in rawParts) {
            if (uniqueParts.none { existing -> isSamePlace(existing, p) }) {
                uniqueParts += p
            }
        }

        val selected = uniqueParts.take(2).toMutableList()
        if (provinceDisplay.isNotBlank() && selected.none { isSamePlace(it, provinceDisplay) }) {
            selected += provinceDisplay
        }

        return selected.joinToString(", ")
    }

    private fun mapWmoToDesc(code: Int): String = when (code) {
        0 -> "Trời quang"
        1, 2 -> "Ít mây"
        3 -> "Nhiều mây"
        45, 48 -> "Sương mù"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "Có mưa"
        95, 96, 99 -> "Giông bão"
        71, 73, 75, 77, 85, 86 -> "Có tuyết"
        else -> "Có mây"
    }

    private fun mapWmoToEmoji(code: Int): String = when (code) {
        0 -> "☀️"
        1, 2 -> "⛅"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "🌧️"
        95, 96, 99 -> "⛈️"
        71, 73, 75, 77, 85, 86 -> "❄️"
        else -> "🌤️"
    }
}
