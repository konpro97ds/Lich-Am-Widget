"""
Sinh BỘ KIỂU WIDGET (layout + khai báo kích thước + ảnh mẫu) cho Lịch Âm Widget.

Chạy:  python scripts/generate_widget_pack.py

Kết quả:
  res/layout/widget_<key>.xml            layout của từng kiểu
  res/xml/widget_info_<key>.xml          khai báo kích thước (số ô) + ảnh mẫu khi ghim
  res/drawable-nodpi/widget_preview_<key>.png   ảnh mẫu (dùng khi ghim + trong thư viện kiểu widget của ứng dụng)
  res/drawable/bg_flip_tile.xml, bg_ticks_border.xml, bg_glass_panel.xml
  res/values/strings_widgets.xml         mô tả hiển thị trong màn chọn widget
"""
import os
import subprocess
import xml.dom.minidom as minidom

from PIL import Image, ImageDraw, ImageFilter, ImageFont

RES = "app/src/main/res"
for d in ("layout", "xml", "drawable", "drawable-nodpi", "values"):
    os.makedirs(f"{RES}/{d}", exist_ok=True)

A = 'xmlns:android="http://schemas.android.com/apk/res/android"'

# key, tên, số ô (cột, hàng), mô tả ngắn
TYPES = [
    ("flip", "Lật số & Phong cảnh", 4, 3, "Đồng hồ lật số lớn, ngày âm dương, thời tiết và hình nền theo thời tiết / lễ hội"),
    ("dual", "Mặt số đôi & AQI", 4, 2, "Hai ô kính: đồng hồ + ngày âm bên trái, thời tiết, AQI, UV, gió, mưa bên phải"),
    ("seconds", "Đồng hồ giây viền khắc", 4, 2, "Giờ : phút : giây chạy trong khung viền khắc vạch, kèm ngày âm"),
    ("stats", "Bảng thông số", 4, 2, "Đồng hồ, thời tiết và 4 thông số: pin, nhiệt độ pin, độ ẩm, gió"),
    ("lunar", "Ngày âm gọn", 2, 2, "Ô vuông hiển thị ngày âm lịch thật lớn, năm Can Chi và ngày lễ"),
    ("bar", "Thanh ngang", 4, 1, "Một dòng gọn: giờ, ngày âm dương và nhiệt độ"),
    ("month", "Lịch tháng lớn", 4, 4, "Lịch cả tháng, mỗi ô có ngày dương và ngày âm, tô sáng hôm nay"),
    ("flipfc", "Lật số & Dự báo 7 ngày", 4, 4, "Đồng hồ lật số, thời tiết và dự báo 7 ngày"),
    ("iclock", "Đồng hồ iPhone", 2, 2, "Ô vuông viền khắc vạch, số lớn gọn kiểu iPhone, thứ màu đỏ và ngày tháng"),
    ("ical", "Lịch tháng iPhone", 2, 2, "Lịch tháng gọn kiểu iPhone, tô đỏ hôm nay, kèm ngày âm và nút chuyển tháng"),
    ("swipe", "Widget vuốt: Đồng hồ · Nhạc · Lịch tháng", 4, 3, "Vuốt lên/xuống để đổi trang: đồng hồ & thời tiết, bộ điều khiển nhạc (khi đang phát), lịch tháng kèm ngày âm"),
]


def tv(i, text="", size=12, color="#FFFFFF", bold=False, lines=1, gravity=None, w="wrap_content", h="wrap_content",
       weight=None, extra="", italic=False):
    a = [f'android:id="@+id/{i}"', f'android:layout_width="{w}"', f'android:layout_height="{h}"']
    if weight is not None:
        a.append(f'android:layout_weight="{weight}"')
    a += [f'android:text="{text}"', f'android:textColor="{color}"', f'android:textSize="{size}sp"',
          'android:ellipsize="end"', f'android:maxLines="{lines}"', 'android:includeFontPadding="false"']
    if bold:
        a.append('android:textStyle="bold"')
    if italic:
        a.append('android:textStyle="italic"')
    if gravity:
        a.append(f'android:gravity="{gravity}"')
    if extra:
        a.append(extra)
    return "<TextView " + " ".join(a) + " />"


def clock(i, fmt, size_max=90, bg=None, w="0dp", h="match_parent", weight=1, color="#FFFFFF"):
    a = [f'android:id="@+id/{i}"', f'android:layout_width="{w}"', f'android:layout_height="{h}"',
         f'android:layout_weight="{weight}"', f'android:format12Hour="{fmt}"', f'android:format24Hour="{fmt}"',
         'android:gravity="center"', f'android:textColor="{color}"', 'android:textStyle="bold"',
         'android:includeFontPadding="false"', 'android:maxLines="1"', 'android:autoSizeTextType="uniform"',
         f'android:autoSizeMinTextSize="12sp"', f'android:autoSizeMaxTextSize="{size_max}sp"',
         'android:autoSizeStepGranularity="2sp"']
    if bg:
        a.append(f'android:background="@drawable/{bg}"')
    return "<TextClock " + " ".join(a) + " />"


def lin(children, orient="vertical", w="match_parent", h="match_parent", weight=None, pad=None, gravity=None,
        bg=None, margin=None, i=None):
    a = []
    if i:
        a.append(f'android:id="@+id/{i}"')
    a += [f'android:layout_width="{w}"', f'android:layout_height="{h}"', f'android:orientation="{orient}"']
    if weight is not None:
        a.append(f'android:layout_weight="{weight}"')
    if pad is not None:
        a.append(f'android:padding="{pad}dp"')
    if gravity:
        a.append(f'android:gravity="{gravity}"')
    if bg:
        a.append(f'android:background="@drawable/{bg}"')
    if margin is not None:
        a.append(f'android:layout_margin="{margin}dp"')
    return "<LinearLayout " + " ".join(a) + ">\n" + "\n".join(children) + "\n</LinearLayout>"


def space(w="6dp", h="6dp"):
    # RemoteViews không cho phép <Space>/<View> -> dùng FrameLayout rỗng làm khoảng đệm
    return f'<FrameLayout android:layout_width="{w}" android:layout_height="{h}" />'


def root(inner):
    return f'''<?xml version="1.0" encoding="utf-8"?>
<FrameLayout {A}
    android:id="@+id/widget_root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:padding="4dp">

    <ImageView android:id="@+id/iv_glass_bg" android:layout_width="match_parent" android:layout_height="match_parent" android:scaleType="fitXY" />

    <FrameLayout
        android:id="@+id/frame_clip"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:layout_margin="1dp"
        android:background="@drawable/bg_glass_clip_mask"
        android:backgroundTint="#00000000"
        android:clipToOutline="true">
        <ImageView android:id="@+id/iv_art" android:layout_width="match_parent" android:layout_height="match_parent" android:scaleType="fitXY" android:visibility="gone" />
    </FrameLayout>

{inner}
</FrameLayout>
'''


