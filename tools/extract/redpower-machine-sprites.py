#!/usr/bin/env python3
"""Reads which sprite of machine1.png each face of RedPower 2's item machines shows, and writes it in our table.

Reads RenderMachine.java, RenderBreaker.java and RenderBufferChest.java, and how RenderContext.java turns the six
sprites with the machine, in the modpack copy under .reference/ (git-ignored, only in the main checkout). What each
machine shows is worked out from the lines of the original for every state of its flags; a line it does not know is an
error, so nothing is lost in silence. Python 3 standard library only; the build does not run it.

Usage (from any folder):
    python3 -I tools/extract/redpower-machine-sprites.py [--reference <dir>]          write the sprites of the table
    python3 -I tools/extract/redpower-machine-sprites.py [--reference <dir>] --check  exit 1 if the table or the doc differs
<dir> holds decompiled-named/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so pass the main
checkout's folder). When it is absent the script says so and exits 0.

Written: the faces in the "sprites" line of each row of tools/tables/redpower-machines.json, a texture per role,
block/redpower/<id>_<role>.png; the sprites of the screens there are left as they are. The roles: output (the face it sends by), work (the one opposite), sides (the pair on
the level when the output is on the level), caps (the other pair), caps_emitting (the caps while it gives redstone).
<role>_active is there only where the sprite of the active machine is another.
Compared by --check too: the table of the sprites in docs/modpack/redpower-2-maquinas.md.
"""

import argparse
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
TABLE = ROOT / "tools/tables/redpower-machines.json"
DOC = ROOT / "docs/modpack/redpower-2-maquinas.md"
MACHINE = "decompiled-named/RedPowerMachine-2.0pr5b2/eloraam/machine/"
CONTEXT = "decompiled-named/RedPowerCore-2.0pr5b2/eloraam/core/RenderContext.java"
SHEET = ["RedPowerMachine-2.0pr5b2.zip", "eloraam/machine/machine1.png"]

# our id -> the class that draws it and the metadata of the original's block
MACHINES = {
    "deployer": ("RenderMachine", 0), "block_breaker": ("RenderBreaker", 1), "transposer": ("RenderMachine", 2),
    "redpower_filter": ("RenderMachine", 3), "item_detector": ("RenderMachine", 4), "regulator": ("RenderMachine", 10),
    "ejector": ("RenderMachine", 14), "redpower_relay": ("RenderMachine", 15), "buffer_chest": ("RenderBufferChest", 2),
    "igniter": ("RenderMachine", 12), "assembler": ("RenderMachine", 13),
}
# the name of each machine in the doc's table
DOC_NAMES = {
    "implantador": "deployer", "quebrador de blocos": "block_breaker", "transpositor": "transposer", "filtro": "redpower_filter",
    "detector de itens": "item_detector", "regulador": "regulator", "acendedor": "igniter", "montador": "assembler",
    "ejetor": "ejector", "relé": "redpower_relay", "baú intermediário": "buffer_chest",
}
FLAGS = ("Active", "Powered", "Delay", "Charged")
ROLES = ("output", "work", "sides", "sides", "caps", "caps")  # of the six sprites, in the order setTex takes them

# lines of the two drawing methods that choose no sprite
PLAIN = re.compile("|".join((
    r"tb = \(\w+\)CoreLib\.getTileEntity\(iba, i, j, k, \w+\.class\);",
    r"if \(tb != null\) \{",
    r"this\.context\.(setDefaults|setupBox|transform)\(\);",
    r"this\.context\.setLocalLights\([\d.F, ]+\);",
    r"this\.context\.(setPos\(i, j, k\)|setPos\(-0\.5, -0\.5, -0\.5\)|readGlobalLights\(iba, i, j, k\));",
    r"this\.context\.setSize\(0\.0, 0\.0, 0\.0, 1\.0, 1\.0, 1\.0\);",
    r"this\.context\.orientTextures\(tb\.Rotation\);",
    r"this\.context\.(renderGlobFaces\(63\)|renderBox\(63, 0\.0, 0\.0, 0\.0, 1\.0, 1\.0, 1\.0\));",
    r"this\.context\.useNormal = (true|false);",
    r'MinecraftForgeClient\.bindTexture\("/eloraam/machine/machine1\.png"\);',
    r"MinecraftForgeClient\.unbindTexture\(\);",
    r"this\.block\.resetShape\(\);",
    r"Tesselator tessellator = Tesselator\.INSTANCE;",
    r"tessellator\.(begin|end)\(\);",
)))
DECLARED = re.compile(r"(?:Tile\w+) (tb = .*)")
LOCAL = re.compile(r"int (\w+) = (.+);")
SPRITES = re.compile(r"this\.context\.setTex\((.+)\);")
BRANCH = re.compile(r"(?:\} else )?if \(md == (\d+)\) \{")


