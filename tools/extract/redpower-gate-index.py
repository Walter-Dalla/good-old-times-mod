#!/usr/bin/env python3
"""Runs the original's drawing of RedPower 2's gates and compares it with GateIndex and GateParts.

The renderers of the modpack copy under .reference/ (git-ignored, only in the main checkout) are compiled in a
temporary folder with the small stand-ins below and asked to draw every gate in every state; what they draw is
recorded. Nothing of them stays in the repository. A renderer that calls something the stand-ins do not have does not
compile, so nothing of the original is lost in silence.
Python 3 standard library and the JDK (JAVA_HOME, or ~/.jdks/jdk-25*); the build does not run it.

Usage (from any folder):
    python3 -I tools/extract/redpower-gate-index.py [--reference <dir>]          print the plate tiles of each gate
    python3 -I tools/extract/redpower-gate-index.py [--reference <dir>] --check  compare, state by state, with
                                                       build/gate-index.tsv, which GateIndexTest writes; exit 1 on a
                                                       difference or on a state only one side has
    ... --check --states <file>  the same with another file of states
    ... --parts          write the generated table of GateParts.java
    ... --parts --check  exit 1 if the table of GateParts.java differs
    ... --items          write the generated table of the items in GateParts.java: what the item renderers draw
    ... --items --check  exit 1 if that table differs
<dir> holds decompiled-named/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so pass the main
checkout's folder). When it is absent the script says so and exits 0.
"""

import argparse
import math
import os
import re
import subprocess
import sys
import tempfile
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
STATES = ROOT / "build/gate-index.tsv"
KIND = ROOT / "src/main/java/com/goodoldtimes/redpower/logic/GateKind.java"
PARTS = ROOT / "src/main/java/com/goodoldtimes/redpower/logic/GateParts.java"
LOGIC = "decompiled-named/RedPowerLogic-2.0pr5b2/eloraam/logic"
CORE = "decompiled-named/RedPowerCore-2.0pr5b2/eloraam/core"
BACK, FRONT = 2, 8
POWERED = 1

# id -> (renderer, number in it, the sides it keeps in PowerState, configurations, family), in the original's order.
# The sides: TileLogicPointer:50-185, TileLogicSimple:135-420 and 504-541, TileLogicStorage:166.
KINDS = {
    "redpower_timer": ("Pointer", 0, 7, 1, "clock"),
    "sequencer": ("Pointer", 1, None, 2, "clock"),
    "state_cell": ("Pointer", 2, 7, 2, "clock"),
    "rs_latch": ("Simple", 0, 5, 4, "edge"),
    "nor_gate": ("Simple", 1, 15, 7, "table"),
    "redpower_or_gate": ("Simple", 2, 7, 7, "table"),
    "nand_gate": ("Simple", 3, 15, 7, "table"),
    "redpower_and_gate": ("Simple", 4, 7, 7, "table"),
    "xnor_gate": ("Simple", 5, 5, 1, "table"),
    "xor_gate": ("Simple", 6, 13, 1, "table"),
    "pulse_former": ("Simple", 7, 0, 1, "edge"),
    "toggle_latch": ("Simple", 8, 5, 1, "edge"),
    "not_gate": ("Simple", 9, 15, 7, "table"),
    "buffer_gate": ("Simple", 10, 7, 4, "table"),
    "multiplexer": ("Simple", 11, 7, 2, "table"),
    "redpower_repeater": ("Simple", 12, 2, 9, "edge"),
    "synchronizer": ("Simple", 13, 7, 1, "edge"),
    "randomizer": ("Simple", 14, 15, 1, "edge"),
    "transparent_latch": ("Simple", 15, (6, 3), 2, "table"),
    "light_sensor": ("Simple", 16, 8, 4, "table"),
    "null_cell": ("Array", 0, 0, 1, "array"),
    "invert_cell": ("Array", 1, 0, 1, "array"),
    "non_invert_cell": ("Array", 2, 0, 1, "array"),
    "redpower_counter": ("Storage", 0, 5, 2, "counter"),
    "bus_transceiver": None,  # only a model: tools/extract/redpower-gate-models.py
}
# the gates whose Deadmap is a mask of sides: configuration -> mask is this array of TileLogicSimple
MASKS = {"nor_gate": "toDead", "redpower_or_gate": "toDead", "nand_gate": "toDead", "redpower_and_gate": "toDead", "not_gate": "toDeadNot",
         "buffer_gate": "toDeadBuf"}
