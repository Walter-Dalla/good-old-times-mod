"""Reads decompiled Java as TEXT and evaluates a small subset of it (arithmetic, fields,
constructors, switch) to learn which sprite index a block or item returns.

Nothing of the original is executed by a JVM, no file, process or network is reachable from
the evaluated code: every call the subset does not model yields Unknown.

A module of tools/propose-sprites/propose.py, with no command of its own. Python 3 standard library only.
"""
import os
import re

TOK = re.compile(r'''\s+|//[^\n]*|/\*.*?\*/|(?P<s>"(?:\\.|[^"\\])*")|(?P<c>'(?:\\.|[^'\\])*')|(?P<n>0[xX][0-9a-fA-F]+[lL]?|(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?[fFdDlL]?)|(?P<i>[A-Za-z_$][\w$]*)|(?P<o>>>>=|<<=|>>=|\.\.\.|->|::|\+\+|--|&&|\|\||[=!<>+\-*/%&|^]=|<<|[{}()\[\];,.?:=<>!~+\-*/%&|^@])''', re.S)
PRIMS = {"int", "short", "byte", "long", "char", "float", "double", "boolean", "void"}
MODS = {"public", "private", "protected", "static", "final", "abstract", "synchronized", "native", "transient", "volatile", "strictfp", "default"}


class ParseError(Exception):
    pass


def tokenize(text):
    out, pos, line = [], 0, 1
    while pos < len(text):
        m = TOK.match(text, pos)
        if not m:
            raise ParseError(f"char {text[pos]!r} line {line}")
        k = m.lastgroup
        if k:
            out.append((k, m.group(), line))
        line += m.group().count("\n")
        pos = m.end()
    out.append(("e", "", line))
    return out


