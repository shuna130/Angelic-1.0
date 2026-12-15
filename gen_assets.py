# Генерирует все ресурсы ANGELIC: текстуры, модели, звуки, рецепты, lang, mods.toml, gradle.properties.
# Запускается из папки gen/, результат: src/main/resources и gradle.properties.
import json, os, math, wave, struct, subprocess, shutil
import random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

R = 'src/main/resources'
A = R + '/assets/angelic'

def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(o, open(p, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)

def save(im, p):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p)

def text(p, s):
    os.makedirs(os.path.dirname(p) or '.', exist_ok=True)
    open(p, 'w', encoding='utf-8').write(s)

# --- gradle.properties для Forge MDK 1.20.1-47.3.0 ---
text('gradle.properties', """org.gradle.jvmargs=-Xmx3G
org.gradle.daemon=false
minecraft_version=1.20.1
minecraft_version_range=[1.20.1,1.21)
forge_version=47.3.0
forge_version_range=[47,)
loader_version_range=[47,)
mapping_channel=official
mapping_version=1.20.1
mod_id=angelic
mod_name=ANGELIC
mod_license=All Rights Reserved
mod_version=0.1.0
mod_group_id=com.angelic
mod_authors=ANGELIC
mod_description=Eight angel races
""")
text(R + '/META-INF/mods.toml', """modLoader="javafml"
loaderVersion="[47,)"
license="All Rights Reserved"
[[mods]]
modId="angelic"
version="0.1.0"
displayName="ANGELIC"
description="Eight angel races for Minecraft 1.20.1"
[[dependencies.angelic]]
modId="forge"
mandatory=true
versionRange="[47,)"
ordering="NONE"
side="BOTH"
[[dependencies.angelic]]
modId="minecraft"
mandatory=true
versionRange="[1.20.1]"
ordering="NONE"
side="BOTH"
""")
text(R + '/pack.mcmeta', '{"pack":{"description":"ANGELIC","pack_format":15}}')


# =================== частицы ===================
def grid(n):
    ys, xs = np.mgrid[0:n, 0:n]
    u = (xs + .5) / n * 2 - 1; v = (ys + .5) / n * 2 - 1
    return u, v, np.hypot(u, v), np.arctan2(v, u)

def to_img(alpha):
    a = (np.clip(alpha, 0, 1) * 255).astype(np.uint8)
    im = np.zeros(a.shape + (4,), np.uint8); im[..., :3] = 255; im[..., 3] = a
    return Image.fromarray(im, 'RGBA')

def drawn(n, fn, blur=0.8):
    m = Image.new('L', (n * 4, n * 4), 0)
    fn(ImageDraw.Draw(m), n * 4)
    m = m.resize((n, n), Image.LANCZOS).filter(ImageFilter.GaussianBlur(blur))
    return to_img(np.asarray(m) / 255.0)

N = 64
def shape(name):
    u, v, r, a = grid(N)
    if name == 'orb': return to_img(np.clip(1 - r, 0, 1) ** 2.2 * .7 + np.exp(-(r * 4.5) ** 2) * .9)
    if name == 'ember': return to_img(np.exp(-(r * 3.2) ** 2))
    if name == 'ring': return to_img(1 - np.abs(r - .6) * 6)
    if name == 'rune': return to_img(np.maximum(1 - np.abs(np.abs(u) + np.abs(v) - .7) * 9, (1 - r * 3)))
    if name == 'wisp': return to_img((1 - np.hypot(u * 1.8, v * .9)) * 1.5)
    if name == 'flame':
        vv = (v + 1) / 2
        wd = 0.5 * np.sin(np.pi * np.clip(vv, 0, 1) ** 0.7)
        return to_img(np.clip(1 - np.abs(u) / (wd + 1e-3), 0, 1) * (vv > 0.03) * 1.3)
    if name == 'star':
        s = np.abs(u) ** .5 + np.abs(v) ** .5
        return to_img(np.clip(1.5 - s * 1.3, 0, 1) + np.clip(1 - r, 0, 1) ** 3)
    if name == 'spark': return to_img(np.maximum(np.clip(1 - r * 2.5, 0, 1) ** 2, 1 - np.minimum(np.abs(u), np.abs(v)) * 14) * (1 - r))
    if name == 'sun_p': return to_img(np.clip(np.clip(1 - r * 1.05, 0, 1) * (0.55 + 0.45 * np.cos(8 * a)), 0, 1) + np.clip(1 - r, 0, 1) ** 3)
    if name == 'ray_p': return to_img(np.exp(-(u * 5) ** 2) * np.clip(1 - np.abs(v), 0, 1))
    if name == 'shard': return to_img(np.clip(1.4 - (np.abs(u) * 1.7 + np.abs(v) * .6) / .5, 0, 1))
    if name == 'feather_p':
        def f(d, s):
            pts = []
            for k in range(40):
                t = k / 40 * 2 * math.pi
                x = math.cos(t) * 0.16 * s; y = math.sin(t) * 0.42 * s
                ca, sa = math.cos(0.6), math.sin(0.6)
                pts.append((s / 2 + x * ca - y * sa, s / 2 + x * sa + y * ca))
            d.polygon(pts, fill=255)
        return drawn(N, f)
    if name == 'shield_p':
        def f(d, s):
            d.polygon([(s * .5, s * .1), (s * .8, s * .22), (s * .76, s * .6), (s * .5, s * .9), (s * .24, s * .6), (s * .2, s * .22)], fill=255)
            d.polygon([(s * .5, s * .26), (s * .66, s * .32), (s * .63, s * .56), (s * .5, s * .72), (s * .37, s * .56), (s * .34, s * .32)], fill=90)
        return drawn(N, f)
    if name == 'eye_p':
        def f(d, s):
            pts = [(s * (.08 + .84 * k / 30), s * (.5 - .26 * (1 - (2 * k / 30 - 1) ** 2))) for k in range(31)]
            pts += [(s * (.08 + .84 * k / 30), s * (.5 + .26 * (1 - (2 * k / 30 - 1) ** 2))) for k in range(30, -1, -1)]
            d.polygon(pts, fill=255)
            d.ellipse([s * .38, s * .38, s * .62, s * .62], fill=60)
            d.ellipse([s * .46, s * .46, s * .54, s * .54], fill=255)
        return drawn(N, f)
    if name == 'skull_p':
        def f(d, s):
            d.ellipse([s * .22, s * .1, s * .78, s * .66], fill=255)
            d.rectangle([s * .35, s * .58, s * .65, s * .86], fill=255)
            d.ellipse([s * .32, s * .34, s * .46, s * .5], fill=0); d.ellipse([s * .54, s * .34, s * .68, s * .5], fill=0)
            d.polygon([(s * .5, s * .5), (s * .46, s * .6), (s * .54, s * .6)], fill=0)
        return drawn(N, f)

    if name in ('fire', 'fire2'):
        vv = (v + 1) / 2; lean = .18 if name == 'fire' else -.15; ph = 0 if name == 'fire' else 2.1
        cx = lean * (1 - vv) ** 2 + .1 * np.sin(vv * 8 + ph) * (1 - vv)
        wd = .5 * np.sin(np.pi * np.clip(vv, 0, 1) ** .65)
        body = np.clip(1 - np.abs(u - cx) / (wd + 1e-3), 0, 1)
        core = np.clip(1 - np.abs(u - cx) / (wd * .45 + 1e-3), 0, 1) * (vv > .3)
        return to_img(np.clip(body * 1.1 + core * .6, 0, 1) * (vv > .02))
    if name == 'bubble':
        return to_img(np.clip(1 - np.abs(r - .62) * 8, 0, 1) * .8 + np.exp(-(((u + .25) ** 2 + (v + .25) ** 2) * 60)))
    if name == 'drop':
        def f(d, s):
            d.ellipse([s * .24, s * .38, s * .76, s * .92], fill=255)
            d.polygon([(s * .5, s * .06), (s * .3, s * .56), (s * .7, s * .56)], fill=255)
        return drawn(N, f)
    if name == 'leaf':
        def f(d, s):
            pts = []
            for k in range(40):
                t = k / 40 * 2 * math.pi
                x = math.cos(t) * .17 * s; y = math.sin(t) * .42 * s
                ca, sa = math.cos(.7), math.sin(.7)
                pts.append((s / 2 + x * ca - y * sa, s / 2 + x * sa + y * ca))
            d.polygon(pts, fill=255)
            d.line([(s * .25, s * .75), (s * .75, s * .25)], fill=120, width=int(s * .03))
        return drawn(N, f)
    if name == 'rock':
        def f(d, s): d.polygon([(s * .2, s * .55), (s * .35, s * .22), (s * .66, s * .18), (s * .82, s * .5), (s * .7, s * .8), (s * .38, s * .84)], fill=255)
        return drawn(N, f, .5)
    if name == 'boltp':
        def f(d, s): d.line([(s * .62, s * .08), (s * .38, s * .46), (s * .6, s * .5), (s * .34, s * .92)], fill=255, width=int(s * .09))
        return drawn(N, f, .6)
    if name == 'snow':
        def f(d, s):
            for k in range(6):
                a = k * math.pi / 3; ex, ey = s / 2 + math.cos(a) * s * .42, s / 2 + math.sin(a) * s * .42
                d.line([s / 2, s / 2, ex, ey], fill=255, width=int(s * .05))
                mx, my = s / 2 + math.cos(a) * s * .26, s / 2 + math.sin(a) * s * .26
                for sg in (-1, 1): d.line([mx, my, mx + math.cos(a + sg * .8) * s * .12, my + math.sin(a + sg * .8) * s * .12], fill=255, width=int(s * .04))
        return drawn(N, f, .6)
    if name == 'gem':
        def f(d, s):
            d.polygon([(s * .5, s * .08), (s * .84, s * .4), (s * .5, s * .92), (s * .16, s * .4)], fill=255)
            d.line([(s * .16, s * .4), (s * .84, s * .4)], fill=120, width=int(s * .03)); d.line([(s * .5, s * .08), (s * .5, s * .92)], fill=160, width=int(s * .03))
        return drawn(N, f, .6)
    raise KeyError(name)

SETS = [['orb'] * 4 + ['ember'] * 2 + ['star'], ['orb'] * 4 + ['ember'] * 2 + ['spark'], ['orb'] * 4 + ['ember'] * 2 + ['spark'],
        ['orb'] * 4 + ['wisp'] * 2 + ['ember'], ['orb'] * 3 + ['ember'] * 3 + ['flame'], ['orb'] * 3 + ['ember'] * 3 + ['flame'] * 2,
        ['orb'] * 4 + ['ember'] * 2 + ['star'], ['orb'] * 4 + ['ember'] * 2 + ['spark']]
# демоны: сначала 7 «обычных» текстур, затем демонические (порядок совпадает с EXTRA в GlowParticle)
SETS += [['orb'] * 3 + ['ember'] * 3 + ['flame'] + ['fire', 'fire', 'fire2', 'spark'],
         ['orb'] * 3 + ['wisp'] * 3 + ['ember'] + ['wisp', 'wisp', 'rune'],
         ['orb'] * 2 + ['ember'] * 3 + ['flame'] * 2 + ['fire', 'fire', 'fire2', 'fire2', 'fire', 'spark'],
         ['orb'] * 3 + ['wisp'] * 3 + ['spark'] + ['wisp', 'wisp', 'spark', 'rune'],
         ['orb'] * 3 + ['ember'] * 2 + ['spark'] * 2 + ['rune', 'spark', 'star'],
         ['orb'] * 4 + ['ember'] * 3 + ['drop', 'drop', 'drop', 'ember'],
         ['orb'] * 4 + ['ember'] * 2 + ['rune'] + ['rune', 'rune', 'spark'],
         ['orb'] * 3 + ['ember'] * 2 + ['flame'] + ['rune'] + ['fire', 'fire', 'fire2', 'rune', 'rune']]
# нежить
SETS += [['orb'] * 3 + ['ember'] * 2 + ['wisp'] * 2, ['orb'] * 3 + ['spark'] * 2 + ['ember'] * 2, ['orb'] * 2 + ['wisp'] * 4,
         ['orb'] * 3 + ['ember'] * 2 + ['wisp'], ['orb'] * 3 + ['spark'] * 2 + ['rune'], ['orb'] * 3 + ['ember'] * 2 + ['spark'],
         ['orb'] * 3 + ['rune'] * 2 + ['ember'], ['orb'] * 3 + ['wisp'] * 2 + ['rune'] * 2]
# духи
SETS += [['orb'] * 3 + ['ring'] * 2 + ['wisp'] * 3, ['orb'] * 3 + ['leaf'] * 3 + ['spark'], ['orb'] * 3 + ['bubble'] * 3 + ['drop'],
         ['orb'] * 3 + ['rock'] * 3 + ['ember'], ['orb'] * 2 + ['fire'] * 3 + ['fire2'] * 2 + ['ember'], ['orb'] * 3 + ['boltp'] * 3 + ['spark'] * 2,
         ['orb'] * 3 + ['snow'] * 3 + ['shard'], ['orb'] * 3 + ['gem'] * 3 + ['spark'] * 2]
for nm in sorted({x for s in SETS for x in s}):
    save(shape(nm), f'{A}/textures/particle/{nm}.png')
u, v, r, a = grid(128)
save(to_img(np.exp(-r * r * 3.2)), f'{A}/textures/particle/flash.png')
for i, s in enumerate(SETS):
    w(f'{A}/particles/glow_{i}.json', {"textures": [f"angelic:{x}" for x in s]})
    w(f'{A}/particles/flash_{i}.json', {"textures": ["angelic:flash"]})

# =================== текстуры интерфейса ===================
def rgba(mask):
    return to_img(np.asarray(mask) / 255.0)

def gui_draw(n, fn, blur=0.7):
    m = Image.new('L', (n * 2, n * 2), 0)
    fn(ImageDraw.Draw(m), n * 2)
    return rgba(m.resize((n, n), Image.LANCZOS).filter(ImageFilter.GaussianBlur(blur)))

u, v, r, a = grid(128)
save(to_img((1 - np.clip(r, 0, 1)) ** 2), A + '/textures/gui/glow.png')

