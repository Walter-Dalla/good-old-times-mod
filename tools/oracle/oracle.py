"""Helpers of the case scripts, which cut the original's own methods out of .reference/ into a throwaway
folder. A case imports it with bytecode writing off, so a run leaves nothing in the repository:

    import sys
    sys.dont_write_bytecode = True
    sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
    from oracle import block, put
"""
from pathlib import Path


def block(text, head):
    """The text of a method or class, from its head to the matching brace."""
    start = text.index(head)
    i = text.index("{", start)
    depth = 0
    while True:
        depth += {"{": 1, "}": -1}.get(text[i], 0)
        i += 1
        if depth == 0:
            return text[start:i]


def put(out, path, text):
    """Writes one source file of the work folder, with the folders it needs."""
    file = Path(out) / path
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(text)
