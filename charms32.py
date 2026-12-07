"""32x32 animated gem-pendant charms (12 frames) in the style of the reference screenshots."""
import math, re, random
from PIL import Image, ImageDraw
from glyphs import GLYPHS

W, FR = 32, 12
WHITE = (255, 255, 255)


def lum(c): return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]
def mix(a, b, f): return tuple(max(0, min(255, int(a[i] + (b[i] - a[i]) * f))) for i in range(3))
def hexrgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def epx(g):
    h, w = len(g), len(g[0])
    on = lambda x, y: 0 <= x < w and 0 <= y < h and g[y][x] == '#'
    out = [[False] * (w * 2) for _ in range(h * 2)]
    for y in range(h):
        for x in range(w):
            P = on(x, y); A = on(x, y - 1); B = on(x + 1, y); C = on(x - 1, y); D = on(x, y + 1)
            o = [P, P, P, P]
            if C == A and C != D and A != B: o[0] = A
            if A == B and A != C and B != D: o[1] = B
            if D == C and D != B and C != A: o[2] = C
            if B == D and B != A and D != C: o[3] = D
            out[2 * y][2 * x], out[2 * y][2 * x + 1], out[2 * y + 1][2 * x], out[2 * y + 1][2 * x + 1] = o
    return out


def poly_mask(points, ss=8):
    im = Image.new('L', (W * ss, W * ss), 0)
    ImageDraw.Draw(im).polygon([(x * ss, y * ss) for x, y in points], fill=255)
    return im.resize((W, W), Image.BOX).point(lambda v: 255 if v >= 128 else 0)


def circle_mask(cx, cy, r, ss=8):
    im = Image.new('L', (W * ss, W * ss), 0)
    ImageDraw.Draw(im).ellipse([(cx - r) * ss, (cy - r) * ss, (cx + r) * ss, (cy + r) * ss], fill=255)
    return im.resize((W, W), Image.BOX).point(lambda v: 255 if v >= 128 else 0)


HEX = [(16, 7.5), (26, 12.5), (26, 23), (16, 28.5), (6, 23), (6, 12.5)]


def masks():
    hexm = poly_mask(HEX)
    loop = circle_mask(16, 4.6, 3.0)
    hole = circle_mask(16, 4.6, 1.1)
    stem = poly_mask([(15, 6), (17, 6), (17, 8), (15, 8)])
    hp, lp, hop, sp = hexm.load(), loop.load(), hole.load(), stem.load()
    HEXS, LOOPS = set(), set()
    for y in range(W):
        for x in range(W):
            if hp[x, y]: HEXS.add((x, y))
            if (lp[x, y] and not hop[x, y]) or sp[x, y]: LOOPS.add((x, y))
    return HEXS, LOOPS - HEXS


HEXS, LOOPS = masks()
ALL = HEXS | LOOPS
N4 = ((1, 0), (-1, 0), (0, 1), (0, -1))
N8 = tuple((dx, dy) for dx in (-1, 0, 1) for dy in (-1, 0, 1) if dx or dy)


def edge_dist(S):
    out = {}
    for (x, y) in S:
        d = 99
        for r in range(1, 6):
            if any((x + dx, y + dy) not in S for dx in range(-r, r + 1) for dy in range(-r, r + 1)
                   if max(abs(dx), abs(dy)) == r):
                d = r
                break
        out[(x, y)] = d
    return out


DIST = edge_dist(ALL)
EDGE = {p for p in ALL if any((p[0] + dx, p[1] + dy) not in ALL for dx, dy in N4)}


def gem_base(base):
    """Returns dict pixel->rgb for the static gem, plus the set of interior pixels."""
    dark_o = mix(base, (6, 10, 26), 0.82)
    px = {}
    for (x, y) in ALL:
        if (x, y) in EDGE:
            px[(x, y)] = dark_o
            continue
        if (x, y) in LOOPS:
            px[(x, y)] = mix(base, WHITE, 0.4 if x + y < 36 else 0.05)
            continue
        d = DIST[(x, y)]
        if d <= 2:  # bevelled rim: lit from the top-left
            up_left = (x - 16) * 0.55 + (y - 17) * 0.83 < 0
            px[(x, y)] = mix(base, WHITE, 0.42) if up_left else mix(base, (0, 0, 20), 0.32)
            continue
        t = ((x - 16) * 0.55 + (y - 17) * 0.83) / 13.0
        c = mix(mix(base, WHITE, 0.22), mix(base, (0, 0, 24), 0.42), max(0, min(1, (t + 1) / 2 * 0.85)))
        if (x - 16) * 0.9 + (y - 17) * 0.5 > 5.5:  # darker right-hand facet
            c = mix(c, (0, 0, 24), 0.2)
        px[(x, y)] = c
    # glossy highlight
    for (x, y) in list(px):
        if (x, y) in EDGE or (x, y) in LOOPS: continue
        dx, dy = x - 11.5, y - 11.5
        a, b = math.radians(35), None
        u = dx * math.cos(a) + dy * math.sin(a)
        v = -dx * math.sin(a) + dy * math.cos(a)
        if (u / 4.4) ** 2 + (v / 1.9) ** 2 < 1: px[(x, y)] = mix(px[(x, y)], WHITE, 0.78)
    for p in ((14, 9), (15, 9)):
        if p in px and p not in EDGE: px[p] = mix(px[p], WHITE, 0.6)
    interior = {p for p in HEXS if p not in EDGE and DIST[p] > 2}
    return px, interior