# (count, maximum) of the counter
COUNTS = ((0, 10), (1, 10), (10, 10), (0, 1), (1, 1), (0, 0))

# width along x and depth along z of each shape, in sixteenths: RenderLogic:115-150, RenderLib:27-46 and 94-103,
# RenderLogicSimple:435 and 458 (these last two are also measured below)
SHAPES = {"TORCH": (2, 2), "CHIP": (4, 4), "POINTER": (9.6, 6.4), "LEVER_BASE": (8, 4), "LEVER": (2, 2), "SENSOR": (8, 10)}
FAMILIES = {"Pointer": 0, "Simple": 1, "Array": 2, "Storage": 3}  # the high part of an item's damage: mod_RedPowerLogic:53-57
DARK_CHIPS = (1, 8)  # the tile of a dark chip; the next one is the lit chip

STUBS = {
    "net/minecraft/block/Block.java": """package net.minecraft.block;
public class Block { public int sprite; Block(int s) { sprite = s; }
  public static final Block COBBLESTONE = new Block(16), LEVER = new Block(96); }""",
    "net/minecraft/client/render/vertex/Tesselator.java": """package net.minecraft.client.render.vertex;
public class Tesselator { public static Tesselator INSTANCE = new Tesselator();
  public void begin() {} public void end() {} public void normal(float x, float y, float z) {} }""",
    "net/minecraft/world/WorldView.java": "package net.minecraft.world; public interface WorldView {}",
    "eloraam/core/RenderLib.java": """package eloraam.core;
public class RenderLib { public static java.util.List<String> drawn = new java.util.ArrayList<>();
  /** The way an item is turned, null in the world: what an item draws is written down turned back, as on the floor. */
  public static Quat item; public static Vector3 ahead;
  static Vector3 back(Vector3 v) { v = new Vector3(v); if (item != null) new Quat(item.s, -item.x, -item.y, -item.z).rotate(v); return v; }
  public static void renderPointer(Vector3 p, Quat q) {
    ahead = new Vector3(1, 0, 0); q.rotate(ahead); ahead = back(ahead); p = back(p); double middle = item == null ? 0 : 0.5;
    drawn.add("POINTER " + (p.x + middle) + " " + (p.y + middle) + " " + (p.z + middle)); }
  public static void renderSpecialLever(Vector3 p, Quat q, int tex) {
    Vector3 tip = new Vector3(0, 1, 0); q.rotate(tip); tip = back(tip); p = back(p);
    drawn.add("LEVER " + p.x + " " + p.y + " " + p.z + " " + tip.x + " " + tip.y + " " + tip.z); } }""",
    "eloraam/core/RenderModel.java": """package eloraam.core;
public class RenderModel { public static RenderModel loadModel(String name) { return null; } }""",
    "eloraam/core/CoreLib.java": """package eloraam.core;
public class CoreLib { public static Object getTileEntity(Object w, WorldCoord c, Class t) { return null; } }""",
    "eloraam/core/RedPowerLib.java": """package eloraam.core;
public class RedPowerLib { public static int getConDirMask(int d) { return 0; } }""",
    "eloraam/core/WorldCoord.java": """package eloraam.core;
public class WorldCoord { public WorldCoord(Object t) {} public WorldCoord coordStep(int d) { return this; } }""",
    "eloraam/core/Context.java": """package eloraam.core;
public class Context { public boolean useNormal; public Quat basis = new Quat(); public Vector3 globalOrigin = new Vector3();
  double[] size; int tex;
  public void setTexFlags(int f) {} public void setTex(int t) { tex = t; }
  public void setTex(int a, int b, int c, int d, int e, int f) { tex = a; }
  public void setSize(double a, double b, double c, double d, double e, double f) { size = new double[] {a, b, c, d, e, f}; }
  public void calcBounds() {} public void setLocalLights(float a, float b, float c, float d, float e, float f) {}
  public void renderFaces(int f) { StringBuilder s = new StringBuilder("BOX"); for (double d : size) s.append(' ').append(d);
    RenderLib.drawn.add(s + " " + tex); }
  public void renderBox(int s, double a, double b, double c, double d, double e, double f) { setSize(a, b, c, d, e, f); renderFaces(s); }
  public void bindTexture(String n) {} public void unbindTexture() {} public static int turned;
  public void setOrientation(int d, int r) { turned = d * 4 + r; basis = MathLib.orientQuat(d, r); if (RenderLib.item != null) RenderLib.item = basis; }
  public void setTint(float r, float g, float b) {} public void bindModelOffset(RenderModel m, double x, double y, double z) {}
  public void renderModelGroup(int g, int s) {} }""",
    "eloraam/logic/RenderLogic.java": """package eloraam.logic;
import eloraam.core.*; import net.minecraft.block.Block; import net.minecraft.world.WorldView;
public abstract class RenderLogic { protected Context context = new Context(); public static int tile;
  public RenderLogic(Block b) {}
  public void renderWafer(int tx) { tile = tx; } public void renderInvWafer(int tx) { tile = tx; }
  public void renderChip(double x, double y, double z, int tex) { RenderLib.drawn.add("CHIP " + x + " " + y + " " + z + " " + tex); }
  protected int getTorchState(TileLogic t) { return 0; } protected int getInvTorchState(int m) { return 0; }
  protected TorchPos[] getTorchVectors(TileLogic t) { return null; } protected TorchPos[] getInvTorchVectors(int m) { return null; }
  protected void renderWorldPart(WorldView w, TileLogic t) {} protected void renderInvPart(int m) {}
  public static class TorchPos { double x, y, z, h;
    public TorchPos(double a, double b, double c, double d) { x = a; y = b; z = c; h = d; } } }""",
    "eloraam/logic/TileLogic.java": """package eloraam.logic;
public class TileLogic { public int SubId, PowerState, Deadmap, Rotation; public boolean Powered, Disabled, Active;
  public int getExtendedMetadata() { return SubId; } }""",
    "eloraam/logic/TileLogicArray.java": """package eloraam.logic;
public class TileLogicArray extends TileLogic { public int PowerVal1, PowerVal2; public int getTopwireMask() { return 0; } }""",
    "eloraam/logic/TileLogicStorage.java": """package eloraam.logic;
public class TileLogicStorage extends TileLogic { public LogicStorageCounter counter = new LogicStorageCounter();
  public Object getLogicStorage(Class c) { return counter; }
  public static class LogicStorageCounter { public int Count, CountMax; } }""",
    "eloraam/logic/Draw.java": """package eloraam.logic;
import eloraam.core.*; import java.util.*;
public class Draw { public static void main(String[] args) {
  Scanner in = new Scanner(System.in); StringBuilder out = new StringBuilder();
  while (in.hasNext()) { String renderer = in.next(); boolean item = renderer.equals("Item"); if (item) renderer = in.next(); int sub = in.nextInt();
    TileLogic t = switch (renderer) { case "Array" -> new TileLogicArray(); case "Storage" -> new TileLogicStorage();
      case "Pointer" -> new TileLogicPointer(); default -> new TileLogic(); };
    RenderLogic r = switch (renderer) { case "Array" -> new RenderLogicArray(null); case "Storage" -> new RenderLogicStorage(null);
      case "Pointer" -> new RenderLogicPointer(null); default -> new RenderLogicSimple(null); };
    if (item) {
      RenderLib.item = new Quat(); RenderLib.ahead = null; RenderLogic.tile = -1; RenderLib.drawn.clear();
      r.context.setOrientation(0, in.nextInt()); r.renderInvPart(sub);
      double pointer = RenderLib.ahead == null ? 0 : Math.atan2(RenderLib.ahead.z, RenderLib.ahead.x) / (2 * Math.PI);
      out.append(RenderLogic.tile).append('\\t').append(r.getInvTorchState(sub));
      write(out, r.getInvTorchVectors(sub)); out.append("\\tTURNED " + Context.turned + " " + pointer + "\\n"); RenderLib.item = null; continue; }
    t.SubId = sub; t.Deadmap = in.nextInt(); t.PowerState = in.nextInt(); int flags = in.nextInt();
    t.Powered = (flags & 1) != 0; t.Disabled = (flags & 2) != 0; t.Active = (flags & 4) != 0;
    int count = in.nextInt(), max = in.nextInt();
    if (t instanceof TileLogicStorage s) { s.counter.Count = count; s.counter.CountMax = max; }
    RenderLogic.tile = -1; RenderLib.drawn.clear(); r.renderWorldPart(null, t);
    if (t instanceof TileLogicPointer p) { Vector3 v = p.getPointerOrigin(); v.add(0.5, 0.5, 0.5); RenderLib.renderPointer(v, new Quat()); }
    int lit = r.getTorchState(t); RenderLogic.TorchPos[] torches = r.getTorchVectors(t);
    out.append(RenderLogic.tile).append('\\t').append(lit);
    write(out, torches);
    out.append('\\n'); }
  System.out.print(out); }
  static void write(StringBuilder out, RenderLogic.TorchPos[] torches) {
    if (torches != null) for (RenderLogic.TorchPos p : torches) out.append("\\tTORCH " + p.x + " " + p.y + " " + p.z + " " + p.h);
    for (String s : RenderLib.drawn) out.append('\\t').append(s); } }""",
}


