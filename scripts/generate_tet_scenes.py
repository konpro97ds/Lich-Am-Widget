"""
Sinh TOÀN BỘ cảnh Tết / Quốc khánh / Năm mới đứng trên dải lịch kính lỏng.

Chạy:
    python scripts/generate_tet_scenes.py [ảnh_gia_đình_gốc]

Mặc định đọc scripts/assets/tet_family_source.jpg (ảnh minh họa gia đình). Hãy dùng
bản gốc CÓ GIẤY PHÉP, không watermark, độ phân giải cao để hình sắc nét hơn.

Kết quả
  drawable-nodpi/tet_scene_empty.png   23-24 tháng Chạp: cây mai
  drawable-nodpi/tet_scene_clean.png   25 Chạp -> trước Giao Thừa: ông bà dọn nhà
  drawable-nodpi/tet_scene_full.png    Giao Thừa -> mùng 4: cả nhà, mai nở rộ, nồi bánh chưng
  drawable-nodpi/tet_scene_sad.png     mùng 5: ông bà buồn hiu
  drawable-nodpi/scene_new_year.png    1/1 dương lịch: chữ Happy New Year
  drawable/anim_scene_*.xml            hiệu ứng động đặt khớp từng cảnh (lửa, mai rơi, chổi, mưa buồn, cờ...)
  drawable/anim_tet_hangings.xml       vật trang trí Tết đung đưa ở cuối dải lịch

Tất cả ảnh cảnh có cùng khung 960x448 (tỉ lệ 360:168) và hiệu ứng động dùng cùng hệ toạ độ
360x168, nên chồng khít lên nhau ở mọi kích thước widget.
"""
import json
import math
import os
import random
import subprocess
import sys

import cv2
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
from scipy import ndimage as ndi

SRC = sys.argv[1] if len(sys.argv) > 1 else "scripts/assets/tet_family_source.jpg"
PNG_DIR = "app/src/main/res/drawable-nodpi"
XML_DIR = "app/src/main/res/drawable"
os.makedirs(PNG_DIR, exist_ok=True)
os.makedirs(XML_DIR, exist_ok=True)

CW, CH = 960, 448                 # khung cảnh (px)  = 360 x 168 đơn vị vector
K = 360.0 / CW                    # px -> đơn vị vector

# --- màu nền trong ảnh gốc (RGB) ---
CREAM, CIRCLE, SHADOW = (252, 248, 239), (254, 232, 208), (243, 199, 167)
SHADOW_MIN_Y = 498
CIRCLE_ALPHA, SHADOW_ALPHA = 0.17, 0.26

ART_H = 436                        # chiều cao tranh gia đình trên khung
ART_LEFT = 205
GROUND = CH - 10                   # mặt đất trên khung
POT_X = 786                        # tâm nồi bánh chưng
POT_SCALE = 0.70                   # nồi nhỏ lại cho cân với người


def u(px):
    return round(px * K, 2)


# ============================================================================
# 1) TÁCH ẢNH GIA ĐÌNH THÀNH LỚP
# ============================================================================
def lab_of(rgb):
    px = np.array([[[rgb[2], rgb[1], rgb[0]]]], np.float32) / 255
    return cv2.cvtColor(px, cv2.COLOR_BGR2Lab)[0, 0]


def over(dst_rgb, dst_a, src_rgb, src_a):
    out_a = src_a + dst_a * (1 - src_a)
    safe = np.maximum(out_a, 1e-6)[..., None]
    out_rgb = (src_rgb * src_a[..., None] + dst_rgb * dst_a[..., None] * (1 - src_a[..., None])) / safe
    return out_rgb, out_a


def extract_layers():
    bgr = cv2.imread(SRC)
    if bgr is None:
        raise SystemExit(f"Không đọc được ảnh: {SRC}")
    H, W = bgr.shape[:2]
    rgb = cv2.cvtColor(bgr, cv2.COLOR_BGR2RGB)
    lab = cv2.cvtColor(bgr.astype(np.float32) / 255, cv2.COLOR_BGR2Lab)
    dc = np.linalg.norm(lab - lab_of(CREAM), axis=2)
    dk = np.linalg.norm(lab - lab_of(CIRCLE), axis=2)
    ds = np.linalg.norm(lab - lab_of(SHADOW), axis=2)
    yy = np.arange(H)[:, None] * np.ones((1, W))
    shadow_ok = yy >= SHADOW_MIN_Y * H / 626
    ds_m = np.where(shadow_ok, ds, 1e9)
    dmin = np.minimum(np.minimum(dc, dk), ds_m)

    bgl = dmin <= 7
    n, lbl, st, _ = cv2.connectedComponentsWithStats(bgl.astype(np.uint8), connectivity=4)
    tiny = np.isin(lbl, [i for i in range(1, n) if st[i, 4] < 40])
    alpha = np.clip((dmin - 5) / 7.0, 0, 1)
    alpha[(~bgl) & (dmin > 7)] = 1.0
    alpha[tiny] = 1.0

    # Quần của mẹ màu be (239,217,196) rất gần màu nền/vòng tròn nên bị tách mất -> ép giữ nguyên
    pants = np.array([(474, 482), (531, 482), (531, 522), (525, 528), (499, 528), (495, 526), (474, 520)], np.float32)
    pants = pants * np.array([W / 626.0, H / 626.0], np.float32)
    pants_mask = np.zeros((H, W), np.uint8)
    cv2.fillPoly(pants_mask, [pants.astype(np.int32)], 1)
    alpha[pants_mask > 0] = 1.0
    core = alpha > 0.98
    idx = ndi.distance_transform_edt(~core, return_distances=False, return_indices=True)
    clean = rgb[idx[0], idx[1]].astype(np.float32)
    clean[core] = rgb[core]

    fg_u8 = (alpha > 0.5).astype(np.uint8)
    opened = cv2.morphologyEx(fg_u8, cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (17, 17)))
    n2, lbl2, st2, _ = cv2.connectedComponentsWithStats(opened, connectivity=8)
    sy = H / 626.0
    ids = [i for i in range(1, n2) if st2[i][4] > 4000 and (st2[i][1] + st2[i][3]) > H * 0.72]
    ids.sort(key=lambda i: st2[i][0])
    if len(ids) < 2:
        raise SystemExit("Không tách được 2 nhóm người (ông bà / bố mẹ con).")
    cores = np.zeros((H, W), np.int32)
    cores[lbl2 == ids[0]] = 1
    for i in ids[1:]:
        cores[lbl2 == i] = 2
    low = (np.arange(H)[:, None] >= int(440 * sy)) & (alpha > 0.02)
    dist_core, nidx = ndi.distance_transform_edt(cores == 0, return_distances=True, return_indices=True)
    nearest = cores[nidx[0], nidx[1]]
    people = ((dist_core <= 9) | low) & (alpha > 0.02)
    gp_mask, pk_mask = people & (nearest == 1), people & (nearest == 2)
    split_x = (int(np.where(gp_mask.any(axis=0))[0].max()) + int(np.where(pk_mask.any(axis=0))[0].min())) // 2
    left = (np.arange(W)[None, :] * np.ones((H, 1))) < split_x

    circ_vis = (dk <= 7).astype(np.uint8)
    nc, lc, sc, _ = cv2.connectedComponentsWithStats(circ_vis, connectivity=8)
    circ_vis = np.isin(lc, [i for i in range(1, nc) if sc[i, 4] >= 600]).astype(np.uint8)
    hull = cv2.convexHull(cv2.findNonZero(circ_vis))
    circ_full = np.zeros((H, W), np.uint8)
    cv2.fillConvexPoly(circ_full, hull, 1)
    circ_full = cv2.GaussianBlur(circ_full.astype(np.float32), (0, 0), 9)

    shadow_px = (ds_m <= 7) & (alpha < 0.5)
    shadow_a = cv2.GaussianBlur(shadow_px.astype(np.float32), (0, 0), 1.0) * SHADOW_ALPHA

    trunk_col = (158, 102, 72)
    trunk = np.zeros((H, W), np.uint8)
    poly = np.array([(349, 318), (357, 318), (361, 420), (364, 512), (368, 530), (350, 530), (354, 512), (353, 420)],
                    np.float32) * np.array([W / 626.0, H / 626.0], np.float32)
    cv2.fillPoly(trunk, [poly.astype(np.int32)], 1)
    trunk_a = cv2.GaussianBlur(trunk.astype(np.float32), (0, 0), 0.9)

    def solid(c):
        return np.full((H, W, 3), c, np.float32)

    base_rgb, base_a = solid(CIRCLE), circ_full * CIRCLE_ALPHA
    base_rgb, base_a = over(base_rgb, base_a, solid(trunk_col), trunk_a)
    rest_a = np.where(people, 0.0, alpha).astype(np.float32)
    base_rgb, base_a = over(base_rgb, base_a, clean, rest_a)

    return dict(
        W=W, H=H, base=(base_rgb, base_a), clean=clean, alpha=alpha, people=people,
        gp=np.where(gp_mask, alpha, 0.0).astype(np.float32),
        pk=np.where(pk_mask, alpha, 0.0).astype(np.float32),
        sh_gp=shadow_a * left, sh_pk=shadow_a * (~left), rgb=rgb,
    )