def symbol_pixels(cid):
    g = GLYPHS[cid]
    x0, y0 = 12, 16
    S = {(x0 + x, y0 + y) for y, row in enumerate(g) for x, v in enumerate(row) if v == '#'}
    O = {(x + dx, y + dy) for (x, y) in S for dx, dy in N8} - S
    return S, O


def line(p, q):
    (x0, y0), (x1, y1) = p, q
    n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
    return {(round(x0 + (x1 - x0) * i / max(1, n - 1)), round(y0 + (y1 - y0) * i / max(1, n - 1))) for i in range(n)}


def star(cx, cy, r):
    s = {(cx, cy)}
    for i in range(1, r + 1):
        s |= {(cx + i, cy), (cx - i, cy), (cx, cy + i), (cx, cy - i)}
    return s


RING1 = {(x + dx, y + dy) for (x, y) in ALL for dx, dy in N8} - ALL
RING2 = {(x + dx, y + dy) for (x, y) in RING1 for dx, dy in N8} - ALL - RING1
RING1 = {p for p in RING1 if 0 <= p[0] < W and 0 <= p[1] < W}
RING2 = {p for p in RING2 if 0 <= p[0] < W and 0 <= p[1] < W}


def hsh(*a): return (sum((v + 7) * (k * 2654435761 % 4093 + 1) for k, v in enumerate(a, 1)) * 2246822519) % 1000


def frames_for(cid, rarity, base_hex):
    base = hexrgb(base_hex)
    px, interior = gem_base(base)
    ssym, sout = symbol_pixels(cid)
    light = mix(base, WHITE, 0.62)
    bright_bg = lum(base) > 175
    ink = (24, 18, 40) if bright_bg else (252, 252, 255)
    ink_edge = (255, 255, 255) if bright_bg else mix(base, (4, 6, 20), 0.82)
    tier = {'COMMON': 0, 'UNCOMMON': 1, 'RARE': 2, 'EPIC': 3, 'ONE_OF_ONE': 4}[rarity]
    frames = []
    for f in range(FR):
        im = dict(px)
        for p in sout:
            if p in im and p not in EDGE: im[p] = ink_edge
        sym_col = ink
        if tier >= 1:
            pulse = 0.5 + 0.5 * math.sin(2 * math.pi * f / FR)
            sym_col = mix(ink, light if not bright_bg else (80, 40, 120), 0.45 * pulse)
        for p in ssym:
            if p in im and p not in EDGE: im[p] = sym_col
        # shine sweep
        if f < 8:
            c = 3 + f * 5.2
            for p in list(im):
                if p in EDGE: continue
                dd = abs((p[0] + p[1] * 0.9) - c)
                if dd < 1.1: im[p] = mix(im[p], WHITE, 0.6)
                elif dd < 2.3: im[p] = mix(im[p], WHITE, 0.25)
        out = {p: c for p, c in im.items()}
        extra = {}
        if f in (2, 3):
            for p in star(24, 11, 2 if f == 2 else 1): extra[p] = WHITE
        if f in (8, 9):
            for p in star(9, 22, 2 if f == 8 else 1): extra[p] = WHITE
        if tier >= 2:  # orbiting sparkles
            for k in range(2):
                a = 2 * math.pi * f / FR + k * math.pi
                cx, cy = 16 + 13.6 * math.cos(a), 17.5 + 13.2 * math.sin(a)
                for p in star(round(cx), round(cy), 1): extra[p] = light
                extra[(round(cx), round(cy))] = WHITE
        if tier >= 3:  # flickering aura
            for p in RING1:
                if hsh(p[0], p[1], f) < 330: extra[p] = mix(base, WHITE, 0.3)
            if tier >= 4:
                for p in RING2:
                    if hsh(p[0], p[1], f, 9) < 260: extra[p] = mix(base, WHITE, 0.55)
        special(cid, f, out, extra, base, light)
        for p, c in extra.items():
            if 0 <= p[0] < W and 0 <= p[1] < W and (p not in out or p in ssym or p in sout or tier >= 0): out[p] = c
        frames.append(out)
    return frames