def fail(message):
    sys.exit(f"redpower-gate-index: {message}")


def cut(pattern, text, what):
    found = re.findall(pattern, text, re.S | re.M)
    if len(found) != 1:
        fail(f"{what} is there {len(found)} times")
    return found[0]


def sources(reference):
    """Path -> text of the classes to compile."""
    java = dict(STUBS)
    for name in ("MathLib", "Matrix3", "PowerLib", "Quat", "Vector3"):
        java[f"eloraam/core/{name}.java"] = (reference / CORE / f"{name}.java").read_text(encoding="utf-8")
    for name in ("Simple", "Pointer", "Storage", "Array"):
        java[f"eloraam/logic/RenderLogic{name}.java"] = (reference / LOGIC / f"RenderLogic{name}.java").read_text(encoding="utf-8")
    # the decompiler declared one name twice in a switch
    simple = "eloraam/logic/RenderLogicSimple.java"
    block = cut(r"            byte eps;.*?(?=         case 7:)", java[simple], "the second eps")
    java[simple] = java[simple].replace(block, re.sub(r"\beps\b", "torches", block))
    pointer = (reference / LOGIC / "TileLogicPointer.java").read_text(encoding="utf-8")
    origin = cut(r"^   public Vector3 getPointerOrigin\(\) \{.*?^   \}", pointer, "getPointerOrigin")
    java["eloraam/logic/TileLogicPointer.java"] = (
        f"package eloraam.logic; import eloraam.core.*;\npublic class TileLogicPointer extends TileLogic {{\n{origin}\n}}")
    return java


