"""
Vẽ lại ngôi sao trong anim_weather_moon.xml cho TỰ NHIÊN.

Chạy:  python scripts/generate_night_sky.py

Khác với sao 4 cánh đều tăm tắp trước đây:
  - sao là chấm sáng nhỏ với nhiều cỡ / độ sáng / sắc màu (trắng, xanh nhạt, ngả vàng)
  - vị trí rải theo kiểu "blue-noise" (không dồn cục, không thẳng hàng) + mật độ dày hơn dọc dải Ngân Hà
  - chớp nháy từng nhóm lệch pha, biên độ nhỏ (như khí quyển làm sao nhấp nháy), vài sao sáng có quầng mờ
  - chừa trống vùng quanh mặt trăng để sao không đè lên trăng
Giữ nguyên phần sao băng của file.
"""
import math
import random
import re

P = "app/src/main/res/drawable/anim_weather_moon.xml"
W, H = 360, 168
COLORS = ["#FFFFFF", "#EAF1FF", "#D3E2FF", "#FFF3DA", "#FFE6C7"]
COLOR_W = [4, 3, 2, 2, 1]


def circle(cx, cy, r):
    return f"M{cx:.1f},{cy:.1f} m-{r:.2f},0 a{r:.2f},{r:.2f} 0 1,0 {2*r:.2f},0 a{r:.2f},{r:.2f} 0 1,0 -{2*r:.2f},0"


def in_moon(x, y):
    return 180 <= x <= 296 and y <= 70


def band_weight(x, y):
    # dải sáng mờ chéo (gợi ý Ngân Hà): từ (0,125) tới (360,35)
    d = abs((y - (125 - 0.25 * x)))
    return 0.45 + 0.55 * math.exp(-(d / 34.0) ** 2)


def scatter(rng, n, min_dist, placed):
    pts = []
    tries = 0
    while len(pts) < n and tries < 20000:
        tries += 1
        x, y = rng.uniform(4, W - 4), rng.uniform(4, H - 4)
        if in_moon(x, y) or rng.random() > band_weight(x, y):
            continue
        if all((x - px) ** 2 + (y - py) ** 2 >= min_dist ** 2 for px, py in placed):
            pts.append((x, y))
            placed.append((x, y))
    return pts


def objanim(prop, a, b, dur, off):
    return (f'<objectAnimator android:duration="{dur}" android:propertyName="{prop}" android:valueFrom="{a}" '
            f'android:valueTo="{b}" android:repeatCount="infinite" android:repeatMode="reverse" '
            f'android:startOffset="{off}" android:interpolator="@android:anim/accelerate_decelerate_interpolator" />')


def target(name, anims):
    return (f'    <target android:name="{name}"><aapt:attr name="android:animation">'
            f'<set android:ordering="together">\n        ' + "\n        ".join(anims) + "\n    </set></aapt:attr></target>")


