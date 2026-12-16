#!/usr/bin/env python3
"""Imports the original Iron Chests 3.4.2.28 textures (by cpw) into the mod.

The source is the modpack copy under .reference/ (git-ignored, only in the main
checkout). Python 3 standard library only (zlib + struct, no PIL).

What it writes, under src/main/resources/assets/good-old-times/textures/:
- entity/chest/<material>.png: the chest skins. The 1.2.5 chest model and the
  26.4 ChestModel use the same 64 x 64 layout and box offsets, but 26.4 draws
  the chest upright: per box, the top and bottom regions swap places (flipped
  vertically), the front and back regions swap places, and every side region
  is turned 180 degrees. The same conversion turns the game's own 1.2.5
  item/chest.png into the 26.4 entity/chest/normal.png pixel for pixel.
- gui/container/<chest>.png: the screens, unchanged (same size and layout; the
  crystal chest uses the diamond screen, as in the original).
- item/<upgrade>.png: the six upgrade icons, cut from item_textures.png (16 x 16
  cells, one per upgrade in the original's order).

Usage (from any folder):
    python3 -I tools/import-original-textures.py          write the files
    python3 -I tools/import-original-textures.py --check  exit 1 if a committed
                                                          file differs or is missing
    --reference <dir>  the clone's .reference/ folder (default: found from git)
Without the reference folder (CI), --check says so and exits 0.
"""

import argparse
import struct
import subprocess
import sys
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TEXTURES_DIR = ROOT / "src/main/resources/assets/good-old-times/textures"
SPRITES = "ftb-retro/decompiled-named/mod_ironchests-client-3.4.2.28/cpw/mods/ironchest/sprites"

CHEST_SKINS = {"iron": "ironchest.png", "gold": "goldchest.png", "diamond": "diamondchest.png",
               "silver": "silverchest.png", "crystal": "crystalchest.png"}
SCREENS = {"iron_chest": "ironcontainer.png", "gold_chest": "goldcontainer.png",
           "diamond_chest": "diamondcontainer.png", "silver_chest": "silvercontainer.png"}
# icon index in item_textures.png = the original ChestChangerType ordinal
UPGRADES = ["iron_to_gold", "gold_to_diamond", "copper_to_silver", "silver_to_gold",
            "copper_to_iron", "diamond_to_crystal"]

# chest model boxes (u, v, width, height, depth): lid, bottom, lock
BOXES = [(0, 0, 14, 5, 14), (0, 19, 14, 10, 14), (0, 0, 2, 4, 1)]
# 1.2.5 region -> (26.4 region, transform); regions named by position in the unwrap
REGION_MAP = {"top_left": ("top_right", "flip"), "top_right": ("top_left", "flip"),
              "side_1": ("side_1", "turn"), "side_2": ("side_4", "turn"),
              "side_3": ("side_3", "turn"), "side_4": ("side_2", "turn")}


def regions(u, v, w, h, d):
    return {"top_left": (u + d, v, w, d), "top_right": (u + d + w, v, w, d),
            "side_1": (u, v + d, d, h), "side_2": (u + d, v + d, w, h),
            "side_3": (u + d + w, v + d, d, h), "side_4": (u + 2 * d + w, v + d, w, h)}


# ---------------------------------------------------------------- PNG