def masks(reference):
    """Name of the array -> the sides each configuration turns off."""
    text = (reference / LOGIC / "TileLogicSimple.java").read_text(encoding="utf-8")
    return {name: [int(n) for n in cut(rf"int\[\] {name} = new int\[\]\{{([\d, ]+)\}}", text, name).split(",")]
            for name in set(MASKS.values())}


def states(kind):
    """(configuration, PowerState, flags, count, maximum) of every state of a gate."""
    _, _, sides, configs, family = KINDS[kind]
    # a table gate keeps only Powered (the sensor uses Active for the time of one method), and so does an array cell
    flags = range(2) if family in ("table", "array") else range(8)
    for config in range(configs):
        if sides is None:
            kept = range(4)  # the sequencer: the number of its lit side
        else:
            mask = sides[config] if isinstance(sides, tuple) else sides
            if kind == "rs_latch" and config > 1:
                mask |= BACK | FRONT  # these two modes keep the lit side in PowerState (TileLogicSimple:237-280)
            kept = [n for n in range(16) if n & ~mask == 0]
        for power in kept:
            for flag in flags:
                for count, most in COUNTS if family == "counter" else ((0, 0),):
                    yield config, power, flag, count, most


def java_tool(name):
    home = os.environ.get("JAVA_HOME") or next((str(p) for p in sorted((Path.home() / ".jdks").glob("jdk-25*"))), None)
    if not home:
        fail("no JAVA_HOME and no ~/.jdks/jdk-25*")
    return f"{home}/bin/{name}"


def ask(reference, lines):
    """What the original's renderers answer to each line, tab-separated."""
    with tempfile.TemporaryDirectory() as folder:
        files = []
        for path, text in sources(reference).items():
            file = Path(folder, "src", path)
            file.parent.mkdir(parents=True, exist_ok=True)
            file.write_text(text, encoding="utf-8")
            files.append(str(file))
        done = subprocess.run([java_tool("javac"), "-nowarn", "-encoding", "UTF-8", "-d", f"{folder}/classes", *files],
                              capture_output=True, text=True)
        if done.returncode:
            fail(f"the original's renderers do not compile:\n{done.stderr[-2000:]}")
        done = subprocess.run([java_tool("java"), "-cp", f"{folder}/classes", "eloraam.logic.Draw"], input="\n".join(lines),
                              capture_output=True, text=True)
        if done.returncode:
            fail(f"the original's renderers stopped:\n{done.stderr[-2000:]}")
    answers = [answer.split("\t") for answer in done.stdout.splitlines()]
    if len(answers) != len(lines):
        fail(f"{len(answers)} answers to {len(lines)} questions")
    return answers


