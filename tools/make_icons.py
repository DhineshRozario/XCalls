#!/usr/bin/env python3
"""Draws the NoRing PNG icons (needs Pillow): a keypad whose diagonal is the block slash.
The Android icon is the same design as a vector in res/drawable."""
import os
from PIL import Image, ImageDraw

WHITE, BG, ACCENT = "#FFFFFF", "#1F2A5C", "#FF6B57"


def render(size):
    n, view = 4096, 76
    k, off = n / view, (108 - view) / 2
    image = Image.new("RGB", (n, n), BG)
    draw = ImageDraw.Draw(image)

    def box(x, y, r):
        return [(x - r - off) * k, (y - r - off) * k, (x + r - off) * k, (y + r - off) * k]

    for i in (-1, 0, 1):
        for j in (-1, 0, 1):
            if i != j:
                draw.ellipse(box(54 + 12 * i, 54 + 12 * j, 3.2), fill=WHITE)
    draw.ellipse(box(54, 54, 29.5), outline=WHITE, width=int(5 * k))
    ends = [54 - 19.09, 54 + 19.09]
    draw.line([((v - off) * k, (v - off) * k) for v in ends], fill=ACCENT, width=int(7 * k))
    for v in ends:
        draw.ellipse(box(v, v, 3.5), fill=ACCENT)
    return image.resize((size, size), Image.LANCZOS)


os.chdir(os.path.join(os.path.dirname(__file__), ".."))
os.makedirs("store", exist_ok=True)
render(1024).save("ios/App/Assets.xcassets/AppIcon.appiconset/icon-1024.png", optimize=True)
render(512).save("store/play-icon-512.png", optimize=True)
