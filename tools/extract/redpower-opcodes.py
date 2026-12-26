#!/usr/bin/env python3
"""Writes the instruction table of RedPower 2's processor out of the original's own switch.

Reads TileCPU.executeInsn of the modpack copy under .reference/ and writes tools/tables/redpower-opcodes.json (for the
assembler) and src/main/java/com/goodoldtimes/redpower/control/Opcodes.java (for CpuCore).
Run it from any folder: python3 -I tools/extract/redpower-opcodes.py [--reference <dir>] [--check]

--check writes nothing and exits 1 when one of the two files differs. <dir> holds decompiled-named/ (default
<repo>/.reference/ftb-retro; an agent worktree has none, so pass the main checkout's folder); when it is absent the
script says so and exits 0. Python 3 standard library only.

A label's body is recognised by its shape: which operand reader it calls, which operation, which writer. A body with no
such shape is known by its fingerprint and named in IRREGULAR; CpuCore does it by hand. Any other body stops the script
with the number of the opcode. The mnemonics are names of ours.
"""

import argparse
import hashlib
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
SOURCE = "decompiled-named/RedPowerControl-2.0pr5b2/eloraam/control/TileCPU.java"
TABLE = ROOT / "tools/tables/redpower-opcodes.json"
JAVA = ROOT / "src/main/java/com/goodoldtimes/redpower/control/Opcodes.java"
SCRIPT = "tools/extract/redpower-opcodes.py"

# mode -> (bytes after the opcode, None = one or two by the width of the register; what they are)
MODES = {
    "NONE": (0, "nothing follows"),
    "IMMEDIATE_A": (None, "the value itself, as wide as A"),
    "IMMEDIATE_X": (None, "the value itself, as wide as X and Y"),
    "IMMEDIATE_BYTE": (1, "the value itself, one byte"),
    "IMMEDIATE_WORD": (2, "the value itself, two bytes"),
    "RELATIVE": (1, "a signed distance from the next instruction"),
    "AHEAD": (1, "a distance forward from the next instruction, 0 to 255"),
    "DIRECT": (1, "an address in the first 256 bytes"),
    "DIRECT_X": (1, "the byte plus X; stays in the first 256 bytes when X is 8 bits wide"),
    "DIRECT_Y": (1, "the byte plus Y; stays in the first 256 bytes when Y is 8 bits wide"),
    "STACK": (1, "the byte plus the stack pointer"),
    "RETURN": (1, "the byte plus the return stack pointer"),
    "STACK_INDIRECT_Y": (1, "the word at the byte plus the stack pointer, plus Y"),
    "RETURN_INDIRECT_Y": (1, "the word at the byte plus the return stack pointer, plus Y"),
    "DIRECT_INDIRECT": (1, "the word at an address in the first 256 bytes"),
    "DIRECT_X_INDIRECT": (1, "the word at the byte plus X, always in the first 256 bytes"),
    "DIRECT_INDIRECT_Y": (1, "the word at an address in the first 256 bytes, plus Y"),
    "ABSOLUTE": (2, "an address"),
    "ABSOLUTE_X": (2, "an address plus X"),
    "ABSOLUTE_Y": (2, "an address plus Y"),
    "ABSOLUTE_INDIRECT": (2, "the word at an address"),
    "ABSOLUTE_X_INDIRECT": (2, "the word at an address plus X"),
}

# operand reader of the original -> mode of the address it makes
READERS = {"B": "DIRECT", "BX": "DIRECT_X", "BY": "DIRECT_Y", "BS": "STACK", "BR": "RETURN",
           "BSWY": "STACK_INDIRECT_Y", "BRWY": "RETURN_INDIRECT_Y", "BW": "DIRECT_INDIRECT", "BXW": "DIRECT_X_INDIRECT",
           "BWY": "DIRECT_INDIRECT_Y", "W": "ABSOLUTE", "WX": "ABSOLUTE_X", "WY": "ABSOLUTE_Y",
           "WW": "ABSOLUTE_INDIRECT", "WXW": "ABSOLUTE_X_INDIRECT"}

