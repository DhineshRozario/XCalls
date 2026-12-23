#!/usr/bin/env python3
"""Draws the NoRing PNG icons (needs Pillow). The Android icon is the vector in res/drawable."""
import math
import os
from PIL import Image, ImageDraw

BG = '#B3261E'
def arc(cx, cy, r, a0, a1, n=16):
    return [(cx + r*math.cos(math.radians(a0+(a1-a0)*i/n)), cy + r*math.sin(math.radians(a0+(a1-a0)*i/n))) for i in range(n+1)]
bell = arc(54, 48, 15, 180, 360) + [(69,62),(75,68),(75,71),(33,71),(33,68),(39,62)]
knob = arc(54, 33, 4, 0, 360)
clapper = arc(54, 73, 6, 0, 180)
slash = [(34,32),(75,76)]
def render(size):
    N = 4096; view = 76; off = (108-view)/2; k = N/view
    im = Image.new('RGB', (N,N), BG); d = ImageDraw.Draw(im)
    T = lambda pts: [((x-off)*k, (y-off)*k) for x,y in pts]
    for poly in (knob, bell, clapper): d.polygon(T(poly), fill='white')
    for w, c in ((11, BG), (5, 'white')):
        d.line(T(slash), fill=c, width=int(w*k))
        for x,y in T(slash):
            r = w*k/2; d.ellipse((x-r,y-r,x+r,y+r), fill=c)
    return im.resize((size,size), Image.LANCZOS)

os.chdir(os.path.join(os.path.dirname(__file__), ".."))
os.makedirs("store", exist_ok=True)
render(1024).save("ios/App/Assets.xcassets/AppIcon.appiconset/icon-1024.png", optimize=True)
render(512).save("store/play-icon-512.png", optimize=True)
