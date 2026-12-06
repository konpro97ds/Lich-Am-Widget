"""
Pháo hoa Tết NGẪU NHIÊN (vector, nhẹ RAM) cho widget.

Chạy:  python scripts/generate_tet_fireworks.py
Kết quả: app/src/main/res/drawable/anim_weather_firework.xml

Cách tạo cảm giác ngẫu nhiên: có nhiều chùm pháo ở nhiều vị trí khác nhau, mỗi chùm có CHU KỲ
riêng (9-21 giây, gần như không chia hết cho nhau) và độ trễ riêng, nên các chùm nổ lệch nhau và
vị trí/thời điểm nhìn như ngẫu nhiên, rất lâu mới lặp lại cùng một tổ hợp.

Chỉnh nhanh:
  WINDOW_MS  mỗi chùm sáng bao lâu (ms) -> càng lớn pháo hoa càng chậm / lâu tàn
  BURSTS     vị trí (x,y trong khung 360x250), bán kính, kiểu (peony|willow), màu, chu kỳ, độ trễ
"""
import math
import random
import xml.dom.minidom as minidom

XML_PATH = "app/src/main/res/drawable/anim_weather_firework.xml"
VW, VH = 360, 250
WINDOW_MS = 3400            # thời gian sáng của một chùm

# (x, y, bán kính, kiểu, màu chính, màu phụ, chu kỳ ms, trễ ms)
BURSTS = [
    (62, 58, 40, "peony", "#FFD54F", "#FF8F00", 9300, 600),
    (300, 74, 44, "willow", "#FF5246", "#FFD54F", 10700, 3900),
    (182, 38, 46, "peony", "#FF8AB8", "#FFFFFF", 12100, 7300),
    (112, 152, 38, "willow", "#FFD54F", "#FFFFFF", 13900, 2100),
    (270, 156, 40, "peony", "#FF6B5E", "#FF8AB8", 11300, 5200),
    (190, 112, 42, "willow", "#FFFFFF", "#FFC940", 15100, 9800),
    (32, 168, 34, "peony", "#FFB347", "#FFE9A0", 17300, 12400),
    (330, 20, 34, "peony", "#FF8AB8", "#FFD54F", 19700, 4600),
    (226, 206, 36, "willow", "#FFD54F", "#FF5246", 21100, 15800),
]

NS = ('xmlns:android="http://schemas.android.com/apk/res/android" '
      'xmlns:aapt="http://schemas.android.com/aapt"')


def f2(v):
    return ("%g" % round(v, 2))


def circle(cx, cy, r):
    return f"M{f2(cx)},{f2(cy)} m-{f2(r)},0 a{f2(r)},{f2(r)} 0 1,0 {f2(2*r)},0 a{f2(r)},{f2(r)} 0 1,0 -{f2(2*r)},0"


def star4(cx, cy, s):
    return (f"M{f2(cx)},{f2(cy-s)} L{f2(cx+s*0.28)},{f2(cy-s*0.28)} L{f2(cx+s)},{f2(cy)} "
            f"L{f2(cx+s*0.28)},{f2(cy+s*0.28)} L{f2(cx)},{f2(cy+s)} L{f2(cx-s*0.28)},{f2(cy+s*0.28)} "
            f"L{f2(cx-s)},{f2(cy)} L{f2(cx-s*0.28)},{f2(cy-s*0.28)} Z")


def alpha_path(points, w):
    """points: [(t,a)] với a(0)=1, a(1)=0 (t trong cửa sổ sáng, 0..1).
    Trả về pathData PathInterpolator cho animator valueFrom=A0 -> valueTo=0 (alpha = A0*a(t))."""
    pts = [(t * w, a) for t, a in points]
    if pts[-1][0] < 1.0:
        pts.append((1.0, 0.0))
    out = "M0,0"
    for t, a in pts[1:]:
        out += f" L{t:.4f},{1 - a:.4f}"
    return out


def anim(prop, a, b, dur, offset, path_interp, repeat="restart"):
    return (f'<objectAnimator android:duration="{dur}" android:propertyName="{prop}" android:valueFrom="{f2(a)}" '
            f'android:valueTo="{f2(b)}" android:repeatCount="infinite" android:repeatMode="{repeat}" '
            f'android:startOffset="{offset}"><aapt:attr name="android:interpolator">'
            f'<pathInterpolator android:pathData="{path_interp}" /></aapt:attr></objectAnimator>')


def target(name, animators):
    return (f'<target android:name="{name}"><aapt:attr name="android:animation"><set android:ordering="together">\n'
            + "\n".join(animators) + "\n</set></aapt:attr></target>")


def path_el(name, d, fill=None, stroke=None, sw=1.0, fa=0, sa=0):
    a = f'android:name="{name}" android:pathData="{d}" '
    if fill:
        a += f'android:fillColor="{fill}" android:fillAlpha="{fa}" '
    else:
        a += 'android:fillColor="#00000000" '
    if stroke:
        a += f'android:strokeColor="{stroke}" android:strokeWidth="{sw}" android:strokeAlpha="{sa}" android:strokeLineCap="round" '
    return f"<path {a}/>"


