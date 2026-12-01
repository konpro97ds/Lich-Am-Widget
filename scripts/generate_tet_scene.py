import math
import os
from PIL import Image, ImageDraw

OUT_DIR = "app/src/main/res/drawable"
W, H = 1720, 800  # Supersampling 2x (tỷ lệ 2.15:1)


def radial_glow(size, center, radius, colors_stops):
    w, h = size
    cx, cy = center
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = layer.load()
    x0 = max(0, int(cx - radius))
    x1 = min(w, int(cx + radius) + 1)
    y0 = max(0, int(cy - radius))
    y1 = min(h, int(cy + radius) + 1)
    for y in range(y0, y1):
        dy = y - cy
        for x in range(x0, x1):
            dx = x - cx
            t = math.hypot(dx, dy) / radius
            if t <= 1.0:
                for i in range(len(colors_stops) - 1):
                    t0, c0 = colors_stops[i]
                    t1, c1 = colors_stops[i + 1]
                    if t0 <= t <= t1:
                        k = (t - t0) / max(1e-6, (t1 - t0))
                        r = int(c0[0] + (c1[0] - c0[0]) * k)
                        g = int(c0[1] + (c1[1] - c0[1]) * k)
                        b = int(c0[2] + (c1[2] - c0[2]) * k)
                        a = int(c0[3] + (c1[3] - c0[3]) * k)
                        px[x, y] = (r, g, b, a)
                        break
    return layer


def draw_blossom(draw, bx, by, r, is_peach=False):
    petal_main = (251, 113, 133, 255) if is_peach else (253, 224, 71, 255)
    petal_tip = (255, 228, 230, 255) if is_peach else (254, 249, 195, 255)
    center_col = (253, 224, 71, 255) if is_peach else (220, 38, 38, 255)

    for i in range(5):
        ang = math.radians(i * 72 - 90)
        px = bx + math.cos(ang) * r * 0.56
        py = by + math.sin(ang) * r * 0.56
        draw.ellipse([px - r * 0.48, py - r * 0.48, px + r * 0.48, py + r * 0.48], fill=petal_main)
        draw.ellipse([px - r * 0.28, py - r * 0.28, px + r * 0.24, py + r * 0.24], fill=petal_tip)
    draw.ellipse([bx - r * 0.28, by - r * 0.28, bx + r * 0.28, by + r * 0.28], fill=center_col)


def draw_lantern(draw, lx, top_y, r):
    gold = (250, 204, 21, 255)
    cy = top_y + r * 1.45
    draw.line([(lx, top_y), (lx, cy - r)], fill=gold, width=4)
    draw.line([(lx, cy + r), (lx, cy + r * 1.65)], fill=gold, width=4)
    draw.ellipse([lx - r * 0.92, cy - r, lx + r * 0.92, cy + r], fill=(220, 38, 38, 255))
    draw.ellipse([lx - r * 0.55, cy - r * 0.7, lx + r * 0.2, cy + r * 0.3], fill=(248, 113, 113, 160))
    draw.rectangle([lx - r * 0.45, cy - r * 1.12, lx + r * 0.45, cy - r * 0.86], fill=gold)
    draw.rectangle([lx - r * 0.45, cy + r * 0.86, lx + r * 0.45, cy + r * 1.12], fill=gold)


def build_tet_background():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    for y in range(H):
        t = y / H
        r = int(127 * (1 - t) + 69 * t)
        g = int(29 * (1 - t) + 26 * t)
        b = int(29 * (1 - t) + 3 * t)
        a = int(115 + 70 * t)
        draw.line([(0, y), (W, y)], fill=(r, g, b, a))

    cx, ground_y = W * 0.51, H * 0.535
    roof_y = ground_y - 256
    draw.rectangle([cx - 390, roof_y - 28, cx + 390, roof_y], fill=(92, 35, 14, 145))
    draw.rectangle([cx - 370, roof_y, cx + 370, roof_y + 18], fill=(120, 53, 15, 210))

    for px in (cx - 336, cx + 336):
        draw.rectangle([px - 12, roof_y + 18, px + 12, ground_y], fill=(69, 26, 3, 175))
        rect = [px - 13, roof_y + 36, px + 13, roof_y + 164]
        draw.rounded_rectangle(rect, radius=4, fill=(220, 38, 38, 220), outline=(253, 224, 71, 255), width=2)
        for i in range(1, 5):
            dy = roof_y + 36 + (128 * i / 5)
            draw.ellipse([px - 3, dy - 3, px + 3, dy + 3], fill=(254, 240, 138, 255))

    return img.resize((860, 400), Image.Resampling.LANCZOS)


