#!/usr/bin/env python3
"""Catalog of the original sprites: every block, item and other textured object a 1.2.5 mod
registers, with the tile its own code returns per metadata, face and state.

Usage (from the repository root, or any folder):
    python3 -I tools/propose-sprites/catalog.py <group> [--reference <dir>] [--dump]

<dir> holds decompiled-named/ and original/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so
pass the main checkout's folder). When it is absent the script says so and exits 0. Python 3 standard library only.
"""
import argparse
import os
import re
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.dont_write_bytecode = True
sys.setrecursionlimit(20000)
from minijava import Arr, ClassRef, Fork, Obj, Stack, Unknown, World, paths, unk, Ret, Brk, Thrown, Budget  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
DEFAULT_REFERENCE = f"{ROOT}/.reference/ftb-retro"
MC = "minecraft-1.2.5-forge"
BC = ["buildcraft-client-A-core-3.1.5", "buildcraft-client-B-builders-3.1.5", "buildcraft-client-B-energy-3.1.5",
      "buildcraft-client-B-factory-3.1.5", "buildcraft-client-B-transport-3.1.5", "buildcraft-client-C-silicon-3.1.5"]
IC2 = ["industrialcraft-2-client_1.95b"]
RPC = ["RedPowerCore-2.0pr5b2"]
# group -> (units to catalog, units only read as dependencies, language files)
GROUPS = {
    "ic2": (IC2, BC[:1], ["config/IC2.lang"]),
    "buildcraft": (BC, [], []),
    "advancedmachines": (["AdvancedMachines_4.1_client"], IC2, ["config/IC2.lang"]),
    "compactsolars": (["mod_compactsolars-client-2.3.2.10"], IC2, ["config/IC2.lang"]),
    "forestry": (["forestry-client-A-1.4.4.5-FTB"], BC, []),
    "logistics": (["LogisticsPipes-BC3-0.2.5B"], BC, []),
    "enderstorage": (["EnderStorage-Client_1.1.1", "CodeChickenCore-Client_0.5.3"], [], []),
    "redpower": (RPC + ["RedPowerLighting-2.0pr5b2", "RedPowerWorld-2.0pr5b2"], [], ["redpower/redpower.lang"]),
    "redpower-rest": (["RedPowerMachine-2.0pr5b2", "RedPowerLogic-2.0pr5b2", "RedPowerControl-2.0pr5b2", "RedPowerWiring-2.0pr5b2"],
                      RPC + ["RedPowerWorld-2.0pr5b2", "RedPowerLighting-2.0pr5b2"], ["redpower/redpower.lang"]),
    "ee2": (["EE2ClientV1.4.6.7"], [], []),
    "wireless": (["WR-CBE_Core-Client_1.2.2", "WR-CBE_Addons-Client_1.2.2", "WR-CBE_RedPower-Client_1.2.2"],
                 ["CodeChickenCore-Client_0.5.3"] + RPC, ["redpower/redpower.lang"]),
    "portalgun": (["portalgun"], [], []),
    "ironchests": (["mod_ironchests-client-3.4.2.28"], [], []),
}
ENTRY = ("<init>", "preInit", "initialize", "preload", "load", "init", "modsLoaded", "postInit", "ModsLoaded")
WORLD = Unknown("world")


def read_lang(path):
    out = {}
    if os.path.isfile(path):
        for l in open(path, encoding="utf-8", errors="replace"):
            if "=" in l and not l.lstrip().startswith("#"):
                k, v = l.strip().split("=", 1)
                out.setdefault(k, v)
    return out


