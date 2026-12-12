"""
Mưa rơi giống ngoài đời (vector, nhẹ).

Chạy:  python scripts/generate_rain.py   ->  app/src/main/res/drawable/anim_weather_rain.xml

Điểm khác với kiểu cũ (cả mảng vạch trượt đều nhau, nhìn là thấy lặp):
  - ~80 vệt mưa RIÊNG LẺ, vị trí ngẫu nhiên, mỗi vệt có tốc độ / độ trễ riêng nên không bao giờ lặp đều
  - 3 tầng chiều sâu: xa (mảnh, mờ, chậm), giữa, gần (dài, sáng, nhanh) -> có cảm giác khối
  - cùng nghiêng theo hướng gió, và cả mành mưa lắc nhẹ theo từng đợt gió giật
  - vệt mưa có đầu sáng hơn đuôi (giọt nước chuyển động mờ), bo tròn hai đầu
"""
import random
import xml.dom.minidom as minidom

P = "app/src/main/res/drawable/anim_weather_rain.xml"
W, H = 360, 168
SLOPE = -0.17            # độ nghiêng do gió: dx / dy (âm = rơi chếch sang trái)

# (số vệt, dài min-max, rộng min-max, alpha min-max, thời gian rơi ms min-max, màu)
LAYERS = [
    ("far", 34, (6, 9), (0.45, 0.6), (0.20, 0.32), (1250, 1700), "#CFE3FF"),
    ("mid", 30, (11, 15), (0.7, 0.9), (0.32, 0.46), (760, 980), "#D9EAFF"),
    ("near", 18, (18, 26), (1.0, 1.3), (0.46, 0.64), (470, 620), "#EAF4FF"),
]
CLIP = ("M26,2.5 L334,2.5 A23.5,23.5 0 0,1 357.5,26 L357.5,142 A23.5,23.5 0 0,1 334,165.5 "
        "L26,165.5 A23.5,23.5 0 0,1 2.5,142 L2.5,26 A23.5,23.5 0 0,1 26,2.5 Z")


def anim(prop, a, b, dur, off, interp="@android:anim/linear_interpolator", repeat="restart"):
    return (f'<objectAnimator android:duration="{dur}" android:propertyName="{prop}" android:valueFrom="{a:.2f}" '
            f'android:valueTo="{b:.2f}" android:repeatCount="infinite" android:repeatMode="{repeat}" '
            f'android:startOffset="{off}" android:interpolator="{interp}" />')


def target(name, anims):
    return (f'    <target android:name="{name}"><aapt:attr name="android:animation"><set android:ordering="together">\n        '
            + "\n        ".join(anims) + "\n    </set></aapt:attr></target>")


def build():
    rng = random.Random(77)
    body, targets = [], []
    for layer, n, ln, wd, al, du, col in LAYERS:
        for i in range(n):
            L = rng.uniform(*ln)
            x = rng.uniform(-30, W + 4)                    # chừa chỗ vì mưa chếch sang trái
            slope = SLOPE + rng.uniform(-0.025, 0.025)
            x0, y0 = x, -L
            x1, y1 = x0 + slope * L, y0 + L
            width = rng.uniform(*wd)
            alpha = rng.uniform(*al)
            nm = f"r_{layer}{i}"
            # thân vệt (mờ ở đuôi) + đầu giọt sáng hơn một chút
            tail = f"M{x0:.1f},{y0:.1f} L{x0 + (x1-x0)*0.62:.1f},{y0 + L*0.62:.1f}"
            head = f"M{x0 + (x1-x0)*0.55:.1f},{y0 + L*0.55:.1f} L{x1:.1f},{y1:.1f}"
            body.append(
                f'                <group android:name="{nm}">\n'
                f'                    <path android:pathData="{tail}" android:strokeColor="{col}" android:strokeWidth="{width:.2f}" '
                f'android:strokeAlpha="{alpha*0.55:.2f}" android:strokeLineCap="round" />\n'
                f'                    <path android:pathData="{head}" android:strokeColor="#FFFFFF" android:strokeWidth="{width:.2f}" '
                f'android:strokeAlpha="{alpha:.2f}" android:strokeLineCap="round" />\n'
                f'                </group>')
            dist = H + L * 2 + 6
            dur = rng.randint(*du)
            off = rng.randint(0, dur)
            targets.append(target(nm, [anim("translateY", 0, dist, dur, off),
                                       anim("translateX", 0, slope * dist, dur, off)]))
    # mành mưa lắc nhẹ theo từng đợt gió
    targets.append(target("rain_wind", [anim("rotation", -1.8, 1.8, 5200, 0, "@android:anim/accelerate_decelerate_interpolator", "reverse"),
                                        anim("translateX", -3, 3, 7300, 900, "@android:anim/accelerate_decelerate_interpolator", "reverse")]))
    xml = (f'<?xml version="1.0" encoding="utf-8"?>\n'
           f'<!-- Mưa rơi tự nhiên. Tạo bởi scripts/generate_rain.py -->\n'
           f'<animated-vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
           f'    xmlns:aapt="http://schemas.android.com/aapt">\n'
           f'    <aapt:attr name="android:drawable">\n'
           f'        <vector android:width="{W}dp" android:height="{H}dp" android:viewportWidth="{W}" android:viewportHeight="{H}">\n'
           f'            <clip-path android:pathData="{CLIP}" />\n'
           f'            <group android:name="rain_wind" android:pivotX="{W/2}" android:pivotY="0">\n'
           + "\n".join(body) + "\n            </group>\n        </vector>\n    </aapt:attr>\n"
           + "\n".join(targets) + "\n</animated-vector>\n")
    open(P, "w", encoding="utf-8").write(xml)
    minidom.parse(P)
    print("mưa:", sum(l[1] for l in LAYERS), "vệt")


if __name__ == "__main__":
    build()