def ring_fn(d, s):
    c = s / 2
    d.ellipse([c - 238, c - 238, c + 238, c + 238], outline=255, width=5)
    d.ellipse([c - 214, c - 214, c + 214, c + 214], outline=170, width=2)
    for k in range(72):
        ang = k * math.pi / 36; l0 = 222 if k % 6 else 218
        d.line([c + math.cos(ang) * l0, c + math.sin(ang) * l0, c + math.cos(ang) * 238, c + math.sin(ang) * 238], fill=255, width=3 if k % 6 == 0 else 2)
save(gui_draw(256, ring_fn), A + '/textures/gui/ring.png')

def runes_fn(d, s):
    c = s / 2; rr = random.Random(5)
    d.ellipse([c - 238, c - 238, c + 238, c + 238], outline=255, width=5)
    d.ellipse([c - 160, c - 160, c + 160, c + 160], outline=200, width=3)
    for k in range(24):
        ang = k * math.pi / 12; cx = c + math.cos(ang) * 200; cy = c + math.sin(ang) * 200
        kind = rr.randint(0, 3)
        for j in range(rr.randint(2, 3)):
            a2 = rr.random() * 6.28
            d.line([cx, cy, cx + math.cos(a2) * 22, cy + math.sin(a2) * 22], fill=255, width=4)
        if kind == 0: d.ellipse([cx - 7, cy - 7, cx + 7, cy + 7], outline=255, width=3)
        if kind == 1: d.polygon([(cx, cy - 12), (cx + 10, cy + 8), (cx - 10, cy + 8)], outline=255)
save(gui_draw(256, runes_fn), A + '/textures/gui/runering.png')

def eyes_fn(d, s):
    c = s / 2
    d.ellipse([c - 238, c - 238, c + 238, c + 238], outline=255, width=4)
    d.ellipse([c - 150, c - 150, c + 150, c + 150], outline=200, width=3)
    for k in range(8):
        ang = k * math.pi / 4; cx = c + math.cos(ang) * 194; cy = c + math.sin(ang) * 194
        pts = []
        for t in range(0, 21):
            x = -26 + 52 * t / 20; y = 14 * (1 - (x / 26) ** 2)
            pts.append((x, -y))
        pts += [(x, -y) for x, y in reversed([(p[0], -p[1]) for p in pts])]
        ca, sa = math.cos(ang + math.pi / 2), math.sin(ang + math.pi / 2)
        pp = [(cx + x * ca - y * sa, cy + x * sa + y * ca) for x, y in pts]
        d.polygon(pp, outline=255)
        d.ellipse([cx - 8, cy - 8, cx + 8, cy + 8], fill=255)
save(gui_draw(256, eyes_fn), A + '/textures/gui/eyering.png')

uu, vv = np.meshgrid(np.arange(64), np.arange(256))
sig = 5 + vv * 0.03
save(to_img(np.exp(-((uu - 31.5) / sig) ** 2) * (1 - vv / 256.0) ** 1.3), A + '/textures/gui/ray.png')

def chain_a(d, s):
    for sgn in (1, -1):
        for k in range(7):
            cx = s * (.1 + .8 * k / 6); cy = s * (.1 + .8 * k / 6) if sgn == 1 else s * (.9 - .8 * k / 6)
            pts = []
            for t in range(24):
                ang = t / 24 * 6.2832
                x = math.cos(ang) * s * .1; y = math.sin(ang) * s * .055
                rot = math.pi / 4 * sgn + (math.pi / 2 if k % 2 else 0)
                pts.append((cx + x * math.cos(rot) - y * math.sin(rot), cy + x * math.sin(rot) + y * math.cos(rot)))
            d.line(pts + [pts[0]], fill=255, width=5)
    d.rectangle([s * .38, s * .46, s * .62, s * .7], fill=255)
    d.arc([s * .42, s * .3, s * .58, s * .56], 180, 360, fill=255, width=5)
save(gui_draw(48, chain_a, 0.4), A + '/textures/gui/chain_a.png')

def chain_b(d, s):
    for sgn in (1, -1):
        x0, y0, x1, y1 = (s * .05, s * .05, s * .95, s * .95) if sgn == 1 else (s * .05, s * .95, s * .95, s * .05)
        d.line([x0, y0, x1, y1], fill=255, width=8)
        for k in range(1, 8):
            px = x0 + (x1 - x0) * k / 8; py = y0 + (y1 - y0) * k / 8
            d.polygon([(px - 6, py - 6 * sgn), (px + 6, py + 6 * sgn), (px + 14 * (1 if k % 2 else -1), py - 14 * sgn * (1 if k % 2 else -1))], fill=255)
    d.polygon([(s * .5, s * .38), (s * .66, s * .5), (s * .5, s * .66), (s * .34, s * .5)], fill=255)
save(gui_draw(48, chain_b, 0.4), A + '/textures/gui/chain_b.png')

def eye_gui(d, s):
    pts = [(s * (.04 + .92 * k / 30), s * (.5 - .3 * (1 - (2 * k / 30 - 1) ** 2))) for k in range(31)]
    pts += [(s * (.04 + .92 * k / 30), s * (.5 + .3 * (1 - (2 * k / 30 - 1) ** 2))) for k in range(30, -1, -1)]
    d.line(pts + [pts[0]], fill=255, width=6)
    d.ellipse([s * .36, s * .36, s * .64, s * .64], outline=255, width=5)
    d.ellipse([s * .46, s * .46, s * .54, s * .54], fill=255)
save(gui_draw(64, eye_gui, 0.5), A + '/textures/gui/eye.png')


# =================== текстуры эффектов способностей ===================
n2 = 256
yy, xx = np.mgrid[0:n2, 0:n2]
lat = np.zeros((n2, n2))
for k in range(-4, 8):
    lat = np.maximum(lat, np.exp(-((((xx + yy) - k * 64) % 128 - 0) / 2.2) ** 2))
    lat = np.maximum(lat, np.exp(-((((xx - yy) - k * 64) % 128 - 0) / 2.2) ** 2))
dots = np.zeros((n2, n2))
for gx in range(0, 256, 64):
    for gy in range(0, 256, 64):
        dots = np.maximum(dots, np.exp(-(((xx - gx) ** 2 + (yy - gy) ** 2) / 20.0)))
fill = 0.10 + 0.05 * np.sin(xx / 20.0) * np.sin(yy / 17.0)
save(to_img(np.clip(lat * .75 + dots * .9 + fill, 0, 1)), A + '/textures/vfx/lattice.png')
u, v, r, a = grid(256)
save(to_img(np.exp(-((r - .86) / .045) ** 2) * .95 + np.exp(-((r - .8) / .12) ** 2) * .25), A + '/textures/vfx/shock.png')
xs, ys = np.meshgrid(np.arange(64), np.arange(256))
col = (np.exp(-((xs - 32) / 26.0) ** 2) * .22 + (np.sin(xs * .4) > .6) * .3) * (0.5 + 0.5 * np.sin(ys / 9.0)) + np.exp(-((xs - 32) / 4.0) ** 2) * .5
save(to_img(np.clip(col, 0, 1)), A + '/textures/vfx/column.png')

# =================== перо и пламя для 3D-крыльев ===================
f = Image.new('RGBA', (64, 128), (0, 0, 0, 0)); d = ImageDraw.Draw(f)
d.polygon([(32, 2)] + [(32 + 28 * math.sin(t / 20 * math.pi) ** 0.8 * (1 if True else 0), 4 + 120 * t / 20 * 0.98) for t in range(0, 21)] + [(32, 124)] + [(32 - 28 * math.sin(t / 20 * math.pi) ** 0.8, 4 + 120 * t / 20 * 0.98) for t in range(20, -1, -1)], fill=(236, 236, 242, 255))
for y in range(10, 116, 6):
    wd = 26 * math.sin((y - 4) / 120 * math.pi) ** 0.8
    d.line([32, y, 32 - wd, y + 9], fill=(196, 196, 210, 255), width=2); d.line([32, y, 32 + wd, y + 9], fill=(196, 196, 210, 255), width=2)
d.line([32, 2, 32, 122], fill=(255, 255, 255, 255), width=3)
save(f.resize((32, 64), Image.LANCZOS), A + '/textures/entity/feather.png')
save(Image.new('RGBA', (4, 4), (255, 255, 255, 255)), A + '/textures/entity/white.png')
uf, vf, rf, af = grid(32)
vv2 = (vf + 1) / 2
wd2 = 0.55 * np.sin(np.pi * np.clip(vv2, 0, 1) ** 0.7)
save(to_img(np.clip(1 - np.abs(uf) / (wd2 + 1e-3), 0, 1) * (vv2 > 0.03) * 1.2), A + '/textures/entity/flame.png')

# =================== иконки способностей (48 px, 9 штук на расу) ===================
def P(cx, cy, rr, ang): return (cx + rr * math.cos(ang), cy + rr * math.sin(ang))
def ell(d, cx, cy, rx, ry, rot, col, wd):
    pts = []
    for t in range(41):
        ang = t / 40 * 6.2832; x = math.cos(ang) * rx; y = math.sin(ang) * ry
        pts.append((cx + x * math.cos(rot) - y * math.sin(rot), cy + x * math.sin(rot) + y * math.cos(rot)))
    d.line(pts, fill=col, width=wd)
def star(d, cx, cy, r1, r2, n, col):
    pts = []
    for k in range(n * 2):
        pts.append(P(cx, cy, r1 if k % 2 == 0 else r2, -math.pi / 2 + k * math.pi / n))
    d.polygon(pts, fill=col)

def m_orb(d, im, c, w, k):
    d.ellipse([34, 34, 94, 94], fill=c); d.ellipse([46, 46, 82, 82], fill=w)
    for t in range(8): d.line([P(64, 64, 40, t * .785), P(64, 64, 56, t * .785)], fill=c, width=5)
def m_beam(d, im, c, w, k):
    d.line([(22, 104), (98, 30)], fill=c, width=18); d.line([(22, 104), (98, 30)], fill=w, width=6)
    d.ellipse([86, 18, 114, 46], fill=c); d.ellipse([94, 26, 106, 38], fill=w)
def m_wing(d, im, c, w, k):
    for t in range(6):
        a = math.radians(-100 + t * 20); b = (44, 100); tip = (b[0] + 66 * math.cos(a), b[1] + 66 * math.sin(a))
        d.line([b, tip], fill=c, width=12); d.line([b, ((b[0] + tip[0]) / 2 + 4, (b[1] + tip[1]) / 2)], fill=w, width=4)
def m_arrows(d, im, c, w, k):
    for x in (34, 64, 94):
        d.line([(x, 20), (x, 88)], fill=c, width=7); d.polygon([(x - 13, 78), (x + 13, 78), (x, 108)], fill=w)
def m_heal(d, im, c, w, k):
    d.rectangle([52, 24, 76, 104], fill=c); d.rectangle([24, 52, 104, 76], fill=c); d.rectangle([58, 58, 70, 70], fill=w)
    star(d, 100, 28, 10, 3, 4, w); star(d, 26, 100, 8, 2, 4, w)
def m_shield(d, im, c, w, k):
    d.polygon([(64, 14), (104, 30), (98, 78), (64, 114), (30, 78), (24, 30)], fill=c)
    d.polygon([(64, 28), (90, 38), (86, 72), (64, 98), (42, 72), (38, 38)], fill=k); d.line([(64, 34), (64, 92)], fill=w, width=6); d.line([(46, 58), (82, 58)], fill=w, width=6)
def m_dome(d, im, c, w, k):
    d.arc([18, 30, 110, 122], 180, 360, fill=c, width=11); d.line([(12, 76), (116, 76)], fill=c, width=8)
    d.arc([36, 46, 92, 104], 180, 360, fill=w, width=5); d.ellipse([58, 52, 70, 64], fill=w)
def m_chain(d, im, c, w, k):
    for cx, cy, rot in [(38, 38, .785), (64, 64, -.785), (90, 90, .785)]: ell(d, cx, cy, 22, 13, rot, c, 8)
    ell(d, 64, 64, 22, 13, -.785, w, 3)
def m_eye(d, im, c, w, k):
    pts = [(14 + 100 * i / 40, 64 - 32 * (1 - (2 * i / 40 - 1) ** 2)) for i in range(41)] + [(14 + 100 * i / 40, 64 + 32 * (1 - (2 * i / 40 - 1) ** 2)) for i in range(40, -1, -1)]
    d.polygon(pts, fill=c); d.ellipse([44, 44, 84, 84], fill=w); d.ellipse([56, 56, 72, 72], fill=k)
def m_portal(d, im, c, w, k):
    ell(d, 64, 64, 26, 48, 0, c, 9); ell(d, 64, 64, 14, 32, 0, w, 4)
    for t in range(6): d.ellipse([60 + 8 * math.cos(t), 24 + t * 14, 68 + 8 * math.cos(t), 32 + t * 14], fill=c)
def m_clock(d, im, c, w, k):
    d.ellipse([20, 20, 108, 108], outline=c, width=9); d.line([(64, 64), (64, 34)], fill=w, width=7); d.line([(64, 64), (88, 76)], fill=w, width=7)
    for t in range(12): d.line([P(64, 64, 34, t * .5236), P(64, 64, 42, t * .5236)], fill=c, width=3)
def m_shards(d, im, c, w, k):
    for pts in ([(64, 10), (82, 54), (64, 70), (46, 54)], [(24, 50), (40, 86), (26, 100), (14, 78)], [(100, 48), (114, 84), (98, 100), (86, 78)], [(66, 76), (84, 112), (64, 120), (50, 100)]):
        d.polygon(pts, fill=c); d.line(pts + [pts[0]], fill=w, width=3)
def m_mirror(d, im, c, w, k):
    d.polygon([(64, 12), (102, 64), (64, 116), (26, 64)], outline=c, width=8); d.polygon([(64, 30), (88, 64), (64, 98), (40, 64)], outline=w, width=4); d.line([(36, 36), (92, 92)], fill=w, width=4)
