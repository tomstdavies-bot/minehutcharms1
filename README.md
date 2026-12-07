# MinehutCharms (Paper 1.21.11)

## Build the jar (no Java needed locally)
1. Create a GitHub repo, upload this whole folder, push.
2. Actions tab -> "Build plugin" -> download the `MinehutCharms` artifact (MinehutCharms.jar).
   Or locally: `mvn package` (JDK 21) -> target/MinehutCharms.jar

## Resource pack
`python3 build_pack.py` (Pillow + numpy) builds out/CharmsResourcePack.zip:
- 43 animated 32x32 charms (12 frames each, shine sweep; rarer tiers add sparkles/auras). The demon and angel charms are traced from the reference screenshot.
- 8 hand-sculpted 3D weapons (voxel models with baked lighting) - see weapons3d.py / shapes3d.py.
Host the zip at a DIRECT download link and put the link in plugins/MinehutCharms/config.yml (resource-pack.url).
Leave sha1 empty unless you want Minecraft to verify the file (SHA-1 of the zip).

## How it plays
- Charms: hold one and press F (moves it to the offhand = equipped). F = ability 1, Shift+F = ability 2.
- Weapons: hold in main hand, right click for the ability.
- Admin: /charm list, /charm give <player> <id|all> [--force], /charm reset <id>, /weapon list, /weapon give <player> <id|all>
- Players: /ally add|remove|list <player>
