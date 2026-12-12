"""
Trang trí quanh widget ngày Tết (vector, nhẹ):
  anim_tet_corner.xml    cành hoa mai + hoa đào nhỏ ở góc widget, đung đưa nhẹ (dùng 4 góc bằng cách lật view)
  anim_tet_hangings.xml  vài cành mai / đào nhỏ treo ở cuối dải lịch, đung đưa như bao lì xì
  anim_tet_lights.xml    dây đèn chạy vòng quanh dải lịch: hàng trên từ TRÁI sang PHẢI, hàng dưới từ PHẢI sang TRÁI

Chạy: python scripts/generate_tet_decor.py
"""
import math
import random
import xml.dom.minidom as minidom

XML_DIR = "app/src/main/res/drawable"
NS = ('xmlns:android="http://schemas.android.com/apk/res/android" '
      'xmlns:aapt="http://schemas.android.com/aapt"')
DEC = "@android:anim/accelerate_decelerate_interpolator"


def f(v):
    return "%g" % round(v, 2)


def circle(cx, cy, r):
    return f"M{f(cx)},{f(cy)} m-{f(r)},0 a{f(r)},{f(r)} 0 1,0 {f(2*r)},0 a{f(r)},{f(r)} 0 1,0 -{f(2*r)},0"


def flower(cx, cy, r, rot=0.0):
    parts = []
    for i in range(5):
        a = math.radians(-90 + rot + i * 72)
        parts.append(circle(cx + math.cos(a) * r * 0.58, cy + math.sin(a) * r * 0.58, r * 0.5))
    return " ".join(parts)


def blossom(kind, cx, cy, r, rot=0.0):
    """Trả về các <path> của một bông mai (vàng) hoặc đào (hồng)."""
    petal, heart = ("#FFD42E", "#F08A00") if kind == "mai" else ("#FF9FC4", "#E0457F")
    return (f'<path android:pathData="{flower(cx, cy, r, rot)}" android:fillColor="{petal}" />\n'
            f'<path android:pathData="{circle(cx, cy, r * 0.28)}" android:fillColor="{heart}" />')


def leaf(x, y, ang, L=3.2):
    a = math.radians(ang)
    x2, y2 = x + math.cos(a) * L, y + math.sin(a) * L
    nx, ny = -math.sin(a) * L * 0.34, math.cos(a) * L * 0.34
    mx, my = (x + x2) / 2, (y + y2) / 2
    return (f'<path android:pathData="M{f(x)},{f(y)} Q{f(mx+nx)},{f(my+ny)} {f(x2)},{f(y2)} '
            f'Q{f(mx-nx)},{f(my-ny)} {f(x)},{f(y)} Z" android:fillColor="#4FA04A" />')


def anim(prop, a, b, dur, off=0, interp=DEC, repeat="reverse"):
    o = f' android:startOffset="{off}"' if off else ""
    return (f'<objectAnimator android:duration="{dur}" android:propertyName="{prop}" android:valueFrom="{f(a)}" '
            f'android:valueTo="{f(b)}" android:repeatCount="infinite" android:repeatMode="{repeat}"{o} '
            f'android:interpolator="{interp}" />')


def target(name, anims):
    return (f'<target android:name="{name}"><aapt:attr name="android:animation"><set android:ordering="together">\n'
            + "\n".join(anims) + "\n</set></aapt:attr></target>")


def write(fname, vw, vh, body, targets):
    xml = (f'<?xml version="1.0" encoding="utf-8"?>\n<animated-vector {NS}>\n<aapt:attr name="android:drawable">\n'
           f'<vector android:width="{vw}dp" android:height="{vh}dp" android:viewportWidth="{vw}" android:viewportHeight="{vh}">\n'
           + "\n".join(body) + "\n</vector>\n</aapt:attr>\n" + "\n".join(targets) + "\n</animated-vector>\n")
    open(f"{XML_DIR}/{fname}", "w", encoding="utf-8").write(xml)
    minidom.parse(f"{XML_DIR}/{fname}")
    print("ok", fname)


