import os
import math
import random
from PIL import Image, ImageDraw, ImageFilter

OUT_DIR = "app/src/main/res/drawable-nodpi"
os.makedirs(OUT_DIR, exist_ok=True)

W, H = 860, 400


def new_canvas():
    return Image.new("RGBA", (W, H), (0, 0, 0, 0))


def add_soft_glow(base, cx, cy, radius, color, blur=35):
    layer = new_canvas()
    d = ImageDraw.Draw(layer)
    d.ellipse((cx - radius, cy - radius, cx + radius, cy + radius), fill=color)
    layer = layer.filter(ImageFilter.GaussianBlur(blur))
    return Image.alpha_composite(base, layer)


def draw_cumulus_3d_cloud(base, cx, cy, scale=1.0, night_silver=False):
    """
    Vẽ mây tích cuồn cuộn chân thực kiểu ảnh chụp (giống 404.jpg & 405.png):
    - Đáy & lòng mây tối sâu tạo chiều sâu khối 3D
    - Thân mây cuộn nhiều tầng bồng bềnh
    - Đỉnh mây rực viền sáng bạc (Silver Lining) do ánh sáng chiếu từ phía sau
    """
    # Cấu trúc khối mây tích (đỉnh nhô cao ở giữa, tỏa bồng bềnh hai bên)
    clusters = [
        # (dx, dy, r, layer_type) -> layer_type: 0=base_dark, 1=mid_body, 2=top_highlight
        (-105, 28, 42, 0), (-55, 22, 54, 0), (0, 26, 62, 0), (62, 24, 52, 0), (112, 30, 38, 0),
        (-88, 12, 36, 1), (-42, -6, 48, 1), (4, -22, 54, 1), (48, -4, 44, 1), (92, 14, 34, 1),
        (-18, -36, 36, 1), (22, -30, 32, 1),
        # Các cụm đỉnh bắt sáng rực rỡ
        (-42, -16, 34, 2), (2, -34, 42, 2), (44, -14, 32, 2), (-16, -44, 28, 2), (20, -38, 26, 2),
        (-82, 4, 24, 2), (86, 6, 24, 2)
    ]

    if night_silver:
        c_deep = (15, 23, 42, 225)
        c_mid = (51, 65, 85, 215)
        c_rim = (226, 232, 240, 210)
        c_bright = (255, 255, 255, 235)
    else:
        c_deep = (71, 85, 105, 165)
        c_mid = (203, 213, 225, 215)
        c_rim = (248, 250, 252, 230)
        c_bright = (255, 255, 255, 250)

    # 1. Lớp hào quang viền bạc hắt ra từ đỉnh mây (chỉ dùng cho mây đêm ánh trăng)
    if night_silver:
        rim_glow = new_canvas()
        rgd = ImageDraw.Draw(rim_glow)
        for dx, dy, r, lt in clusters:
            if lt == 2:
                x, y, rad = cx + dx * scale, cy + (dy - 6) * scale, r * 1.15 * scale
                rgd.ellipse((x - rad, y - rad, x + rad, y + rad), fill=(224, 242, 254, 95))
        rim_glow = rim_glow.filter(ImageFilter.GaussianBlur(18))
        base = Image.alpha_composite(base, rim_glow)

    # 2. Lớp thân mây cuồn cuộn (vẽ từ trên xuống dưới để đỉnh sáng nổi bật, đáy tối ôm lấy khối)
    cloud_tex = new_canvas()
    cd = ImageDraw.Draw(cloud_tex)

    # Vẽ các búi sáng đỉnh trước
    for dx, dy, r, lt in clusters:
        if lt == 2:
            x, y, rad = cx + dx * scale, cy + (dy - 4) * scale, r * scale
            cd.ellipse((x - rad, y - rad, x + rad, y + rad), fill=c_bright)

    # Vẽ thân mây trung gian
    for dx, dy, r, lt in clusters:
        if lt in (1, 2):
            x, y, rad = cx + dx * scale, cy + dy * scale, r * 0.96 * scale
            cd.ellipse((x - rad, y - rad, x + rad, y + rad), fill=c_rim if lt == 2 else c_mid)

    # Vẽ lõi tối dưới đáy mây tạo khối 3D dày dặn như ảnh chụp
    for dx, dy, r, lt in clusters:
        if lt in (0, 1):
            x, y, rad = cx + dx * scale, cy + (dy + 12) * scale, r * 1.05 * scale
            cd.ellipse((x - rad, y - rad, x + rad, y + rad), fill=c_deep)

    # Tạo vân sần bồng bềnh tự nhiên bằng các búi mây nhỏ đan xen
    rng = random.Random(int(cx * 10 + cy))
    for _ in range(38):
        ox = rng.uniform(-95, 95) * scale
        oy = rng.uniform(-38, 22) * scale
        orad = rng.uniform(12, 26) * scale
        col = c_rim if oy < -10 * scale else c_mid
        cd.ellipse((cx + ox - orad, cy + oy - orad, cx + ox + orad, cy + oy + orad), fill=col)

    cloud_tex = cloud_tex.filter(ImageFilter.GaussianBlur(6.5))
    return Image.alpha_composite(base, cloud_tex)


