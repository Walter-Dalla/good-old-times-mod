"""Shared text and helpers of the logistics plan generator (write_plan.py)."""
ROOT = "/home/walter/good-old-times"
IMPL = ROOT + "/.impl/logistics"
REF = ROOT + "/.reference/ftb-retro/decompiled-named/LogisticsPipes-BC3-0.2.5B/net/minecraft/src/"
M = "src/main/java/com/goodoldtimes/logisticspipes/"
C = "src/client/java/com/goodoldtimes/client/logisticspipes/"
D = "src/client/java/com/goodoldtimes/client/datagen/"
G = "src/gametest/java/com/goodoldtimes/gametest/"
T = "src/test/java/com/goodoldtimes/logisticspipes/"
TC = "src/test/java/com/goodoldtimes/client/logisticspipes/"
BC = "src/main/java/com/goodoldtimes/buildcraft/"
BT = "src/test/java/com/goodoldtimes/buildcraft/"
BCC = "src/client/java/com/goodoldtimes/client/buildcraft/"
TEX = "src/main/resources/assets/good-old-times/textures/"
GEN = "src/main/generated/"
DOC = "docs/modpack/"
J = "JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew"
COMPILE = J + " compileJava compileClientJava -q"
DATAGEN = J + ' runDatagen -q >/dev/null && test -z "$(git status --porcelain src/main/generated)"'
GAMETEST = J + " runGameTest -q"
SPRITES = "python3 -I tools/cut-sprites.py --reference " + ROOT + "/.reference/ftb-retro --check"
UNION = ["src/main/resources/assets/good-old-times/lang/*.json", "src/main/resources/fabric.mod.json",
         "src/main/generated/**", "src/gametest/resources/fabric.mod.json", "docs/modpack/ids.md"]


def junit(*classes):
    return J + " compileJava compileClientJava test " + " ".join('--tests "%s"' % c for c in classes) + " -q"


def has(path):
    return "test -f " + path


def grep(text, path):
    return "grep -q '%s' %s" % (text, path)


def acc(*parts):
    return " && ".join(parts)


RUN = ("Run: Logistics Pipes 0.2.5B whole (execution 14+15 of `docs/PLANO-MESTRE.md`): 13 pipes on top of BuildCraft's item pipes, "
       "2 tools, 9 module items, 1 gate trigger, 1 gate action, 38 recipes. Owner decisions (2026-12-14): (Q1) the destination of an "
       "item in flight IS saved, as an optional sub-tag `routing` of each saved pipe item, plain BuildCraft pipes included; (Q2) two "
       "stacks are the same item when the item and all components are equal, ignoring only wear (the damage component); (Q3) ids: "
       "`basic_logistics_pipe`, `request_logistics_pipe`, `provider_logistics_pipe`, `crafting_logistics_pipe`, "
       "`satellite_logistics_pipe`, `supplier_logistics_pipe`, `builder_supplier_logistics_pipe`, `liquid_supplier_logistics_pipe`, "
       "`logistics_chassis_mk1` to `logistics_chassis_mk5`, `logistics_network_monitor`, `logistics_remote_orderer`, "
       "`logistics_module_blank`, `logistics_module_item_sink`, `logistics_module_passive_supplier`, `logistics_module_extractor`, "
       "`logistics_module_extractor_mk2`, `logistics_module_polymorphic_item_sink`, `logistics_module_quick_sort`, "
       "`logistics_module_terminus`, `logistics_module_provider`; gate statements `logistics_supplier_failed` (trigger) and "
       "`logistics_disable_pipe` (action); block entity `logistics_pipe`. Enricher decisions: network state per dimension, server "
       "side only (the original's world-wide statics are not ported); ties between routers of equal cost break by the order they "
       "joined the network; inventories and tanks are reached through Fabric's `ItemStorage.SIDED` / `FluidStorage.SIDED` on the "
       "touching face, slot order = order of the storage's slots; not recreated: the liquid-supplier module (no item in the "
       "original), the debug recipes, the dead classes `LogicBasic`, `GuiFilter`, `GuiLogisticsPipe`, teleport pipes, the remote "
       "orderer's hidden tooltip. Constants of the pack: detection count 100, frequency 20 ticks, length 50.")

RULES = ("Rules of the repo: behaviour is read from the reference (absolute paths below, read-only; `net/minecraft/src/` is the "
         "real source tree, the root tree is its decompiled mirror; nothing of its code or texts is copied: describe it in your own "
         "words in the spec doc before the test); expected numbers of a ported rule are stepped in "
         "`$HOME/.jdks/jdk-25.0.5.1+2/bin/jshell -q <file.jsh>` from the reference statements, never worked out by head; a pure rule "
         "(packages `logisticspipes.routing`, `.request`, `.logic`) imports no Minecraft class (`com.goodoldtimes.buildcraft.energy.MjSide` "
         "is the pure face enum); ids are contract and never renamed; blocks through `CoreBlocks.register(path, factory, properties, "
         "tool, tier)`, items through `CoreItems.register`, creative tab through `CoreCreativeTab.add`, tags only through `CoreData`, "
         "every datagen provider with its own `getName()` (\"Logistics Pipes <kind>\"); every Minecraft or Fabric call is checked in `"
         + IMPL + "/api.md` first, then `" + ROOT + "/scripts/mc-api.sh show <Class> <regex>`; read `docs/fabric-delta/README.md` and "
         "`docs/fabric-delta/26.4.md` before API code; an API difference found goes in a QUESTION (the folder `docs/fabric-delta/` is "
         "protected). Texts shown to the player already have their lang keys (lane base, table in `" + IMPL + "/base.md`): use the "
         "keys, never a literal; a value that depends on server state reaches a screen through the menu's synced data, the update tag "
         "or a payload, never computed on the client; every payload from the client is validated on the server (pipe loaded, player "
         "within `isWithinBlockInteractionRange`, counts clamped). A comment in code never carries an item id of the plan, a decision "
         "id or a section sign. Generated files are committed after `runDatagen`; a registered id gets its row in `### Logistics "
         "Pipes` of `docs/modpack/ids.md` (columns Id, Tipo, Pacote `logisticspipes`, Execução `logistics`). A gametest whose waits "
         "sum above 20 ticks sets `@GameTest(maxTicks = …)`. Commit each item with `" + ROOT + "/scripts/commit-item.sh`.")

POINTERS = ("Analysis (only the sections named by an item): `" + IMPL + "/ANALYSIS.md` (`grep -n '^- \\*\\*LS-' <file>` then `sed -n`). "
            "API sheet: `" + IMPL + "/api.md`.")