def m_skull(d, im, c, w, k):
    d.ellipse([30, 16, 98, 84], fill=w); d.rectangle([46, 76, 82, 106], fill=w)
    d.ellipse([40, 46, 58, 68], fill=k); d.ellipse([70, 46, 88, 68], fill=k); d.polygon([(64, 62), (58, 76), (70, 76)], fill=k)
    for x in (52, 64, 76): d.line([(x, 88), (x, 104)], fill=k, width=3)
    d.ellipse([22, 8, 106, 92], outline=c, width=5)
def m_soul(d, im, c, w, k):
    d.polygon([(40, 56), (88, 56), (76, 90), (82, 116), (64, 100), (46, 116), (52, 90)], fill=c)
    d.ellipse([38, 18, 90, 70], fill=w); d.ellipse([50, 36, 60, 50], fill=k); d.ellipse([68, 36, 78, 50], fill=k)
def m_slash(d, im, c, w, k):
    m = Image.new('L', (128, 128), 0); md = ImageDraw.Draw(m); md.ellipse([12, 12, 116, 116], fill=255); md.ellipse([42, 4, 136, 98], fill=0)
    im.paste(c, mask=m); m2 = Image.new('L', (128, 128), 0); md2 = ImageDraw.Draw(m2); md2.ellipse([24, 24, 106, 106], fill=255); md2.ellipse([42, 12, 136, 98], fill=0); im.paste(w, mask=m2)
def m_blade(d, im, c, w, k):
    d.polygon([(64, 6), (78, 30), (78, 80), (50, 80), (50, 30)], fill=w); d.polygon([(64, 6), (78, 30), (78, 80), (64, 80)], fill=c)
    d.rectangle([32, 80, 96, 92], fill=c); d.rectangle([58, 92, 70, 118], fill=c); d.ellipse([54, 114, 74, 126], fill=c)
def m_scale(d, im, c, w, k):
    d.line([(64, 20), (64, 106)], fill=c, width=7); d.line([(20, 38), (108, 38)], fill=c, width=7); d.rectangle([44, 104, 84, 114], fill=c)
    for x in (20, 108):
        d.line([(x, 38), (x - 16 if x < 60 else x + 16, 74)], fill=w, width=3); d.line([(x, 38), (x + 16 if x < 60 else x - 16, 74)], fill=w, width=3)
    d.polygon([(4, 74), (36, 74), (20, 90)], fill=c); d.polygon([(92, 74), (124, 74), (108, 90)], fill=c)
def m_crack(d, im, c, w, k):
    pts = [(64, 8), (50, 38), (74, 54), (46, 86), (68, 120)]; d.line(pts, fill=c, width=14); d.line(pts, fill=w, width=5)
    d.line([(74, 54), (96, 62)], fill=c, width=7); d.line([(46, 86), (26, 90)], fill=c, width=7)
def m_flame(d, im, c, w, k):
    d.polygon([(64, 8), (86, 42), (102, 74), (90, 108), (64, 120), (38, 108), (26, 74), (44, 50), (52, 68)], fill=c)
    d.polygon([(64, 52), (78, 80), (72, 104), (64, 110), (54, 104), (50, 80)], fill=w)
def m_spiral(d, im, c, w, k):
    pts = [P(64, 64, 4 + t * .2, t * .09) for t in range(290)]; d.line(pts, fill=c, width=8); d.ellipse([58, 58, 70, 70], fill=w)
def m_meteor(d, im, c, w, k):
    for ex, ey in [(14, 14), (8, 44), (44, 8)]: d.line([(64, 64), (ex, ey)], fill=c, width=14)
    d.ellipse([52, 52, 108, 108], fill=c); d.ellipse([66, 66, 96, 96], fill=w)
def m_sun(d, im, c, w, k):
    for t in range(12):
        a = t * .5236; d.polygon([P(64, 64, 34, a - .14), P(64, 64, 34, a + .14), P(64, 64, 60, a)], fill=c)
    d.ellipse([36, 36, 92, 92], fill=w)
def m_seal(d, im, c, w, k):
    d.ellipse([14, 14, 114, 114], outline=c, width=6)
    for off in (0, math.pi / 3): d.polygon([P(64, 64, 42, -1.5708 + off + t * 2.0944) for t in range(3)], outline=w, width=4)
    d.ellipse([54, 54, 74, 74], fill=c)
def m_crown(d, im, c, w, k):
    d.polygon([(16, 94), (16, 38), (42, 64), (64, 24), (86, 64), (112, 38), (112, 94)], fill=c); d.rectangle([16, 94, 112, 108], fill=w)
    for x in (16, 64, 112): d.ellipse([x - 7, 28 if x == 64 else 32, x + 7, 42 if x == 64 else 46], fill=w)
def m_swords(d, im, c, w, k):
    for t in range(4):
        a = t * 1.5708 + .785; d.line([P(64, 64, 16, a), P(64, 64, 58, a)], fill=c, width=10); d.line([P(64, 64, 20, a), P(64, 64, 52, a)], fill=w, width=3)
        d.line([P(64, 64, 24, a + 1.5708), P(64, 64, 24, a - 1.5708)], fill=c, width=5)
def m_rings(d, im, c, w, k):
    for rr, col in ((52, c), (36, w), (20, c)): d.ellipse([64 - rr, 64 - rr, 64 + rr, 64 + rr], outline=col, width=7)
    d.ellipse([58, 58, 70, 70], fill=w)
def m_pillar(d, im, c, w, k):
    d.rectangle([48, 18, 80, 100], fill=c); d.rectangle([58, 18, 70, 100], fill=w); d.ellipse([26, 90, 102, 120], fill=c); d.ellipse([36, 6, 92, 34], fill=c)
def m_wave(d, im, c, w, k):
    for off, col in ((-28, c), (0, w), (28, c)):
        d.line([(10 + t * 6, 64 + off + 16 * math.sin(t * .5)) for t in range(20)], fill=col, width=8)
def m_vortex(d, im, c, w, k):
    d.arc([14, 14, 114, 114], 20, 260, fill=c, width=10); d.arc([32, 32, 96, 96], 200, 440, fill=w, width=7); d.arc([48, 48, 80, 80], 20, 260, fill=c, width=6); d.ellipse([58, 58, 70, 70], fill=w)
def m_star(d, im, c, w, k):
    star(d, 64, 64, 58, 22, 8, c); star(d, 64, 64, 34, 14, 8, w)
def m_fist(d, im, c, w, k):
    for t in range(12): d.line([P(64, 64, 24, t * .5236), P(64, 64, 58 if t % 2 else 46, t * .5236)], fill=c, width=8)
    d.ellipse([40, 40, 88, 88], fill=w); d.ellipse([48, 48, 80, 80], fill=c)
def m_hex(d, im, c, w, k):
    d.polygon([P(64, 64, 52, t * 1.0472) for t in range(6)], outline=c, width=9); d.polygon([P(64, 64, 30, t * 1.0472) for t in range(6)], outline=w, width=5); d.ellipse([56, 56, 72, 72], fill=c)
def m_gravity(d, im, c, w, k):
    for x in (36, 64, 92):
        d.line([(x, 14), (x, 70)], fill=c, width=7); d.polygon([(x - 12, 62), (x + 12, 62), (x, 86)], fill=w)
    d.line([(14, 104), (114, 104)], fill=c, width=8)
def m_hourglass(d, im, c, w, k):
    d.polygon([(32, 16), (96, 16), (64, 62)], fill=c); d.polygon([(32, 112), (96, 112), (64, 66)], fill=c)
    d.rectangle([26, 8, 102, 18], fill=w); d.rectangle([26, 110, 102, 120], fill=w); d.polygon([(52, 100), (76, 100), (64, 82)], fill=w)
def m_halo(d, im, c, w, k):
    ell(d, 64, 64, 46, 20, 0, c, 11); ell(d, 64, 64, 46, 20, 0, w, 4); star(d, 100, 30, 12, 3, 4, w)
def m_heart(d, im, c, w, k):
    d.ellipse([22, 26, 68, 72], fill=c); d.ellipse([60, 26, 106, 72], fill=c); d.polygon([(24, 58), (104, 58), (64, 110)], fill=c); d.ellipse([34, 36, 48, 50], fill=w)


def m_horns(d, im, c, w, k):
    for sgn in (1, -1):
        pts = [(64 + sgn * 14, 92), (64 + sgn * 30, 62), (64 + sgn * 44, 40), (64 + sgn * 52, 16)]
        d.line(pts, fill=c, width=14); d.line(pts[1:], fill=w, width=4)
    d.ellipse([38, 76, 90, 122], outline=c, width=7); d.ellipse([52, 92, 60, 102], fill=w); d.ellipse([68, 92, 76, 102], fill=w)
def m_drop(d, im, c, w, k):
    d.polygon([(64, 8), (94, 62), (102, 86), (88, 110), (64, 120), (40, 110), (26, 86), (34, 62)], fill=c); d.ellipse([42, 70, 56, 90], fill=w)
def m_claw(d, im, c, w, k):
    for off in (-26, 0, 26):
        d.polygon([(34 + off, 12), (52 + off, 12), (86 + off, 116), (72 + off, 116)], fill=c); d.line([(43 + off, 16), (79 + off, 110)], fill=w, width=3)
def m_spear(d, im, c, w, k):
    d.line([(16, 112), (92, 36)], fill=c, width=9); d.line([(16, 112), (92, 36)], fill=w, width=3)
    d.polygon([(116, 12), (84, 26), (100, 44), (104, 60)], fill=c); d.polygon([(112, 16), (92, 30), (100, 40)], fill=w)
def m_moon(d, im, c, w, k):
    d.ellipse([18, 18, 110, 110], fill=c); d.ellipse([34, 36, 58, 60], fill=k); d.ellipse([70, 64, 96, 90], fill=k); d.ellipse([60, 28, 76, 44], fill=k)
    d.ellipse([12, 12, 116, 116], outline=w, width=3)
def m_gate(d, im, c, w, k):
    d.arc([24, 14, 104, 94], 180, 360, fill=c, width=11); d.line([(24, 54), (24, 116)], fill=c, width=11); d.line([(104, 54), (104, 116)], fill=c, width=11)
    d.polygon([(40, 116), (40, 60), (64, 34), (88, 60), (88, 116)], fill=k); d.ellipse([48, 56, 80, 116], fill=w)
def m_lava(d, im, c, w, k):
    d.polygon([(10, 116), (46, 50), (82, 50), (118, 116)], fill=(70, 34, 24, 255), outline=c); d.line([(64, 56), (56, 84), (66, 116)], fill=c, width=8)
    d.polygon([(64, 6), (80, 34), (64, 50), (48, 34)], fill=c); d.polygon([(64, 18), (72, 34), (64, 42), (56, 34)], fill=w)
def m_wall(d, im, c, w, k):
    for t in range(5):
        x = 14 + t * 24; hh = 70 + 18 * (t % 2)
        d.polygon([(x + 10, 118 - hh), (x + 22, 118 - hh * .5), (x + 20, 118), (x, 118), (x - 2, 118 - hh * .5)], fill=c); d.polygon([(x + 10, 118 - hh * .6), (x + 16, 118 - hh * .25), (x + 12, 118), (x + 4, 118)], fill=w)
def m_hole(d, im, c, w, k):
    ell(d, 64, 64, 54, 18, .35, c, 9); ell(d, 64, 64, 38, 12, .35, w, 3)
    d.ellipse([38, 38, 90, 90], fill=k, outline=w, width=3)
    d.arc([22, 22, 106, 106], 200, 330, fill=c, width=6)


def m_bone(d, im, c, w, k):
    for sg in (1, -1):
        d.line([(24, 64 + sg * 30), (104, 64 - sg * 30)], fill=w, width=12)
        for ex, ey in ((24, 64 + sg * 30), (104, 64 - sg * 30)):
            d.ellipse([ex - 11, ey - 14, ex + 5, ey + 2], fill=w); d.ellipse([ex - 5, ey - 2, ex + 11, ey + 14], fill=w)
    d.line([(24, 94), (104, 34)], fill=c, width=3); d.line([(24, 34), (104, 94)], fill=c, width=3)
def m_leaf(d, im, c, w, k):
    pts = [(64 + 44 * math.cos(t / 20 * math.pi * 2) * .5, 64 + 56 * math.sin(t / 20 * math.pi * 2)) for t in range(20)]
    d.polygon([(30, 100), (50, 40), (100, 22), (84, 78), (40, 106)], fill=c); d.line([(30, 108), (92, 34)], fill=w, width=5)
def m_rock(d, im, c, w, k):
    d.polygon([(18, 84), (40, 36), (84, 24), (112, 64), (96, 108), (44, 112)], fill=c); d.line([(40, 36), (64, 72), (84, 24)], fill=k, width=4); d.line([(64, 72), (60, 112)], fill=k, width=4)
    d.polygon([(40, 36), (84, 24), (70, 50)], fill=w)
def m_bolt(d, im, c, w, k):
    d.polygon([(76, 8), (30, 70), (58, 70), (44, 120), (100, 52), (70, 52)], fill=c); d.line([(76, 14), (38, 68), (62, 68)], fill=w, width=4)
def m_snow(d, im, c, w, k):
    for t in range(6):
        a = t * math.pi / 3; d.line([P(64, 64, 4, a), P(64, 64, 56, a)], fill=c, width=7)
        for sg in (-1, 1): d.line([P(64, 64, 34, a), P(P(64, 64, 34, a)[0], P(64, 64, 34, a)[1], 16, a + sg * .9)], fill=w, width=4)
def m_gem(d, im, c, w, k):
    d.polygon([(64, 10), (108, 46), (64, 118), (20, 46)], fill=c); d.polygon([(64, 10), (86, 46), (64, 46)], fill=w)
    d.line([(20, 46), (108, 46)], fill=k, width=3); d.line([(64, 46), (64, 118)], fill=k, width=3); d.line([(40, 46), (64, 118)], fill=k, width=2); d.line([(88, 46), (64, 118)], fill=k, width=2)
def m_gust(d, im, c, w, k):
    for off, ln in ((-26, 84), (0, 100), (26, 72)):
        d.arc([20, 64 + off - 28, 20 + ln, 64 + off + 28], 200, 20, fill=c, width=8)
    d.ellipse([88, 24, 104, 40], outline=w, width=4)