# ---------------------------------------------------------------- cành ở góc (khung 64x64, góc trên-trái)
def make_corner():
    rng = random.Random(8)
    body, targets = [], []
    # cành chính: cong từ góc (0,4) ra tới (46,34)
    main = '<path android:pathData="M-2,5 C14,6 28,12 46,34" android:strokeColor="#7A4B2A" android:strokeWidth="1.7" android:strokeLineCap="round" android:fillColor="#00000000" />'
    twig1 = '<path android:pathData="M18,8 C24,14 27,22 26,30" android:strokeColor="#7A4B2A" android:strokeWidth="1.1" android:strokeLineCap="round" android:fillColor="#00000000" />'
    twig2 = '<path android:pathData="M30,15 C38,16 46,13 54,16" android:strokeColor="#7A4B2A" android:strokeWidth="1.0" android:strokeLineCap="round" android:fillColor="#00000000" />'
    twig3 = '<path android:pathData="M-2,12 C4,22 6,32 4,44" android:strokeColor="#7A4B2A" android:strokeWidth="1.1" android:strokeLineCap="round" android:fillColor="#00000000" />'

    def cluster(name, pts, pivot, dur, amp, off):
        inner = "\n".join(pts)
        body.append(f'<group android:name="{name}" android:pivotX="{pivot[0]}" android:pivotY="{pivot[1]}">\n{inner}\n</group>')
        targets.append(target(name, [anim("rotation", -amp, amp, dur, off)]))

    # cụm đào ở đầu cành chính
    main_cluster = [blossom("dao", 46, 34, 4.6, 10), blossom("dao", 40, 28, 3.8, 30), blossom("mai", 51, 38, 3.6, 5),
                    leaf(44, 30, 60), leaf(48, 36, 20), blossom("mai", 36, 22, 3.2, 20)]
    cluster("cn_main", [main] + main_cluster, (-2, 5), 3600, 3.2, 0)
    cluster("cn_t1", [twig1, blossom("mai", 26, 30, 4.2, 0), blossom("mai", 22, 24, 3.2, 40), leaf(24, 27, 150)], (18, 8), 2900, 5.5, 400)
    cluster("cn_t2", [twig2, blossom("dao", 54, 16, 4.0, 15), blossom("dao", 47, 15, 3.0, 45), blossom("mai", 40, 15, 3.0, 8), leaf(36, 15, -30)], (30, 15), 3300, 5.0, 900)
    cluster("cn_t3", [twig3, blossom("mai", 4, 44, 4.0, 0), blossom("dao", 6, 37, 3.2, 30), blossom("mai", 3, 29, 2.8, 12), leaf(5, 33, 20)], (-2, 12), 3100, 5.0, 200)
    # nụ nhỏ rải trên cành
    for i, (x, y) in enumerate([(12, 8), (24, 11), (34, 22), (9, 20), (44, 28)]):
        body.append(f'<path android:pathData="{circle(x, y, 1.1)}" android:fillColor="{"#FFC83D" if i % 2 else "#FF8FB8"}" />')
    write("anim_tet_corner.xml", 64, 64, body, targets)


# ---------------------------------------------------------------- cành treo cuối dải lịch (khung 360x24)
def make_hangings():
    body, targets = [], []
    spots = [(51, "mai", 2700, 0), (154, "dao", 3100, 400), (206, "mai", 2900, 900), (309, "dao", 3300, 200)]
    for i, (x, kind, dur, off) in enumerate(spots):
        other = "dao" if kind == "mai" else "mai"
        parts = [
            f'<path android:pathData="M{x},0 L{x},4" android:strokeColor="#F5C542" android:strokeWidth="0.7" android:strokeLineCap="round" android:fillColor="#00000000" />',
            f'<path android:pathData="M{x},4 C{x+1.5},8 {x-1.5},12 {x},17" android:strokeColor="#7A4B2A" android:strokeWidth="0.9" android:strokeLineCap="round" android:fillColor="#00000000" />',
            leaf(x + 0.6, 9, 20, 2.6), leaf(x - 0.6, 13, 160, 2.6),
            blossom(kind, x, 18.5, 3.1, 0),
            blossom(other, x - 3.6, 13.5, 2.3, 25),
            blossom(kind, x + 3.4, 9.5, 2.1, 50),
        ]
        nm = f"hg{i}"
        body.append(f'<group android:name="{nm}" android:pivotX="{x}" android:pivotY="0">\n' + "\n".join(parts) + "\n</group>")
        targets.append(target(nm, [anim("rotation", -10, 10, dur, off)]))
    write("anim_tet_hangings.xml", 360, 24, body, targets)


