"""Tiny voxel sculpting kit that exports real 3D Minecraft item models.
Weapons are sculpted upright (handle at y=0, tip at y~42, 1 voxel = 0.5 model units),
shaded with baked lighting, merged into boxes, then the whole model is rotated 45 degrees in the JSON
so the blade points to the top-right like a normal held sword."""
import math, json, random
from PIL import Image

VOX = 0.5
GX, GY, GZ = (-19, 19), (0, 46), (-9, 9)


def mixc(a, b, f): return tuple(max(0, min(255, int(a[i] + (b[i] - a[i]) * f))) for i in range(3))
def scale(c, f): return tuple(max(0, min(255, int(v * f))) for v in c)


# ---------------------------------------------------------------- solids
def sphere(cx, cy, cz, r): return lambda x, y, z: (x - cx) ** 2 + (y - cy) ** 2 + (z - cz) ** 2 <= r * r
def ell(cx, cy, cz, rx, ry, rz): return lambda x, y, z: ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 + ((z - cz) / rz) ** 2 <= 1
def box(cx, cy, cz, hx, hy, hz): return lambda x, y, z: abs(x - cx) <= hx and abs(y - cy) <= hy and abs(z - cz) <= hz
def octa(cx, cy, cz, r): return lambda x, y, z: abs(x - cx) + abs(y - cy) + abs(z - cz) <= r
def cyl_y(cx, cz, r, y0, y1): return lambda x, y, z: y0 <= y <= y1 and (x - cx) ** 2 + (z - cz) ** 2 <= r * r


def capsule(p0, p1, r, rz=None):
    rz = rz or r
    sz = r / rz
    ax, ay, az = p0
    bx, by, bz = p1
    dx, dy, dz = bx - ax, by - ay, (bz - az) * sz
    l2 = dx * dx + dy * dy + dz * dz or 1e-9

    def f(x, y, z):
        px, py, pz = x - ax, y - ay, (z - az) * sz
        t = max(0.0, min(1.0, (px * dx + py * dy + pz * dz) / l2))
        return (px - t * dx) ** 2 + (py - t * dy) ** 2 + (pz - t * dz) ** 2 <= r * r
    return f


def torus_y(cx, cy, cz, R, r):
    return lambda x, y, z: (math.hypot(x - cx, z - cz) - R) ** 2 + (y - cy) ** 2 <= r * r


def union(*fs): return lambda x, y, z: any(f(x, y, z) for f in fs)


def seg_dist(px, py, a, b):
    ax, ay = a; bx, by = b
    dx, dy = bx - ax, by - ay
    l2 = dx * dx + dy * dy or 1e-9
    t = max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / l2))
    return math.hypot(px - (ax + t * dx), py - (ay + t * dy))


def blade(y0, y1, hw_fn, ht_fn, curve=None, minht=0.6, power=0.9):
    """Flat blade with a ridged (beveled) cross-section."""
    def f(x, y, z):
        if y < y0 or y > y1: return False
        hw = hw_fn(y)
        if hw <= 0: return False
        xx = x - (curve(y) if curve else 0)
        if abs(xx) > hw: return False
        return abs(z) <= minht + ht_fn(y) * (1 - abs(xx) / hw) ** power
    return f


# ---------------------------------------------------------------- the sculpture
import numpy as np

RES = 1                      # grid cells per sculpt unit; 1 = chunky 0.5-unit blocks (use 2 for finer detail)
CELL = 0.5 / RES