def draw_3d_cloud(base, cx, cy, scale=1.0, dark=False):
    if dark:
        return draw_cumulus_3d_cloud(base, cx, cy, scale=scale, night_silver=True)
    return draw_cumulus_3d_cloud(base, cx, cy, scale=scale, night_silver=False)


def draw_3d_sun(base, cx, cy, r=46, soft=False):
    glow_r = r * (1.8 if soft else 2.2)
    glow_alpha = 85 if soft else 140
    base = add_soft_glow(base, cx, cy, glow_r, (253, 224, 71, glow_alpha), blur=26)
    sun = new_canvas()
    d = ImageDraw.Draw(sun)
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(250, 204, 21, 245))
    d.ellipse((cx - r * 0.80, cy - r * 0.80, cx + r * 0.80, cy + r * 0.80), fill=(254, 249, 195, 252))
    sun = sun.filter(ImageFilter.GaussianBlur(1.5))
    return Image.alpha_composite(base, sun)


def build_photoreal_moon_sprite(size=360):
    """
    Tạo đĩa Mặt Trăng ảnh chụp thiên văn 360x360 siêu chi tiết giống 404.jpg & 405.png:
    - Bề mặt loang vân địa chất tự nhiên (Lunar Maria & Highlands)
    - Hàng chục miệng hố thiên thạch lớn nhỏ + tia phóng xạ sáng Tycho
    - Đổ bóng cầu 3D mềm mại ở rìa
    """
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    cx, cy, r = size / 2.0, size / 2.0, size * 0.45

    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse((cx - r, cy - r, cx + r, cy + r), fill=255)
    mask = mask.filter(ImageFilter.GaussianBlur(1.2))

    # 1. Nền cao nguyên sáng bạc tự nhiên
    surf = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    sd = ImageDraw.Draw(surf)
    sd.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(242, 242, 240, 255))

    # 2. Các vùng biển trăng (Lunar Maria) phân bố đúng theo bản đồ Mặt Trăng thật
    maria = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    md = ImageDraw.Draw(maria)
    rng = random.Random(19690720)

    # Các biển lớn: Oceanus Procellarum, Mare Imbrium, Mare Serenitatis, Mare Tranquillitatis, Mare Crisium
    major_maria = [
        (-0.38, -0.10, 0.34, 0.42, (145, 148, 155, 115)),  # Procellarum
        (-0.14, -0.32, 0.30, 0.25, (132, 136, 144, 125)),  # Imbrium
        (0.14, -0.24, 0.22, 0.20, (138, 142, 150, 120)),   # Serenitatis
        (0.28, -0.06, 0.24, 0.22, (130, 134, 142, 125)),   # Tranquillitatis
        (0.46, -0.22, 0.12, 0.14, (125, 129, 138, 130)),   # Crisium
        (0.32, 0.16, 0.20, 0.18, (140, 144, 152, 110)),    # Fecunditatis & Nectaris
        (-0.22, 0.22, 0.26, 0.22, (150, 154, 160, 95)),    # Nubium
    ]
    for dx, dy, rw, rh, col in major_maria:
        bx, by = cx + dx * r, cy + dy * r
        md.ellipse((bx - rw * r, by - rh * r, bx + rw * r, by + rh * r), fill=col)

    # Thêm 65 đốm vân địa chất loang lổ ngẫu nhiên để bề mặt tự nhiên như ảnh chụp
    for _ in range(65):
        ang = rng.uniform(0, 2 * math.pi)
        dist = rng.uniform(0, 0.85) * r
        px = cx + math.cos(ang) * dist
        py = cy + math.sin(ang) * dist
        pr = rng.uniform(0.05, 0.16) * r
        shade = rng.randint(128, 185)
        alpha = rng.randint(45, 95)
        md.ellipse((px - pr, py - pr, px + pr, py + pr), fill=(shade, shade + 2, shade + 5, alpha))

    maria = maria.filter(ImageFilter.GaussianBlur(6.5))
    surf = Image.alpha_composite(surf, maria)

    # 3. Hệ thống tia sáng phóng xạ từ hố Tycho (cực Nam) & Copernicus
    rays = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    rd = ImageDraw.Draw(rays)
    tx, ty = cx - 0.10 * r, cy + 0.56 * r
    for deg in range(0, 360, 18):
        rad = math.radians(deg + rng.uniform(-5, 5))
        length = rng.uniform(0.35, 0.85) * r
        rd.line([(tx, ty), (tx + math.cos(rad) * length, ty + math.sin(rad) * length)],
                fill=(255, 255, 255, 65), width=2)
    rays = rays.filter(ImageFilter.GaussianBlur(2.0))
    surf = Image.alpha_composite(surf, rays)

    # 4. Miệng hố thiên thạch có vành sáng & lòng hố nổi khối
    craters = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    cd = ImageDraw.Draw(craters)
    cd.ellipse((tx - 9, ty - 9, tx + 9, ty + 9), fill=(255, 255, 255, 200), outline=(140, 145, 152, 160), width=2)

    for _ in range(36):
        ang = rng.uniform(0, 2 * math.pi)
        dist = rng.uniform(0.08, 0.88) * r
        px = cx + math.cos(ang) * dist
        py = cy + math.sin(ang) * dist
        cr = rng.uniform(2.5, 7.5)
        cd.ellipse((px - cr, py - cr, px + cr, py + cr),
                   fill=(228, 230, 234, 130), outline=(135, 140, 148, 135), width=1)
    craters = craters.filter(ImageFilter.GaussianBlur(1.2))
    surf = Image.alpha_composite(surf, craters)

    # 5. Đổ bóng cầu 3D ở rìa ngoài tạo độ cong khối cầu thật
    sphere_shade = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ssd = ImageDraw.Draw(sphere_shade)
    ssd.ellipse((cx - r, cy - r, cx + r, cy + r), outline=(90, 98, 112, 145), width=10)
    sphere_shade = sphere_shade.filter(ImageFilter.GaussianBlur(6))
    surf = Image.alpha_composite(surf, sphere_shade)

    return Image.composite(surf, im, mask)


