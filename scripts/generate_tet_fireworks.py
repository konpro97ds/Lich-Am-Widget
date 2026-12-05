"""
Vẽ các khung hình pháo hoa Tết (nền TRONG SUỐT thật, RGBA) cho widget.

Chạy:  python scripts/generate_tet_fireworks.py
Kết quả:
  app/src/main/res/drawable-nodpi/fw_tet_1.png ... fw_tet_N.png
  app/src/main/res/drawable/anim_weather_firework.xml  (ghép các khung thành animation lặp)

Chỉnh nhanh:
  FRAME_MS      thời gian mỗi khung (ms) -> càng lớn pháo hoa càng chậm
  LIFE          số khung sống của 1 chùm  -> càng lớn chùm nổ càng lâu tàn
  GLITTER       số hạt kim tuyến mỗi chùm
  PALETTE/BURSTS màu sắc, vị trí, kiểu nổ
"""
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

OUT_DIR = "app/src/main/res/drawable-nodpi"
XML_PATH = "app/src/main/res/drawable/anim_weather_firework.xml"
os.makedirs(OUT_DIR, exist_ok=True)

W, H = 480, 225          # tỉ lệ ~2.13 giống nền widget; nhẹ RAM (~0,43MB/khung)
S = W / 640.0            # hệ số co giãn kích thước nét vẽ
FRAMES = 24              # số khung / vòng lặp
FRAME_MS = 170           # ms / khung  => 1 vòng ~4,1 giây (trước đây ~1,3 giây)
RISE = 3                 # số khung viên pháo bay lên
LIFE = 16                # tổng số khung sống của 1 chùm (bay lên + nổ + tàn)
GLITTER = 70             # hạt kim tuyến mỗi chùm

PALETTE = {
    "gold":  ((255, 250, 220), (255, 213, 79),  (255, 143, 0)),
    "red":   ((255, 235, 225), (255, 82, 70),   (198, 40, 40)),
    "pink":  ((255, 245, 250), (255, 138, 190), (233, 30, 99)),
    "white": ((255, 255, 255), (255, 244, 200), (255, 202, 40)),
}

# kind: peony = chùm tròn | willow = bung lụa rủ xuống | ring = vòng tròn
BURSTS = [
    dict(cx=0.20, cy=0.40, r=0.17, kind="peony",  pal=("red", "gold"),   start=0,  seed=11),
    dict(cx=0.52, cy=0.36, r=0.23, kind="willow", pal=("gold", "white"), start=8,  seed=23),
    dict(cx=0.82, cy=0.42, r=0.18, kind="ring",   pal=("pink", "gold"),  start=16, seed=37),
]


def ease_out(t):
    return 1 - (1 - t) ** 3


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def particle_color(pal_names, idx, heat):
    pal = PALETTE[pal_names[idx % len(pal_names)]]
    if heat > 0.5:
        return lerp(pal[1], pal[0], (heat - 0.5) * 2)
    return lerp(pal[2], pal[1], heat * 2)


def sparkle(d, x, y, s, color, alpha):
    """Ngôi sao 4 cánh (kim tuyến)."""
    d.polygon([(x, y - s * 1.6), (x + s * 0.45, y), (x, y + s * 1.6), (x - s * 0.45, y)], fill=color + (alpha,))
    d.polygon([(x - s * 1.6, y), (x, y + s * 0.45), (x + s * 1.6, y), (x, y - s * 0.45)], fill=color + (alpha,))


def draw_rocket(d, spec, age):
    cx, cy = spec["cx"] * W, spec["cy"] * H
    p = ease_out((age + 1) / RISE)
    y = (cy + 0.55 * H) + (cy - (cy + 0.55 * H)) * p
    for i in range(12):
        f = i / 11
        yy = y + f * 0.26 * H
        a = int(230 * (1 - f))
        w = max(1, int((3.2 * (1 - f) + 1) * S * 1.3))
        d.ellipse((cx - w, yy - w, cx + w, yy + w), fill=(255, 224, 130, a))
    r = 3.6 * S * 1.3
    d.ellipse((cx - r, y - r, cx + r, y + r), fill=(255, 255, 255, 255))


