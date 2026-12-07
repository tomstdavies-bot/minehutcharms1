"""Builds out/CharmsResourcePack.zip: 43 animated 32x charms + 8 hand-sculpted 3D weapons.
Run:  python3 build_pack.py     (needs Pillow + numpy)"""
import json, os, shutil, zipfile, hashlib
from PIL import Image
import charms32, weapons3d

ROOT = 'pack'
shutil.rmtree(ROOT, ignore_errors=True)
for sub in ('textures/item', 'models/item', ), :
    pass
for d in ('textures/item', 'models/item', 'items'):
    os.makedirs(f'{ROOT}/assets/charms/{d}', exist_ok=True)

json.dump({"pack": {"min_format": [75, 0], "max_format": 75,
                    "description": "Minehut Charms - animated 32x charms and 3D weapons"}},
          open(f'{ROOT}/pack.mcmeta', 'w'), indent=2)

def item_def(i):
    json.dump({"model": {"type": "minecraft:model", "model": f"charms:item/{i}"}}, open(f'{ROOT}/assets/charms/items/{i}.json', 'w'))

# ---- charms: animated strips, flat generated model (Minecraft extrudes it for us)
strips = charms32.all_strips()
for cid, st in strips.items():
    st.save(f'{ROOT}/assets/charms/textures/item/{cid}.png')
    json.dump({"animation": {"frametime": 3, "interpolate": False}}, open(f'{ROOT}/assets/charms/textures/item/{cid}.png.mcmeta', 'w'))
    json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"charms:item/{cid}"}},
              open(f'{ROOT}/assets/charms/models/item/{cid}.json', 'w'))
    item_def(cid)

# ---- weapons: real 3D models
models, texs = weapons3d.build_all(ROOT)
for wid in weapons3d.WEAPONS: item_def(wid)

# ---- zip + checksums
os.makedirs('out', exist_ok=True)
zp = 'out/CharmsResourcePack.zip'
with zipfile.ZipFile(zp, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
    z.write(f'{ROOT}/pack.mcmeta', 'pack.mcmeta')
    for d, _, fs in os.walk(ROOT):
        for f in sorted(fs):
            full = os.path.join(d, f)
            rel = os.path.relpath(full, ROOT)
            if rel != 'pack.mcmeta': z.write(full, rel)
data = open(zp, 'rb').read()
print("size KB", len(data) // 1024)
print("sha1  ", hashlib.sha1(data).hexdigest())
print("sha256", hashlib.sha256(data).hexdigest())

# ---- previews
ids = list(strips)
S, cols = 6, 9
rows = (len(ids) + cols - 1) // cols
for fi, name in ((0, 'a'), (3, 'b'), (9, 'c')):
    sheet = Image.new('RGBA', (cols * 32 * S, rows * 32 * S), (70, 72, 66, 255))
    for i, cid in enumerate(ids):
        fr = strips[cid].crop((0, fi * 32, 32, fi * 32 + 32)).resize((32 * S, 32 * S), Image.NEAREST)
        sheet.alpha_composite(fr, ((i % cols) * 32 * S, (i // cols) * 32 * S))
    sheet.save(f'out/charms_32x_frame_{name}.png')
weapons3d.preview(models, 'out/weapons_3d_preview.png', texs, view=(-38, 18), scale_px=12)
# animated preview of a few charms
frames = []
pick = ['angel', 'demon', 'clock', 'firebird', 'wither', 'invis', 'aurora', 'magma', 'void']
for f in range(12):
    sheet = Image.new('RGBA', (9 * 32 * 5, 32 * 5), (70, 72, 66, 255))
    for i, cid in enumerate(pick):
        fr = strips[cid].crop((0, f * 32, 32, f * 32 + 32)).resize((160, 160), Image.NEAREST)
        sheet.alpha_composite(fr, (i * 160, 0))
    frames.append(sheet.convert('P', palette=Image.ADAPTIVE))
frames[0].save('out/charms_animated_preview.gif', save_all=True, append_images=frames[1:], duration=300, loop=0, disposal=2)