def draw(reference):
    """{(kind, configuration, PowerState, flags, count, maximum): (tile, lit torches, [what stands on the plate])}"""
    off = masks(reference)
    for kind, name in MASKS.items():
        if len(off[name]) != KINDS[kind][3]:
            fail(f"{name} has {len(off[name])} configurations")
    asked = [(kind, *state) for kind in KINDS if KINDS[kind] for state in states(kind)]
    lines = []
    for kind, config, *rest in asked:
        renderer, number_in_it = KINDS[kind][:2]
        deadmap = off[MASKS[kind]][config] if kind in MASKS else config
        lines.append(" ".join(map(str, (renderer, number_in_it, deadmap, *rest))))
    drawn = {}
    for state, (tile, lit, *pieces_drawn) in zip(asked, ask(reference, lines)):
        drawn[state] = (int(tile), int(lit), pieces_drawn)
    return drawn


def sixteenths(value):
    return round(value * 16, 3) + 0.0


def piece(kind, text):
    """((shape, tile, x, y, z, height) in sixteenths, whether a chip is lit, (up, toward FRONT) of a lever's tip)"""
    shape, *numbers = text.split()
    n = [float(value) for value in numbers]
    if shape == "TORCH":
        x, y, z, height = n
        # the picture hangs from the top of a block moved by y, as many rows of it as the height; its first 6 are empty
        return (shape, -1, sixteenths(x + 0.5), sixteenths(y + 1 - height), sixteenths(z + 0.5), sixteenths(height - 6 / 16)), None, None
    if shape == "CHIP":
        x, y, z, tile = n
        dark = next((dark for dark in DARK_CHIPS if tile in (dark, dark + 1)), None)
        if dark is None:
            fail(f"{kind}: a chip with the tile {tile}")
        return (shape, dark, sixteenths(x + 0.5), sixteenths(y + 0.0625), sixteenths(z + 0.5), 2), tile > dark, None
    if shape == "POINTER":
        x, y, z = n
        return (shape, -1, sixteenths(x), sixteenths(y), sixteenths(z), 1.6), None, None
    if shape == "LEVER":
        x, y, z, tip_x, tip_y, tip_z = n
        if abs(tip_z) > 1e-9:
            fail(f"{kind}: the lever leans to RIGHT or LEFT")
        return (shape, -1, sixteenths(x + 0.5), sixteenths(y + 0.5), sixteenths(z + 0.5), 6), None, (round(tip_y, 6), round(tip_x, 6))
    if shape == "BOX" and kind in ("toggle_latch", "light_sensor"):
        x1, y1, z1, x2, y2, z2, tile = n
        shape, tile = ("SENSOR", int(tile)) if kind == "light_sensor" else ("LEVER_BASE", -1)
        measured = (sixteenths(x2 - x1), sixteenths(z2 - z1))
        if measured != SHAPES[shape]:
            fail(f"{kind}: a {shape} of {measured}")
        return (shape, tile, sixteenths((x1 + x2) / 2), sixteenths(y1), sixteenths((z1 + z2) / 2), sixteenths(y2 - y1)), None, None
    return fail(f"{kind}: unknown piece {text}")


def stand(kind, torches, texts, thrown):
    """([(shape, bit, tile, x, y, z, height)], mask of the lit pieces, {the way a lever leans: (up, toward FRONT)}).
    The bits: torches first, then chips and the lever."""
    rows, mask, bit, leans = [], 0, 0, set()
    for text in texts:
        (shape, *geometry), on, lean = piece(kind, text)
        if shape not in ("TORCH", "CHIP", "LEVER"):
            rows.append((shape, -1, *geometry))
            continue
        if shape == "TORCH":
            on = torches >> bit & 1
        elif shape == "LEVER":
            on = thrown
            leans.add(lean)
        mask |= (1 << bit) if on else 0
        rows.append((shape, bit, *geometry))
        bit += 1
    return rows, mask, leans


