import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

OUT_DIR = "app/src/main/res/drawable-nodpi"
os.makedirs(OUT_DIR, exist_ok=True)

W, H = 640, 300          # tỉ lệ ~2.13 giống nền widget, nhẹ (~0,7MB/khung khi nạp RAM)
FRAMES = 9               # số khung / vòng lặp
LIFE = 7                 # số khung sống của 1 chùm (bay lên -> nổ -> tàn)

# Bảng màu Tết: (màu lõi sáng, màu giữa, màu đuôi)
PALETTE = {
    "gold":  ((255, 250, 220), (255, 213, 79),  (255, 143, 0)),
    "red":   ((255, 235, 225), (255, 82, 70),   (198, 40, 40)),
    "pink":  ((255, 245, 250), (255, 138, 190), (233, 30, 99)),
    "white": ((255, 255, 255), (255, 244, 200), (255, 202, 40)),
}

# Mỗi chùm: vị trí nổ (tỉ lệ theo W,H), bán kính, kiểu, màu, khung bắt đầu, seed
BURSTS = [
    dict(cx=0.20, cy=0.40, r=0.17, kind="peony",  pal=("red", "gold"),   start=0, seed=11),
    dict(cx=0.52, cy=0.36, r=0.22, kind="willow", pal=("gold", "white"), start=3, seed=23),
    dict(cx=0.82, cy=0.42, r=0.18, kind="ring",   pal=("pink", "gold"),  start=6, seed=37),
]


def ease_out(t):
    return 1 - (1 - t) ** 3


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def particle_color(pal_names, idx, heat):
    """heat: 1 = mới nổ (sáng trắng), 0 = sắp tàn (đỏ/cam đậm)."""
    pal = PALETTE[pal_names[idx % len(pal_names)]]
    if heat > 0.5:
        return lerp(pal[1], pal[0], (heat - 0.5) * 2)
    return lerp(pal[2], pal[1], heat * 2)


def draw_burst(layer, spec, age):
    """Vẽ 1 chùm pháo ở tuổi `age` (0..LIFE-1) lên layer RGBA."""
    d = ImageDraw.Draw(layer, "RGBA")
    cx, cy = spec["cx"] * W, spec["cy"] * H
    R = spec["r"] * W
    rng = random.Random(spec["seed"])
    pal = spec["pal"]

    # --- Khung 0: viên pháo bay lên, có vệt đuôi ---
    if age == 0:
        top = cy + 0.10 * H
        for i in range(10):
            f = i / 9
            y = top + f * 0.30 * H
            a = int(230 * (1 - f))
            w = max(1, int(3.2 * (1 - f)) + 1)
            d.ellipse((cx - w, y - w, cx + w, y + w), fill=(255, 224, 130, a))
        d.ellipse((cx - 3.5, top - 3.5, cx + 3.5, top + 3.5), fill=(255, 255, 255, 255))
        return

    t = (age - 1) / (LIFE - 2)           # 0 lúc vừa nổ -> 1 lúc tàn hẳn
    spread = ease_out(min(1.0, t * 1.6))  # nở ra nhanh rồi chậm
    fade = max(0.0, 1.0 - max(0.0, t - 0.35) / 0.65)
    heat = 1.0 - t
    gravity = (0.07 if spec["kind"] != "willow" else 0.20) * H * t * t

    # Tia lóe sáng ngay lúc nổ
    if age == 1:
        for k in range(14):
            rad = R * 0.5 * (1 - k / 14)
            d.ellipse((cx - rad, cy - rad * 0.7, cx + rad, cy + rad * 0.7),
                      fill=(255, 236, 190, 16 + k * 6))
        d.ellipse((cx - 5, cy - 5, cx + 5, cy + 5), fill=(255, 255, 255, 255))

    n = {"peony": 110, "willow": 90, "ring": 56}[spec["kind"]]
    for i in range(n):
        if spec["kind"] == "ring":
            ang = 2 * math.pi * i / n
            speed = 0.92 + rng.random() * 0.12
        else:
            ang = rng.random() * 2 * math.pi
            speed = 0.35 + 0.65 * math.sqrt(rng.random())
        rr = R * speed * spread
        x = cx + math.cos(ang) * rr
        y = cy + math.sin(ang) * rr * 0.62 + gravity * (0.6 + 0.8 * speed)

        # đuôi (vị trí ở thời điểm sớm hơn một chút)
        sp2 = ease_out(max(0.0, min(1.0, (t - 0.12) * 1.6)))
        rr2 = R * speed * sp2
        g2 = (0.07 if spec["kind"] != "willow" else 0.20) * H * max(0.0, t - 0.12) ** 2
        x2 = cx + math.cos(ang) * rr2
        y2 = cy + math.sin(ang) * rr2 * 0.62 + g2 * (0.6 + 0.8 * speed)

        col = particle_color(pal, i, heat)
        alpha = int(235 * fade * (0.55 + 0.45 * speed))
        if alpha < 8:
            continue
        width = 2 if spec["kind"] == "willow" or speed > 0.7 else 1
        d.line((x2, y2, x, y), fill=col + (alpha,), width=width)
        # đầu tia sáng hơn
        d.ellipse((x - 1.6, y - 1.6, x + 1.6, y + 1.6),
                  fill=lerp(col, (255, 255, 255), 0.55) + (min(255, alpha + 20),))

    # Kim tuyến lấp lánh rơi (nhấp nháy theo khung)
    for j in range(16):
        ang = rng.random() * 2 * math.pi
        rad = R * (0.25 + 0.85 * rng.random()) * spread
        gx = cx + math.cos(ang) * rad
        gy = cy + math.sin(ang) * rad * 0.62 + gravity * 1.2 + 6 * t
        if (j + age) % 2 == 0 and fade > 0.15:
            c = lerp(PALETTE[pal[j % len(pal)]][1], (255, 255, 255), 0.6)
            s = 2.4 if j % 4 else 3.6
            a = int(255 * fade)
            d.polygon([(gx, gy - s * 1.5), (gx + s * 0.5, gy), (gx, gy + s * 1.5), (gx - s * 0.5, gy)],
                      fill=c + (a,))
            d.polygon([(gx - s * 1.5, gy), (gx, gy + s * 0.5), (gx + s * 1.5, gy), (gx, gy - s * 0.5)],
                      fill=c + (a,))


def render_frame(frame_idx):
    base = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    for spec in BURSTS:
        age = (frame_idx - spec["start"]) % FRAMES
        if age >= LIFE:
            continue
        layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        draw_burst(layer, spec, age)
        # Quầng sáng (glow) mềm quanh tia pháo
        glow = layer.filter(ImageFilter.GaussianBlur(9))
        glow = Image.merge("RGBA", (*glow.split()[:3], glow.split()[3].point(lambda v: min(255, int(v * 2.0)))))
        base = Image.alpha_composite(base, glow)
        base = Image.alpha_composite(base, layer)
    return base


def build_all():
    for i in range(FRAMES):
        im = render_frame(i)
        im.save(f"{OUT_DIR}/fw_tet_{i + 1}.png", optimize=True)
        print("saved", f"fw_tet_{i + 1}.png")


if __name__ == "__main__":
    build_all()
