#!/usr/bin/env python3
"""Converts modem.obj, the 3D model of RedPower 2's I/O expander, into two block models and the table of its lamps.

The owner allowed reusing the file, as the sprites are. The model is a box half a block high in two versions, which
differ in the picture of the bottom and of the side of the cable, and four squares of two by two lamps on the opposite
side, sixteen pictures each: the picture n+1 of a square shows the value n of four outputs (RenderIOExpander:32-37).
The model has its lamps at the west; ours look north, as every front does. A line of a kind the script does not know, a
face that is not one the game's format holds with no turn of its picture, a shade that does not follow from the
direction of its face, or a square whose pictures are not those of the first is an error.
Python 3 standard library only; the build does not run it.

Usage (from any folder):
    python3 -I tools/extract/redpower-modem.py [--reference <dir>]          write the files
    python3 -I tools/extract/redpower-modem.py [--reference <dir>] --check  exit 1 if a committed file differs
<dir> holds original/mods/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so pass the main
checkout's folder). When it is absent the script says so and exits 0.

Files written:
    models/block/io_expander.json               the box for a cable at the north or the west, with the lamps dark; the
                                                item too
    models/block/io_expander_south_east.json    the same for a cable at the south or the east
    redpower/machine/ExpanderLamps.java         where each square is and which place of the sheet shows each value
The lamps stand RISE pixels before the box: in the original they are in its plane, drawn after it.
"""

import argparse
import json
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
MODELS = "src/main/resources/assets/good-old-times/models/block"
LAMPS = "src/main/java/com/goodoldtimes/redpower/machine/ExpanderLamps.java"
ARCHIVE = "original/mods/RedPowerControl-2.0pr5b2.zip"
ENTRY = "eloraam/control/modem.obj"
SHEET = "good-old-times:block/redpower/control"
# what flies off a block that breaks: a piece of the sheet would be any tile of it
PARTICLE = "minecraft:block/stone"
SHEET_SIZE = 256
RISE = 0.02
SHADES = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "west": 0.6, "east": 0.6}
DIRECTIONS = {(0, 1, 0): "up", (0, -1, 0): "down", (0, 0, -1): "north", (0, 0, 1): "south", (-1, 0, 0): "west", (1, 0, 0): "east"}
SQUARES = ["2", "3", "4", "5"]
VALUES = 16
GROUPS = ["1_1", "1_2", *(f"{square}_{n + 1}" for square in SQUARES for n in range(VALUES))]
# the corners of each face in the order the game gives them (u1, v1), (u1, v2), (u2, v2), (u2, v1): which of the two
# corners of the box (0 the lowest, 1 the highest) on x, y and z
CORNERS = {
    "down": [(0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1)],
    "up": [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)],
    "north": [(1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0)],
    "south": [(0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1)],
    "west": [(0, 1, 0), (0, 0, 0), (0, 0, 1), (0, 1, 1)],
    "east": [(1, 1, 1), (1, 0, 1), (1, 0, 0), (1, 1, 0)],
}


def fail(message):
    sys.exit(f"redpower-modem: {message}")


def whole(value, where):
    """A number of pixels: the file writes them with six digits."""
    if abs(value - round(value)) > 0.001:
        fail(f"{where}: {value} is not a whole pixel")
    return round(value)


def direction(corners, where):
    a, b, c = corners[:3]
    along, across = ([to[i] - a[i] for i in range(3)] for to in (b, c))
    cross = [along[(i + 1) % 3] * across[(i + 2) % 3] - along[(i + 2) % 3] * across[(i + 1) % 3] for i in range(3)]
    found = DIRECTIONS.get(tuple((n > 0) - (n < 0) for n in cross))
    return found or fail(f"{where}: a slanted face")


