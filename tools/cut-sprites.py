#!/usr/bin/env python3
"""Copies the original mods' sprites into the project's textures folder.

The owner's rule (docs/modpack/README.md, rule for the original material): the
original sprites are reused, adapted only as the 26.4 format needs. A 1.2.5
atlas (256 x 256, a 16 x 16 grid of tiles, index = row * 16 + column) is cut
into one PNG per block face, item or icon; a whole file is copied byte for byte.
Each tile index comes from the original code that names it, never from the
picture. Python 3 standard library only (zipfile + zlib + struct, no PIL).

Usage (from the repository root, or any folder):
    python3 -I tools/cut-sprites.py --reference <dir>          write every sprite
    python3 -I tools/cut-sprites.py --reference <dir> --check  cut in memory; exit 1
                                                               if a committed file
                                                               differs or is missing

<dir> holds original/mods/ with the mod archives (default <repo>/.reference/ftb-retro;
an agent worktree has none, so pass the main checkout's folder).

To add a sprite: one row in SPRITES, destination path relative to the textures
folder -> (archive, entry inside it, WHOLE or a tile index).
"""

import argparse
import struct
import sys
import zipfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TEXTURES_DIR = ROOT / "src/main/resources/assets/good-old-times/textures"
DEFAULT_REFERENCE = ROOT / ".reference/ftb-retro"

WHOLE = "whole"

# Archives, relative to <reference>/original/mods/.
BC_CORE = "buildcraft-client-A-core-3.1.5.zip"
IC2 = "industrialcraft-2-client_1.95b.jar"

# Entries inside the archives.
_BC = "net/minecraft/src/buildcraft/"
BC_BLOCKS = (BC_CORE, _BC + "core/gui/block_textures.png")
BC_ITEMS = (BC_CORE, _BC + "core/gui/item_textures.png")
BC_TRIGGERS = (BC_CORE, _BC + "core/gui/trigger_textures.png")


def _whole(archive, entry):
    return (archive, entry, WHOLE)


def _tile(source, index):
    return (source[0], source[1], index)