# operation with the memory -> (ours, mnemonic, the width that gives the negative flag)
WITH_MEMORY = {"or": ("OR", "ora", "A"), "and": ("AND", "and", "A"), "eor": ("EXCLUSIVE_OR", "eor", "A"),
               "adc": ("ADD", "adc", "A"), "sbc": ("SUBTRACT", "sbc", "A"), "bit": ("BIT_TEST", "bit", "A"),
               "mul": ("MULTIPLY", "mul", "NONE"), "div": ("DIVIDE", "div", "NONE"),
               "tsb": ("TEST_AND_SET", "tsb", "NONE"), "trb": ("TEST_AND_CLEAR", "trb", "NONE")}
ON_MEMORY = {"asl": ("SHIFT_LEFT", "asl"), "lsr": ("SHIFT_RIGHT", "lsr"), "rol": ("ROTATE_LEFT", "rol"),
             "ror": ("ROTATE_RIGHT", "ror"), "inc": ("INCREMENT", "inc"), "dec": ("DECREMENT", "dec")}
BRANCHES = {"!flagN": ("PLUS", "bpl"), "flagN": ("MINUS", "bmi"), "!flagO": ("NO_OVERFLOW", "bvc"),
            "flagO": ("OVERFLOW", "bvs"), "!flagC": ("NO_CARRY", "bcc"), "flagC": ("CARRY", "bcs"),
            "!flagZ": ("NOT_ZERO", "bne"), "flagZ": ("ZERO", "beq"), "true": ("ALWAYS", "bra")}
FLAGS = {"flagC": ("CARRY", "c"), "flagID": ("INTERRUPT", "i"), "flagD": ("DECIMAL", "d"), "flagO": ("OVERFLOW", "v")}