def special(cid, f, out, extra, base, light):
    if cid == 'clock':
        a = 2 * math.pi * f / FR - math.pi / 2
        for p in line((16, 19), (16 + 5.5 * math.cos(a), 19 + 5.5 * math.sin(a))): extra[p] = (255, 70, 70)
        extra[(16, 19)] = (255, 220, 90)
    elif cid == 'firebird':
        for p in RING1 | RING2:
            if p[1] < 22 and hsh(p[0], p[1], f, 3) < 420:
                extra[p] = (255, 220, 80) if p[1] < 12 else ((255, 140, 30) if hsh(p[0], f) % 2 else (230, 60, 20))
    elif cid == 'wither':
        for p in RING1:
            if hsh(p[0], p[1], f, 5) < 300: extra[p] = (70, 70, 84) if hsh(p[1], f) % 2 else (20, 20, 28)
        pulse = 0.5 + 0.5 * math.sin(2 * math.pi * f / FR)
        for p in out:
            if p in EDGE: out[p] = mix((10, 10, 16), (150, 150, 190), pulse)
    elif cid == 'invis':
        for p in list(out):
            if f in (4, 5) and (p[0] + p[1] + f) % 3 == 0: del out[p]
            elif f in (6, 7) and (p[0] + p[1]) % 2 == 0: del out[p]
            elif f == 8 and (p[0] + p[1]) % 4 == 0: del out[p]
    elif cid == 'angel' or cid == 'demon':
        pass


# ------------------------------------------------------------------ reference charms (demon / angel), exactly as in the screenshot
def reference_frames(cid):
    art = Image.open(f'refart/{cid}_native.png').convert('RGBA')
    ap = art.load()
    px = {}
    for y in range(art.size[1]):
        for x in range(art.size[0]):
            if ap[x, y][3]:
                px[(x + 6, y + 4)] = tuple(ap[x, y][:3])
    px = {p: c for p, c in px.items() if sum((p[0] + dx, p[1] + dy) in px for dx, dy in N8) >= 2}   # drop stray JPEG specks
    if cid == 'demon':
        accents = [p for p, c in px.items() if 11 <= p[0] <= 21 and 17 <= p[1] <= 22 and c[0] > 190 and c[1] < 110 and c[2] < 110]
        glow = (255, 214, 96)
    else:
        accents = [p for p, c in px.items() if 11 <= p[0] <= 21 and 11 <= p[1] <= 17 and c[0] > 190 and c[1] > 140 and c[2] < 150]
        glow = (255, 244, 170)
    frames = []
    for f in range(FR):
        out = dict(px)
        pulse = 0.5 - 0.5 * math.cos(2 * math.pi * f / FR)   # frame 0 is exactly the reference art
        for p in accents:
            out[p] = mix(px[p], glow, 0.8 * pulse)
        if f < 8:
            c = 5 + f * 4.6
            for p in list(out):
                if lum(out[p]) < 70: continue
                dd = abs((p[0] + p[1] * 0.9) - c)
                if dd < 1.1: out[p] = mix(out[p], WHITE, 0.5)
                elif dd < 2.3: out[p] = mix(out[p], WHITE, 0.2)
        extra = {}
        if f in (2, 3):
            for p in star(24, 11, 2 if f == 2 else 1): extra[p] = WHITE
        if f in (8, 9):
            for p in star(9, 22, 2 if f == 8 else 1): extra[p] = WHITE
        for p, c in extra.items(): out[p] = c
        frames.append(out)
    return frames


def strip(frames):
    img = Image.new('RGBA', (W, W * len(frames)), (0, 0, 0, 0))
    pp = img.load()
    for i, fr in enumerate(frames):
        for (x, y), c in fr.items():
            if 0 <= x < W and 0 <= y < W: pp[x, y + i * W] = tuple(c) + (255,)
    return img


def charm_list(src='src/main/java/dev/charms/CharmRegistry.java'):
    return re.findall(r'new Charm\((\w+),"(\w+)","[^"]*",0x([0-9A-Fa-f]{6})', open(src).read())


def all_strips():
    out = {}
    for rarity, cid, hx in charm_list():
        fr = reference_frames(cid) if cid in ('demon', 'angel') else frames_for(cid, rarity, hx)
        out[cid] = strip(fr)
    return out


if __name__ == '__main__':
    s = all_strips()
    ids = list(s)
    S, cols = 6, 9
    rows = (len(ids) + cols - 1) // cols
    for fi, name in ((0, 'a'), (3, 'b')):
        sheet = Image.new('RGBA', (cols * W * S, rows * W * S), (70, 72, 66, 255))
        for i, cid in enumerate(ids):
            fr = s[cid].crop((0, fi * W, W, fi * W + W)).resize((W * S, W * S), Image.NEAREST)
            sheet.alpha_composite(fr, ((i % cols) * W * S, (i // cols) * W * S))
        sheet.save(f'out/charm32_{name}.png')
    print(len(ids), 'charms')