def build():
    rng = random.Random(2027)
    placed = []
    bright = scatter(rng, 7, 34.0, placed)      # đặt sao sáng trước để chúng rải đều
    mid = scatter(rng, 22, 15.0, placed)
    faint = scatter(rng, 70, 8.0, placed)

    body, targets = [], []
    # --- sao mờ: 8 nhóm chớp lệch pha ---
    groups = {}
    for i, (x, y) in enumerate(faint):
        groups.setdefault(i % 8, []).append((x, y))
    for gi, pts in groups.items():
        col = rng.choices(COLORS, COLOR_W)[0]
        d = " ".join(circle(x, y, rng.uniform(0.32, 0.62)) for x, y in pts)
        nm = f"sky_f{gi}"
        body.append(f'            <path android:name="{nm}" android:fillColor="{col}" android:fillAlpha="0.5" android:pathData="{d}" />')
        lo = rng.uniform(0.16, 0.30)
        targets.append(target(nm, [objanim("fillAlpha", f"{lo:.2f}", f"{rng.uniform(0.62, 0.85):.2f}",
                                           rng.randint(2300, 5200), rng.randint(0, 2600))]))
    # --- sao vừa: 5 nhóm ---
    groups = {}
    for i, (x, y) in enumerate(mid):
        groups.setdefault(i % 5, []).append((x, y))
    for gi, pts in groups.items():
        col = rng.choices(COLORS, COLOR_W)[0]
        d = " ".join(circle(x, y, rng.uniform(0.7, 1.05)) for x, y in pts)
        nm = f"sky_m{gi}"
        body.append(f'            <path android:name="{nm}" android:fillColor="{col}" android:fillAlpha="0.8" android:pathData="{d}" />')
        targets.append(target(nm, [objanim("fillAlpha", f"{rng.uniform(0.40, 0.55):.2f}", f"{rng.uniform(0.88, 1.0):.2f}",
                                           rng.randint(1900, 3800), rng.randint(0, 2200))]))
    # --- sao sáng: có quầng mờ, 2 ngôi có tia thưa ---
    for i, (x, y) in enumerate(bright):
        col = rng.choices(COLORS, COLOR_W)[0]
        r = rng.uniform(1.25, 1.7)
        nm = f"sky_b{i}"
        halo = f"sky_b{i}h"
        body.append(f'            <path android:name="{halo}" android:fillColor="{col}" android:fillAlpha="0.10" android:pathData="{circle(x, y, r * 3.6)}" />')
        body.append(f'            <path android:name="{nm}" android:fillColor="{col}" android:fillAlpha="0.92" android:pathData="{circle(x, y, r)}" />')
        if i < 2:
            L = rng.uniform(4.2, 5.6)
            spike = f"M{x-L:.1f},{y:.1f} L{x+L:.1f},{y:.1f} M{x:.1f},{y-L:.1f} L{x:.1f},{y+L:.1f}"
            body.append(f'            <path android:name="{nm}s" android:strokeColor="{col}" android:strokeWidth="0.35" '
                        f'android:strokeAlpha="0.35" android:strokeLineCap="round" android:pathData="{spike}" />')
            targets.append(target(nm + "s", [objanim("strokeAlpha", "0.10", "0.45", rng.randint(2800, 4400), rng.randint(0, 1800))]))
        off = rng.randint(0, 2400)
        dur = rng.randint(2600, 4600)
        targets.append(target(nm, [objanim("fillAlpha", "0.62", "1.0", dur, off)]))
        targets.append(target(halo, [objanim("fillAlpha", "0.05", "0.16", dur, off)]))

    s = open(P, encoding="utf-8").read()
    body_xml = "            <!-- STARS:BEGIN -->\n" + "\n".join(body) + "\n            <!-- STARS:END -->\n"
    tgt_xml = "    <!-- STARS_T:BEGIN -->\n" + "\n".join(targets) + "\n    <!-- STARS_T:END -->\n"

    if "<!-- STARS:BEGIN -->" in s:
        s = re.sub(r"            <!-- STARS:BEGIN -->.*?<!-- STARS:END -->\n", lambda m: body_xml, s, flags=re.S)
        s = re.sub(r"    <!-- STARS_T:BEGIN -->.*?<!-- STARS_T:END -->\n", lambda m: tgt_xml, s, flags=re.S)
    else:
        a = s.index("            <!-- ==================== 1. SAO NHỎ")
        b = s.index("            <!-- ==================== 4. SAO BĂNG")
        s = s[:a] + body_xml + "\n" + s[b:]
        a = s.index("    <!-- Nhịp nhấp nháy sao nền -->")
        b = s.index("    <!-- ==================== 7 VỊ TRÍ")
        s = s[:a] + tgt_xml + "\n" + s[b:]
    open(P, "w", encoding="utf-8").write(s)
    import xml.dom.minidom as m
    m.parse(P)
    print("sao:", len(faint), "mờ,", len(mid), "vừa,", len(bright), "sáng")


if __name__ == "__main__":
    build()