def draw_realistic_moon(base, cx, cy, r=54, illum=1.0, waning=True):
    base = add_soft_glow(base, cx, cy, r * 1.95, (254, 243, 199, int(125 * max(0.45, illum))), blur=24)
    sprite = build_photoreal_moon_sprite(int(r * 2.4))
    sx = int(cx - sprite.width / 2)
    sy = int(cy - sprite.height / 2)
    base.paste(sprite, (sx, sy), sprite)
    return base


def draw_chrysanthemum_firework_3d(base, fx, fy, radius, c_core, c_mid, c_tip):
    base = add_soft_glow(base, fx, fy, radius * 1.35, (*c_mid[:3], 130), blur=28)
    fw = new_canvas()
    d = ImageDraw.Draw(fw)

    rng = random.Random(int(fx * 100 + fy))
    for i in range(36):
        deg = i * 10 + rng.uniform(-2.5, 2.5)
        rad = math.radians(deg)
        scale_len = rng.uniform(0.68, 1.05)
        L = radius * scale_len

        pts = []
        for step in range(6):
            t = step / 5.0
            px = fx + math.cos(rad) * (L * t)
            py = fy + math.sin(rad) * (L * t) + (t * t) * (radius * 0.18)
            pts.append((px, py))

        col = c_mid if i % 2 == 0 else c_tip
        d.line(pts, fill=col, width=3 if i % 3 == 0 else 2)

        ex, ey = pts[-1]
        d.ellipse((ex - 3.5, ey - 3.5, ex + 3.5, ey + 3.5), fill=(255, 255, 255, 255))
        d.ellipse((ex - 5.5, ey - 5.5, ex + 5.5, ey + 5.5), fill=(*col[:3], 140))

    d.ellipse((fx - 9, fy - 9, fx + 9, fy + 9), fill=c_core)
    fw = fw.filter(ImageFilter.GaussianBlur(0.8))
    return Image.alpha_composite(base, fw)