class Parser:
    def __init__(self, toks, pos=0):
        self.t, self.p = toks, pos

    def peek(self, k=0):
        return self.t[min(self.p + k, len(self.t) - 1)][1]

    def kind(self, k=0):
        return self.t[min(self.p + k, len(self.t) - 1)][0]

    def line(self):
        return self.t[self.p][2]

    def next(self):
        v = self.t[self.p]
        self.p += 1
        return v[1]

    def accept(self, v):
        if self.peek() == v and self.kind() != "s":
            self.p += 1
            return True
        return False

    def expect(self, v):
        if not self.accept(v):
            raise ParseError(f"expected {v!r} got {self.peek()!r} line {self.line()}")

    def ident(self):
        if self.kind() != "i":
            raise ParseError(f"ident expected, got {self.peek()!r} line {self.line()}")
        return self.next()

    def skip_balanced(self, a, b):
        self.expect(a)
        d = 1
        while d:
            if self.kind() == "e":
                raise ParseError("unbalanced")
            v, k = self.peek(), self.kind()
            self.p += 1
            if k == "o":
                d += (v == a) - (v == b)

    # types -------------------------------------------------------------
    def type(self):
        name = self.ident()
        self.generic()
        while self.peek() == "." and self.kind(1) == "i":
            self.p += 1
            name = self.ident()
            self.generic()
        dims = 0
        while self.peek() == "[" and self.peek(1) == "]":
            self.p += 2
            dims += 1
        if self.accept("..."):
            dims += 1
        return name + "[]" * dims

    def generic(self):
        if self.peek() != "<":
            return
        save, d = self.p, 0
        while True:
            v, k = self.peek(), self.kind()
            if v == "<":
                d += 1
            elif v == ">":
                d -= 1
            elif not (k == "i" or v in (",", "?", ".", "[", "]", "&")):
                self.p = save
                return
            self.p += 1
            if d == 0:
                return

    # classes -----------------------------------------------------------
    def annotations(self):
        while self.peek() == "@" and self.peek(1) != "interface":
            self.p += 1
            self.type()
            if self.peek() == "(":
                self.skip_balanced("(", ")")

    def modifiers(self):
        m = set()
        while True:
            self.annotations()
            if self.peek() in MODS:
                m.add(self.next())
            else:
                return m

    def unit(self, path):
        imports, classes = {}, []
        while self.kind() != "e":
            if self.peek() in ("package", "import"):
                what = self.next()
                name = ""
                while not self.accept(";"):
                    name += self.next() + " "
                if what == "import":
                    parts = name.split()
                    imports[parts[-1]] = "".join(parts).replace("static", "", 1) if parts[0] == "static" else "".join(parts)
                continue
            if self.accept(";"):
                continue
            mods = self.modifiers()
            classes += self.classdecl(path, mods)
        return imports, classes

    def classdecl(self, path, mods, outer=None):
        self.accept("@")
        kind = self.next()
        if kind not in ("class", "interface", "enum"):
            raise ParseError(f"class expected, got {kind!r} line {self.line()}")
        line = self.line()
        name = self.ident()
        self.generic()
        sup, ifs = ("Enum" if kind == "enum" else None), []
        while self.peek() != "{":
            w = self.next()
            if w == "extends" and kind == "class":
                sup = self.type()
            elif w in ("implements", "extends"):
                ifs.append(self.type())
                while self.accept(","):
                    ifs.append(self.type())
        c = {"name": name, "super": sup, "ifs": ifs, "path": path, "line": line, "kind": kind, "outer": outer,
             "fields": [], "methods": [], "static_init": [], "init": [], "consts": [], "abstract": "abstract" in mods}
        out = [c]
        self.body(c, out, path)
        return out

    def body(self, c, out, path):
        self.expect("{")
        if c["kind"] == "enum":
            while self.kind() == "i" or self.peek() == "@":
                self.annotations()
                n, a = self.ident(), (None, None)
                if self.peek() == "(":
                    a0 = self.p
                    self.skip_balanced("(", ")")
                    a = (a0, self.p)
                if self.peek() == "{":
                    self.skip_balanced("{", "}")
                c["consts"].append((n, a[0]))
                if not self.accept(","):
                    break
            self.accept(";")
        while not self.accept("}"):
            if self.accept(";"):
                continue
            mods = self.modifiers()
            if self.peek() in ("class", "interface", "enum") or (self.peek() == "@" and self.peek(1) == "interface"):
                out += self.classdecl(path, mods, c["name"])
                continue
            if self.peek() == "{":
                (c["static_init"] if "static" in mods else c["init"]).append(self.p)
                self.skip_balanced("{", "}")
                continue
            self.generic()
            line = self.line()
            if self.peek() == c["name"] and self.peek(1) == "(":
                self.p += 1
                typ, name = "", "<init>"
            else:
                typ = self.type()
                name = self.ident()
            if self.peek() == "(":
                params = self.params()
                if self.accept("throws"):
                    while self.peek() not in ("{", ";"):
                        self.p += 1
                if self.accept("default"):
                    while self.peek() != ";":
                        self.p += 1
                body = None
                if self.peek() == "{":
                    body = self.p
                    self.skip_balanced("{", "}")
                else:
                    self.expect(";")
                c["methods"].append({"name": name, "params": params, "body": body, "static": "static" in mods,
                                     "line": line, "type": typ, "cls": c, "ast": None})
            else:
                static = "static" in mods or c["kind"] == "interface"
                while True:
                    t = typ
                    while self.peek() == "[":
                        self.p += 2
                        t += "[]"
                    init = None
                    if self.accept("="):
                        init = self.p
                        d = 0
                        while True:
                            v, k = self.peek(), self.kind()
                            if k == "e":
                                raise ParseError("eof in field")
                            if k == "o":
                                if v in "({[":
                                    d += 1
                                elif v in ")}]":
                                    d -= 1
                                elif d == 0 and v == ";":
                                    break
                                elif d == 0 and v == "," and self.kind(1) == "i" and self.peek(2) in ("=", ",", ";", "["):
                                    break
                            self.p += 1
                    c["fields"].append({"name": name, "type": t, "init": init, "static": static, "line": line})
                    if self.accept(","):
                        name = self.ident()
                        continue
                    self.expect(";")
                    break

    def params(self):
        self.expect("(")
        ps = []
        while not self.accept(")"):
            self.modifiers()
            t = self.type()
            n = self.ident()
            while self.peek() == "[":
                self.p += 2
                t += "[]"
            ps.append((t, n))
            self.accept(",")
        return ps

    # statements ---------------------------------------------------------
    def block(self):
        self.expect("{")
        out = []
        while not self.accept("}"):
            out.append(self.stmt())
        return ("block", out)

    def try_decl(self):
        save = self.p
        try:
            self.modifiers()
            if self.kind() != "i":
                raise ParseError("")
            t = self.type()
            if self.kind() != "i" or self.peek() == "instanceof":
                raise ParseError("")
            n = self.ident()
            while self.peek() == "[" and self.peek(1) == "]":
                self.p += 2
                t += "[]"
            if self.peek() not in ("=", ";", ":", ","):
                raise ParseError("")
            return t, n
        except ParseError:
            self.p = save
            return None

    def decl_rest(self, t, n):
        ds = []
        while True:
            ds.append((n, t, (self.array_init(t) if self.peek() == "{" else self.expr()) if self.accept("=") else None))
            if not self.accept(","):
                return ("decl", ds)
            n = self.ident()

    def stmt(self):
        line = self.line()
        v = self.peek()
        if v == "{" and self.kind() == "o":
            return self.block()
        if self.accept(";"):
            return ("block", [])
        if self.kind() == "i":
            if self.peek(1) == ":" and v not in ("default", "case"):
                self.p += 2
                return ("label", v, self.stmt())
            if v == "if":
                self.p += 1
                self.expect("(")
                c = self.expr()
                self.expect(")")
                a = self.stmt()
                b = self.stmt() if self.accept("else") else None
                return ("if", c, a, b)
            if v == "return":
                self.p += 1
                e = None if self.peek() == ";" else self.expr()
                self.expect(";")
                return ("return", e)
            if v in ("break", "continue"):
                self.p += 1
                lab = self.ident() if self.kind() == "i" else None
                self.expect(";")
                return (v, lab)
            if v == "throw":
                self.p += 1
                self.expr()
                self.expect(";")
                return ("throw",)
            if v == "while":
                self.p += 1
                self.expect("(")
                c = self.expr()
                self.expect(")")
                return ("for", None, c, [], self.stmt())
            if v == "do":
                self.p += 1
                b = self.stmt()
                self.expect("while")
                self.expect("(")
                c = self.expr()
                self.expect(")")
                self.expect(";")
                return ("do", b, c)
            if v == "for":
                self.p += 1
                self.expect("(")
                d = self.try_decl()
                if d and self.accept(":"):
                    e = self.expr()
                    self.expect(")")
                    return ("foreach", d[1], e, self.stmt())
                init = None
                if d:
                    init = self.decl_rest(*d)
                elif self.peek() != ";":
                    init = ("expr", self.expr(), line)
                    while self.accept(","):
                        init = ("block", [init, ("expr", self.expr(), line)])
                self.expect(";")
                c = None if self.peek() == ";" else self.expr()
                self.expect(";")
                upd = []
                while self.peek() != ")":
                    upd.append(self.expr())
                    self.accept(",")
                self.expect(")")
                return ("for", init, c, upd, self.stmt())
            if v == "switch":
                self.p += 1
                self.expect("(")
                e = self.expr()
                self.expect(")")
                self.expect("{")
                cases = []
                while not self.accept("}"):
                    labels = []
                    while self.peek() in ("case", "default"):
                        if self.next() == "default":
                            labels.append("default")
                        else:
                            labels.append(self.expr())
                        self.expect(":")
                    body = []
                    while self.peek() not in ("case", "default", "}") or self.kind() == "s":
                        body.append(self.stmt())
                    cases.append((labels, body))
                return ("switch", e, cases)
            if v == "try":
                self.p += 1
                if self.peek() == "(":
                    self.skip_balanced("(", ")")
                b = self.block()
                fin = None
                while self.accept("catch"):
                    self.skip_balanced("(", ")")
                    self.skip_balanced("{", "}")
                if self.accept("finally"):
                    fin = self.block()
                return ("try", b, fin)
            if v == "synchronized":
                self.p += 1
                self.skip_balanced("(", ")")
                return self.block()
            if v == "assert":
                while self.peek() != ";":
                    self.p += 1
                self.p += 1
                return ("block", [])
            if v in ("class", "final", "abstract") and "class" in (v, self.peek(1)):
                while self.peek() != "{":
                    self.p += 1
                self.skip_balanced("{", "}")
                return ("block", [])
            d = self.try_decl()
            if d:
                s = self.decl_rest(*d)
                self.expect(";")
                return s
        e = self.expr()
        self.expect(";")
        return ("expr", e, line)

    # expressions ----------------------------------------------------------
    def array_init(self, t):
        self.expect("{")
        items = []
        sub = t[:-2] if t.endswith("[]") else t
        while not self.accept("}"):
            items.append(self.array_init(sub) if self.peek() == "{" else self.expr())
            self.accept(",")
        return ("array", items)

    BIN = [["||"], ["&&"], ["|"], ["^"], ["&"], ["==", "!="], ["<", ">", "<=", ">=", "instanceof"], ["<<", ">>", ">>>"],
           ["+", "-"], ["*", "/", "%"]]
    ASSIGN = {"=", "+=", "-=", "*=", "/=", "%=", "&=", "|=", "^=", "<<=", ">>=", ">>>="}

    def expr(self):
        l = self.ternary()
        if self.kind() == "o" and self.peek() in self.ASSIGN:
            op = self.next()
            r = self.array_init("") if self.peek() == "{" else self.expr()
            return ("assign", op[:-1], l, r)
        if self.peek() == ">" and self.peek(1) == ">=":
            self.p += 2
            return ("assign", ">>", l, self.expr())
        return l

    def ternary(self):
        c = self.binary(0)
        if self.accept("?"):
            a = self.expr()
            self.expect(":")
            return ("cond", c, a, self.expr())
        return c

    def binop(self, lvl):
        v = self.peek()
        if self.kind() == "s":
            return None
        if v == ">" and self.peek(1) == ">" and self.t[self.p][2] == self.t[self.p + 1][2]:
            op = ">>>" if self.peek(2) == ">" else ">>"
            return op if op in self.BIN[lvl] else None
        return v if v in self.BIN[lvl] else None

    def binary(self, lvl):
        if lvl == len(self.BIN):
            return self.unary()
        l = self.binary(lvl + 1)
        while True:
            op = self.binop(lvl)
            if not op:
                return l
            self.p += len(op) if op in (">>", ">>>") else 1
            if op == "instanceof":
                l = ("instanceof", l, self.type())
            else:
                l = ("bin", op, l, self.binary(lvl + 1))

    def unary(self):
        v, k = self.peek(), self.kind()
        if k == "o":
            if v in ("-", "+", "!", "~"):
                self.p += 1
                return ("un", v, self.unary())
            if v in ("++", "--"):
                self.p += 1
                e = self.unary()
                return ("assign", v[0], e, ("lit", 1))
            if v == "(":
                save = self.p
                self.p += 1
                if self.kind() == "i":
                    try:
                        t = self.type()
                        if self.accept(")"):
                            k2, v2 = self.kind(), self.peek()
                            if (t in PRIMS or (k2 in "icsn" and v2 != "instanceof") or v2 in ("(", "!", "~")) and k2 != "e":
                                return ("cast", t, self.unary())
                    except ParseError:
                        pass
                self.p = save
        return self.postfix(self.primary())

    def args(self):
        self.expect("(")
        a = []
        while not self.accept(")"):
            a.append(self.expr())
            self.accept(",")
        return a

    def primary(self):
        k, v, line = self.t[self.p]
        if k == "n":
            self.p += 1
            s = v.rstrip("lL") if v[:2].lower() == "0x" else v.rstrip("lLfFdD")
            if v[:2].lower() == "0x":
                n = int(s, 16)
                return ("lit", n - (1 << 32) if n >= 1 << 31 and n < 1 << 32 else n)
            return ("lit", float(s) if ("." in s or "e" in s.lower() or v[-1] in "fFdD") else int(s))
        if k == "s":
            self.p += 1
            return ("lit", v[1:-1].replace('\\"', '"').replace("\\n", "\n").replace("\\u00a7", ""))
        if k == "c":
            self.p += 1
            return ("lit", ord(v[1]) if len(v) == 3 else Unknown("char"))
        if v == "(":
            self.p += 1
            e = self.expr()
            self.expect(")")
            return e
        if k != "i":
            raise ParseError(f"expression expected, got {v!r} line {line}")
        if v == "new":
            self.p += 1
            name = self.ident()
            self.generic()
            while self.accept("."):
                name = self.ident()
                self.generic()
            if self.peek() == "[":
                dims = []
                t = name
                while self.accept("["):
                    if self.accept("]"):
                        dims.append(None)
                    else:
                        dims.append(self.expr())
                        self.expect("]")
                    t += "[]"
                if self.peek() == "{":
                    return self.array_init(t)
                return ("newarray", name, dims)
            a = self.args()
            if self.peek() == "{":
                self.skip_balanced("{", "}")
            return ("new", name, a, line)
        self.p += 1
        if v in ("true", "false", "null"):
            return ("lit", {"true": True, "false": False, "null": None}[v])
        if v in PRIMS:
            while self.peek() == "[":
                self.p += 2
            self.expect(".")
            self.expect("class")
            return ("classlit", v)
        if v == "this":
            return ("this",) if self.peek() != "(" else ("ctor", "this", self.args())
        if v == "super":
            if self.peek() == "(":
                return ("ctor", "super", self.args())
            self.expect(".")
            n = self.ident()
            if self.peek() == "(":
                return ("supercall", n, self.args())
            return ("field", ("this",), n)
        if self.peek() == "(":
            return ("call", None, v, self.args(), line)
        return ("name", v)

    def postfix(self, e):
        while True:
            v = self.peek()
            if self.kind() != "o":
                return e
            if v == ".":
                self.p += 1
                line = self.line()
                if self.peek() == "new":
                    e = self.primary()
                    continue
                n = self.ident()
                if n == "class":
                    e = ("classlit", e[-1])
                elif n == "this":
                    e = ("this",)
                elif self.peek() == "(":
                    e = ("call", e, n, self.args(), line)
                else:
                    e = ("field", e, n)
            elif v == "[":
                if self.peek(1) == "]":
                    while self.accept("["):
                        self.expect("]")
                    self.expect(".")
                    self.expect("class")
                    e = ("classlit", "array")
                    continue
                self.p += 1
                i = self.expr()
                self.expect("]")
                e = ("index", e, i)
            elif v in ("++", "--"):
                self.p += 1
                e = ("postinc", v[0], e)
            else:
                return e


