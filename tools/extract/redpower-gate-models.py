#!/usr/bin/env python3
"""Converts the two 3D models of RedPower 2's gates into gate_models.json.

The three array cells and the bus transceiver are the only gates the original draws from a model. The owner allowed
reusing the two files (2026-12-25), as the sprites are. A line of a kind the script does not know, a face that is not
flat or has not four corners, or a shade that does not follow from the direction of its face is an error, so nothing
of the original is lost in silence.
Python 3 standard library only; the build does not run it.

Usage (from any folder):
    python3 -I tools/extract/redpower-gate-models.py [--reference <dir>]          write the file
    python3 -I tools/extract/redpower-gate-models.py [--reference <dir>] --check  exit 1 if the committed file differs
<dir> holds original/mods/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so pass the main
checkout's folder), and decompiled-named/. When it is absent the script says so and exits 0.

File written: src/main/resources/assets/good-old-times/redpower/gate_models.json
    {"<model>": {"<group>": [face, ...]}}, a face = four corners, a corner = [x, y, z, u, v, nx, ny, nz]:
    the position in blocks, for a gate on the floor (x grows toward FRONT, z toward RIGHT, as in GateParts); the place
    in array.png, 0 to 1 from its top left corner; the normal of the face, by the order of the corners.
    The models shade a face by its normal alone: up 1, down 0.5, z 0.8, x 0.6. The script checks it; the file has none.
    "items": {"<gate>": [group, ...]}: the groups its item draws, in drawing order, as the item renderers name them
    (RenderLogicArray:148-183, RenderLogicAdv:67-86): the state of no signal, coloured by a strength of 0. The other
    configuration of the transceiver than the one just placed, a quirk of the original.

Groups each gate draws (RenderLogicArray:106-145, RenderLogicAdv:38-59). A group "n_0" is empty and has no entry.
  arraycells. BACK-FRONT is the net along x, RIGHT-LEFT the one along z, raised over the other. A net's colour is
  red alone, 0.3 + 0.7 * strength / 255; every group not said to be coloured is drawn as it is.
    null_cell        0, 1_1, 2_1 coloured by BACK-FRONT, 3_1 coloured by RIGHT-LEFT
    invert_cell      0, 1_2 (BACK-FRONT dark) or 1_3 (lit), 5, 2_2 and 3_2 coloured as above
    non_invert_cell  0, 1_n with n = 4 + (1 when BACK-FRONT is lit) + (2 when the cell is not POWERED), 5, 2_2 and 3_2
                     coloured as above
    all three        4_n, coloured by RIGHT-LEFT: the ends of the raised wire, 1 the end at LEFT, 2 the one at RIGHT, 3
                     both. On the floor and the four walls n = (1 when no array cell on the same face with its own
                     raised wire in the same line stands beside LEFT) + (2 when none beside RIGHT). On the ceiling the
                     two trade, 1 for RIGHT and 2 for LEFT, in the four rotations: getFacingDir (65-90) goes round the
                     ceiling the other way, so a row's end is drawn where the row goes on. The item draws 4_3.
  busxcvr. State1 is the set of channels it feeds to FRONT, State2 the one it feeds to BACK. Never coloured.
    bus_transceiver  1_n: n = 1 + (2 in configuration 0) + (1 when bit face * 4 + rotation of 3552867 is 0)
                     2_n: n = 1 + (1 when the RIGHT input is on) + (2 when the LEFT input is on)
                     3_n to 6_n and 7_n to 10_n: n = 1 + four channels as a number, channels 0-3 in the first group;
                     3-6 show State2 and 7-10 State1 in configuration 0, the other way round in configuration 1
"""

import argparse
import json
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
FILE = ROOT / "src/main/resources/assets/good-old-times/redpower/gate_models.json"
ARCHIVE = "original/mods/RedPowerLogic-2.0pr5b2.zip"
LOGIC = "decompiled-named/RedPowerLogic-2.0pr5b2/eloraam/logic"
# gate -> (its model, its renderer, the damage of its item, the groups in the colour of a strength)
ITEMS = {
    "null_cell": ("arraycells", "RenderLogicArray", 512, "234"),
    "invert_cell": ("arraycells", "RenderLogicArray", 513, "234"),
    "non_invert_cell": ("arraycells", "RenderLogicArray", 514, "234"),
    "bus_transceiver": ("busxcvr", "RenderLogicAdv", 1024, ""),
}
SHADES = {(0, 1, 0): 1.0, (0, -1, 0): 0.5, (0, 0, 1): 0.8, (0, 0, -1): 0.8, (1, 0, 0): 0.6, (-1, 0, 0): 0.6}

# every group a gate may draw
DRAWN = {
    "arraycells": ["0", *(f"1_{n}" for n in range(1, 8)), "2_1", "2_2", "3_1", "3_2", "4_1", "4_2", "4_3", "5"],
    "busxcvr": [*(f"{group}_{n}" for group in (1, 2) for n in range(1, 5)), *(f"{group}_{n}" for group in range(3, 11) for n in range(1, 17))],
}


def fail(message):
    sys.exit(f"redpower-gate-models: {message}")


def normal(corners, where):
    a, b, c, d = corners
    along, across, last = ([to[i] - a[i] for i in range(3)] for to in (b, c, d))
    cross = [along[(i + 1) % 3] * across[(i + 2) % 3] - along[(i + 2) % 3] * across[(i + 1) % 3] for i in range(3)]
    length = sum(n * n for n in cross) ** 0.5
    if length < 1e-9:
        fail(f"{where}: a face with no area")
    if abs(sum(n * m for n, m in zip(cross, last))) > 1e-9:
        fail(f"{where}: a face that is not flat")
    return tuple(round(n / length) if abs(n / length - round(n / length)) < 1e-9 else fail(f"{where}: a slanted face") for n in cross)