def draw_burst(layer, spec, age):
    d = ImageDraw.Draw(layer, "RGBA")
    cx, cy = spec["cx"] * W, spec["cy"] * H
    R = spec["r"] * W
    rng = random.Random(spec["seed"])
    pal = spec["pal"]
    kind = spec["kind"]

    if age < RISE:
        draw_rocket(d, spec, age)
        return

    b = age - RISE                       # tuổi kể từ lúc nổ
    t = b / float(LIFE - RISE - 1)       # 0 -> 1
    spread = ease_out(min(1.0, t * 1.5))
    fade = max(0.0, 1.0 - max(0.0, t - 0.40) / 0.60)
    heat = 1.0 - t
    g_k = 0.07 if kind != "willow" else 0.22
    gravity = g_k * H * t * t

    # Lóe sáng lúc nổ
    if b <= 1:
        k = 1.0 if b == 0 else 0.5
        for j in range(14):
            rad = R * 0.5 * (1 - j / 14)
            d.ellipse((cx - rad, cy - rad * 0.7, cx + rad, cy + rad * 0.7),
                      fill=(255, 236, 190, int((16 + j * 6) * k)))
        d.ellipse((cx - 5 * S, cy - 5 * S, cx + 5 * S, cy + 5 * S), fill=(255, 255, 255, int(255 * k)))

    n = {"peony": 110, "willow": 90, "ring": 56}[kind]
    for i in range(n):
        if kind == "ring":
            ang = 2 * math.pi * i / n
            speed = 0.92 + rng.random() * 0.12
        else:
            ang = rng.random() * 2 * math.pi
            speed = 0.35 + 0.65 * math.sqrt(rng.random())
        rr = R * speed * spread
        x = cx + math.cos(ang) * rr
        y = cy + math.sin(ang) * rr * 0.62 + gravity * (0.6 + 0.8 * speed)
        t2 = max(0.0, t - 0.10)
        sp2 = ease_out(min(1.0, t2 * 1.5))
        rr2 = R * speed * sp2
        g2 = g_k * H * t2 * t2
        x2 = cx + math.cos(ang) * rr2
        y2 = cy + math.sin(ang) * rr2 * 0.62 + g2 * (0.6 + 0.8 * speed)

        col = particle_color(pal, i, heat)
        alpha = int(235 * fade * (0.55 + 0.45 * speed))
        if alpha < 8:
            continue
        width = max(1, int((2 if kind == "willow" or speed > 0.7 else 1) * S * 1.4))
        d.line((x2, y2, x, y), fill=col + (alpha,), width=width)
        hr = 1.7 * S * 1.3
        d.ellipse((x - hr, y - hr, x + hr, y + hr),
                  fill=lerp(col, (255, 255, 255), 0.55) + (min(255, alpha + 20),))

    # Dải lụa rủ (chỉ chùm willow): sợi dài rủ xuống như lụa
    if kind == "willow" and t > 0.25:
        silk_fade = max(0.0, 1.0 - (t - 0.25) / 0.75)
        for i in range(26):
            ang = math.pi * (0.08 + 0.84 * i / 25) + math.pi   # vòng cung phía trên
            rr = R * (0.55 + 0.45 * ((i * 7) % 5) / 4) * spread
            x0 = cx + math.cos(ang) * rr
            y0 = cy + math.sin(ang) * rr * 0.62 + gravity * 0.8
            drop = (0.10 + 0.22 * ((i * 3) % 4) / 3) * H * (t - 0.25) / 0.75
            col = lerp(PALETTE["gold"][1], (255, 255, 255), 0.25 + 0.3 * ((i % 3) / 2))
            d.line((x0, y0, x0 + math.cos(ang) * 4 * S, y0 + drop), fill=col + (int(170 * silk_fade),),
                   width=max(1, int(1.6 * S * 1.3)))

    # --- Kim tuyến: nhiều hạt lấp lánh trong vùng bung lụa, rơi chậm dần ---
    g_fade = max(0.0, 1.0 - max(0.0, t - 0.55) / 0.45)
    for j in range(GLITTER):
        ang = rng.random() * 2 * math.pi
        rad = R * (0.15 + 1.0 * rng.random())
        fall = (0.05 + 0.20 * rng.random()) * H * (t ** 1.4)
        sway = math.sin(t * 6 + j) * 3 * S
        gx = cx + math.cos(ang) * rad * spread + sway
        gy = cy + math.sin(ang) * rad * 0.62 * spread + fall + gravity * 0.8
        if (j * 7 + age) % 3 == 0 or g_fade <= 0.02:     # nhấp nháy: lúc hiện lúc ẩn
            continue
        c = lerp(PALETTE[pal[j % len(pal)]][1], (255, 255, 255), 0.55)
        a = int(255 * g_fade * (0.55 + 0.45 * ((j * 13 + age * 5) % 7) / 6))
        if j % 5 == 0:
            sparkle(d, gx, gy, (2.0 + (j % 3)) * S * 1.4, c, a)
        else:
            r = (1.0 + (j % 3) * 0.55) * S * 1.4
            d.ellipse((gx - r, gy - r, gx + r, gy + r), fill=c + (a,))


def render_frame(f):
    base = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    for spec in BURSTS:
        age = (f - spec["start"]) % FRAMES
        if age >= LIFE:
            continue
        layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        draw_burst(layer, spec, age)
        glow = layer.filter(ImageFilter.GaussianBlur(7 * S * 1.2))
        a = glow.split()[3].point(lambda v: min(255, int(v * 2.0)))
        glow = Image.merge("RGBA", (*glow.split()[:3], a))
        base = Image.alpha_composite(base, glow)
        base = Image.alpha_composite(base, layer)
    return base


def write_xml():
    items = "\n".join(
        f'    <item android:drawable="@drawable/fw_tet_{i}" android:duration="{FRAME_MS}" />'
        for i in range(1, FRAMES + 1)
    )
    with open(XML_PATH, "w", encoding="utf-8") as fh:
        fh.write(
            '<?xml version="1.0" encoding="utf-8"?>\n'
            "<!-- Pháo hoa Tết (nền trong suốt). Tạo bởi scripts/generate_tet_fireworks.py -->\n"
            '<animation-list xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    android:oneshot="false">\n'
            f"{items}\n"
            "</animation-list>\n"
        )


def build_all():
    for i in range(FRAMES):
        render_frame(i).save(f"{OUT_DIR}/fw_tet_{i + 1}.png", optimize=True)
    write_xml()
    print(f"{FRAMES} khung, {FRAME_MS}ms/khung, vòng lặp {FRAMES * FRAME_MS / 1000:.1f}s")


if __name__ == "__main__":
    build_all()
