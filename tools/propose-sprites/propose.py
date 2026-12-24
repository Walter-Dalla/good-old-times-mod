#!/usr/bin/env python3
"""Proposes cut-sprites.py rows for our texture names, from the catalog of the original code.

Usage (from the repository root, or any folder):
    python3 -I tools/propose-sprites/propose.py eval <group>...   measure against the rows tools/cut-sprites.py cuts
    python3 -I tools/propose-sprites/propose.py todo <group>...   the textures tools/gen-textures.py still draws
    python3 -I tools/propose-sprites/propose.py list <group>      rows for a mod not recreated yet (suggested names)
Options: --reference <dir>, --rows (print each row), --out <file.json>. The groups are the keys of GROUPS in catalog.py.

<dir> holds decompiled-named/ and original/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so
pass the main checkout's folder). When it is absent the script says so and exits 0. Python 3 standard library only.
The Portal Gun is not in `todo`: its textures stay drawn, by the owner's decision.

Each proposal is SURE, DOUBT (with the reason) or NONE. The tile index always comes from the
code; the picture is only used to raise a doubt (empty tile), never to pick an index.
"""
import argparse
import importlib
import json
import os
import pkgutil
import re
import runpy
import sys
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.dont_write_bytecode = True
from catalog import Catalog, GROUPS, ROOT, reference_missing, reference_option  # noqa: E402
from minijava import Override, Unknown, paths  # noqa: E402

# the original moves these; one still tile is not its look
ANIMATED = {"block/oil_still.png", "block/oil_flow.png", "block/fuel_still.png", "block/fuel_flow.png"}
WOOL = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue",
        "brown", "green", "red", "black"]
COLOUR = {**{c.replace("_", " "): c for c in WOOL}, "cloud": "light_blue", "light grey": "light_gray", "dark grey": "gray",
          "dark gray": "gray", "grey": "gray", "silver": "light_gray"}
FACES = {"front": [3], "back": [2], "top": [1], "bottom": [0], "side": [4, 5], "sides": [4, 5], "end": [0, 1]}
ACTIVE = {"active", "lit", "on", "used", "open"}
LIQUID = {"still", "flow"}
SAME = {"golden": "gold", "wooden": "wood", "legs": "leggings", "bodyarmor": "chestplate", "spade": "shovel", "grey": "gray",
        "fiber": "fibre", "centerfuge": "centrifuge", "matter": "matter", "adv": "advanced", "elec": "electric", "uran": "uranium",
        "boxes": "box", "sapling": "sapling", "geo": "geothermal", "gen": "generator", "colored": "", "item": "", "block": "",
        "of": "", "the": "", "a": "", "gui": "", "tile": "", "entity": "", "crop": "crop", "2xins": "double insulated",
        "4xins": "quad insulated", "ins": "insulated", "cf": "construction foam", "chassi": "chassis"}


def toks(s):
    s = re.sub(r"([a-z0-9])([A-Z])", r"\1 \2", s or "")
    s = re.sub(r"([A-Z]+)([A-Z][a-z])", r"\1 \2", s)
    out = []
    for t in re.findall(r"[a-z0-9]+", s.lower()):
        for u in SAME.get(t, t).split():
            out.append(u[:-1] if len(u) > 4 and u.endswith("s") and not u.endswith("ss") else u)
    return out


def sim(a, b):
    """1.0 for the same words, less for partly the same ones."""
    if not a or not b:
        return 0.0
    if sorted(a) == sorted(b) or "".join(a) == "".join(b):
        return 1.0
    common = len(set(a) & set(b))
    return 0.9 * 2 * common / (len(set(a)) + len(set(b)))