def tidy(value):
    value = round(value, 6)
    return int(value) if value == int(value) else value


def convert(name, text):
    """{group: [face]} of one model, in the order of the file, without the groups that have no face."""
    points, pictures, groups, group = [], [], {}, None
    for at, line in enumerate(text.splitlines(), 1):
        where = f"{name}.obj:{at}"
        word, *rest = line.split() or ["#"]
        if word == "#":
            continue
        if word == "v" and len(rest) == 3:
            points.append([float(n) for n in rest])
        elif word == "vtc" and len(rest) == 5:
            pictures.append([float(n) for n in rest])
        elif word == "g" and len(rest) == 1:
            group = rest[0]
            if group in groups:
                fail(f"{where}: the group {group} twice")
            groups[group] = []
        elif word == "f" and len(rest) == 4 and group is not None:
            pairs = [tuple(map(int, corner.split("/"))) for corner in rest]
            if min(min(pair) for pair in pairs) < 1:
                fail(f"{where}: a corner counted from the end")
            corners = [points[point - 1] for point, _ in pairs]
            facing = normal(corners, where)
            if any(pictures[picture - 1][2:] != [SHADES[facing]] * 3 for _, picture in pairs):
                fail(f"{where}: a shade that is not that of {facing}")
            groups[group].append([[tidy(n) for n in (*corner, pictures[picture - 1][0], 1 - pictures[picture - 1][1], *facing)]
                                  for corner, (_, picture) in zip(corners, pairs)])
        else:
            fail(f"{where}: unknown line: {line}")
    groups = {group: faces for group, faces in groups.items() if faces}
    if set(groups) != set(DRAWN[name]):
        fail(f"{name}: groups that no gate draws or that are missing: {sorted(set(groups) ^ set(DRAWN[name]))}")
    return groups


def item(gate, text):
    """The groups an item draws, read from the method of the original."""
    model, renderer, damage, coloured = ITEMS[gate]
    found = re.findall(r"void renderInvPart\(int md\) \{\n(.*?)\n   \}\n", text, re.S)
    if len(found) != 1:
        fail(f"{renderer}: renderInvPart is there {len(found)} times")
    before, _, cases = found[0].partition("switch (md) {")
    case = re.search(rf"case {damage}:\n(.*?)(?=\n\s*case \d+:|\n\s*break;|\Z)", cases, re.S)
    if not case:
        fail(f"{renderer}: no item {damage}")
    drawn = re.sub(r"for \(int i = 0; i < (\d+); i\+\+\) \{\s*this\.context\.renderModelGroup\((\d+) \+ i, (\d+)\);\s*\}",
                   lambda loop: "\n".join(f"this.context.renderModelGroup({int(loop[2]) + i}, {loop[3]});" for i in range(int(loop[1]))), before + case[1])
    calls = re.findall(r"(renderModelGroup|setTint)\(([^()]*)\)", drawn)
    if len(calls) != len(re.findall(r"renderModelGroup|setTint", drawn)) or " if " in drawn or "for (" in drawn:
        fail(f"{gate}: a call the script cannot read")
    groups, red = [], False
    for call, arguments in calls:
        if call == "setTint":
            if arguments not in ("1.0F, 1.0F, 1.0F", "0.3F, 0.0F, 0.0F"):
                fail(f"{gate}: an item in the colour {arguments}")
            red = arguments.startswith("0.3F")
            continue
        group, state = arguments.split(", ")
        if red != (group in coloured):
            fail(f"{gate}: the group {group} is {'' if red else 'not '}coloured")
        name = group if group in DRAWN[model] else f"{group}_{state}"
        if name not in DRAWN[model]:
            fail(f"{gate}: no group {name}")
        groups.append(name)
    return groups


def render(models, items):
    parts = []
    for name, groups in models.items():
        entries = [f'\t\t"{group}": [\n' + ",\n".join("\t\t\t" + json.dumps(face) for face in faces) + "\n\t\t]" for group, faces in groups.items()]
        parts.append(f'\t"{name}": {{\n' + ",\n".join(entries) + "\n\t}")
    parts.append('\t"items": {\n' + ",\n".join(f'\t\t"{gate}": {json.dumps(groups)}' for gate, groups in items.items()) + "\n\t}")
    return "{\n" + ",\n".join(parts) + "\n}\n"


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--reference", type=Path, default=ROOT / ".reference/ftb-retro", help="folder with original/mods/")
    parser.add_argument("--check", action="store_true", help="compare with the committed file, write nothing")
    options = parser.parse_args(argv)
    if not options.reference.is_dir():
        print(f"no reference at {options.reference}: nothing extracted")
        return 0
    with zipfile.ZipFile(options.reference / ARCHIVE) as archive:
        models = {name: convert(name, archive.read(f"eloraam/logic/{name}.obj").decode("ascii")) for name in DRAWN}
    items = {gate: item(gate, (options.reference / LOGIC / f"{renderer}.java").read_text(encoding="utf-8"))
             for gate, (_, renderer, *_) in ITEMS.items()}
    text = render(models, items)
    if not options.check:
        FILE.parent.mkdir(parents=True, exist_ok=True)
        FILE.write_text(text, encoding="utf-8")
    elif not FILE.exists() or FILE.read_text(encoding="utf-8") != text:
        print(f"redpower-gate-models: {FILE.relative_to(ROOT)} differs from the reference", file=sys.stderr)
        return 1
    print("redpower gate models OK: " + ", ".join(f"{name} {len(groups)} groups, {sum(map(len, groups.values()))} faces" for name, groups in models.items())
          + f", {len(items)} items")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
