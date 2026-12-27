#!/usr/bin/env python3
"""生成 ZakTodo 品牌图标（简约线条风格）。

视觉规范（owner 2026-12-27 更正）：
- 不做字母、不做拟物/渐变/阴影；与产品矩阵线条图标一致
- 统一线宽（108 网格上 6.2）、圆角端点、极简线性清单/对勾/圆点 motif
- #1D4ED8 蓝底圆角方形 + 白色线性清单（第一行对勾、其余圆点 + 横线）

产物：
- androidApp/src/main/res/mipmap-*/ic_launcher.png、ic_launcher_round.png（旧版系统）
- androidApp/src/main/res/drawable/ic_launcher_foreground.xml / ic_launcher_background.xml
- desktopApp/src/main/resources/zaktodo-icon.png（512）与 zaktodo-icon.icns
"""
import os
import subprocess
import tempfile
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ANDROID_RES = os.path.join(ROOT, "androidApp", "src", "main", "res")
DESKTOP_RES = os.path.join(ROOT, "desktopApp", "src", "main", "resources")

BLUE = (29, 78, 216, 255)   # #1D4ED8 — 产品矩阵蓝
WHITE = (255, 255, 255, 255)


def stroke(dr, x1, y1, x2, y2, width, color):
    """圆头圆角粗线。"""
    dr.line([x1, y1, x2, y2], fill=color, width=width)
    for cx, cy in ((x1, y1), (x2, y2)):
        dr.ellipse([cx - width / 2, cy - width / 2, cx + width / 2, cy + width / 2], fill=color)


def polyline(dr, pts, width, color):
    for a, b in zip(pts, pts[1:]):
        stroke(dr, a[0], a[1], b[0], b[1], width, color)


def draw_icon(size, rounded=True):
    """绘制完整应用图标。返回 RGBA。"""
    scale = 4
    S = size * scale
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if rounded:
        d.rounded_rectangle([0, 0, S - 1, S - 1], radius=int(S * 0.235), fill=BLUE)
    else:
        d.ellipse([0, 0, S - 1, S - 1], fill=BLUE)

    k = S / 108.0
    w = int(6.2 * k)
    # 三行清单：第一行对勾 + 横线；第二、三行圆点 + 横线
    # Row 1 — check
    polyline(d, [(29 * k, 41 * k), (35.5 * k, 47.5 * k), (46 * k, 35.5 * k)], w, WHITE)
    stroke(d, 55 * k, 41 * k, 81 * k, 41 * k, w, WHITE)
    # Row 2 — dot + line
    cx, cy, r = 36 * k, 58 * k, 5.6 * k
    d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=WHITE, width=w)
    stroke(d, 55 * k, 58 * k, 81 * k, 58 * k, w, WHITE)
    # Row 3 — dot + shorter line
    cx, cy = 36 * k, 75 * k
    d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=WHITE, width=w)
    stroke(d, 55 * k, 75 * k, 74 * k, 75 * k, w, WHITE)

    return img.resize((size, size), Image.LANCZOS)


def write_android_legacy():
    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for name, size in densities.items():
        out_dir = os.path.join(ANDROID_RES, f"mipmap-{name}")
        os.makedirs(out_dir, exist_ok=True)
        draw_icon(size, rounded=True).save(os.path.join(out_dir, "ic_launcher.png"))
        draw_icon(size, rounded=False).save(os.path.join(out_dir, "ic_launcher_round.png"))


def write_android_adaptive():
    drawable_dir = os.path.join(ANDROID_RES, "drawable")
    os.makedirs(drawable_dir, exist_ok=True)
    bg_xml = """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#FF1D4ED8"
        android:pathData="M0,0 L108,0 L108,108 L0,108 Z" />
</vector>
"""
    fg_xml = """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <!-- 极简线性清单：统一线宽 6.2、圆角端点 -->
    <path
        android:pathData="M29,41 L35.5,47.5 L46,35.5"
        android:strokeColor="#FFFFFFFF"
        android:strokeWidth="6.2"
        android:strokeLineCap="round"
        android:strokeLineJoin="round" />
    <path
        android:pathData="M55,41 L81,41"
        android:strokeColor="#FFFFFFFF"
        android:strokeWidth="6.2"
        android:strokeLineCap="round" />
    <path
        android:pathData="M36,52.4 a5.6,5.6 0 1,0 0,11.2 a5.6,5.6 0 1,0 0,-11.2"
        android:strokeColor="#FFFFFFFF"
        android:strokeWidth="6.2"
        android:strokeLineCap="round"
        android:strokeLineJoin="round" />
    <path
        android:pathData="M55,58 L81,58"
        android:strokeColor="#FFFFFFFF"
        android:strokeWidth="6.2"
        android:strokeLineCap="round" />
    <path
        android:pathData="M36,69.4 a5.6,5.6 0 1,0 0,11.2 a5.6,5.6 0 1,0 0,-11.2"
        android:strokeColor="#FFFFFFFF"
        android:strokeWidth="6.2"
        android:strokeLineCap="round"
        android:strokeLineJoin="round" />
    <path
        android:pathData="M55,75 L74,75"
        android:strokeColor="#FFFFFFFF"
        android:strokeWidth="6.2"
        android:strokeLineCap="round" />
</vector>
"""
    with open(os.path.join(drawable_dir, "ic_launcher_background.xml"), "w", encoding="utf-8") as f:
        f.write(bg_xml)
    with open(os.path.join(drawable_dir, "ic_launcher_foreground.xml"), "w", encoding="utf-8") as f:
        f.write(fg_xml)


def write_desktop_icon():
    os.makedirs(DESKTOP_RES, exist_ok=True)
    master = draw_icon(512, rounded=True)
    master.save(os.path.join(DESKTOP_RES, "zaktodo-icon.png"))
    with tempfile.TemporaryDirectory() as tmp:
        iconset = os.path.join(tmp, "zaktodo.iconset")
        os.makedirs(iconset)
        specs = [
            ("icon_16x16.png", 16), ("icon_16x16@2x.png", 32),
            ("icon_32x32.png", 32), ("icon_32x32@2x.png", 64),
            ("icon_128x128.png", 128), ("icon_128x128@2x.png", 256),
            ("icon_256x256.png", 256), ("icon_256x256@2x.png", 512),
            ("icon_512x512.png", 512), ("icon_512x512@2x.png", 1024),
        ]
        for name, size in specs:
            master.resize((size, size), Image.LANCZOS).save(os.path.join(iconset, name))
        subprocess.run(["iconutil", "-c", "icns", iconset, "-o", os.path.join(DESKTOP_RES, "zaktodo-icon.icns")], check=True)


if __name__ == "__main__":
    write_android_legacy()
    write_android_adaptive()
    write_desktop_icon()
    print("icons generated")