class Names:
    """Our side: texture path -> words, face, state, stage, colour."""

    def __init__(self):
        self.lang = json.load(open(f"{ROOT}/src/main/resources/assets/good-old-times/lang/en_us.json"))

    def display(self, kind, ident):
        for k in (kind, "block" if kind == "item" else "item"):
            v = self.lang.get(f"{k}.good-old-times.{ident}")
            if v:
                return v
        return None

    def parse(self, path):
        cat, _, name = path[:-4].rpartition("/")
        t = {"path": path, "cat": cat, "name": name, "face": None, "active": False, "stage": None, "colour": None, "extra": []}
        parts = name.split("_")
        base = list(parts)
        m = re.fullmatch(r"(?:stage)?(\d+)", base[-1])
        if m and len(base) > 1 and cat.startswith("block"):
            t["stage"] = int(m.group(1))
            base.pop()
        while cat.split("/")[0] in ("block", "item") and len(base) > 1 and (base[-1] in FACES or base[-1] in ACTIVE or base[-1] in LIQUID):
            w = base.pop()
            if w in LIQUID:
                t["liquid"] = True
            elif w in FACES:
                t["face"] = w
            else:
                t["active"] = w
        if not self.display(cat.split("/")[0], "_".join(base)):
            for c in sorted(WOOL, key=len, reverse=True):
                j = "_".join(base)
                if j.endswith("_" + c) and len(j) > len(c) + 1:
                    t["colour"], base = c, j[:-len(c) - 1].split("_")
                    break
        ident = "_".join(base)
        t["active"] = t["active"] or (cat.startswith("gui") and parts[-1] in ACTIVE)
        t["ident"] = ident
        t["display"] = self.display(cat.split("/")[0], ident) or self.display(cat.split("/")[0], name)
        t["words"] = [toks(ident)] + ([toks(t["display"])] if t["display"] else [])
        # names that carry our own disambiguation prefix of the mod
        alt = re.sub(r"^(ic2|buildcraft|forestry|redpower|logistics)_", "", ident)
        if alt != ident:
            t["words"].append(toks(alt))
        return t


class Archive:
    def __init__(self, reference):
        self.reference = reference
        self.where, self.zips, self.img = {}, {}, {}
        folder = f"{reference}/original/mods"
        for f in sorted(os.listdir(folder)):
            p = f"{folder}/{f}"
            if os.path.isdir(p):
                for d, _, fs in os.walk(p):
                    for x in fs:
                        if x.endswith(".png"):
                            self.where.setdefault(os.path.relpath(os.path.join(d, x), p), []).append(f)
                continue
            if zipfile.is_zipfile(p):
                self.zips[f] = zipfile.ZipFile(p)
                for n in self.zips[f].namelist():
                    if n.endswith(".png"):
                        self.where.setdefault(n, []).append(f)
        self.cut = runpy.run_path(f"{ROOT}/tools/cut-sprites.py", run_name="cut")
        try:
            self.cut["add_tables"](self.cut["SPRITES"])         # the rows of tools/tables/, which cut-sprites adds in its main
        except ValueError as error:
            print(f"propose-sprites: nothing done. {error}", file=sys.stderr)
            sys.exit(2)

    def find(self, sheet):
        return self.where.get(sheet.lstrip("/"), [None])[0]

    def pixels(self, sheet, index):
        """The tile's pixels, or None when the sheet cannot be read."""
        entry, arch = sheet.lstrip("/"), self.find(sheet)
        if not arch or arch not in self.zips or not isinstance(index, int) or not 0 <= index < 256:
            return None
        self.empty(arch, entry, index)
        im = self.img[arch, entry]
        if im is None:
            return None
        w, h, rows = im
        s = w // 16
        x, y = index % 16 * s, index // 16 * s
        return tuple(tuple(p if p[3] else (0, 0, 0, 0) for p in r[x:x + s]) for r in rows[y:y + s])

    def empty(self, arch, entry, index):
        """True if the tile is fully transparent or outside the sheet."""
        key = (arch, entry)
        if key not in self.img:
            try:
                self.img[key] = self.cut["decode"](self.zips[arch].read(entry), entry)
            except Exception:
                self.img[key] = None
        im = self.img[key]
        if im is None:
            return False
        w, h, rows = im
        s = w // 16
        x, y = index % 16 * s, index // 16 * s
        if y + s > h:
            return True
        return all(px[3] == 0 for r in rows[y:y + s] for px in r[x:x + s])