def add_blossoms(L, count=220, seed=7):
    """Thêm thật nhiều hoa mai lên cành (cây 'đầy hoa')."""
    W, H = L["W"], L["H"]
    rng = random.Random(seed)
    base_rgb, base_a = L["base"]
    brown = np.linalg.norm(L["rgb"].astype(np.float32) - np.array([158, 102, 72], np.float32), axis=2) < 38
    ys, xs = np.where(brown & (L["alpha"] > 0.9) & (~L["people"]) & (np.arange(H)[:, None] < 340 * H / 626))
    if len(xs) == 0:
        return L
    SS = 3
    layer = Image.new("RGBA", (W * SS, H * SS), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for _ in range(count):
        k = rng.randrange(len(xs))
        cx = (xs[k] + rng.uniform(-3, 3)) * SS
        cy = (ys[k] + rng.uniform(-3, 3)) * SS
        r = rng.uniform(4.2, 7.4) * SS * (W / 626.0)
        rot = rng.uniform(0, 2 * math.pi)
        col = rng.choice([(255, 214, 40), (255, 222, 70), (255, 205, 25)])
        for p in range(5):
            a = rot + p * 2 * math.pi / 5
            px, py = cx + math.cos(a) * r * 0.62, cy + math.sin(a) * r * 0.62
            d.ellipse((px - r * 0.52, py - r * 0.52, px + r * 0.52, py + r * 0.52), fill=col + (255,))
        d.ellipse((cx - r * 0.28, cy - r * 0.28, cx + r * 0.28, cy + r * 0.28), fill=(255, 150, 20, 255))
    layer = layer.resize((W, H), Image.LANCZOS)
    arr = np.array(layer).astype(np.float32)
    f_rgb, f_a = arr[..., :3], arr[..., 3] / 255.0
    base_rgb, base_a = over(base_rgb, base_a, f_rgb, f_a)
    L = dict(L)
    L["base"] = (base_rgb, base_a)
    return L


def compose(L, stage, dark=False):
    """stage: 'empty' | 'clean' | 'full' | 'sad'  -> ảnh RGBA (theo toạ độ ảnh gốc)."""
    H, W = L["H"], L["W"]
    r, a = L["base"][0].copy(), L["base"][1].copy()
    clean = L["clean"]
    dark_c = np.full((H, W, 3), (70, 24, 12), np.float32)
    if stage in ("clean", "full", "sad"):
        r, a = over(r, a, dark_c, L["sh_gp"])
        r, a = over(r, a, clean, L["gp"])
    if stage == "full":
        r, a = over(r, a, dark_c, L["sh_pk"])
        r, a = over(r, a, clean, L["pk"])
    if stage == "sad":                                   # u ám: bớt sắc, tối đi
        gray = r.mean(axis=2, keepdims=True)
        r = (r * 0.45 + gray * 0.55) * 0.86
        r[..., 2] = np.minimum(255, r[..., 2] * 1.06)
    return np.dstack([np.clip(r, 0, 255), np.clip(a, 0, 1) * 255]).astype(np.uint8)


# ============================================================================
# 2) KHUNG CẢNH 960x448 + CÁC VẬT PHẨM VẼ THÊM
# ============================================================================
class Layout:
    pass


def place_on_canvas(img_rgba, crop):
    x0, y0, x1, y1 = crop
    art = Image.fromarray(img_rgba[y0:y1, x0:x1], "RGBA")
    s = ART_H / float(y1 - y0)
    art = art.resize((int(round((x1 - x0) * s)), ART_H), Image.LANCZOS)
    canvas = Image.new("RGBA", (CW, CH), (0, 0, 0, 0))
    canvas.alpha_composite(art, (ART_LEFT, GROUND + 2 - ART_H))
    return canvas, s


def cv_pt(ox, oy, crop, s):
    x0, y0, x1, y1 = crop
    return ART_LEFT + (ox - x0) * s, (GROUND + 2 - ART_H) + (oy - y0) * s


def draw_pot_scene(canvas):
    """Nồi bánh chưng đặt trên ba hòn đá, củi đang cháy, bánh chưng bên cạnh."""
    SS = 2
    layer = Image.new("RGBA", (CW * SS, CH * SS), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    S = lambda v: v * SS
    G, px = GROUND, POT_X

    # ánh lửa hắt xuống đất
    glow = Image.new("RGBA", (CW * SS, CH * SS), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((S(px - 135), S(G - 34), S(px + 135), S(G + 8)), fill=(255, 140, 40, 120))
    glow = glow.filter(ImageFilter.GaussianBlur(S(9)))
    layer.alpha_composite(glow)
    d = ImageDraw.Draw(layer)

    # củi (hai thanh gỗ bắt chéo)
    for (xa, ya, xb, yb) in ((px - 74, G - 4, px + 58, G - 24), (px + 72, G - 5, px - 56, G - 24)):
        d.line((S(xa), S(ya), S(xb), S(yb)), fill=(88, 52, 30, 255), width=S(13))
        d.line((S(xa), S(ya - 3), S(xb), S(yb - 3)), fill=(126, 80, 46, 255), width=S(4))
        d.ellipse((S(xb - 7), S(yb - 7), S(xb + 7), S(yb + 7)), fill=(150, 100, 60, 255))
    # than hồng
    for cx_, cy_ in ((px - 36, G - 8), (px + 4, G - 5), (px + 40, G - 9)):
        d.ellipse((S(cx_ - 10), S(cy_ - 6), S(cx_ + 10), S(cy_ + 6)), fill=(255, 96, 28, 235))

    # ba hòn đá kê nồi
    for sx, w, h in ((px - 78, 40, 52), (px + 78, 40, 52), (px, 36, 40)):
        top = G - h
        d.rounded_rectangle((S(sx - w / 2), S(top), S(sx + w / 2), S(G + 2)), radius=S(11), fill=(112, 104, 98, 255))
        d.rounded_rectangle((S(sx - w / 2 + 5), S(top + 5), S(sx - 2), S(top + 17)), radius=S(5), fill=(158, 150, 142, 255))

    # nồi gang
    top, bot = G - 168, G - 52
    d.polygon([(S(px - 82), S(top + 22)), (S(px + 82), S(top + 22)), (S(px + 70), S(bot)), (S(px - 70), S(bot))],
              fill=(176, 183, 194, 255))
    d.ellipse((S(px - 82), S(bot - 18), S(px + 82), S(bot + 8)), fill=(176, 183, 194, 255))
    d.polygon([(S(px - 62), S(top + 36)), (S(px - 50), S(top + 36)), (S(px - 44), S(bot - 6)), (S(px - 56), S(bot - 6))],
              fill=(240, 244, 250, 170))
    # tai nồi
    for sgn in (-1, 1):
        d.ellipse((S(px + sgn * 82 - 11), S(top + 34), S(px + sgn * 82 + 11), S(top + 56)),
                  outline=(120, 126, 138, 255), width=S(5))
    # miệng nồi + nắp vung
    d.ellipse((S(px - 88), S(top + 8), S(px + 88), S(top + 40)), fill=(214, 220, 230, 255))
    d.ellipse((S(px - 74), S(top + 12), S(px + 74), S(top + 34)), fill=(52, 52, 60, 255))
    d.pieslice((S(px - 78), S(top - 34), S(px + 78), S(top + 38)), 180, 360, fill=(196, 203, 214, 255))
    d.arc((S(px - 78), S(top - 34), S(px + 78), S(top + 38)), 200, 250, fill=(250, 252, 255, 255), width=S(4))
    d.ellipse((S(px - 9), S(top - 46), S(px + 9), S(top - 28)), fill=(214, 168, 70, 255))

    # bánh chưng bên cạnh (vuông, lá dong, dây lạt)
    bx, by, bs = px + 150, G - 6, 74
    d.rounded_rectangle((S(bx - bs / 2), S(by - bs), S(bx + bs / 2), S(by)), radius=S(10), fill=(54, 130, 58, 255))
    d.rounded_rectangle((S(bx - bs / 2 + 4), S(by - bs + 4), S(bx + bs / 2 - 4), S(by - 4)), radius=S(8),
                        outline=(96, 176, 92, 255), width=S(2))
    for off in (-0.22, 0.22):
        d.line((S(bx + off * bs), S(by - bs), S(bx + off * bs), S(by)), fill=(222, 196, 120, 255), width=S(4))
        d.line((S(bx - bs / 2), S(by - bs / 2 + off * bs), S(bx + bs / 2), S(by - bs / 2 + off * bs)),
               fill=(222, 196, 120, 255), width=S(4))
    d.line((S(bx - bs / 2 + 8), S(by - bs + 10), S(bx + bs / 2 - 8), S(by - 12)), fill=(80, 160, 80, 120), width=S(2))
    layer = layer.resize((CW, CH), Image.LANCZOS)
    # thu nhỏ quanh điểm (POT_X, GROUND) để nồi cân với người
    f = POT_SCALE
    small = layer.resize((int(CW * f), int(CH * f)), Image.LANCZOS)
    scaled = Image.new("RGBA", (CW, CH), (0, 0, 0, 0))
    scaled.alpha_composite(small, (int(POT_X - POT_X * f), int(GROUND - GROUND * f)))
    canvas.alpha_composite(scaled)
    return canvas


def draw_table_set(canvas, tx=120):
    """Bộ bàn ghế gỗ Tết xưa: bàn trà thấp phủ khăn đỏ, ấm chén, đĩa mứt, quýt; hai ghế gỗ lưng cao đệm đỏ."""
    SS = 2
    layer = Image.new("RGBA", (CW * SS, CH * SS), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    S = lambda v: v * SS
    G = GROUND
    wood, wood_d, wood_l = (112, 62, 34, 255), (78, 42, 22, 255), (160, 100, 56, 255)
    red, gold = (190, 30, 40, 255), (240, 190, 70, 255)

    def chair(cx, outer):
        seat_y = G - 64
        for dx in (-17, 17):
            d.rectangle((S(cx + dx - 3), S(seat_y), S(cx + dx + 3), S(G)), fill=wood_d)
        d.rounded_rectangle((S(cx - 24), S(seat_y - 8), S(cx + 24), S(seat_y + 3)), radius=S(3), fill=wood)
        d.rounded_rectangle((S(cx - 20), S(seat_y - 13), S(cx + 20), S(seat_y - 6)), radius=S(4), fill=red)
        ox = cx + outer * 20
        d.rectangle((S(ox - 3), S(seat_y - 64), S(ox + 3), S(seat_y)), fill=wood_d)
        d.rounded_rectangle((S(ox - 6), S(seat_y - 70), S(ox + 6), S(seat_y - 60)), radius=S(3), fill=wood)
        for yy in (-50, -38, -26):
            d.rectangle((S(ox - 4), S(seat_y + yy), S(ox + 4), S(seat_y + yy + 5)), fill=wood_l)
        d.line((S(cx - 17), S(seat_y + 14), S(cx + 17), S(seat_y + 14)), fill=wood_d, width=S(3))

    # hai ghế hai bên (lưng ghế quay ra ngoài)
    chair(tx - 82, -1)
    chair(tx + 82, +1)

    # bàn
    top = G - 70
    for dx in (-46, 46):
        d.polygon([(S(tx + dx - 4), S(top + 6)), (S(tx + dx + 4), S(top + 6)), (S(tx + dx + 5), S(G - 8)),
                   (S(tx + dx + (11 if dx > 0 else -11)), S(G)), (S(tx + dx + (-1 if dx > 0 else 1)), S(G))], fill=wood_d)
    d.rectangle((S(tx - 46), S(top + 8), S(tx + 46), S(top + 14)), fill=wood_d)
    d.rounded_rectangle((S(tx - 58), S(top - 8), S(tx + 58), S(top + 8)), radius=S(4), fill=wood)
    d.rectangle((S(tx - 56), S(top - 8), S(tx + 56), S(top - 5)), fill=wood_l)
    # khăn trải đỏ viền vàng
    d.rectangle((S(tx - 34), S(top - 10), S(tx + 34), S(top + 3)), fill=red)
    d.rectangle((S(tx - 34), S(top - 10), S(tx + 34), S(top - 8)), fill=gold)

    # ấm trà sứ trắng sọc xanh
    px_, py_ = tx - 18, top - 10
    d.ellipse((S(px_ - 13), S(py_ - 22), S(px_ + 13), S(py_)), fill=(246, 246, 250, 255))
    d.rectangle((S(px_ - 13), S(py_ - 13), S(px_ + 13), S(py_ - 10)), fill=(60, 110, 190, 255))
    d.ellipse((S(px_ - 6), S(py_ - 27), S(px_ + 6), S(py_ - 20)), fill=(236, 236, 242, 255))
    d.ellipse((S(px_ - 2), S(py_ - 31), S(px_ + 2), S(py_ - 27)), fill=(60, 110, 190, 255))
    d.line((S(px_ + 12), S(py_ - 16), S(px_ + 22), S(py_ - 22)), fill=(236, 236, 242, 255), width=S(4))
    d.arc((S(px_ - 26), S(py_ - 20), S(px_ - 8), S(py_ - 4)), 90, 270, fill=(236, 236, 242, 255), width=S(3))
    # hai chén
    for cx_ in (tx + 2, tx + 14):
        d.pieslice((S(cx_ - 6), S(top - 20), S(cx_ + 6), S(top - 6)), 0, 180, fill=(246, 246, 250, 255))
        d.rectangle((S(cx_ - 6), S(top - 13), S(cx_ + 6), S(top - 11)), fill=(60, 110, 190, 255))
    # đĩa mứt Tết
    mx = tx + 36
    d.ellipse((S(mx - 15), S(top - 8), S(mx + 15), S(top - 1)), fill=(246, 246, 250, 255))
    for k, col in enumerate([(220, 40, 50), (250, 190, 40), (120, 180, 70), (230, 90, 140), (250, 140, 40)]):
        d.ellipse((S(mx - 12 + k * 5.4), S(top - 15 + (k % 2) * 2), S(mx - 6 + k * 5.4), S(top - 8 + (k % 2) * 2)), fill=col + (255,))
    # hai quả quýt
    for qx, qy in ((tx - 43, top - 8), (tx - 33, top - 8)):
        d.ellipse((S(qx - 6), S(qy - 12), S(qx + 6), S(qy)), fill=(246, 140, 30, 255))
        d.ellipse((S(qx - 2), S(qy - 15), S(qx + 3), S(qy - 11)), fill=(70, 150, 60, 255))

    layer = layer.resize((CW, CH), Image.LANCZOS)
    f = 0.96
    small = layer.resize((int(CW * f), int(CH * f)), Image.LANCZOS)
    scaled = Image.new("RGBA", (CW, CH), (0, 0, 0, 0))
    scaled.alpha_composite(small, (int(tx - tx * f), int(G - G * f)))
    canvas.alpha_composite(scaled)
    return canvas


def new_year_canvas():
    img = Image.new("RGBA", (CW, CH), (0, 0, 0, 0))
    try:
        font_path = subprocess.check_output(["fc-match", "-f", "%{file}", "Crimson Text:bold:italic"], text=True)
        font = ImageFont.truetype(font_path, 124)
    except Exception:
        font = ImageFont.load_default()
    text = "Happy New Year"
    tmp = ImageDraw.Draw(img)
    bb = tmp.textbbox((0, 0), text, font=font)
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    x, y = (CW - tw) // 2 - bb[0], int(CH * 0.62 - th / 2) - bb[1]
    # quầng sáng
    glow = Image.new("RGBA", (CW, CH), (0, 0, 0, 0))
    ImageDraw.Draw(glow).text((x, y), text, font=font, fill=(255, 190, 60, 255))
    glow = glow.filter(ImageFilter.GaussianBlur(14))
    img.alpha_composite(glow)
    # viền đỏ sẫm
    outline = Image.new("RGBA", (CW, CH), (0, 0, 0, 0))
    ImageDraw.Draw(outline).text((x, y), text, font=font, fill=(120, 18, 18, 255), stroke_width=7, stroke_fill=(120, 18, 18, 255))
    img.alpha_composite(outline)
    # chữ vàng chuyển sắc
    mask = Image.new("L", (CW, CH), 0)
    ImageDraw.Draw(mask).text((x, y), text, font=font, fill=255)
    grad = Image.new("RGBA", (CW, CH))
    gp = grad.load()
    for yy in range(CH):
        t = max(0.0, min(1.0, (yy - (y + bb[1])) / float(th)))
        c = (255, int(246 - 70 * t), int(190 - 130 * t), 255)
        for xx in range(CW):
            gp[xx, yy] = c
    img.paste(grad, (0, 0), mask)
    # đường gạch chân lượn
    d = ImageDraw.Draw(img)
    uy = y + bb[3] + 22
    d.arc((x + 40, uy - 18, x + tw - 40, uy + 18), 20, 160, fill=(255, 214, 90, 255), width=5)
    return img


# ============================================================================
# 3) HIỆU ỨNG VECTOR (AnimatedVectorDrawable) — toạ độ 360x168
# ============================================================================
NS = ('xmlns:android="http://schemas.android.com/apk/res/android" '
      'xmlns:aapt="http://schemas.android.com/aapt"')


def fmt(v):
    return ("%g" % round(v, 2))


def path(name, d, fill=None, stroke=None, sw=None, fa=None, sa=None, cap=True):
    a = [f'android:name="{name}"'] if name else []
    a.append(f'android:pathData="{d}"')
    a.append(f'android:fillColor="{fill}"' if fill else 'android:fillColor="#00000000"')
    if fill and fa is not None:
        a.append(f'android:fillAlpha="{fa}"')
    if stroke:
        a.append(f'android:strokeColor="{stroke}"')
        a.append(f'android:strokeWidth="{sw or 1}"')
        if cap:
            a.append('android:strokeLineCap="round"')
        if sa is not None:
            a.append(f'android:strokeAlpha="{sa}"')
    return "<path " + " ".join(a) + " />"


def circle(cx, cy, r):
    return f"M{fmt(cx)},{fmt(cy)} m-{fmt(r)},0 a{fmt(r)},{fmt(r)} 0 1,0 {fmt(2*r)},0 a{fmt(r)},{fmt(r)} 0 1,0 -{fmt(2*r)},0"


def star4(cx, cy, s):
    return (f"M{fmt(cx)},{fmt(cy-s)} L{fmt(cx+s*0.28)},{fmt(cy-s*0.28)} L{fmt(cx+s)},{fmt(cy)} "
            f"L{fmt(cx+s*0.28)},{fmt(cy+s*0.28)} L{fmt(cx)},{fmt(cy+s)} L{fmt(cx-s*0.28)},{fmt(cy+s*0.28)} "
            f"L{fmt(cx-s)},{fmt(cy)} L{fmt(cx-s*0.28)},{fmt(cy-s*0.28)} Z")


def star5(cx, cy, R, rot=-90):
    pts = []
    for i in range(10):
        r = R if i % 2 == 0 else R * 0.382
        a = math.radians(rot + i * 36)
        pts.append((cx + math.cos(a) * r, cy + math.sin(a) * r))
    return "M" + " L".join(f"{fmt(x)},{fmt(y)}" for x, y in pts) + " Z"


def flower5(cx, cy, r):
    parts = []
    for i in range(5):
        a = math.radians(-90 + i * 72)
        parts.append(circle(cx + math.cos(a) * r * 0.55, cy + math.sin(a) * r * 0.55, r * 0.46))
    return " ".join(parts)


def group(name, inner, pivot=None, extra=""):
    a = []
    if name:
        a.append(f'android:name="{name}"')
    if pivot:
        a.append(f'android:pivotX="{fmt(pivot[0])}" android:pivotY="{fmt(pivot[1])}"')
    if extra:
        a.append(extra)
    return "<group " + " ".join(a) + ">\n" + inner + "\n</group>"


def anim(prop, a, b, dur, interp="linear", repeat="restart", offset=0, path_interp=None):
    attrs = (f'android:duration="{int(dur)}" android:propertyName="{prop}" android:valueFrom="{fmt(a)}" '
             f'android:valueTo="{fmt(b)}" android:repeatCount="infinite" android:repeatMode="{repeat}"')
    if offset:
        attrs += f' android:startOffset="{int(offset)}"'
    if path_interp:
        return (f'<objectAnimator {attrs}>\n<aapt:attr name="android:interpolator">'
                f'<pathInterpolator android:pathData="{path_interp}" /></aapt:attr>\n</objectAnimator>')
    interp_map = {
        "linear": "@android:anim/linear_interpolator",
        "acc": "@android:anim/accelerate_interpolator",
        "dec": "@android:anim/decelerate_interpolator",
        "accdec": "@android:anim/accelerate_decelerate_interpolator",
    }
    return f'<objectAnimator {attrs} android:interpolator="{interp_map[interp]}" />'


def target(name, animators):
    return (f'<target android:name="{name}"><aapt:attr name="android:animation">'
            f'<set android:ordering="together">\n' + "\n".join(animators) + "\n</set></aapt:attr></target>")


def write_avd(fname, body, targets, vw=360, vh=168, dpw=None, dph=None):
    dpw = dpw or vw
    dph = dph or vh
    xml = (f'<?xml version="1.0" encoding="utf-8"?>\n<animated-vector {NS}>\n'
           f'<aapt:attr name="android:drawable">\n<vector android:width="{dpw}dp" android:height="{dph}dp" '
           f'android:viewportWidth="{vw}" android:viewportHeight="{vh}">\n{body}\n</vector>\n</aapt:attr>\n'
           + "\n".join(targets) + "\n</animated-vector>\n")
    with open(f"{XML_DIR}/{fname}", "w", encoding="utf-8") as fh:
        fh.write(xml)
    import xml.dom.minidom as m
    m.parse(f"{XML_DIR}/{fname}")


def make_petals():
    """Hoa mai rơi quanh tán cây."""
    rng = random.Random(21)
    body, targets = [], []
    x_lo, x_hi = u(ART_LEFT + 60), u(ART_LEFT + 400)
    for i in range(18):
        x0 = rng.uniform(x_lo, x_hi)
        y0 = rng.uniform(6, 40)
        fall = rng.uniform(100, 140)
        dur = rng.randint(6200, 10200)
        r = rng.uniform(1.8, 2.8)
        nm_g, nm_p = f"pt{i}", f"pt{i}p"
        body.append(group(nm_g, path(nm_p, flower5(x0, y0, r), fill="#FFD83B", fa=1), pivot=(x0, y0)))
        off = rng.randint(0, dur)
        targets.append(target(nm_g, [
            anim("translateY", 0, fall, dur, "linear", offset=off),
            anim("translateX", -7, 7, rng.randint(1500, 2600), "accdec", repeat="reverse", offset=off),
            anim("rotation", 0, rng.choice([-1, 1]) * 360, rng.randint(3800, 6200), "linear", offset=off),
        ]))
        targets.append(target(nm_p, [anim("fillAlpha", 1, 0, dur, "acc", offset=off)]))
    write_avd("anim_scene_petals.xml", "\n".join(body), targets)


def make_fire(pot_x_px):
    G = GROUND
    F = POT_SCALE
    cx, base = u(pot_x_px), u(G - 10 * F - 2)
    body, targets = [], []

    def flame(name, dx, w, h, fill, dur, off):
        d = (f"M{fmt(cx+dx-w)},{fmt(base)} C{fmt(cx+dx-w)},{fmt(base-h*0.45)} {fmt(cx+dx-w*0.2)},{fmt(base-h*0.55)} "
             f"{fmt(cx+dx)},{fmt(base-h)} C{fmt(cx+dx+w*0.2)},{fmt(base-h*0.55)} {fmt(cx+dx+w)},{fmt(base-h*0.45)} "
             f"{fmt(cx+dx+w)},{fmt(base)} C{fmt(cx+dx+w)},{fmt(base+w*0.9)} {fmt(cx+dx-w)},{fmt(base+w*0.9)} "
             f"{fmt(cx+dx-w)},{fmt(base)} Z")
        body.append(group(name, path(name + "p", d, fill=fill, fa=0.95), pivot=(cx + dx, base)))
        targets.append(target(name, [
            anim("scaleY", 0.78, 1.22, dur, "accdec", repeat="reverse", offset=off),
            anim("scaleX", 1.08, 0.88, int(dur * 1.3), "accdec", repeat="reverse", offset=off),
            anim("rotation", -4, 4, int(dur * 1.7), "accdec", repeat="reverse", offset=off),
        ]))
        targets.append(target(name + "p", [anim("fillAlpha", 0.95, 0.65, int(dur * 0.8), "accdec", repeat="reverse", offset=off)]))

    # quầng sáng
    body.append(path("fglow", circle(cx, base - 3, 18), fill="#FF9A3C", fa=0.28))
    targets.append(target("fglow", [anim("fillAlpha", 0.18, 0.40, 520, "accdec", repeat="reverse")]))
    flame("fl_back_l", -12 * F, 5.2 * F, 18 * F, "#E8341C", 430, 0)
    flame("fl_back_r", 12 * F, 5.2 * F, 17 * F, "#E8341C", 470, 120)
    flame("fl_mid", 0, 8.2 * F, 26 * F, "#FF8A1F", 360, 60)
    flame("fl_l", -6 * F, 4.6 * F, 16 * F, "#FFB02E", 310, 170)
    flame("fl_r", 6 * F, 4.6 * F, 15 * F, "#FFB02E", 340, 20)
    flame("fl_core", 0, 4.4 * F, 15 * F, "#FFE57A", 260, 90)

    # tia lửa bay lên
    rng = random.Random(5)
    for i in range(8):
        sx = cx + rng.uniform(-10, 10)
        sy = base - rng.uniform(4, 11)
        nm = f"sp{i}"
        body.append(group(nm, path(nm + "p", circle(sx, sy, rng.uniform(0.7, 1.1)),
                                    fill=rng.choice(["#FFD34E", "#FF9A3C", "#FFE9A0"]), fa=0), pivot=(sx, sy)))
        dur = rng.randint(1100, 2000)
        off = rng.randint(0, 1400)
        targets.append(target(nm, [
            anim("translateY", 0, -rng.uniform(22, 40), dur, "dec", offset=off),
            anim("translateX", 0, rng.uniform(-9, 9), dur, "linear", offset=off),
        ]))
        targets.append(target(nm + "p", [anim("fillAlpha", 1, 0, dur, "acc", offset=off)]))

    # hơi nước bốc ra từ nắp vung
    lid_y = u(G - (168 + 34) * F)
    for i, (dx, delay) in enumerate(((-9, 0), (6, 900), (-1, 1800))):
        nm = f"st{i}"
        body.append(group(nm, path(nm + "p", circle(cx + dx, lid_y, 3.4), fill="#FFFFFF", fa=0), pivot=(cx + dx, lid_y)))
        dur = 2800
        targets.append(target(nm, [
            anim("translateY", 0, -26, dur, "dec", offset=delay),
            anim("scaleX", 0.6, 1.9, dur, "linear", offset=delay),
            anim("scaleY", 0.6, 1.9, dur, "linear", offset=delay),
            anim("translateX", 0, dx * 0.6 + 4, dur, "linear", offset=delay),
        ]))
        targets.append(target(nm + "p", [anim("fillAlpha", 0.55, 0, dur, "acc", offset=delay)]))
    write_avd("anim_scene_fire.xml", "\n".join(body), targets)


def make_clean(broom_x, broom_y, sparkles):
    """Chổi quét nhà đung đưa + bụi bay + lấp lánh sạch sẽ. (broom_x, broom_y) = chân chổi (px khung)."""
    bx, by = u(broom_x), u(broom_y)
    top = (bx + 16, by - 52)                                      # đầu cán
    body, targets = [], []
    handle = f"M{fmt(top[0])},{fmt(top[1])} L{fmt(bx+1.5)},{fmt(by-9)}"
    bristle = (f"M{fmt(bx-6)},{fmt(by+1)} L{fmt(bx+9)},{fmt(by+1)} L{fmt(bx+6.5)},{fmt(by-10)} "
               f"L{fmt(bx-1)},{fmt(by-11)} Z")
    inner = "\n".join([
        path(None, handle, stroke="#A06A38", sw=2.4),
        path(None, bristle, fill="#E2B85A"),
        path(None, f"M{fmt(bx-4)},{fmt(by)} L{fmt(bx-1.5)},{fmt(by-9)} M{fmt(bx)},{fmt(by+0.5)} L{fmt(bx+1.5)},{fmt(by-10)} "
                   f"M{fmt(bx+4)},{fmt(by+0.5)} L{fmt(bx+4.5)},{fmt(by-9)}", stroke="#B8893A", sw=0.7),
        path(None, f"M{fmt(bx-1)},{fmt(by-11)} L{fmt(bx+6.5)},{fmt(by-10)}", stroke="#C0392B", sw=2.2),
    ])
    body.append(group("broom", inner, pivot=top))
    targets.append(target("broom", [
        anim("rotation", -9, 7, 820, "accdec", repeat="reverse"),
        anim("translateX", -2.5, 2.5, 820, "accdec", repeat="reverse"),
    ]))
    rng = random.Random(9)
    for i in range(7):                                            # bụi
        dx = bx + rng.uniform(-8, 12)
        nm = f"du{i}"
        body.append(group(nm, path(nm + "p", circle(dx, by - 2, rng.uniform(1.4, 2.4)), fill="#D9CDB8", fa=0), pivot=(dx, by - 2)))
        dur = rng.randint(1100, 1700)
        off = rng.randint(0, 1500)
        targets.append(target(nm, [
            anim("translateY", 0, -rng.uniform(7, 14), dur, "dec", offset=off),
            anim("translateX", 0, rng.uniform(-9, 9), dur, "linear", offset=off),
            anim("scaleX", 0.5, 1.8, dur, "linear", offset=off),
            anim("scaleY", 0.5, 1.8, dur, "linear", offset=off),
        ]))
        targets.append(target(nm + "p", [anim("fillAlpha", 0.8, 0, dur, "acc", offset=off)]))
    for i, (sx, sy) in enumerate(sparkles):                       # lấp lánh
        nm = f"sk{i}"
        body.append(group(nm, path(nm + "p", star4(u(sx), u(sy), 3.2), fill="#FFE98A", fa=0), pivot=(u(sx), u(sy))))
        off = rng.randint(0, 1200)
        targets.append(target(nm, [anim("scaleX", 0.4, 1.2, 1100 + 170 * i, "accdec", repeat="reverse", offset=off),
                                   anim("scaleY", 0.4, 1.2, 1100 + 170 * i, "accdec", repeat="reverse", offset=off)]))
        targets.append(target(nm + "p", [anim("fillAlpha", 0, 1, 1100 + 170 * i, "accdec", repeat="reverse", offset=off)]))
    write_avd("anim_scene_clean.xml", "\n".join(body), targets)


def make_sad(cloud_c, head_y_px, ground_px):
    """Đám mây xám + mưa phùn rơi xuống ông bà, vài cánh hoa khô rơi."""
    cx, cy = u(cloud_c[0]), u(cloud_c[1])
    body, targets = [], []
    puffs = [(-17, 3, 9.5), (-6, -3, 12), (8, -2, 11), (19, 4, 8.5), (0, 5, 13)]
    inner = "\n".join(path(None, circle(cx + dx, cy + dy, r), fill="#8F99AB", fa=0.92) for dx, dy, r in puffs)
    inner += "\n" + path(None, circle(cx - 3, cy + 8, 11), fill="#7A8498", fa=0.5)
    body.append(group("cloud", inner, pivot=(cx, cy)))
    targets.append(target("cloud", [anim("translateY", -1.8, 1.8, 2600, "accdec", repeat="reverse"),
                                    anim("translateX", -2, 2, 3600, "accdec", repeat="reverse")]))
    rng = random.Random(3)
    fall = u(head_y_px) - cy - 14
    for i in range(9):
        dx = cx + rng.uniform(-20, 22)
        y0 = cy + 12
        nm = f"rn{i}"
        d = f"M{fmt(dx)},{fmt(y0-3)} Q{fmt(dx+1.5)},{fmt(y0)} {fmt(dx)},{fmt(y0+1.8)} Q{fmt(dx-1.5)},{fmt(y0)} {fmt(dx)},{fmt(y0-3)} Z"
        body.append(group(nm, path(nm + "p", d, fill="#9ED2F5", fa=0), pivot=(dx, y0)))
        dur = rng.randint(1000, 1500)
        off = rng.randint(0, 1400)
        targets.append(target(nm, [anim("translateY", 0, fall, dur, "acc", offset=off)]))
        targets.append(target(nm + "p", [anim("fillAlpha", 0.95, 0, dur, "acc", offset=off)]))
    for i in range(6):                                            # cánh hoa mai khô
        x0 = u(ART_LEFT + 60) + rng.uniform(0, 150)
        y0 = rng.uniform(14, 50)
        nm = f"dp{i}"
        body.append(group(nm, path(nm + "p", flower5(x0, y0, 2.2), fill="#B08A3E", fa=1), pivot=(x0, y0)))
        dur = rng.randint(8000, 12000)
        off = rng.randint(0, dur)
        targets.append(target(nm, [anim("translateY", 0, u(ground_px) - y0 - 4, dur, "linear", offset=off),
                                   anim("translateX", -6, 6, 2400, "accdec", repeat="reverse", offset=off),
                                   anim("rotation", 0, 300, 5200, "linear", offset=off)]))
        targets.append(target(nm + "p", [anim("fillAlpha", 1, 0, dur, "acc", offset=off)]))
    write_avd("anim_scene_sad.xml", "\n".join(body), targets)


def make_flag():
    """Lá cờ đỏ sao vàng tung bay: cột cờ + lá cờ chia dải, mỗi dải nhấp nhô lệch pha."""
    n = 18
    fx0, fy0, fw, fh = 138.0, 24.0, 136.0, 90.0
    sw = fw / n
    cxs, cys = fx0 + fw / 2, fy0 + fh / 2
    body, targets = [], []
    body.append(path(None, f"M{fmt(fx0-6)},{fmt(fy0-8)} L{fmt(fx0-6)},160", stroke="#C9A24A", sw=2.6))
    body.append(path(None, circle(fx0 - 6, fy0 - 10, 3.2), fill="#FFD54F"))
    body.append(path(None, f"M{fmt(fx0-14)},160 L{fmt(fx0+2)},160", stroke="#6B4A2B", sw=3))
    for k in range(n):
        x = fx0 + k * sw
        clip = f"M{fmt(x)},{fmt(fy0-10)} L{fmt(x+sw+0.4)},{fmt(fy0-10)} L{fmt(x+sw+0.4)},{fmt(fy0+fh+10)} L{fmt(x)},{fmt(fy0+fh+10)} Z"
        flag = f"M{fmt(fx0)},{fmt(fy0)} L{fmt(fx0+fw)},{fmt(fy0)} L{fmt(fx0+fw)},{fmt(fy0+fh)} L{fmt(fx0)},{fmt(fy0+fh)} Z"
        inner = (f'<clip-path android:pathData="{clip}" />\n'
                 + path(None, flag, fill="#DA251D") + "\n"
                 + path(None, star5(cxs, cys, 29), fill="#FFFF00") + "\n"
                 + path(f"fsh{k}", flag, fill="#000000", fa=0))
        nm = f"fs{k}"
        body.append(group(nm, inner))
        amp = 1.0 + 3.4 * k / (n - 1)
        off = k * 70
        targets.append(target(nm, [anim("translateY", -amp, amp, 1250, "accdec", repeat="reverse", offset=off)]))
        targets.append(target(f"fsh{k}", [anim("fillAlpha", 0.0, 0.26, 1250, "accdec", repeat="reverse", offset=off + 0)]))
    write_avd("anim_scene_flag.xml", "\n".join(body), targets)


def make_sparkle():
    rng = random.Random(33)
    body, targets = [], []
    for i in range(14):
        x, y = rng.uniform(40, 320), rng.uniform(14, 150)
        s = rng.uniform(2.2, 4.4)
        nm = f"ns{i}"
        body.append(group(nm, path(nm + "p", star4(x, y, s), fill=rng.choice(["#FFF3B0", "#FFD54F", "#FFFFFF"]), fa=0), pivot=(x, y)))
        dur = rng.randint(900, 1700)
        off = rng.randint(0, 1600)
        targets.append(target(nm, [anim("scaleX", 0.3, 1.25, dur, "accdec", repeat="reverse", offset=off),
                                   anim("scaleY", 0.3, 1.25, dur, "accdec", repeat="reverse", offset=off)]))
        targets.append(target(nm + "p", [anim("fillAlpha", 0, 1, dur, "accdec", repeat="reverse", offset=off)]))
    write_avd("anim_scene_sparkle.xml", "\n".join(body), targets)


def make_hangings():
    """Vật trang trí Tết treo ở cuối dải lịch, đung đưa như bao lì xì. Khung 360x24."""
    body, targets = [], []
    spots = [(51, "lantern", 2700, 0), (154, "knot", 3100, 400), (206, "lixi", 2900, 900), (309, "coin", 3300, 200)]
    for i, (x, kind, dur, off) in enumerate(spots):
        top = 0.0
        parts = [path(None, f"M{x},{top} L{x},{top+3.5}", stroke="#F5C542", sw=0.7)]
        if kind == "lantern":
            parts += [
                path(None, f"M{x-3.2},{top+4} L{x+3.2},{top+4} L{x+3.2},{top+5.2} L{x-3.2},{top+5.2} Z", fill="#F5C542"),
                path(None, circle(x, top+9.2, 4.0).replace("a4,4 0 1,0 8,0 a4,4 0 1,0 -8,0", "a4,4.4 0 1,0 8,0 a4,4.4 0 1,0 -8,0"), fill="#E0202F"),
                path(None, f"M{x-1.4},{top+5.5} Q{x-3},{top+9.2} {x-1.4},{top+13} M{x+1.4},{top+5.5} Q{x+3},{top+9.2} {x+1.4},{top+13}", stroke="#F5C542", sw=0.5),
                path(None, f"M{x-2.5},{top+13.6} L{x+2.5},{top+13.6} L{x+2.5},{top+14.6} L{x-2.5},{top+14.6} Z", fill="#F5C542"),
                path(None, f"M{x},{top+14.6} L{x},{top+19} M{x-1.2},{top+14.6} L{x-1.4},{top+18} M{x+1.2},{top+14.6} L{x+1.4},{top+18}", stroke="#F5C542", sw=0.5),
            ]
        elif kind == "knot":
            parts += [
                path(None, f"M{x},{top+4} C{x-6},{top+5} {x-6},{top+11} {x},{top+10.5} C{x+6},{top+11} {x+6},{top+5} {x},{top+4} Z", fill="#D91E2E"),
                path(None, f"M{x-3},{top+6.2} L{x+3},{top+9.6} M{x+3},{top+6.2} L{x-3},{top+9.6}", stroke="#F5C542", sw=0.6),
                path(None, f"M{x},{top+10.5} L{x},{top+19} M{x-1.2},{top+10.5} L{x-1.8},{top+18} M{x+1.2},{top+10.5} L{x+1.8},{top+18}", stroke="#F5C542", sw=0.6),
            ]
        elif kind == "lixi":
            parts += [
                path(None, f"M{x-3.6},{top+4.5} L{x+3.6},{top+4.5} L{x+3.6},{top+17} L{x-3.6},{top+17} Z", fill="#E0202F"),
                path(None, f"M{x-3.6},{top+4.5} L{x+3.6},{top+4.5} L{x+3.6},{top+8} Q{x},{top+11.5} {x-3.6},{top+8} Z", fill="#B3131F"),
                path(None, circle(x, top+11, 1.9), fill="#FFD34E"),
                path(None, f"M{x-3.6},{top+4.5} L{x+3.6},{top+4.5} L{x+3.6},{top+17} L{x-3.6},{top+17} Z", stroke="#F5C542", sw=0.4),
            ]
        else:
            parts += [
                path(None, circle(x, top+8.6, 4.2), fill="#F5C542"),
                path(None, circle(x, top+8.6, 3.0), fill="#E0202F"),
                path(None, f"M{x-1.2},{top+7.4} h2.4 v2.4 h-2.4 z", fill="#F5C542"),
                path(None, f"M{x},{top+12.8} L{x},{top+19.5} M{x-1.2},{top+12.8} L{x-1.5},{top+18.5} M{x+1.2},{top+12.8} L{x+1.5},{top+18.5}", stroke="#E0202F", sw=0.7),
            ]
        nm = f"hg{i}"
        body.append(group(nm, "\n".join(parts), pivot=(x, 0)))
        targets.append(target(nm, [anim("rotation", -10, 10, dur, "accdec", repeat="reverse", offset=off)]))
    write_avd("anim_tet_hangings.xml", "\n".join(body), targets, vw=360, vh=24, dpw=360, dph=24)


# ============================================================================
def main():
    L = extract_layers()
    H, W = L["H"], L["W"]
    # vùng cắt theo hình minh họa (không lấy watermark ở góc ảnh)
    full_a = compose(L, "full")[..., 3] / 255.0
    ys, xs = np.where(full_a > 0.05)
    crop = (max(int(xs.min()) - 6, 0), max(int(ys.min()) - 6, 0),
            min(int(xs.max()) + 7, W), min(int(ys.max()) + 7, H))

    Lfull = add_blossoms(L)
    outs = {}
    for key, layers in (("empty", L), ("clean", L), ("full", Lfull), ("sad", L)):
        img = compose(layers, key)
        canvas, s = place_on_canvas(img, crop)
        if key == "full":
            canvas = draw_pot_scene(canvas)
            canvas = draw_table_set(canvas)
        canvas.save(f"{PNG_DIR}/tet_scene_{key}.png", optimize=True)
        outs[key] = canvas
        print("saved tet_scene_%s.png" % key)
    new_year_canvas().save(f"{PNG_DIR}/scene_new_year.png", optimize=True)
    print("saved scene_new_year.png")

    # --- hiệu ứng vector khớp toạ độ cảnh ---
    pt = lambda ox, oy: cv_pt(ox, oy, crop, s)
    make_petals()
    make_fire(POT_X)
    bx, by = pt(46, 538)
    sparkles = [pt(120, 215), pt(262, 205), pt(310, 330), pt(86, 395), pt(180, 460)]
    make_clean(bx, by, sparkles)
    cx_, cy_ = pt(188, 160)
    _, head_y = pt(0, 255)
    _, gy = pt(0, 538)
    make_sad((cx_, cy_), head_y, gy)
    make_flag()
    make_sparkle()
    print("done AVD")


if __name__ == "__main__":
    main()