def draw_3d_blossom(draw, cx, cy, r, petal_col, inner_col, center_col):
    for i in range(5):
        ang = math.radians(i * 72 - 18)
        px = cx + math.cos(ang) * r * 0.56
        py = cy + math.sin(ang) * r * 0.56 + 2
        draw.ellipse((px - r * 0.50, py - r * 0.50, px + r * 0.50, py + r * 0.50), fill=(60, 20, 10, 90))
    for i in range(5):
        ang = math.radians(i * 72 - 18)
        px = cx + math.cos(ang) * r * 0.56
        py = cy + math.sin(ang) * r * 0.56
        draw.ellipse((px - r * 0.48, py - r * 0.48, px + r * 0.48, py + r * 0.48), fill=petal_col)
        draw.ellipse((px - r * 0.30, py - r * 0.30, px + r * 0.30, py + r * 0.30), fill=inner_col)
    draw.ellipse((cx - r * 0.24, cy - r * 0.24, cx + r * 0.24, cy + r * 0.24), fill=center_col)


def draw_star_lantern(base, cx, cy, r=16):
    base = add_soft_glow(base, cx, cy, r * 1.9, (250, 204, 21, 130), blur=12)
    lan = new_canvas()
    d = ImageDraw.Draw(lan)
    d.line((cx, cy - r * 1.6, cx, cy - r), fill=(253, 224, 71, 240), width=2)
    pts = []
    for i in range(10):
        rad = r if i % 2 == 0 else r * 0.42
        ang = math.radians(i * 36 - 90)
        pts.append((cx + math.cos(ang) * rad, cy + math.sin(ang) * rad))
    d.polygon(pts, fill=(239, 68, 68, 245), outline=(254, 240, 138, 255))
    d.ellipse((cx - r * 0.25, cy - r * 0.25, cx + r * 0.25, cy + r * 0.25), fill=(254, 249, 195, 255))
    return Image.alpha_composite(base, lan)


def draw_lantern(base, lx, ly, scale=1.0):
    base = add_soft_glow(base, lx, ly, 44 * scale, (239, 68, 68, 125), blur=18)
    lan = new_canvas()
    d = ImageDraw.Draw(lan)
    d.line((lx, ly - 35 * scale, lx, ly - 18 * scale), fill=(250, 204, 21, 255), width=3)
    d.ellipse((lx - 22 * scale, ly - 20 * scale, lx + 22 * scale, ly + 20 * scale), fill=(220, 38, 38, 250))
    d.ellipse((lx - 12 * scale, ly - 18 * scale, lx + 12 * scale, ly + 18 * scale), fill=(248, 113, 113, 215))
    d.rectangle((lx - 11 * scale, ly - 23 * scale, lx + 11 * scale, ly - 17 * scale), fill=(250, 204, 21, 255))
    d.rectangle((lx - 11 * scale, ly + 17 * scale, lx + 11 * scale, ly + 23 * scale), fill=(250, 204, 21, 255))
    d.line((lx, ly + 23 * scale, lx, ly + 38 * scale), fill=(250, 204, 21, 255), width=2)
    return Image.alpha_composite(base, lan)