class Sculpt:
    def __init__(self):
        self.vox = {}

    def add(self, inside, color):
        for X in range(GX[0] * RES, GX[1] * RES):
            x = (X + 0.5) / RES
            for Y in range(GY[0] * RES, GY[1] * RES):
                y = (Y + 0.5) / RES
                for Z in range(GZ[0] * RES, GZ[1] * RES):
                    z = (Z + 0.5) / RES
                    if inside(x, y, z):
                        c = color(x, y, z) if callable(color) else color
                        if c is None: continue
                        emissive = False
                        if len(c) == 2 and isinstance(c[1], bool): c, emissive = c
                        self.vox[(X, Y, Z)] = (tuple(c), emissive)

    def dots(self, pts, color, size=1):
        for (x, y, z) in pts:
            X, Y, Z = int(math.floor(x * RES)), int(math.floor(y * RES)), int(math.floor(z * RES))
            for dx in range(size):
                for dy in range(size):
                    for dz in range(size):
                        self.vox[(X + dx, Y + dy, Z + dz)] = (tuple(color), True)

    def shade(self, light=(-0.78, 0.07, 0.62)):
        L = np.array(light, float)
        L /= np.linalg.norm(L)
        x0, y0, z0 = GX[0] * RES - 6, GY[0] * RES - 6, GZ[0] * RES - 6
        dims = ((GX[1] - GX[0]) * RES + 12, (GY[1] - GY[0]) * RES + 12, (GZ[1] - GZ[0]) * RES + 12)
        occ_arr = np.zeros(dims, float)
        for (X, Y, Z) in self.vox: occ_arr[X - x0, Y - y0, Z - z0] = 1.0
        sigma = 1.1 * RES
        r = int(3 * sigma)
        k = np.exp(-np.arange(-r, r + 1) ** 2 / (2 * sigma ** 2)); k /= k.sum()
        blur = occ_arr
        for ax in range(3):
            blur = np.apply_along_axis(lambda v: np.convolve(v, k, mode='same'), ax, blur)
        gx, gy, gz = np.gradient(blur)
        occ = set(self.vox)
        out = {}
        for (X, Y, Z), (c, em) in self.vox.items():
            if em:
                out[(X, Y, Z)] = c
                continue
            if all((X + dx, Y + dy, Z + dz) in occ for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))):
                continue
            n = -np.array([gx[X - x0, Y - y0, Z - z0], gy[X - x0, Y - y0, Z - z0], gz[X - x0, Y - y0, Z - z0]])
            ln = np.linalg.norm(n)
            if ln < 1e-6:
                b = 0.85
            else:
                d = float(n @ L) / ln
                b = 0.50 + 0.62 * max(0.0, d) + 0.10 * min(0.0, d)
            col = scale(c, b)
            if b < 0.8: col = mixc(col, (10, 10, 40), (0.8 - b) * 0.35)
            out[(X, Y, Z)] = col
        self.occ = occ
        self.shaded = out
        return out

    # ---- export
    def to_model(self, tex_path, tex_ref, display, ymid=22):
        cols = {k: tuple(min(255, (v + 3) // 6 * 6) for v in c) for k, c in self.shaded.items()}
        occ = self.occ
        palette = {}
        for c in cols.values(): palette.setdefault(c, len(palette))
        N = int(math.ceil(math.sqrt(len(palette))))
        B = 4                                   # each colour is a 4x4 pixel block so mip-maps never bleed colours together
        SZ = N * B
        img = Image.new('RGBA', (SZ, SZ), (0, 0, 0, 0))
        for c, i in palette.items():
            bx, by = (i % N) * B, (i // N) * B
            for dx in range(B):
                for dy in range(B): img.putpixel((bx + dx, by + dy), c + (255,))
        img.save(tex_path)

        def exp(X, Y, Z):
            return {'east': (X + 1, Y, Z) not in occ, 'west': (X - 1, Y, Z) not in occ, 'up': (X, Y + 1, Z) not in occ,
                    'down': (X, Y - 1, Z) not in occ, 'south': (X, Y, Z + 1) not in occ, 'north': (X, Y, Z - 1) not in occ}

        ys = [k[1] for k in cols]
        ylo, yhi = min(ys), max(ys)
        runs = []
        for (X, Z) in sorted({(k[0], k[2]) for k in cols}):
            Y = ylo
            while Y <= yhi:
                if (X, Y, Z) not in cols:
                    Y += 1
                    continue
                c = cols[(X, Y, Z)]
                Y2 = Y
                faces = {k for k, v in exp(X, Y, Z).items() if v and k not in ('up', 'down')}
                while (X, Y2 + 1, Z) in cols and cols[(X, Y2 + 1, Z)] == c:
                    Y2 += 1
                    faces |= {k for k, v in exp(X, Y2, Z).items() if v and k not in ('up', 'down')}
                if exp(X, Y2, Z)['up']: faces.add('up')
                if exp(X, Y, Z)['down']: faces.add('down')
                runs.append([X, X, Y, Y2, Z, c, faces])
                Y = Y2 + 1
        runs.sort(key=lambda r: (r[2], r[3], r[4], r[5], r[0]))
        merged = []
        for r in runs:
            if merged:
                m = merged[-1]
                if m[2:6] == r[2:6] and m[1] + 1 == r[0]:
                    m[1] = r[1]; m[6] = m[6] | r[6]
                    continue
            merged.append(list(r))
        els = []
        for X0, X1, Y0, Y1, Z, c, faces in merged:
            if not faces: continue
            i = palette[c]
            px0, py0 = (i % N) * B + 1, (i // N) * B + 1
            uv = [round(px0 / SZ * 16, 4), round(py0 / SZ * 16, 4), round((px0 + 2) / SZ * 16, 4), round((py0 + 2) / SZ * 16, 4)]
            face = {"uv": uv, "texture": "#0"}
            els.append({
                "from": [round(8 + X0 * CELL, 4), round(8 + (Y0 - ymid * RES) * CELL, 4), round(8 + Z * CELL, 4)],
                "to": [round(8 + (X1 + 1) * CELL, 4), round(8 + (Y1 + 1 - ymid * RES) * CELL, 4), round(8 + (Z + 1) * CELL, 4)],
                "rotation": {"origin": [8, 8, 8], "axis": "z", "angle": -45},
                "faces": {f: face for f in sorted(faces)},
            })
        return {"textures": {"0": tex_ref, "particle": tex_ref}, "elements": els, "display": display, "gui_light": "front"}


HANDHELD = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4, 0.5], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4, 0.5], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "gui": {"rotation": [14, -32, 0], "translation": [0, 0, 0], "scale": [0.95, 0.95, 0.95]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
}


# ---------------------------------------------------------------- software preview (painter's algorithm)
def preview(models, path, textures, view=(-34, 20), scale_px=11, cols=4):
    yaw, pitch = math.radians(view[0]), math.radians(view[1])
    cy, sy, cp, sp = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch)
    from PIL import ImageDraw

    def rot_z(p, ang):
        a = math.radians(ang)
        x, y, z = p[0] - 8, p[1] - 8, p[2]
        return (x * math.cos(a) - y * math.sin(a) + 8, x * math.sin(a) + y * math.cos(a) + 8, z)

    def proj(p):
        x, y, z = p[0] - 8, p[1] - 8, p[2] - 8
        x1, z1 = x * cy + z * sy, -x * sy + z * cy
        y1, z2 = y * cp - z1 * sp, y * sp + z1 * cp
        return x1, y1, z2

    n = len(models)
    rows = (n + cols - 1) // cols
    cell = 16 * scale_px + 30
    sheet = Image.new('RGB', (cols * cell, rows * cell), (44, 44, 54))
    d = ImageDraw.Draw(sheet)
    for i, (m, tex) in enumerate(zip(models, textures)):
        ox, oy = (i % cols) * cell + cell / 2, (i // cols) * cell + cell / 2
        tp = tex.load()
        SZ = tex.size[0]
        quads = []
        for e in m["elements"]:
            f, t = e["from"], e["to"]
            ang = e.get("rotation", {}).get("angle", 0)
            for name, fc in e["faces"].items():
                u0, v0 = fc["uv"][:2]
                col = tp[min(SZ - 1, int(u0 / 16 * SZ + 0.5)), min(SZ - 1, int(v0 / 16 * SZ + 0.5))][:3]
                x0, y0, z0 = f; x1, y1, z1 = t
                pts, shade = {
                    'south': ([(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)], 1.0),
                    'north': ([(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)], 0.62),
                    'east': ([(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)], 0.8),
                    'west': ([(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)], 0.72),
                    'up': ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], 1.12),
                    'down': ([(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)], 0.55),
                }[name]
                pp = [proj(rot_z(p, ang)) for p in pts]
                quads.append((sum(p[2] for p in pp) / 4, pp, tuple(min(255, int(c * (0.55 + 0.45 * shade))) for c in col)))
        quads.sort(key=lambda a: a[0])
        for dep, pp, col in quads:
            d.polygon([(ox + p[0] * scale_px, oy - p[1] * scale_px) for p in pp], fill=col)
    sheet.save(path)