def fail(message):
    sys.exit("redpower-machine-sprites: " + message)


def body(text, name, where):
    """The lines of a method, without its first and its last."""
    lines = text.splitlines()
    starts = [at for at, line in enumerate(lines) if re.match(r"   public void %s\(" % name, line)]
    if len(starts) != 1:
        fail("%s: no single method %s" % (where, name))
    end = lines.index("   }", starts[0])
    return [line.strip() for line in lines[starts[0] + 1:end] if line.strip()]


def value(expression, names, where):
    """A whole number of the original, made of names, sums, |, == and the choice a ? b : c."""
    tokens = re.findall(r"tb\.\w+|\w+|==|[()?:+|]", expression)
    if "".join(tokens) != expression.replace(" ", ""):
        fail("%s: cannot read %s" % (where, expression))

    def choice(at):
        first, at = joined(at)
        if at < len(tokens) and tokens[at] == "==":
            other, at = joined(at + 1)
            first = first == other
        if at < len(tokens) and tokens[at] == "?":
            yes, at = choice(at + 1)
            if tokens[at] != ":":
                fail("%s: cannot read %s" % (where, expression))
            no, at = choice(at + 1)
            return (yes if first else no), at
        return first, at

    def joined(at):
        total, at = one(at)
        while at < len(tokens) and tokens[at] in "+|":
            other, after = one(at + 1)
            total = total + other if tokens[at] == "+" else total | other
            at = after
        return total, at

    def one(at):
        token = tokens[at]
        if token == "(":
            inside, at = choice(at + 1)
            if tokens[at] != ")":
                fail("%s: cannot read %s" % (where, expression))
            return inside, at + 1
        if token.isdigit():
            return int(token), at + 1
        if token not in names:
            fail("%s: unknown name %s" % (where, token))
        return names[token], at + 1

    result, end = choice(0)
    if end != len(tokens):
        fail("%s: cannot read %s" % (where, expression))
    return result


def drawn(lines, metadata, flags, where):
    """The six sprites the method gives a machine, by the order of setTex."""
    names = {"md": metadata, **{"tb." + flag: flags.get(flag, False) for flag in FLAGS}}
    found, taken, inside, chosen = [], False, False, False
    for line in lines:
        declared = DECLARED.fullmatch(line)
        branch = BRANCH.fullmatch(line)
        if branch:
            inside, chosen = True, not taken and int(branch[1]) == metadata
            taken |= chosen
        elif line == "} else {" and inside:
            chosen, taken = not taken, True
        elif line == "}":
            inside = False
        elif PLAIN.fullmatch(declared[1] if declared else line):
            pass
        elif LOCAL.fullmatch(line):
            if not inside or chosen:
                name, expression = LOCAL.fullmatch(line).groups()
                names[name] = value(expression, names, where)
        elif SPRITES.fullmatch(line):
            if not inside or chosen:
                found.append([value(part, names, where) for part in SPRITES.fullmatch(line)[1].split(", ")])
        else:
            fail("%s: unknown line: %s" % (where, line))
    if len(found) != 1 or len(found[0]) != 6:
        fail("%s: metadata %d has no single set of six sprites" % (where, metadata))
    return found[0]


def by_role(sprites, where):
    roles = {}
    for role, sprite in zip(ROLES, sprites):
        if roles.setdefault(role, sprite) != sprite:
            fail("%s: the two %s have different sprites" % (where, role))
    return roles


def machine(name, reference):
    """The sprite of each role, idle, active and emitting, as the names of the textures say them."""
    drawer, metadata = MACHINES[name]
    text = read(reference / MACHINE / (drawer + ".java"))
    world, hand = body(text, "renderWorldBlock", drawer), body(text, "renderInvBlock", drawer)
    seen = {(active, powered): by_role(drawn(world, metadata, {"Active": active, "Powered": powered}, drawer), name)
            for active in (False, True) for powered in (False, True)}
    idle = seen[False, False]
    roles = {}
    for (active, powered), sprites in seen.items():
        for role, sprite in sprites.items():
            if powered and sprite != seen[active, False][role]:
                if role != "caps":
                    fail("%s: redstone changes the sprite of its %s" % (name, role))
                roles["caps_emitting" + ("_active" if active else "")] = sprite
            elif not powered and (not active or sprite != idle[role]):
                roles[role + ("_active" if active else "")] = sprite
    held = by_role(drawn(hand, metadata, {}, drawer), name)
    if "caps_emitting" in roles:  # in the hand those that emit show the pairs the other way round
        held["sides"], held["caps"] = held["caps"], held["sides"]
    if held != idle:
        fail("%s: in the hand it shows %s" % (name, held))
    return roles