def build_all():
    # 1. SUN
    im = draw_3d_sun(new_canvas(), 625, 126, r=46, soft=False)
    im = draw_3d_cloud(im, 480, 155, scale=0.78, dark=False)
    im.save(f"{OUT_DIR}/art_sun.png")

    # 2. SUN_CLOUD
    im = draw_3d_sun(new_canvas(), 645, 118, r=38, soft=True)
    im = draw_3d_cloud(im, 535, 145, scale=1.02, dark=False)
    im = draw_3d_cloud(im, 690, 158, scale=0.86, dark=False)
    im.save(f"{OUT_DIR}/art_sun_cloud.png")

    # 3. MOON SURFACE SPRITE (Ảnh chụp bề mặt Mặt Trăng 360x360)
    moon_sprite = build_photoreal_moon_sprite(360)
    moon_sprite.save(f"{OUT_DIR}/art_moon_surface.png")

    # 4. NIGHT CLOUDS (Mây tích cuồn cuộn viền bạc ánh trăng giống 404.jpg & 405.png)
    im_nc = draw_cumulus_3d_cloud(new_canvas(), 555, 156, scale=0.92, night_silver=True)
    im_nc = draw_cumulus_3d_cloud(im_nc, 705, 148, scale=1.05, night_silver=True)
    im_nc.save(f"{OUT_DIR}/art_night_clouds.png")

    # 5. CLOUD
    im = draw_3d_cloud(new_canvas(), 430, 132, scale=1.02, dark=True)
    im = draw_3d_cloud(im, 580, 122, scale=1.18, dark=True)
    im = draw_3d_cloud(im, 735, 142, scale=0.95, dark=True)
    im.save(f"{OUT_DIR}/art_cloud.png")

    # 6. RAIN & THUNDER
    im_rain = draw_3d_cloud(new_canvas(), 635, 114, scale=1.05, dark=True)
    im_rain = draw_3d_cloud(im_rain, 745, 122, scale=1.15, dark=True)
    im_rain.save(f"{OUT_DIR}/art_rain.png")

    im_th = draw_3d_cloud(new_canvas(), 635, 114, scale=1.08, dark=True)
    im_th = draw_3d_cloud(im_th, 745, 122, scale=1.18, dark=True)
    im_th.save(f"{OUT_DIR}/art_thunder.png")

    # 7. TET
    im = add_soft_glow(new_canvas(), 620, 145, 250, (185, 28, 28, 125), blur=45)
    im = draw_chrysanthemum_firework_3d(im, 535, 112, 86, (255, 255, 255, 255), (253, 224, 71, 245), (244, 63, 94, 240))
    im = draw_chrysanthemum_firework_3d(im, 705, 96, 70, (255, 255, 255, 255), (253, 164, 175, 245), (103, 232, 249, 240))
    im = draw_lantern(im, 420, 54, scale=0.78)
    im = draw_lantern(im, 805, 54, scale=0.76)

    branches = new_canvas()
    bd = ImageDraw.Draw(branches)
    wood_col = (92, 45, 22, 245)

    bd.line([(0, 18), (68, 36), (125, 58)], fill=wood_col, width=5)
    bd.line([(55, 32), (88, 64)], fill=wood_col, width=3)
    draw_3d_blossom(bd, 125, 58, 14, (253, 164, 175, 255), (254, 205, 211, 255), (225, 29, 72, 255))
    draw_3d_blossom(bd, 88, 64, 12, (251, 113, 133, 255), (253, 164, 175, 255), (253, 224, 71, 255))
    draw_3d_blossom(bd, 42, 34, 13, (253, 164, 175, 255), (255, 228, 230, 255), (225, 29, 72, 255))

    bd.line([(W, 20), (W - 72, 38), (W - 135, 62)], fill=wood_col, width=5)
    bd.line([(W - 60, 34), (W - 95, 68)], fill=wood_col, width=3)
    draw_3d_blossom(bd, W - 135, 62, 15, (250, 204, 21, 255), (254, 240, 138, 255), (180, 83, 9, 255))
    draw_3d_blossom(bd, W - 95, 68, 13, (253, 224, 71, 255), (254, 249, 195, 255), (217, 119, 6, 255))
    draw_3d_blossom(bd, W - 44, 34, 14, (250, 204, 21, 255), (254, 240, 138, 255), (180, 83, 9, 255))

    bd.line([(0, H - 18), (62, H - 36), (112, H - 52)], fill=wood_col, width=4)
    draw_3d_blossom(bd, 112, H - 52, 13, (253, 224, 71, 250), (254, 249, 195, 255), (217, 119, 6, 255))
    draw_3d_blossom(bd, 56, H - 36, 12, (250, 204, 21, 250), (254, 240, 138, 255), (180, 83, 9, 255))

    bd.line([(W, H - 18), (W - 66, H - 38), (W - 118, H - 54)], fill=wood_col, width=4)
    draw_3d_blossom(bd, W - 118, H - 54, 13, (253, 164, 175, 250), (255, 228, 230, 255), (225, 29, 72, 255))
    draw_3d_blossom(bd, W - 58, H - 36, 12, (251, 113, 133, 250), (253, 164, 175, 255), (253, 224, 71, 255))

    im = Image.alpha_composite(im, branches)
    im.save(f"{OUT_DIR}/art_tet.png")

    # 8. NATIONAL
    im = add_soft_glow(new_canvas(), 620, 145, 200, (185, 28, 28, 115), blur=40)
    im = draw_chrysanthemum_firework_3d(im, 465, 102, 74, (255, 255, 255, 255), (253, 224, 71, 245), (251, 146, 60, 240))
    d = ImageDraw.Draw(im)
    fx, fy, fw, fh = 550, 82, 175, 116
    d.rounded_rectangle((fx, fy, fx + fw, fy + fh), radius=10, fill=(220, 38, 38, 245))
    scx, scy = fx + fw / 2, fy + fh / 2
    pts = []
    for i in range(10):
        rad_s = 34 if i % 2 == 0 else 13
        ang = math.radians(i * 36 - 90)
        pts.append((scx + math.cos(ang) * rad_s, scy + math.sin(ang) * rad_s))
    d.polygon(pts, fill=(250, 204, 21, 255))
    im.save(f"{OUT_DIR}/art_national.png")

    # 9. MID_AUTUMN
    mcx, mcy, mr = 625, 114, 52
    im = draw_realistic_moon(new_canvas(), mcx, mcy, r=mr, illum=1.0, waning=True)

    sil = new_canvas()
    sd = ImageDraw.Draw(sil)
    sil_col = (120, 53, 15, 145)
    sd.pieslice((mcx - mr, mcy - mr, mcx + mr, mcy + mr), 15, 165, fill=sil_col)
    sd.line([(mcx + 22, mcy + 34), (mcx + 18, mcy + 8), (mcx + 6, mcy - 8)], fill=sil_col, width=5)
    sd.line([(mcx + 18, mcy + 14), (mcx + 34, mcy + 2)], fill=sil_col, width=4)
    for bx, by, br in [(mcx + 8, mcy - 12, 15), (mcx + 24, mcy - 10, 14), (mcx + 36, mcy - 2, 12), (mcx - 4, mcy - 4, 11)]:
        sd.ellipse((bx - br, by - br, bx + br, by + br), fill=sil_col)
    sd.ellipse((mcx + 2, mcy + 18, mcx + 10, mcy + 26), fill=sil_col)
    sd.rounded_rectangle((mcx + 1, mcy + 26, mcx + 12, mcy + 36), radius=3, fill=sil_col)
    sd.ellipse((mcx - 28, mcy - 18, mcx - 21, mcy - 11), fill=sil_col)
    sd.polygon([(mcx - 25, mcy - 10), (mcx - 32, mcy + 8), (mcx - 18, mcy + 6)], fill=sil_col)
    sd.arc((mcx - 42, mcy - 22, mcx - 12, mcy + 4), 160, 340, fill=sil_col, width=2)

    sil = sil.filter(ImageFilter.GaussianBlur(1.0))
    im = Image.alpha_composite(im, sil)

    im = draw_star_lantern(im, 205, 198, r=15)
    im = draw_lantern(im, 372, 198, scale=0.55)
    im = draw_star_lantern(im, 540, 198, r=15)
    im = draw_lantern(im, 708, 198, scale=0.55)
    im.save(f"{OUT_DIR}/art_mid_autumn.png")

    # 10. XMAS
    im = add_soft_glow(new_canvas(), 665, 135, 190, (6, 95, 70, 125), blur=40)
    tree = new_canvas()
    d = ImageDraw.Draw(tree)
    tx, by = 668, 206
    d.rectangle((tx - 11, by - 14, tx + 11, by + 18), fill=(120, 53, 15, 245))
    tiers = [(by - 12, 72, 50), (by - 42, 58, 46), (by - 70, 44, 42), (by - 96, 30, 36)]
    for ty, hw, th in tiers:
        d.polygon([(tx, ty - th), (tx - hw, ty), (tx + hw, ty)], fill=(6, 95, 70, 245))
        d.polygon([(tx, ty - th), (tx - hw * 0.85, ty - 4), (tx + hw * 0.85, ty - 4)], fill=(16, 185, 129, 235))
        d.polygon([(tx, ty - th), (tx - hw * 0.36, ty - th * 0.58), (tx + hw * 0.36, ty - th * 0.58)], fill=(255, 255, 255, 220))

    d.arc((tx - 46, by - 82, tx + 46, by - 54), 15, 165, fill=(253, 224, 71, 235), width=3)
    d.arc((tx - 60, by - 52, tx + 60, by - 22), 15, 165, fill=(253, 224, 71, 235), width=3)

    ornaments = [
        (tx - 18, by - 84, (239, 68, 68, 255)),
        (tx + 16, by - 76, (250, 204, 21, 255)),
        (tx - 30, by - 54, (56, 189, 248, 255)),
        (tx + 8, by - 50, (239, 68, 68, 255)),
        (tx + 34, by - 46, (250, 204, 21, 255)),
        (tx - 42, by - 24, (250, 204, 21, 255)),
        (tx - 10, by - 22, (56, 189, 248, 255)),
        (tx + 24, by - 20, (239, 68, 68, 255)),
        (tx + 48, by - 18, (167, 243, 208, 255)),
    ]
    for ox, oy, ocol in ornaments:
        d.ellipse((ox - 5, oy - 5, ox + 5, oy + 5), fill=ocol, outline=(255, 255, 255, 200))

    sy = by - 134
    s_pts = []
    for i in range(10):
        sr = 15 if i % 2 == 0 else 6
        ang = math.radians(i * 36 - 90)
        s_pts.append((tx + math.cos(ang) * sr, sy + math.sin(ang) * sr))
    d.polygon(s_pts, fill=(254, 240, 138, 255), outline=(245, 158, 11, 255))

    d.rounded_rectangle((tx - 46, by + 2, tx - 22, by + 20), radius=3, fill=(220, 38, 38, 245))
    d.line([(tx - 34, by + 2), (tx - 34, by + 20)], fill=(253, 224, 71, 255), width=3)
    d.rounded_rectangle((tx + 22, by + 4, tx + 44, by + 20), radius=3, fill=(37, 99, 235, 245))
    d.line([(tx + 33, by + 4), (tx + 33, by + 20)], fill=(254, 240, 138, 255), width=3)

    im = Image.alpha_composite(im, tree)
    im.save(f"{OUT_DIR}/art_xmas.png")


if __name__ == "__main__":
    build_all()
    print("Generated photorealistic moon & silver-lining cumulus clouds successfully.")
