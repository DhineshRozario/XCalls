#!/usr/bin/env python3
"""Draws the XCalls PNG icons (needs Pillow): a telephone handset over a block sign.
The Android icon is the same design as a vector in res/drawable."""
import os
from PIL import Image, ImageDraw

WHITE, BG, ACCENT = "#FFFFFF", "#1F2A5C", "#FF6B57"


def curve(p0, c, p1):
    """Points along a quadratic Bezier, matching the Q commands in the Android vector."""
    return [tuple((1 - t) ** 2 * a + 2 * (1 - t) * t * b + t ** 2 * d for a, b, d in zip(p0, c, p1))
            for t in (i / 24 for i in range(25))]


def handset():
    points = (curve((-17, 2), (0, -20), (17, 2)) + curve((17, 8), (17, 10), (15, 10))
              + curve((9, 10), (7, 10), (7, 8)) + curve((7, 0), (0, -5), (-7, 0))
              + curve((-7, 8), (-7, 10), (-9, 10)) + curve((-15, 10), (-17, 10), (-17, 8)))
    s = 1.15 * 0.5 ** 0.5  # scale, turn 45 degrees anticlockwise and centre on (54, 54)
    return [(54 + (x + y) * s, 54 + (y - x) * s) for x, y in points]


def render(size):
    n, view = 4096, 76
    k, off = n / view, (108 - view) / 2
    image = Image.new("RGB", (n, n), BG)
    draw = ImageDraw.Draw(image)

    def box(x, y, r):
        return [(x - r - off) * k, (y - r - off) * k, (x + r - off) * k, (y + r - off) * k]

    draw.ellipse(box(54, 54, 29.5), outline=WHITE, width=int(5 * k))
    ends = [54 - 19.09, 54 + 19.09]
    draw.line([((v - off) * k, (v - off) * k) for v in ends], fill=ACCENT, width=int(7 * k))
    for v in ends:
        draw.ellipse(box(v, v, 3.5), fill=ACCENT)
    # The handset sits in front of the slash, separated by a background-coloured edge.
    outline = [((x - off) * k, (y - off) * k) for x, y in handset()]
    draw.line(outline + outline[:2], fill=BG, width=int(4.6 * k), joint="curve")
    draw.polygon(outline, fill=WHITE)
    return image.resize((size, size), Image.LANCZOS)


os.chdir(os.path.join(os.path.dirname(__file__), ".."))
os.makedirs("store", exist_ok=True)
render(1024).save("ios/App/Assets.xcassets/AppIcon.appiconset/icon-1024.png", optimize=True)
render(512).save("store/play-icon-512.png", optimize=True)