def read_png(path):
    data = path.read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError(f"not a PNG: {path}")
    pos, idat, palette, alpha = 8, b"", None, None
    while pos < len(data):
        (length,) = struct.unpack(">I", data[pos:pos + 4])
        kind, body = data[pos + 4:pos + 8], data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if kind == b"IHDR":
            width, height, depth, color, _, _, interlace = struct.unpack(">IIBBBBB", body)
        elif kind == b"PLTE":
            palette = [tuple(body[i:i + 3]) for i in range(0, len(body), 3)]
        elif kind == b"tRNS":
            alpha = body
        elif kind == b"IDAT":
            idat += body
    if depth != 8 or interlace != 0:
        raise ValueError(f"unsupported PNG (depth {depth}, interlace {interlace}): {path}")
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[color]
    raw, stride = zlib.decompress(idat), width * channels
    pixels, previous, p = [], bytearray(stride), 0
    for _ in range(height):
        kind, line = raw[p], bytearray(raw[p + 1:p + 1 + stride])
        p += 1 + stride
        for x in range(stride):
            left = line[x - channels] if x >= channels else 0
            up = previous[x]
            corner = previous[x - channels] if x >= channels else 0
            if kind == 1:
                line[x] = (line[x] + left) & 255
            elif kind == 2:
                line[x] = (line[x] + up) & 255
            elif kind == 3:
                line[x] = (line[x] + ((left + up) >> 1)) & 255
            elif kind == 4:
                pa, pb, pc = abs(up - corner), abs(left - corner), abs(left + up - 2 * corner)
                pred = left if pa <= pb and pa <= pc else (up if pb <= pc else corner)
                line[x] = (line[x] + pred) & 255
        row = []
        for x in range(width):
            v = line[x * channels:(x + 1) * channels]
            if color == 6:
                row.append(tuple(v))
            elif color == 2:
                row.append((*v, 255))
            elif color == 3:
                a = alpha[v[0]] if alpha and v[0] < len(alpha) else 255
                row.append((*palette[v[0]], a))
            elif color == 0:
                row.append((v[0], v[0], v[0], 255))
            else:
                row.append((v[0], v[0], v[0], v[1]))
        pixels.append(row)
        previous = line
    return pixels


def to_png(pixels):
    height, width = len(pixels), len(pixels[0])
    raw = b"".join(b"\x00" + bytes(c for px in row for c in px) for row in pixels)

    def chunk(kind, body):
        return struct.pack(">I", len(body)) + kind + body + struct.pack(">I", zlib.crc32(kind + body) & 0xFFFFFFFF)

    return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
            + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


# ---------------------------------------------------------------- conversions


def chest_skin(pixels):
    """1.2.5 chest skin -> 26.4 ChestModel skin (see the module docstring)."""
    out = [[(0, 0, 0, 0)] * 64 for _ in range(64)]
    for box in BOXES:
        rects = regions(*box)
        for old, (new, transform) in REGION_MAP.items():
            x0, y0, w, h = rects[old]
            x1, y1, _, _ = rects[new]
            for j in range(h):
                for i in range(w):
                    si = i if transform == "flip" else w - 1 - i
                    out[y1 + j][x1 + i] = pixels[y0 + h - 1 - j][x0 + si]
    return out


def icon(sheet, index):
    x0, y0 = (index % 16) * 16, (index // 16) * 16
    return [row[x0:x0 + 16] for row in sheet[y0:y0 + 16]]


def build(sprites):
    files = {}
    for material, name in CHEST_SKINS.items():
        files[f"entity/chest/{material}.png"] = to_png(chest_skin(read_png(sprites / name)))
    for screen, name in SCREENS.items():
        files[f"gui/container/{screen}.png"] = to_png(read_png(sprites / name))
    sheet = read_png(sprites / "item_textures.png")
    for index, upgrade in enumerate(UPGRADES):
        files[f"item/{upgrade}_chest_upgrade.png"] = to_png(icon(sheet, index))
    return files


def default_reference():
    """The main checkout's .reference/ (a worktree has none of its own)."""
    common = subprocess.run(["git", "-C", str(ROOT), "rev-parse", "--path-format=absolute", "--git-common-dir"],
                            capture_output=True, text=True, check=False).stdout.strip()
    base = Path(common).parent if common else ROOT
    return base / ".reference"


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="compare with the committed files instead of writing")
    parser.add_argument("--reference", type=Path, help="the .reference/ folder of the main checkout")
    args = parser.parse_args(argv)

    sprites = (args.reference or default_reference()) / SPRITES
    if not sprites.is_dir():
        print(f"original sprites not found: {sprites}", file=sys.stderr)
        return 0 if args.check else 1

    stale = []
    for relative, data in build(sprites).items():
        path = TEXTURES_DIR / relative
        if args.check:
            if not path.is_file() or path.read_bytes() != data:
                stale.append(relative)
            continue
        path.parent.mkdir(parents=True, exist_ok=True)
        if not path.is_file() or path.read_bytes() != data:
            path.write_bytes(data)
            print(f"wrote {path.relative_to(ROOT)}")

    if args.check:
        for relative in stale:
            print(f"differs: {relative}", file=sys.stderr)
        if stale:
            print("run: python3 -I tools/import-original-textures.py", file=sys.stderr)
            return 1
        print("original textures OK: 15")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