def fc_row():
    cols = [tv(f"fc_{k}", "T2\\n⛅\\n32°\\n24°", 10, lines=4, gravity="center", w="0dp", weight=1, h="match_parent") for k in range(7)]
    return lin(cols, "horizontal", h="wrap_content", gravity="center")


# ------------------------------------------------------------------ các layout
def layout_flip():
    return root(lin([
        tv("tv_greeting", "Chào buổi sáng", 12.5, bold=True),
        space(h="4dp"),
        lin([clock("tc_h", "HH", bg="bg_flip_tile"), space("8dp", "1dp"), clock("tc_m", "mm", bg="bg_flip_tile")],
            "horizontal", h="0dp", weight=1),
        space(h="6dp"),
        lin([
            lin([tv("tv_solar", "Thứ Hai, 07/12/2026", 12, bold=True), tv("tv_lunar", "Âm lịch", 11)], w="0dp", h="wrap_content", weight=1),
            lin([tv("tv_temp", "30°", 26, bold=True, gravity="end"), tv("tv_desc", "Mây rải rác", 11, gravity="end")],
                w="wrap_content", h="wrap_content", gravity="end"),
        ], "horizontal", h="wrap_content", gravity="center_vertical"),
        tv("tv_quote", "", 10.5, color="#E2E8F0", lines=2, italic=True, extra='android:visibility="gone"'),
    ], pad=12))


def layout_dual():
    left = lin([
        tv("tv_clock_date", "T2 07/12", 10.5, bold=True),
        clock("tc_clock", "HH:mm", size_max=60, w="match_parent", h="0dp", weight=1.2),
        tv("tv_solar", "Thứ Hai, 07/12/2026", 11, bold=True),
        tv("tv_lunar", "Âm lịch", 10.5),
        space(h="4dp"),
        '<ProgressBar android:id="@+id/pb_batt" style="?android:attr/progressBarStyleHorizontal" android:layout_width="match_parent" android:layout_height="5dp" android:max="100" android:progress="80" />',
        tv("tv_batt", "Pin 80%", 10),
    ], w="0dp", weight=1, pad=8, bg="bg_glass_panel", margin=3)
    right = lin([
        lin([tv("tv_city", "TP. Hồ Chí Minh", 10, w="0dp", weight=1), ], "horizontal", h="wrap_content"),
        lin([tv("tv_temp", "30°C", 30, bold=True, w="0dp", weight=1), tv("tv_emoji", "⛅", 26)], "horizontal", h="wrap_content", gravity="center_vertical"),
        tv("tv_desc", "Mây rải rác", 11, bold=True),
        space(h="3dp"),
        lin([tv("tv_aqi", "AQI --", 10, w="0dp", weight=1), tv("tv_uv", "UV --", 10, w="0dp", weight=1)], "horizontal", h="wrap_content"),
        lin([tv("tv_wind", "Gió --", 10, w="0dp", weight=1), tv("tv_rain", "Mưa --", 10, w="0dp", weight=1)], "horizontal", h="wrap_content"),
    ], w="0dp", weight=1, pad=8, bg="bg_glass_panel", margin=3, gravity="center_vertical")
    return root(lin([left, right], "horizontal", pad=6))


def layout_seconds():
    inner = lin([
        tv("tv_clock_date", "T2 07/12", 10.5, bold=True, gravity="center", w="match_parent"),
        clock("tc_sec", "HH:mm:ss", size_max=64, w="match_parent", h="0dp", weight=1),
        tv("tv_solar", "Thứ Hai, 07/12/2026", 11, bold=True, gravity="center", w="match_parent"),
        tv("tv_lunar", "Âm lịch", 10.5, gravity="center", w="match_parent"),
    ], pad=10, bg="bg_ticks_border", margin=10)
    return root(inner)


def layout_stats():
    top = lin([
        lin([tv("tv_clock_date", "T2 07/12", 10, bold=True), clock("tc_clock", "HH:mm", size_max=46, w="match_parent", h="0dp", weight=1),
             tv("tv_solar", "Thứ Hai, 07/12/2026", 10.5, bold=True), tv("tv_lunar", "Âm lịch", 10)],
            w="0dp", weight=1.1),
        lin([tv("tv_temp", "30°", 28, bold=True, gravity="end", w="match_parent"),
             tv("tv_desc", "Mây rải rác", 10.5, gravity="end", w="match_parent"),
             tv("tv_range", "↑32° ↓25°", 10, gravity="end", w="match_parent")], w="0dp", weight=0.9, gravity="center_vertical"),
    ], "horizontal", h="0dp", weight=1.15)
    tiles = [lin([tv(f"tv_stat_{k}_v", "--", 13, bold=True, gravity="center", w="match_parent"),
                  tv(f"tv_stat_{k}_l", "", 9, gravity="center", w="match_parent")],
                 w="0dp", weight=1, gravity="center", pad=3, bg="bg_glass_panel", margin=2) for k in range(4)]
    return root(lin([top, lin(tiles, "horizontal", h="0dp", weight=0.8)], pad=10))


def layout_lunar():
    return root(lin([
        tv("tv_solar", "T2 07/12", 11, bold=True, gravity="center", w="match_parent"),
        tv("tv_lunar_day", "29", 54, bold=True, gravity="center", w="match_parent", h="0dp", weight=1,
           extra='android:autoSizeTextType="uniform" android:autoSizeMinTextSize="20sp" android:autoSizeMaxTextSize="70sp"'),
        tv("tv_lunar_month", "Tháng 10 Âm lịch", 11, gravity="center", w="match_parent"),
        tv("tv_canchi", "Năm Bính Ngọ", 10.5, gravity="center", w="match_parent"),
        tv("tv_holiday", "", 10, gravity="center", w="match_parent", lines=2),
    ], pad=10, gravity="center"))


def layout_bar():
    return root(lin([
        clock("tc_clock", "HH:mm", size_max=36, w="wrap_content", h="match_parent", weight=0, bg=None),
        space("10dp", "1dp"),
        lin([tv("tv_solar", "Thứ Hai, 07/12/2026", 11, bold=True), tv("tv_lunar", "Âm lịch", 10)], w="0dp", weight=1, gravity="center_vertical"),
        tv("tv_emoji", "⛅", 20),
        tv("tv_temp", "30°", 20, bold=True),
    ], "horizontal", pad=8, gravity="center_vertical"))


