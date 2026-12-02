import math
import os
from PIL import Image, ImageDraw, ImageFilter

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


def draw_weather_cloud_cluster(canvas_size, puffs, is_storm=True, blur_radius=14.0):
    """
    Vẽ cụm mây theo đúng phong cách mây thời tiết: nhiều múi tròn xếp lớp,
    sáng nhẹ ở đỉnh, đậm dần ở bụng mây, làm mềm viền bằng GaussianBlur.
    puffs: danh sách (dx, dy, rx, ry)
    """
    w, h = canvas_size
    rim_layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    mid_layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    base_layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))

    d_rim = ImageDraw.Draw(rim_layer)
    d_mid = ImageDraw.Draw(mid_layer)
    d_base = ImageDraw.Draw(base_layer)

    rim_col = (148, 163, 184, 155) if is_storm else (241, 245, 249, 175)
    mid_col = (51, 65, 85, 195) if is_storm else (148, 163, 184, 170)
    base_col = (24, 34, 52, 220) if is_storm else (100, 116, 139, 185)

    for dx, dy, rx, ry in puffs:
        # Đỉnh sáng nhẹ
        d_rim.ellipse([dx - rx * 0.92, dy - ry * 1.05, dx + rx * 0.92, dy + ry * 0.45], fill=rim_col)
        # Thân giữa
        d_mid.ellipse([dx - rx, dy - ry * 0.65, dx + rx, dy + ry * 0.85], fill=mid_col)
        # Đáy đậm tạo khối chiều sâu
        d_base.ellipse([dx - rx * 1.04, dy - ry * 0.15, dx + rx * 1.04, dy + ry * 1.02], fill=base_col)

    rim_blurred = rim_layer.filter(ImageFilter.GaussianBlur(radius=blur_radius * 0.85))
    mid_blurred = mid_layer.filter(ImageFilter.GaussianBlur(radius=blur_radius))
    base_blurred = base_layer.filter(ImageFilter.GaussianBlur(radius=blur_radius * 1.15))

    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    out = Image.alpha_composite(out, base_blurred)
    out = Image.alpha_composite(out, mid_blurred)
    out = Image.alpha_composite(out, rim_blurred)
    return out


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

    # Nền bầu trời xuân ấm áp
    for y in range(H):
        t = y / H
        r = int(127 * (1 - t) + 69 * t)
        g = int(29 * (1 - t) + 26 * t)
        b = int(29 * (1 - t) + 3 * t)
        a = int(115 + 70 * t)
        draw.line([(0, y), (W, y)], fill=(r, g, b, a))

    cx, ground_y = W * 0.51, H * 0.535
    roof_y = ground_y - 256

    # 1. Vẽ MÂY TRƯỚC (nằm sau cột & xà nhà để tạo cảm giác ở xa)
    cloud_left = draw_weather_cloud_cluster(
        (W, H),
        puffs=[
            (cx - 430, roof_y + 18, 56, 36),
            (cx - 375, roof_y + 6, 72, 46),
            (cx - 315, roof_y + 14, 62, 40),
        ],
        is_storm=True,
        blur_radius=16.0,
    )
    cloud_mid = draw_weather_cloud_cluster(
        (W, H),
        puffs=[
            (cx - 55, roof_y + 12, 64, 42),
            (cx + 5, roof_y + 2, 82, 52),
            (cx + 68, roof_y + 12, 66, 42),
        ],
        is_storm=True,
        blur_radius=16.0,
    )
    # Giữ đám mây nhỏ bên phải ở xa phía sau cột
    cloud_small_right = draw_weather_cloud_cluster(
        (W, H),
        puffs=[
            (cx + 265, roof_y + 22, 34, 22),
            (cx + 300, roof_y + 15, 44, 28),
            (cx + 335, roof_y + 22, 32, 21),
        ],
        is_storm=False,
        blur_radius=12.0,
    )

    img = Image.alpha_composite(img, cloud_left)
    img = Image.alpha_composite(img, cloud_mid)
    img = Image.alpha_composite(img, cloud_small_right)

    # 2. Vẽ Mái hiên, Xà ngang, 3 Cột trụ & Câu đối ĐÈ LÊN MÂY (mây nằm sau cột)
    draw = ImageDraw.Draw(img)
    draw.rectangle([cx - 390, roof_y - 28, cx + 390, roof_y], fill=(92, 35, 14, 185))
    draw.rectangle([cx - 370, roof_y, cx + 370, roof_y + 18], fill=(120, 53, 15, 235))

    cols = [cx - 336, cx, cx + 336]
    for clx in cols:
        draw.rectangle([clx - 13, roof_y + 18, clx + 13, ground_y], fill=(69, 26, 3, 230))
        draw.rectangle([clx - 8, roof_y + 18, clx - 3, ground_y], fill=(120, 53, 15, 140))

    for cqx in ((cols[0] + cols[1]) / 2.0, (cols[1] + cols[2]) / 2.0):
        rect = [cqx - 14, roof_y + 36, cqx + 14, roof_y + 168]
        draw.rounded_rectangle(rect, radius=4, fill=(220, 38, 38, 230), outline=(253, 224, 71, 255), width=2)
        for i in range(1, 5):
            dy = roof_y + 36 + (132 * i / 5)
            draw.ellipse([cqx - 3, dy - 3, cqx + 3, dy + 3], fill=(254, 240, 138, 255))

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

    # Trang trí viền trên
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