# opcode -> (fingerprint of the body, operation, mnemonic, mode, width of the register, width of the negative flag)
IRREGULAR = {
    0: ("3259d117a003", "BREAK", "brk", "NONE", "NONE", "NONE"),
    2: ("cd42db27649b", "THREAD_JUMP", "nxt", "NONE", "NONE", "NONE"),
    8: ("bc636722b955", "PUSH_FLAGS", "php", "NONE", "NONE", "NONE"),
    10: ("1ba9e0f63710", "SHIFT_LEFT_A", "asl", "NONE", "A", "A"),
    11: ("d35f3476c115", "RETURN_PUSH_I", "rhi", "NONE", "NONE", "NONE"),
    26: ("acdd7b0a38e2", "INCREMENT_A", "inc", "NONE", "A", "A"),
    27: ("d3d169a1e140", "RETURN_PUSH_X", "rhx", "NONE", "X", "NONE"),
    32: ("cc03db1ca525", "CALL", "jsr", "ABSOLUTE", "NONE", "NONE"),
    34: ("a1361ea3f0fd", "THREAD_ENTER", "ent", "ABSOLUTE", "NONE", "NONE"),
    40: ("767b27d97c88", "PULL_FLAGS", "plp", "NONE", "NONE", "NONE"),
    42: ("c062c8d8170a", "ROTATE_LEFT_A", "rol", "NONE", "A", "A"),
    43: ("cd0827029e9e", "RETURN_PULL_I", "rli", "NONE", "NONE", "X"),
    58: ("2537126c606e", "DECREMENT_A", "dec", "NONE", "A", "A"),
    59: ("730907c3edfc", "RETURN_PULL_X", "rlx", "NONE", "X", "X"),
    64: ("694e5039c451", "RETURN_FROM_BREAK", "rti", "NONE", "NONE", "NONE"),
    66: ("8d1bbfac44df", "THREAD_LOAD_A", "nxa", "NONE", "A", "NONE"),
    68: ("44a2254579f6", "RETURN_PUSH_WORD", "rea", "IMMEDIATE_WORD", "NONE", "NONE"),
    72: ("9444d6eda3d3", "PUSH_A", "pha", "NONE", "A", "NONE"),
    74: ("23032da9e99f", "SHIFT_RIGHT_A", "lsr", "NONE", "A", "A"),
    75: ("55aeaaab8899", "RETURN_PUSH_A", "rha", "NONE", "A", "NONE"),
    76: ("38c2a7e4a7a8", "JUMP", "jmp", "ABSOLUTE", "NONE", "NONE"),
    84: ("d23e55cdfdf6", "RETURN_PUSH_WORD", "rea", "DIRECT_INDIRECT", "NONE", "NONE"),
    90: ("80212f84d9b0", "PUSH_Y", "phy", "NONE", "X", "NONE"),
    91: ("671016013b7c", "RETURN_PUSH_Y", "rhy", "NONE", "X", "NONE"),
    92: ("773845b07316", "X_TO_I", "txi", "NONE", "X", "X"),
    96: ("d65db8b837fd", "RETURN", "rts", "NONE", "NONE", "NONE"),
    98: ("1fc5ba5132cf", "PUSH_WORD", "pea", "AHEAD", "NONE", "NONE"),
    104: ("eaa845fac9c4", "PULL_A", "pla", "NONE", "A", "A"),
    106: ("5657c549a673", "ROTATE_RIGHT_A", "ror", "NONE", "A", "A"),
    107: ("67dfee8841a4", "RETURN_PULL_A", "rla", "NONE", "A", "A"),
    108: ("72ae1fcd5caa", "JUMP", "jmp", "ABSOLUTE_INDIRECT", "NONE", "NONE"),
    122: ("b2e8091679fc", "PULL_Y", "ply", "NONE", "X", "X"),
    123: ("09bb5027c4b9", "RETURN_PULL_Y", "rly", "NONE", "X", "X"),
    124: ("d93c62b11f77", "JUMP", "jmp", "ABSOLUTE_X_INDIRECT", "NONE", "NONE"),
    130: ("44f68d2e3077", "RETURN_PUSH_WORD", "rea", "AHEAD", "NONE", "NONE"),
    136: ("0b0361053812", "DECREMENT_Y", "dey", "NONE", "X", "A"),
    137: ("9e91fe5cf351", "BIT_TEST_IMMEDIATE", "bit", "IMMEDIATE_A", "A", "NONE"),
    138: ("edf5195a8ddb", "X_TO_A", "txa", "NONE", "A", "A"),
    139: ("16b3c70901d2", "X_TO_R", "txr", "NONE", "X", "X"),
    143: ("66d3ecc06a78", "CLEAR_HIGH_HALVES", "zea", "NONE", "NONE", "NONE"),
    152: ("48ab91575f99", "Y_TO_A", "tya", "NONE", "A", "X"),
    154: ("65f6cb7565d5", "X_TO_S", "txs", "NONE", "X", "X"),
    155: ("b0aaa181bf94", "X_TO_Y", "txy", "NONE", "X", "X"),
    159: ("81fba3ddd083", "EXTEND_SIGN", "sea", "NONE", "A", "NONE"),
    168: ("4123b3f8b297", "A_TO_Y", "tay", "NONE", "X", "X"),
    170: ("fb5d1ae37adc", "A_TO_X", "tax", "NONE", "X", "X"),
    171: ("bafbdd3d4080", "R_TO_X", "trx", "NONE", "X", "X"),
    175: ("237ca3888390", "D_TO_A", "tda", "NONE", "A", "A"),
    186: ("13f806a66c61", "S_TO_X", "tsx", "NONE", "X", "X"),
    187: ("7dbe36143972", "Y_TO_X", "tyx", "NONE", "X", "X"),
    191: ("1614599b2975", "A_TO_D", "tad", "NONE", "A", "A"),
    194: ("47fd68a32430", "CLEAR_FLAGS", "rep", "IMMEDIATE_BYTE", "NONE", "NONE"),
    200: ("fc6e88b9381f", "INCREMENT_Y", "iny", "NONE", "X", "A"),
    202: ("67206078932e", "DECREMENT_X", "dex", "NONE", "X", "A"),
    203: ("9162cf0830ad", "WAIT", "wai", "NONE", "NONE", "NONE"),
    207: ("03f7213e8882", "PULL_D", "pld", "NONE", "A", "NONE"),
    212: ("69c68b834f8f", "PUSH_WORD", "pea", "DIRECT_INDIRECT", "NONE", "NONE"),
    218: ("cb5c813c5387", "PUSH_X", "phx", "NONE", "X", "NONE"),
    219: ("1a06958a8f9b", "HALT", "stp", "NONE", "NONE", "NONE"),
    220: ("7c47267571fb", "I_TO_X", "tix", "NONE", "X", "X"),
    223: ("8a1d78f3adf0", "PUSH_D", "phd", "NONE", "A", "NONE"),
    226: ("1b815810100a", "SET_FLAGS", "sep", "IMMEDIATE_BYTE", "NONE", "NONE"),
    232: ("437590ff050b", "INCREMENT_X", "inx", "NONE", "X", "A"),
    234: ("e3b0c44298fc", "NOTHING", "nop", "NONE", "NONE", "NONE"),
    235: ("bc489bd73e61", "EXCHANGE_HALVES", "xba", "NONE", "A", "NONE"),
    239: ("2f6b654238cf", "MEMORY_MAP", "mmu", "IMMEDIATE_BYTE", "NONE", "NONE"),
    244: ("623cce2be4ef", "PUSH_WORD", "pea", "IMMEDIATE_WORD", "NONE", "NONE"),
    250: ("ec30255d4175", "PULL_X", "plx", "NONE", "X", "X"),
    251: ("b4f8cbf4078a", "EXCHANGE_EMULATION", "xce", "NONE", "NONE", "NONE"),
    252: ("feb6ea930843", "CALL", "jsr", "ABSOLUTE_X_INDIRECT", "NONE", "NONE"),
}
# The one number with no label: the switch does nothing.
NO_LABEL = (255, "NOTHING", "und")