def m_grave(d, im, c, w, k):
    d.rectangle([32, 40, 96, 116], fill=c); d.ellipse([32, 14, 96, 66], fill=c); d.line([(64, 46), (64, 90)], fill=k, width=8); d.line([(46, 62), (82, 62)], fill=k, width=8)
def m_flightic(d, im, c, w, k):
    for t in range(5):
        a = math.radians(-120 + t * 22); b = (46, 104); tip = (b[0] + 62 * math.cos(a), b[1] + 62 * math.sin(a))
        d.line([b, tip], fill=c, width=9)
    d.polygon([(86, 70), (116, 70), (101, 46)], fill=w); d.line([(101, 70), (101, 104)], fill=w, width=7)

MOT = {n[2:]: f for n, f in list(globals().items()) if n.startswith('m_')}
LAYOUT = [
 ['orb', 'wing', 'arrows', 'heal', 'spiral', 'fist', 'sun', 'heart', 'halo'],
 ['shield', 'heal', 'chain', 'wing', 'dome', 'hourglass', 'star', 'hex', 'halo'],
 ['eye', 'hex', 'portal', 'clock', 'shards', 'mirror', 'rings', 'vortex', 'halo'],
 ['seal', 'soul', 'slash', 'chain', 'blade', 'scale', 'skull', 'wave', 'halo'],
 ['crack', 'wing', 'spiral', 'flame', 'meteor', 'soul', 'vortex', 'flame', 'halo'],
 ['flame', 'wing', 'sun', 'seal', 'star', 'beam', 'pillar', 'fist', 'halo'],
 ['beam', 'swords', 'scale', 'crown', 'pillar', 'slash', 'rings', 'sun', 'halo'],
 ['rings', 'seal', 'portal', 'eye', 'gravity', 'hourglass', 'vortex', 'crown', 'halo'],
]
LAYOUT += [
 ['meteor', 'claw', 'beam', 'chain', 'seal', 'shield', 'sun', 'flame', 'horns'],
 ['orb', 'soul', 'portal', 'chain', 'mirror', 'vortex', 'rings', 'eye', 'horns'],
 ['spear', 'arrows', 'meteor', 'wing', 'wall', 'heart', 'lava', 'flame', 'horns'],
 ['soul', 'orb', 'chain', 'spiral', 'star', 'heal', 'skull', 'heart', 'horns'],
 ['orb', 'crack', 'gravity', 'portal', 'rings', 'hex', 'hole', 'shield', 'horns'],
 ['blade', 'spear', 'arrows', 'drop', 'wave', 'shield', 'moon', 'heart', 'horns'],
 ['beam', 'star', 'seal', 'hex', 'slash', 'crack', 'sun', 'hourglass', 'horns'],
 ['beam', 'gate', 'slash', 'crown', 'sun', 'fist', 'star', 'shield', 'horns']]
LAYOUT += [
 ['claw', 'drop', 'bone', 'claw', 'star', 'grave', 'skull', 'shield', 'grave'],
 ['bone', 'blade', 'chain', 'shield', 'arrows', 'portal', 'arrows', 'bone', 'bone'],
 ['orb', 'soul', 'wing', 'snow', 'fist', 'dome', 'rings', 'wing', 'wing'],
 ['claw', 'wing', 'claw', 'wave', 'drop', 'fist', 'moon', 'eye', 'heart'],
 ['orb', 'eye', 'star', 'snow', 'skull', 'heal', 'rings', 'shield', 'skull'],
 ['blade', 'fist', 'slash', 'shield', 'chain', 'scale', 'skull', 'shield', 'shield'],
 ['beam', 'star', 'seal', 'hourglass', 'crack', 'heal', 'sun', 'hex', 'hex'],
 ['orb', 'skull', 'fist', 'chain', 'shield', 'crown', 'crown', 'heart', 'crown'],
 ['orb', 'gust', 'portal', 'blade', 'vortex', 'shield', 'vortex', 'wing', 'wing'],
 ['orb', 'leaf', 'star', 'chain', 'sun', 'heal', 'leaf', 'leaf', 'leaf'],
 ['drop', 'wave', 'wave', 'chain', 'shield', 'heal', 'wave', 'drop', 'drop'],
 ['rock', 'spear', 'wall', 'crack', 'fist', 'shield', 'rock', 'rock', 'rock'],
 ['flame', 'meteor', 'rings', 'chain', 'arrows', 'shield', 'sun', 'flame', 'flame'],
 ['bolt', 'meteor', 'chain', 'rings', 'bolt', 'shield', 'bolt', 'bolt', 'bolt'],
 ['spear', 'snow', 'shards', 'hex', 'wall', 'heal', 'snow', 'snow', 'snow'],
 ['gem', 'shards', 'star', 'hex', 'wall', 'wave', 'gem', 'gem', 'gem']]
for row in LAYOUT: row.append('flightic')
cols = [(242, 242, 242), (101, 207, 255), (167, 139, 250), (181, 107, 255), (227, 75, 85), (255, 157, 53), (255, 215, 94), (245, 240, 255),
        (224, 48, 42), (138, 107, 224), (255, 106, 31), (63, 224, 176), (162, 75, 255), (196, 18, 46), (217, 164, 65), (255, 59, 59),
        (123, 160, 91), (216, 212, 192), (158, 216, 232), (138, 154, 58), (106, 90, 205), (112, 128, 160), (176, 160, 112), (102, 255, 176),
        (191, 233, 255), (63, 217, 122), (58, 141, 255), (168, 129, 79), (255, 122, 42), (255, 224, 74), (168, 230, 255), (176, 112, 255)]
gu, gv, gr, ga = grid(128)
for race, c3 in enumerate(cols):
    sheet = Image.new('RGBA', (480, 48))
    for slot, name in enumerate(LAYOUT[race]):
        c = c3 + (255,); wt = (255, 255, 255, 255); dk = (14, 12, 26, 255)
        bg = np.zeros((128, 128, 4), np.uint8); bg[..., :3] = [(12, 11, 22), (16, 6, 8), (8, 14, 10), (10, 14, 22)][race // 8]; bg[..., 3] = 255
        tint = np.clip(1 - gr, 0, 1) ** 1.4
        for ch in range(3): bg[..., ch] = np.clip(bg[..., ch] + tint * c3[ch] * 0.35, 0, 255)
        im = Image.fromarray(bg, 'RGBA')
        layer = Image.new('RGBA', (128, 128), (0, 0, 0, 0)); d = ImageDraw.Draw(layer)
        MOT[name](d, layer, c, wt, dk)
        glow = layer.filter(ImageFilter.GaussianBlur(5))
        im = Image.alpha_composite(im, glow); im = Image.alpha_composite(im, layer)
        fd = ImageDraw.Draw(im)
        grp = race // 8
        if grp == 1:
            pts = [(14, 1), (113, 1), (126, 14), (126, 113), (113, 126), (14, 126), (1, 113), (1, 14)]
            fd.line(pts + [pts[0]], fill=c, width=6); fd.line([(14, 9), (113, 9), (119, 15)], fill=c3 + (120,), width=2)
            for q in pts[::2]: fd.ellipse([q[0] - 5, q[1] - 5, q[0] + 5, q[1] + 5], fill=c)
            if slot == 6: fd.line(pts + [pts[0]], fill=wt, width=2)
            mask = Image.new('L', (128, 128), 0); ImageDraw.Draw(mask).polygon(pts, fill=255)
            clear = Image.new('RGBA', (128, 128), (0, 0, 0, 0)); clear.paste(im, mask=mask); im = clear
        elif grp == 2:
            pts = [(0, 6), (20, 0), (44, 5), (70, 0), (100, 4), (127, 0), (122, 30), (127, 64), (121, 96), (127, 127), (96, 122), (60, 127), (28, 121), (0, 127), (5, 90), (0, 60), (6, 30)]
            fd.line(pts + [pts[0]], fill=c, width=5); fd.line([(30, 14), (44, 30), (36, 44)], fill=c3 + (130,), width=2); fd.line([(98, 112), (86, 98), (96, 86)], fill=c3 + (130,), width=2)
            if slot == 6: fd.line(pts + [pts[0]], fill=wt, width=2)
            mask = Image.new('L', (128, 128), 0); ImageDraw.Draw(mask).polygon(pts, fill=255)
            clear = Image.new('RGBA', (128, 128), (0, 0, 0, 0)); clear.paste(im, mask=mask); im = clear
        elif grp == 3:
            pts = [(34, 1), (94, 1), (126, 34), (126, 94), (94, 126), (34, 126), (1, 94), (1, 34)]
            fd.line(pts + [pts[0]], fill=c, width=4); fd.polygon([(64, 0), (72, 8), (64, 16), (56, 8)], fill=c); fd.polygon([(64, 127), (72, 119), (64, 111), (56, 119)], fill=c)
            if slot == 6: fd.line(pts + [pts[0]], fill=wt, width=2)
            mask = Image.new('L', (128, 128), 0); ImageDraw.Draw(mask).polygon(pts, fill=255)
            clear = Image.new('RGBA', (128, 128), (0, 0, 0, 0)); clear.paste(im, mask=mask); im = clear
        else:
            fd.rectangle([0, 0, 127, 127], outline=c, width=5); fd.rectangle([7, 7, 120, 120], outline=c3 + (110,), width=2)
            for cx, cy in ((0, 0), (127, 0), (0, 127), (127, 127)): fd.rectangle([cx - 8, cy - 8, cx + 8, cy + 8], fill=c)
            if slot == 6: fd.rectangle([4, 4, 123, 123], outline=wt, width=2)
        sheet.paste(im.resize((48, 48), Image.LANCZOS), (slot * 48, 0))
    save(sheet, f'{A}/textures/gui/icons_{race}.png')

# --- предметы ---
def item(name, c, potion=False):
    im = Image.new('RGBA', (16, 16))
    d = ImageDraw.Draw(im)
    d.rectangle([6, 2, 9, 4], fill=(140, 100, 60, 255))
    d.rectangle([7, 5, 8, 6], fill=(220, 235, 255, 200))
    d.ellipse([3, 6, 12, 15], fill=c + (235,), outline=(230, 240, 255, 255))
    d.point([(5, 9), (5, 10), (6, 8)], fill=(255, 255, 255, 255))
    if potion:
        d.point([(9, 11), (8, 12), (10, 9)], fill=(255, 255, 255, 255))
    save(im, f'{A}/textures/item/{name}.png')
    w(f'{A}/models/item/{name}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"angelic:item/{name}"}})


def shard_item():
    S = 128
    im = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    glow = Image.new('RGBA', (S, S), (0, 0, 0, 0)); gd = ImageDraw.Draw(glow)
    cx, cy, ro, ri = 64, 92, 54, 32
    def arc_pts(r_, a0, a1, n=30): return [(cx + r_ * math.cos(math.radians(a0 + (a1 - a0) * i / n)), cy + r_ * math.sin(math.radians(a0 + (a1 - a0) * i / n))) for i in range(n + 1)]
    outer = arc_pts(ro, 208, 332); inner = arc_pts(ri, 332, 208)
    outer[0] = (outer[0][0] + 6, outer[0][1] + 10); outer[-1] = (outer[-1][0] - 4, outer[-1][1] + 6)
    inner[0] = (inner[0][0] - 2, inner[0][1] + 8); inner[-1] = (inner[-1][0] + 6, inner[-1][1] + 12)
    poly = outer + inner
    gd.polygon(poly, fill=(255, 210, 80, 255)); glow = glow.filter(ImageFilter.GaussianBlur(7)); im = Image.alpha_composite(im, glow)
    d = ImageDraw.Draw(im)
    d.polygon(poly, fill=(240, 180, 40, 255))
    for k in range(6):
        t0 = 215 + k * 20
        d.polygon(arc_pts(ro - 2, t0, t0 + 10, 4) + arc_pts(ri + 3, t0 + 10, t0, 4), fill=(255, 220 - k * 6, 90 - k * 8, 255))
    d.line(arc_pts(ro - 5, 214, 326), fill=(255, 247, 190, 255), width=5)
    d.line(arc_pts(ri + 4, 222, 318), fill=(176, 112, 20, 255), width=4)
    d.line(poly + [poly[0]], fill=(120, 70, 10, 255), width=3)
    d.line([outer[3], inner[-4]], fill=(255, 250, 210, 255), width=2); d.line([outer[18], inner[-19]], fill=(150, 90, 14, 255), width=2)
    star(d, 104, 26, 18, 4, 4, (255, 255, 235, 255)); star(d, 24, 44, 11, 3, 4, (255, 248, 200, 255)); star(d, 92, 62, 6, 2, 4, (255, 255, 255, 255))
    return im.resize((32, 32), Image.LANCZOS)

def liquid(name, rows, light, mid, dark, extra=()):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); px = im.load()
    for y, (x0, x1) in rows.items():
        t = (y - min(rows)) / max(1, max(rows) - min(rows))
        base = tuple(int(light[i] * (1 - t) + dark[i] * t) for i in range(3))
        for x in range(x0, x1 + 1):
            c = base
            if (x + y * 2) % 5 == 0: c = tuple(min(255, v + 25) for v in base)
            px[x, y] = c + (235,)
        px[x0, y] = tuple(int(v * .8) for v in base) + (235,)
    for (x, y, col) in extra: px[x, y] = col
    save(im, f'{A}/textures/item/{name}.png')
    w(f'{A}/models/item/{name.replace("liquid_", "")}.json', {"parent": "minecraft:item/generated", "textures": {"layer0": f"angelic:item/{name}", "layer1": "minecraft:item/potion"}})

ROWS = {7: (6, 9), 8: (5, 10), 9: (4, 11), 10: (4, 11), 11: (4, 11), 12: (4, 11), 13: (4, 11), 14: (5, 10)}
liquid('liquid_heavenly_luck', ROWS, (190, 245, 255), (90, 190, 255), (40, 90, 220), [(6, 9, (255, 255, 255, 255)), (9, 11, (255, 255, 255, 255)), (7, 12, (210, 250, 255, 255)), (10, 8, (255, 230, 150, 255))])
liquid('liquid_race_purifier', ROWS, (200, 190, 215), (110, 100, 140), (45, 38, 65), [(6, 9, (240, 235, 250, 255)), (9, 12, (30, 20, 45, 255)), (7, 11, (60, 50, 90, 255)), (10, 9, (170, 140, 210, 255))])
save(shard_item(), A + '/textures/item/golden_essence.png')
w(A + '/models/item/golden_essence.json', {"parent": "minecraft:item/generated", "textures": {"layer0": "angelic:item/golden_essence"}})

I = lambda i: {"item": "minecraft:" + i}
w(R + '/data/angelic/recipes/golden_essence.json', {
    "type": "minecraft:crafting_shaped", "pattern": ["BSB", "GXG", "XNX"],
    "key": {"B": I("blaze_powder"), "S": I("skeleton_skull"), "G": I("gold_ingot"), "X": I("gold_block"), "N": I("netherite_ingot")},
    "result": {"item": "angelic:golden_essence"}})
w(R + '/data/angelic/recipes/race_purifier.json', {
    "type": "minecraft:crafting_shaped", "pattern": ["P P", " W ", "PZP"],
    "key": {"P": I("gunpowder"), "W": I("wither_skeleton_skull"),
            "Z": {"type": "forge:partial_nbt", "item": "minecraft:potion", "nbt": "{Potion:\"minecraft:weakness\"}"}},
    "result": {"item": "angelic:race_purifier"}})



def heart_frame(f):
    S = 128; sc = 1 + 0.08 * math.sin(2 * math.pi * f / 8) + (0.05 if f in (1, 2) else 0)
    def T_(x, y): return (64 + (x - 64) * sc, 68 + (y - 68) * sc)
    im = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    glow = Image.new('RGBA', (S, S), (0, 0, 0, 0)); gd = ImageDraw.Draw(glow)
    ga = 120 + int(90 * (sc - 0.92) / 0.2)
    gd.ellipse([8, 10, 120, 122], fill=(230, 20, 40, ga)); glow = glow.filter(ImageFilter.GaussianBlur(14)); im = Image.alpha_composite(im, glow)
    d = ImageDraw.Draw(im)
    def poly(pts, fill, outline=None): d.polygon([T_(*p) for p in pts], fill=fill, outline=outline)
    def circ(cx, cy, r, fill): x, y = T_(cx, cy); rr = r * sc; d.ellipse([x - rr, y - rr, x + rr, y + rr], fill=fill)
    circ(45, 50, 30, (125, 8, 24, 255)); circ(83, 50, 30, (125, 8, 24, 255))
    poly([(16, 60), (112, 60), (64, 118)], (125, 8, 24, 255))
    circ(45, 50, 24, (168, 20, 36, 255)); circ(83, 50, 24, (168, 20, 36, 255)); poly([(24, 60), (104, 60), (64, 108)], (168, 20, 36, 255))
    for pts in ([(44, 28), (52, 52), (46, 72), (58, 96)], [(86, 30), (78, 54), (88, 76), (70, 98)], [(64, 20), (64, 46), (60, 70)]):
        d.line([T_(*q) for q in pts], fill=(70, 0, 10, 255), width=5)
        d.line([T_(*q) for q in pts], fill=(255, 70, 60, 255), width=2)
    circ(36, 40, 8, (255, 120, 110, 255)); circ(74, 36, 5, (255, 150, 140, 255))
    poly([(58, 6), (64, 18), (70, 6)], (60, 0, 8, 255))
    poly([(60, 102), (64, 118), (68, 102)], (255, 40, 40, 255))
    d.line([T_(26, 70), T_(40, 96)], fill=(255, 50, 50, 160), width=3)
    d.ellipse([T_(60, 112)[0] - 4, 118 + int(8 * ((f % 8) / 8)) , T_(60, 112)[0] + 4, 126 + int(8 * ((f % 8) / 8))], fill=(255, 40, 40, 220 - 20 * (f % 8)))
    return im.resize((32, 32), Image.LANCZOS)

strip = Image.new('RGBA', (32, 32 * 8))
for f in range(8): strip.paste(heart_frame(f), (0, f * 32))
save(strip, A + '/textures/item/demon_heart.png')
w(A + '/textures/item/demon_heart.png.mcmeta', {"animation": {"frametime": 3, "interpolate": True}})
w(A + '/models/item/demon_heart.json', {"parent": "minecraft:item/generated", "textures": {"layer0": "angelic:item/demon_heart"}})
w(R + '/data/angelic/recipes/demon_heart.json', {"type": "minecraft:crafting_shaped", "pattern": ["FHF", "GCG", "XNX"],
 "key": {"F": I("fire_charge"), "H": I("wither_skeleton_skull"), "G": I("ghast_tear"), "C": I("redstone_block"), "X": I("magma_block"), "N": I("netherite_ingot")},
 "result": {"item": "angelic:demon_heart"}})


def seal_item():
    S = 128
    im = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    gl = Image.new('RGBA', (S, S), (0, 0, 0, 0)); ImageDraw.Draw(gl).ellipse([6, 6, 122, 122], fill=(90, 255, 140, 150)); im = Image.alpha_composite(im, gl.filter(ImageFilter.GaussianBlur(10)))
    d = ImageDraw.Draw(im)
    d.ellipse([14, 14, 114, 114], fill=(52, 66, 52, 255), outline=(150, 190, 140, 255), width=5)
    d.ellipse([26, 26, 102, 102], outline=(30, 40, 30, 255), width=4)
    for t in range(12): d.line([P(64, 64, 40, t * .5236), P(64, 64, 48, t * .5236)], fill=(120, 255, 160, 255), width=3)
    d.ellipse([40, 30, 88, 78], fill=(226, 232, 214, 255)); d.rectangle([50, 70, 78, 92], fill=(226, 232, 214, 255))
    d.ellipse([48, 46, 62, 62], fill=(20, 40, 24, 255)); d.ellipse([66, 46, 80, 62], fill=(20, 40, 24, 255)); d.polygon([(64, 62), (59, 72), (69, 72)], fill=(20, 40, 24, 255))
    d.ellipse([52, 50, 58, 56], fill=(120, 255, 160, 255)); d.ellipse([70, 50, 76, 56], fill=(120, 255, 160, 255))
    for x in (56, 64, 72): d.line([(x, 80), (x, 90)], fill=(20, 40, 24, 255), width=2)
    d.line([(20, 46), (34, 60), (28, 72)], fill=(20, 28, 20, 255), width=3)
    return im.resize((32, 32), Image.LANCZOS)
save(seal_item(), A + '/textures/item/undead_seal.png')
w(A + '/models/item/undead_seal.json', {"parent": "minecraft:item/generated", "textures": {"layer0": "angelic:item/undead_seal"}})

def spirit_frame(f):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); px = im.load()
    for y, (x0, x1) in ROWS.items():
        for x in range(x0, x1 + 1): px[x, y] = (150, 215, 245, 70)
    a = 2 * math.pi * f / 8; cx, cy = 8 + 2.4 * math.cos(a), 10.6 + 1.7 * math.sin(a * 1.0)
    for y in range(16):
        for x in range(16):
            dd = math.hypot(x + .5 - cx, y + .5 - cy)
            if dd < 3.0 and (y in ROWS and ROWS[y][0] <= x <= ROWS[y][1]):
                al = int(255 * max(0, 1 - dd / 3.0) ** .8); base = (225, 250, 255) if dd < 1.2 else (120, 225, 255)
                px[x, y] = base + (max(al, 70),)
    px[int(cx), int(cy) - 1] = (255, 255, 255, 255)
    return im
