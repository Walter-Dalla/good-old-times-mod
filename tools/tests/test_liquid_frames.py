#!/usr/bin/env python3
"""Self-test of tools/liquid-frames.py: the choice of the loop and the layout of the strip.

Usage (from any folder):
    python3 -I tools/tests/test_liquid_frames.py

Works on small frames made here. Needs no reference and no JDK. Exit 0 = every case passed, 1 = a case failed.
"""

import importlib.util
import sys
from pathlib import Path

sys.dont_write_bytecode = True  # importing the tool leaves no cache folder in the repository
TOOL = Path(__file__).resolve().parent.parent / "liquid-frames.py"
spec = importlib.util.spec_from_file_location("liquid_frames", TOOL)
tool = importlib.util.module_from_spec(spec)
spec.loader.exec_module(tool)


def frames(*values):
    """One frame of two bytes per value."""
    return [bytes((value, value)) for value in values]


def pixels(*reds):
    """One frame, a pixel per red value."""
    return b"".join(bytes((red, 0, 0, 255)) for red in reds)


def reds(canvas):
    return [[pixel[0] for pixel in row] for row in canvas.pixels]


CASES = {
    # windows of 3 of 0 9 5 1 7 4: 0-5, 9-1, 5-7, 1-4
    "the window whose ends differ least": (tool.loop(frames(0, 9, 5, 1, 7, 4), 3), frames(5, 1, 7)),
    "the first window on a tie": (tool.loop(frames(0, 9, 2, 7, 4), 3), frames(0, 9, 2)),
    "the last window counts": (tool.loop(frames(0, 50, 100, 200, 100), 3), frames(100, 200, 100)),
    "a fall counts as much as a rise": (tool.loop(frames(90, 0, 10, 5), 3), frames(0, 10, 5)),
    "a channel up does not hide one down": (tool.difference(bytes((0, 9)), bytes((9, 0))), 18),
    "frames one below the other": (reds(tool.strip([pixels(1, 2, 3, 4), pixels(5, 6, 7, 8)], 2, 1)), [[1, 2], [3, 4], [5, 6], [7, 8]]),
    "each frame repeated on both sides": (reds(tool.strip([pixels(1, 2, 3, 4), pixels(5, 6, 7, 8)], 2, 2)),
                                          [[1, 2, 1, 2], [3, 4, 3, 4]] * 2 + [[5, 6, 5, 6], [7, 8, 7, 8]] * 2),
    "all four channels": (tool.strip([bytes((1, 2, 3, 4))], 1, 1).pixels, [[(1, 2, 3, 4)]]),
}


def main():
    failed = 0
    for name, (got, wanted) in CASES.items():
        if got == wanted:
            print(f"ok   {name}")
        else:
            failed += 1
            print(f"FAIL {name}: got {got}, expected {wanted}", file=sys.stderr)
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