def pieces(drawn):
    """({kind: {(shape, bit, tile, x, y, z, height): mask of configurations}}, {state: mask of the lit pieces},
    {(whether the lever is thrown, up, toward FRONT)})"""
    table, lit, leans, stands = defaultdict(dict), {}, set(), {}
    for (kind, config, *rest), (_, torches, texts) in drawn.items():
        thrown = bool(rest[1] & POWERED)
        rows, mask, leaning = stand(kind, torches, texts, thrown)
        leans |= {(thrown, *lean) for lean in leaning}
        if stands.setdefault((kind, config), rows) != rows:
            fail(f"{kind}, configuration {config}: the pieces move with the state")
        lit[(kind, config, *rest)] = mask
        for row in rows:
            table[kind][row] = table[kind].get(row, 0) | 1 << config
    return table, lit, leans


def number(value):
    return str(int(value)) if value == int(value) else repr(value)


def constants():
    """Id of each gate -> its constant in GateKind."""
    found = {kind: constant for constant, kind in re.findall(r'^\t([A-Z_]+)\("(\w+)", Family\.', KIND.read_text(encoding="utf-8"), re.M)}
    if list(found) != list(KINDS):
        fail(f"the gates of GateKind are not those of this script: {list(found)}")
    return found


def render(table):
    entries = []
    for kind, constant in constants().items():
        if kind in table:
            rows = ",\n".join(f"\t\t\t\t\tnew Piece(Shape.{shape}, {mask:#b}, {bit}, {tile}, {', '.join(map(number, position))})"
                              for (shape, bit, tile, *position), mask in table[kind].items())
            entries.append(f"\t\t\tMap.entry(GateKind.{constant}, List.of(\n{rows}))")
    return "\tprivate static final Map<GateKind, List<Piece>> PIECES = Map.ofEntries(\n" + ",\n".join(entries) + ");\n"


def place(option):
    """Where GateParts.java keeps the table of an option."""
    return re.compile(rf"(?<=\t// generated by tools/extract/redpower-gate-index\.py {option}; do not edit\n).*?(?=\t// end of the generated table\n)", re.S)


def put(option, text, table, compare):
    """Writes a generated table, or tells whether the one that is there is the same."""
    if len(place(option).findall(text)) != 1:
        fail(f"GateParts.java has no place for the generated table of {option}")
    made = place(option).sub(lambda _: table, text)
    if not compare:
        PARTS.write_text(made, encoding="utf-8")
    elif made != text:
        print(f"redpower-gate-index: the table of GateParts.java differs from the reference ({option})", file=sys.stderr)
        return False
    return True


def parts(drawn, compare):
    table, _, leans = pieces(drawn)
    text = PARTS.read_text(encoding="utf-8")
    for shape, sizes in SHAPES.items():
        if not re.search(rf"^\t\t{shape}\({', '.join(map(number, sizes))}\)[,;]$", text, re.M):
            fail(f"GateParts.java: {shape} is not {sizes}")
    # a dark lever leans to one side by the angle, a thrown one to the other
    lean = math.radians(float(cut(r"LEVER_LEAN = (-?[\d.]+);", text, "LEVER_LEAN")))
    if leans != {(thrown, round(math.cos(lean), 6), round(math.sin(-lean if thrown else lean), 6)) for thrown in (False, True)}:
        fail(f"GateParts.java: LEVER_LEAN is not that of {sorted(leans)}")
    if not put("--parts", text, render(table), compare):
        return 1
    print(f"redpower gate parts OK: {sum(len(rows) for rows in table.values())} pieces of {len(table)} gates")
    return 0


