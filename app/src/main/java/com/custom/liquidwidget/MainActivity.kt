package com.custom.liquidwidget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private data class CityItem(val name: String, val lat: Float, val lon: Float)

    private val cityList = listOf(
        CityItem("📍 Tự động định vị khu vực của tôi", 0f, 0f),
        CityItem("TP. Hồ Chí Minh", 10.8231f, 106.6297f),
        CityItem("Hà Nội", 21.0285f, 105.8542f),
        CityItem("Đà Nẵng", 16.0544f, 108.2022f),
        CityItem("Hải Phòng", 20.8449f, 106.6881f),
        CityItem("Cần Thơ", 10.0452f, 105.7469f),
        CityItem("Nha Trang (Khánh Hòa)", 12.2388f, 109.1967f),
        CityItem("Đà Lạt (Lâm Đồng)", 11.9404f, 108.4583f),
        CityItem("Vũng Tàu (Bà Rịa - VT)", 10.4114f, 107.1362f),
        CityItem("Huế (Thừa Thiên Huế)", 16.4637f, 107.5909f),
        CityItem("Quy Nhơn (Bình Định)", 13.7820f, 109.2197f),
        CityItem("Buôn Ma Thuột (Đắk Lắk)", 12.6667f, 108.0500f),
        CityItem("Biên Hòa (Đồng Nai)", 10.9453f, 106.8243f),
        CityItem("Thủ Dầu Một (Bình Dương)", 10.9804f, 106.6519f),
        CityItem("Vinh (Nghệ An)", 18.6796f, 105.6813f),
        CityItem("Thanh Hóa", 19.8067f, 105.7852f),
        CityItem("Hạ Long (Quảng Ninh)", 20.9599f, 107.0425f),
        CityItem("Phú Quốc (Kiên Giang)", 10.2899f, 103.9840f),
        CityItem("Cà Mau", 9.1769f, 105.1524f)
    )

    private val fontLabels = listOf(
        "Mặc định (Sans Bold)",
        "Chữ có chân sang trọng (Serif)",
        "Chữ kỹ thuật số (Monospace)",
        "Nét mảnh hiện đại (Sans Light)",
        "Nghiêng nghệ thuật (Serif Italic)",
        "Phông chữ riêng đã nạp (.ttf)"
    )
    private val fontValues = listOf("DEFAULT", "SERIF", "MONO", "LIGHT", "ITALIC", "CUSTOM")

    private val bgLabels = listOf("Xanh Đêm Sâu (#0F172A)", "Đen Kính Mờ (#090D16)", "Xanh Đại Dương (#0C4A6E)", "Tím Hoàng Hôn (#311042)", "Rêu Ngọc Lục (#064E3B)")
    private val bgValues = listOf("#0F172A", "#090D16", "#0C4A6E", "#311042", "#064E3B")

    private val accentLabels = listOf("Vàng Nắng Ấm (#FFD54F)", "Xanh Băng Giá (#7DD3FC)", "Hồng Hoa Đào (#FDA4AF)", "Xanh Bạc Hà (#6EE7B7)", "Trắng Tinh Khôi (#FFFFFF)")
    private val accentValues = listOf("#FFD54F", "#7DD3FC", "#FDA4AF", "#6EE7B7", "#FFFFFF")

    private val effectLabels = listOf(
        "Tự động theo Thời tiết & Lễ Tết (AUTO)",
        "Mưa rơi & Giọt đọng (RAIN)",
        "Giông bão & Sấm chớp (THUNDER)",
        "Trời quang · mặt trời hào quang (CLEAR)",
        "Nắng ấm rực rỡ (SUN)",
        "Nắng nhẹ & Mây trôi (SUN_CLOUD)",
        "Trăng sao ban đêm (MOON)",
        "Trăng mờ & Mây đêm (MOON_CLOUD)",
        "Mây nhiều âm u (CLOUD)",
        "Tết Nguyên Đán & Pháo hoa (TET)",
        "Quốc Khánh Cờ Đỏ Sao Vàng (NATIONAL)",
        "Năm Mới 1/1 Happy New Year (NEW_YEAR)",
        "Tết Trung Thu Trăng Rằm (MID_AUTUMN)",
        "Giáng Sinh Tuyết Rơi (XMAS)"
    )
    private val effectValues = listOf("AUTO", "RAIN", "THUNDER", "CLEAR", "SUN", "SUN_CLOUD", "MOON", "MOON_CLOUD", "CLOUD", "TET", "NATIONAL", "NEW_YEAR", "MID_AUTUMN", "XMAS")

    // ---- các lựa chọn mới ----
    private val themeLabels = listOf("Tự động theo hệ thống", "Sáng", "Tối")
    private val themeValues = listOf("AUTO", "LIGHT", "DARK")

    private val clockFormatLabels = listOf("24 giờ (13:05)", "12 giờ có số 0 (01:05)", "12 giờ gọn (1:05)")
    private val clockFormatValues = listOf("24", "12", "12N")

    private val clockColorLabels = listOf("Theo giao diện (mặc định)", "Theo màu nhấn", "Vàng nắng ấm", "Xanh băng giá", "Hồng hoa đào", "Xanh bạc hà")
    private val clockColorValues = listOf("AUTO", "ACCENT", "GOLD", "ICE", "ROSE", "MINT")

    private val clockBgLabels = listOf("Không nền", "Nền kính mờ quanh đồng hồ")
    private val clockBgValues = listOf("NONE", "GLASS")

    private val clockColonLabels = listOf("Nhấp nháy", "Ẩn dấu hai chấm")
    private val clockColonValues = listOf("BLINK", "HIDDEN")

    private val quoteLabels = listOf("Tắt", "Chỉ ngày lễ & kỷ niệm", "Mỗi ngày một câu ca dao, tục ngữ")
    private val quoteValues = listOf("OFF", "EVENT", "DAILY")

    private val presetLabels = listOf(
        "— Chọn mẫu nhanh —",
        "Cổ điển · giờ to, chữ trắng",
        "Hiện đại · nền kính, màu nhấn",
        "Nắng ấm · vàng, căn giữa",
        "Tối giản · nhỏ gọn, xanh băng"
    )

    private lateinit var previewRoot: View
    private lateinit var prefs: android.content.SharedPreferences

    private lateinit var sbClockSize: SeekBar
    private lateinit var tvClockSizeVal: TextView
    private lateinit var sbTextScale: SeekBar
    private lateinit var tvTextScaleVal: TextView
    private lateinit var sbBgAlpha: SeekBar
    private lateinit var tvBgAlphaVal: TextView
    private lateinit var sbFrost: SeekBar
    private lateinit var tvFrostVal: TextView

    private lateinit var spCitySelect: Spinner
    private lateinit var spLayoutMode: Spinner
    private lateinit var spFontType: Spinner
    private lateinit var spBgColor: Spinner
    private lateinit var spAccentColor: Spinner
    private lateinit var swEnableEffects: Switch
    private lateinit var spTestEffect: Spinner
    private lateinit var spTheme: Spinner
    private lateinit var spClockPreset: Spinner
    private lateinit var spClockFormat: Spinner
    private lateinit var spClockColor: Spinner
    private lateinit var spClockBg: Spinner
    private lateinit var spClockColon: Spinner
    private lateinit var spQuoteMode: Spinner
    private lateinit var spWeatherSource: Spinner
    private lateinit var etWeatherKey: EditText
    private lateinit var tvWeatherKeyHint: TextView
    private lateinit var tvWeatherStatus: TextView
    private lateinit var tvQuotePreview: TextView
    private lateinit var tvTodayInfo: TextView
    private lateinit var spPowerMode: Spinner
    private lateinit var tvBatteryInfo: TextView
    private lateinit var swSceneAvoid: Switch
    private lateinit var sbSceneSize: SeekBar
    private lateinit var tvSceneSizeVal: TextView
    private lateinit var sbSceneShift: SeekBar
    private lateinit var tvSceneShiftVal: TextView
    private lateinit var tvGcalStatus: TextView
    private lateinit var spWidgetStyle: Spinner
    private lateinit var swClockDate: Switch
    private lateinit var sbLunarScale: SeekBar
    private lateinit var tvLunarScaleVal: TextView
    private lateinit var spCountdown: Spinner
    private lateinit var swShowMusic: Switch
    private lateinit var tvMusicStatus: TextView
    private lateinit var llGallery: LinearLayout
    private lateinit var previewAlt: FrameLayout
    private lateinit var previewWrapper: FrameLayout
    private var selectedType: WType? = null

    private val styleLabels = listOf("Kính lỏng", "Sáng", "Tối", "Trong suốt")
    private val styleValues = listOf("LIQUID", "LIGHT", "DARK", "CLEAR")
    private val countdownLabels = listOf("Tắt", "Ở dòng ngày dương (thứ, ngày tháng năm)", "Ở dòng âm lịch")
    private val countdownValues = listOf("OFF", "SOLAR", "LUNAR")
    private var currentTab = 0

    private val powerLabels = listOf("Tự động (khuyên dùng)", "Luôn chạy hiệu ứng", "Luôn tiết kiệm (chỉ hình tĩnh)")
    private val powerValues = listOf("AUTO", "ALWAYS_ON", "SAVER")

    private val batteryReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { refreshBattery() }
    }

    private val tabIds = intArrayOf(R.id.tab_0, R.id.tab_1, R.id.tab_2, R.id.tab_3, R.id.tab_4, R.id.tab_5, R.id.tab_6)
    private val secIds = intArrayOf(R.id.sec_0, R.id.sec_1, R.id.sec_2, R.id.sec_3, R.id.sec_4, R.id.sec_5, R.id.sec_6)

    // API key đang nhập cho từng nguồn (OWM / WeatherAPI)
    private val keyDraft = mutableMapOf<String, String>()
    private var shownKeySource = WeatherSources.OPEN_METEO
    private val handler = Handler(Looper.getMainLooper())

    private val locationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            triggerWeatherSync()
            Toast.makeText(this, "Đã cấp quyền vị trí, đang lấy thời tiết khu vực của bạn...", Toast.LENGTH_SHORT).show()
        }
    }

    private val pickFontLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val outFile = File(filesDir, "custom_font.ttf")
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                }
                prefs.edit().putString("font_type", "CUSTOM").apply()
                spFontType.setSelection(fontValues.indexOf("CUSTOM"))
                updateLivePreview()
                refreshWidgets()
                Toast.makeText(this, "Đã nạp phông chữ riêng thành công!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Lỗi đọc file phông chữ: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun nightModeOf(theme: String?) = when (theme) {
        "LIGHT" -> AppCompatDelegate.MODE_NIGHT_NO
        "DARK" -> AppCompatDelegate.MODE_NIGHT_YES
        else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    }

    private fun adapterOf(labels: List<String>) =
        ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        AppCompatDelegate.setDefaultNightMode(nightModeOf(prefs.getString("widget_theme", "AUTO")))
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        previewRoot = findViewById(R.id.included_widget_preview)
        sbClockSize = findViewById(R.id.sb_clock_size)
        tvClockSizeVal = findViewById(R.id.tv_clock_size_val)
        sbTextScale = findViewById(R.id.sb_text_scale)
        tvTextScaleVal = findViewById(R.id.tv_text_scale_val)
        sbBgAlpha = findViewById(R.id.sb_bg_alpha)
        tvBgAlphaVal = findViewById(R.id.tv_bg_alpha_val)
        sbFrost = findViewById(R.id.sb_frost)
        tvFrostVal = findViewById(R.id.tv_frost_val)

        spCitySelect = findViewById(R.id.sp_city_select)
        spLayoutMode = findViewById(R.id.sp_layout_mode)
        spFontType = findViewById(R.id.sp_font_type)
        spBgColor = findViewById(R.id.sp_bg_color)
        spAccentColor = findViewById(R.id.sp_accent_color)
        swEnableEffects = findViewById(R.id.sw_enable_effects)
        spTestEffect = findViewById(R.id.sp_test_effect)
        spTheme = findViewById(R.id.sp_theme)
        spClockPreset = findViewById(R.id.sp_clock_preset)
        spClockFormat = findViewById(R.id.sp_clock_format)
        spClockColor = findViewById(R.id.sp_clock_color)
        spClockBg = findViewById(R.id.sp_clock_bg)
        spClockColon = findViewById(R.id.sp_clock_colon)
        spQuoteMode = findViewById(R.id.sp_quote_mode)
        spWeatherSource = findViewById(R.id.sp_weather_source)
        etWeatherKey = findViewById(R.id.et_weather_key)
        tvWeatherKeyHint = findViewById(R.id.tv_weather_key_hint)
        tvWeatherStatus = findViewById(R.id.tv_weather_status)
        tvQuotePreview = findViewById(R.id.tv_quote_preview)
        tvTodayInfo = findViewById(R.id.tv_today_info)
        spPowerMode = findViewById(R.id.sp_power_mode)
        tvBatteryInfo = findViewById(R.id.tv_battery_info)
        swSceneAvoid = findViewById(R.id.sw_scene_avoid)
        sbSceneSize = findViewById(R.id.sb_scene_size)
        tvSceneSizeVal = findViewById(R.id.tv_scene_size_val)
        sbSceneShift = findViewById(R.id.sb_scene_shift)
        tvSceneShiftVal = findViewById(R.id.tv_scene_shift_val)
        tvGcalStatus = findViewById(R.id.tv_gcal_status)
        spWidgetStyle = findViewById(R.id.sp_widget_style)
        swClockDate = findViewById(R.id.sw_clock_date)
        sbLunarScale = findViewById(R.id.sb_lunar_scale)
        tvLunarScaleVal = findViewById(R.id.tv_lunar_scale_val)
        spCountdown = findViewById(R.id.sp_countdown)
        swShowMusic = findViewById(R.id.sw_show_music)
        tvMusicStatus = findViewById(R.id.tv_music_status)
        swShowMusic.isChecked = prefs.getBoolean("show_music", true)
        llGallery = findViewById(R.id.ll_widget_gallery)
        previewAlt = findViewById(R.id.preview_alt)
        previewWrapper = findViewById(R.id.preview_wrapper)

        val btnPickFont = findViewById<Button>(R.id.btn_pick_font)
        val btnSyncWeather = findViewById<Button>(R.id.btn_sync_weather)
        val btnPinWidget = findViewById<Button>(R.id.btn_pin_widget)
        val btnApply = findViewById<Button>(R.id.btn_apply)

        // ---------------- khu vực ----------------
        spCitySelect.adapter = adapterOf(cityList.map { it.name })
        val savedLocMode = prefs.getString("location_mode", "AUTO")
        val savedManualCity = prefs.getString("manual_city_name", "")
        val initCityIdx = if (savedLocMode == "MANUAL") {
            cityList.indexOfFirst { it.name == savedManualCity }.coerceAtLeast(1)
        } else 0
        spCitySelect.setSelection(initCityIdx)

        // ---------------- thanh trượt ----------------
        val initClock = prefs.getInt("clock_size", 36)
        sbClockSize.progress = (initClock - 24).coerceIn(0, 36)
        val initScale = prefs.getInt("text_scale", 95)
        sbTextScale.progress = (initScale - 70).coerceIn(0, 60)
        sbBgAlpha.progress = prefs.getInt("bg_alpha", 48).coerceIn(0, 100)
        sbFrost.progress = prefs.getInt("frost", 55).coerceIn(0, 100)
        sbSceneSize.progress = (prefs.getInt("scene_size", 100) - 50).coerceIn(0, 50)
        sbLunarScale.progress = (prefs.getInt("lunar_scale", 100) - 70).coerceIn(0, 90)
        swClockDate.isChecked = prefs.getBoolean("clock_date", true)
        sbSceneShift.progress = (prefs.getInt("scene_shift", 0) + 60).coerceIn(0, 120)
        swSceneAvoid.isChecked = prefs.getBoolean("scene_avoid", true)
        syncSeekLabels()

        val seekListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                syncSeekLabels()
                updateLivePreview()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        }
        sbClockSize.setOnSeekBarChangeListener(seekListener)
        sbTextScale.setOnSeekBarChangeListener(seekListener)
        sbBgAlpha.setOnSeekBarChangeListener(seekListener)
        sbFrost.setOnSeekBarChangeListener(seekListener)
        sbSceneSize.setOnSeekBarChangeListener(seekListener)
        sbLunarScale.setOnSeekBarChangeListener(seekListener)
        sbSceneShift.setOnSeekBarChangeListener(seekListener)

        // ---------------- danh sách lựa chọn ----------------
        spTheme.adapter = adapterOf(themeLabels)
        spTheme.setSelection(themeValues.indexOf(prefs.getString("widget_theme", "AUTO")).coerceAtLeast(0))

        spLayoutMode.adapter = adapterOf(listOf("Giờ bên Trái (Mặc định)", "Giờ Căn Giữa", "Giờ bên Phải"))
        spLayoutMode.setSelection(prefs.getInt("layout_mode", 0).coerceIn(0, 2))

        spFontType.adapter = adapterOf(fontLabels)
        spFontType.setSelection(fontValues.indexOf(prefs.getString("font_type", "DEFAULT")).coerceAtLeast(0))

        spBgColor.adapter = adapterOf(bgLabels)
        spBgColor.setSelection(bgValues.indexOf(prefs.getString("bg_color", "#0F172A")).coerceAtLeast(0))

        spAccentColor.adapter = adapterOf(accentLabels)
        spAccentColor.setSelection(accentValues.indexOf(prefs.getString("accent_color", "#FFD54F")).coerceAtLeast(0))

        spClockFormat.adapter = adapterOf(clockFormatLabels)
        spClockFormat.setSelection(clockFormatValues.indexOf(prefs.getString("clock_format", "24")).coerceAtLeast(0))
        spClockColor.adapter = adapterOf(clockColorLabels)
        spClockColor.setSelection(clockColorValues.indexOf(prefs.getString("clock_color", "AUTO")).coerceAtLeast(0))
        spClockBg.adapter = adapterOf(clockBgLabels)
        spClockBg.setSelection(clockBgValues.indexOf(prefs.getString("clock_bg", "NONE")).coerceAtLeast(0))
        spClockColon.adapter = adapterOf(clockColonLabels)
        spClockColon.setSelection(clockColonValues.indexOf(prefs.getString("clock_colon", "BLINK")).coerceAtLeast(0))
        spClockPreset.adapter = adapterOf(presetLabels)

        spWidgetStyle.adapter = adapterOf(styleLabels)
        spWidgetStyle.setSelection(styleValues.indexOf(prefs.getString("widget_style", "LIQUID")).coerceAtLeast(0))
        spCountdown.adapter = adapterOf(countdownLabels)
        spCountdown.setSelection(countdownValues.indexOf(prefs.getString("countdown_mode", "SOLAR")).coerceAtLeast(0))

        spPowerMode.adapter = adapterOf(powerLabels)
        spPowerMode.setSelection(powerValues.indexOf(prefs.getString("power_mode", "AUTO")).coerceAtLeast(0))

        spQuoteMode.adapter = adapterOf(quoteLabels)
        spQuoteMode.setSelection(quoteValues.indexOf(prefs.getString("quote_mode", "EVENT")).coerceAtLeast(0))

        swEnableEffects.isChecked = prefs.getBoolean("enable_effects", true)
        spTestEffect.adapter = adapterOf(effectLabels)
        spTestEffect.setSelection(effectValues.indexOf(prefs.getString("test_effect", "AUTO")).coerceAtLeast(0))

        // ---------------- nguồn thời tiết ----------------
        keyDraft[WeatherSources.OWM] = prefs.getString("owm_key", "") ?: ""
        keyDraft[WeatherSources.WEATHER_API] = prefs.getString("weatherapi_key", "") ?: ""
        spWeatherSource.adapter = adapterOf(WeatherSources.labels)
        val initSource = prefs.getString("weather_source", WeatherSources.OPEN_METEO) ?: WeatherSources.OPEN_METEO
        shownKeySource = initSource
        spWeatherSource.setSelection(WeatherSources.ids.indexOf(initSource).coerceAtLeast(0))
        showKeyFieldFor(initSource)

        val itemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (parent === spClockPreset) {
                    if (position > 0) {
                        applyClockPreset(position)
                        spClockPreset.setSelection(0)
                    }
                    return
                }
                if (parent === spWeatherSource) {
                    flushKeyDraft()
                    val newId = WeatherSources.ids[position]
                    shownKeySource = newId
                    showKeyFieldFor(newId)
                    return
                }
                if (parent === spQuoteMode) refreshInfoTexts()
                updateLivePreview()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        listOf(spCitySelect, spLayoutMode, spFontType, spBgColor, spAccentColor, spTestEffect, spTheme,
            spClockPreset, spClockFormat, spClockColor, spClockBg, spClockColon, spQuoteMode, spWeatherSource, spPowerMode, spWidgetStyle, spCountdown
        ).forEach { it.onItemSelectedListener = itemSelectedListener }
        swEnableEffects.setOnCheckedChangeListener { _, _ -> updateLivePreview() }
        swSceneAvoid.setOnCheckedChangeListener { _, _ -> updateLivePreview() }
        swClockDate.setOnCheckedChangeListener { _, _ -> updateLivePreview() }

        // ---------------- tab ----------------
        tabIds.forEachIndexed { i, id -> findViewById<TextView>(id).setOnClickListener { selectTab(i) } }
        selectTab(prefs.getInt("last_tab", 0).coerceIn(0, tabIds.size - 1))

        // ---------------- nút ----------------
        btnPickFont.setOnClickListener { pickFontLauncher.launch("*/*") }

        btnSyncWeather.setOnClickListener {
            flushKeyDraft()
            prefs.edit()
                .putString("weather_source", WeatherSources.ids[spWeatherSource.selectedItemPosition])
                .putString("owm_key", keyDraft[WeatherSources.OWM] ?: "")
                .putString("weatherapi_key", keyDraft[WeatherSources.WEATHER_API] ?: "")
                .apply()
            val selectedCity = cityList[spCitySelect.selectedItemPosition]
            if (spCitySelect.selectedItemPosition == 0) {
                prefs.edit().putString("location_mode", "AUTO").apply()
                val hasLoc = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (!hasLoc) {
                    locationPermLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                    )
                } else {
                    triggerWeatherSync()
                    Toast.makeText(this, "Đang lấy định vị khu vực của bạn...", Toast.LENGTH_SHORT).show()
                }
            } else {
                prefs.edit()
                    .putString("location_mode", "MANUAL")
                    .putString("manual_city_name", selectedCity.name)
                    .putFloat("manual_lat", selectedCity.lat)
                    .putFloat("manual_lon", selectedCity.lon)
                    .apply()
                triggerWeatherSync()
                Toast.makeText(this, "Đang tải thời tiết ${selectedCity.name}...", Toast.LENGTH_SHORT).show()
            }
            tvWeatherStatus.text = "Đang tải dữ liệu..."
            handler.postDelayed({ refreshWeatherStatus() }, 4000)
            handler.postDelayed({ refreshWeatherStatus() }, 9000)
            updateLivePreview()
        }

        btnPinWidget.setOnClickListener {
            val t = selectedType
            if (t == null) showPinDialog("Lịch Âm & Thời tiết", "4×3", "Giờ, ngày âm dương, thời tiết, lễ hội, cảnh Tết và hiệu ứng thời tiết.", R.drawable.widget_preview_main, LiquidWidgetProvider::class.java)
            else showPinDialog(t.label, t.sizeText, t.desc, t.previewRes, t.providerClass)
        }

        btnApply.setOnClickListener { saveAll() }
        findViewById<Button>(R.id.btn_open_fb).setOnClickListener { openFacebook() }
        findViewById<Button>(R.id.btn_notif_access).setOnClickListener { openNotificationAccess() }
        swShowMusic.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("show_music", checked).apply()
            WidgetUpdater.updateAll(this)
        }
        findViewById<TextView>(R.id.btn_author_menu).setOnClickListener { v ->
            val menu = androidx.appcompat.widget.PopupMenu(this, v)
            menu.menu.add(0, 1, 0, "Mở Facebook Ken Phúc (fb.com/sharita22)")
            menu.menu.add(0, 2, 1, "Giới thiệu & nguồn dữ liệu")
            menu.menu.add(0, 3, 2, "Cập nhật thời tiết ngay")
            menu.menu.add(0, 4, 3, "Cấp quyền đọc nhạc đang phát")
            menu.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    1 -> openFacebook()
                    2 -> selectTab(5)
                    3 -> { triggerWeatherSync(); Toast.makeText(this, "Đang cập nhật thời tiết...", Toast.LENGTH_SHORT).show() }
                    4 -> openNotificationAccess()
                }
                true
            }
            menu.show()
        }

        // Ngày lễ từ Google tự cập nhật nền mỗi giờ; mở app mà dữ liệu cũ hơn 6 giờ thì làm mới luôn
        if (System.currentTimeMillis() - prefs.getLong("gcal_synced_at", 0L) > 6 * 3600_000L) triggerWeatherSync()

        buildGallery()
        refreshInfoTexts()
        refreshWeatherStatus()
        updateLivePreview()
    }

    override fun onResume() {
        super.onResume()
        if (::tvWeatherStatus.isInitialized) refreshWeatherStatus()
        if (::tvMusicStatus.isInitialized) refreshMusicStatus()
    }

    override fun onStart() {
        super.onStart()
        androidx.core.content.ContextCompat.registerReceiver(
            this, batteryReceiver, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
        refreshBattery()
    }

    override fun onStop() {
        super.onStop()
        try { unregisterReceiver(batteryReceiver) } catch (_: Exception) {}
    }

    // ------------------------------------------------------------------ tab
    private fun selectTab(index: Int) {
        currentTab = index
        for (i in tabIds.indices) {
            val selected = i == index
            findViewById<View>(secIds[i]).visibility = if (selected) View.VISIBLE else View.GONE
            val tab = findViewById<TextView>(tabIds[i])
            tab.setBackgroundResource(if (selected) R.drawable.bg_tab_selected else R.drawable.bg_tab_normal)
            tab.setTextColor(ContextCompat.getColor(this, if (selected) R.color.tab_text_selected else R.color.tab_text))
        }
        prefs.edit().putInt("last_tab", index).apply()
        if (::previewRoot.isInitialized && ::spTheme.isInitialized) updateLivePreview()
    }

    private fun syncSeekLabels() {
        tvClockSizeVal.text = "${sbClockSize.progress + 24}sp"
        tvTextScaleVal.text = "${sbTextScale.progress + 70}%"
        tvLunarScaleVal.text = "${sbLunarScale.progress + 70}%"
        tvBgAlphaVal.text = "${sbBgAlpha.progress}%"
        tvFrostVal.text = "${sbFrost.progress}%"
        tvSceneSizeVal.text = "${sbSceneSize.progress + 50}%"
        tvSceneShiftVal.text = "${sbSceneShift.progress - 60}dp"
    }

    // ------------------------------------------------------------------ mẫu đồng hồ
    private fun applyClockPreset(position: Int) {
        // (cỡ chữ, định dạng, màu, nền, dấu hai chấm, bố cục)
        data class Preset(val size: Int, val format: String, val color: String, val bg: String, val colon: String, val layout: Int)
        val p = when (position) {
            1 -> Preset(46, "24", "AUTO", "NONE", "BLINK", 0)
            2 -> Preset(48, "24", "ACCENT", "GLASS", "BLINK", 0)
            3 -> Preset(54, "24", "GOLD", "NONE", "BLINK", 1)
            else -> Preset(38, "24", "ICE", "NONE", "BLINK", 2)
        }
        sbClockSize.progress = (p.size - 24).coerceIn(0, 36)
        spClockFormat.setSelection(clockFormatValues.indexOf(p.format).coerceAtLeast(0))
        spClockColor.setSelection(clockColorValues.indexOf(p.color).coerceAtLeast(0))
        spClockBg.setSelection(clockBgValues.indexOf(p.bg).coerceAtLeast(0))
        spClockColon.setSelection(clockColonValues.indexOf(p.colon).coerceAtLeast(0))
        spLayoutMode.setSelection(p.layout)
        syncSeekLabels()
        updateLivePreview()
    }

    // ------------------------------------------------------------------ nguồn thời tiết
    private fun flushKeyDraft() {
        if (WeatherSources.needsKey(shownKeySource)) {
            keyDraft[shownKeySource] = etWeatherKey.text.toString().trim()
        }
    }

    private fun showKeyFieldFor(sourceId: String) {
        val needs = WeatherSources.needsKey(sourceId)
        etWeatherKey.visibility = if (needs) View.VISIBLE else View.GONE
        if (needs) etWeatherKey.setText(keyDraft[sourceId] ?: "")
        tvWeatherKeyHint.text = when (sourceId) {
            WeatherSources.OWM -> "Lấy key miễn phí tại openweathermap.org (mục API keys). Key mới có thể cần khoảng 2 giờ để kích hoạt. Gói miễn phí dự báo 5 ngày."
            WeatherSources.WEATHER_API -> "Lấy key miễn phí tại weatherapi.com. Gói miễn phí dự báo 3 ngày, gói trả phí 7 ngày."
            WeatherSources.MET_NO -> "Dữ liệu của Viện Khí tượng Na Uy (yr.no), miễn phí, không cần key."
            else -> "Miễn phí, không cần key. Nếu nguồn bạn chọn bị lỗi, widget tự dùng Open-Meteo."
        }
    }

    private fun refreshGcalStatus() {
        val at = prefs.getLong("gcal_synced_at", 0L)
        val n = prefs.getInt("gcal_count", 0)
        val err = prefs.getString("gcal_error", "") ?: ""
        tvGcalStatus.text = if (at == 0L) {
            "Ngày lễ từ Google: chưa đồng bộ (cần có mạng, ứng dụng tự cập nhật mỗi giờ)."
        } else {
            "Ngày lễ từ Google: $n sự kiện · cập nhật lúc " + SimpleDateFormat("HH:mm dd/MM", Locale.US).format(Date(at)) +
                if (err.isNotBlank()) "\n⚠ Lần gần nhất lỗi ($err), đang dùng dữ liệu đã lưu." else ""
        }
    }

    private fun refreshBattery() {
        val b = PowerPolicy.batteryInfo(this)
        val state = if (b.charging) "đang sạc ⚡" else "đang dùng pin"
        val temp = if (b.tempC > 0f) String.format(Locale("vi"), "%.1f°C", b.tempC) else "--"
        tvBatteryInfo.text = "🔋 ${if (b.percent >= 0) b.percent else "--"}% · $state\n🌡️ Nhiệt độ pin: $temp" +
            (if (b.voltage > 0f) String.format(Locale("vi"), " · %.2fV", b.voltage) else "")
    }

    private fun openNotificationAccess() {
        try {
            startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (e: Exception) {
            Toast.makeText(this, "Không mở được màn hình cấp quyền thông báo", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshMusicStatus() {
        val granted = MusicState.hasAccess(this)
        val title = prefs.getString("music_title", "") ?: ""
        val artist = prefs.getString("music_artist", "") ?: ""
        val now = if (title.isNotBlank()) "\n♪ $title" + (if (artist.isNotBlank()) " – $artist" else "") else "\nChưa phát bài nào."
        tvMusicStatus.text = (if (granted) "✅ Đã cấp quyền đọc nhạc" else "⚠️ Chưa cấp quyền: bấm nút phía trên rồi bật ứng dụng này") + (if (granted) now else "")
    }

    /** Dự phòng: không dựng được bản xem trước động thì hiện ảnh mẫu của kiểu widget. */
    private fun showImagePreview(res: Int, reason: String?) {
        previewRoot.visibility = View.GONE
        previewAlt.visibility = View.VISIBLE
        previewAlt.removeAllViews()
        val d = resources.displayMetrics.density
        previewWrapper.layoutParams = previewWrapper.layoutParams.apply { height = (245 * d).toInt() }
        previewAlt.addView(ImageView(this).apply {
            setImageResource(res)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        if (reason != null) Toast.makeText(this, "Xem trước tĩnh (lỗi dựng động: $reason)", Toast.LENGTH_SHORT).show()
    }

    private fun openFacebook() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("fb://facewebmodal/f?href=https://www.facebook.com/sharita22")))
        } catch (e: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://fb.com/sharita22")))
            } catch (e2: Exception) {
                Toast.makeText(this, "Không mở được Facebook: fb.com/sharita22", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun refreshWeatherStatus() {
        refreshGcalStatus()
        val used = prefs.getString("weather_source_used", null)
        val at = prefs.getLong("weather_updated_at", 0L)
        val err = prefs.getString("weather_error", "") ?: ""
        tvWeatherStatus.text = if (used == null || at == 0L) {
            "Chưa có dữ liệu. Bấm nút phía trên để cập nhật."
        } else {
            val time = SimpleDateFormat("HH:mm dd/MM", Locale.US).format(Date(at))
            "Nguồn đang dùng: ${WeatherSources.label(used)}\nCập nhật lúc $time" +
                if (err.isNotBlank()) "\n⚠ Nguồn đã chọn bị lỗi ($err) nên tạm dùng Open-Meteo." else ""
        }
    }

    // ------------------------------------------------------------------ thông tin hôm nay + ca dao
    private fun refreshInfoTexts() {
        val cal = Calendar.getInstance()
        val dd = cal.get(Calendar.DAY_OF_MONTH)
        val mm = cal.get(Calendar.MONTH) + 1
        val yy = cal.get(Calendar.YEAR)
        val holiday = LunarCalendar.getVietnameseHoliday(dd, mm, yy)
        val moon = MoonPhase.compute()
        val lunar = LunarCalendar.getLunarInfo(dd, mm, yy).third
        tvTodayInfo.text = "📅 $lunar\n🌙 ${moon.name} · ${(moon.illumination * 100).toInt()}% sáng · tuổi trăng ${String.format(Locale.US, "%.1f", moon.ageDays)} ngày" +
            if (holiday.name.isNotEmpty()) "\n🎉 ${holiday.name}" else ""
        val mode = quoteValues[spQuoteMode.selectedItemPosition.coerceAtLeast(0)]
        val q = LunarCalendar.pickQuote(mode, holiday, dd, mm, yy)
        tvQuotePreview.text = if (q.isNotEmpty()) "“$q”" else "Hôm nay không có ngày lễ nên chưa có lời hay. Chọn \"Mỗi ngày một câu\" để luôn có."
    }

    // ------------------------------------------------------------------ lưu & xem trước
    private fun saveAll() {
        flushKeyDraft()
        val selectedCityIdx = spCitySelect.selectedItemPosition
        val selectedCity = cityList[selectedCityIdx]
        val themeValue = themeValues[spTheme.selectedItemPosition]
        val editor = prefs.edit()
            .putInt("clock_size", sbClockSize.progress + 24)
            .putInt("text_scale", sbTextScale.progress + 70)
            .putInt("bg_alpha", sbBgAlpha.progress)
            .putInt("frost", sbFrost.progress)
            .putInt("layout_mode", spLayoutMode.selectedItemPosition)
            .putString("font_type", fontValues[spFontType.selectedItemPosition])
            .putString("bg_color", bgValues[spBgColor.selectedItemPosition])
            .putString("accent_color", accentValues[spAccentColor.selectedItemPosition])
            .putBoolean("enable_effects", swEnableEffects.isChecked)
            .putString("test_effect", effectValues[spTestEffect.selectedItemPosition])
            .putString("widget_theme", themeValue)
            .putString("clock_format", clockFormatValues[spClockFormat.selectedItemPosition])
            .putString("clock_color", clockColorValues[spClockColor.selectedItemPosition])
            .putString("clock_bg", clockBgValues[spClockBg.selectedItemPosition])
            .putString("clock_colon", clockColonValues[spClockColon.selectedItemPosition])
            .putString("quote_mode", quoteValues[spQuoteMode.selectedItemPosition])
            .putString("widget_style", styleValues[spWidgetStyle.selectedItemPosition])
            .putBoolean("show_music", swShowMusic.isChecked)
            .putString("countdown_mode", countdownValues[spCountdown.selectedItemPosition])
            .putBoolean("clock_date", swClockDate.isChecked)
            .putInt("lunar_scale", sbLunarScale.progress + 70)
            .putString("power_mode", powerValues[spPowerMode.selectedItemPosition])
            .putBoolean("scene_avoid", swSceneAvoid.isChecked)
            .putInt("scene_size", sbSceneSize.progress + 50)
            .putInt("scene_shift", sbSceneShift.progress - 60)
            .putString("weather_source", WeatherSources.ids[spWeatherSource.selectedItemPosition])
            .putString("owm_key", keyDraft[WeatherSources.OWM] ?: "")
            .putString("weatherapi_key", keyDraft[WeatherSources.WEATHER_API] ?: "")

        if (selectedCityIdx == 0) {
            editor.putString("location_mode", "AUTO")
        } else {
            editor.putString("location_mode", "MANUAL")
                .putString("manual_city_name", selectedCity.name)
                .putFloat("manual_lat", selectedCity.lat)
                .putFloat("manual_lon", selectedCity.lon)
                .putString("last_city", "🏙️ ${selectedCity.name}")
        }
        editor.apply()

        triggerWeatherSync()
        refreshWidgets()
        handler.postDelayed({ refreshWeatherStatus() }, 5000)
        Toast.makeText(this, "Đã lưu & cập nhật Lịch Âm Widget!", Toast.LENGTH_SHORT).show()
        // đổi sáng/tối cho cả ứng dụng (có thể tự khởi động lại màn hình này)
        AppCompatDelegate.setDefaultNightMode(nightModeOf(themeValue))
    }

    private fun styleKey() = styleValues[spWidgetStyle.selectedItemPosition]

    private fun styleTheme(): String = when (styleKey()) {
        "LIGHT" -> "LIGHT"
        "DARK", "CLEAR" -> "DARK"
        else -> themeValues[spTheme.selectedItemPosition]
    }

    private fun styleAlpha(): Int = when (styleKey()) {
        "CLEAR" -> 10
        "LIGHT" -> maxOf(sbBgAlpha.progress, 55)
        else -> sbBgAlpha.progress
    }

    private fun currentOpts() = WidgetKit.Opts(
        widgetStyle = styleKey(),
        themeMode = themeValues[spTheme.selectedItemPosition],
        bgAlpha = sbBgAlpha.progress,
        frost = sbFrost.progress,
        bgColorHex = bgValues[spBgColor.selectedItemPosition],
        textColorHex = "#FFFFFF",
        accentColorHex = accentValues[spAccentColor.selectedItemPosition],
        clockFormat = clockFormatValues[spClockFormat.selectedItemPosition],
        clockColor = clockColorValues[spClockColor.selectedItemPosition],
        clockDate = swClockDate.isChecked,
        lunarScale = sbLunarScale.progress + 70,
        countdownMode = countdownValues[spCountdown.selectedItemPosition],
        quoteMode = quoteValues[spQuoteMode.selectedItemPosition],
        enableEffects = swEnableEffects.isChecked,
        testEffect = effectValues[spTestEffect.selectedItemPosition]
    )

    /** Xem trước một kiểu widget khác (dùng đúng RemoteViews như widget thật). */
    private fun renderAltPreview(t: WType) {
        val d = resources.displayMetrics.density
        val wDp = if (t.cols >= 4) minOf(previewWidthDp(), 380) else 170
        val hDp = when (t.rows) { 1 -> 84; 2 -> if (t.cols == 2) 170 else 150; 3 -> 200; else -> 270 }
        if (t == WType.SWIPE) { showImagePreview(t.previewRes, null); return }
        previewRoot.visibility = View.GONE
        previewAlt.visibility = View.VISIBLE
        previewWrapper.layoutParams = previewWrapper.layoutParams.apply { height = ((hDp + 6) * d).toInt() }
        previewAlt.removeAllViews()
        try {
            val rv = WidgetKit.build(this, t, wDp, hDp, currentOpts())
            val v = rv.apply(this, previewAlt)
            previewAlt.addView(v, FrameLayout.LayoutParams((wDp * d).toInt(), (hDp * d).toInt(), android.view.Gravity.CENTER_HORIZONTAL))
        } catch (e: Throwable) {
            showImagePreview(t.previewRes, e.javaClass.simpleName + (e.message?.let { ": $it" } ?: ""))
        }
    }

    private fun showPinDialog(name: String, size: String, desc: String, previewRes: Int, cls: Class<*>) {
        val img = ImageView(this).apply {
            setImageResource(previewRes)
            adjustViewBounds = true
            setPadding(28, 12, 28, 4)
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Ghim: $name ($size)")
            .setMessage(desc)
            .setView(img)
            .setPositiveButton("Ghim vào màn hình") { _, _ -> requestPin(cls) }
            .setNegativeButton("Đóng", null)
            .show()
    }

    private fun requestPin(cls: Class<*>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(AppWidgetManager::class.java)
            if (mgr.isRequestPinAppWidgetSupported) {
                mgr.requestPinAppWidget(ComponentName(this, cls), null, null)
            } else {
                Toast.makeText(this, "Launcher không hỗ trợ ghim tự động, hãy thêm widget từ màn hình chính.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun buildGallery() {
        llGallery.removeAllViews()
        val d = resources.displayMetrics.density
        val entries = ArrayList<Triple<WType?, Triple<String, String, String>, Pair<Int, Class<*>>>>()
        entries.add(Triple(null, Triple("Lịch Âm & Thời tiết", "4×3", "Giờ, ngày âm dương, thời tiết, lễ hội, cảnh Tết và hiệu ứng thời tiết"),
            R.drawable.widget_preview_main to LiquidWidgetProvider::class.java))
        for (t in WType.values()) entries.add(Triple(t, Triple(t.label, t.sizeText, t.desc), t.previewRes to t.providerClass))
        for ((type, info, res) in entries) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setBackgroundResource(R.drawable.bg_glass_card)
                setPadding((10 * d).toInt(), (10 * d).toInt(), (10 * d).toInt(), (10 * d).toInt())
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                    .apply { bottomMargin = (10 * d).toInt() }
            }
            val thumb = ImageView(this).apply {
                setImageResource(res.first)
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_CENTER
                layoutParams = LinearLayout.LayoutParams((130 * d).toInt(), LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { marginStart = (10 * d).toInt(); marginEnd = (6 * d).toInt() }
            }
            col.addView(TextView(this).apply {
                text = info.first
                textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            })
            col.addView(TextView(this).apply {
                text = "${info.second} · ${info.third}"
                textSize = 11f
                setTextColor(ContextCompat.getColor(context, R.color.text_tertiary))
            })
            val plus = Button(this).apply {
                text = "+"
                textSize = 20f
                setTextColor(android.graphics.Color.WHITE)
                setBackgroundResource(R.drawable.bg_btn_primary)
                layoutParams = LinearLayout.LayoutParams((46 * d).toInt(), (46 * d).toInt())
                setOnClickListener { showPinDialog(info.first, info.second, info.third, res.first, res.second) }
            }
            card.addView(thumb); card.addView(col); card.addView(plus)
            card.setOnClickListener {
                selectedType = type
                updateLivePreview()
                Toast.makeText(this, "Đang xem mẫu: ${info.first}", Toast.LENGTH_SHORT).show()
            }
            llGallery.addView(card)
        }
    }

    private fun updateLivePreview() {
        val t = selectedType
        if (t != null) {
            renderAltPreview(t)
            return
        }
        val previewHeightDp = 245
        previewAlt.visibility = View.GONE
        previewRoot.visibility = View.VISIBLE
        previewWrapper.layoutParams = previewWrapper.layoutParams.apply {
            height = (previewHeightDp * resources.displayMetrics.density).toInt()
        }
        val cityIdx = spCitySelect.selectedItemPosition
        val overrideCity = if (cityIdx == 0) null else "🏙️ ${cityList[cityIdx].name}"

        val cfg = WidgetPreviewConfig(
            clockSize = (sbClockSize.progress + 24).toFloat(),
            textScale = (sbTextScale.progress + 70) / 100f,
            bgAlpha = styleAlpha(),
            bgColorHex = bgValues[spBgColor.selectedItemPosition],
            accentColorHex = accentValues[spAccentColor.selectedItemPosition],
            layoutMode = spLayoutMode.selectedItemPosition,
            fontType = fontValues[spFontType.selectedItemPosition],
            enableEffects = swEnableEffects.isChecked,
            testEffectMode = effectValues[spTestEffect.selectedItemPosition],
            overrideCity = overrideCity,
            widgetTheme = styleTheme(),
            frost = if (styleValues[spWidgetStyle.selectedItemPosition] == "CLEAR") 0 else sbFrost.progress,
            clockFormat = clockFormatValues[spClockFormat.selectedItemPosition],
            clockColor = clockColorValues[spClockColor.selectedItemPosition],
            clockBg = clockBgValues[spClockBg.selectedItemPosition],
            clockColon = clockColonValues[spClockColon.selectedItemPosition],
            quoteMode = quoteValues[spQuoteMode.selectedItemPosition],
            // Xem trước chỉ chạy hiệu ứng ở tab Hiệu ứng (đỡ tốn pin); tuân theo chế độ tiết kiệm đã chọn
            animate = currentTab == 3 && PowerPolicy.allowedFor(this, powerValues[spPowerMode.selectedItemPosition]),
            countdownMode = countdownValues[spCountdown.selectedItemPosition],
            lunarScale = sbLunarScale.progress + 70,
            clockDate = swClockDate.isChecked,
            sceneAvoid = swSceneAvoid.isChecked,
            sceneSize = sbSceneSize.progress + 50,
            sceneShift = sbSceneShift.progress - 60,
            previewWidthDp = previewWidthDp(),
            previewHeightDp = previewHeightDp
        )
        try {
            WidgetPreviewHelper.renderPreview(this, previewRoot, cfg)
        } catch (e: Throwable) {
            showImagePreview(R.drawable.widget_preview_main, e.javaClass.simpleName + (e.message?.let { ": $it" } ?: ""))
        }
    }

    private fun previewWidthDp(): Int {
        val d = resources.displayMetrics.density
        val w = if (previewRoot.width > 0) previewRoot.width / d else resources.displayMetrics.widthPixels / d - 28f
        return w.toInt().coerceAtLeast(220)
    }

    private fun triggerWeatherSync() {
        WorkManager.getInstance(this).enqueue(OneTimeWorkRequestBuilder<WeatherWorker>().build())
    }

    private fun refreshWidgets() {
        val intent = Intent(this, LiquidWidgetProvider::class.java).apply {
            action = "com.custom.liquidwidget.PLAY_EFFECT"
        }
        sendBroadcast(intent)
        WidgetUpdater.updateAll(this)
    }
}
