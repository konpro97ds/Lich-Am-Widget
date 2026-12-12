package com.custom.liquidwidget

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Các nguồn dữ liệu thời tiết có thể chọn. Mọi nguồn đều được chuẩn hoá về mã thời tiết WMO
 * (giống Open-Meteo) để phần hiển thị/hiệu ứng phía sau không phải đổi.
 */
object WeatherSources {

    const val OPEN_METEO = "OPEN_METEO"
    const val OPEN_METEO_ECMWF = "OPEN_METEO_ECMWF"
    const val OPEN_METEO_GFS = "OPEN_METEO_GFS"
    const val OPEN_METEO_ICON = "OPEN_METEO_ICON"
    const val MET_NO = "MET_NO"
    const val OWM = "OWM"
    const val WEATHER_API = "WEATHER_API"

    val ids = listOf(OPEN_METEO, OPEN_METEO_ECMWF, OPEN_METEO_GFS, OPEN_METEO_ICON, MET_NO, OWM, WEATHER_API)
    val labels = listOf(
        "Open-Meteo · tự chọn mô hình tốt nhất (miễn phí)",
        "Open-Meteo · ECMWF châu Âu (miễn phí)",
        "Open-Meteo · GFS của Mỹ (miễn phí)",
        "Open-Meteo · ICON của Đức (miễn phí)",
        "MET Norway · yr.no (miễn phí)",
        "OpenWeatherMap (cần API key)",
        "WeatherAPI.com (cần API key)"
    )

    fun label(id: String) = labels.getOrElse(ids.indexOf(id)) { id }
    fun needsKey(id: String) = id == OWM || id == WEATHER_API
    fun keyPref(id: String) = if (id == OWM) "owm_key" else "weatherapi_key"

    data class Daily(val code: Int, val max: Int, val min: Int)
    data class Data(
        val temp: Int, val code: Int, val windSpeed: Float, val windDir: Float, val daily: List<Daily>,
        val humidity: Int = -1, val feels: Int = Int.MIN_VALUE, val uv: Double = -1.0, val rainProb: Int = -1, val aqi: Int = -1
    )

    fun fetch(id: String, lat: Double, lon: Double, prefs: SharedPreferences): Data = when (id) {
        OPEN_METEO -> openMeteo(lat, lon, null)
        OPEN_METEO_ECMWF -> openMeteo(lat, lon, "ecmwf_ifs025")
        OPEN_METEO_GFS -> openMeteo(lat, lon, "gfs_seamless")
        OPEN_METEO_ICON -> openMeteo(lat, lon, "icon_seamless")
        MET_NO -> metNorway(lat, lon)
        OWM -> openWeatherMap(lat, lon, requireKey(prefs, id))
        WEATHER_API -> weatherApi(lat, lon, requireKey(prefs, id))
        else -> openMeteo(lat, lon, null)
    }

    private fun requireKey(prefs: SharedPreferences, id: String): String {
        val k = prefs.getString(keyPref(id), "")?.trim().orEmpty()
        if (k.isEmpty()) throw IllegalStateException("chưa nhập API key")
        return k
    }