A_RAYS = [(0, 1), (0.50, 1), (0.82, 0), (1, 0)]
A_GLOW = [(0, 1), (0.12, 0.55), (0.32, 0), (1, 0)]
A_DOTS = [(0, 1), (0.56, 1), (0.88, 0), (1, 0)]
A_G = [
    [(0, 1), (0.14, 0.15), (0.22, 1), (0.31, 0.1), (0.40, 1), (0.52, 0.2), (0.62, 0.9), (0.74, 0), (1, 0)],
    [(0, 1), (0.18, 0.9), (0.26, 0.1), (0.35, 1), (0.45, 0.15), (0.56, 1), (0.68, 0.2), (0.82, 0.8), (0.95, 0), (1, 0)],
    [(0, 1), (0.10, 1), (0.20, 0.2), (0.30, 0.9), (0.42, 0), (0.52, 1), (0.64, 0.3), (0.76, 0.9), (0.88, 0.1), (1, 0)],
]


def build():
    body, targets = [], []
    for i, (cx, cy, R, kind, c1, c2, period, offset) in enumerate(BURSTS):
        rng = random.Random(100 + i)
        w = min(0.9, WINDOW_MS / float(period))
        willow = kind == "willow"
        droop = 0.34 if willow else 0.10
        length = R * (1.12 if willow else 1.0)
        n = 22

        def rays(color_len, phase):
            d, ends = [], []
            for k in range(n):
                a = 2 * math.pi * k / n + phase + rng.uniform(-0.05, 0.05)
                L = length * color_len * rng.uniform(0.82, 1.0)
                ex, ey = cx + math.cos(a) * L, cy + math.sin(a) * L + droop * L * (0.4 + 0.6 * max(0, math.sin(a)))
                qx, qy = cx + math.cos(a) * L * 0.62, cy + math.sin(a) * L * 0.62
                d.append(f"M{f2(cx)},{f2(cy)} Q{f2(qx)},{f2(qy)} {f2(ex)},{f2(ey)}")
                ends.append((ex, ey))
            return " ".join(d), ends

        d1, ends1 = rays(1.0, 0.0)
        d2, _ = rays(0.74, math.pi / n)
        dots = " ".join(circle(x, y, 1.05) for x, y in ends1)

        inner = [
            path_el(f"f{i}glow", circle(cx, cy, R * 0.5), fill=c1, fa=0),
            path_el(f"f{i}r1", d1, stroke=c1, sw=1.25, sa=0),
            path_el(f"f{i}r2", d2, stroke=c2, sw=0.95, sa=0),
            path_el(f"f{i}dt", dots, fill="#FFFFFF", fa=0),
        ]
        gnames = []
        for gi in range(3):
            stars = []
            for _ in range(9):
                a = rng.uniform(0, 2 * math.pi)
                r = R * rng.uniform(0.25, 1.15)
                stars.append(star4(cx + math.cos(a) * r, cy + math.sin(a) * r * 0.95 + (6 if willow else 2),
                                   rng.uniform(1.4, 2.7)))
            col = [c2, "#FFFFFF", c1][gi]
            inner.append(f'<group android:name="f{i}gg{gi}">' +
                         path_el(f"f{i}g{gi}", " ".join(stars), fill=col, fa=0) + "</group>")
            gnames.append(gi)

        body.append(f'<group android:name="f{i}o"><group android:name="f{i}" android:pivotX="{cx}" android:pivotY="{cy}" '
                    f'android:scaleX="0.08" android:scaleY="0.08">\n' + "\n".join(inner) + "\n</group></group>")

        # nở ra rất nhanh rồi chậm dần
        s1 = 0.2 * w
        p_scale = f"M0,0 C{0.25*s1:.4f},0.6 {0.6*s1:.4f},0.92 {s1:.4f},0.97 L{w:.4f},1 L1,1"
        p_lin = f"M0,0 L{w:.4f},1 L1,1"
        targets.append(target(f"f{i}", [anim("scaleX", 0.08, 1.0, period, offset, p_scale),
                                        anim("scaleY", 0.08, 1.0, period, offset, p_scale)]))
        grav = (26 if willow else 11)
        targets.append(target(f"f{i}o", [anim("translateY", 0, grav, period, offset, p_lin)]))
        targets.append(target(f"f{i}glow", [anim("fillAlpha", 0.42, 0, period, offset, alpha_path(A_GLOW, w))]))
        targets.append(target(f"f{i}r1", [anim("strokeAlpha", 0.95, 0, period, offset, alpha_path(A_RAYS, w))]))
        targets.append(target(f"f{i}r2", [anim("strokeAlpha", 0.85, 0, period, offset, alpha_path(A_RAYS, w))]))
        targets.append(target(f"f{i}dt", [anim("fillAlpha", 1, 0, period, offset, alpha_path(A_DOTS, w))]))
        for gi in gnames:
            targets.append(target(f"f{i}g{gi}", [anim("fillAlpha", 1, 0, period, offset, alpha_path(A_G[gi], w))]))
            targets.append(target(f"f{i}gg{gi}", [anim("translateY", 0, 9 + 5 * gi + (6 if willow else 0), period, offset, p_lin)]))

    xml = (f'<?xml version="1.0" encoding="utf-8"?>\n'
           f'<!-- Pháo hoa Tết ngẫu nhiên (vector). Tạo bởi scripts/generate_tet_fireworks.py -->\n'
           f'<animated-vector {NS}>\n<aapt:attr name="android:drawable">\n'
           f'<vector android:width="{VW}dp" android:height="{VH}dp" android:viewportWidth="{VW}" android:viewportHeight="{VH}">\n'
           + "\n".join(body) + "\n</vector>\n</aapt:attr>\n" + "\n".join(targets) + "\n</animated-vector>\n")
    with open(XML_PATH, "w", encoding="utf-8") as fh:
        fh.write(xml)
    minidom.parse(XML_PATH)
    print("ok", len(BURSTS), "chùm,", len(targets), "target")


if __name__ == "__main__":
    build()