def stop(message):
    sys.exit("redpower-opcodes: " + message)


def cut(text, head):
    """The inside of the braces that follow a head."""
    if text.count(head) != 1:
        stop("not once in TileCPU.java: " + head)
    start = text.index("{", text.index(head)) + 1
    depth, i = 1, start
    while depth:
        depth += {"{": 1, "}": -1}.get(text[i], 0)
        i += 1
    return text[start:i - 1]


def bodies(text):
    """What each label does, by number, and whether the default branch does nothing. A body with no break runs on
    into the next label; that is accepted only when the next one is empty, and nothing of it is added."""
    switch = cut(cut(text, "public void executeInsn()"), "switch (insn)")
    parts = re.split(r"^ {9}(case \d+|default):", switch, flags=re.M)
    if parts[0].strip():
        stop("text before the first label")
    found, order = {}, []
    for label, body in zip(parts[1::2], parts[2::2]):
        body = re.sub(r"\s+", " ", body).replace("this.", "").strip()
        if body.startswith("{") and body.endswith("}"):
            body = body[1:-1].strip()
        ends = body.endswith("break;")
        body = body[:-len("break;")].strip() if ends else body
        if "break;" in body or "return" in body:
            stop("a jump inside %s" % label)
        number = -1 if label == "default" else int(label[5:])
        if number in found:
            stop("opcode %d has two labels" % number)
        found[number] = body
        order.append((number, ends))
    for (number, ends), (following, _) in zip(order, order[1:]):
        if not ends and found[following]:
            stop("opcode %d runs on into opcode %d, which does something" % (number, following))
    if found.pop(-1, None) != "":
        stop("the default branch is missing or does something")
    missing = [number for number in range(256) if number not in found]
    if missing != [NO_LABEL[0]] or len(found) != 255:
        stop("labels missing: %s, only %d may be" % (missing, NO_LABEL[0]))
    return found