class Matcher:
    def __init__(self, group, arch):
        self.group, self.arch = group, arch
        self.c = c = Catalog(group, arch.reference)
        self.w = c.w
        self.entries = []
        stems, keyed = {}, {}
        objs = c.obj_list()
        for o in objs:                        # an item keyed or named after the class it stands for (BuildCraft pipes)
            if c.kind(o) == "item":
                k, n = c.name(o, 0)
                if k and n:
                    keyed.setdefault(k.split(".")[-1], []).append(n)
        for o in objs:
            if c.kind(o) == "item":
                for v, meta in o.vars:
                    k, n = c.name(o, meta if isinstance(meta, int) else 0)
                    if n:
                        stems.setdefault((re.sub(r"(Item|Block)$", "", v)), n)
        for o in objs:
            kind = c.kind(o)
            if kind == "other":
                q = self.other_query(o)
                if q:
                    words = [toks(re.sub(r"^(Crop|Trigger|Action|Filler)", "", o.cls["name"]))] + [toks(v) for v, _ in o.vars]
                    words += [toks(n) for n in keyed.get(o.cls["name"], [])]
                    for n in ("name", "getName", "getDescription", "getUniqueName"):
                        m = self.w.find(o.cls, n, [])
                        if m:
                            v = c.safe(lambda: self.w.invoke(m, o, []), 100000)
                            if isinstance(v, str):
                                words.append(toks(v))
                    self.entries.append({"o": o, "kind": "other", "meta": 0, "name": None, "key": None, "strong": words, "weak": [], "q": q})
                continue
            metas = {m: (k, n) for m, k, n in c.metas(o)}
            for v, m in o.vars:
                if isinstance(m, int) and 0 <= m < 256 and m not in metas:
                    metas[m] = (None, None)
            for m in o.names:
                if isinstance(m, int) and m not in metas:
                    metas[m] = c.name(o, m)
            for meta, (k, n) in metas.items():
                vs = [v for v, m in o.vars if m == meta or (m is None and meta == 0)]
                if n is None:
                    for v in vs:
                        n = n or stems.get(re.sub(r"(Item|Block)$", "", v))
                weak = [toks(v) for v in vs] + ([toks(re.sub(r"^(item|block|tile)\.", "", k))] if k else []) + [toks(o.cls["name"])]
                self.entries.append({"o": o, "kind": kind, "meta": meta, "name": n, "key": k, "strong": [toks(n)] if n else [], "weak": weak})
        self.order = self.colour_order()

    def other_query(self, o):
        n = self.w.textured(o.cls)
        for k in range(2):
            m = self.w.find(o.cls, n, [Unknown("p")] * k) if n else None
            if m and len(m["params"]) == k:
                return m
        return None

    def colour_order(self):
        """The mod's own colour numbering, seen where an object named after a colour takes a number."""
        votes = {"wool": 0, "dye": 0}
        for e in self.entries:
            for t in e["strong"] + e["weak"]:
                c = COLOUR.get(" ".join(t[:2])) or COLOUR.get(t[0] if t else "")
                if c and len(t) > 1:
                    nums = {e["meta"]} if e["meta"] else {a for a in getattr(e["o"], "args", []) if isinstance(a, int) and 0 <= a < 16}
                    if len(nums) == 1:
                        n = nums.pop()
                        votes["wool"] += WOOL.index(c) == n
                        votes["dye"] += 15 - WOOL.index(c) == n
        self.votes = votes
        if max(votes.values()) < 4 or votes["wool"] == votes["dye"]:
            return None
        return WOOL if votes["wool"] > votes["dye"] else WOOL[::-1]

    def rank(self, t):
        want = t["cat"].split("/")[0]
        crop = t["cat"].endswith("/crop")
        out = []
        for e in self.entries:
            s = max([sim(a, b) for a in t["words"] for b in e["strong"]] or [0])
            wk = max([sim(a, b) for a in t["words"] for b in e["weak"]] or [0])
            score = max(s, wk * 0.88)
            if wk == 1.0 and s < 1.0 and (s >= 0.45 or not e["name"]):
                score = max(score, 0.97)                 # the author's own variable or key has exactly our name
            if score < 0.5:
                continue
            good = e["kind"] == want or (want in ("gui", "entity") and e["kind"] == "other") or (crop and e["kind"] == "other")
            if crop and e["kind"] != "other":
                good = False
            tie = sum(max([sim(a, b) for b in e["strong"] + e["weak"]] or [0]) for a in t["words"])
            out.append((score - (0 if good else 0.1 if e["kind"] == "other" else 0.15), round(s + wk + tie, 3), e, s))
        out.sort(key=lambda x: (-round(x[0], 3), -x[1]))
        return out

    def tiles(self, e, t):
        """(set of tiles, reasons for doubt, method evidence)."""
        c, o, why = self.c, e["o"], []
        hints, meta = {}, e["meta"]
        if t["active"]:
            hints["(get|is)?(active|burning|working|lit|powered|running)"] = True
        else:
            hints["(get|is)?(active|burning|working|lit|powered|running)"] = False
        if t["stage"] is not None:
            hints["size|stage|age|growth"] = t["stage"]
            if e["kind"] == "block":
                meta = t["stage"]
        if t["colour"]:
            idx = (self.order or WOOL).index(t["colour"])
            hints[r"(foam|get)?colou?r"] = idx
            if not self.order:
                why.append("colour order not seen in the code: wool order assumed")
            if len([x for x in self.entries if x["o"] is o]) == 1:
                meta = idx
        else:
            hints[r"(foam|get)?colou?r"] = 0
        if e["kind"] == "other":
            m = e["q"]
            self.w.hints = hints
            try:
                st = paths(self.w, lambda: self.w.invoke(m, o, [Unknown("p")] * len(m["params"])))
            finally:
                self.w.hints = {}
            return self.pick(st, t, why), why, m
        if e["kind"] == "item":
            st, m = c.states(o, meta, hints=hints)
            v = self.pick(st, t, why)
            if t["active"] and not why:
                why.append(f"no state '{t['active']}' found in the code of this item")
            layered = c.layered(o)
            if layered:
                why.append(f"the sprite method of {layered} takes a layer: the original draws more than one tile")
            return v, why, m
        faces = FACES.get(t["face"], range(6))
        self.roles(e, t, why)
        got, m = {}, None
        for f in faces:
            inv, m1 = c.inventory(o, meta, f)
            wst, m2 = c.states(o, meta, f, hints)
            m = m or m1
            a = self.pick(inv, t, []) if inv else set()
            if not t["active"] and wst and a:
                b = self.pick(wst, t, [])
                if b != a and all(isinstance(x, int) for x in b) and f == faces[0]:
                    why.append(f"in the world the code returns {sorted(b)}, in the inventory {sorted(map(str, a))}")
            if t["active"] or t["colour"] or t["stage"] is not None or not a:
                why[:] = [x for x in why if not x.startswith("in the world")] if t["colour"] and self.order else why
                b = self.pick(wst, t, why if f == faces[0] else [])
                base_hints = dict(hints)
                if t["active"]:
                    base_hints["(get|is)?(active|burning|working|lit|powered|running)"] = False
                    off = self.pick(c.states(o, meta, f, base_hints)[0], {**t, "active": False}, [])
                    if b == off and not any("does not change" in x for x in why):
                        why.append("the original does not change this face when active")
                m = m2 or m
                a = b or a
            got[f] = a
        vals = set().union(*got.values()) if got else set()
        sheet = c.sheet(o)
        if len(vals) > 1:
            pics = {self.arch.pixels(sheet, v) for v in vals}
            if len(pics) == 1 and None not in pics:           # different numbers, same picture
                vals = got[faces[0]]
        if t["face"] == "side" and len(vals) == 1:
            others = {f: c.inventory(o, meta, f)[0] for f in (0, 1, 2)}
            diff = {n: self.pick(others[f], t, []) for f, n in ((0, "bottom"), (1, "top"), (2, "back"))}
            mine = {self.arch.pixels(sheet, v) for v in vals}
            t["split"] = {n: sorted(x for x in v if isinstance(x, int)) for n, v in diff.items()
                          if v and v != vals and {self.arch.pixels(sheet, x) for x in v} != mine}
        if len(vals) > 1:
            why.append("faces differ: " + ", ".join(f"{f}={sorted(map(str, v))}" for f, v in got.items()))
            if t["face"] == "side":
                vals = got[4]
        return vals, why, m

    def roles(self, e, t, why):
        """Doubt when the block has one name but its faces move with the metadata in an unusual way."""
        o = e["o"]
        if t["stage"] is not None or t["colour"] or len([x for x in self.entries if x["o"] is o]) > 1:
            return
        if t["face"]:
            flat = {repr([v for _, v in self.c.inventory(o, meta, f)[0]]) for meta in range(16) for f in range(6)}
            if len(flat) > 1 and len({repr([v for _, v in self.c.inventory(o, 0, f)[0]]) for f in range(6)}) == 1:
                why.append(f"all faces have one tile, but it changes with the metadata: {sorted(flat)[:4]}")
                return
        tab = {}
        for meta in range(6):
            for f in range(6):
                st, _ = self.c.inventory(o, meta, f)
                if not st:
                    return
                tab[meta, f] = repr(st[0][1])
        # role of the requested face when the block faces each horizontal side, against the inventory picture
        want = {"front": lambda m: m, "top": lambda m: 1, "bottom": lambda m: 0, "back": lambda m: m ^ 1}.get(t["face"])
        seen = {tab[m, want(m)] for m in (2, 3, 4, 5)} if want else {tab[m, f] for m in (2, 3, 4, 5) for f in (2, 3, 4, 5) if f not in (m, m ^ 1)}
        shown = {tab[0, f] for f in FACES.get(t["face"], range(6))}
        if t["face"] is None and len({tuple(tab[m, f] for f in range(6)) for m in range(6)}) == 1:
            return
        if seen != shown:
            why.append(f"the tile depends on the metadata: {sorted(seen)} when placed, {sorted(shown)} in the inventory")

    def pick(self, st, t, why):
        """The path of the unknown conditions that fits the state asked for."""
        if not st:
            return set()
        if len({repr(v) for _, v in st}) == 1:
            return {st[0][1]}

        def score(log):
            s = 0
            for label, v in log:
                if "instanceof" in label:
                    s += v
                elif re.search(r"null", label):
                    s += (not v) * 0.5
                else:
                    s += (v == bool(t["active"])) * 1.0 - 0.1 * v * (not t["active"])
            return s - 0.01 * len(log)
        best = max(st, key=lambda x: score(x[0]))
        why.append("condition the script does not know: " + "; ".join(sorted({l for lg, _ in st for l, _ in lg}))[:160])
        return {best[1]}

    def sheet(self, e):
        s = self.c.sheet(e["o"])
        if s.startswith("?") and e["kind"] == "other":        # a pipe is drawn from the sheet of the item keyed after it
            for x in self.entries:
                if x["kind"] == "item" and (x["key"] or "").split(".")[-1] == e["o"].cls["name"]:
                    return self.c.sheet(x["o"])
        return s

    def own_sprite(self, o, kind):
        """False when neither the class nor the registration gives the block or item a sprite."""
        if kind == "other" or o.f.get("sprite") or o.drawn:
            return True
        for k in self.w.chain(o.cls):
            if k["tag"] == "mc":
                return False
            if any(m["name"] == "getSprite" for m in k["methods"]):
                return True
        return False

    def renderer(self, o):
        words = toks(re.sub(r"^(Block|Item|Tile)", "", o.cls["name"]))
        out = []
        for c in self.w.classes.values():
            if c["tag"] in self.c.units and "render" in c["name"].lower() and set(words) & set(toks(c["name"])):
                out.append(c["name"])
        return out[:4]

    # ---------------------------------------------------------------- whole files
    def whole(self, t):
        """Screens, armour and entity skins: the file whose name or whose screen class fits best."""
        if not hasattr(self, "files"):
            units = {u for u in self.c.units}
            self.files = {}
            refs = {}
            for c in self.w.classes.values():
                if c["tag"] in units:
                    for k, v, _ in c["toks"]:
                        if k == "s" and v.endswith('.png"'):
                            refs.setdefault(v.strip('"').lstrip("/"), set()).add(c["name"])
                        if k == "s" and re.fullmatch(r'"\w+/\w+"', v):
                            for n in ("_1", "_2"):
                                refs.setdefault(f"armor/{v[1:-1]}{n}.png", set()).add("armor")
            for p, cs in refs.items():
                a = self.arch.find(p)
                if a:
                    self.files[p] = (a, cs)
            for e in self.entries:                     # an atlas is never a sprite by itself
                self.files.pop(self.c.sheet(e["o"]).lstrip("/"), None)
        out = []
        words = t["words"] + [toks(t["name"])]
        for p, (a, cs) in self.files.items():
            stem = os.path.basename(p)[:-4]
            if t["cat"].startswith("entity/equipment"):
                if not p.startswith("armor/") or stem[-2:] != ("_2" if "leggings" in t["cat"] else "_1"):
                    continue
                stem = stem[:-2]
            elif t["cat"].startswith("gui") != ("gui" in p.lower()):
                continue
            s = max(sim(x, toks(stem)) for x in words)
            g = max([sim(x, toks(re.sub(r"^(Gui|Render|Container)", "", c))) for x in words for c in cs] or [0])
            sc = max(s, g * 0.97)
            if sc >= 0.55:
                out.append((sc, p, a))
        out.sort(key=lambda x: -x[0])
        return out

    def propose(self, t):
        r = self.match(t)
        if r["path"] in ANIMATED:
            r["status"], r["why"] = "DOUBT", r["why"] + ["animated in game"]
        return r

    def match(self, t):
        r = {"path": t["path"], "status": "NONE", "row": None, "why": [], "from": None}
        cat = t["cat"]
        tileable = cat.split("/")[0] in ("block", "item") or cat.startswith("gui/")
        if tileable and not cat.startswith("gui/container"):
            ranked = self.rank(t)
            if ranked:
                pick = 0
                for n, x in enumerate(ranked[:4]):            # an entry with an empty tile gives way to the next of the same strength
                    if x[0] < ranked[0][0] - 0.06:
                        break
                    v = [i for i in self.tiles(x[2], dict(t))[0] if isinstance(i, int)]
                    pic = self.arch.pixels(self.sheet(x[2]), v[0]) if v else None
                    if v and (isinstance(v[0], Override) or pic and any(p[3] for r_ in pic for p in r_)):
                        pick = n
                        break
                ranked = ranked[pick:]
                sc, tie, e, strong = ranked[0]
                vals, why, m = self.tiles(e, t)
                rivals = [x for x in ranked[1:6] if x[0] >= sc - 0.04 and not (strong == 1.0 and x[3] < 1.0)]
                o = e["o"]
                sheet = self.sheet(e)
                arch = self.arch.find(sheet) if not sheet.startswith("?") else None
                ints = [v for v in vals if isinstance(v, int) and not isinstance(v, bool)]
                r["renderer"] = self.renderer(o) if not arch and not ints else None
                r["from"] = f"{o.cls['name']}#{e['meta']} {e['name'] or e['key'] or ''} <- {m['cls']['name'] + ':' + str(m['line']) if m else 'sprite field'}; " \
                            f"new at {o.where['name'] if o.where else '?'}:{o.line}"
                if sc < 0.97:
                    why.append(f"name match {sc:.2f} ({e['name'] or e['key'] or o.cls['name']})")
                own = self.own_sprite(o, e["kind"])
                if not own and ints in ([0], []):
                    r.update(status="NONE", row=None, score=0, renderer=self.renderer(o),
                             why=[f"{o.cls['name']} names no sprite: drawn by a renderer class ({', '.join(self.renderer(o)) or 'not found'})"])
                    return r
                if len(ints) == 1 and isinstance(ints[0], Override):
                    f = ints[0].file.lstrip("/")
                    if self.arch.find(f) is None:
                        why.append(f"file not found: {f}")
                    r.update(row=(self.arch.find(f), f, "whole"), why=why, status="DOUBT" if why else "SURE", score=sc)
                elif len(ints) == 1:
                    i = ints[0]
                    for x in rivals:
                        if x[1] >= tie - 0.001 or x[0] > sc - 0.01 and x[1] > tie - 0.15:
                            v2, _, _ = self.tiles(x[2], dict(t))
                            if v2 != vals or self.c.sheet(x[2]["o"]) != sheet:
                                why.append(f"another candidate: {x[2]['o'].cls['name']}#{x[2]['meta']} {x[2]['name']} {sorted(map(str, v2))}")
                                break
                    if sheet in ("/terrain.png", "/gui/items.png"):
                        why.append("sprite of the base game's atlas")
                        arch = "minecraft"
                    elif arch is None:
                        why.append(f"sheet not found: {sheet}")
                    elif not 0 <= i < 256:
                        why.append("index outside the sheet")
                    elif self.arch.empty(arch, sheet.lstrip("/"), i):
                        why.append("the tile is empty in the sheet")
                    r.update(row=(arch, sheet.lstrip("/"), i), why=why, status="DOUBT" if why else "SURE", score=sc)
                    if t.get("split"):
                        r["split"] = t["split"]
                else:
                    why.append(f"no single index: {sorted(map(str, vals))[:4]}")
                    r.update(why=why, status="DOUBT", score=sc)
                if sc >= 0.75 and r["row"]:
                    return r
        files = self.whole(t)
        if files and (r["row"] is None or files[0][0] > r.get("score", 0)):
            sc, p, a = files[0]
            why = [f"file name match {sc:.2f}"] if sc < 0.97 else []
            if cat in ("block", "item") and files[0][1].count("/"):
                why.append("a whole file for a block or item: check the size")
            if len(files) > 1 and files[1][0] >= sc - 0.04:
                why.append(f"another candidate: {files[1][1]}")
            return {"path": t["path"], "status": "DOUBT" if why else "SURE", "row": (a, p, "whole"), "why": why, "from": "file", "score": sc}
        if r["row"] and r.get("score", 1) < 0.55:
            r["status"], r["why"] = "NONE", r["why"] + ["match too weak"]
            r["row"] = None
        return r