def items(reference, compare):
    """What each item draws: the pieces of the first configuration, at the same places, with a tile and lights of its own."""
    placed = {}
    for (kind, config, *rest), (_, torches, texts) in draw(reference).items():
        if config == 0:
            placed[kind] = stand(kind, torches, texts, bool(rest[1] & POWERED))
    # the turn every item starts with; the renderer of a kind may choose another
    start = int(cut(r"void setMatrixInv\(\) \{\s*this\.context\.setOrientation\(0, (\d)\);",
                    (reference / LOGIC / "RenderLogic.java").read_text(encoding="utf-8"), "setMatrixInv"))
    known = [kind for kind in KINDS if KINDS[kind]]
    lines = [f"Item {renderer} {FAMILIES[renderer] << 8 | number_in_it} {start}" for renderer, number_in_it, *_ in map(KINDS.get, known)]
    rows = {}
    for kind, (tile, torches, *texts, turned) in zip(known, ask(reference, lines)):
        stands, lit, leans = stand(kind, int(torches), texts, False)
        if sorted(stands) != sorted(placed[kind][0]):
            fail(f"{kind}: the pieces of the item are not those of the gate just placed")
        if leans and not all(up > 0 and ahead > 0 for up, ahead in leans):
            fail(f"{kind}: the lever of the item is thrown")
        _, rotation, pointer = turned.split()
        rows[kind] = (int(rotation), int(tile), lit, round(float(pointer) % 1, 6) % 1)
    adv = (reference / LOGIC / "RenderLogicAdv.java").read_text(encoding="utf-8")
    if "setOrientation" in adv or "renderInvWafer" in adv:
        fail("bus_transceiver: its item is more than a model")
    rows["bus_transceiver"] = (start, -1, 0, 0)
    table = ("\tprivate static final Map<GateKind, Item> ITEMS = Map.ofEntries(\n"
             + ",\n".join(f"\t\t\tMap.entry(GateKind.{constant}, new Item({rotation}, {tile}, {lit:#b}, {number(pointer)}))"
                          for kind, constant in constants().items() for rotation, tile, lit, pointer in [rows[kind]]) + ");\n")
    if not put("--items", PARTS.read_text(encoding="utf-8"), table, compare):
        return 1
    print(f"redpower gate items OK: {len(rows)} items")
    return 0


def original_state(kind, config, inputs, outputs, flags, count, most):
    """The state of the original that a GateState stands for."""
    if kind == "sequencer":
        return kind, config, {1 << n: n for n in range(4)}[outputs], flags, count, most
    if KINDS[kind][4] == "table":
        return kind, config, inputs, POWERED if outputs else 0, count, most
    if kind == "rs_latch" and config > 1:
        inputs |= outputs
    return kind, config, inputs, flags, count, most


def check(drawn, file):
    if not file.is_file():
        fail(f"no {file}: run GateIndexTest first")
    lit = pieces(drawn)[1]
    seen, tiles, wrong = set(), set(), []
    for line in file.read_text(encoding="utf-8").splitlines():
        kind, *numbers = line.split("\t")
        config, inputs, outputs, flags, count, most, sheet, tile, ours = map(int, numbers)
        state = original_state(kind, config, inputs, outputs, flags, count, most)
        if state not in drawn:
            wrong.append(f"{state}: a state the original does not have")
            continue
        seen.add(state)
        got = -1 if sheet < 0 else sheet << 8 | tile
        tiles.add(got)
        if got != drawn[state][0]:
            wrong.append(f"{state}: tile {got}, the original's {drawn[state][0]}")
        if ours != lit[state]:
            wrong.append(f"{state}: pieces lit {ours:#b}, the original's {lit[state]:#b}")
    wrong += [f"{state}: not compared" for state in drawn if state not in seen]
    if wrong:
        print(f"redpower-gate-index: {len(wrong)} differences\n" + "\n".join(wrong[:20]), file=sys.stderr)
        return 1
    print(f"redpower gate index OK: {len(seen)} states, {len(tiles - {-1})} tiles")
    return 0


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--reference", type=Path, default=ROOT / ".reference/ftb-retro", help="folder with decompiled-named/")
    parser.add_argument("--check", action="store_true", help="compare, write nothing")
    parser.add_argument("--states", type=Path, default=STATES, help="what GateIndexTest wrote")
    parser.add_argument("--parts", action="store_true", help="the table of GateParts.java instead of the plate tiles")
    parser.add_argument("--items", action="store_true", help="the table of the items in GateParts.java")
    options = parser.parse_args(argv)
    if not options.reference.is_dir():
        print(f"no reference at {options.reference}: nothing extracted")
        return 0
    constants()
    if options.items:
        return items(options.reference, options.check)
    drawn = draw(options.reference)
    if options.parts:
        return parts(drawn, options.check)
    if options.check:
        return check(drawn, options.states)
    tiles = defaultdict(set)
    for (kind, *_), (tile, *_) in drawn.items():
        if tile >= 0:
            tiles[kind].add(tile)
    for kind, found in tiles.items():
        print(f"{kind}\t{len(found)}\t{' '.join(map(str, sorted(found)))}")
    every = set().union(*tiles.values())
    print(f"{len(every)} tiles: {', '.join(f'{sum(tile >> 8 == sheet for tile in every)} of sheet {sheet}' for sheet in range(3))}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
