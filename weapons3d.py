"""Eight hand-sculpted 3D weapons (voxel art, baked lighting). Coordinates are voxels: x = across, y = along the weapon, z = depth."""
import math, random
from shapes3d import *

C = lambda r, g, b: (r, g, b)


def lerp_fn(y0, y1, v0, v1):
    return lambda y: v0 + (v1 - v0) * max(0.0, min(1.0, (y - y0) / (y1 - y0)))


# ======================================================================= ANGEL SWORD
def angel_sword():
    S = Sculpt()
    WHITE, SILV, GOLD, GOLDD, GLOW = C(246, 248, 255), C(196, 210, 236), C(238, 188, 56), C(168, 116, 28), C(150, 215, 255)
    hw = lambda y: 4.0 if y <= 33 else max(0.0, 4.0 * (42.5 - y) / 9.5)
    S.add(blade(15, 42, hw, lambda y: 1.5),
          lambda x, y, z: (C(255, 228, 140) if abs(x) > hw(y) - 0.95 else (GLOW if abs(x) < 0.9 and 18 < y < 35 else WHITE)))
    S.add(box(0, 13, 0, 6.6, 1.4, 1.7), lambda x, y, z: GOLD if y > 12.5 else GOLDD)
    S.add(sphere(0, 13, 1.6, 2.1), (C(70, 175, 255), True))
    # wings: feathers fan out and sweep backwards in depth
    for side in (-1, 1):
        for k in range(6):
            a = math.radians(4 + k * 14)
            L = 13.5 - k * 1.5
            p0 = (side * (2.6 + 0.3 * k), 11.6 + k * 0.95, -0.6)
            p1 = (p0[0] + side * L * math.cos(a), p0[1] + L * math.sin(a), -1.6 - 0.25 * k)
            tint = mixc(WHITE, SILV, 0.12 * k)
            S.add(capsule(p0, p1, 1.35, 0.9), (lambda t: lambda x, y, z: C(255, 232, 150) if k == 5 and y > p0[1] + 1 else t)(tint))
    S.add(cyl_y(0, 0, 1.25, 3, 11.5), lambda x, y, z: GOLD if int(y) // 2 % 2 == 0 else WHITE)
    S.add(sphere(0, 1.7, 0, 2.5), GOLD)
    S.add(sphere(0, 1.7, 2.1, 1.0), (C(80, 180, 255), True))
    S.add(torus_y(0, 20, 0, 5.6, 0.75), (C(255, 236, 140), True))   # halo
    rng = random.Random(3)
    S.dots([(rng.uniform(-8, 8), rng.uniform(19, 41), rng.choice((-1, 1)) * rng.uniform(3, 6)) for _ in range(14)], C(255, 255, 255))
    return S


# ======================================================================= DEMON SWORD
def demon_sword():
    S = Sculpt()
    OBS, CRIM, RED, IRON = C(30, 14, 26), C(158, 30, 44), C(255, 72, 50), C(58, 48, 62)

    def hw(y):
        base = 5.0 if y <= 31 else max(0.0, 5.0 * (42.5 - y) / 11.5)
        return base

    def teeth(x, y, z):
        return x > 0 and 18 < y < 33 and (y % 4) < 1.6

    S.add(lambda x, y, z: blade(14, 42, lambda yy: hw(yy) + (0.95 if (x > 0 and 18 < yy < 33 and (yy % 4) < 1.6) else 0), lambda yy: 2.3)(x, y, z),
          lambda x, y, z: (RED, True) if abs(x) < 0.95 and 17 < y < 38 else (C(70, 14, 28) if abs(x) > hw(y) - 1.0 else CRIM))
    S.add(box(0, 12.6, 0, 7.2, 1.4, 2.1), IRON)
    for side in (-1, 1):
        S.add(capsule((side * 6.5, 12.6, 0), (side * 9.6, 18.5, 3.2), 1.3), lambda x, y, z: CRIM if y < 17 else RED)
        S.add(capsule((side * 9.6, 18.5, 3.2), (side * 8.4, 23, 6.2), 1.0), RED)
        S.add(capsule((side * 6.2, 12.2, 0), (side * 8.2, 8.5, -1.2), 1.0), IRON)
    S.add(cyl_y(0, 0, 1.25, 3.5, 11.5), lambda x, y, z: RED if int(y) % 3 == 0 else OBS)
    S.add(sphere(0, 2.2, 0, 2.4), IRON)
    for dx, dy in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        S.add(capsule((0, 2.2, 0), (dx * 3.8, 2.2 + dy * 3.0, 0), 0.8), IRON)
    S.add(sphere(0, 2.2, 2.2, 1.0), (RED, True))
    rng = random.Random(7)
    S.dots([(rng.uniform(-9, 9), rng.uniform(14, 43), rng.uniform(-4, 4)) for _ in range(22)], C(255, 150, 40))
    return S


# ======================================================================= SHADOW REAPER (scythe)
def shadow_reaper():
    S = Sculpt()
    WOOD, VIO, CYAN, DARK = C(52, 30, 80), C(150, 112, 255), C(120, 236, 255), C(44, 24, 88)
    S.add(cyl_y(0, 0, 1.05, 0, 38.5), lambda x, y, z: scale(WOOD, 0.8) if y < 12 and int(y) % 3 == 0 else WOOD)
    for h in (10, 21, 30):
        S.add(cyl_y(0, 0, 1.55, h, h + 1.4), (VIO, True))
    C1, R1, C2, R2 = (-8.5, 31.0), 12.8, (-5.6, 28.0), 9.9

    def crescent(x, y, z):
        r1 = math.hypot(x - C1[0], y - C1[1])
        r2 = math.hypot(x - C2[0], y - C2[1])
        if r1 > R1 or r2 < R2 or x > 1.6 or y < 17: return False
        d_out = R1 - r1
        return abs(z) <= 0.7 + 0.8 * min(d_out, 3.0)

    def ccol(x, y, z):
        r1 = math.hypot(x - C1[0], y - C1[1]); r2 = math.hypot(x - C2[0], y - C2[1])
        if r2 - R2 < 1.0: return (CYAN, True)
        if R1 - r1 < 1.0: return VIO
        return mixc(DARK, VIO, max(0.0, min(1.0, (r1 - 5) / 8)))
    S.add(crescent, ccol)
    for ang in (20, 55, 90, 125):
        a = math.radians(ang)
        p0 = (C1[0] + (R1 - 0.5) * math.cos(a), C1[1] + (R1 - 0.5) * math.sin(a), 0)
        p1 = (C1[0] + (R1 + 3.0) * math.cos(a), C1[1] + (R1 + 3.0) * math.sin(a), 0)
        S.add(capsule(p0, p1, 0.9, 0.9), VIO)
    S.add(sphere(0, 2.0, 0, 2.2), C(206, 196, 226))
    S.add(sphere(-0.9, 2.3, 1.9, 0.6), C(20, 10, 40)); S.add(sphere(0.9, 2.3, 1.9, 0.6), C(20, 10, 40))
    rng = random.Random(11)
    S.dots([(rng.uniform(-17, -5), rng.uniform(13, 27), rng.uniform(-3, 3)) for _ in range(20)], C(170, 130, 255))
    S.dots([(rng.uniform(-17, -5), rng.uniform(13, 27), rng.uniform(-3, 3)) for _ in range(8)], C(130, 240, 255))
    return S


# ======================================================================= CELESTIAL STAFF
def celestial_staff():
    S = Sculpt()
    GOLD, GOLDL, WHITE, SKY = C(232, 180, 52), C(255, 232, 150), C(250, 250, 255), C(150, 212, 255)

    def shaft_col(x, y, z):
        a = math.atan2(z, x)
        return WHITE if ((a / (2 * math.pi) * 3 + y / 6.0) % 1.0) < 0.33 else GOLD
    S.add(cyl_y(0, 0, 1.0, 2, 30), shaft_col)
    for h in (8, 17, 26):
        S.add(cyl_y(0, 0, 1.6, h, h + 1.3), GOLDL)
        S.add(sphere(0, h + 0.6, 1.5, 0.8), (SKY, True))
    S.add(lambda x, y, z: 0 <= y < 3.5 and (x * x + z * z) <= ((y + 0.5) * 0.55) ** 2 + 0.2, GOLD)
    S.add(sphere(0, 4.4, 0, 1.3), (SKY, True))
    cx, cy = 0.0, 35.5

    def cradle(x, y, z):
        r = math.hypot(x - cx, y - cy)
        return 5.4 <= r <= 7.4 and y <= cy + 4.5 and abs(z) <= 1.25
    S.add(cradle, lambda x, y, z: GOLDL if y > cy + 1 else GOLD)
    for side in (-1, 1):
        S.add(capsule((side * 6.4, cy + 2, 0), (side * 6.6, 42, 0), 0.95), GOLDL)
        S.add(capsule((side * 4.8, 31, 0), (side * 9.5, 25.5, -2.2), 1.0, 0.7), WHITE)
        S.add(capsule((side * 4.0, 29.8, 0), (side * 7.6, 23, -2.5), 0.9, 0.7), WHITE)
    S.add(sphere(cx, cy, 0, 3.9), lambda x, y, z: (mixc(C(255, 255, 255), SKY, min(1.0, math.dist((x, y, z), (cx, cy, 0)) / 3.9)), True))
    for (p0, p1) in (((0, 39.5, 0), (0, 44.5, 0)), ((4, 35.5, 0), (8.6, 35.5, 0)), ((-4, 35.5, 0), (-8.6, 35.5, 0)),
                     ((0, 35.5, 4), (0, 35.5, 7.5)), ((0, 35.5, -4), (0, 35.5, -7.5))):
        S.add(capsule(p0, p1, 0.55), (C(255, 250, 200), True))
    for (x, y, z) in ((9, 40, 3), (-9, 31, -3), (8, 29, 4), (-8.5, 41, -2)):
        S.add(octa(x, y, z, 1.7), (GOLDL, True))
    return S


# ======================================================================= POSEIDON'S TRIDENT
def poseidons_trident():
    S = Sculpt()
    GOLD, AQ, AQD, FOAM, TEAL = C(232, 180, 52), C(70, 196, 230), C(26, 112, 172), C(214, 250, 255), C(40, 176, 170)
    S.add(cyl_y(0, 0, 1.2, 1, 30), lambda x, y, z: GOLD if (int(y) in (6, 7, 21, 22)) else (TEAL if int((y + 2 * math.sin(math.atan2(z, x) * 2)) / 3) % 2 == 0 else AQD))
    for h in (6, 21):
        S.add(cyl_y(0, 0, 1.55, h, h + 1.3), GOLD)
    S.add(sphere(0, 1.6, 0, 2.0), GOLD); S.add(sphere(0, 1.6, 1.8, 0.9), (C(80, 220, 255), True))

    def cup(x, y, z):
        r = math.hypot(x, y - 33.0)
        return 5.0 <= r <= 7.6 and y <= 31.8 and abs(z) <= 1.7
    S.add(cup, lambda x, y, z: C(255, 226, 140) if y > 29 else GOLD)
    S.add(sphere(0, 26.2, 0, 2.2), GOLD)

    def spear(cx, y0, y1, w):
        def f(x, y, z):
            if y < y0 or y > y1: return False
            hw = w * (1 - (y - y0) / (y1 - y0)) ** 0.8 if y > y0 + 2 else w * 0.55
            return abs(x - cx) <= hw and abs(z) <= 0.75 + 0.5 * (1 - abs(x - cx) / max(hw, 0.01))
        return f
    S.add(capsule((0, 27, 0), (0, 36, 0), 1.25), AQ)
    S.add(spear(0, 35.5, 45.5, 3.1), lambda x, y, z: FOAM if abs(x) < 0.7 else AQ)
    for side in (-1, 1):
        S.add(capsule((side * 6.7, 31, 0), (side * 6.7, 39, 0), 1.2), AQ)
        S.add(spear(side * 6.7, 38, 44.5, 2.4), lambda x, y, z: FOAM if abs(x - (6.7 if x > 0 else -6.7)) < 0.6 else AQ)
    rng = random.Random(5)
    S.dots([(rng.uniform(-9, 9), rng.uniform(8, 42), rng.choice((-1, 1)) * rng.uniform(2.5, 5)) for _ in range(18)], C(190, 245, 255))
    return S


# ======================================================================= FLAME BASHER (war-hammer)
def flame_basher():
    S = Sculpt()
    IRON, IRONL, LAVA, LAVAY, WOOD, RED = C(48, 44, 52), C(96, 88, 104), C(255, 120, 24), C(255, 224, 96), C(78, 46, 30), C(158, 34, 20)
    S.add(cyl_y(0, 0, 1.3, 2, 24), lambda x, y, z: RED if int(y) % 4 == 0 else WOOD)
    S.add(sphere(0, 1.8, 0, 2.7), IRON); S.add(sphere(0, 1.8, 2.3, 1.1), (LAVA, True))
    S.add(cyl_y(0, 0, 2.3, 22, 24.5), IRONL)

    def head(x, y, z):
        if abs(x) > 8.2 or abs(y - 32) > 8.2 or abs(z) > 5.2: return False
        if abs(x) > 6.2 and abs(y - 32) > 6.2: return False
        return True

    def hcol(x, y, z):
        if abs(x) > 6.9 or abs(y - 32) > 6.9: return IRONL
        v = math.sin(x * 0.95 + y * 0.35) + math.sin(y * 0.8 - x * 0.3) + 0.35 * math.sin(x * 2.1 + y * 1.7)
        if v > 1.35: return (LAVAY, True)
        if v > 0.8: return (LAVA, True)
        if v > 0.45: return C(120, 40, 24)
        return IRON
    S.add(head, hcol)
    for sx in (-4.2, 4.2):
        S.add(capsule((sx, 39.5, 0), (sx, 44.5, 0), 1.15), lambda x, y, z: (LAVA, True) if y > 43 else IRONL)
    for sy in (-1, 1):
        S.add(capsule((8.2, 32 + sy * 3, 0), (12.5, 32 + sy * 3, 0), 1.2), lambda x, y, z: (LAVA, True) if x > 11.5 else IRONL)
        S.add(capsule((-8.2, 32 + sy * 3, 0), (-12.5, 32 + sy * 3, 0), 1.2), lambda x, y, z: (LAVA, True) if x < -11.5 else IRONL)
    rng = random.Random(9)
    S.dots([(rng.uniform(-12, 12), rng.uniform(24, 45), rng.uniform(-6, 6)) for _ in range(30)], C(255, 150, 40))
    return S


# ======================================================================= LIGHTNING KATANA
def lightning_katana():
    S = Sculpt()
    STEEL, EDGE, BOLT, PUR, GOLD = C(200, 222, 244), C(240, 250, 255), C(255, 236, 90), C(74, 38, 124), C(228, 176, 50)
    curve = lambda y: 0.0042 * (y - 13) ** 2
    hw = lambda y: 1.8 if y <= 37 else max(0.0, 1.8 * (43.5 - y) / 6.5)

    def bcol(x, y, z):
        xx = x - curve(y)
        zig = 0.85 * (abs(((y / 3.0) % 2.0) - 1.0) * 2 - 1)
        if 14 < y < 40 and abs(xx - zig * 0.7) < 0.5: return (BOLT, True)
        if xx > hw(y) - 0.7: return EDGE
        return STEEL
    S.add(blade(13, 43.5, hw, lambda y: 1.2, curve=curve, minht=0.55), bcol)
    S.add(cyl_y(0, 0, 3.9, 11.4, 13.0), lambda x, y, z: C(150, 104, 24) if math.hypot(x, z) > 3.0 else GOLD)
    for ang in (0, 90, 180, 270):
        a = math.radians(ang)
        S.add(sphere(3.2 * math.cos(a), 12.2, 3.2 * math.sin(a), 0.75), (BOLT, True))
    S.add(cyl_y(0, 0, 1.7, 13, 14.8), GOLD)

    def wrap(x, y, z):
        a = math.atan2(z, x)
        return C(215, 190, 255) if (int(a / math.pi * 3) + int(y / 1.6)) % 2 == 0 and abs(math.sin(a * 3)) < 0.4 else (PUR if (int(a / math.pi * 3) + int(y / 1.6)) % 2 == 0 else C(34, 18, 60))
    S.add(cyl_y(0, 0, 1.3, 2, 11.4), wrap)
    S.add(sphere(0, 1.2, 0, 1.9), GOLD)
    rng = random.Random(21)
    for k in range(4):
        x, y, z = rng.uniform(-3, 3), rng.uniform(16, 38), rng.choice((-1, 1)) * 2.5
        pts = []
        for s in range(9):
            pts.append((x, y, z)); x += rng.uniform(-1.3, 1.3); y += rng.uniform(0.2, 1.6); z += rng.uniform(-0.6, 0.6)
        S.dots(pts, C(255, 240, 120))
    return S


# ======================================================================= OBSIDIAN GREATSWORD
def obsidian_greatsword():
    S = Sculpt()
    OBS, OBSL, MAG, MAGL, PUR = C(22, 14, 34), C(62, 38, 98), C(212, 72, 250), C(255, 176, 255), C(126, 62, 196)
    cracks = [[(-3.5, 18), (-1, 22), (-2.5, 27), (1.5, 31), (0.5, 36)], [(2.8, 17), (1.4, 21), (3.2, 25)], [(-3.2, 29), (-2.2, 33), (-3.4, 37)]]

    def hw(y):
        return 5.3 if y <= 35 else max(0.0, 5.3 * (43.5 - y) / 8.5)

    def inside(x, y, z):
        if y < 15 or y > 43.5: return False
        h = hw(y)
        if x > 0 and y > 36: h = max(0.0, 5.3 * (42 - y) / 6.0)
        if abs(x) > h: return False
        return abs(z) <= 0.8 + 2.4 * (1 - abs(x) / max(h, 0.01)) ** 0.9

    def col(x, y, z):
        d = min(seg_dist(x, y, c[i], c[i + 1]) for c in cracks for i in range(len(c) - 1))
        if d < 0.35: return (MAGL, True)
        if d < 0.75: return (MAG, True)
        if abs(x) > hw(y) - 1.0: return OBSL
        return OBS
    S.add(inside, col)
    S.add(box(0, 13, 0, 9.4, 2.1, 3.3), lambda x, y, z: OBSL if abs(x) > 7 else OBS)
    S.add(sphere(0, 13, 3.2, 1.9), (MAG, True))
    for side in (-1, 1):
        S.add(octa(side * 10.4, 13, 0, 2.7), lambda x, y, z: MAGL if y > 13 else PUR)
        S.add(capsule((side * 8, 15, 0), (side * 10.6, 20, 0), 1.0), PUR)
        S.add(octa(side * 5.5, 20, side * 0 + 3, 1.9), PUR)
        S.add(octa(side * -5.5, 22, -3, 1.9), PUR)
    S.add(cyl_y(0, 0, 1.45, 3.2, 11), lambda x, y, z: (PUR, True) if int(y) % 3 == 0 else OBS)
    S.add(octa(0, 1.6, 0, 3.6), lambda x, y, z: MAG)
    return S


WEAPONS = {
    "angel_sword": angel_sword, "demon_sword": demon_sword, "shadow_reaper": shadow_reaper,
    "celestial_staff": celestial_staff, "poseidons_trident": poseidons_trident, "flame_basher": flame_basher,
    "lightning_katana": lightning_katana, "obsidian_greatsword": obsidian_greatsword,
}


def build_all(outdir):
    import os, json
    models, texs = [], []
    for wid, fn in WEAPONS.items():
        S = fn()
        S.shade()
        tp = f'{outdir}/assets/charms/textures/item/{wid}.png'
        m = S.to_model(tp, f"charms:item/{wid}", HANDHELD)
        json.dump(m, open(f'{outdir}/assets/charms/models/item/{wid}.json', 'w'), separators=(',', ':'))
        print(wid, len(S.vox), 'voxels', len(m['elements']), 'boxes')
        models.append(m)
        texs.append(Image.open(tp).convert('RGBA'))
    return models, texs


if __name__ == '__main__':
    import os
    d = 'wtest'
    for sub in ('textures', 'models'):
        os.makedirs(f'{d}/assets/charms/{sub}/item', exist_ok=True)
    models, texs = build_all(d)
    preview(models, 'out/weapons3d_a.png', texs, view=(0, 0), scale_px=9)
    preview(models, 'out/weapons3d_b.png', texs, view=(-38, 18), scale_px=9)