# -------------------------------------------------------------------- our lists

MODULE_GROUP = {"ic2": "ic2", "buildcraft": "buildcraft", "advancedmachines": "advancedmachines", "compactsolars": "compactsolars",
                "portalgun": None, "forestry": None, "redpower": "redpower", "core": "ic2", "ironchests": "ironchests"}


def drawn():
    """group -> texture paths gen-textures.py still draws, without the modules that stay drawn (group None)."""
    sys.path.insert(0, f"{ROOT}/tools")
    textures = importlib.import_module("textures")
    out = {}
    for i in sorted(pkgutil.iter_modules(textures.__path__), key=lambda m: m.name):
        group = MODULE_GROUP[i.name.split("_")[0]]
        for p in getattr(importlib.import_module(f"textures.{i.name}"), "TEXTURES", {}) if group else ():
            out.setdefault(group, []).append(p)
    return out


def group_of(archive):
    a = archive.lower()
    for k, g in (("buildcraft", "buildcraft"), ("industrial", "ic2"), ("forestry", "forestry"), ("enderstorage", "enderstorage"),
                 ("redpower", "redpower"), ("logistics", "logistics")):
        if a.startswith(k):
            return g


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("mode", choices=("list", "todo", "eval"))
    parser.add_argument("groups", nargs="+", metavar="group", help=", ".join(GROUPS))
    parser.add_argument("--rows", action="store_true", help="print each row")
    parser.add_argument("--out", metavar="file.json", help="write the proposals there, for contact.py")
    reference_option(parser)
    args = parser.parse_intermixed_args(argv)
    mode, groups = args.mode, args.groups
    unknown = [g for g in groups if g not in GROUPS]
    if unknown:
        parser.error(f"unknown group: {', '.join(unknown)} (known: {', '.join(GROUPS)})")
    if reference_missing(args.reference):
        return 0
    arch, names = Archive(args.reference), Names()
    rows = arch.cut["SPRITES"]
    result = {}
    if mode == "list":
        for g in groups:
            listing(g, arch)
        return 0
    todo = drawn() if mode == "todo" else None
    for g in groups:
        if todo is not None and g not in todo:
            print(f"== {g}: no texture to replace")
            continue
        m = Matcher(g, arch)
        paths_ = todo[g] if todo else [p for p, r in rows.items() if group_of(r[0]) == g]
        res = []
        for p in paths_:
            r = m.propose(names.parse(p))
            if not todo:
                want = rows[p]
                r["want"] = want
                r["ok"] = r["row"] is not None and tuple(r["row"][1:]) == tuple(want[1:])
            res.append(r)
        result[g] = res
        print(f"== {g}: {len(res)} textures; colour votes {m.votes}; {len(m.entries)} catalog entries; {len(m.w.errors)} evaluator errors")
        summary(res, bool(todo))
        if args.rows:
            for r in res:
                if todo or not r.get("ok") or r["status"] != "SURE":
                    print(" ", r["status"], r.get("ok", ""), r["path"], r["row"] and r["row"][1:], "want " + str(r["want"][1:]) if "want" in r else "", "|", "; ".join(r["why"])[:200], "|", r["from"])
    if args.out:
        with open(args.out, "w", encoding="utf-8") as f:
            json.dump(result, f, indent=1)
    return 0