def shape(body):
    """(operation, mnemonic, mode, width, width of the negative flag) of a regular body, or None."""
    reader = r"read(%s)\(\)" % "|".join(sorted(READERS, key=len, reverse=True))
    if m := re.fullmatch(r"i_(\w+)\(readM\((?:%s)?\)\);" % reader, body):
        if m[1] in WITH_MEMORY:
            operation, mnemonic, flags = WITH_MEMORY[m[1]]
            return operation, mnemonic, READERS[m[2]] if m[2] else "IMMEDIATE_A", "A", flags
    if m := re.fullmatch(r"i_(\w+)\(%s\);" % reader, body):
        if m[1] in ON_MEMORY:
            return *ON_MEMORY[m[1]], READERS[m[2]], "A", "A"
    if m := re.fullmatch(r"reg([AXY]) = read([MX])\((?:%s)?\); (upNZX?)\((?:reg(\w))?\);" % reader, body):
        width = "A" if m[2] == "M" else "X"
        # Without an argument the flags come from A.
        if width == ("A" if m[1] == "A" else "X") and (m[5] or "A") == m[1]:
            return ("LOAD_" + m[1], "ld" + m[1].lower(), READERS[m[3]] if m[3] else "IMMEDIATE_" + width, width,
                    "X" if m[4] == "upNZX" else "A")
    if m := re.fullmatch(r"write([MX])\(%s, (?:reg([AXY])|0)\);" % reader, body):
        width = "A" if m[1] == "M" else "X"
        if width == ("X" if m[3] in ("X", "Y") else "A"):
            return "STORE_" + (m[3] or "ZERO"), "st" + (m[3] or "z").lower(), READERS[m[2]], width, "NONE"
    if m := re.fullmatch(r"i_cmp(x?)\(reg([AXY]), read([MX])\((?:%s)?\)\);" % reader, body):
        width = "A" if m[3] == "M" else "X"
        if width == ("A" if m[2] == "A" else "X"):
            return ("COMPARE_" + m[2], "cmp" if m[2] == "A" else "cp" + m[2].lower(),
                    READERS[m[4]] if m[4] else "IMMEDIATE_" + width, width, "X" if m[1] else "A")
    if (m := re.fullmatch(r"i_brc\((.+)\);", body)) and m[1] in BRANCHES:
        name, mnemonic = BRANCHES[m[1]]
        return "BRANCH_" + name, mnemonic, "RELATIVE", "NONE", "NONE"
    if (m := re.fullmatch(r"(flag\w+) = (true|false);", body)) and m[1] in FLAGS:
        name, letter = FLAGS[m[1]]
        value = m[2] == "true"
        return ("SET_" if value else "CLEAR_") + name, ("se" if value else "cl") + letter, "NONE", "NONE", "NONE"
    return None


def operand_bytes(body):
    """The bytes a body reads after its opcode, by its calls: None = by the width of a register."""
    if re.search(r"read[MX]\(\)", body):
        return None
    calls = re.findall(r"read(\w+)\(\)", body) + ["B"] * body.count("i_brc(")
    count = sum(1 if name.startswith("B") else 2 for name in calls)
    return count + 2 * body.count("readW(regPC)")


def rows(text):
    out, irregular = [], dict(IRREGULAR)
    for number, body in sorted(bodies(text).items()):
        row = shape(body)
        regular = row is not None
        known = irregular.pop(number, None)
        fingerprint = hashlib.sha256(body.encode()).hexdigest()[:12]
        if regular and known:
            stop("opcode %d is regular and also in IRREGULAR" % number)
        if not regular:
            if not known or known[0] != fingerprint:
                stop("opcode %d has a body that is not known, fingerprint %s" % (number, fingerprint))
            row = known[1:]
        if MODES[row[2]][0] != operand_bytes(body):
            stop("opcode %d reads %s bytes, not those of %s" % (number, operand_bytes(body), row[2]))
        out.append((number, regular, *row))
    if irregular:
        stop("no such label: %s" % sorted(irregular))
    out.append((NO_LABEL[0], False, *NO_LABEL[1:], "NONE", "NONE", "NONE"))
    names = [(row[3], row[4]) for row in out]
    twice = sorted({name for name in names if names.count(name) > 1})
    if twice:
        stop("the assembler cannot tell apart %s" % twice)
    return out