def face(corners, pictures, where):
    """(direction, from, to, [u1, v1, u2, v2]) in pixels, of the block and of the sheet."""
    looks = direction(corners, where)
    low = [min(corner[i] for corner in corners) for i in range(3)]
    high = [max(corner[i] for corner in corners) for i in range(3)]
    at = {tuple(corner): picture for corner, picture in zip(corners, pictures)}
    try:
        ordered = [at[tuple((low, high)[pick][i] for i, pick in enumerate(corner))] for corner in CORNERS[looks]]
    except KeyError:
        fail(f"{where}: not a rectangle")
    (u1, v1), (u2, v2) = ordered[0], ordered[2]
    if ordered[1] != (u1, v2) or ordered[3] != (u2, v1):
        fail(f"{where}: a picture that is turned")
    return looks, low, high, [u1, v1, u2, v2]


def read(text):
    """{group: [face]}, turned so that the lamps look north."""
    points, pictures, shades, groups, group = [], [], [], {}, None
    for number, line in enumerate(text.splitlines(), 1):
        where = f"modem.obj:{number}"
        word, *rest = line.split() or ["#"]
        if word.startswith("#"):
            continue
        if word == "v" and len(rest) == 3:
            x, y, z = (whole(float(n) * 16, where) for n in rest)
            points.append((16 - z, y, x))
        elif word == "vtc" and len(rest) == 5:
            u, v, *shade = map(float, rest)
            pictures.append((whole(u * SHEET_SIZE, where), whole((1 - v) * SHEET_SIZE, where)))
            shades.append(shade)
        elif word == "g" and len(rest) == 1:
            group = rest[0]
            if group in groups:
                fail(f"{where}: the group {group} twice")
            groups[group] = []
        elif word == "f" and len(rest) == 4 and group is not None:
            pairs = [tuple(map(int, corner.split("/"))) for corner in rest]
            if min(min(pair) for pair in pairs) < 1:
                fail(f"{where}: a corner counted from the end")
            found = face([points[p - 1] for p, _ in pairs], [pictures[t - 1] for _, t in pairs], where)
            # the shade is of the direction before the turn, in which the west is our north
            before = {"north": "west", "south": "east", "west": "south", "east": "north"}.get(found[0], found[0])
            if any(shades[t - 1] != [SHADES[before]] * 3 for _, t in pairs):
                fail(f"{where}: a shade that is not that of {before}")
            groups[group].append(found)
        else:
            fail(f"{where}: unknown line: {line}")
    if groups.pop("0", None) != [] or list(groups) != GROUPS:
        fail("groups the renderer does not draw, or some are missing")
    return groups


def on_model(pixels):
    values = [pixel * 16 / SHEET_SIZE for pixel in pixels]
    return [int(value) if value == int(value) else value for value in values]


def model(box, squares):
    """The box, of six faces, and the four squares, of one each."""
    if sorted(looks for looks, *_ in box) != sorted(CORNERS):
        fail("a box without its six faces")
    low = [min(low[i] for _, low, _, _ in box) for i in range(3)]
    high = [max(high[i] for _, _, high, _ in box) for i in range(3)]
    faces = {}
    for looks, lowest, highest, picture in sorted(box, key=lambda one: list(CORNERS).index(one[0])):
        axis = next(i for i, step in enumerate(next(way for way, name in DIRECTIONS.items() if name == looks)) if step)
        plane = low if looks in ("down", "north", "west") else high
        if any((lowest[i], highest[i]) != ((plane[i],) * 2 if i == axis else (low[i], high[i])) for i in range(3)):
            fail(f"the face {looks} is not a side of the box")
        faces[looks] = {"uv": on_model(picture), "texture": "#sheet"}
        if plane[axis] in (0, 16):
            faces[looks]["cullface"] = looks
    elements = [{"from": low, "to": high, "faces": faces}]
    for _, lowest, highest, picture in squares:
        elements.append({"from": [*lowest[:2], -RISE], "to": [*highest[:2], -RISE],
                         "faces": {"north": {"uv": on_model(picture), "texture": "#sheet", "cullface": "north"}}})
    lines = ",\n".join("\t\t" + json.dumps(element) for element in elements)
    return ('{\n\t"parent": "minecraft:block/block",\n'
            f'\t"textures": {json.dumps({"particle": PARTICLE, "sheet": SHEET})},\n\t"elements": [\n{lines}\n\t]\n}}\n')


