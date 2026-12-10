package com.custom.liquidwidget

/** Các kiểu widget (ngoài widget chính "Lịch Âm & Thời tiết 4×3"). */
enum class WType(
    val key: String,
    val layoutRes: Int,
    val cols: Int,
    val rows: Int,
    val label: String,
    val desc: String,
    val previewRes: Int,
    val providerClass: Class<*>
) {
    FLIP("flip", R.layout.widget_flip, 4, 3, "Lật số & Phong cảnh",
        "Đồng hồ lật số lớn, ngày âm dương, thời tiết và hình nền theo thời tiết / lễ hội",
        R.drawable.widget_preview_flip, FlipWidgetProvider::class.java),
    DUAL("dual", R.layout.widget_dual, 4, 2, "Mặt số đôi & AQI",
        "Hai ô kính: đồng hồ + ngày âm bên trái, thời tiết, AQI, UV, gió, mưa bên phải",
        R.drawable.widget_preview_dual, DualWidgetProvider::class.java),
    SECONDS("seconds", R.layout.widget_seconds, 4, 2, "Đồng hồ giây viền khắc",
        "Giờ : phút : giây chạy trong khung viền khắc vạch, kèm ngày âm",
        R.drawable.widget_preview_seconds, SecondsWidgetProvider::class.java),
    STATS("stats", R.layout.widget_stats, 4, 2, "Bảng thông số",
        "Đồng hồ, thời tiết và 4 thông số: pin, nhiệt độ pin, độ ẩm, gió",
        R.drawable.widget_preview_stats, StatsWidgetProvider::class.java),
    LUNAR("lunar", R.layout.widget_lunar, 2, 2, "Ngày âm gọn",
        "Ô vuông hiển thị ngày âm lịch thật lớn, năm Can Chi và ngày lễ",
        R.drawable.widget_preview_lunar, LunarWidgetProvider::class.java),
    BAR("bar", R.layout.widget_bar, 4, 1, "Thanh ngang",
        "Một dòng gọn: giờ, ngày âm dương và nhiệt độ",
        R.drawable.widget_preview_bar, BarWidgetProvider::class.java),
    MONTH("month", R.layout.widget_month, 4, 4, "Lịch tháng lớn",
        "Lịch cả tháng, mỗi ô có ngày dương và ngày âm, tô sáng hôm nay",
        R.drawable.widget_preview_month, MonthWidgetProvider::class.java),
    FLIPFC("flipfc", R.layout.widget_flipfc, 4, 4, "Lật số & Dự báo 7 ngày",
        "Đồng hồ lật số, thời tiết và dự báo 7 ngày",
        R.drawable.widget_preview_flipfc, FlipForecastWidgetProvider::class.java),
    ICLOCK("iclock", R.layout.widget_iclock, 2, 2, "Đồng hồ iPhone",
        "Ô vuông viền khắc vạch, số lớn gọn kiểu iPhone, thứ màu đỏ và ngày tháng",
        R.drawable.widget_preview_iclock, IClockWidgetProvider::class.java),
    ICAL("ical", R.layout.widget_ical, 2, 2, "Lịch tháng iPhone",
        "Lịch tháng gọn kiểu iPhone, tô đỏ hôm nay, kèm ngày âm và nút chuyển tháng",
        R.drawable.widget_preview_ical, ICalWidgetProvider::class.java),
    SWIPE("swipe", R.layout.widget_swipe, 4, 3, "Widget vuốt: Đồng hồ · Nhạc · Lịch tháng",
        "Vuốt lên/xuống để đổi trang: đồng hồ & thời tiết, bộ điều khiển nhạc (khi đang phát), lịch tháng kèm ngày âm",
        R.drawable.widget_preview_swipe, SwipeWidgetProvider::class.java);

    val isIphone: Boolean get() = this == ICLOCK || this == ICAL
    val hasMonthNav: Boolean get() = this == MONTH || this == ICAL

    val sizeText: String get() = "${cols}×${rows}"
}