strip = Image.new('RGBA', (16, 16 * 8))
for f in range(8): strip.paste(spirit_frame(f), (0, f * 16))
save(strip, A + '/textures/item/spirit_bottle.png')
w(A + '/textures/item/spirit_bottle.png.mcmeta', {"animation": {"frametime": 3, "interpolate": True}})
w(A + '/models/item/spirit_bottle.json', {"parent": "minecraft:item/generated", "textures": {"layer0": "angelic:item/spirit_bottle", "layer1": "minecraft:item/potion"}})
w(R + '/data/angelic/recipes/undead_seal.json', {"type": "minecraft:crafting_shaped", "pattern": ["BRB", "SWS", "BEB"],
 "key": {"B": I("bone_block"), "R": I("rotten_flesh"), "S": I("soul_sand"), "W": I("wither_skeleton_skull"), "E": I("ender_pearl")}, "result": {"item": "angelic:undead_seal"}})
w(R + '/data/angelic/recipes/spirit_bottle.json', {"type": "minecraft:crafting_shaped", "pattern": ["AEA", "LBL", "ADA"],
 "key": {"A": I("amethyst_shard"), "E": I("ender_pearl"), "L": I("lapis_lazuli"), "B": I("glass_bottle"), "D": I("diamond")}, "result": {"item": "angelic:spirit_bottle"}})

# =================== звуки (синтез numpy) ===================
SR = 44100
rng = np.random.default_rng(7)
def T(d): return np.arange(int(SR * d)) / SR
def fl(x, lo=None, hi=None):
    n = len(x); X = np.fft.rfft(x); f = np.fft.rfftfreq(n, 1 / SR); m = np.ones_like(f)
    if lo: m = m / (1 + (lo / np.maximum(f, 1.0)) ** 6)
    if hi: m = m / (1 + (f / hi) ** 6)
    return np.fft.irfft(X * m, n)
def ad(t, a, dec): return np.minimum(1, t / max(a, 1e-4)) * np.exp(-t * dec)
def phase(f): return 2 * np.pi * np.cumsum(f) / SR
def saw(p): return 2 * ((p / (2 * np.pi)) % 1) - 1
def norm(x): return x / (np.max(np.abs(x)) + 1e-9)
def mixs(*arrs):
    n = max(len(a) for a in arrs); out = np.zeros(n)
    for a in arrs: out[:len(a)] += a
    return out
def rev(x, secs=1.5, mix=.3):
    n = int(SR * secs); t = np.arange(n) / SR
    ir = fl(rng.standard_normal(n) * np.exp(-t * 6 / secs), hi=7000)
    L = len(x) + n; y = np.fft.irfft(np.fft.rfft(x, L) * np.fft.rfft(ir, L), L)
    y *= np.max(np.abs(x)) / (np.max(np.abs(y)) + 1e-9)
    out = np.zeros(L); out[:len(x)] += x * (1 - mix); out += y * mix
    return out
BASE = [880, 440, 1046, 196, 147, 392, 523, 110, 110, 165, 98, 392, 73, 82, 65, 55, 80, 330, 720, 90, 260, 110, 98, 70, 700, 390, 520, 75, 130, 2000, 1400, 880]
def avoice(r, d, f0):
    t = T(d); one = np.ones_like(t)
    if r == 0:
        o = sum(a * np.sin(2 * np.pi * f0 * k * t) * np.exp(-t * dc) for k, a, dc in [(1, 1, 3), (2.76, .5, 5), (5.4, .3, 8), (8.9, .15, 12)])
    elif r == 1:
        o = sum(saw(phase(f0 * .5 * 2 ** (c / 1200) * one)) for c in (-8, 0, 8))
        o = fl(o, hi=1400) * np.minimum(1, t / .15) * np.exp(-t * 1.2) + .5 * np.sin(2 * np.pi * f0 * 2 * t) * np.exp(-t * 4)
    elif r == 2:
        o = np.sin(2 * np.pi * f0 * t + 3 * np.sin(2 * np.pi * f0 * 3.5 * t) * np.exp(-t * 3)) * np.exp(-t * 2.5)
    elif r == 3:
        o = fl(saw(phase(f0 * .5 * (1 + .01 * np.sin(2 * np.pi * 5 * t)))), hi=600) * (1 + .5 * np.sin(2 * np.pi * 30 * t))
        o = o + .5 * fl(rng.standard_normal(len(t)), lo=3000) * ad(t, .2, 2)
    elif r == 4:
        o = fl(np.tanh(4 * saw(phase(f0 * .5 * one))), hi=1800) + .6 * np.sin(2 * np.pi * f0 * .25 * t)
        o = o * ad(t, .01, 1.5)
    elif r == 5:
        o = sum(saw(phase(f0 * .5 * k * one)) for k in (1, 1.25, 1.5))
        o = fl(o, hi=2500) * ad(t, .08, 1.5) + .5 * fl(rng.standard_normal(len(t)), lo=1000, hi=5000) * (1 + np.sin(2 * np.pi * 20 * t)) * ad(t, .05, 2)
    elif r == 6:
        o = 0
        for k in (1, 1.25, 1.5, 2):
            s = saw(phase(f0 * k * (1 + .004 * np.sin(2 * np.pi * 5 * t))))
            o = o + fl(s, lo=500, hi=1100) + .6 * fl(s, lo=1800, hi=2600)
        o = o * ad(t, .25, .8) + .4 * sum(np.sin(2 * np.pi * f0 * 2 * k * t) * np.exp(-t * dc) for k, dc in [(1, 3), (2.76, 5)])
    else:
        o = sum(np.sin(2 * np.pi * f * t) for f in (45, 67.5, 90, 135)) * ad(t, .3, .9) + .3 * np.sin(2 * np.pi * f0 * 2.93 * t) * np.exp(-t * 3)
    return norm(o)