def summary(res, todo):
    kinds = {"tile": [r for r in res if "want" not in r or r["want"][2] != "whole"], "whole": [r for r in res if "want" in r and r["want"][2] == "whole"]}
    for k, rs in kinds.items():
        if not rs:
            continue
        line = []
        for s in ("SURE", "DOUBT", "NONE"):
            x = [r for r in rs if r["status"] == s]
            line.append(f"{s} {len(x)}" + ("" if todo else f" (right {sum(r['ok'] for r in x)})"))
        print(f"   {k if not todo else 'all'}: {len(rs)} -> " + ", ".join(line))


def listing(group, arch):
    m = Matcher(group, arch)
    c = m.c
    n = sure = by_renderer = 0
    for e in m.entries:
        if e["kind"] == "other":
            continue
        o = e["o"]
        sheet = c.sheet(o)
        faces = [None] if e["kind"] == "item" else range(6)
        vals = {}
        for f in faces:
            st, _ = c.states(o, e["meta"]) if f is None else c.inventory(o, e["meta"], f)
            vals[f] = sorted({str(v) for _, v in st})
        n += 1
        ok = all(len(v) == 1 and v[0].lstrip("-").isdigit() for v in vals.values()) and arch.find(sheet)
        own = m.own_sprite(o, e["kind"])
        layered = c.layered(o)
        if layered:
            ok = False
        if not own:
            ok = False
            by_renderer += 1
        sure += bool(ok)
        print(f"  {'SURE ' if ok else 'DOUBT'} {e['kind']} {o.cls['name']}#{e['meta']} {e['name']!r} {sheet} {list(vals.values()) if own else 'no sprite in the code: renderer class ' + str(m.renderer(o))}{' takes a layer: ' + layered if layered else ''}")
    print(f"== {group}: {n} entries (one per named metadata), {sure} with one index per face and a sheet found, {by_renderer} that name no sprite (renderer class); {len(m.w.errors)} evaluator errors")
    for x in m.w.errors[:8]:
        print("   err", x[0].split("/")[-1], x[1][:150])


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
