#!/usr/bin/env python3
"""Writes the animated oil and fuel textures from the frames the original's own effects paint.

The original has no image for these liquids: a class per liquid paints the sprite again every tick. This
tool cuts those classes out of .reference/ into a throwaway folder, compiles them there beside
tools/liquid-frames/Frames.java, runs them and lays the frames out as the game's animated strips. Nothing of
the original's code enters the repository.

Usage (from the repository root, or any folder):
    python3 -I tools/liquid-frames.py [--reference <dir>]           write the strips and their .mcmeta
    python3 -I tools/liquid-frames.py [--reference <dir>] --check   regenerate in memory; exit 1 if a
                                                                    committed file differs or is missing

<dir> holds decompiled-named/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so pass the
main checkout's folder). When it is absent the script says so and exits 0. Needs a JDK: $JAVA_HOME, or the
first ~/.jdks/jdk-25*. Python 3 standard library only.

Fixed numbers (another value gives other files):
    seed 125          the original draws from Math.random(); here from java.util.Random(125), new per effect
    200 ticks         warm-up, thrown away: the effects start from a flat colour
    400 ticks         where the loop is looked for
    32 frames         the loop: the consecutive frames whose last and first differ least (sum of the absolute
                      differences of every channel; the first such window on a tie), so the seam shows least
    frametime 1       the original paints once per tick
"""

import argparse
import os
import subprocess
import sys
import tempfile
from pathlib import Path

TOOLS_DIR = Path(__file__).resolve().parent
ROOT = TOOLS_DIR.parent
TEXTURES_DIR = ROOT / "src/main/resources/assets/good-old-times/textures"

# `python3 -I` leaves the script's folder off sys.path; no bytecode cache in the repository.
sys.dont_write_bytecode = True
sys.path[:0] = [str(TOOLS_DIR), str(TOOLS_DIR / "oracle")]

from oracle import block, put  # noqa: E402
from textures import Canvas  # noqa: E402

SEED = 125
WARM_UP = 200
SEARCHED = 400
LOOP = 32
SIZE = 16
FRAME_BYTES = SIZE * SIZE * 4
MCMETA = b'{"animation": {"frametime": 1}}\n'

CORE = "buildcraft-client-A-core-3.1.5/buildcraft/core/"
ENERGY = "buildcraft-client-B-energy-3.1.5/buildcraft/energy/"
SOURCES = {
    CORE + "TextureLiquidsFX.java": 1,  # file -> calls of Math.random() in it
    ENERGY + "TextureOilFX.java": 0,
    ENERGY + "TextureOilFlowFX.java": 1,
    ENERGY + "TextureFuelFX.java": 0,
}

# texture -> (effect class, times the frame is repeated on each side). The game's fluid renderer samples the
# middle half of a flowing sprite on each face, so a flowing frame is 2 x 2 to keep the size of the pixels.
OUTPUTS = {
    "block/oil_still.png": ("buildcraft.energy.TextureOilFX", 1),
    "block/oil_flow.png": ("buildcraft.energy.TextureOilFlowFX", 2),
    "block/fuel_still.png": ("buildcraft.energy.TextureFuelFX", 1),
    # The original has no flowing fuel (never a block in the world); the game asks for the sprite all the same.
    "block/fuel_flow.png": ("buildcraft.energy.TextureFuelFX", 2),
}


def cut(named, out):
    """Writes the effect classes, without what binds them to the game's window, and stubs of what they name."""
    for path, draws in SOURCES.items():
        text = (named / path).read_text(encoding="utf-8")
        if "public void bind(" in text:
            text = text.replace(block(text, "public void bind("), "")
        for gone in ("import org.lwjgl.opengl.GL11;", "import forge.MinecraftForgeClient;",
                     "import net.minecraft.client.render.texture.TextureManager;"):
            text = text.replace(gone, "")
        if text.count("Math.random()") != draws:
            raise ValueError(f"{path}: {text.count('Math.random()')} calls of Math.random(), expected {draws}")
        put(out, path.split("/", 1)[1], text.replace("Math.random()", "frames.Frames.random()"))
    put(out, "net/minecraft/client/render/texture/DynamicTexture.java", f"""package net.minecraft.client.render.texture;
public class DynamicTexture {{
  public byte[] pixels = new byte[{FRAME_BYTES}]; public boolean anaglyph; public int replicate = 1;
  public DynamicTexture(int sprite) {{ }}
  public void tick() {{ }}
}}""")
    put(out, "forge/ITextureProvider.java", "package forge; public interface ITextureProvider { String getTextureFile(); }")
    # The effects only ask which sprite they paint over, and that does not change what they paint.
    put(out, "buildcraft/energy/BuildCraftEnergy.java", """package buildcraft.energy;
public class BuildCraftEnergy {
  public static class Liquid implements forge.ITextureProvider {
    public int sprite; public int getSprite(int metadata) { return 0; } public String getTextureFile() { return ""; }
  }
  public static final Liquid oilStill = new Liquid(), oilMoving = new Liquid(), fuel = new Liquid();
}""")