def dvoice(r, d, f0):
    t = T(d); one = np.ones_like(t); k = r - 8
    if k == 0:
        o = fl(np.tanh(3 * saw(phase(f0 * (1 + .02 * np.sin(2 * np.pi * 7 * t)) * one))), hi=900) * ad(t, .02, 2) + .5 * fl(rng.standard_normal(len(t)), hi=500) * ad(t, .05, 3)
    elif k == 1:
        o = fl(rng.standard_normal(len(t)), lo=2500, hi=7000) * np.sin(np.pi * np.minimum(1, t / d)) ** 2 * .6 + .5 * np.sin(phase(f0 * one * (1 + .01 * np.sin(2 * np.pi * 3 * t)))) * ad(t, .2, 1.5)
    elif k == 2:
        pops = fl((rng.random(len(t)) > .9985) * rng.standard_normal(len(t)) * 4, lo=1500)
        o = fl(rng.standard_normal(len(t)), lo=200, hi=3000) * (1 + .6 * np.sin(2 * np.pi * 9 * t)) * ad(t, .05, 1.2) + pops
    elif k == 3:
        o = sum(np.sin(phase(f0 * kk * (1 + .02 * np.sin(2 * np.pi * 4 * t + kk)))) for kk in (1, 1.5, 2.01)) * ad(t, .3, 1.0)
    elif k == 4:
        o = np.sin(phase(f0 * .5 * (0.6 + 0.4 * np.exp(-t * 2)) * one)) * ad(t, .1, .8) + .4 * np.sin(2 * np.pi * f0 * 1.47 * t) * np.exp(-t * 3)
    elif k == 5:
        ph = t % .45
        o = np.sin(2 * np.pi * 55 * t) * np.exp(-ph * 12) + fl(rng.standard_normal(len(t)), hi=800) * .3 * np.exp(-ph * 20)
    elif k == 6:
        o = sum(a * np.sin(2 * np.pi * f0 * kk * t) * np.exp(-t * dc) for kk, a, dc in [(1, 1, 1.2), (1.59, .6, 1.6), (2.14, .5, 2), (2.3, .4, 2.5), (3.0, .3, 3)])
    else:
        o = fl(np.tanh(2.5 * sum(saw(phase(f0 * kk * one)) for kk in (1, 1.5, 2))), hi=2000) * ad(t, .2, .8) + np.sin(2 * np.pi * f0 * .5 * t) * ad(t, .1, .6)
    return norm(o)


def svoice(r, d, f0):
    t = T(d); one = np.ones_like(t); k = r - 16
    nz = rng.standard_normal(len(t))
    if k == 0: o = fl(saw(phase(f0 * (1 + .03 * np.sin(2 * np.pi * 5 * t)) * one)), hi=500) * ad(t, .1, 1.5) + .4 * fl(nz, hi=400) * ad(t, .2, 2)
    elif k == 1: o = fl((rng.random(len(t)) > .997) * nz * 6, lo=800, hi=5000) * np.exp(-(t % .12) * 40) + .3 * np.sin(2 * np.pi * f0 * t) * ad(t, .01, 6)
    elif k == 2: o = np.sin(phase(f0 * (1 + .15 * np.sin(2 * np.pi * 2 * t)) * one)) * np.sin(np.pi * np.minimum(1, t / d)) ** 2 * .8
    elif k == 3: o = fl(np.tanh(2 * saw(phase(f0 * (1 + .05 * np.sin(2 * np.pi * 9 * t)) * one))), hi=900) * ad(t, .03, 2) + .3 * fl(nz, lo=800, hi=3000) * ad(t, .05, 4)
    elif k == 4: o = sum(np.sin(2 * np.pi * f0 * kk * t) for kk in (1, 1.5, 2.01, 3)) * ad(t, .2, 1.2) * .4 + .3 * fl(nz, lo=3000) * ad(t, .3, 2)
    elif k == 5: o = sum(a * np.sin(2 * np.pi * f0 * kk * t) * np.exp(-t * dc) for kk, a, dc in [(1, 1, 3), (2.4, .6, 5), (3.7, .4, 7)]) + fl(nz, lo=1500) * np.exp(-t * 30) * .5
    elif k == 6: o = sum(a * np.sin(2 * np.pi * f0 * kk * t) * np.exp(-t * dc) for kk, a, dc in [(1, 1, 1.0), (1.59, .6, 1.5), (2.14, .5, 2), (2.65, .3, 2.5)])
    elif k == 7: o = fl(np.tanh(2 * sum(saw(phase(f0 * kk * one)) for kk in (1, 1.5, 2))), hi=1800) * ad(t, .2, .8) + np.sin(2 * np.pi * f0 * .5 * t) * ad(t, .1, .6)
    elif k == 8: o = fl(nz, lo=300, hi=4000) * np.sin(np.pi * np.minimum(1, t / d)) ** 1.5 * .8
    elif k == 9: o = fl(nz, lo=2000, hi=7000) * (1 + .6 * np.sin(2 * np.pi * 14 * t)) * ad(t, .05, 2) * .5 + .5 * np.sin(2 * np.pi * f0 * t) * np.exp(-(t % .25) * 18)
    elif k == 10: o = np.sin(2 * np.pi * (f0 + 600 * np.exp(-(t % .15) * 30)) * t) * np.exp(-(t % .15) * 20) * .7 + fl(nz, lo=500, hi=3000) * ad(t, .05, 3) * .4
    elif k == 11: o = fl(nz, hi=300) * ad(t, .02, 3) + np.sin(2 * np.pi * f0 * t) * np.exp(-t * 4) + fl((rng.random(len(t)) > .998) * nz * 5, lo=500) * .6
    elif k == 12: o = fl(nz, lo=200, hi=3500) * (1 + .7 * np.sin(2 * np.pi * 11 * t)) * ad(t, .03, 1.5) + fl((rng.random(len(t)) > .9985) * nz * 4, lo=1500)
    elif k == 13: o = fl(nz, lo=3000) * np.exp(-(t % .09) * 60) * ad(t, .01, 3) + np.sin(phase(f0 * (3 - 2.5 * np.minimum(1, t / .2)) * one)) * ad(t, .005, 8) * .6
    elif k == 14: o = sum(a * np.sin(2 * np.pi * f0 * kk * t) * np.exp(-t * dc) for kk, a, dc in [(1, 1, 3), (1.5, .6, 4), (2.24, .5, 5), (3.1, .4, 7)]) + fl(nz, lo=4000) * np.exp(-t * 20) * .3
    else: o = sum(a * np.sin(2 * np.pi * f0 * kk * t) * np.exp(-t * dc) for kk, a, dc in [(1, 1, 2), (2.756, .7, 3), (5.404, .5, 4), (8.93, .3, 6)])
    return norm(o)

def voice(r, d, f0):
    if r >= 16: return svoice(r, d, f0)
    if r >= 8: return dvoice(r, d, f0)
    return avoice(r, d, f0)

def cast(r):
    d = 1.0; t = T(d)
    nz = fl(rng.standard_normal(len(t)), lo=400, hi=6000) * ad(t, .04, 4.5)
    sw = np.sin(phase(300 * (2200 / 300) ** (t / d))) * ad(t, .03, 5) * .35
    return rev(mixs(nz * .6, sw, voice(r, d, BASE[r]) * ad(t, .02, 3) * .8), 1.2, .25)
def hit(r):
    d = .7; t = T(d)
    thump = np.sin(phase(170 * (45 / 170) ** (np.minimum(t, .3) / .3))) * np.exp(-t * 9)
    crack = fl(rng.standard_normal(len(t)), lo=900) * np.exp(-t * 28) * .7
    return rev(mixs(thump, crack, voice(r, d, BASE[r] * 1.5) * np.exp(-t * 8) * .5), .8, .2)
def charge(r):
    d = 1.2; t = T(d)
    s = np.sin(phase(BASE[r] * .5 * 4 ** (t / d))) * (t / d) ** 1.5 * .5
    nz = fl(rng.standard_normal(len(t)), lo=500, hi=4000) * (t / d) ** 2 * .4
    return rev(mixs(s, nz, voice(r, d, BASE[r]) * (t / d) * .7), 1.0, .25)
def ult(r):
    pre = T(.45); riser = fl(rng.standard_normal(len(pre)), lo=800) * (pre / .45) ** 3 * .6 + np.sin(phase(200 * 8 ** (pre / .45))) * (pre / .45) ** 2 * .4
    d = 2.4; t = T(d)
    sub = np.sin(phase(60 * (28 / 60) ** (np.minimum(t, 1.2) / 1.2))) * np.exp(-t * 1.6)
    boom = fl(rng.standard_normal(len(t)), hi=3500) * np.exp(-t * 3.5) * .8
    main = mixs(sub * 1.1, boom, voice(r, d, BASE[r]) * ad(t, .3, .9) * .9)
    return rev(np.concatenate([riser, main]), 2.2, .4)
def ui_buy():
    d = 1.2; t = T(d); out = np.zeros(len(t))
    for i, f in enumerate((880, 1108, 1318, 1760)):
        s = int(SR * .09 * i); tt = t[:len(t) - s]
        out[s:] += (np.sin(2 * np.pi * f * tt) + .4 * np.sin(2 * np.pi * f * 2.76 * tt)) * np.exp(-tt * 4)
    return rev(out + fl(rng.standard_normal(len(t)), lo=5000) * np.exp(-t * 6) * .15, 1.2, .35)
def ui_up():
    d = .7; t = T(d); out = np.zeros(len(t))
    for i, f in enumerate((660, 990)):
        s = int(SR * .12 * i); tt = t[:len(t) - s]; out[s:] += np.sin(2 * np.pi * f * tt) * np.exp(-tt * 6)
    return rev(out, .8, .3)