# ---------------------------------------------------------------- dây đèn chạy vòng quanh dải lịch
def make_lights():
    N, PERIOD, FRAME_MS = 19, 6, 150
    COLORS = ["#FF3B30", "#FFD54F", "#FF9800", "#FF6FA3"]
    XL, XR = 18.0, 342.0

    def pos(i, top):
        x = XL + (XR - XL) * i / (N - 1)
        seg = (i % 6) / 5.0
        if top:
            return x, 3.0 + 2.6 * math.sin(math.pi * seg)
        return x, 42.2 - 2.6 * math.sin(math.pi * seg)

    def wire(top):
        pts = [pos(i, top) for i in range(N)]
        d = "M%.1f,%.1f " % pts[0]
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            d += "Q%.1f,%.1f %.1f,%.1f " % ((x0 + x1) / 2, (y0 + y1) / 2 + (1.4 if top else -1.4), x1, y1)
        return (f'<path android:pathData="{d.strip()}" android:strokeColor="#CC8A6A2A" android:strokeWidth="0.7" '
                f'android:fillColor="#00000000" />')

    def bulb(x, y, col, level):
        # level: 3 = đầu sáng chói, 2 = sáng, 1 = đuôi mờ, 0 = tắt
        out = []
        if level == 3:
            out.append(f'<path android:pathData="{circle(x, y, 4.8)}" android:fillColor="{col}" android:fillAlpha="0.32" />')
            out.append(f'<path android:pathData="{circle(x, y, 2.4)}" android:fillColor="{col}" />')
            out.append(f'<path android:pathData="{circle(x-0.7, y-0.7, 0.8)}" android:fillColor="#FFFFFF" android:fillAlpha="0.95" />')
        elif level == 2:
            out.append(f'<path android:pathData="{circle(x, y, 2.3)}" android:fillColor="{col}" android:fillAlpha="0.85" />')
        elif level == 1:
            out.append(f'<path android:pathData="{circle(x, y, 2.1)}" android:fillColor="{col}" android:fillAlpha="0.5" />')
        else:
            out.append(f'<path android:pathData="{circle(x, y, 1.9)}" android:fillColor="{col}" android:fillAlpha="0.2" />')
        return "\n".join(out)

    frames = []
    for ph in range(PERIOD):
        parts = [wire(True), wire(False)]
        for i in range(N):
            col = COLORS[i % len(COLORS)]
            # hàng trên: vệt sáng dịch chuyển từ trái sang phải (chỉ số tăng dần)
            # đầu sáng chói ở phía trước (bên phải), đuôi mờ ở phía sau (bên trái)
            lvl_top = {0: 1, 1: 2, 2: 3}.get((i - ph) % PERIOD, 0)
            x, y = pos(i, True)
            parts.append(bulb(x, y + 2.6, col, lvl_top))
            # hàng dưới: vệt sáng dịch chuyển từ phải sang trái (chỉ số giảm dần)
            # đầu sáng chói đi về bên trái, đuôi mờ kéo dài phía bên phải
            lvl_bot = {2: 3, 3: 2, 4: 1}.get((i + ph) % PERIOD, 0)
            x, y = pos(i, False)
            parts.append(bulb(x, y - 2.6, col, lvl_bot))
        frames.append(
            f'    <item android:duration="{FRAME_MS}">\n        <vector android:width="360dp" android:height="46dp" '
            f'android:viewportWidth="360" android:viewportHeight="46">\n' + "\n".join(parts) + "\n        </vector>\n    </item>")
    xml = ('<?xml version="1.0" encoding="utf-8"?>\n'
           '<!-- Dây đèn Tết chạy quanh dải lịch: hàng trên trái->phải, hàng dưới phải->trái. Tạo bởi scripts/generate_tet_decor.py -->\n'
           '<animation-list xmlns:android="http://schemas.android.com/apk/res/android" android:oneshot="false">\n'
           + "\n".join(frames) + "\n</animation-list>\n")
    open(f"{XML_DIR}/anim_tet_lights.xml", "w", encoding="utf-8").write(xml)
    minidom.parse(f"{XML_DIR}/anim_tet_lights.xml")
    print("ok anim_tet_lights.xml")


if __name__ == "__main__":
    make_corner()
    make_hangings()
    make_lights()