def layout_month():
    head = lin([tv("tv_month_title", "Tháng 12 / 2026", 14, bold=True, w="0dp", weight=1),
                tv("tv_month_lunar", "", 11, gravity="end")], "horizontal", h="wrap_content")
    wk = lin([tv(f"wk_{k}", ["T2", "T3", "T4", "T5", "T6", "T7", "CN"][k], 10, bold=True, gravity="center", w="0dp", weight=1)
              for k in range(7)], "horizontal", h="wrap_content")
    rows = []
    for r in range(6):
        cells = [tv(f"cell_{r*7+c}", "1", 12, gravity="center", w="0dp", weight=1, h="match_parent", lines=2,
                    extra='android:lineSpacingMultiplier="0.9"') for c in range(7)]
        rows.append(lin(cells, "horizontal", h="0dp", weight=1))
    return root(lin([head, space(h="4dp"), wk] + rows, pad=10))


def layout_flipfc():
    return root(lin([
        tv("tv_greeting", "Chào buổi sáng", 12, bold=True),
        space(h="3dp"),
        lin([clock("tc_h", "HH", bg="bg_flip_tile"), space("8dp", "1dp"), clock("tc_m", "mm", bg="bg_flip_tile")],
            "horizontal", h="0dp", weight=1.2),
        space(h="5dp"),
        lin([
            lin([tv("tv_solar", "Thứ Hai, 07/12/2026", 11.5, bold=True), tv("tv_lunar", "Âm lịch", 10.5)], w="0dp", weight=1),
            lin([tv("tv_temp", "30°", 24, bold=True, gravity="end"), tv("tv_desc", "Mây rải rác", 10.5, gravity="end")], w="wrap_content", h="wrap_content", gravity="end"),
        ], "horizontal", h="wrap_content", gravity="center_vertical"),
        space(h="5dp"),
        lin([fc_row()], h="wrap_content", pad=4, bg="bg_glass_panel"),
        tv("tv_quote", "", 10.5, color="#E2E8F0", lines=2, italic=True, extra='android:visibility="gone"'),
    ], pad=10))


def refresh_btn(extra=""):
    return tv("tv_refresh", "↻", 15, bold=True, gravity="center", extra='android:padding="6dp" ' + extra)


def nav_btn(i, label, size=16):
    return tv(i, label, size, bold=True, gravity="center", extra='android:paddingHorizontal="8dp" android:paddingVertical="4dp"')


def layout_flip():
    return root(lin([
        lin([tv("tv_greeting", "Chào buổi sáng", 12.5, bold=True, lines=2, w="0dp", weight=1), refresh_btn()],
            "horizontal", h="wrap_content", gravity="center_vertical"),
        space(h="4dp"),
        lin([clock("tc_h", "HH", bg="bg_flip_tile"), space("8dp", "1dp"), clock("tc_m", "mm", bg="bg_flip_tile")],
            "horizontal", h="0dp", weight=1),
        space(h="6dp"),
        lin([
            lin([tv("tv_solar", "Thứ Hai, 07/12/2026", 12, bold=True, lines=2), tv("tv_lunar", "Âm lịch", 11, lines=2)], w="0dp", h="wrap_content", weight=1),
            lin([tv("tv_temp", "30°", 26, bold=True, gravity="end"), tv("tv_desc", "Mây rải rác", 11, gravity="end")],
                w="wrap_content", h="wrap_content", gravity="end"),
        ], "horizontal", h="wrap_content", gravity="center_vertical"),
        tv("tv_quote", "", 10.5, color="#E2E8F0", lines=2, italic=True, extra='android:visibility="gone"'),
    ], pad=12))


def layout_flipfc():
    return root(lin([
        lin([tv("tv_greeting", "Chào buổi sáng", 12, bold=True, lines=2, w="0dp", weight=1), refresh_btn()],
            "horizontal", h="wrap_content", gravity="center_vertical"),
        space(h="3dp"),
        lin([clock("tc_h", "HH", bg="bg_flip_tile"), space("8dp", "1dp"), clock("tc_m", "mm", bg="bg_flip_tile")],
            "horizontal", h="0dp", weight=1.2),
        space(h="5dp"),
        lin([
            lin([tv("tv_solar", "Thứ Hai, 07/12/2026", 11.5, bold=True, lines=2), tv("tv_lunar", "Âm lịch", 10.5, lines=2)], w="0dp", weight=1),
            lin([tv("tv_temp", "30°", 24, bold=True, gravity="end"), tv("tv_desc", "Mây rải rác", 10.5, gravity="end")], w="wrap_content", h="wrap_content", gravity="end"),
        ], "horizontal", h="wrap_content", gravity="center_vertical"),
        space(h="5dp"),
        lin([fc_row()], h="wrap_content", pad=4, bg="bg_glass_panel"),
        tv("tv_quote", "", 10.5, color="#E2E8F0", lines=2, italic=True, extra='android:visibility="gone"'),
    ], pad=10))


def layout_dual():
    left = lin([
        tv("tv_clock_date", "T2 07/12", 10.5, bold=True),
        clock("tc_clock", "HH:mm", size_max=60, w="match_parent", h="0dp", weight=1.2),
        tv("tv_solar", "Thứ Hai, 07/12/2026", 11, bold=True, lines=2),
        tv("tv_lunar", "Âm lịch", 10.5, lines=2),
        space(h="4dp"),
        '<ProgressBar android:id="@+id/pb_batt" style="?android:attr/progressBarStyleHorizontal" android:layout_width="match_parent" android:layout_height="5dp" android:max="100" android:progress="80" />',
        tv("tv_batt", "Pin 80%", 10),
    ], w="0dp", weight=1, pad=8, bg="bg_glass_panel", margin=3)
    right = lin([
        lin([tv("tv_city", "TP. Hồ Chí Minh", 10, w="0dp", weight=1), refresh_btn()], "horizontal", h="wrap_content", gravity="center_vertical"),
        lin([tv("tv_temp", "30°C", 30, bold=True, w="0dp", weight=1), tv("tv_emoji", "⛅", 26)], "horizontal", h="wrap_content", gravity="center_vertical"),
        tv("tv_desc", "Mây rải rác", 11, bold=True),
        space(h="3dp"),
        lin([tv("tv_aqi", "AQI --", 10, w="0dp", weight=1), tv("tv_uv", "UV --", 10, w="0dp", weight=1)], "horizontal", h="wrap_content"),
        lin([tv("tv_wind", "Gió --", 10, w="0dp", weight=1), tv("tv_rain", "Mưa --", 10, w="0dp", weight=1)], "horizontal", h="wrap_content"),
    ], w="0dp", weight=1, pad=8, bg="bg_glass_panel", margin=3, gravity="center_vertical")
    return root(lin([left, right], "horizontal", pad=6))


