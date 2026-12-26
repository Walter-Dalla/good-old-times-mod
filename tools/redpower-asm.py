#!/usr/bin/env python3
"""Assembler for the processor of RedPower 2's computer, and the Forth compiler that builds the system disk with it.

    python3 -I tools/redpower-asm.py <source>... -o <file>        assembles the sources, in order, into one file
    python3 -I tools/redpower-asm.py <source>... --check <file>   assembles in memory; exits 1 when the file differs
    python3 -I tools/redpower-asm.py --self-test                  assembles one line per row of the opcode table

The instructions, their modes and their sizes come from tools/tables/redpower-opcodes.json and from nowhere else.
Python 3 standard library only. An error names the file and the line and exits 1; a wrong call exits 2.

ASSEMBLER (a source ending in .s, and what is between CODE and END-CODE of a Forth source). One statement per line;
";" starts a comment.
    name = expression      a constant
    label:                 the address of what follows; @label: is known only until the next label without "@"
    .org address           where the program is in memory; only before the first byte
    .a8 .a16 .x8 .x16      how wide A, or X and Y, are from here on: it sizes "#" operands and emits nothing
    .byte e, "text", ...   .word e, ...   .fill count, value   .align size (zeros up to a multiple of the size)
Operands, by the mode of the table:
    #e        the value itself            e         an address; one below 256 already known takes the short mode
    e,x e,y   indexed                     e,s e,r   from the stack pointer, from the return stack pointer
    (e)       the word at an address      (e,x) (e),y (e,s),y (e,r),y
<e forces the short mode and !e the long one; bra, pea and rea take the target itself when it is given bare.
Expressions: decimal, $hex, 'c', labels, * (the address of the statement), + - * / & | << >> and parentheses.

FORTH (a source ending in .fs), compiled to threaded code as the running system compiles it:
    : NAME words ;         a word: header, "ent", the addresses of its words, EXIT
    CODE NAME ... END-CODE a word in machine code
    e CONSTANT NAME        e VARIABLE NAME (e = its first value)
    IMMEDIATE              marks the last word        HEADLESS   the next word gets no header
    \\ comment  ( comment )
In a definition: numbers, $hex, 'c', words, labels and constants (compiled as numbers), IF ELSE THEN BEGIN UNTIL AGAIN
WHILE REPEAT DO ?DO LOOP +LOOP LEAVE RECURSE, ." text" and " text", ' NAME (its address as a number), POSTPONE NAME
(the word itself, for the names of this list). The names (lit), (branch), (?branch), (do), (?do), (loop), (+loop),
(leave), UNLOOP, EXIT, (.") and (") must be defined by the sources. A label of the word NAME is written `NAME` in assembler.
A header is: 0, the name, 0, a byte of flags, the address of the word defined before; the word follows. The label
LATEST is the last word that has a header.
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TABLE = ROOT / "tools/tables/redpower-opcodes.json"

IMMEDIATE_FLAG = 1
# Mode of the table -> the shape of its operand; two modes of one shape are the short and the long form.
SHAPES = {
    "NONE": "", "IMMEDIATE_A": "#", "IMMEDIATE_X": "#", "IMMEDIATE_BYTE": "#", "IMMEDIATE_WORD": "#",
    "RELATIVE": "to", "AHEAD": "to", "DIRECT": "e", "ABSOLUTE": "e", "DIRECT_X": "e,x", "ABSOLUTE_X": "e,x",
    "DIRECT_Y": "e,y", "ABSOLUTE_Y": "e,y", "STACK": "e,s", "RETURN": "e,r", "STACK_INDIRECT_Y": "(e,s),y",
    "RETURN_INDIRECT_Y": "(e,r),y", "DIRECT_INDIRECT": "(e)", "ABSOLUTE_INDIRECT": "(e)", "DIRECT_X_INDIRECT": "(e,x)",
    "ABSOLUTE_X_INDIRECT": "(e,x)", "DIRECT_INDIRECT_Y": "(e),y",
}
LONG = {"ABSOLUTE", "ABSOLUTE_X", "ABSOLUTE_Y", "ABSOLUTE_INDIRECT", "ABSOLUTE_X_INDIRECT"}
TOKEN = re.compile(r"\s*(?:(\$[0-9A-Fa-f]+|\d+)|'(.)'|`([^`\s]+)`|(@?[A-Za-z_][A-Za-z0-9_.]*)|(<<|>>|[-+*/&|()]))")
LABEL = re.compile(r"(@?[A-Za-z_][A-Za-z0-9_.]*)\s*(:|=)")


class SourceError(Exception):
    pass


def fail(where, text):
    raise SourceError("%s:%d: %s" % (where[0], where[1], text))


def load_table():
    """mnemonic -> shape -> the rows of that shape, as the table gives them."""
    rows = {}
    for row in json.loads(TABLE.read_text())["opcodes"]:
        if row["mode"] not in SHAPES:
            sys.exit("redpower-asm.py: a mode of the table is unknown: " + row["mode"])
        rows.setdefault(row["mnemonic"], {}).setdefault(SHAPES[row["mode"]], []).append(row)
    return rows


class Assembler:
    """Two passes over the same statements; the second knows every label and must give the same addresses."""

    def __init__(self, table):
        self.table = table
        self.symbols = {}
        self.final = False
        self.known = True
        self.reset()

    def reset(self):
        self.out = bytearray()
        self.origin = 0
        self.scope = ""
        self.wide_a = self.wide_x = False
        self.defined = set()

    @property
    def here(self):
        return self.origin + len(self.out)

    # --- symbols and expressions ---

    def define(self, name, value, where):
        if name.startswith("@"):
            name = self.scope + name
        if name in self.defined:
            fail(where, "defined twice: " + name)
        if self.final and self.symbols.get(name) != value:
            fail(where, "moved between the two passes: " + name)
        self.defined.add(name)
        self.symbols[name] = value

    def lookup(self, name, where):
        """The value, or None in the first pass when it comes later."""
        if name.startswith("@"):
            name = self.scope + name
        if self.final and name not in self.symbols:
            fail(where, "unknown name: " + name)
        # Only what is above this line may choose a size, so that both passes choose alike.
        self.known &= name in self.defined
        return self.symbols.get(name) if self.final or name in self.defined else None

    def evaluate(self, text, where):
        """The value of an expression; 0 in the first pass when it needs a later name. self.known says which."""
        self.known = True
        tokens, at = [], 0
        while at < len(text.rstrip()):
            match = TOKEN.match(text, at)
            if not match:
                fail(where, "not an expression: " + text)
            number, char, word, name, sign = match.groups()
            if number:
                tokens.append(int(number[1:], 16) if number[0] == "$" else int(number))
            elif char:
                tokens.append(ord(char))
            elif word or name:
                value = self.lookup("`" + word if word else name, where)
                tokens.append(0 if value is None else value)
            else:
                tokens.append(sign)
            at = match.end()
        self.tokens, self.where, self.text = tokens, where, text
        value = self.binary(0)
        if self.tokens:
            fail(where, "not an expression: " + text)
        return value

    LEVELS = (("|",), ("&",), ("<<", ">>"), ("+", "-"), ("*", "/"))

    def binary(self, level):
        if level == len(self.LEVELS):
            return self.unary()
        left = self.binary(level + 1)
        while self.tokens and self.tokens[0] in self.LEVELS[level]:
            sign = self.tokens.pop(0)
            right = self.binary(level + 1)
            if sign == "/" and right == 0:
                if self.final:
                    fail(self.where, "division by zero: " + self.text)
                right = 1
            left = {"|": lambda: left | right, "&": lambda: left & right, "<<": lambda: left << right, ">>": lambda: left >> right,
                    "+": lambda: left + right, "-": lambda: left - right, "*": lambda: left * right, "/": lambda: left // right}[sign]()
        return left

    def unary(self):
        token = self.tokens.pop(0) if self.tokens else None
        if token == "-":
            return -self.unary()
        if token == "*":
            return self.here
        if token == "(":
            value = self.binary(0)
            if not self.tokens or self.tokens.pop(0) != ")":
                fail(self.where, "a parenthesis is open: " + self.text)
            return value
        if not isinstance(token, int):
            fail(self.where, "not an expression: " + self.text)
        return token

    # --- output ---

    def emit(self, value, size, where):
        low = -(1 << 8 * size - 1)
        if not low <= value < 1 << 8 * size:
            if self.final:
                fail(where, "%d does not fit in %d byte(s)" % (value, size))
            value = 0
        self.out += (value & (1 << 8 * size) - 1).to_bytes(size, "little")

    def statement(self, line, where):
        line = strip_comment(line)
        while match := LABEL.match(line):
            name, kind = match.groups()
            rest = line[match.end():]
            if kind == "=":
                value = self.evaluate(rest, where)
                if not self.known:
                    fail(where, "a constant needs names that are above it: " + rest.strip())
                self.define(name, value, where)
                return
            self.define(name, self.here, where)
            if not name.startswith("@"):
                self.scope = name
            line = rest.strip()
        if line:
            word, _, operand = line.partition(" ")
            if word.startswith("."):
                self.directive(word, operand.strip(), where)
            else:
                self.instruction(word, operand.strip(), where)

    def directive(self, word, operand, where):
        if word in (".a8", ".a16", ".x8", ".x16") and not operand:
            setattr(self, "wide_" + word[1], word.endswith("16"))
        elif word == ".org":
            value = self.evaluate(operand, where)
            if self.out or not self.known:
                fail(where, ".org goes before the first byte, with a known address")
            self.origin = value
        elif word in (".byte", ".word"):
            for part in split(operand):
                if word == ".byte" and len(part) > 1 and part[0] == part[-1] == '"':
                    self.out += ascii_bytes(part[1:-1], where)
                else:
                    self.emit(self.evaluate(part, where), 1 if word == ".byte" else 2, where)
        elif word == ".fill" and len(split(operand)) == 2:
            count, value = split(operand)
            count = self.evaluate(count, where)
            if not self.known or count < 0:
                fail(where, ".fill needs a count that is known and not negative")
            for _ in range(count):
                self.emit(self.evaluate(value, where), 1, where)
        elif word == ".align":
            size = self.evaluate(operand, where)
            if not self.known or size < 1:
                fail(where, ".align needs a size that is known and not zero")
            self.out += bytes(-len(self.out) % size)
        else:
            fail(where, "unknown directive: %s %s" % (word, operand))

    def instruction(self, mnemonic, operand, where):
        shapes = self.table.get(mnemonic)
        if shapes is None:
            fail(where, "unknown instruction: " + mnemonic)
        shape, text, force = parse_operand(operand)
        if shape == "e" and "to" in shapes and not force:
            shape = "to"
        rows = shapes.get(shape)
        if not rows:
            fail(where, "%s has no such mode: %s" % (mnemonic, operand or "no operand"))
        value = self.evaluate(text, where) if shape else 0
        short = [row for row in rows if row["mode"] not in LONG]
        long = [row for row in rows if row["mode"] in LONG]
        fits = self.known and 0 <= value < 256 and force != "!" or force == "<"
        row = (short if short and (fits or not long) else long or short)[0]
        if force == "!" and row in short or force == "<" and row in long:
            fail(where, "%s has no such mode: %s" % (mnemonic, operand))
        wide = {"A": self.wide_a, "X": self.wide_x, "NONE": False}[row["width"]]
        size = row["bytes"][wide]
        self.out.append(row["opcode"])
        if shape == "to":
            value -= self.here + 1
            limits = (-128, 127) if row["mode"] == "RELATIVE" else (0, 255)
            if self.final and not limits[0] <= value <= limits[1]:
                fail(where, "%s cannot reach %s: %d" % (mnemonic, text, value))
            self.out.append(value & 0xFF)
        elif shape:
            if shape != "#" and not 0 <= value < 1 << 8 * size and self.final:
                fail(where, "no address of %d byte(s): %d" % (size, value))
            self.emit(value, size, where)


def strip_comment(line):
    quote = None
    for at, char in enumerate(line):
        if quote:
            if char == quote:
                quote = None
        elif char == '"' or char == "'" and line[at + 2:at + 3] == "'":
            # Of 'c' only the first quote opens; what is quoted may be a ";".
            quote = char
        elif char == ";":
            return line[:at].strip()
    return line.strip()


def split(text):
    """The parts between commas, a comma in quotes left alone."""
    parts = re.findall(r'(?:"[^"]*"|\'.\'|[^,])+', text)
    return [part.strip() for part in parts]


def ascii_bytes(text, where):
    try:
        return text.encode("ascii")
    except UnicodeEncodeError:
        fail(where, "only ASCII: " + text)


def parse_operand(operand):
    """(shape, expression, "<" or "!" or "")"""
    if not operand:
        return "", "", ""
    if operand[0] == "#":
        return "#", operand[1:], ""
    text = operand
    shape = "e"
    for ending in ("(e,s),y", "(e,r),y", "(e,x)", "(e),y", "e,x", "e,y", "e,s", "e,r"):
        before, after = ending.split("e")
        pattern = re.escape(before) + r"(.+)" + re.escape(after).replace(",", r"\s*,\s*")
        match = re.fullmatch(pattern, text)
        if match and balanced(match.group(1)):
            shape, text = ending, match.group(1)
            break
    else:
        if text[0] == "(" and text[-1] == ")" and balanced(text[1:-1]):
            shape, text = "(e)", text[1:-1]
    text = text.strip()
    force = text[0] if text[:1] in ("<", "!") else ""
    return shape, text[len(force):], force


def balanced(text):
    depth = 0
    for char in text:
        depth += {"(": 1, ")": -1}.get(char, 0)
        if depth < 0:
            return False
    return depth == 0


class Forth:
    """Compiles one Forth source through the assembler; run once per pass."""

    def __init__(self, asm, state):
        self.asm = asm
        # Shared by the sources: the last word with a header, and its place for IMMEDIATE.
        self.state = state

    def compile(self, name, text):
        self.lines = text.split("\n")
        self.file, self.row, self.rest = name, 0, self.lines[0]
        self.headless = False
        value = None
        while (token := self.next()) is not None:
            if token in (":", "CODE", "CONSTANT", "VARIABLE"):
                title = self.need(name=True)
                if (token in ("CONSTANT", "VARIABLE")) == (value is None):
                    fail(self.where, "%s and a value before it: %s" % (token, title))
                self.header(title)
                if token == ":":
                    self.asm.out.append(self.asm.table["ent"]["e"][0]["opcode"])
                    self.body(title)
                elif token == "CODE":
                    self.code()
                else:
                    self.asm.statement("ent `%s`" % ("DOCON" if token == "CONSTANT" else "DOVAR"), self.where)
                    self.asm.statement(".word " + value, self.where)
                    value = None
            elif token == "IMMEDIATE":
                self.asm.out[self.state["flags"]] |= IMMEDIATE_FLAG
            elif token == "HEADLESS":
                self.headless = True
            elif value is None:
                value = token
            else:
                fail(self.where, "not expected here: " + token)
        if value is not None:
            fail(self.where, "a value with no name: " + value)

    @property
    def where(self):
        return self.file, self.row + 1

    def next(self, name=False):
        """The next token, or None at the end. The two that open a comment are taken only where a name is wanted."""
        while True:
            self.rest = self.rest.lstrip()
            if not self.rest or not name and self.rest.split()[0] == "\\":
                self.row += 1
                if self.row >= len(self.lines):
                    self.row -= 1
                    return None
                self.rest = self.lines[self.row]
                continue
            token = self.rest.split()[0]
            self.rest = self.rest[len(token):]
            if name or token != "(":
                return token
            self.until(")")

    def need(self, name=False):
        token = self.next(name)
        if token is None:
            fail(self.where, "the source ends in the middle")
        return token

    def until(self, mark):
        """What comes before a mark on this line, past the one space after the word that asked."""
        text, found, self.rest = self.rest[1:].partition(mark)
        if not found:
            fail(self.where, "no %s on the line" % mark)
        return text

    def header(self, title):
        asm, where = self.asm, self.where
        if self.headless:
            self.headless = False
        else:
            asm.out += b"\0" + ascii_bytes(title, where) + b"\0"
            self.state["flags"] = len(asm.out)
            asm.out.append(0)
            asm.emit(self.state["latest"], 2, where)
            self.state["latest"] = asm.here
            self.state["names"].append(title)
        asm.define("`" + title, asm.here, where)
        asm.scope = "`" + title

    def code(self):
        self.row += 1
        while self.row < len(self.lines):
            line = self.lines[self.row]
            if line.split()[:1] == ["END-CODE"]:
                self.rest = line.split("END-CODE", 1)[1]
                return
            self.asm.statement(line, self.where)
            self.row += 1
        fail((self.file, self.row), "CODE with no END-CODE")

    # --- a definition ---

    def word(self, name):
        self.asm.emit(self.asm.lookup("`" + name, self.where) or 0, 2, self.where)

    def literal(self, value):
        self.word("(lit)")
        self.asm.emit(value, 2, self.where)

    def cell(self):
        """A cell to be filled later; gives its place."""
        self.asm.out += b"\0\0"
        return len(self.asm.out) - 2

    def resolve(self, place):
        self.asm.out[place:place + 2] = (self.asm.here & 0xFFFF).to_bytes(2, "little")

    def body(self, title):
        asm = self.asm
        open_ = []

        def pop(*kinds):
            if not open_ or open_[-1][0] not in kinds:
                fail(self.where, "%s without its beginning in %s" % (token, title))
            return open_.pop()

        while (token := self.need()) != ";":
            if token in ("IF", "WHILE"):
                self.word("(?branch)")
                open_.append((token, self.cell()))
                if token == "WHILE":
                    if len(open_) < 2 or open_[-2][0] != "BEGIN":
                        fail(self.where, "WHILE without BEGIN in " + title)
            elif token == "ELSE":
                _, place = pop("IF")
                self.word("(branch)")
                open_.append(("IF", self.cell()))
                self.resolve(place)
            elif token == "THEN":
                self.resolve(pop("IF")[1])
            elif token == "BEGIN":
                open_.append((token, asm.here))
            elif token in ("UNTIL", "AGAIN"):
                self.word("(?branch)" if token == "UNTIL" else "(branch)")
                asm.emit(pop("BEGIN")[1], 2, self.where)
            elif token == "REPEAT":
                place = pop("WHILE")[1]
                self.word("(branch)")
                asm.emit(pop("BEGIN")[1], 2, self.where)
                self.resolve(place)
            elif token in ("DO", "?DO"):
                self.word("(%s)" % token.lower())
                open_.append(("DO", self.cell(), asm.here))
            elif token == "LEAVE":
                loops = [entry for entry in open_ if entry[0] == "DO"]
                if not loops:
                    fail(self.where, "LEAVE outside a loop in " + title)
                self.word("(leave)")
                asm.emit(asm.origin + loops[-1][1], 2, self.where)
            elif token in ("LOOP", "+LOOP"):
                _, place, start = pop("DO")
                self.word("(%s)" % token.lower())
                asm.emit(start, 2, self.where)
                self.word("UNLOOP")
                self.resolve(place)
            elif token == "RECURSE":
                self.word(title)
            elif token in ('."', '"'):
                self.word('(%s)' % token)
                asm.out += ascii_bytes(self.until('"'), self.where) + b"\0"
            elif token == "POSTPONE":
                self.word(self.need(name=True))
            elif token == "'":
                self.word("(lit)")
                self.word(self.need(name=True))
            elif "`" + token in asm.symbols:
                self.word(token)
            elif re.fullmatch(r"-?\d+|\$[0-9A-Fa-f]+|'.'", token):
                self.literal(asm.evaluate(token, self.where))
            elif token in asm.symbols:
                self.literal(asm.symbols[token])
            elif asm.final:
                fail(self.where, "unknown word in %s: %s" % (title, token))
            else:
                # The first pass cannot tell a word that comes later from a label, whose number takes a cell more.
                if re.fullmatch(r"[a-z_][a-z0-9_.]*", token):
                    fail(self.where, "a label used as a number goes above its use: " + token)
                self.word(token)
        if open_:
            fail(self.where, "%s is open at the end of %s" % (open_[-1][0], title))
        self.word("EXIT")


def assemble(sources, table):
    """(bytes, names of the words with a header) of [(name, text)]."""
    asm = Assembler(table)
    state = {}
    for final in (False, True):
        asm.final = final
        asm.reset()
        state.update(latest=0, flags=None, names=[])
        for name, text in sources:
            if name.endswith(".fs"):
                Forth(asm, state).compile(name, text)
            else:
                for row, line in enumerate(text.split("\n"), 1):
                    asm.statement(line, (name, row))
        asm.define("LATEST", state["latest"], (sources[-1][0], 1))
    return bytes(asm.out), state["names"]


def self_test(table):
    """One line for each row of the table, with short and with long registers; then lines that must be refused."""
    samples = {"": "", "#": "#5", "to": "* + 2 + 5", "e": "5", "e,x": "5,x", "e,y": "5,y", "e,s": "5,s", "e,r": "5,r", "(e)": "(5)",
               "(e,x)": "(5,x)", "(e),y": "(5),y", "(e,s),y": "(5,s),y", "(e,r),y": "(5,r),y"}
    count = wrong = 0
    rows = [row for shapes in table.values() for rows in shapes.values() for row in rows]
    for row in sorted(rows, key=lambda each: each["opcode"]):
        for wide in (False, True):
            shape = SHAPES[row["mode"]]
            operand = samples[shape].replace("5", "!5" if row["mode"] in LONG else "5")
            size = row["bytes"][wide if row["width"] != "NONE" else 0]
            line = (row["mnemonic"] + " " + operand).strip()
            widths = ".a16\n.x16\n" if wide else ".a8\n.x8\n"
            expected = bytes([row["opcode"]]) + (5 if size else 0).to_bytes(size, "little")
            try:
                got = assemble([("line.s", ".org 512\n" + widths + line)], table)[0]
            except SourceError as error:
                got = str(error)
            count += 1
            if got != expected:
                wrong += 1
                print("opcode %d, %s: %s and not %s" % (row["opcode"], line, got, expected))
    if {row["opcode"] for row in rows} != set(range(256)):
        wrong += 1
        print("the table does not have the 256 opcodes")
    for line in ("mov #1", "lda", "jmp #5", "stx 5,x", "lda #", "lda #256", "lda nowhere", "bra * + 200", "pea * - 5", "x: x:",
                 ".byte 1 2", ".text 5", "lda (5", "sta <300", "lda 'ab'"):
        count += 1
        try:
            got = assemble([("line.s", line)], table)[0]
        except SourceError as error:
            if not str(error).startswith("line.s:1: "):
                wrong += 1
                print("no file and line: %s" % error)
            continue
        wrong += 1
        print("taken and not refused: %s -> %s" % (line, got))
    program = ": A 5 IF 'x' ELSE $10 THEN ; IMMEDIATE\nHEADLESS CODE (lit)\nnxt\nEND-CODE\nCODE (?branch)\nEND-CODE\n" \
              "CODE (branch)\nEND-CODE\nCODE EXIT\nEND-CODE\n"
    ent, nxt = table["ent"]["e"][0]["opcode"], table["nxt"][""][0]["opcode"]
    lit, unless, branch, leave = 29, 44, 57, 66
    # The header of A, "ent", its cells, and then the first byte of what follows.
    expected = b"\0A\0\1\0\0" + bytes([ent]) + b"".join(
        cell.to_bytes(2, "little") for cell in (lit, 5, unless, 23, lit, 120, branch, 27, lit, 16, leave)) + bytes([nxt])
    image, names = assemble([("a.fs", program)], table)
    count += 1
    if names != ["A", "(?branch)", "(branch)", "EXIT"] or not image.startswith(expected) or len(image) != leave:
        wrong += 1
        print("the Forth sample: %s %s and not %s" % (names, image.hex(), expected.hex()))
    program = "HEADLESS : L DO LEAVE LOOP ;\n" + "".join(
        "HEADLESS CODE %s\nEND-CODE\n" % name for name in ("(do)", "(leave)", "(loop)", "UNLOOP", "EXIT"))
    # (do) and past UNLOOP, (leave) and the place of that cell, (loop) and the first cell inside, UNLOOP, EXIT.
    cells = (17, 15, 17, 3, 17, 5, 17, 17)
    image = assemble([("l.fs", program)], table)[0]
    count += 1
    if image != bytes([ent]) + b"".join(cell.to_bytes(2, "little") for cell in cells):
        wrong += 1
        print("the loop sample: " + image.hex())
    print("self-test: lines=%d wrong=%d" % (count, wrong))
    return wrong == 0


def main(arguments):
    table = load_table()
    if arguments == ["--self-test"]:
        return 0 if self_test(table) else 1
    if len(arguments) < 3 or arguments[-2] not in ("-o", "--check") or any(each.startswith("-") for each in arguments[:-2]):
        print(__doc__.split("\n\n")[1], file=sys.stderr)
        return 2
    target = Path(arguments[-1])
    try:
        image, names = assemble([(each, Path(each).read_text(encoding="ascii")) for each in arguments[:-2]], table)
    except SourceError as error:
        print(error, file=sys.stderr)
        return 1
    except (OSError, UnicodeDecodeError) as error:
        print("redpower-asm.py: %s" % error, file=sys.stderr)
        return 1
    if arguments[-2] == "--check":
        same = target.is_file() and target.read_bytes() == image
        print("%s %s: %d bytes, %d words" % (target, "OK" if same else "is not what the sources give", len(image), len(names)))
        return 0 if same else 1
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(image)
    print("%s: %d bytes, %d words" % (target, len(image), len(names)))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