class Catalog:
    def __init__(self, group, reference=DEFAULT_REFERENCE):
        units, deps, langs = GROUPS[group]
        base = f"{reference}/decompiled-named"
        self.reference, self.units = reference, units
        self.w = w = World([(f"{base}/{u}", u) for u in units + deps] + [(f"{base}/{MC}", "mc")])
        for l in langs:
            w.loc.update(read_lang(f"{reference}/original/{l}"))
        self.run()
        self.entries = []
        self.missed = []

    def safe(self, fn, limit=40_000_000):
        w = self.w
        w.steps, w.limit, w.depth, w.fork = 0, limit, 0, None
        try:
            return fn()
        except (Ret, Brk, Thrown):
            return None
        except (Budget, RecursionError, AttributeError, TypeError, KeyError, IndexError, ValueError) as e:
            w.errors.append(("evaluator", f"{type(e).__name__}: {e}"))
            return None
        finally:
            w.limit = 10 ** 9

    def run(self):
        w = self.w
        mods = [c for c in list(w.classes.values()) if c["tag"] != "mc" and not c["abstract"]
                and (w.is_a(c, "BaseMod") or w.is_a(c, "NetworkMod"))]
        order = {u: i for i, u in enumerate(BC + RPC + IC2)}
        mods.sort(key=lambda c: (order.get(c["tag"], 99), c["name"]))
        insts = []
        for c in mods:
            self.safe(lambda: w.clinit(c))
            insts.append((c, self.safe(lambda: w.new(c["name"], [], c, c["line"]))))
        for names in (("preInit", "preload"), ("initialize", "load", "init"), ("modsLoaded", "postInit")):
            for c, o in insts:
                for n in names:
                    m = w.find(c, n, [])
                    if m and isinstance(o, Obj) and m["cls"]["tag"] != "mc":
                        self.safe(lambda: w.invoke(m, o, []))
        self.reached = len(w.created)
        for c in list(w.classes.values()):              # static fields nothing read yet (triggers, filler patterns)
            if c["tag"] in self.units:
                for f in c["fields"]:
                    if f["static"] and f["init"] is not None and c["toks"][f["init"]][1] == "new":
                        self.safe(lambda: w.static_get(c, f["name"]))
        made = {id(o.cls) for o in w.others}
        for c in list(w.classes.values()):              # textured classes only reflection creates (pipes)
            if c["tag"] in self.units and not c["abstract"] and c["kind"] == "class" and id(c) not in made and w.textured(c) \
                    and not w.is_a(c, "Item") and not w.is_a(c, "Block"):
                n = max([len(m["params"]) for m in c["methods"] if m["name"] == "<init>"] or [0])
                self.safe(lambda: w.new(c["name"], [Unknown("arg")] * n, c, c["line"]))
        # registration code no entry point reaches (plug-ins found by reflection, proxies): run each method on its own
        for _ in range(2):
            for c in list(w.classes.values()):
                if c["tag"] not in self.units:
                    continue
                for m in c["methods"]:
                    if m["body"] is None or id(m) in w.visited or m["name"].startswith("get"):
                        continue
                    t = c["toks"]
                    i, hit = m["body"], False
                    d = 0
                    while True:
                        v = t[i][1]
                        if t[i][0] == "o":
                            d += (v == "{") - (v == "}")
                        if d == 0:
                            break
                        if v in ("addName", "addLocalization") and t[i + 1][1] == "(" and m["name"] not in ("addName", "addLocalization"):
                            hit = True
                            break
                        if v == "new" and t[i + 1][0] == "i":
                            k = w.cls(t[i + 1][1], c)
                            if k and k["tag"] != "mc" and (w.is_a(k, "Item") or w.is_a(k, "Block") or w.textured(k)):
                                hit = True
                                break
                        i += 1
                    if hit:
                        args = [Unknown(n) for _, n in m["params"]]
                        if m["name"] == "<init>":
                            self.safe(lambda: w.new(c["name"], args, c, m["line"]))
                        else:
                            this = None
                            if not m["static"]:
                                this = Obj(c)
                                self.safe(lambda: w.construct(this, c, []))
                            self.safe(lambda: w.invoke(m, this, args))

    # ---------------------------------------------------------------- queries
    def obj_list(self):
        seen, out = set(), []
        for o in self.w.created + self.w.others:
            if id(o) in seen or (o.cls["tag"] not in self.units and (o.where is None or o.where["tag"] not in self.units)):
                continue
            seen.add(id(o))
            out.append(o)
        return out

    def kind(self, o):
        return "item" if self.w.is_a(o.cls, "Item") else "block" if self.w.is_a(o.cls, "Block") else "other"

    def sheet(self, o):
        w = self.w
        m = w.find(o.cls, "getTextureFile", [])
        v = self.safe(lambda: w.invoke(m, o, [])) if m else None
        if m is None or v is None:
            for f, x in o.f.items():
                if isinstance(x, str) and x.endswith(".png"):
                    v = x
        if isinstance(v, str):
            return v
        if unk(v):
            return f"?{v.label}"
        return {"item": "/gui/items.png", "block": "/terrain.png"}.get(self.kind(o), "?")

    def key(self, o, meta):
        """(translation key, English name) of the object at this metadata."""
        w = self.w
        target = o
        ib = getattr(o, "itemblock", None)
        if ib is not None:
            if getattr(o, "ib", None) is None:
                o.ib = Obj(ib)
                self.safe(lambda: w.construct(o.ib, ib, [o.f.get("id", 0) - 256 if isinstance(o.f.get("id"), int) else Unknown("id")]))
            target = o.ib
        k = None
        for args in ([Stack(target, 1, meta)], []):
            m = w.find(target.cls, "getTranslationKey", args)
            if m:
                k = self.safe(lambda: w.invoke(m, target, args), 200000)
                if isinstance(k, str):
                    break
        if not isinstance(k, str):
            return None, None
        for c in (k + ".name", k, "item." + k + ".name", "tile." + k + ".name"):
            if c in w.loc:
                return k, w.loc[c]
        return k, None

    def name(self, o, meta):
        k, n = self.key(o, meta)
        return k, o.names.get(meta) or (o.names.get(None) if meta == 0 or n is None else None) or n

    def layered(self, o):
        """The mod's own item class whose sprite method also takes a layer (the item is drawn as several tiles), or None."""
        if self.kind(o) != "item":
            return None
        for k in self.w.chain(o.cls):
            if k["tag"] == "mc" and k["name"] == "Item":      # the game's own version only calls the one without a layer
                return None
            if any(m["name"].startswith("getSprite") and len(m["params"]) > 1 and m["params"][0][0] in ("int", "ItemStack") for m in k["methods"]):
                return k["name"]
        return None

    def states(self, o, meta, face=None, hints=None):
        """[(conditions, tile)] of the object's own sprite method for one metadata (and face)."""
        w = self.w
        w.hints = {"getMetadata|getBlockMetadata|metadata|meta": meta, "getFacing|facing|getRotation|rotation": 3, **(hints or {})}
        try:
            if face is None:
                for n, a in (("getSprite", [Stack(o, 1, meta)]), ("getSprite", [meta])):
                    m = w.find(o.cls, n, a)
                    if m and m["params"] and (m["params"][0][0] == "ItemStack") == isinstance(a[0], Stack):
                        return paths(w, lambda: w.invoke(m, o, a)), m
                return [([], o.f.get("sprite", Unknown("no sprite")))], None
            te = self.tile_entity(o, meta)
            if te is not None:
                w.hints["getBlockEntity|getTileEntity"] = te
            a = [WORLD, Unknown("x"), Unknown("y"), Unknown("z"), face]
            m = w.find(o.cls, "getSprite", a)
            return (paths(w, lambda: w.invoke(m, o, a)), m) if m else ([], None)
        finally:
            w.hints = {}

    def tile_entity(self, o, meta):
        """The block entity the block itself creates for this metadata, as freshly placed."""
        w = self.w
        if not hasattr(o, "tes"):
            o.tes = {}
        if meta not in o.tes:
            o.tes[meta] = None
            keep, w.hints = w.hints, {}
            for a in ([meta], []):
                for n in ("getBlockEntity", "createBlockEntity"):
                    m = w.find(o.cls, n, a)
                    if o.tes[meta] is None and m and len(m["params"]) == len(a) and m["cls"]["tag"] != "mc":
                        v = self.safe(lambda: w.invoke(m, o, a), 300000)
                        if isinstance(v, Obj):
                            v.f["$sym"] = True
                            o.tes[meta] = v
            w.hints = keep
        return o.tes[meta]

    def inventory(self, o, meta, face):
        w = self.w
        m = w.find(o.cls, "getSprite", [face, meta])
        return (paths(w, lambda: w.invoke(m, o, [face, meta])), m) if m else ([], None)

    def creative(self, o):
        """Metadata values the object puts in the creative menu."""
        w, out = self.w, set()
        for t in (o, getattr(o, "ib", None)):
            if t is None:
                continue
            m = w.find(t.cls, "addCreativeItems", [Arr()])
            if m and len(m["params"]) == 1:
                l = Arr()
                self.safe(lambda: w.invoke(m, t, [l]), 400000)
                out |= {x.meta for x in l if isinstance(x, Stack) and isinstance(x.meta, int) and 0 <= x.meta < 4096}
        return out

    def metas(self, o):
        """Metadata values that are separate things: those with a name of their own."""
        out, seen = [], set()
        self.name(o, 0)
        shown = self.creative(o)
        for meta in sorted(set(range(16)) | shown):
            k, n = self.name(o, meta)
            if meta and n is None and shown and meta not in shown:
                continue
            if meta and (k, n) in seen:
                continue
            if meta and k is None:
                continue
            seen.add((k, n))
            out.append((meta, k, n))
        return out