def layout_stats():
    top = lin([
        lin([tv("tv_clock_date", "T2 07/12", 10, bold=True), clock("tc_clock", "HH:mm", size_max=46, w="match_parent", h="0dp", weight=1),
             tv("tv_solar", "Thứ Hai, 07/12/2026", 10.5, bold=True, lines=2), tv("tv_lunar", "Âm lịch", 10, lines=2)],
            w="0dp", weight=1.1),
        lin([refresh_btn(), tv("tv_temp", "30°", 28, bold=True, gravity="end", w="match_parent"),
             tv("tv_desc", "Mây rải rác", 10.5, gravity="end", w="match_parent"),
             tv("tv_range", "↑32° ↓25°", 10, gravity="end", w="match_parent")], w="0dp", weight=0.9, gravity="end"),
    ], "horizontal", h="0dp", weight=1.15)
    tiles = [lin([tv(f"tv_stat_{k}_v", "--", 13, bold=True, gravity="center", w="match_parent"),
                  tv(f"tv_stat_{k}_l", "", 9, gravity="center", w="match_parent")],
                 w="0dp", weight=1, gravity="center", pad=3, bg="bg_glass_panel", margin=2) for k in range(4)]
    return root(lin([top, lin(tiles, "horizontal", h="0dp", weight=0.8)], pad=10))


def layout_bar():
    return root(lin([
        clock("tc_clock", "HH:mm", size_max=36, w="wrap_content", h="match_parent", weight=0, bg=None),
        space("10dp", "1dp"),
        lin([tv("tv_solar", "Thứ Hai, 07/12/2026", 11, bold=True), tv("tv_lunar", "Âm lịch", 10)], w="0dp", weight=1, gravity="center_vertical"),
        tv("tv_emoji", "⛅", 20),
        tv("tv_temp", "30°", 20, bold=True),
        refresh_btn(),
    ], "horizontal", pad=8, gravity="center_vertical"))


def layout_month():
    head = lin([tv("tv_month_title", "Tháng 12 / 2026", 14, bold=True, w="0dp", weight=1),
                tv("tv_month_lunar", "", 11, gravity="end"),
                nav_btn("btn_prev", "‹", 20), nav_btn("btn_today", "Nay", 11), nav_btn("btn_next", "›", 20)],
               "horizontal", h="wrap_content", gravity="center_vertical")
    wk = lin([tv(f"wk_{k}", ["T2", "T3", "T4", "T5", "T6", "T7", "CN"][k], 10, bold=True, gravity="center", w="0dp", weight=1)
              for k in range(7)], "horizontal", h="wrap_content")
    rows = []
    for r in range(6):
        cells = [tv(f"cell_{r*7+c}", "1", 12, gravity="center", w="0dp", weight=1, h="match_parent", lines=2,
                    extra='android:lineSpacingMultiplier="0.9"') for c in range(7)]
        rows.append(lin(cells, "horizontal", h="0dp", weight=1))
    return root(lin([head, space(h="2dp"), wk] + rows, pad=10))


def layout_iclock():
    analog = ('<AnalogClock android:id="@+id/ac_ticks" android:layout_width="match_parent" android:layout_height="match_parent" '
              'android:dial="@drawable/iclock_dial" android:hand_hour="@drawable/iclock_hand_none" '
              'android:hand_minute="@drawable/iclock_hand_none" android:hand_second="@drawable/iclock_hand_sec" />')
    texts = lin([
        tv("tv_iwd", "Thứ Tư", 15, color="#FF3B30", bold=True, gravity="center", w="match_parent",
           extra='android:fontFamily="sans-serif-condensed"'),
        '<TextClock android:id="@+id/tc_clock" android:layout_width="match_parent" android:layout_height="0dp" android:layout_weight="1" '
        'android:format12Hour="HH:mm" android:format24Hour="HH:mm" android:gravity="center" android:textColor="#FFFFFF" '
        'android:textStyle="bold" android:fontFamily="sans-serif-condensed" android:includeFontPadding="false" android:maxLines="1" '
        'android:autoSizeTextType="uniform" android:autoSizeMinTextSize="16sp" android:autoSizeMaxTextSize="84sp" android:autoSizeStepGranularity="2sp" />',
        tv("tv_idate", "26 . 8", 15, bold=True, gravity="center", w="match_parent", extra='android:fontFamily="sans-serif-condensed"'),
    ], pad=24, gravity="center")
    return root('<FrameLayout android:layout_width="match_parent" android:layout_height="match_parent" android:layout_margin="6dp">\n'
                + analog + "\n" + texts + "\n</FrameLayout>")


def layout_ical():
    head = lin([tv("tv_month_title", "THÁNG 12", 14, color="#FF3B30", bold=True, w="0dp", weight=1),
                nav_btn("btn_prev", "‹", 18), nav_btn("btn_next", "›", 18)],
               "horizontal", h="wrap_content", gravity="center_vertical")
    wk = lin([tv(f"wk_{k}", ["T2", "T3", "T4", "T5", "T6", "T7", "CN"][k], 9, bold=True, gravity="center", w="0dp", weight=1)
              for k in range(7)], "horizontal", h="wrap_content")
    rows = []
    for r in range(6):
        cells = [tv(f"cell_{r*7+c}", "1", 9.5, gravity="center", w="0dp", weight=1, h="match_parent", lines=2,
                    extra='android:lineSpacingMultiplier="0.85"') for c in range(7)]
        rows.append(lin(cells, "horizontal", h="0dp", weight=1))
    return root(lin([head, wk] + rows, pad=9))


def music_row():
    row = lin([
        tv("tv_music", "♪", 10, lines=1, w="wrap_content", gravity="end", extra='android:maxWidth="160dp"'),
        lin([nav_btn("btn_music_prev", "⏮", 14), nav_btn("btn_music_play", "▶", 14), nav_btn("btn_music_next", "⏭", 14)],
            "horizontal", w="wrap_content", h="wrap_content", gravity="end"),
    ], w="wrap_content", h="wrap_content", i="row_music", gravity="end")
    return row.replace("<LinearLayout ", '<LinearLayout android:visibility="gone" ', 1)


def layout_flip():
    return root(lin([
        lin([tv("tv_greeting", "Chào buổi sáng", 12.5, bold=True, lines=2, w="0dp", weight=1), refresh_btn()],
            "horizontal", h="wrap_content", gravity="center_vertical"),
        space(h="4dp"),
        lin([clock("tc_h", "HH", bg="bg_flip_tile"), space("8dp", "1dp"), clock("tc_m", "mm", bg="bg_flip_tile")],
            "horizontal", h="0dp", weight=1),
        space(h="6dp"),
        lin([
            lin([tv("tv_solar", "Thứ Hai, 07/12/2026", 12, bold=True, lines=2), tv("tv_lunar", "Âm lịch", 11, lines=2)], w="0dp", h="wrap_content", weight=1),
            lin([tv("tv_temp", "30°", 26, bold=True, gravity="end"), tv("tv_desc", "Mây rải rác", 11, gravity="end"), music_row()],
                w="wrap_content", h="wrap_content", gravity="end"),
        ], "horizontal", h="wrap_content", gravity="center_vertical"),
        tv("tv_quote", "", 10.5, color="#E2E8F0", lines=2, italic=True, extra='android:visibility="gone"'),
    ], pad=12))


