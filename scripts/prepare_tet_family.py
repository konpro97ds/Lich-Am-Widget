"""
Tách ảnh minh họa "gia đình sum vầy" thành các lớp trong suốt cho widget Tết.

Chạy:
    python scripts/prepare_tet_family.py [đường_dẫn_ảnh_gốc]

Mặc định đọc scripts/assets/tet_family_source.jpg.
Hãy dùng BẢN GỐC CÓ GIẤY PHÉP (tải từ tài khoản của bạn, không có watermark,
độ phân giải cao) để hình sắc nét hơn. Nền kem + vòng tròn + bóng đổ trong ảnh
được nhận diện theo màu nên ảnh gốc cùng bảng màu sẽ chạy đúng.

Kết quả (app/src/main/res/drawable-nodpi):
    tet_family_stage0.png  chỉ cây mai + đèn lồng (23-24 tháng Chạp)
    tet_family_stage1.png  + ông bà                (25-27 tháng Chạp)
    tet_family_stage2.png  + bố mẹ và các cháu     (từ 28 tháng Chạp)
"""
import os
import sys

import cv2
import numpy as np
from scipy import ndimage as ndi

SRC = sys.argv[1] if len(sys.argv) > 1 else "scripts/assets/tet_family_source.jpg"
OUT_DIR = "app/src/main/res/drawable-nodpi"
os.makedirs(OUT_DIR, exist_ok=True)

# Màu nền trong ảnh gốc (RGB)
CREAM = (252, 248, 239)    # nền kem
CIRCLE = (254, 232, 208)   # vòng tròn đào nhạt phía sau
SHADOW = (243, 199, 167)   # bóng đổ dưới chân
SHADOW_MIN_Y = 498         # bóng đổ chỉ nằm phía dưới (tránh nhầm với da mặt)
CIRCLE_ALPHA = 0.17        # độ mờ vòng sáng đào phía sau (để lộ nền đỏ widget)
SHADOW_ALPHA = 0.26
CROP = None                # (x0, y0, x1, y1) tự tính theo hình minh họa


def lab_of(rgb):
    px = np.array([[[rgb[2], rgb[1], rgb[0]]]], np.float32) / 255
    return cv2.cvtColor(px, cv2.COLOR_BGR2Lab)[0, 0]


def fill_holes(mask):
    return ndi.binary_fill_holes(mask)


