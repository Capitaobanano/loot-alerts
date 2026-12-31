#!/usr/bin/env python3
"""Draws the icons: web/icon.png and Android's two layers. Original art, made for this app. Needs rsvg-convert."""
import math, os, subprocess
here = os.path.dirname(os.path.abspath(__file__))
def flake(cx, cy, r, w, o):
    arm = f'M{cx} {cy}V{cy-r}M{cx} {cy-r*.62:.1f}l{-r*.24:.1f} {-r*.2:.1f}M{cx} {cy-r*.62:.1f}l{r*.24:.1f} {-r*.2:.1f}'
    return f'<g stroke="#fff" stroke-width="{w}" stroke-linecap="round" fill="none" opacity="{o}">' + ''.join(f'<path d="{arm}" transform="rotate({k*60} {cx} {cy})"/>' for k in range(6)) + '</g>'
defs = '''<defs><radialGradient id="b" cx=".5" cy=".4" r=".75"><stop offset="0" stop-color="#4a2380"/><stop offset="1" stop-color="#120a24"/></radialGradient>
<linearGradient id="g" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#e04a4f"/><stop offset="1" stop-color="#a81f33"/></linearGradient></defs>'''
ticks = ''.join(f'<path d="M256 76v26" transform="rotate({k*30} 256 256)" stroke="#d9b8ff" stroke-width="7" stroke-linecap="round"/>' for k in range(12) if k % 3)
scope = f'''<circle cx="256" cy="256" r="182" fill="#0c0718" fill-opacity=".55" stroke="#b36bff" stroke-width="22"/>{ticks}
<g stroke="#b36bff" stroke-width="16" stroke-linecap="round"><path d="M256 40v82M256 390v82M40 256h82M390 256h82"/></g>
<rect x="172" y="246" width="168" height="112" rx="10" fill="url(#g)"/><rect x="158" y="204" width="196" height="52" rx="10" fill="#ee5c5e"/>
<rect x="238" y="204" width="36" height="154" fill="#ffd257"/><path d="M158 246h196v10H158z" fill="#7d1526" opacity=".45"/>
<path d="M256 204c-14-52-78-62-78-28 0 24 44 30 78 28zM256 204c14-52 78-62 78-28 0 24-44 30-78 28z" fill="none" stroke="#ffd257" stroke-width="18" stroke-linejoin="round"/>'''
def draw(body, size, out):
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">{defs}{body}</svg>'
    subprocess.run(['rsvg-convert', '-w', str(size), '-h', str(size), '-o', os.path.join(here, '..', out)], input=svg.encode(), check=True)
draw('<rect width="512" height="512" rx="112" fill="url(#b)"/>' + flake(82, 96, 34, 6, .55) + flake(436, 418, 30, 6, .5) + flake(428, 84, 20, 5, .4) + flake(78, 430, 20, 5, .4) + scope, 512, 'web/icon.png')
# Android cuts its own shape, a circle on many phones, so everything stays inside the middle 66 of 108.
d = 154 * math.sqrt(.5)
draw('<rect width="512" height="512" fill="url(#b)"/>', 432, 'res/drawable-xxhdpi/ic_bg.png')
draw(f'<g transform="translate(256 256) scale(.69) translate(-256 -256)">{scope}</g>' + ''.join(flake(round(256 + x*d), round(256 + y*d), 15, 3, .6) for x in (-1, 1) for y in (-1, 1)), 432, 'res/drawable-xxhdpi/ic_fg.png')