# ------------------------------------------------------------------ values

class Unknown:
    def __init__(self, label=""):
        self.label = label[:120]

    def __repr__(self):
        return f"?{self.label}"


class Obj:
    def __init__(self, cls):
        self.cls, self.f = cls, {}
        self.names, self.line, self.where, self.vars = {}, None, None, []
        self.drawn = False                       # true once the code gave it a sprite

    def __repr__(self):
        return f"<{self.cls['name']}>"


class Stack:
    """ItemStack: what it holds and its metadata."""

    def __init__(self, target, count=1, meta=0):
        self.target, self.count, self.meta = target, count, meta


class ClassRef:
    def __init__(self, name, outer=None):
        self.name, self.outer = name, outer


class FieldRef:
    def __init__(self, owner, name):
        self.owner, self.name = owner, name


class Arr(list):
    pass


class Ret(Exception):
    def __init__(self, v):
        self.v = v


class Brk(Exception):
    def __init__(self, label=None):
        self.label = label


class Cont(Brk):
    pass


class Thrown(Exception):
    pass


class Budget(Exception):
    pass


def unk(v):
    return isinstance(v, Unknown)


def lab(v):
    if unk(v):
        return v.label
    if isinstance(v, Obj):
        return v.cls["name"]
    return repr(v)