SPRITES = {
    # Marks: BlockMarker's sprite; BlockPathMarker's plain and lit sprites (lit while it shows its path).
    "block/land_mark.png": _tile(BC_BLOCKS, 57),
    "block/path_mark.png": _tile(BC_BLOCKS, 58),
    "block/path_mark_active.png": _tile(BC_BLOCKS, 59),
    # Filler (BlockFiller): sides; top and bottom off while idle, on while working.
    "block/filler_side.png": _tile(BC_BLOCKS, 66),
    "block/filler_top.png": _tile(BC_BLOCKS, 65),
    "block/filler_bottom.png": _tile(BC_BLOCKS, 65),
    "block/filler_top_active.png": _tile(BC_BLOCKS, 64),
    "block/filler_bottom_active.png": _tile(BC_BLOCKS, 64),
    # Builder (BlockBuilder).
    "block/builder_top.png": _tile(BC_BLOCKS, 54),
    "block/builder_front.png": _tile(BC_BLOCKS, 55),
    "block/builder_side.png": _tile(BC_BLOCKS, 53),
    # Architect table (BlockArchitect): the top it draws, its front and its sides.
    "block/architect_table_top.png": _tile(BC_BLOCKS, 51),
    "block/architect_table_front.png": _tile(BC_BLOCKS, 52),
    "block/architect_table_side.png": _tile(BC_BLOCKS, 48),
    # Blueprint library (BlockBlueprintLibrary): top and bottom share one tile.
    "block/blueprint_library_top.png": _tile(BC_BLOCKS, 53),
    "block/blueprint_library_side.png": _tile(BC_BLOCKS, 56),
    # Template and blueprint items (ItemBptTemplate, ItemBptBluePrint): blank and written.
    "item/template.png": _tile(BC_ITEMS, 80),
    "item/template_used.png": _tile(BC_ITEMS, 81),
    "item/blueprint.png": _tile(BC_ITEMS, 82),
    "item/blueprint_used.png": _tile(BC_ITEMS, 83),
    # Builders screens.
    "gui/container/filler.png": _whole(BC_CORE, _BC + "builders/gui/filler.png"),
    "gui/container/builder.png": _whole(BC_CORE, _BC + "builders/gui/builder.png"),
    "gui/container/builder_blueprint.png": _whole(BC_CORE, _BC + "builders/gui/builder_blueprint.png"),
    "gui/container/architect_table.png": _whole(BC_CORE, _BC + "builders/gui/template_gui.png"),
    "gui/container/blueprint_library_r.png": _whole(BC_CORE, _BC + "builders/gui/library_r.png"),
    "gui/container/blueprint_library_rw.png": _whole(BC_CORE, _BC + "builders/gui/library_rw.png"),
    # Filler patterns: the tile each Filler* class names (block atlas).
    "gui/filler/pattern_fill.png": _tile(BC_BLOCKS, 67),
    "gui/filler/pattern_remove.png": _tile(BC_BLOCKS, 68),
    "gui/filler/pattern_flatten.png": _tile(BC_BLOCKS, 69),
    "gui/filler/pattern_walls.png": _tile(BC_BLOCKS, 70),
    "gui/filler/pattern_pyramid.png": _tile(BC_BLOCKS, 71),
    "gui/filler/pattern_stairs.png": _tile(BC_BLOCKS, 72),
    # Mark lasers (the red and blue kinds of the core's laser helper).
    "entity/builders/laser_red.png": _tile(BC_BLOCKS, 2),
    "entity/builders/laser_blue.png": _tile(BC_BLOCKS, 1),
    # Laser (BlockLaser): the face it points to, the opposite face, the four others.
    "block/buildcraft_laser_top.png": _tile(BC_BLOCKS, 46),
    "block/buildcraft_laser_bottom.png": _tile(BC_BLOCKS, 47),
    "block/buildcraft_laser_side.png": _tile(BC_BLOCKS, 45),
    # Assembly table (BlockAssemblyTable): its bottom reuses the laser's back tile.
    "block/assembly_table_top.png": _tile(BC_BLOCKS, 108),
    "block/assembly_table_bottom.png": _tile(BC_BLOCKS, 47),
    "block/assembly_table_side.png": _tile(BC_BLOCKS, 107),
    # Chipsets (ItemRedstoneChipset, one tile per old damage value).
    "item/redstone_chipset.png": _tile(BC_ITEMS, 34),
    "item/redstone_iron_chipset.png": _tile(BC_ITEMS, 35),
    "item/redstone_golden_chipset.png": _tile(BC_ITEMS, 36),
    "item/redstone_diamond_chipset.png": _tile(BC_ITEMS, 37),
    "gui/container/assembly_table.png": _whole(BC_CORE, _BC + "factory/gui/assembly_table.png"),
    # Energy laser beams, by power (64 x 32 each).
    "entity/silicon/energy_laser_1.png": _whole(BC_CORE, _BC + "core/gui/laser_1.png"),
    "entity/silicon/energy_laser_2.png": _whole(BC_CORE, _BC + "core/gui/laser_2.png"),
    "entity/silicon/energy_laser_3.png": _whole(BC_CORE, _BC + "core/gui/laser_3.png"),
    "entity/silicon/energy_laser_4.png": _whole(BC_CORE, _BC + "core/gui/laser_4.png"),
}


# ---------------------------------------------------------------- PNG reading

_SIGNATURE = b"\x89PNG\r\n\x1a\n"
_CHANNELS = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}


def _paeth(a, b, c):
    p = a + b - c
    pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
    if pa <= pb and pa <= pc:
        return a
    return b if pb <= pc else c