def build_tet_foreground():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    cx, ground_y = W * 0.51, H * 0.535

    glow = radial_glow(
        (W, H), (cx, ground_y - 36), 300,
        [(0.0, (253, 186, 116, 150)), (0.55, (234, 88, 12, 75)), (1.0, (234, 88, 12, 0))]
    )
    img = Image.alpha_composite(img, glow)
    draw = ImageDraw.Draw(img)

    # Trang trí viền trên (nổi trước đám mây)
    draw.line([(0, 52), (96, 44), (192, 84)], fill=(92, 43, 18, 255), width=6)
    for bx, by, br in [(68, 48, 12), (128, 58, 14), (184, 82, 12)]:
        draw_blossom(draw, bx, by, br, is_peach=True)

    draw.line([(W, 48), (W - 104, 40), (W - 208, 80)], fill=(92, 43, 18, 255), width=6)
    for bx, by, br in [(W - 64, 46, 14), (W - 132, 56, 15), (W - 196, 78, 12)]:
        draw_blossom(draw, bx, by, br, is_peach=False)

    draw_lantern(draw, 236, 12, 24)
    draw_lantern(draw, W - 248, 12, 24)

    # Sân gạch & bóng tiếp xúc
    draw.ellipse([cx - 430, ground_y - 8, cx + 430, ground_y + 20], fill=(146, 64, 14, 190))
    draw.ellipse([cx - 300, ground_y - 4, cx + 330, ground_y + 10], fill=(28, 10, 0, 120))

    # Chậu hoa mai vàng bên trái (cx - 256)
    px = cx - 256
    draw.polygon([(px - 36, ground_y - 52), (px + 36, ground_y - 52), (px + 26, ground_y), (px - 26, ground_y)], fill=(220, 38, 38, 255))
    draw.rounded_rectangle([px - 40, ground_y - 58, px + 40, ground_y - 50], radius=6, fill=(250, 204, 21, 255))
    draw.ellipse([px - 10, ground_y - 36, px + 10, ground_y - 16], outline=(253, 224, 71, 220), width=3)
    draw.line([(px, ground_y - 52), (px - 16, ground_y - 110), (px + 14, ground_y - 155), (px - 6, ground_y - 205)], fill=(92, 43, 18, 255), width=9)
    draw.line([(px - 6, ground_y - 112), (px - 74, ground_y - 162)], fill=(92, 43, 18, 255), width=6)
    draw.line([(px + 6, ground_y - 136), (px + 78, ground_y - 186)], fill=(92, 43, 18, 255), width=6)
    draw.line([(px - 2, ground_y - 168), (px - 52, ground_y - 220)], fill=(92, 43, 18, 255), width=5)
    for fx, fy, fr in [(-76, -164, 14), (-48, -136, 12), (-52, -220, 13), (-20, -192, 15), (0, -228, 13), (34, -180, 14), (78, -186, 13), (60, -152, 12)]:
        draw_blossom(draw, px + fx, ground_y + fy, fr, is_peach=False)

    # Bộ bàn ghế gỗ xưa bên phải (cx + 260)
    tx = cx + 260
    wood_dark, wood_main = (69, 26, 3, 255), (146, 64, 14, 255)
    draw.rectangle([tx - 88, ground_y - 46, tx - 82, ground_y], fill=wood_dark)
    draw.rectangle([tx - 58, ground_y - 46, tx - 52, ground_y], fill=wood_dark)
    draw.rounded_rectangle([tx - 96, ground_y - 52, tx - 44, ground_y - 44], radius=4, fill=wood_main)

    draw.rectangle([tx + 54, ground_y - 48, tx + 60, ground_y], fill=wood_dark)
    draw.rectangle([tx + 90, ground_y - 104, tx + 97, ground_y], fill=wood_dark)
    draw.rounded_rectangle([tx + 64, ground_y - 96, tx + 94, ground_y - 86], radius=4, fill=wood_main)
    draw.rounded_rectangle([tx + 46, ground_y - 54, tx + 98, ground_y - 46], radius=4, fill=wood_main)

    draw.rectangle([tx - 42, ground_y - 70, tx - 34, ground_y], fill=wood_dark)
    draw.rectangle([tx + 34, ground_y - 70, tx + 42, ground_y], fill=wood_dark)
    draw.rounded_rectangle([tx - 52, ground_y - 80, tx + 52, ground_y - 68], radius=6, fill=wood_main, outline=(251, 191, 36, 180), width=2)
    draw.rounded_rectangle([tx - 38, ground_y - 86, tx - 6, ground_y - 80], radius=3, fill=(220, 38, 38, 255))
    draw.ellipse([tx + 6, ground_y - 96, tx + 28, ground_y - 80], fill=(226, 252, 239, 255))
    draw.ellipse([tx + 14, ground_y - 100, tx + 20, ground_y - 94], fill=(220, 38, 38, 255))

    # Gia đình 3 thế hệ
    def draw_person(px, body_w, body_h, head_r, robe_col, hair_col, face_right=True, bun=False):
        skin = (253, 200, 148, 255)
        draw.rounded_rectangle([px - body_w, ground_y - body_h, px + body_w, ground_y], radius=14, fill=robe_col)
        hy = ground_y - body_h - head_r * 0.85
        if bun:
            draw.ellipse([px - head_r - 12, hy - 6, px - head_r + 6, hy + 12], fill=hair_col)
        draw.ellipse([px - head_r, hy - head_r, px + head_r, hy + head_r], fill=skin)
        draw.pieslice([px - head_r - 1, hy - head_r - 2, px + head_r + 1, hy + head_r * 0.6], 180, 360, fill=hair_col)
        ex = px + (head_r * 0.42 if face_right else -head_r * 0.42)
        draw.ellipse([ex - 2.2, hy - 3, ex + 2.2, hy + 1.5], fill=(30, 27, 24, 255))
        draw.arc([ex - 6, hy + 1, ex + 6, hy + 9], 15, 165, fill=(180, 45, 24, 255), width=3)

    silver, dark = (235, 240, 248, 255), (30, 27, 24, 255)
    draw_person(cx - 148, 30, 76, 19, (29, 78, 216, 255), silver, face_right=True)
    draw_person(cx - 86, 26, 68, 17, (217, 119, 6, 255), silver, face_right=True, bun=True)
    draw_person(cx + 78, 17, 46, 14, (239, 68, 68, 255), dark, face_right=False)
    draw_person(cx + 124, 25, 72, 17, (220, 38, 38, 255), dark, face_right=False)
    draw_person(cx + 174, 29, 78, 19, (202, 138, 4, 255), dark, face_right=False)

    # Mâm bánh chưng xanh & Nồi bánh chưng đồng đỏ lửa tại trung tâm
    draw.rounded_rectangle([cx - 62, ground_y - 14, cx - 34, ground_y], radius=3, fill=(21, 128, 61, 255))
    draw.rounded_rectangle([cx - 58, ground_y - 26, cx - 32, ground_y - 14], radius=3, fill=(74, 222, 128, 255))
    draw.polygon([(cx - 28, ground_y - 6), (cx, ground_y - 46), (cx + 28, ground_y - 6)], fill=(249, 115, 22, 255))
    draw.ellipse([cx - 14, ground_y - 26, cx + 14, ground_y - 8], fill=(254, 240, 138, 255))
    draw.rounded_rectangle([cx - 34, ground_y - 70, cx + 34, ground_y - 24], radius=9, fill=(234, 179, 8, 255), outline=(146, 64, 14, 255), width=3)
    draw.rounded_rectangle([cx - 37, ground_y - 75, cx + 37, ground_y - 68], radius=4, fill=(254, 249, 195, 255))

    return img.resize((860, 400), Image.Resampling.LANCZOS)


def generate_tet_reunion_assets():
    os.makedirs(OUT_DIR, exist_ok=True)
    build_tet_background().save(os.path.join(OUT_DIR, "art_tet_bg.png"), "PNG")
    build_tet_foreground().save(os.path.join(OUT_DIR, "art_tet_fg.png"), "PNG")


if __name__ == "__main__":
    generate_tet_reunion_assets()