class World:
    """The class index of the archives read, plus the evaluator."""

    def __init__(self, roots):
        self.classes, self.by, self.errors = {}, {}, []
        for root, tag in roots:
            for d, _, fs in os.walk(root):
                for f in fs:
                    if f.endswith(".java"):
                        self.load(os.path.join(d, f), tag)
        self.unmapped()
        self.statics, self.inited = {}, set()
        self.created, self.events, self.loc, self.visited = [], [], {}, set()
        self.fork = None
        self.hints = {}
        self.steps = self.depth = 0
        self.ids = 30000
        self.others, self.tex, self.overrides = [], {}, []

    # A module whose base class sits in another archive kept the game's obfuscated method names
    # (the remapper could not see the inheritance). Names from the Feather mappings, 1.2.5 client.
    OBF = {("Item", "e", 1): "setSprite", ("Item", "c", 2): "setSprite", ("Item", "g", "ItemStack"): "getSprite",
           ("Item", "b", "int"): "getSprite", ("Item", "a", "ItemStack"): "getTranslationKey", ("Item", "e", 0): "getTranslationKey",
           ("Item", "a", "String"): "setKey", ("Item", "a", "boolean"): "setHasCustomData",
           ("Block", "d", 5): "getSprite", ("Block", "a", "int,int"): "getSprite", ("Block", "a_", "int"): "getSprite",
           ("Block", "a", "String"): "setKey", ("Block", "s", 0): "getTranslationKey"}

    def unmapped(self):
        self.renamed = 0
        for c in self.classes.values():
            for m in c["methods"]:
                if c["tag"] == "mc" or len(m["name"]) > 2:
                    continue
                kind = "Item" if self.is_a(c, "Item") else "Block" if self.is_a(c, "Block") else None
                new = kind and (self.OBF.get((kind, m["name"], ",".join(t for t, _ in m["params"]))) or self.OBF.get((kind, m["name"], len(m["params"]))))
                if new:
                    m["name"], self.renamed = new, self.renamed + 1

    def demap(self, o, name, args):
        kind = "Item" if self.is_a(o.cls, "Item") else "Block" if self.is_a(o.cls, "Block") else None
        if not kind:
            return name
        t = ",".join("String" if isinstance(a, str) else "boolean" if isinstance(a, bool) else "int" if isinstance(a, int) else "ItemStack" if isinstance(a, Stack) else "?" for a in args)
        new = self.OBF.get((kind, name, t)) or self.OBF.get((kind, name, len(args)))
        if new:
            self.renamed += 1
        return new or name

    def load(self, path, tag):
        try:
            toks = tokenize(open(path, encoding="utf-8", errors="replace").read())
            imports, cs = Parser(toks).unit(path)
        except (ParseError, RecursionError) as e:
            self.errors.append((path, str(e)))
            return
        for c in cs:
            c["toks"], c["imports"], c["tag"] = toks, imports, tag
            key = c["name"] if c["name"] not in self.classes else f"{c['name']}@{len(self.classes)}"
            self.classes[key] = c
            self.by.setdefault(c["name"], []).append(c)

    def ref(self, r, ctx):
        if r.outer:
            for c in self.by.get(r.name, []):
                if c["outer"] == r.outer:
                    return c
        return self.cls(r.name, ctx)

    def cls(self, name, ctx=None):
        cs = self.by.get(name)
        if cs is None and "__" in (name or ""):
            cs = self.by.get(name.split("__")[-1])
        if not cs:
            return None
        if len(cs) == 1 or ctx is None:
            return cs[0] if len(cs) == 1 else next((c for c in cs if c["tag"] != "mc"), cs[0])
        want = ctx["imports"].get(name, "").replace(".", "/")
        here = os.path.dirname(ctx["path"])
        return max(cs, key=lambda c: (c["path"] == ctx["path"], bool(want) and want in c["path"],
                                      os.path.dirname(c["path"]) == here, c["tag"] == ctx["tag"], c["tag"] != "mc"))

    def chain(self, c):
        seen = 0
        while c is not None and seen < 30:
            yield c
            up = self.cls(c["super"], c) if c["super"] else None
            c, seen = (up if up is not c else None), seen + 1

    def is_a(self, c, name):
        return any(x["name"] == name or name in x["ifs"] for x in self.chain(c))

    def ast(self, m):
        if m["ast"] is None:
            try:
                m["ast"] = Parser(m["cls"]["toks"], m["body"]).block()
            except (ParseError, RecursionError) as e:
                self.errors.append((m["cls"]["path"], f"{m['name']}: {e}"))
                m["ast"] = ("block", [("return", ("lit", Unknown("unparsed")))])
        return m["ast"]

    # fields
    def default(self, t):
        return False if t == "boolean" else 0.0 if t in ("float", "double") else 0 if t in PRIMS else None

    def eval_at(self, c, pos, this, typ=""):
        try:
            p = Parser(c["toks"], pos)
            e = p.array_init(typ) if p.peek() == "{" else p.expr()
        except ParseError:
            return Unknown("unparsed")
        return self.ev(e, Frame(c, this, {}))

    def static_get(self, c, name, level=0):
        for k in self.chain(c):
            for f in k["fields"]:
                if f["name"] == name and f["static"]:
                    key = (k["path"], k["name"], name)
                    if k["tag"] != "mc":
                        self.clinit(k)
                    if key not in self.statics:
                        self.statics[key] = self.default(f["type"])
                        if f["init"] is not None:
                            self.statics[key] = self.coerce(f["type"], self.eval_at(k, f["init"], None, f["type"]))
                            self.named(self.statics[key], name)
                    return True, self.statics[key]
            for o, (n, pos) in enumerate(k["consts"]):
                if n == name:
                    return True, self.enum(k)[o]
            for i in k["ifs"]:
                ic = self.cls(i, k)
                if ic and ic is not k and level < 6:
                    ok, v = self.static_get(ic, name, level + 1)
                    if ok:
                        return ok, v
        return False, None

    def enum(self, k):
        key = (k["path"], k["name"], "$values")
        if key not in self.statics:
            self.statics[key] = Arr()
            for o, (n, pos) in enumerate(k["consts"]):
                ob = Obj(k)
                ob.f.update({"$name": n, "$ordinal": o})
                self.statics[key].append(ob)
            for ob, (n, pos) in zip(list(self.statics[key]), k["consts"]):
                a = []
                if pos is not None:
                    try:
                        a = [self.ev(x, Frame(k, None, {})) for x in Parser(k["toks"], pos).args()]
                    except ParseError:
                        pass
                self.construct(ob, k, a)
        return self.statics[key]

    def static_set(self, c, name, v):
        for k in self.chain(c):
            for f in k["fields"]:
                if f["name"] == name and f["static"]:
                    self.statics[(k["path"], k["name"], name)] = self.coerce(f["type"], v)
                    return True
        return False

    def clinit(self, k):
        key = (k["path"], k["name"])
        if key in self.inited or k["tag"] == "mc":
            return
        self.inited.add(key)
        fork, self.fork = self.fork, None
        try:
            for pos in k["static_init"]:
                try:
                    self.run(Parser(k["toks"], pos).block(), Frame(k, None, {}))
                except (ParseError, Ret, Brk, Thrown):
                    pass
        finally:
            self.fork = fork

    def coerce(self, t, v):
        if unk(v) or v is None:
            return v
        if t in ("int", "short", "byte", "long", "char") and isinstance(v, float):
            return int(v)
        if t in ("float", "double") and isinstance(v, int) and not isinstance(v, bool):
            return float(v)
        return v

    # calls
    def find(self, c, name, args, static_only=False):
        best = None
        for k in self.chain(c):
            for m in k["methods"]:
                if m["name"] != name or m["body"] is None:
                    continue
                n = len(m["params"])
                if n != len(args):
                    if not (n and m["params"][-1][0].endswith("[]") and len(args) >= n - 1):
                        continue
                    s = -5
                else:
                    s = sum(self.fits(t, a) for (t, _), a in zip(m["params"], args))
                if best is None or s > best[0]:
                    best = (s, m)
            if best and best[0] >= 0 and name == "<init>":
                break
            if name == "<init>":
                break
        return best[1] if best and best[0] > -50 else None

    def fits(self, t, a):
        if unk(a):
            return 0
        if t in ("int", "short", "byte", "long", "char"):
            return 2 if isinstance(a, int) and not isinstance(a, bool) else -100
        if t in ("float", "double"):
            return 1 if isinstance(a, (int, float)) and not isinstance(a, bool) else -100
        if t == "boolean":
            return 2 if isinstance(a, bool) else -100
        if isinstance(a, (int, float)):
            return -100 if t not in ("Object", "Integer", "Float", "Boolean") else 0
        if a is None:
            return 0
        if t == "String":
            return 2 if isinstance(a, str) else -100
        if isinstance(a, Obj):
            return 2 if self.is_a(a.cls, t.split("__")[-1]) or a.cls["name"] == t else (0 if t == "Object" else -40 if a.cls["tag"] == "mc" else -60)
        if isinstance(a, Stack):
            return 2 if t == "ItemStack" else (0 if t == "Object" else -100)
        return 0

    def invoke(self, m, this, args):
        if self.depth > 45:
            return Unknown("depth")
        self.visited.add(id(m))
        env = {}
        ps = m["params"]
        if len(ps) != len(args) or (ps and ps[-1][0].endswith("[]") and args and not isinstance(args[-1], (Arr, Unknown)) and args[-1] is not None):
            args = list(args[:len(ps) - 1]) + [Arr(args[len(ps) - 1:])]
        for (t, n), a in zip(ps, args):
            env[n] = self.coerce(t, a)
        self.depth += 1
        try:
            self.run(self.ast(m), Frame(m["cls"], this, env))
        except Ret as r:
            return self.coerce(m["type"], r.v)
        except Brk:
            pass
        finally:
            self.depth -= 1
        return None

    def construct(self, ob, c, args):
        self.clinit(c)
        for f in c["fields"]:
            if not f["static"]:
                ob.f.setdefault(f["name"], self.default(f["type"]))
        m = self.find(c, "<init>", args)
        body = self.ast(m)[1] if m else []
        if m is None and args:
            self.errors.append((c["path"], f"no constructor of {c['name']} fits {args!r}"[:200]))
        fr = Frame(c, ob, {})
        if m:
            self.visited.add(id(m))
            for (t, n), a in zip(m["params"], args):
                fr.env[n] = self.coerce(t, a)
        self.depth += 1
        try:
            if self.depth > 45:
                return
            first = body[0] if body else None
            explicit = first and first[0] == "expr" and first[1][0] == "ctor"
            if explicit and first[1][1] == "this":
                self.construct(ob, c, [self.ev(a, fr) for a in first[1][2]])
            else:
                sup = self.cls(c["super"], c) if c["super"] else None
                if sup:
                    self.construct(ob, sup, [self.ev(a, fr) for a in first[1][2]] if explicit else [])
                for f in c["fields"]:
                    if not f["static"] and f["init"] is not None:
                        ob.f[f["name"]] = self.coerce(f["type"], self.eval_at(c, f["init"], ob, f["type"]))
                for pos in c["init"]:
                    try:
                        self.run(Parser(c["toks"], pos).block(), fr)
                    except ParseError:
                        pass
            try:
                for s in body[1 if explicit else 0:]:
                    self.run(s, fr)
            except Ret:
                pass
        finally:
            self.depth -= 1

    def new(self, name, args, ctx, line):
        if name == "ItemStack":
            a = list(args) + [1, 0][max(0, len(args) - 1):]
            return Stack(a[0], a[1], a[2] if len(a) > 2 else 0)
        c = self.cls(name, ctx)
        if c is None:
            if name in ("ArrayList", "LinkedList", "Vector", "HashSet", "TreeSet", "LinkedHashSet"):
                return Arr()
            if name in ("HashMap", "TreeMap", "LinkedHashMap", "Hashtable", "Properties"):
                return {}
            if name in ("Integer", "String") and args:
                return int(args[0]) if name == "Integer" and re.fullmatch(r"-?\d+", str(args[0])) else args[0]
            return Unknown(f"new {name}")
        ob = Obj(c)
        ob.line, ob.where = line, ctx
        if c["tag"] != "mc" and (self.is_a(c, "Item") or self.is_a(c, "Block")) or (c["tag"] == "mc" and ctx["tag"] != "mc" and (self.is_a(c, "Item") or self.is_a(c, "Block"))):
            self.created.append(ob)
        elif c["tag"] != "mc" and self.textured(c):
            self.others.append(ob)
        ob.args = args
        self.construct(ob, c, args)
        return ob

    def textured(self, c):
        """The class's own sprite-index method, for what is neither an item nor a block (crops, triggers, pipes)."""
        key = (c["path"], c["name"])
        if key not in self.tex:
            self.tex[key] = None
            for k in self.chain(c):
                for m in k["methods"]:
                    if self.tex[key] is None and m["type"] == "int" and m["body"] is not None and len(m["params"]) <= 1 and not m["static"] \
                            and re.search(r"sprite|texture|icon", m["name"], re.I) and not re.search(r"width|height|size|count|bind|load", m["name"], re.I):
                        self.tex[key] = m["name"]
        return self.tex[key]

    # statements ------------------------------------------------------------
    def tick(self):
        self.steps += 1
        if self.steps > self.limit:
            raise Budget()

    limit = 10 ** 9

    def truth(self, v, label):
        if not unk(v):
            return bool(v)
        if self.fork is None:
            return None
        return self.fork.decide(v.label or label)

    def run(self, s, fr):
        self.tick()
        k = s[0]
        if k == "block":
            for x in s[1]:
                self.run(x, fr)
        elif k == "expr":
            fr.line = s[2]
            self.ev(s[1], fr)
        elif k == "decl":
            for n, t, e in s[1]:
                fr.env[n] = self.coerce(t, self.ev(e, fr)) if e is not None else self.default(t)
        elif k == "return":
            raise Ret(self.ev(s[1], fr) if s[1] is not None else None)
        elif k == "if":
            t = self.truth(self.ev(s[1], fr), "if")
            if t is None:                                  # registration: follow both branches
                for b in (s[2], s[3]):
                    if b is not None:
                        try:
                            self.run(b, fr)
                        except (Ret, Brk, Thrown):
                            pass
            elif t:
                self.run(s[2], fr)
            elif s[3] is not None:
                self.run(s[3], fr)
        elif k == "label":
            try:
                self.run(s[2], fr)
            except Brk as b:
                if b.label != s[1]:
                    raise
        elif k == "break":
            raise Brk(s[1])
        elif k == "continue":
            raise Cont(s[1])
        elif k == "throw":
            raise Thrown()
        elif k == "try":
            try:
                self.run(s[1], fr)
            except Thrown:
                pass
            if s[2]:
                self.run(s[2], fr)
        elif k in ("for", "do"):
            if k == "for":
                if s[1]:
                    self.run(s[1], fr)
                cond, upd, body = s[2], s[3], s[4]
            else:
                body, cond, upd = s[1], s[2], []
            for n in range(70000 if cond is not None and cond != ("lit", True) else 300):      # while(true) reads a file: cut short
                if cond is not None and not (k == "do" and n == 0):
                    t = self.ev(cond, fr)
                    if unk(t):
                        if n > 0:
                            break
                    elif not t:
                        break
                try:
                    self.run(body, fr)
                except Cont as b:
                    if b.label:
                        raise
                except Brk as b:
                    if b.label:
                        raise
                    break
                for u in upd:
                    self.ev(u, fr)
        elif k == "foreach":
            it = self.ev(s[2], fr)
            vals = list(it) if isinstance(it, (list, dict)) else [Unknown(f"each {lab(it)}")]
            for v in vals[:70000]:
                fr.env[s[1]] = v
                try:
                    self.run(s[3], fr)
                except Cont:
                    continue
                except Brk:
                    break
        elif k == "switch":
            v = self.ev(s[1], fr)
            start, dflt = None, None
            if unk(v):
                if self.fork is None:
                    for _, body in s[2]:
                        try:
                            for x in body:
                                self.run(x, fr)
                        except (Ret, Brk, Thrown):
                            pass
                    return
                for i, (labels, _) in enumerate(s[2]):
                    for l in labels:
                        if l != "default" and start is None and self.fork.decide(f"{v.label} == {self.caseval(l, fr)}"):
                            start = i
            else:
                for i, (labels, _) in enumerate(s[2]):
                    for l in labels:
                        if l != "default" and start is None and self.same(v, self.caselabel(l, v, fr)):
                            start = i
            for i, (labels, _) in enumerate(s[2]):
                if "default" in labels:
                    dflt = i
            if start is None:
                start = dflt
            if start is None:
                return
            try:
                for _, body in s[2][start:]:
                    for x in body:
                        self.run(x, fr)
            except Cont:
                raise
            except Brk as b:
                if b.label:
                    raise

    def caselabel(self, l, v, fr):
        if l[0] == "name" and isinstance(v, Obj) and "$name" in v.f:
            return v if v.f["$name"] == l[1] else None
        return self.ev(l, fr)

    def caseval(self, l, fr):
        return l[1] if l[0] == "name" else lab(self.ev(l, fr))

    def same(self, a, b):
        if isinstance(a, (Obj, Stack, list, dict)) or isinstance(b, (Obj, Stack, list, dict)):
            return a is b
        return a == b and (a is None) == (b is None)

    # expressions --------------------------------------------------------------
    def hint(self, name):
        for rx, v in self.hints.items():
            if re.fullmatch(rx, name, re.I):
                return True, v
        return False, None

    def ev(self, e, fr):
        self.tick()
        k = e[0]
        if k == "lit":
            return e[1]
        if k == "name":
            n = e[1]
            if n in fr.env:
                return fr.env[n]
            if fr.this is not None and n in fr.this.f:
                return fr.this.f[n]
            ok, v = self.static_get(fr.cls, n)
            if ok:
                return v
            c = fr.cls
            while c and c["outer"]:
                c = self.cls(c["outer"], c)
                if c:
                    ok, v = self.static_get(c, n)
                    if ok:
                        return v
            if self.cls(n, fr.cls) or n[:1].isupper():
                return ClassRef(n)
            return ClassRef(n) if n.islower() and len(n) > 1 else Unknown(n)
        if k == "this":
            return fr.this if fr.this is not None else Unknown("this")
        if k == "field":
            o = self.ev(e[1], fr)
            return self.getfield(o, e[2], fr)
        if k == "index":
            a, i = self.ev(e[1], fr), self.ev(e[2], fr)
            if isinstance(a, Arr) and isinstance(i, int):
                return a[i] if 0 <= i < len(a) else Unknown("out of range")
            return Unknown(f"{lab(a)[:40] if unk(a) else 'array'}[{lab(i)}]")
        if k == "call":
            return self.call(e, fr)
        if k == "supercall":
            args = [self.ev(a, fr) for a in e[2]]
            sup = self.cls(fr.cls["super"], fr.cls) if fr.cls["super"] else None
            m = self.find(sup, e[1], args) if sup else None
            return self.invoke(m, fr.this, args) if m else Unknown(f"super.{e[1]}()")
        if k == "new":
            return self.new(e[1], [self.ev(a, fr) for a in e[2]], fr.cls, e[3])
        if k == "cond":
            c = self.ev(e[1], fr)
            t = self.truth(c, "cond")
            if t is None:
                a, b = self.ev(e[2], fr), self.ev(e[3], fr)
                return a if not unk(a) and self.same(a, b) else Unknown(f"{lab(c)} ? :")
            return self.ev(e[2] if t else e[3], fr)
        if k == "bin":
            return self.bin(e[1], e[2], e[3], fr)
        if k == "un":
            v = self.ev(e[2], fr)
            if unk(v):
                return Unknown(f"{e[1]}{v.label}") if e[1] != "!" or self.fork is None else (not self.fork.decide(v.label))
            try:
                return {"-": lambda: -v, "+": lambda: v, "!": lambda: not v, "~": lambda: ~v}[e[1]]()
            except TypeError:
                return Unknown("un")
        if k == "cast":
            v = self.ev(e[2], fr)
            if e[1] == "byte" and isinstance(v, int):
                return (v + 128) % 256 - 128
            return self.coerce(e[1], v)
        if k == "instanceof":
            v = self.ev(e[1], fr)
            if v is None:
                return False
            if isinstance(v, Obj):
                return self.is_a(v.cls, e[2])
            return Unknown(f"{lab(v)} instanceof {e[2]}") if unk(v) else Unknown(f"instanceof {e[2]}")
        if k == "assign":
            v = self.ev(e[3], fr)
            if e[1]:
                v = self.arith(e[1], self.ev(e[2], fr), v)
            self.store(e[2], v, fr)
            return v
        if k == "postinc":
            old = self.ev(e[2], fr)
            self.store(e[2], self.arith(e[1], old, 1), fr)
            return old
        if k == "array":
            return Arr(self.ev(x, fr) for x in e[1])
        if k == "newarray":
            dims = [self.ev(d, fr) if d is not None else None for d in e[2]]

            def mk(i):
                if i >= len(dims) or dims[i] is None:
                    return None
                if not isinstance(dims[i], int) or dims[i] > 70000 or dims[i] < 0:
                    return Unknown("array size")
                if i == len(dims) - 1:
                    return Arr([self.default(e[1])] * dims[i])
                return Arr(mk(i + 1) for _ in range(dims[i]))
            return mk(0)
        if k == "classlit":
            return ClassRef(e[1])
        return Unknown(k)

    def getfield(self, o, n, fr):
        if unk(o):
            ok, v = self.hint(n)
            return v if ok else Unknown(f"{o.label}.{n}" if o.label else n)
        if isinstance(o, ClassRef):
            c = self.ref(o, fr.cls)
            if c:
                ok, v = self.static_get(c, n)
                if ok:
                    return v
            if self.cls(n, fr.cls) or n[:1].isupper() or (n.islower() and not c):
                return ClassRef(n, o.name if c else None)
            return Unknown(f"{o.name}.{n}")
        if isinstance(o, Obj):
            if self.hints and "$sym" in o.f:
                ok, v = self.hint(n)
                if ok:
                    return v
            if n in o.f:
                return o.f[n]
            ok, v = self.static_get(o.cls, n)
            return v if ok else Unknown(f"{o.cls['name']}.{n}")
        if isinstance(o, Arr) and n == "length":
            return len(o)
        if isinstance(o, Stack):
            if n == "id":
                return o.target.f.get("id", Unknown("id")) if isinstance(o.target, Obj) else Unknown("id")
            return {"metadata": o.meta, "size": o.count}.get(n, Unknown(f"stack.{n}"))
        if o is None:
            return Unknown(f"null.{n}")
        return Unknown(n)

    def store(self, t, v, fr):
        k = t[0]
        if k == "name":
            n = t[1]
            if n in fr.env:
                fr.env[n] = v
            elif fr.this is not None and n in fr.this.f:
                fr.this.f[n] = v
                if n == "sprite":
                    fr.this.drawn = True
            elif self.static_set(fr.cls, n, v):
                self.named(v, n)
            else:
                fr.env[n] = v
        elif k == "field":
            o = self.ev(t[1], fr)
            if isinstance(o, Obj):
                if t[2] in o.f or not self.static_set(o.cls, t[2], v):
                    o.f[t[2]] = v
                    if t[2] == "sprite":
                        o.drawn = True
                self.named(v, t[2])
            elif isinstance(o, ClassRef):
                c = self.cls(o.name, fr.cls)
                if c:
                    self.static_set(c, t[2], v)
                self.named(v, t[2])
        elif k == "index":
            a, i = self.ev(t[1], fr), self.ev(t[2], fr)
            if isinstance(a, Arr) and isinstance(i, int) and 0 <= i < len(a):
                a[i] = v

    def named(self, v, n):
        """Remembers the static field a block, an item or a stack of it was stored in."""
        meta = None
        if isinstance(v, Stack):
            v, meta = v.target, v.meta
        if isinstance(v, Obj) and (n, meta) not in v.vars:
            v.vars.append((n, meta))

    def arith(self, op, a, b):
        if unk(a) or unk(b):
            if op == "+" and (isinstance(a, str) or isinstance(b, str)):
                return Unknown(f"{lab(a)}+{lab(b)}")
            return Unknown(f"({lab(a)} {op} {lab(b)})")
        try:
            if op == "+":
                if isinstance(a, str) or isinstance(b, str):
                    return self.s(a) + self.s(b)
                return a + b
            if op == "-":
                return a - b
            if op == "*":
                return a * b
            if op == "/":
                if isinstance(a, int) and isinstance(b, int):
                    return int(a / b)
                return a / b
            if op == "%":
                return a - b * int(a / b) if isinstance(a, int) and isinstance(b, int) else a % b
            if op == "&":
                return a & b
            if op == "|":
                return a | b
            if op == "^":
                return a ^ b
            if op in ("<<", ">>", ">>>"):
                if op == "<<":
                    r = (a << (b & 31)) & 0xFFFFFFFF
                    return r - (1 << 32) if r >> 31 else r
                return (a if op == ">>" else a & 0xFFFFFFFF) >> (b & 31)
            if op == "<":
                return a < b
            if op == ">":
                return a > b
            if op == "<=":
                return a <= b
            if op == ">=":
                return a >= b
        except (TypeError, ZeroDivisionError, ValueError):
            pass
        return Unknown(f"{lab(a)} {op} {lab(b)}")

    def s(self, v):
        return {None: "null", True: "true", False: "false"}.get(v, None) or str(v) if not isinstance(v, (list, dict, Obj, Stack)) else (v.f.get("$name", "obj") if isinstance(v, Obj) else "obj")

    def bin(self, op, l, r, fr):
        a = self.ev(l, fr)
        if op in ("&&", "||"):
            t = self.truth(a, "cond") if unk(a) else bool(a)
            if t is None:
                b = self.ev(r, fr)
                return Unknown(f"{lab(a)} {op} {lab(b)}")
            if t == (op == "||"):
                return t
            return self.ev(r, fr)
        b = self.ev(r, fr)
        if op in ("==", "!="):
            if unk(a) or unk(b):
                return Unknown(f"{lab(a)} {op} {lab(b)}")
            return self.same(a, b) == (op == "==")
        return self.arith(op, a, b)

    CONFIG = re.compile(r"(getOrCreate|get)\w*(Property|Id|ID|Int|Block|Item)\w*|getInt|getTag|getI", re.I)

    def call(self, e, fr):
        _, target, name, aex, line = e
        args = [self.ev(a, fr) for a in aex]
        if target is None:
            o = fr.this
            c = fr.this.cls if fr.this is not None else fr.cls
            if not self.find(c, name, args):
                c2 = fr.cls
                while c2 and c2["outer"] and not self.find(c2, name, args):
                    c2 = self.cls(c2["outer"], c2)
                if c2 and self.find(c2, name, args):
                    c, o = c2, None
        else:
            o = self.ev(target, fr)
            c = None
        if len(name) <= 2 and isinstance(o, Obj) and not self.find(o.cls, name, args):
            name = self.demap(o, name, args)
        if name in ("addOverride", "addCustomTexture") and args and isinstance(args[-1], str) and args[-1].endswith(".png"):
            v = Override(len(self.overrides))
            v.file = args[-1]
            self.overrides.append(v)
            return v
        if name in ("addName", "addLocalization", "addStringLocalization", "registerBlock", "registerLocalization"):
            self.events.append((name, args, fr.cls, line))
            if name == "addName" and len(args) >= 2:
                self.addname(args[0], args[-1])
                return None
            if name.startswith("add") and len(args) >= 2 and isinstance(args[-1], str):
                keys = [a for a in args[:-1] if isinstance(a, str) and not re.fullmatch(r"[a-z]{2}_[A-Z]{2}", a)]
                if keys:
                    self.loc.setdefault(keys[0], args[-1])
                return None
            if name == "registerBlock":
                if len(args) > 1 and isinstance(args[0], Obj) and isinstance(args[1], ClassRef):
                    args[0].itemblock = self.cls(args[1].name, fr.cls)
                return None
        if unk(o):
            ok, v = self.hint(name)
            if ok:
                return v
            if self.CONFIG.fullmatch(name):                 # a config read: its default value
                ints = [a for a in args if isinstance(a, int) and not isinstance(a, bool)]
                if ints:
                    return PropInt(ints[-1])
            return Unknown(f"{o.label}.{name}()")
        if isinstance(o, PropInt):
            return int(o) if name in ("getInt", "intValue") else o
        if isinstance(o, ClassRef):
            if name in ("getSimpleName", "getName"):
                return o.name
            if o.name == "Class" and name == "forName" and args and isinstance(args[0], str):
                return ClassRef(re.split(r"[.$]", args[0])[-1])
            if name in ("getField", "getDeclaredField") and args and isinstance(args[0], str):
                return FieldRef(o, args[0])
            if name in ("newInstance", "getConstructor", "getDeclaredConstructor"):
                return self.new(o.name, args, fr.cls, line) if name == "newInstance" else o
            r = self.native_static(o.name, name, args)
            if r is not NotImplemented:
                return r
            c = self.ref(o, fr.cls)
            if c is None:
                return Unknown(f"{o.name}.{name}()")
            if c["kind"] == "enum" and name == "values":
                return Arr(self.enum(c))
            self.clinit(c)
            m = self.find(c, name, args)
            if m is None:
                return Unknown(f"{o.name}.{name}()")
            ok, v = self.hint(name)
            if ok and self.fork is not None:
                return v
            return self.invoke(m, None, args)
        if isinstance(o, FieldRef):
            return self.getfield(o.owner, o.name, fr) if name == "get" else o
        if target is not None and not isinstance(o, Obj):
            return self.native(o, name, args)
        if isinstance(o, Obj):
            if "$ordinal" in o.f and name in ("ordinal", "name", "toString") and not self.find(o.cls, name, args):
                return o.f["$ordinal" if name == "ordinal" else "$name"]
            c = c or o.cls
        if c is not None and c["kind"] == "enum" and name == "values":
            return Arr(self.enum(c))
        m = self.find(c, name, args)
        if m is None:
            ok, v = self.hint(name)
            return v if ok else Unknown(f"{name}()")
        if self.fork is not None or (isinstance(o, Obj) and "$sym" in o.f and self.hints):
            ok, v = self.hint(name)
            if ok and target is not None and not name.startswith("getSprite"):
                return v
        return self.invoke(m, None if m["static"] else o, args)

    def addname(self, obj, text):
        meta = None
        if isinstance(obj, Stack):
            obj, meta = obj.target, obj.meta
        if isinstance(obj, Obj) and isinstance(text, str):
            obj.names.setdefault(meta if not unk(meta) else None, text)

    def native_static(self, cn, name, a):
        if any(unk(x) for x in a) and cn in ("Math", "Integer", "String", "MathHelper"):
            if cn == "Integer" and len(a) == 1:
                return a[0]
            return Unknown(f"{cn}.{name}({','.join(lab(x) for x in a)})")
        try:
            if cn == "Math":
                import math
                f = {"abs": abs, "min": min, "max": max, "floor": math.floor, "ceil": math.ceil, "sqrt": math.sqrt,
                     "round": lambda x: math.floor(x + .5), "sin": math.sin, "cos": math.cos, "pow": pow}.get(name)
                return f(*a) if f else Unknown(f"Math.{name}")
            if cn == "Integer" and name in ("parseInt", "valueOf", "toString"):
                return str(a[0]) if name == "toString" else int(a[0])
            if cn == "Character" and name in ("toLowerCase", "toUpperCase"):
                return getattr(chr(a[0]) if isinstance(a[0], int) else a[0], "lower" if name == "toLowerCase" else "upper")()
            if cn == "String" and name in ("valueOf", "format"):
                if name == "valueOf":
                    return self.s(a[0])
                return re.sub(r"%[\d$.]*[sd]", "{}", a[0]).format(*[self.s(x) for x in (a[1] if len(a) > 1 and isinstance(a[1], Arr) else a[1:])])
            if cn == "Arrays" and name == "asList":
                return a[0] if len(a) == 1 and isinstance(a[0], Arr) else Arr(a)
            if cn in ("System", "Logger", "FMLLog", "Minecraft", "ModLoader", "MinecraftForge", "MinecraftForgeClient", "Thread"):
                return Unknown(f"{cn}.{name}()")
        except Exception:
            return Unknown(f"{cn}.{name}()")
        return NotImplemented

    def native(self, o, name, a):
        try:
            if isinstance(o, Stack):
                if name in ("getMetadata", "getDamage"):
                    return o.meta
                if name == "getItem":
                    return o.target
                if name == "copy":
                    return Stack(o.target, o.count, o.meta)
                return Unknown(f"stack.{name}()")
            if isinstance(o, str):
                f = {"equals": lambda x: o == x, "equalsIgnoreCase": lambda x: o.lower() == x.lower(), "length": lambda: len(o),
                     "toLowerCase": lambda *x: o.lower(), "toUpperCase": lambda *x: o.upper(), "trim": lambda: o.strip(),
                     "isEmpty": lambda: not o, "startsWith": lambda x: o.startswith(x), "endsWith": lambda x: o.endswith(x),
                     "contains": lambda x: x in o, "substring": lambda *x: o[slice(*x)], "indexOf": lambda x: o.find(x),
                     "charAt": lambda i: ord(o[i]), "replace": lambda x, y: o.replace(x, y), "toString": lambda: o,
                     "concat": lambda x: o + x, "split": lambda *x: Arr(o.split(x[0]))}.get(name)
                return f(*a) if f else Unknown(f"str.{name}()")
            if isinstance(o, Arr):
                if name in ("add", "addElement", "addLast"):
                    o.insert(a[0], a[1]) if len(a) == 2 else o.append(a[0])
                    return True
                if name == "addAll":
                    o.extend(a[0])
                    return True
                if name in ("get", "elementAt"):
                    return o[a[0]]
                if name == "clone":
                    return Arr(o)
                return {"size": lambda: len(o), "isEmpty": lambda: not o, "contains": lambda: any(x is a[0] for x in o)}.get(name, lambda: Unknown(f"list.{name}()"))()
            if isinstance(o, dict):
                key = (lambda x: id(x) if isinstance(x, (Obj, Stack, Arr)) else x)
                if name in ("put", "setProperty"):
                    o[key(a[0])] = a[1]
                    if isinstance(a[0], str) and isinstance(a[1], str):
                        self.loc.setdefault(a[0], a[1])
                    return None
                if name == "get":
                    return o.get(key(a[0]))
                if name == "containsKey":
                    return key(a[0]) in o
                if name == "values":
                    return Arr(o.values())
                return Unknown(f"map.{name}()")
        except Exception:
            pass
        return Unknown(f"{lab(o)[:30]}.{name}()")