def decode(data, name):
    """(width, height, rows of RGBA tuples) of an 8-bit, non-interlaced PNG."""
    if data[:8] != _SIGNATURE:
        raise ValueError(f"{name}: not a PNG")
    pos = 8
    idat = bytearray()
    palette = []
    alpha = b""
    header = None
    while pos < len(data):
        length, kind = struct.unpack(">I4s", data[pos:pos + 8])
        body = data[pos + 8:pos + 8 + length]
        pos += 12 + length
        if kind == b"IHDR":
            header = struct.unpack(">IIBBBBB", body)
        elif kind == b"PLTE":
            palette = [tuple(body[i:i + 3]) for i in range(0, len(body), 3)]
        elif kind == b"tRNS":
            alpha = body
        elif kind == b"IDAT":
            idat += body
        elif kind == b"IEND":
            break
    width, height, depth, colour, _, _, interlace = header
    if depth != 8 or interlace != 0 or colour not in _CHANNELS:
        raise ValueError(f"{name}: unsupported PNG (depth {depth}, colour type {colour}, interlace {interlace})")
    channels = _CHANNELS[colour]
    stride = width * channels
    raw = zlib.decompress(bytes(idat))
    previous = bytearray(stride)
    rows = []
    for y in range(height):
        start = y * (stride + 1)
        kind = raw[start]
        line = bytearray(raw[start + 1:start + 1 + stride])
        for x in range(stride):
            left = line[x - channels] if x >= channels else 0
            up = previous[x]
            corner = previous[x - channels] if x >= channels else 0
            if kind == 1:
                line[x] = (line[x] + left) & 0xFF
            elif kind == 2:
                line[x] = (line[x] + up) & 0xFF
            elif kind == 3:
                line[x] = (line[x] + ((left + up) >> 1)) & 0xFF
            elif kind == 4:
                line[x] = (line[x] + _paeth(left, up, corner)) & 0xFF
            elif kind != 0:
                raise ValueError(f"{name}: bad filter type {kind}")
        previous = line
        row = []
        for x in range(width):
            p = line[x * channels:(x + 1) * channels]
            if colour == 6:
                row.append(tuple(p))
            elif colour == 2:
                row.append((p[0], p[1], p[2], 255))
            elif colour == 4:
                row.append((p[0], p[0], p[0], p[1]))
            elif colour == 0:
                row.append((p[0], p[0], p[0], 255))
            else:
                r, g, b = palette[p[0]]
                row.append((r, g, b, alpha[p[0]] if p[0] < len(alpha) else 255))
        rows.append(row)
    return width, height, rows


# ---------------------------------------------------------------- PNG writing

def _chunk(kind, data):
    return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)


def encode(rows):
    """8-bit RGBA PNG of rows of RGBA tuples, no filter, zlib level 9."""
    raw = bytearray()
    for row in rows:
        raw.append(0)
        for pixel in row:
            raw += bytes(pixel)
    header = struct.pack(">IIBBBBB", len(rows[0]), len(rows), 8, 6, 0, 0, 0)
    return _SIGNATURE + _chunk(b"IHDR", header) + _chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + _chunk(b"IEND", b"")


# ---------------------------------------------------------------- cutting

class Sources:
    """Reads archive entries once; decodes each atlas once."""

    def __init__(self, reference):
        self.mods = Path(reference) / "original/mods"
        self.archives = {}
        self.entries = {}
        self.atlases = {}

    def entry(self, archive, entry):
        key = (archive, entry)
        if key not in self.entries:
            if archive not in self.archives:
                self.archives[archive] = zipfile.ZipFile(self.mods / archive)
            self.entries[key] = self.archives[archive].read(entry)
        return self.entries[key]

    def tile(self, archive, entry, index):
        key = (archive, entry)
        if key not in self.atlases:
            self.atlases[key] = decode(self.entry(archive, entry), f"{archive}!{entry}")
        width, height, rows = self.atlases[key]
        size = width // 16
        if width != height or width % 16 or not 0 <= index < 256:
            raise ValueError(f"{entry}: tile {index} outside a 16 x 16 grid of {width} x {height}")
        x0 = (index % 16) * size
        y0 = (index // 16) * size
        return encode([row[x0:x0 + size] for row in rows[y0:y0 + size]])

    def sprite(self, archive, entry, spec):
        return self.entry(archive, entry) if spec == WHOLE else self.tile(archive, entry, spec)


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="compare with the committed files instead of writing")
    parser.add_argument("--reference", default=str(DEFAULT_REFERENCE), help="folder holding original/mods/")
    args = parser.parse_args(argv)

    sources = Sources(args.reference)
    if not sources.mods.is_dir():
        print(f"no archives folder: {sources.mods}", file=sys.stderr)
        return 2

    stale = []
    for relative, (archive, entry, spec) in SPRITES.items():
        data = sources.sprite(archive, entry, spec)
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
            print("run: python3 -I tools/cut-sprites.py --reference <dir>", file=sys.stderr)
            return 1
        print(f"sprites OK: {len(SPRITES)}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