def lamps(groups):
    places, pictures = [], None
    for square in SQUARES:
        faces = [groups[f"{square}_{n + 1}"] for n in range(VALUES)]
        if any(len(one) != 1 or one[0][0] != "north" or one[0][1:3] != faces[0][0][1:3] or one[0][1][2] != 0 for one in faces):
            fail(f"the square {square} is not one flat square before the lamps")
        own = [one[0][3] for one in faces]
        pictures = pictures or own
        if own != pictures:
            fail(f"the square {square} has pictures of its own")
        _, low, high, _ = faces[0][0]
        places.append([*low[:2], *high[:2]])

    def rows(values):
        return ",\n".join("\t\t\t" + ", ".join("{" + ", ".join(map(str, value)) + "}" for value in values[i:i + 8]) for i in range(0, len(values), 8))

    return f"""package com.goodoldtimes.redpower.machine;

/**
 * The lamps of the I/O expander: four squares of two by two, each with the value of four of the sixteen outputs. No
 * Minecraft class. Written by {{@code tools/extract/redpower-modem.py}} from the original's model: change the script.
 */
public final class ExpanderLamps {{
	/** The squares, the one of the outputs 0 to 3 first. */
	public static final int SQUARES = {len(places)};
	/** Pixels from the box to the lamps, as in the block model. */
	public static final float RISE = {RISE}F;
	/** Pixels to a side of the sheet. */
	public static final int SHEET = {SHEET_SIZE};

	private static final int OUTPUTS = 4;
	/** x and y, in pixels, of the lowest and of the highest corner of each square, in a block whose lamps look north. */
	private static final int[][] PLACES = {{
{rows(places)}}};
	/** u and v, in pixels of the sheet, of the top left and of the bottom right corner of the picture of each value. */
	private static final int[][] PICTURES = {{
{rows(pictures)}}};

	private ExpanderLamps() {{
	}}

	/** The value, 0 to 15, that a square shows; the output n is bit n. */
	public static int value(int outputs, int square) {{
		return outputs >> OUTPUTS * square & PICTURES.length - 1;
	}}

	public static int[] place(int square) {{
		return PLACES[square].clone();
	}}

	public static int[] picture(int value) {{
		return PICTURES[value].clone();
	}}
}}
"""


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--reference", type=Path, default=ROOT / ".reference/ftb-retro", help="folder with original/mods/")
    parser.add_argument("--check", action="store_true", help="compare with the committed files, write nothing")
    options = parser.parse_args(argv)
    if not options.reference.is_dir():
        print(f"no reference at {options.reference}: nothing extracted")
        return 0
    with zipfile.ZipFile(options.reference / ARCHIVE) as archive:
        groups = read(archive.read(ENTRY).decode("ascii"))
    dark = [groups[f"{square}_1"][0] for square in SQUARES]
    # The original takes the second box for a cable at an odd side: 3 the south, 5 the east (RenderIOExpander:32).
    files = {
        f"{MODELS}/io_expander.json": model(groups["1_1"], dark),
        f"{MODELS}/io_expander_south_east.json": model(groups["1_2"], dark),
        LAMPS: lamps(groups),
    }
    for name, text in files.items():
        path = ROOT / name
        if not options.check:
            path.write_text(text, encoding="utf-8")
        elif not path.exists() or path.read_text(encoding="utf-8") != text:
            print(f"redpower-modem: {name} differs from the reference", file=sys.stderr)
            return 1
    print(f"redpower modem OK: {len(files)} files, {len(groups)} groups")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