class Override(int):
    """A sprite index ModLoader hands out for a file of its own (addOverride): the file is the sprite."""
    file = None


class PropInt(int):
    """A config property whose default is known; .value keeps the default."""


_old_getfield = World.getfield


def _getfield(self, o, n, fr):
    if isinstance(o, PropInt):
        return int(o)
    return _old_getfield(self, o, n, fr)


World.getfield = _getfield


class Frame:
    def __init__(self, cls, this, env):
        self.cls, self.this, self.env, self.line = cls, this, env, 0


class Fork:
    """One path through the unknown conditions; `paths` enumerates them all."""

    def __init__(self, script):
        self.script, self.log, self.memo = script, [], {}

    def decide(self, label):
        for neg, pos in (("!=", "=="),):
            if neg in label and "==" not in label:
                return not self.decide(label.replace(neg, pos))
        if label in self.memo:
            return self.memo[label]
        i = len(self.log)
        v = self.script[i] if i < len(self.script) else False
        self.log.append((label, v))
        self.memo[label] = v
        return v


def paths(world, fn, limit=48):
    """[(conditions, value)] over every combination of unknown conditions fn meets."""
    out, todo = [], [[]]
    while todo and len(out) < limit:
        script = todo.pop(0)
        fork = Fork(script)
        world.fork, world.steps, world.limit, world.depth = fork, 0, 200000, 0
        try:
            v = fn()
        except (Thrown, Brk):
            v = Unknown("throws")
        except (Budget, RecursionError):
            v = Unknown("budget")
        finally:
            world.fork, world.limit = None, 10 ** 9
        out.append((fork.log, v))
        for i in range(len(script), len(fork.log)):
            todo.append([x for _, x in fork.log[:i]] + [True])
    return out
