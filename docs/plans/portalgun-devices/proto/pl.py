"""Shared names of the plan generator (write_plan.py). Regenerating overwrites PLAN.md and the lane files:
a scope granted later is edited in the lane file and the generator is not rerun."""
ROOT = "/home/walter/good-old-times"
IMPL = ROOT + "/.impl/portalgun-devices"
PG = ROOT + "/.reference/ftb-retro/decompiled-named/portalgun/"
M = "src/main/java/com/goodoldtimes/portalgun/"
R = M + "rule/"
C = "src/client/java/com/goodoldtimes/client/portalgun/"
D = "src/client/java/com/goodoldtimes/client/datagen/"
G = "src/gametest/java/com/goodoldtimes/gametest/"
T = "src/test/java/com/goodoldtimes/portalgun/"
TR = T + "rule/"
TC = "src/test/java/com/goodoldtimes/client/portalgun/"
A = "src/main/resources/assets/good-old-times/"
IDS = "docs/modpack/ids.md"
J = "JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew"
TYPECHECK = J + " compileJava compileClientJava -q"
GAMETEST = J + " runGameTest -q"
DATAGEN = J + ' runDatagen -q >/dev/null && test -z "$(git status --porcelain src/main/generated)"'
TEXTURES = "python3 -I tools/gen-textures.py --check"
UNION = ["src/main/resources/assets/*/lang/*.json", "src/main/resources/fabric.mod.json", "src/main/generated/**"]
UNION_IDS = UNION + [IDS]

def unit(path, method, *classes):
    """A JUnit Acceptance: the test file exists, names the method, and the classes pass."""
    tests = " ".join('--tests "%s"' % c for c in classes)
    return "test -f %s && grep -q '%s' %s && %s test %s -q" % (path, method, path, J, tests)

def greps(path, *names):
    return " && ".join("grep -q '%s' %s" % (n, path) for n in names)

def game(path, *names):
    """A gametest Acceptance: the class names the tests, both source sets compile, the gametests pass."""
    return "%s && %s && %s" % (greps(path, *names), TYPECHECK, GAMETEST)

def cls(folder, name):
    return "com.goodoldtimes." + folder + "." + name

RULES = ("Rules of the repo: behaviour is read from the reference (absolute paths below, read-only; nothing of its code, names or texts "
    "is copied: describe it in your own words in the spec doc before the test). The original's names are a third-party game's: never "
    "use them in ids, lang, class names, comments or docs; the vocabulary is the table of `" + IMPL + "/ANALYSIS.md` section 4.1 "
    "(`grep -n '^###' <file>` then `sed -n`). Expected numbers of a ported rule are stepped in `$HOME/.jdks/jdk-25.0.5.1+2/bin/jshell -q "
    "<file.jsh>` from the reference statements, never worked out by head. A pure rule (package `com.goodoldtimes.portalgun.rule`) imports "
    "no Minecraft class. Ids are contract and never renamed. Blocks through `CoreBlocks.register(path, factory, properties, tool, tier)`, "
    "items through `CoreItems.register`, creative tab through `CoreCreativeTab.add`, block and item tags only through `CoreData.blockTag` / "
    "`CoreData.itemTag`, every other datagen provider with its own `getName()` (\"Portal Gun <area> <kind>\"). `PortalNetwork` is the only "
    "code that opens, closes or links a portal. Every Minecraft or Fabric call is checked in `" + IMPL + "/api.md` first, then "
    "`" + ROOT + "/scripts/mc-api.sh show <Class> <regex>`; an API difference not in `docs/fabric-delta/` goes in a QUESTION (that folder "
    "is protected, like `docs/GLOSSARIO.md`). A comment in code never carries an item id of the plan, a decision id or a section sign. "
    "Generated files are committed after `runDatagen`; a registered item or block gets its row in its section of `docs/modpack/ids.md` "
    "(columns Id, Tipo, Pacote `portalgun`, Execução `portalgun-devices`) in the same commit as its generated model, and an entity type, "
    "payload or tag one sentence under that table. A gametest whose waits sum above 20 ticks sets `@GameTest(maxTicks = ...)`; the "
    "gametest world is creative, persists between runs and runs tests side by side: build inside the test's own structure and never "
    "flip a global default. Pack options are named constants with the pack's value; a branch the pack value makes unreachable is not written.")
REF = ("Spec source, read-only, never copied: `" + PG + "` (below `PG/`); pack options `" + ROOT +
    "/.reference/ftb-retro/original/mods/portalgun/mod_PortalGun.properties`. Planner's reading notes with line ranges: `" + IMPL +
    "/proto/notes.md`. API sheet: `" + IMPL + "/api.md` (1 400 lines: `grep -n '^## '` it and read only the sections you need).")