def layout_dual():
    left = lin([
        tv("tv_clock_date", "T2 07/12", 10.5, bold=True),
        clock("tc_clock", "HH:mm", size_max=60, w="match_parent", h="0dp", weight=1.2),
        tv("tv_solar", "Thứ Hai, 07/12/2026", 11, bold=True, lines=2),
        tv("tv_lunar", "Âm lịch", 10.5, lines=2),
        space(h="4dp"),
        '<ProgressBar android:id="@+id/pb_batt" style="?android:attr/progressBarStyleHorizontal" android:layout_width="match_parent" android:layout_height="5dp" android:max="100" android:progress="80" />',
        tv("tv_batt", "Pin 80%", 10),
    ], w="0dp", weight=1, pad=8, bg="bg_glass_panel", margin=3)
    right = lin([
        lin([tv("tv_city", "TP. Hồ Chí Minh", 10, w="0dp", weight=1), refresh_btn()], "horizontal", h="wrap_content", gravity="center_vertical"),
        lin([tv("tv_temp", "30°C", 30, bold=True, w="0dp", weight=1), tv("tv_emoji", "⛅", 26)], "horizontal", h="wrap_content", gravity="center_vertical"),
        tv("tv_desc", "Mây rải rác", 11, bold=True),
        music_row(),
        space(h="3dp"),
        lin([tv("tv_aqi", "AQI --", 10, w="0dp", weight=1), tv("tv_uv", "UV --", 10, w="0dp", weight=1)], "horizontal", h="wrap_content"),
        lin([tv("tv_wind", "Gió --", 10, w="0dp", weight=1), tv("tv_rain", "Mưa --", 10, w="0dp", weight=1)], "horizontal", h="wrap_content"),
    ], w="0dp", weight=1, pad=8, bg="bg_glass_panel", margin=3, gravity="center_vertical")
    return root(lin([left, right], "horizontal", pad=6))


def layout_music():
    return root(lin([
        tv("tv_music_app", "Nhạc đang phát", 11, gravity="center", w="match_parent"),
        tv("tv_music_title", "Chưa có nhạc đang phát", 18, bold=True, gravity="center", w="match_parent", lines=2, h="0dp", weight=1),
        tv("tv_music_artist", "", 12, gravity="center", w="match_parent", lines=1),
        space(h="8dp"),
        lin([nav_btn("btn_music_prev", "⏮", 26), nav_btn("btn_music_play", "▶", 30), nav_btn("btn_music_next", "⏭", 26)],
            "horizontal", h="wrap_content", gravity="center"),
    ], pad=14, gravity="center"))


def layout_swipe():
    return f'''<?xml version="1.0" encoding="utf-8"?>
<FrameLayout {A}
    android:id="@+id/widget_root"
    android:layout_width="match_parent"
    android:layout_height="match_parent">
    <!-- StackView: vuốt lên / xuống để đổi trang (đồng hồ, nhạc, lịch tháng) -->
    <StackView
        android:id="@+id/stack"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:loopViews="true"
        android:animateFirstView="false" />
    <TextView
        android:id="@+id/empty"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:gravity="center"
        android:text="Đang tải..."
        android:textColor="#FFFFFF" />
</FrameLayout>
'''


LAYOUTS = {"flip": layout_flip, "dual": layout_dual, "seconds": layout_seconds, "stats": layout_stats,
           "lunar": layout_lunar, "bar": layout_bar, "month": layout_month, "flipfc": layout_flipfc,
           "iclock": layout_iclock, "ical": layout_ical, "swipe": layout_swipe}


def write(path, text):
    open(path, "w", encoding="utf-8").write(text)
    if path.endswith(".xml"):
        minidom.parse(path)