def check_turns(reference):
    """Where the original puts each role for each rotation: the rule our models follow."""
    lines = body(read(reference / CONTEXT), "orientTextures", "RenderContext")
    faces = {rotation: list(ROLES) for rotation in range(6)}
    rotation = None
    for line in lines:
        case, swap = re.fullmatch(r"case (\d):", line), re.fullmatch(r"this\.swaptex\((\d), (\d)\);", line)
        if case:
            rotation = int(case[1])
        elif swap:
            one, other = int(swap[1]), int(swap[2])
            faces[rotation][one], faces[rotation][other] = faces[rotation][other], faces[rotation][one]
        elif not re.fullmatch(r"switch \(down\) \{|break;|default:|return;|\}|this\.texFlags = \d+;", line):
            fail("RenderContext: unknown line: " + line)
    for rotation, roles in faces.items():
        for face, role in enumerate(roles):
            wanted = ("output" if face == rotation else "work" if face == rotation ^ 1
                      else "sides" if (face in (2, 3) if rotation < 2 else face > 1) else "caps")
            if role != wanted:
                fail("with the output on face %d, face %d shows the %s and not the %s" % (rotation, face, role, wanted))


def read(path):
    try:
        return path.read_text(encoding="utf-8")
    except OSError as error:
        fail("cannot read %s: %s" % (path, error.strerror))


def doc_table():
    """The roles of each machine as the doc has them."""
    found = {}
    for line in read(DOC).splitlines():
        cells = [cell.strip() for cell in line.strip("|").split("|")]
        name = DOC_NAMES.get(cells[0])
        if name is None or len(cells) != 5 or not re.match(r"\d+( → \d+)?$", cells[1]):
            continue
        roles = {}
        for role, cell in zip(("output", "work", "sides", "caps"), cells[1:]):
            for part, suffix in zip(cell.split("; emitindo, "), ("", "_emitting")):
                numbers = re.fullmatch(r"(\d+)(?: → (\d+))?", part)
                if not numbers:
                    fail("%s: cannot read %s of %s" % (DOC.name, part, name))
                roles[role + suffix] = int(numbers[1])
                if numbers[2]:
                    roles[role + suffix + "_active"] = int(numbers[2])
        found[name] = roles
    return found


def with_sprites(text, machines):
    """The table with the faces in the "sprites" line of each row written again; its other sprites, the screens, stay."""
    lines, name, done = text.splitlines(), None, set()
    for at, line in enumerate(lines):
        row = re.search(r'\{"id": "(\w+)"', line)
        if row:
            name = row[1]
        if re.fullmatch(r'\s*"sprites": \{.*\},?', line) and name in machines:
            sprites = {"block/redpower/%s_%s.png" % (name, role): {"from": SHEET, "tile": tile} for role, tile in machines[name].items()}
            kept = json.loads("{" + line.strip().rstrip(",") + "}")["sprites"]
            sprites.update((path, cut) for path, cut in kept.items() if not path.startswith("block/redpower/"))
            lines[at] = '     "sprites": ' + json.dumps(sprites) + ("," if line.endswith(",") else "")
            done.add(name)
    if done != set(machines):
        fail('%s: no "sprites" line for %s' % (TABLE.name, ", ".join(sorted(set(machines) - done))))
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--reference", type=Path, default=ROOT / ".reference/ftb-retro")
    parser.add_argument("--check", action="store_true")
    options = parser.parse_args()
    if not (options.reference / "decompiled-named").is_dir():
        print("no reference in %s: nothing to read" % options.reference)
        return
    check_turns(options.reference)
    machines = {name: machine(name, options.reference) for name in MACHINES}
    text = read(TABLE)
    written = with_sprites(text, machines)
    if options.check:
        if written != text:
            fail("%s differs from the original; run it without --check" % TABLE.name)
        doc = doc_table()
        for name, roles in machines.items():
            if doc.get(name) != roles:
                fail("%s says %s for %s, and the original %s" % (DOC.name, doc.get(name), name, roles))
    else:
        TABLE.write_text(written, encoding="utf-8")
    print("machine sprites OK: %d machines, %d sprites" % (len(machines), sum(map(len, machines.values()))))


if __name__ == "__main__":
    main()