def save_ogg(name, x):
    x = norm(x) * .9; n = int(SR * .04); x[-n:] *= np.linspace(1, 0, n)
    with wave.open('s.wav', 'wb') as o:
        o.setnchannels(1); o.setsampwidth(2); o.setframerate(SR); o.writeframes((x * 32767).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', 's.wav', '-c:a', 'libvorbis', '-q:a', '4', f'{A}/sounds/{name}.ogg'], check=True)
snd = {}
if shutil.which('ffmpeg'):
    os.makedirs(A + '/sounds', exist_ok=True)
    for r in range(32):
        for kind, fn in (('cast', cast), ('hit', hit), ('charge', charge), ('ult', ult)):
            save_ogg(f'r{r}_{kind}', fn(r)); snd[f'r{r}_{kind}'] = {"sounds": [f"angelic:r{r}_{kind}"]}
    save_ogg('ui_buy', ui_buy()); save_ogg('ui_up', ui_up())
    snd['ui_buy'] = {"sounds": ["angelic:ui_buy"]}; snd['ui_up'] = {"sounds": ["angelic:ui_up"]}
    os.remove('s.wav')
else:
    print('ffmpeg не найден: звуки пропущены')
w(A + '/sounds.json', snd)

# =================== локализация ===================
races = ["Обычный ангел", "Ангел-хранитель", "Херувим", "Ангел смерти", "Падший ангел", "Серафим", "Архангел", "Небесный престол"]
rar = ["Обычная", "Необычная", "Редкая", "Эпическая", "Легендарная", "Мифическая", "Божественная", "Запредельная"]
passive = ["Благословение", "Верный защитник", "Всевидение", "Сборщик душ", "Скверна", "Священное горение", "Владыка небес", "Вечная власть"]
passive_d = ["Восстановление здоровья вне боя", "Союзникам рядом перепадает защита, когда тебя бьют", "Враги рядом подсвечиваются даже сквозь стены",
             "Убитые враги дают временное усиление", "Нанесённый урон копит тёмную энергию", "Атаки накапливают тепло и усиливают огонь",
             "Больше здоровья и скорости, сопротивление ядам и ослаблению", "Враги рядом слабеют, ты устойчив к контролю"]
nimbus = ["Нимб света", "Нимб защиты", "Нимб всевидения", "Нимб погибели", "Нимб скверны", "Нимб священного пламени", "Нимб верховной власти", "Нимб вечности"]
nimbus_d = ["Светлая душа: при здоровье ниже 30% получаешь защиту и быстрое лечение.",
            "Непоколебимая защита: союзники рядом получают меньше урона, а ты — рядом с ними.",
            "Пространственное восприятие: при получении удара — скорость и небольшая защита.",
            "Последний вздох: больше урона по раненым; убийство даёт скорость и лечение.",
            "Ненасытная тьма: полученный урон копит тьму — следующая способность взрывается.",
            "Божественное пламя: удары копят метки; на пятой происходит взрыв священного огня.",
            "Абсолютное превосходство: каждый четвёртый удар взрывается и замедляет цель.",
            "Закон мироздания: ты лечишься и устойчив к эффектам, враги рядом слабеют."]
ABIL = [
 [("Световой снаряд", "Яркий шар летит в цель и взрывается светом."), ("Крылатый рывок", "Быстрый рывок вперёд на крыльях без урона от падения."), ("Небесный дождь", "Световые стрелы падают на выбранную область."),
  ("Ангельское исцеление", "Восстанавливает твоё здоровье столбом света."), ("Воздушный плен", "Поднимает цель в воздух и держит её."), ("Сияющий удар", "Мощный удар отбрасывает врага."), ("Небесное пробуждение", "Крылья раскрыты: скорость, урон и регенерация на время.")],
 [("Священный барьер", "Купол щита вокруг тебя и поглощение урона."), ("Воскрешающий свет", "Лечит союзников рядом и снимает негативные эффекты."), ("Защитная связь", "Часть урона союзника уходит к тебе."),
  ("Крылья спасения", "Мгновенный перелёт к раненому союзнику."), ("Купол безопасности", "Зона, где союзники защищены, а враги отталкиваются."), ("Последний шанс", "Сама спасает от смертельного удара. Долгая перезарядка."), ("Божественное спасение", "Массовое лечение и защита всех союзников от смерти.")],
 [("Око истины", "Раскрывает невидимок и подсвечивает врагов."), ("Пространственная клетка", "Сфера удерживает цель на месте."), ("Разлом пространства", "Порталом переносит тебя вперёд."),
  ("Искажение времени", "Сильно замедляет врагов вокруг."), ("Небесные осколки", "Град кристаллов обрушивается на область."), ("Зеркальный мир", "Невидимость и иллюзии сбивают врагов с толку."), ("Владыка пространства", "Огромная область: враги замедлены, притянуты и ранены.")],
 [("Метка смерти", "Цель получает на четверть больше урона."), ("Похищение души", "Забираешь здоровье цели себе."), ("Призрачный разрез", "Волна энергии рассекает всё перед тобой."),
  ("Могильные цепи", "Цепи связывают врагов в области."), ("Духовный охотник", "Призрачный клинок бьёт отмеченного врага."), ("Приговор", "Огромный урон по врагам с малым здоровьем."), ("Тысяча погибших душ", "Волны душ расходятся и поражают всех вокруг.")],
 [("Тёмный разлом", "В земле открывается трещина и взрывается тьмой."), ("Проклятые крылья", "Удар крыльями по всем вокруг."), ("Поглощение света", "Вытягивает здоровье из ближайших врагов."),
  ("Чёрное пламя", "Область тёмного огня жжёт всех внутри."), ("Падение с небес", "Взлёт и удар о землю с ударной волной."), ("Искажение души", "Иссушение и слабость на цели."), ("Вечное падение", "Тёмная область усиливает тебя и ослабляет врагов.")],
 [("Пламя очищения", "Поток священного огня жжёт врагов перед тобой."), ("Шесть крыльев", "Рывок и серия взмахов крыльями."), ("Солнечная кара", "Сверху падает столб раскалённого света."),
  ("Огненные печати", "Руны на земле взрываются через миг."), ("Гнев серафима", "Скорость атак и огненный урон выше."), ("Испепеление", "Мощный луч пронзает всё на линии."), ("Суд Серафима", "Священный огонь обрушивается на область.")],
 [("Кара небес", "Широкий золотой луч с большой дальностью."), ("Клинки вознесения", "Золотые клинки кружат вокруг и рубят врагов."), ("Божественный приговор", "Метка, а затем удар с небес."),
  ("Корона власти", "Подавляет и замедляет врагов рядом."), ("Золотое вознесение", "Взлёт и мощный взрыв света."), ("Абсолютный разлом", "Волна разрезов рассекает пространство вперёд."), ("Суд высшего ангела", "Небесный круг и серия божественных ударов.")],
 [("Колесо вечности", "Вращающиеся кольца ранят врагов рядом."), ("Приказ престола", "Запрещает цели применять способности."), ("Небесное измерение", "Замыкает тебя и цель в сфере боя."),
  ("Око мироздания", "Метит врагов и показывает слабые места."), ("Законы небес", "Область: цели не могут прыгать, гравитация сильнее."), ("Стирание присутствия", "Убирает цель из мира, потом возвращает с уроном."), ("Абсолютный престол", "Враги замирают, затем космический удар.")],
]
ru = {
    "item.angelic.golden_essence": "Золотая эссенция", "item.angelic.race_purifier": "Очиститель расы", "item.angelic.heavenly_luck": "Зелье небесной удачи",
    "key.categories.angelic": "ANGELIC", "key.angelic.wheel": "Колесо способностей (держать)", "key.angelic.cast": "Применить выбранную способность",
    "key.angelic.ultimate": "Ультимейт (держать 3 с)", "key.angelic.menu": "Меню развития", "key.angelic.friends": "Союзники",
    "key.angelic.wings": "Крылья", "key.angelic.halo": "Нимб", "key.angelic.hud": "HUD ANGELIC",
    "announce.angelic": "ТЫ ПОЛУЧИЛ: %s!", "msg.angelic.purified": "Ты снова обычный человек", "msg.angelic.luck": "Небесная удача на 10 секунд",
    "msg.angelic.self": "Нельзя добавить себя", "msg.angelic.wait": "Подожди перед новым запросом", "msg.angelic.sent": "Запрос отправлен: %s",
    "msg.angelic.request": "%s хочет в союзники: /angel ally accept или deny", "msg.angelic.no_request": "Нет такого запроса",
    "msg.angelic.accepted": "Теперь союзники: %s", "msg.angelic.denied": "Запрос отклонён: %s", "msg.angelic.removed": "Союзник удалён: %s",
    "msg.angelic.allies": "Союзники: %s", "msg.angelic.reset_confirm": "Вернётся 70%% очков. Подтверди: /angel reset confirm",
    "gui.angelic.norace": "У тебя нет расы. Используй Золотую эссенцию", "gui.angelic.points": "Очки: %s",
    "gui.angelic.tab0": "Способности", "gui.angelic.tab1": "Улучшения", "gui.angelic.tab2": "Игрок",
    "gui.angelic.keys": "R — колесо · G — применить · V — ультимейт",
    "gui.angelic.damage": "Урон: %s", "gui.angelic.nodamage": "Урон: не наносит напрямую", "gui.angelic.cooldown": "Перезарядка: %s с",
    "gui.angelic.level": "Улучшение: %s/3 (+%s%% силы)", "gui.angelic.next": "Далее: +%s%% силы, −%s%% перезарядки",
    "gui.angelic.open": "Открыто ✔", "gui.angelic.need_prev": "Сначала открой предыдущую", "gui.angelic.need_six": "Сначала открой 6 способностей",
    "gui.angelic.buy": "Открыть за %s", "gui.angelic.nimbus_have": "Нимб получен ✔",
    "gui.angelic.type_active": "Активная способность", "gui.angelic.type_ult": "Ультимейт: держать V 3 секунды", "gui.angelic.type_nimbus": "Нимб · пассивная способность",
    "gui.angelic.upinfo": "За уровень: +10% силы, −7% перезарядки", "gui.angelic.locked": "Закрыто", "gui.angelic.max": "МАКС", "gui.angelic.upgrade": "Улучшить · %s",
    "gui.angelic.exchange": "64 пузырька → 3 очка", "gui.angelic.reset": "Сброс (вернёт 70%)", "gui.angelic.confirm": "Точно сбросить?",
    "gui.angelic.stat0": "Здоровье", "gui.angelic.stat0.desc": "+2 максимального здоровья за уровень", "gui.angelic.stat1": "Скорость", "gui.angelic.stat1.desc": "+3% скорости за уровень",
    "gui.angelic.stat2": "Урон", "gui.angelic.stat2.desc": "+4% урона способностей и атак за уровень", "gui.angelic.stat3": "Дальность", "gui.angelic.stat3.desc": "+5% дальности способностей за уровень",
    "gui.angelic.wheelhint": "Отпусти R, чтобы выбрать · %s — применить",
    "gui.angelic.friends": "Союзники", "gui.angelic.allies_title": "Союзники", "gui.angelic.no_allies": "Пока никого. Выбери игрока справа.", "gui.angelic.offline": "не в сети",
    "gui.angelic.remove": "Удалить", "gui.angelic.requests": "Запросы в союзники", "gui.angelic.accept": "Принять", "gui.angelic.deny": "Нет",
    "gui.angelic.players": "Игроки в мире", "gui.angelic.no_players": "Других игроков нет", "gui.angelic.is_ally": "Союзник", "gui.angelic.sent": "Отправлено", "gui.angelic.add": "Добавить",
    "gui.angelic.settings": "Настройки", "gui.angelic.settings_title": "Настройки ANGELIC", "gui.angelic.on": "ВКЛ", "gui.angelic.off": "ВЫКЛ",
    "set.wings_self": "Мои крылья (отображение)", "set.wings_others": "Крылья других игроков", "set.halo_self": "Мой нимб", "set.halo_others": "Нимбы других игроков",
    "set.ambient": "Частицы у крыльев и нимба", "set.particles": "Количество частиц", "set.opacity": "Яркость частиц", "set.vfx": "Объёмные эффекты способностей (щиты, кольца, столбы)",
    "set.vfx_opacity": "Прозрачность объёмных эффектов", "set.effects": "Частицы способностей", "set.flash": "Вспышка экрана при ультимейте", "set.announce": "Рулетка и уведомление о расе",
    "set.hud": "HUD мода (F8)", "set.hud_card": "HUD: карточка расы (слева сверху)", "set.hud_bar": "HUD: панель способностей (справа снизу)", "set.hud_allies": "HUD: список союзников",
    "set.hud_charge": "HUD: полоса заряда ультимейта", "set.hud_dash": "HUD: индикатор рывка", "set.dens0": "Выкл", "set.dens1": "Минимум", "set.dens2": "Мало", "set.dens3": "Средне", "set.dens4": "Много",
    "key.angelic.dash": "Рывок", "key.angelic.settings": "Настройки ANGELIC", "gui.angelic.dash": "Рывок",
    "gui.angelic.friends_hint": "Колёсико — прокрутка · запрос действует 2 минуты",
}

races += ["Демон", "Демон теней", "Демон пламени", "Пожиратель душ", "Демон бездны", "Демон крови", "Древний демон", "Владыка ада"]
rar += ["Обычная", "Необычная", "Редкая", "Эпическая", "Эпическая", "Легендарная", "Мифическая", "Божественная"]
passive += ["Адская кровь", "Хозяин теней", "Раскалённое тело", "Пожиратель жизни", "Искажённое тело", "Живая кровь", "Древняя сущность", "Абсолютная демоническая кровь"]
passive_d += ["Сильное сопротивление огню и лаве", "Выше скорость в темноте", "Иммунитет к огню и лаве", "Убийство враждебного моба лечит",
              "Сопротивление отбрасыванию", "Урон копит кровавую энергию, усиливающую способность", "Больше максимального здоровья", "Сопротивление отбрасыванию, иммунитет к огню"]
nimbus += ["Рога демона", "Теневые рога", "Магматические рога", "Рога пожирателя душ", "Рога бездны", "Кровавые рога", "Древние рога", "Королевские рога"]
nimbus_d += ["Невысокие изогнутые рога обычного демона. Только внешний вид.", "Длинные рога, заведённые назад, с тёмным свечением. Только внешний вид.",
             "Рога из раскалённой магмы с огненным свечением. Только внешний вид.", "Рога с духовными элементами и эффектами душ. Только внешний вид.",
             "Скрученные рога с эффектом пустоты и искажения. Только внешний вид.", "Кровавые рога с багровым свечением и каплями. Только внешний вид.",
             "Огромные древние рога с рунами и золотым свечением. Только внешний вид.", "Королевские рога с короной, рунами и багровым светом. Только внешний вид."]
ABIL += [
 [("Адский снаряд", "Огненный снаряд: 4 сердца урона."), ("Демонический удар", "Мощный удар демонической энергией: 3 сердца."), ("Адский рывок", "Рывок вперёд, 2 сердца при столкновении."),
  ("Пылающая цепь", "Огненная цепь притягивает цель: 2 сердца."), ("Огненный круг", "Круг огня вокруг тебя: до 5 сердец суммарно."), ("Демоническая защита", "Защитный эффект на 4 секунды."), ("Воплощение ада", "Волна адской энергии: до 10 сердец.")],
 [("Теневой снаряд", "Сгусток тьмы: 3 сердца урона."), ("Исчезновение", "Невидимость и обманная копия, мобы теряют цель."), ("Прыжок из тени", "Телепорт к цели или вперёд, до 3 сердец."),
  ("Тёмные оковы", "Обездвиживают цель, 1 сердце урона."), ("Копия тьмы", "Теневая копия отвлекает врагов."), ("Погружение во мрак", "Область тьмы: до 4 сердец суммарно."), ("Бесконечная тьма", "Огромная область тьмы: до 12 сердец.")],
 [("Огненное копьё", "Огненное копьё: 4 сердца урона."), ("Огненный дождь", "Падающие огненные снаряды: до 6 сердец."), ("Взрыв магмы", "Взрыв магмы: 5 сердец урона."),
  ("Пламенные крылья", "Волна огня вперёд: до 3 сердец."), ("Огненная стена", "Стена пламени: до 5 сердец суммарно."), ("Сердце вулкана", "Усиливает огненные способности на 8 секунд."), ("Извержение преисподней", "Мощное извержение: до 14 сердец.")],
 [("Похищение души", "3 сердца урона и до 1,5 сердца лечения."), ("Духовный снаряд", "Сгусток духовной энергии: 4 сердца."), ("Цепи душ", "Связывают цель, 2 сердца урона."),
  ("Поглощение", "Поглощает энергию врагов: до 5 сердец."), ("Блуждающие души", "Духи преследуют врагов: до 6 сердец."), ("Перерождение души", "Восстанавливает до 4 сердец."), ("Армия потерянных душ", "Множество душ атакуют: до 15 сердец.")],
 [("Сфера пустоты", "Сфера пустоты: 4 сердца урона."), ("Разлом пространства", "Разлом притягивает и ранит: 3 сердца."), ("Гравитационная ловушка", "Притягивает врагов: до 5 сердец."),
  ("Пространственный скачок", "Телепорт на короткое расстояние."), ("Искажение реальности", "Область искажения: до 4 сердец."), ("Пустотный барьер", "Защитный барьер на 5 секунд."), ("Чёрная дыра", "Притягивает врагов и ранит: до 16 сердец.")],
 [("Кровавый клинок", "Кровавый клинок: 5 сердец урона."), ("Кровавые шипы", "Шипы из земли: 4 сердца."), ("Кровавый дождь", "Кровавые снаряды: до 6 сердец."),
  ("Похищение крови", "4 сердца урона и до 2 сердец лечения."), ("Кровавый поток", "2 секунды плотной струи: урон и постепенное разрушение блоков."), ("Кровавый щит", "Защитный барьер на 6 секунд."), ("Красная луна", "Кровавая луна и шипы: до 18 сердец.")],
 [("Первородный луч", "Древний луч: 6 сердец урона."), ("Рунический взрыв", "Взрыв рунической энергии: 5 сердец."), ("Печать древних", "Печать наносит до 6 сердец."),
  ("Древний барьер", "Защита на 7 секунд."), ("Гнев прародителя", "Волна древней энергии: 6 сердец."), ("Разлом эпох", "Энергетический разлом: до 9 сердец."), ("Пробуждение прародителя", "Волны древней силы: до 20 сердец.")],
 [("Королевский луч", "Мощный адский луч: 7 сердец урона."), ("Адские врата", "Из врат вырывается энергия: 6 сердец."), ("Приказ владыки", "Волна королевской энергии: 4 сердца."),
  ("Корона преисподней", "Защитный эффект на 8 секунд."), ("Адское солнце", "Огненное солнце: до 8 сердец."), ("Власть над адом", "Усиливает способности на 10 секунд."), ("Абсолютный владыка", "Максимальная сила ада: до 22 сердец.")],
]

# описания пассивок рогов демонов
nimbus_d[8:16] = ["Адское возмездие: после сильного удара вокруг вас взрывается адская энергия (раз в 8 с).",
    "Обмен тенями: после удара вы оставляете теневую копию и смещаетесь в сторону (раз в 12 с).",
    "Живое пламя: после огненной способности за вами остаётся огненный след, поджигающий врагов.",
    "Последний вздох: после убийства душа сопровождает вас и перехватывает следующий удар.",
    "Пустотный разлом: при уклонении на месте появляется разлом, притягивающий врагов.",
    "Кровавая месть: атаковавший вас получает метку, следующий ваш удар по нему вызывает кровавый эффект.",
    "Печать прародителя: периодически под ближайшим врагом возникает руна, замедляющая его.",
    "Приговор преисподней: после 4 попаданий по одной цели вокруг неё появляются печати и происходит взрыв."]
races += ["Оживший мертвец", "Скелет", "Призрак", "Упырь", "Лич", "Рыцарь смерти", "Древняя нежить", "Король мёртвых",
          "Дух ветра", "Дух растений", "Дух воды", "Дух земли", "Дух огня", "Дух молнии", "Дух льда", "Дух кристаллов"]
rar += ["Обычная", "Необычная", "Редкая", "Эпическая", "Эпическая", "Легендарная", "Мифическая", "Божественная"] * 2
passive += ["Мёртвое тело", "Костяное тело", "Бестелесное существование", "Чутьё хищника", "Филактерия", "Доспехи смерти", "Древняя сущность", "Владыка мёртвых",
            "Лёгкость ветра", "Природная энергия", "Водное дыхание", "Крепкая порода", "Огненная сущность", "Электрическая реакция", "Холодная сущность", "Кристаллическая прочность"]
passive_d += ["Иммунитет к отравлению", "Падение: −80% урона", "Падение: −50% урона, не тонет", "Видит живых существ рядом сквозь стены (до 6 блоков)",
              "Иммунитет к отравлению, замедление короче на 50%", "Физический урон −10%", "+1 сердце максимального здоровья", "Ваши скелеты и зомби живут дольше и бьют сильнее",
              "Падение: −60% урона", "Иммунитет к отравлению", "Не тонет", "Падение: −15% урона", "Урон от огня −50%, лава опасна", "Замедление короче на 30%",
              "Не замерзает от снега и льда", "Физический урон −10%"]
nimbus += ["Последний шанс", "Костяное возмездие", "Посмертное смещение", "Пожиратель плоти", "Защита филактерии", "Проклятый ответ", "Рунический приговор", "Королевский приговор",
           "Воздушное уклонение", "Живые корни", "Водяная реакция", "Каменный отклик", "Пламенный след", "Искровое уклонение", "Ледяной ответ", "Кристаллический ответ"]
nimbus_d += ["30%: пережить смертельный удар с 1 ед. здоровья, Слабость V на 15 с (раз в 150 с).", "15%: ответный удар по атакующему на 1 сердце (раз в 30 с).",
             "20%: при ударе смещает вас на 2 блока (раз в 30 с).", "Убийство врага лечит на 2 сердца (раз в 25 с).",
             "15%: пережить смертельный удар с 1 сердцем (раз в 150 с).", "После трёх ударов от врага следующий ваш удар вызывает взрыв на 2 сердца (раз в 35 с).",
             "После сильного удара под атакующим руна взрывается через 1 с на 2 сердца (раз в 35 с).", "После пяти попаданий по цели руна взрывается через 1 с на 3 сердца (раз в 40 с).",
             "20%: при сильном ударе воздушный поток смещает вас (раз в 25 с).", "После сильного удара корни замедляют атакующего на 1 с (раз в 30 с).",
             "После сильного удара всплеск воды: 1 сердце атакующему (раз в 30 с).", "После сильного удара осколки камня: 1 сердце атакующему (раз в 30 с).",
             "После огненной способности остаётся огненный след, до 1 сердца (раз в 25 с).", "20%: при сильном ударе разряд: 1 сердце атакующему (раз в 30 с).",
             "После сильного удара под атакующим ледяной след, замедление 1 с (раз в 30 с).", "После трёх ударов от врага осколки: 2 сердца ему (раз в 35 с)."]
ABIL += [
 [("Удар мертвеца", "Удар: 2 сердца."), ("Ядовитая рвота", "Ядовитая струя: 1 сердце и яд на 3 с."), ("Заражённый укус", "Укус: 2 сердца и яд на 2 с."), ("Руки из могилы", "Удерживают цель 1,5 с."), ("Гниющий взрыв", "Взрыв гнили: до 3 сердец в радиусе 3."), ("Погребение", "1 сердце и удержание 2 с."), ("Орда мертвецов", "Призывает 3 зомби на 12 с.")],
 [("Костяной выстрел", "Костяной снаряд: 2 сердца."), ("Костяной клинок", "Удар клинком: 3 сердца."), ("Костяная ловушка", "Удерживает цель 1,5 с."), ("Костяной барьер", "Защита спереди 3 с."), ("Костяной залп", "5 снарядов по 0,5 сердца."), ("Могильный скачок", "Перемещение на 4 блока."), ("Костяной обстрел", "Град костей: до 8 сердец.")],
 [("Спектральный снаряд", "Снаряд духа: 2 сердца."), ("Исчезновение", "Невидимость на 2 с, атака её снимает."), ("Призрачный рывок", "Рывок на 5 блоков, 1 сердце."), ("Холод могилы", "1 сердце и замедление 2 с, радиус 3."), ("Призрачная хватка", "Притягивает цель на небольшое расстояние."), ("Спектральный барьер", "Поглощает урон 2 с, атаковать нельзя."), ("Царство духов", "Радиус 6, 8 с, до 7 сердец.")],
 [("Удар когтями", "Когти: 2 сердца."), ("Хищный прыжок", "Прыжок: 2 сердца."), ("Голодный укус", "2 сердца и лечение 0,5 сердца."), ("Кровавый рёв", "Отбрасывание и замедление 1,5 с."), ("Разрывание плоти", "Удар: 3 сердца."), ("Безумная охота", "Скорость 4 с, первый удар +1 сердце."), ("Кровавая жатва", "8 с: лечение 0,5 сердца за удар, до 3 сердец.")],
 [("Смертельная сфера", "Сфера смерти: 3 сердца."), ("Проклятие слабости", "Слабость I на 3 с."), ("Некротический взрыв", "До 3 сердец в радиусе 2,5."), ("Ледяная могила", "2 сердца и замедление 2 с."), ("Призыв скелета", "Один скелет на 10 с."), ("Похищение жизненной силы", "2 сердца, лечение до 1 сердца."), ("Армия некроманта", "2 скелета и зомби на 12 с.")],
 [("Удар могильного меча", "Меч: 3 сердца."), ("Рывок рыцаря", "2 сердца и отбрасывание."), ("Проклятый разрез", "Разрез: 2 сердца."), ("Щит мёртвых", "Защита спереди 3 с."), ("Цепь смерти", "1 сердце и притягивание."), ("Казнь", "Удар: 4 сердца."), ("Воплощение смерти", "8 с: +1 сердце урона, лечение до 3 сердец.")],
 [("Древний луч", "Луч: 3 сердца."), ("Рунический взрыв", "До 3 сердец в радиусе 2,5."), ("Печать оков", "Удерживает цель 1,5 с."), ("Проклятие времени", "Замедление на 3 с."), ("Древний разлом", "3 сердца по линии."), ("Энергия предков", "Лечит 2 сердца за 4 с."), ("Пробуждение древних", "Радиус 6, до 8 сердец.")],
 [("Королевский снаряд", "Снаряд: 4 сердца."), ("Приказ мёртвым", "Призывает 2 скелетов на 10 с."), ("Королевский удар", "3 сердца и отбрасывание."), ("Цепи короля", "Радиус 4, удержание 1,5 с."), ("Королевская защита", "Урон −30% на 4 с."), ("Проклятие трона", "3 сердца и замедление 2 с."), ("Армия мёртвого короля", "3 скелета и 2 зомби на 15 с.")],
 [("Воздушный снаряд", "Сжатый воздух: 2 сердца."), ("Порыв ветра", "Отталкивает противников."), ("Ветряной рывок", "Перемещение на 5 блоков."), ("Воздушные лезвия", "Три лезвия по 0,5 сердца."), ("Вихрь", "Подбрасывает врагов, до 2 сердец."), ("Воздушный барьер", "Урон −30% на 3 с."), ("Тайфун", "Вихрь радиусом 5, 5 с, до 6 сердец.")],
 [("Лиановый выстрел", "Лиана: 2 сердца."), ("Корни земли", "Удерживают цель 1,5 с."), ("Шипастый взрыв", "Шипы вокруг: до 2 сердец."), ("Лесная хватка", "Лиана притягивает цель."), ("Цветочная пыльца", "Облако замедляет врагов на 2 с."), ("Природное восстановление", "2 сердца за 4 с."), ("Гнев леса", "Корни и шипы: радиус 5, 6 с, до 6 сердец.")],
 [("Водяной снаряд", "Снаряд: 2,5 сердца."), ("Водяной поток", "Струя 2 с, до 2 сердец."), ("Водяная волна", "Отталкивает, 1 сердце."), ("Водяные оковы", "Замедляют цель на 2 с."), ("Водяной щит", "Поглощает ограниченный урон 3 с."), ("Живительная вода", "2 сердца за 4 с."), ("Цунами", "Волна вперёд, до 7 сердец.")],
 [("Каменный снаряд", "Камень: 3 сердца."), ("Земляные шипы", "Шипы перед вами: до 2 сердец."), ("Каменная стена", "Временная стена."), ("Землетрясение", "Волна, отбрасывает, до 2 сердец."), ("Каменный захват", "Удерживает цель 1,5 с."), ("Земляная защита", "Урон −35% на 3 с."), ("Гнев земли", "Радиус 6, до 7 сердец.")],
 [("Огненный снаряд", "3 сердца и поджог 2 с."), ("Огненный рывок", "Рывок, 2 сердца."), ("Огненное кольцо", "Волна огня: до 2 сердец."), ("Пылающая цепь", "1,5 сердца и замедление."), ("Огненный дождь", "Снаряды сверху: до 4 сердец."), ("Пламенная защита", "Урон −30% на 3 с."), ("Солнечная вспышка", "Радиус 5, до 8 сердец.")],
 [("Электрический снаряд", "Разряд: 3 сердца."), ("Молниеносный рывок", "Рывок на 6 блоков, 1,5 сердца."), ("Цепная молния", "До трёх целей по 1,5 сердца."), ("Электрическая ловушка", "Замедляет цель на 2 с."), ("Грозовой разряд", "Молния по области: до 3 сердец."), ("Электрический барьер", "Поглощает урон 3 с."), ("Грозовой шторм", "Молнии по области: до 8 сердец.")],
 [("Ледяное копьё", "Копьё: 3 сердца."), ("Морозная волна", "1,5 сердца и замедление 2 с."), ("Ледяные шипы", "Шипы: до 3 сердец."), ("Ледяная тюрьма", "Удерживает цель 1,5 с."), ("Кристаллический мороз", "Временная ледяная стена."), ("Холодное восстановление", "2 сердца за 4 с."), ("Ледяная буря", "Радиус 6, 6 с, до 8 сердец.")],
 [("Кристаллический снаряд", "Кристалл: 3,5 сердца."), ("Кристаллические шипы", "Шипы из земли: до 3 сердец."), ("Осколочный взрыв", "Радиус 3, до 3 сердец."), ("Кристаллическая ловушка", "Удерживает цель 1,5 с."), ("Кристаллическая стена", "Временная защитная стена."), ("Резонанс", "Волна: 2 сердца и отбрасывание."), ("Кристаллический монолит", "Монолит бьёт волнами: до 9 сердец.")],
]
ru.update({"gui.angelic.type_pass": "Покупаемая пассивка", "gui.angelic.pass_have": "Пассивка получена ✔", "gui.angelic.type_wings": "Мини-крылья · пассивка", "gui.angelic.wings_have": "Мини-крылья получены ✔",
           "gui.angelic.flight": "Полёт", "gui.angelic.flight_have": "Полёт открыт ✔", "gui.angelic.type_flight": "Полёт · улучшение", "gui.angelic.flight_buy": "Открыть за %s",
           "gui.angelic.flight_desc0": "Крылья работают как элитры: нажмите X в воздухе, чтобы планировать, повторно — чтобы закончить.",
           "gui.angelic.flight_desc3": "Шкала духовной силы: X в воздухе — толчок воздуха. Полная шкала при падении полностью гасит урон и разряжается.",
           "item.angelic.undead_seal": "Печать мертвеца", "item.angelic.spirit_bottle": "Дух в бутылочке", "key.angelic.flight": "Полёт / толчок",
           "gui.angelic.spirit": "Духовная сила", "set.style_demon": "Демонический", "set.style_plain": "Обычный", "set.demon_style": "Стиль частиц демонов"})

ru.update({"item.angelic.demon_heart": "Сердце демона", "gui.angelic.type_horns": "Рога · пассивная способность", "gui.angelic.horns_have": "Рога получены ✔",
           "gui.angelic.stat4": "Защита от способностей", "gui.angelic.stat4.desc": "−5% урона от способностей за уровень (максимум −65%)",
           "set.ui_scale": "Размер интерфейса мода", "set.halo_self": "Мой нимб / рога", "set.halo_others": "Нимбы и рога других игроков",
           "key.angelic.dash": "Рывок", "key.angelic.settings": "Настройки ANGELIC"})

for r in range(32):
    ru[f"race.angelic.{r}"] = races[r]; ru[f"rarity.angelic.{r}"] = rar[r]
    ru[f"passive.angelic.{r}"] = passive[r]; ru[f"passive.angelic.{r}.desc"] = passive_d[r]
    ru[f"nimbus.angelic.{r}"] = nimbus[r]; ru[f"nimbus.angelic.{r}.desc"] = nimbus_d[r]
    for s, (n, dsc) in enumerate(ABIL[r]):
        ru[f"ability.angelic.{r}.{s}"] = n; ru[f"ability.angelic.{r}.{s}.desc"] = dsc
w(A + '/lang/ru_ru.json', ru)
w(A + '/lang/en_us.json', ru)
print('assets ok')