def drawables():
    write(f"{RES}/drawable/bg_flip_tile.xml", f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Ô số kiểu đồng hồ lật: nền tối bo góc + vạch chia đôi ở giữa -->
<layer-list {A}>
    <item>
        <shape android:shape="rectangle">
            <gradient android:angle="270" android:startColor="#FF343A4D" android:endColor="#FF1B1F2C" />
            <corners android:radius="14dp" />
            <stroke android:width="1dp" android:color="#33FFFFFF" />
        </shape>
    </item>
    <item android:gravity="center_vertical" android:height="2dp" android:left="2dp" android:right="2dp">
        <shape android:shape="rectangle"><solid android:color="#99000000" /></shape>
    </item>
</layer-list>
''')
    write(f"{RES}/drawable/bg_ticks_border.xml", f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Viền khắc vạch: khung ngoài mảnh + hàng vạch nét đứt bên trong -->
<layer-list {A}>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#14FFFFFF" />
            <corners android:radius="22dp" />
            <stroke android:width="1dp" android:color="#66FFFFFF" />
        </shape>
    </item>
    <item android:left="5dp" android:top="5dp" android:right="5dp" android:bottom="5dp">
        <shape android:shape="rectangle">
            <corners android:radius="18dp" />
            <stroke android:width="3dp" android:color="#88FFFFFF" android:dashWidth="1.5dp" android:dashGap="5dp" />
        </shape>
    </item>
</layer-list>
''')
    write(f"{RES}/drawable/bg_iphone_ticks.xml", f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Viền vạch khắc quanh ô vuông kiểu iPhone: vạch dài + vạch ngắn xen kẽ -->
<layer-list {A}>
    <item android:left="1dp" android:top="1dp" android:right="1dp" android:bottom="1dp">
        <shape android:shape="rectangle">
            <corners android:radius="26dp" />
            <stroke android:width="5dp" android:color="#CCFFFFFF" android:dashWidth="1.6dp" android:dashGap="7dp" />
        </shape>
    </item>
    <item android:left="7dp" android:top="7dp" android:right="7dp" android:bottom="7dp">
        <shape android:shape="rectangle">
            <corners android:radius="20dp" />
            <stroke android:width="2.5dp" android:color="#88FFFFFF" android:dashWidth="1.4dp" android:dashGap="7dp" />
        </shape>
    </item>
</layer-list>
''')
    write(f"{RES}/drawable/bg_today_red.xml", f'''<?xml version="1.0" encoding="utf-8"?>
<shape {A} android:shape="oval">
    <solid android:color="#FFE0242B" />
</shape>
''')
    write(f"{RES}/drawable/bg_glass_panel.xml", f'''<?xml version="1.0" encoding="utf-8"?>
<shape {A} android:shape="rectangle">
    <gradient android:angle="270" android:startColor="#33FFFFFF" android:endColor="#14FFFFFF" />
    <corners android:radius="18dp" />
    <stroke android:width="1dp" android:color="#40FFFFFF" />
</shape>
''')


CELL_W = {1: 110, 2: 110, 3: 180, 4: 250}


def info_xmls():
    strings = ['<?xml version="1.0" encoding="utf-8"?>\n<resources>']
    for key, name, cols, rows, desc in TYPES:
        minw = {2: 110, 4: 250}[cols]
        minh = {1: 50, 2: 110, 3: 180, 4: 250}[rows]
        esc = lambda t: t.replace("&", "&amp;")
        strings.append(f'    <string name="widget_desc_{key}">{esc(name)} · {cols}×{rows} — {esc(desc)}</string>')
        write(f"{RES}/xml/widget_info_{key}.xml", f'''<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider {A}
    android:initialLayout="@layout/widget_{key}"
    android:previewImage="@drawable/widget_preview_{key}"
    android:previewLayout="@layout/widget_{key}"
    android:description="@string/widget_desc_{key}"
    android:minWidth="{minw}dp"
    android:minHeight="{minh}dp"
    android:minResizeWidth="{minw}dp"
    android:minResizeHeight="{minh}dp"
    android:targetCellWidth="{cols}"
    android:targetCellHeight="{rows}"
    android:updatePeriodMillis="1800000"
    android:widgetCategory="home_screen"
    android:resizeMode="horizontal|vertical" />
''')
    strings.append('    <string name="widget_desc_main">Lịch Âm &amp; Thời tiết · 4×3 — Giờ, ngày âm dương, thời tiết, lễ hội, cảnh Tết và hiệu ứng thời tiết</string>')
    strings.append("</resources>\n")
    write(f"{RES}/values/strings_widgets.xml", "\n".join(strings))


# ------------------------------------------------------------------ ảnh mẫu
def font(bold, size):
    name = "DejaVu Sans:bold" if bold else "DejaVu Sans"
    path = subprocess.check_output(["fc-match", "-f", "%{file}", name], text=True)
    return ImageFont.truetype(path, size)


def wallpaper(w, h):
    img = Image.new("RGB", (w, h))
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = (x / w * 0.5 + y / h * 0.5)
            px[x, y] = (int(88 + 110 * t), int(62 + 100 * t), int(150 + 80 * t))
    blobs = Image.new("RGB", (w, h), (0, 0, 0))
    d = ImageDraw.Draw(blobs)
    d.ellipse((-w * 0.2, -h * 0.4, w * 0.5, h * 0.6), fill=(70, 50, 120))
    d.ellipse((w * 0.5, h * 0.3, w * 1.2, h * 1.3), fill=(110, 90, 190))
    blobs = blobs.filter(ImageFilter.GaussianBlur(w * 0.12))
    return Image.blend(img, Image.eval(blobs, lambda v: v), 0.35)


def glass(draw_img, box, radius=26, alpha=70):
    overlay = Image.new("RGBA", draw_img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)
    d.rounded_rectangle(box, radius=radius, fill=(255, 255, 255, alpha), outline=(255, 255, 255, 150), width=2)
    x0, y0, x1, y1 = box
    d.rounded_rectangle((x0 + 4, y0 + 4, x1 - 4, y0 + (y1 - y0) * 0.30), radius=radius - 4, fill=(255, 255, 255, 14))
    draw_img.alpha_composite(overlay)


class Blend:
    """ImageDraw trên ảnh RGBA không tự trộn alpha -> vẽ mỗi nét lên lớp riêng rồi composite."""
    def __init__(self, img):
        self.img = img
        self._scratch = ImageDraw.Draw(Image.new("RGBA", (4, 4)))

    def _wrap(name):
        def f(self, *a, **k):
            layer = Image.new("RGBA", self.img.size, (0, 0, 0, 0))
            getattr(ImageDraw.Draw(layer), name)(*a, **k)
            self.img.alpha_composite(layer)
        return f

    rounded_rectangle = _wrap("rounded_rectangle")
    ellipse = _wrap("ellipse")
    line = _wrap("line")
    text = _wrap("text")
    arc = _wrap("arc")
    polygon = _wrap("polygon")

    def textbbox(self, *a, **k):
        return self._scratch.textbbox(*a, **k)


def center_text(d, cx, cy, text, fnt, fill=(255, 255, 255, 255)):
    bb = d.textbbox((0, 0), text, font=fnt)
    d.text((cx - (bb[0] + bb[2]) / 2, cy - (bb[1] + bb[3]) / 2), text, font=fnt, fill=fill)


def sun(d, cx, cy, r):
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(255, 205, 70, 255))
    d.ellipse((cx - r * 0.2, cy + r * 0.1, cx + r * 1.4, cy + r * 1.1), fill=(245, 245, 250, 255))


def flip_tiles(d, x0, y0, x1, y1, a="10", b="21"):
    mid = (x0 + x1) / 2
    for (l, r_, t) in ((x0, mid - 6, a), (mid + 6, x1, b)):
        d.rounded_rectangle((l, y0, r_, y1), radius=16, fill=(38, 42, 58, 255), outline=(255, 255, 255, 70), width=1)
        d.line((l + 3, (y0 + y1) / 2, r_ - 3, (y0 + y1) / 2), fill=(0, 0, 0, 200), width=3)
        center_text(d, (l + r_) / 2, (y0 + y1) / 2 - 2, t, font(True, int((y1 - y0) * 0.62)))


def make_preview(key, cols, rows):
    w = 320 if cols == 2 else 640
    h = 150 * rows - 10 * (rows - 1)
    pad = 22
    img = wallpaper(w + 2 * pad, h + 2 * pad).convert("RGBA")
    box = (pad, pad, pad + w, pad + h)
    glass(img, box, radius=34, alpha=64)
    d = Blend(img)
    x0, y0, x1, y1 = box
    f_s, f_m, f_b = font(False, 17), font(True, 19), font(True, 28)
    white = (255, 255, 255, 255)
    soft = (235, 230, 250, 230)
    if key == "flip":
        d.text((x0 + 22, y0 + 16), "Chào buổi sáng · T2 07/12", font=f_m, fill=white)
        flip_tiles(d, x0 + 22, y0 + 50, x1 - 22, y1 - 100)
        d.text((x0 + 22, y1 - 80), "Thứ Hai, 07/12/2026", font=f_m, fill=white)
        d.text((x0 + 22, y1 - 52), "Âm lịch 29/10 · Năm Bính Ngọ", font=f_s, fill=soft)
        d.text((x1 - 120, y1 - 86), "30°", font=font(True, 40), fill=white)
        d.text((x1 - 150, y1 - 38), "Mây rải rác", font=f_s, fill=soft)
    elif key == "dual":
        mid = (x0 + x1) / 2
        for (a, b) in ((x0 + 10, mid - 5), (mid + 5, x1 - 10)):
            d.rounded_rectangle((a, y0 + 10, b, y1 - 10), radius=24, fill=(255, 255, 255, 40), outline=(255, 255, 255, 90), width=1)
        center_text(d, (x0 + mid) / 2, y0 + 70, "10:21", font(True, 64))
        d.text((x0 + 26, y0 + 118), "Thứ Hai, 07/12/2026", font=f_s, fill=white)
        d.text((x0 + 26, y0 + 142), "Âm lịch 29/10 · Bính Ngọ", font=f_s, fill=soft)
        d.rounded_rectangle((x0 + 26, y1 - 32, mid - 22, y1 - 24), radius=4, fill=(255, 255, 255, 80))
        d.rounded_rectangle((x0 + 26, y1 - 32, x0 + 26 + (mid - 48 - x0) * 0.8, y1 - 24), radius=4, fill=(120, 230, 150, 255))
        d.text((mid + 24, y0 + 22), "TP. Hồ Chí Minh", font=f_s, fill=soft)
        d.text((mid + 24, y0 + 44), "30°C", font=font(True, 46), fill=white)
        sun(d, x1 - 70, y0 + 78, 22)
        d.text((mid + 24, y0 + 102), "Mây rải rác", font=f_m, fill=white)
        d.text((mid + 24, y0 + 134), "AQI 80      UV 6,5", font=f_s, fill=soft)
        d.text((mid + 24, y0 + 158), "Gió 5 km/h  Mưa 24%", font=f_s, fill=soft)
    elif key == "seconds":
        d.rounded_rectangle((x0 + 16, y0 + 14, x1 - 16, y1 - 14), radius=38, outline=(255, 255, 255, 120), width=2)
        d.rounded_rectangle((x0 + 24, y0 + 22, x1 - 24, y1 - 22), radius=32, outline=(255, 255, 255, 190), width=4)
        center_text(d, (x0 + x1) / 2, y0 + 70, "10:21:44", font(True, 74))
        center_text(d, (x0 + x1) / 2, y1 - 52, "Thứ Hai, 07/12/2026", f_m)
        center_text(d, (x0 + x1) / 2, y1 - 30, "Âm lịch 29/10 · Bính Ngọ", f_s, soft)
    elif key == "stats":
        center_text(d, x0 + 130, y0 + 50, "10:21", font(True, 58))
        d.text((x0 + 24, y0 + 88), "Thứ Hai, 07/12/2026", font=f_s, fill=white)
        d.text((x1 - 130, y0 + 20), "30°", font=font(True, 44), fill=white)
        d.text((x1 - 150, y0 + 72), "Mây rải rác", font=f_s, fill=soft)
        tw = (w - 40) / 4
        for k, (v, l) in enumerate((("81%", "Pin"), ("36.3°C", "Nhiệt pin"), ("75%", "Độ ẩm"), ("5 km/h", "Gió"))):
            a = x0 + 16 + k * tw
            d.rounded_rectangle((a, y1 - 62, a + tw - 8, y1 - 14), radius=14, fill=(255, 255, 255, 46), outline=(255, 255, 255, 90))
            center_text(d, a + (tw - 8) / 2, y1 - 44, v, f_m)
            center_text(d, a + (tw - 8) / 2, y1 - 24, l, font(False, 12), soft)
    elif key == "lunar":
        center_text(d, (x0 + x1) / 2, y0 + 30, "T2 07/12", f_m)
        center_text(d, (x0 + x1) / 2, y0 + 118, "29", font(True, 110), (255, 213, 79, 255))
        center_text(d, (x0 + x1) / 2, y1 - 54, "Tháng 10 Âm lịch", f_s)
        center_text(d, (x0 + x1) / 2, y1 - 30, "Năm Bính Ngọ", f_s, soft)
    elif key == "bar":
        d.text((x0 + 20, y0 + 38), "10:21", font=font(True, 60), fill=white)
        d.text((x0 + 220, y0 + 36), "Thứ Hai, 07/12/2026", font=f_m, fill=white)
        d.text((x0 + 220, y0 + 68), "Âm lịch 29/10 · Bính Ngọ", font=f_s, fill=soft)
        sun(d, x1 - 130, y0 + 66, 18)
        d.text((x1 - 90, y0 + 46), "30°", font=font(True, 36), fill=white)
    elif key == "month":
        d.text((x0 + 22, y0 + 14), "Tháng 12 / 2026", font=f_b, fill=white)
        cw = (w - 36) / 7
        for c, name in enumerate(["T2", "T3", "T4", "T5", "T6", "T7", "CN"]):
            center_text(d, x0 + 18 + cw * (c + 0.5), y0 + 74, name, font(True, 15), (255, 120, 120, 255) if c == 6 else soft)
        rh = (h - 110) / 6
        for r in range(6):
            for c in range(7):
                n = r * 7 + c - 1
                if 1 <= n <= 31:
                    cx, cy = x0 + 18 + cw * (c + 0.5), y0 + 100 + rh * (r + 0.5)
                    if n == 7:
                        d.rounded_rectangle((cx - cw * 0.42, cy - rh * 0.45, cx + cw * 0.42, cy + rh * 0.45), radius=14, fill=(255, 255, 255, 80))
                    center_text(d, cx, cy - 8, str(n), f_m, (255, 120, 120, 255) if c == 6 else white)
                    center_text(d, cx, cy + 14, str((n + 21) % 30 + 1), font(False, 11), soft)
    elif key == "iclock":
        d.rounded_rectangle((x0 + 4, y0 + 4, x1 - 4, y1 - 4), radius=44, fill=(28, 28, 32, 235), outline=(255, 255, 255, 40), width=1)
        import math as _m
        for k in range(60):
            a = _m.radians(k * 6)
            # vạch quanh viền
            cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
            rr = min(x1 - x0, y1 - y0) / 2 - 14
            px, py = cx + _m.sin(a) * rr * 1.06, cy - _m.cos(a) * rr * 1.06
            qx, qy = cx + _m.sin(a) * (rr - (9 if k % 5 == 0 else 5)) * 1.06, cy - _m.cos(a) * (rr - (9 if k % 5 == 0 else 5)) * 1.06
            d.line((px, py, qx, qy), fill=(255, 255, 255, 200 if k % 5 == 0 else 120), width=3 if k % 5 == 0 else 2)
        center_text(d, (x0 + x1) / 2, y0 + 62, "Thứ Tư", font(True, 24), (255, 59, 48, 255))
        center_text(d, (x0 + x1) / 2, (y0 + y1) / 2 + 6, "10:59", font(True, 78))
        center_text(d, (x0 + x1) / 2, y1 - 52, "26 . 8", font(True, 24))
    elif key == "ical":
        d.rounded_rectangle((x0 + 4, y0 + 4, x1 - 4, y1 - 4), radius=44, fill=(28, 28, 32, 235), outline=(255, 255, 255, 40), width=1)
        d.text((x0 + 26, y0 + 22), "THÁNG 12", font=font(True, 26), fill=(255, 59, 48, 255))
        d.text((x1 - 70, y0 + 20), "‹   ›", font=font(True, 28), fill=white)
        cw = (w - 44) / 7
        for c, name in enumerate(["T2", "T3", "T4", "T5", "T6", "T7", "CN"]):
            center_text(d, x0 + 22 + cw * (c + 0.5), y0 + 80, name, font(True, 15), white)
        rh = (h - 130) / 6
        for r in range(6):
            for c in range(7):
                n = r * 7 + c - 1
                cx, cy = x0 + 22 + cw * (c + 0.5), y0 + 112 + rh * (r + 0.5)
                if 1 <= n <= 31:
                    if n == 7:
                        d.ellipse((cx - 17, cy - 17, cx + 17, cy + 17), fill=(224, 36, 43, 255))
                    center_text(d, cx, cy - 4, str(n), font(True, 16))
                    center_text(d, cx, cy + 12, str((n + 21) % 30 + 1), font(False, 9), (255, 255, 255, 150))
    elif key == "swipe":
        d.text((x0 + 22, y0 + 16), "Chào buổi sáng", font=f_m, fill=white)
        flip_tiles(d, x0 + 22, y0 + 50, x1 - 70, y1 - 90)
        d.text((x0 + 22, y1 - 70), "Thứ Hai, 07/12/2026", font=f_m, fill=white)
        d.text((x0 + 22, y1 - 42), "Vuốt lên/xuống: Nhạc · Lịch tháng", font=f_s, fill=soft)
        for k, ch in enumerate(("︿", "﹀")):
            pass
        d.polygon([(x1 - 40, y0 + 80), (x1 - 56, y0 + 104), (x1 - 24, y0 + 104)], fill=(255, 255, 255, 230))
        d.polygon([(x1 - 40, y1 - 90), (x1 - 56, y1 - 114), (x1 - 24, y1 - 114)], fill=(255, 255, 255, 230))
        d.rounded_rectangle((x1 - 62, y0 + 116, x1 - 18, y1 - 126), radius=10, fill=(255, 255, 255, 40))
        d.text((x1 - 54, y0 + 130), "♪", font=font(True, 26), fill=white)
    elif key == "flipfc":
        d.text((x0 + 22, y0 + 14), "Chào buổi sáng · T2 07/12", font=f_m, fill=white)
        flip_tiles(d, x0 + 22, y0 + 46, x1 - 22, y0 + 220)
        d.text((x0 + 22, y0 + 232), "Thứ Hai, 07/12/2026", font=f_m, fill=white)
        d.text((x0 + 22, y0 + 258), "Âm lịch 29/10 · Bính Ngọ", font=f_s, fill=soft)
        d.text((x1 - 110, y0 + 232), "30°", font=font(True, 38), fill=white)
        d.rounded_rectangle((x0 + 16, y1 - 128, x1 - 16, y1 - 16), radius=20, fill=(255, 255, 255, 40), outline=(255, 255, 255, 80))
        cw = (w - 32) / 7
        for c, name in enumerate(["T2", "T3", "T4", "T5", "T6", "T7", "CN"]):
            cx = x0 + 16 + cw * (c + 0.5)
            center_text(d, cx, y1 - 106, name, f_s)
            sun(d, cx, y1 - 70, 10)
            center_text(d, cx, y1 - 42, f"{32 - c % 3}°", f_s)
            center_text(d, cx, y1 - 26, f"{25 - c % 2}°", font(False, 13), soft)
    img = img.convert("RGB")
    img.save(f"{RES}/drawable-nodpi/widget_preview_{key}.png", optimize=True)


def make_main_preview():
    w, h, pad = 640, 420, 22
    img = wallpaper(w + 2 * pad, h + 2 * pad).convert("RGBA")
    box = (pad, pad, pad + w, pad + h)
    glass(img, box, radius=34, alpha=62)
    d = Blend(img)
    x0, y0, x1, y1 = box
    f_s, f_m = font(False, 17), font(True, 19)
    white, soft = (255, 255, 255, 255), (235, 230, 250, 230)
    d.text((x0 + 22, y0 + 16), "Chào buổi sáng · T2 07/12", font=f_m, fill=white)
    d.text((x0 + 22, y0 + 52), "10:21", font=font(True, 92), fill=white)
    d.text((x0 + 24, y0 + 168), "Thứ Hai, 07/12/2026", font=f_m, fill=white)
    d.text((x0 + 24, y0 + 196), "Âm lịch 29/10 · Năm Bính Ngọ", font=f_s, fill=soft)
    sun(d, x1 - 100, y0 + 90, 30)
    d.text((x1 - 130, y0 + 126), "30°", font=font(True, 44), fill=white)
    d.rounded_rectangle((x0 + 16, y0 + 232, x1 - 16, y0 + 292), radius=22, fill=(255, 255, 255, 46), outline=(255, 255, 255, 90))
    cw = (w - 32) / 7
    for c, name in enumerate(["T2", "T3", "T4", "T5", "T6", "T7", "CN"]):
        center_text(d, x0 + 16 + cw * (c + 0.5), y0 + 262, name, f_s, (255, 120, 120, 255) if c == 6 else white)
    d.rounded_rectangle((x0 + 16, y0 + 308, x1 - 16, y1 - 16), radius=20, fill=(255, 255, 255, 34))
    for c in range(7):
        cx = x0 + 16 + cw * (c + 0.5)
        sun(d, cx, y0 + 340, 11)
        center_text(d, cx, y0 + 378, f"{32 - c % 3}°", f_s)
    img.convert("RGB").save(f"{RES}/drawable-nodpi/widget_preview_main.png", optimize=True)


def main():
    drawables()
    info_xmls()
    for key, name, cols, rows, desc in TYPES:
        write(f"{RES}/layout/widget_{key}.xml", LAYOUTS[key]())
        make_preview(key, cols, rows)
        print("ok", key)
    write(f"{RES}/layout/widget_music.xml", layout_music())
    make_main_preview()
    print("preview main ok")


if __name__ == "__main__":
    main()