def java_home():
    if os.environ.get("JAVA_HOME"):
        return Path(os.environ["JAVA_HOME"])
    found = sorted((Path.home() / ".jdks").glob("jdk-25*"))
    if not found:
        raise FileNotFoundError("no JDK: set JAVA_HOME")
    return found[0]


def paint(named, effects):
    """effect class -> its frames, one per tick, the warm-up included."""
    java = java_home() / "bin"
    with tempfile.TemporaryDirectory(prefix="liquid-frames-") as folder:
        work = Path(folder)
        cut(named, work / "src")
        sources = sorted(str(path) for path in (work / "src").rglob("*.java"))
        subprocess.run([java / "javac", "-nowarn", "-d", work / "classes", *sources, TOOLS_DIR / "liquid-frames/Frames.java"], check=True)
        subprocess.run([java / "java", "-cp", work / "classes", "frames.Frames", str(SEED), str(WARM_UP + SEARCHED), work, *effects], check=True)
        return {effect: split((work / f"{effect}.raw").read_bytes()) for effect in effects}


def split(raw):
    return [raw[i:i + FRAME_BYTES] for i in range(0, len(raw), FRAME_BYTES)]


def difference(one, other):
    """The sum of the absolute differences of every channel of two frames."""
    return sum(abs(a - b) for a, b in zip(one, other, strict=True))


def loop(frames, length):
    """The `length` consecutive frames whose last and first differ least; the first ones on a tie."""
    start = min(range(len(frames) - length + 1), key=lambda i: difference(frames[i + length - 1], frames[i]))
    return frames[start:start + length]


def strip(frames, size, repeat):
    """The frames one below the other, each `size` x `size` one repeated `repeat` times on each side."""
    side = size * repeat
    canvas = Canvas(side, side * len(frames))
    for index, frame in enumerate(frames):
        for y in range(side):
            for x in range(side):
                at = (y % size * size + x % size) * 4
                canvas.set(x, index * side + y, tuple(frame[at:at + 4]))
    return canvas


def generate(named):
    """path under textures/ -> bytes, for every strip and its .mcmeta."""
    painted = paint(named, sorted({effect for effect, _ in OUTPUTS.values()}))
    files = {}
    for path, (effect, repeat) in OUTPUTS.items():
        files[path] = strip(loop(painted[effect][WARM_UP:], LOOP), SIZE, repeat).to_png()
        files[path + ".mcmeta"] = MCMETA
    return files


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--reference", type=Path, default=ROOT / ".reference/ftb-retro", help="folder with decompiled-named/")
    parser.add_argument("--check", action="store_true", help="compare with the committed files instead of writing")
    args = parser.parse_args(argv)
    named = args.reference / "decompiled-named"
    if not named.is_dir():
        print(f"no reference at {args.reference}: nothing done")
        return 0

    stale = []
    for relative, data in generate(named).items():
        path = TEXTURES_DIR / relative
        if path.is_file() and path.read_bytes() == data:
            continue
        if args.check:
            stale.append(relative)
            continue
        path.write_bytes(data)
        print(f"wrote {path.relative_to(ROOT)}")

    if args.check:
        for relative in stale:
            print(f"differs: {relative}", file=sys.stderr)
        if stale:
            print("run: python3 -I tools/liquid-frames.py", file=sys.stderr)
            return 1
        print(f"liquids OK: {len(OUTPUTS)}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