def reference_option(parser):
    parser.add_argument("--reference", default=DEFAULT_REFERENCE, help="folder with decompiled-named/ and original/")


def reference_missing(reference):
    if os.path.isdir(reference):
        return False
    print(f"no reference at {reference}: nothing read")
    return True


def main(argv):
    parser = argparse.ArgumentParser(description="Catalog of the original sprites of one group of mods.")
    parser.add_argument("group", choices=GROUPS)
    parser.add_argument("--dump", action="store_true", help="print each block and item with its tiles")
    reference_option(parser)
    args = parser.parse_args(argv)
    if reference_missing(args.reference):
        return 0
    t = time.time()
    c = Catalog(args.group, args.reference)
    w = c.w
    print(f"{args.group}: {len(w.classes)} classes, {len(w.created)} created ({c.reached} from the mod's own entry), "
          f"{len(w.others)} others, {w.renamed} obfuscated names translated, {len(w.loc)} names, {len(w.errors)} errors, {time.time() - t:.1f}s")
    for e in w.errors[:12]:
        print("  err", e[0].split("decompiled-named/")[-1], e[1][:160])
    if args.dump:
        for o in c.obj_list():
            kind = c.kind(o)
            if kind == "other":
                continue
            for meta, k, n in c.metas(o):
                if kind == "item":
                    st, m = c.states(o, meta)
                    d = [v for _, v in st][:4]
                else:
                    d = [c.inventory(o, meta, f)[0][0][1] if c.inventory(o, meta, f)[0] else None for f in range(6)]
                print(kind, o.cls["name"], meta, o.vars[:1], k, "|", n, "|", c.sheet(o), d)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