def table_text(found):
    lines = ['{', '\t"comment": "Written by %s; do not edit. bytes = what follows the opcode when the register named '
             'by width (A, or X for X and Y) is 8 and when it is 16 bits wide",' % SCRIPT, '\t"modes": {']
    lines += ['\t\t%s: %s%s' % (json.dumps(mode), json.dumps(what), "," if mode != list(MODES)[-1] else "")
              for mode, (_, what) in MODES.items()]
    lines += ['\t},', '\t"opcodes": [']
    for number, regular, operation, mnemonic, mode, width, flags in found:
        count = MODES[mode][0]
        entry = {"opcode": number, "mnemonic": mnemonic, "mode": mode,
                 "bytes": [1, 2] if count is None else [count] * 2, "width": width, "flags": flags,
                 "operation": operation, "irregular": not regular}
        lines.append("\t\t%s%s" % (json.dumps(entry), "," if number < 255 else ""))
    return "\n".join(lines + ["\t]", "}"]) + "\n"


def constants(names):
    """The names of an enum, folded at 120 columns."""
    lines, line = [], "\t\t"
    for i, name in enumerate(names):
        piece = name + ("," if i < len(names) - 1 else "")
        if len(line.expandtabs(4)) + len(piece) > 118:
            lines.append(line.rstrip())
            line = "\t\t"
        line += piece + " "
    return "\n".join(lines + [line.rstrip()])


def java_text(found):
    operations = [list(dict.fromkeys(row[2] for row in found if row[1] == regular)) for regular in (True, False)]
    modes = ",\n".join("\t\t/** %s. */\n\t\t%s" % (what[0].upper() + what[1:], mode)
                       for mode, (_, what) in MODES.items())
    table = "\n".join("\t\t\t%s(Operation.%s, Mode.%s, Width.%s, Width.%s)%s // %d %s"
                      % ("regular" if regular else "irregular", operation, mode, width, flags,
                         "," if number < 255 else "", number, mnemonic)
                      for number, regular, operation, mnemonic, mode, width, flags in found)
    return """package com.goodoldtimes.redpower.control;

/**
 * The 256 instructions of the processor of RedPower 2, as its own switch has them, defects included. No Minecraft
 * class. Written by {@code %s}; do not edit: {@code --check} compares it with the original.
 */
public final class Opcodes {
	/** What an instruction does. First those that differ only in where the operand is, then the others. */
	public enum Operation {
%s,

%s
	}

	/** What follows the opcode, and the value or the address it makes. */
	public enum Mode {
%s
	}

	/** The register whose width counts: A, or X for both X and Y. */
	public enum Width {
		NONE, A, X
	}

	/**
	 * One instruction.
	 *
	 * @param width   how wide the value is that it reads or writes
	 * @param flags   the width whose top bit gives the negative flag; it is not always that of the value
	 * @param regular whether the original does it as one of the few shapes many instructions share
	 */
	public record Row(Operation operation, Mode mode, Width width, Width flags, boolean regular) {
	}

	private static final Row[] ROWS = {
%s
	};

	private Opcodes() {
	}

	/** The instruction of an opcode from 0 to 255. */
	public static Row of(int opcode) {
		return ROWS[opcode];
	}

	private static Row regular(Operation operation, Mode mode, Width width, Width flags) {
		return new Row(operation, mode, width, flags, true);
	}

	private static Row irregular(Operation operation, Mode mode, Width width, Width flags) {
		return new Row(operation, mode, width, flags, false);
	}
}
""" % (SCRIPT, constants(operations[0]), constants(operations[1]), modes, table)


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n", 1)[0])
    parser.add_argument("--reference", type=Path, default=ROOT / ".reference/ftb-retro")
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    if not args.reference.is_dir():
        print("redpower-opcodes: no reference at %s, nothing done" % args.reference)
        return
    found = rows((args.reference / SOURCE).read_text())
    count = sum(1 for row in found if not row[1])
    texts = {TABLE: table_text(found), JAVA: java_text(found)}
    for path, text in texts.items():
        if args.check:
            if not path.is_file() or path.read_text() != text:
                stop("%s differs; run the script without --check" % path.relative_to(ROOT))
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(text)
    print("opcodes OK: %d, irregular %d" % (len(found), count))


if __name__ == "__main__":
    main()