def main():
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
    fg = (~bgl) | tiny

    # --- Alpha mềm + khử viền kem ---
    alpha = np.clip((dmin - 5) / 7.0, 0, 1)
    alpha[fg & (dmin > 7)] = 1.0
    alpha[tiny] = 1.0
    core = alpha > 0.98
    idx = ndi.distance_transform_edt(~core, return_distances=False, return_indices=True)
    clean = rgb[idx[0], idx[1]]
    clean[core] = rgb[core]

    # --- Tìm người: mở ảnh mạnh để bỏ cành mảnh / hoa / bao lì xì nhỏ ---
    fg_u8 = (alpha > 0.5).astype(np.uint8)
    k = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (17, 17))
    opened = cv2.morphologyEx(fg_u8, cv2.MORPH_OPEN, k)
    n2, lbl2, st2, cen2 = cv2.connectedComponentsWithStats(opened, connectivity=8)
    sy = H / 626.0
    sxr = W / 626.0
    comp_ids = []
    for i in range(1, n2):
        x, y, w, h, area = st2[i]
        if area > 4000 and (y + h) > H * 0.72:       # chạm gần đáy => là người
            comp_ids.append(i)
    comp_ids.sort(key=lambda i: st2[i][0])          # trái -> phải
    if len(comp_ids) < 2:
        raise SystemExit("Không tách được 2 nhóm người (ông bà / bố mẹ con). Kiểm tra lại ảnh gốc.")
    gp_id, pk_ids = comp_ids[0], comp_ids[1:]
    cores = np.zeros((H, W), np.int32)               # 1 = ông bà, 2 = bố mẹ con
    cores[lbl2 == gp_id] = 1
    for i in pk_ids:
        cores[lbl2 == i] = 2
    # vùng thấp (chân, giày): chỉ có người, không có cây
    low = (np.arange(H)[:, None] >= int(440 * sy)) & (alpha > 0.02)
    near = ndi.distance_transform_edt(cores == 0, return_distances=True, return_indices=True)
    dist_to_core, nidx = near
    nearest = cores[nidx[0], nidx[1]]
    reach = (dist_to_core <= 9) | low
    people_mask = reach & (alpha > 0.02)
    gp_mask = people_mask & (nearest == 1)
    pk_mask = people_mask & (nearest == 2)
    gx1 = int(np.where(gp_mask.any(axis=0))[0].max())
    px0 = int(np.where(pk_mask.any(axis=0))[0].min())
    split_x = (gx1 + px0) // 2
    left = (np.arange(W)[None, :] * np.ones((H, 1))) < split_x

    # --- Vòng tròn đào: lấp đầy vùng bị người che (bao lồi của phần nhìn thấy) ---
    circ_vis = (dk <= 7).astype(np.uint8)
    nc, lc, sc, _ = cv2.connectedComponentsWithStats(circ_vis, connectivity=8)
    keep = [i for i in range(1, nc) if sc[i, 4] >= 600]
    circ_vis = np.isin(lc, keep).astype(np.uint8)
    pts = cv2.findNonZero(circ_vis)
    hull = cv2.convexHull(pts)
    circ_full = np.zeros((H, W), np.uint8)
    cv2.fillConvexPoly(circ_full, hull, 1)
    circ_full = cv2.GaussianBlur(circ_full.astype(np.float32), (0, 0), 9)

    # --- Bóng đổ dưới chân: tách theo nhóm trái/phải ---
    shadow_px = (ds_m <= 7) & (alpha < 0.5)
    shadow_a = cv2.GaussianBlur(shadow_px.astype(np.float32), (0, 0), 1.0) * SHADOW_ALPHA
    shadow_gp = shadow_a * left
    shadow_pk = shadow_a * (~left)

    # --- Thân cây mai kéo xuống đất (phần gốc bị bố che trong ảnh gốc) ---
    trunk_col = (158, 102, 72)                       # màu cành mai trong ảnh
    trunk = np.zeros((H, W), np.uint8)
    poly = np.array([
        (349, 318), (357, 318), (361, 420), (364, 512), (368, 530),
        (350, 530), (354, 512), (353, 420),
    ], np.float32) * np.array([W / 626.0, H / 626.0], np.float32)
    cv2.fillPoly(trunk, [poly.astype(np.int32)], 1)
    trunk_a = cv2.GaussianBlur(trunk.astype(np.float32), (0, 0), 0.9)

    # --- Ghép các lớp ---
    def over(dst_rgb, dst_a, src_rgb, src_a):
        out_a = src_a + dst_a * (1 - src_a)
        safe = np.maximum(out_a, 1e-6)[..., None]
        out_rgb = (src_rgb * src_a[..., None] + dst_rgb * dst_a[..., None] * (1 - src_a[..., None])) / safe
        return out_rgb, out_a

    def solid(color):
        return np.full((H, W, 3), color, np.float32)

    # Lớp nền: vòng tròn -> thân cây -> phần còn lại (cây, đèn lồng, bao lì xì)
    base_rgb, base_a = solid(CIRCLE), circ_full * CIRCLE_ALPHA
    base_rgb, base_a = over(base_rgb, base_a, solid(trunk_col), trunk_a)
    rest_a = np.where(people_mask, 0.0, alpha).astype(np.float32)
    base_rgb, base_a = over(base_rgb, base_a, clean.astype(np.float32), rest_a)

    gp_a = np.where(gp_mask, alpha, 0.0).astype(np.float32)
    pk_a = np.where(pk_mask, alpha, 0.0).astype(np.float32)
    dark = solid((70, 24, 12))

    def compose(stage):
        r, a = base_rgb.copy(), base_a.copy()
        if stage >= 1:
            r, a = over(r, a, dark, shadow_gp)
            r, a = over(r, a, clean.astype(np.float32), gp_a)
        if stage >= 2:
            r, a = over(r, a, dark, shadow_pk)
            r, a = over(r, a, clean.astype(np.float32), pk_a)
        return r, a

    # Cắt theo vùng hình minh họa (bỏ lề trống quanh ảnh)
    full_a = compose(2)[1]
    ys, xs_ = np.where(full_a > 0.05)
    x0, x1 = max(int(xs_.min()) - 6, 0), min(int(xs_.max()) + 7, W)
    y0, y1 = max(int(ys.min()) - 6, 0), min(int(ys.max()) + 7, H)

    for stage in (0, 1, 2):
        r, a = compose(stage)
        out = np.dstack([np.clip(r, 0, 255), np.clip(a, 0, 1) * 255]).astype(np.uint8)
        out = out[y0:y1, x0:x1]
        path = f"{OUT_DIR}/tet_family_stage{stage}.png"
        cv2.imwrite(path, cv2.cvtColor(out, cv2.COLOR_RGBA2BGRA), [cv2.IMWRITE_PNG_COMPRESSION, 9])
        print("saved", path, out.shape[1], "x", out.shape[0])


if __name__ == "__main__":
    main()