    private fun httpGet(url: String, headers: Map<String, String> = emptyMap()): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10000
            conn.readTimeout = 12000
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            return conn.inputStream.bufferedReader().readText()
        } finally {
            conn.disconnect()
        }
    }

    private fun r(d: Double) = Math.round(d).toInt()

    // ---------------------------------------------------------------- Open-Meteo
    private fun openMeteo(lat: Double, lon: Double, model: String?): Data {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code,wind_speed_10m,wind_direction_10m,relative_humidity_2m,apparent_temperature" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,uv_index_max,precipitation_probability_max&timezone=auto&forecast_days=7" +
            (if (model != null) "&models=$model" else "")
        val json = JSONObject(httpGet(url))
        val cur = json.getJSONObject("current")
        val daily = json.getJSONObject("daily")
        val codes = daily.getJSONArray("weather_code")
        val maxs = daily.getJSONArray("temperature_2m_max")
        val mins = daily.getJSONArray("temperature_2m_min")
        val list = ArrayList<Daily>()
        for (i in 0 until minOf(7, codes.length())) {
            if (maxs.isNull(i) || mins.isNull(i)) continue
            list.add(Daily(if (codes.isNull(i)) 3 else codes.getInt(i), r(maxs.getDouble(i)), r(mins.getDouble(i))))
        }
        val uvArr = daily.optJSONArray("uv_index_max")
        val rainArr = daily.optJSONArray("precipitation_probability_max")
        val aqi = try {
            val aq = JSONObject(httpGet("https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$lat&longitude=$lon&current=us_aqi"))
            val c = aq.getJSONObject("current")
            if (c.isNull("us_aqi")) -1 else Math.round(c.getDouble("us_aqi")).toInt()
        } catch (_: Exception) { -1 }
        return Data(
            temp = r(cur.getDouble("temperature_2m")),
            code = if (cur.isNull("weather_code")) 3 else cur.getInt("weather_code"),
            windSpeed = cur.optDouble("wind_speed_10m", 10.0).toFloat(),
            windDir = cur.optDouble("wind_direction_10m", 225.0).toFloat(),
            daily = list,
            humidity = if (cur.isNull("relative_humidity_2m")) -1 else Math.round(cur.getDouble("relative_humidity_2m")).toInt(),
            feels = if (cur.isNull("apparent_temperature")) Int.MIN_VALUE else r(cur.getDouble("apparent_temperature")),
            uv = if (uvArr == null || uvArr.isNull(0)) -1.0 else uvArr.getDouble(0),
            rainProb = if (rainArr == null || rainArr.isNull(0)) -1 else rainArr.getInt(0),
            aqi = aqi
        )
    }

    // ---------------------------------------------------------------- MET Norway
    private fun metSymbolToWmo(sym: String): Int {
        val s = sym.substringBefore("_")
        return when {
            s.contains("thunder") -> 95
            s.contains("heavyrain") -> 65
            s.contains("rain") || s.contains("sleet") -> 61
            s.contains("snow") -> 71
            s.contains("fog") -> 45
            s == "cloudy" -> 3
            s == "partlycloudy" -> 2
            s == "fair" -> 1
            s == "clearsky" -> 0
            else -> 3
        }
    }

    /** Mức "nặng" của mã thời tiết để chọn mã đại diện cho cả ngày. */
    private fun severity(code: Int) = when (code) {
        95, 96, 99 -> 6
        65, 82 -> 5
        61, 63, 80, 81, 51, 53, 55 -> 4
        71, 73, 75, 77, 85, 86 -> 4
        45, 48 -> 3
        3 -> 2
        2 -> 1
        else -> 0
    }

    private fun metNorway(lat: Double, lon: Double): Data {
        val url = "https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=${"%.4f".format(Locale.US, lat)}&lon=${"%.4f".format(Locale.US, lon)}"
        val json = JSONObject(httpGet(url, mapOf("User-Agent" to "LichAmWidget/1.0 github.com/konpro97ds/Lich-Am-Widget")))
        val series = json.getJSONObject("properties").getJSONArray("timeseries")
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getDefault() }
        val hourFmt = SimpleDateFormat("H", Locale.US).apply { timeZone = TimeZone.getDefault() }

        val first = series.getJSONObject(0).getJSONObject("data")
        val firstDet = first.getJSONObject("instant").getJSONObject("details")
        val firstSym = first.optJSONObject("next_1_hours")?.optJSONObject("summary")?.optString("symbol_code")
            ?: first.optJSONObject("next_6_hours")?.optJSONObject("summary")?.optString("symbol_code") ?: "cloudy"

        val maxBy = LinkedHashMap<String, Double>()
        val minBy = LinkedHashMap<String, Double>()
        val codeBy = HashMap<String, Int>()
        for (i in 0 until series.length()) {
            val e = series.getJSONObject(i)
            val date = iso.parse(e.getString("time")) ?: continue
            val day = dayFmt.format(date)
            val hour = hourFmt.format(date).toInt()
            val data = e.getJSONObject("data")
            val t = data.getJSONObject("instant").getJSONObject("details").optDouble("air_temperature", Double.NaN)
            if (!t.isNaN()) {
                maxBy[day] = maxOf(maxBy[day] ?: t, t)
                minBy[day] = minOf(minBy[day] ?: t, t)
            }
            if (hour in 8..19) {
                val sym = data.optJSONObject("next_1_hours")?.optJSONObject("summary")?.optString("symbol_code")
                    ?: data.optJSONObject("next_6_hours")?.optJSONObject("summary")?.optString("symbol_code")
                if (sym != null) {
                    val c = metSymbolToWmo(sym)
                    if (severity(c) >= severity(codeBy[day] ?: -1)) codeBy[day] = c
                }
            }
        }
        val days = maxBy.keys.take(7)
        val list = days.map { Daily(codeBy[it] ?: 3, r(maxBy[it]!!), r(minBy[it]!!)) }
        return Data(
            temp = r(firstDet.getDouble("air_temperature")),
            code = metSymbolToWmo(firstSym),
            windSpeed = (firstDet.optDouble("wind_speed", 3.0) * 3.6).toFloat(),
            windDir = firstDet.optDouble("wind_from_direction", 225.0).toFloat(),
            daily = list,
            humidity = if (firstDet.has("relative_humidity")) Math.round(firstDet.getDouble("relative_humidity")).toInt() else -1
        )
    }

    // ---------------------------------------------------------------- OpenWeatherMap
    private fun owmToWmo(id: Int): Int = when (id) {
        in 200..232 -> 95
        in 300..321 -> 51
        500, 501 -> 61
        in 502..504 -> 65
        511 -> 67
        in 520..531 -> 80
        in 600..622 -> 71
        in 701..781 -> 45
        800 -> 0
        801 -> 1
        802 -> 2
        803, 804 -> 3
        else -> 3
    }

    private fun openWeatherMap(lat: Double, lon: Double, key: String): Data {
        val cur = JSONObject(httpGet("https://api.openweathermap.org/data/2.5/weather?lat=$lat&lon=$lon&appid=$key&units=metric"))
        val fc = JSONObject(httpGet("https://api.openweathermap.org/data/2.5/forecast?lat=$lat&lon=$lon&appid=$key&units=metric"))
        val tzOffsetMs = fc.optJSONObject("city")?.optLong("timezone", 0L)?.times(1000L) ?: 0L
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val maxBy = LinkedHashMap<String, Double>()
        val minBy = HashMap<String, Double>()
        val codeBy = HashMap<String, Int>()
        val arr: JSONArray = fc.getJSONArray("list")
        for (i in 0 until arr.length()) {
            val e = arr.getJSONObject(i)
            val local = Date(e.getLong("dt") * 1000L + tzOffsetMs)
            val day = dayFmt.format(local)
            val main = e.getJSONObject("main")
            val tmax = main.optDouble("temp_max", main.getDouble("temp"))
            val tmin = main.optDouble("temp_min", main.getDouble("temp"))
            maxBy[day] = maxOf(maxBy[day] ?: tmax, tmax)
            minBy[day] = minOf(minBy[day] ?: tmin, tmin)
            val c = owmToWmo(e.getJSONArray("weather").getJSONObject(0).getInt("id"))
            if (severity(c) >= severity(codeBy[day] ?: -1)) codeBy[day] = c
        }
        val list = maxBy.keys.take(7).map { Daily(codeBy[it] ?: 3, r(maxBy[it]!!), r(minBy[it]!!)) }
        val wind = cur.optJSONObject("wind")
        return Data(
            temp = r(cur.getJSONObject("main").getDouble("temp")),
            code = owmToWmo(cur.getJSONArray("weather").getJSONObject(0).getInt("id")),
            windSpeed = ((wind?.optDouble("speed", 3.0) ?: 3.0) * 3.6).toFloat(),
            windDir = (wind?.optDouble("deg", 225.0) ?: 225.0).toFloat(),
            daily = list,
            humidity = cur.getJSONObject("main").optInt("humidity", -1),
            feels = if (cur.getJSONObject("main").has("feels_like")) r(cur.getJSONObject("main").getDouble("feels_like")) else Int.MIN_VALUE
        )
    }

    // ---------------------------------------------------------------- WeatherAPI.com
    private fun weatherApiToWmo(code: Int): Int = when (code) {
        1000 -> 0
        1003 -> 2
        1006, 1009 -> 3
        1030, 1135, 1147 -> 45
        1087, 1273, 1276, 1279, 1282 -> 95
        1192, 1195, 1243, 1246 -> 65
        1063, 1150, 1153, 1168, 1171, 1180, 1183, 1186, 1189, 1198, 1201, 1240 -> 61
        1066, 1114, 1117, 1204, 1207, 1210, 1213, 1216, 1219, 1222, 1225, 1237, 1249, 1252, 1255, 1258, 1261, 1264 -> 71
        else -> 3
    }

    private fun weatherApi(lat: Double, lon: Double, key: String): Data {
        val json = JSONObject(httpGet("https://api.weatherapi.com/v1/forecast.json?key=$key&q=$lat,$lon&days=7&aqi=no&alerts=no"))
        val cur = json.getJSONObject("current")
        val days = json.getJSONObject("forecast").getJSONArray("forecastday")
        val list = ArrayList<Daily>()
        for (i in 0 until minOf(7, days.length())) {
            val d = days.getJSONObject(i).getJSONObject("day")
            list.add(Daily(weatherApiToWmo(d.getJSONObject("condition").getInt("code")),
                r(d.getDouble("maxtemp_c")), r(d.getDouble("mintemp_c"))))
        }
        return Data(
            temp = r(cur.getDouble("temp_c")),
            code = weatherApiToWmo(cur.getJSONObject("condition").getInt("code")),
            windSpeed = cur.optDouble("wind_kph", 10.0).toFloat(),
            windDir = cur.optDouble("wind_degree", 225.0).toFloat(),
            daily = list,
            humidity = cur.optInt("humidity", -1),
            feels = if (cur.has("feelslike_c")) r(cur.getDouble("feelslike_c")) else Int.MIN_VALUE,
            uv = cur.optDouble("uv", -1.0),
            rainProb = days.getJSONObject(0).getJSONObject("day").optInt("daily_chance_of_rain", -1)
        )
    }
}
