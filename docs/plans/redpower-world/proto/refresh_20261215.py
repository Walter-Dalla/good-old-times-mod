"""REFRESH of 2026-12-15 (tip cafb5a93): in-place corrections to the plan files. Run once; never rerun."""
import re
import sys
from pathlib import Path

D = Path(__file__).resolve().parent.parent
JH = "JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2"
GT = "src/gametest/java/com/goodoldtimes/gametest/"
GMOD = "`src/gametest/resources/fabric.mod.json`"
AREAS = ["Materials", "Ores", "Stone", "Plants", "Alloy", "Tweaks", "Tools", "Paint", "Lighting"]


def sub(text, old, new, count=1, name=""):
    found = text.count(old)
    if found != count:
        sys.exit(f"{name}: expected {count} of {old[:70]!r}, found {found}")
    return text.replace(old, new)


def edit(name, fn):
    path = D / name
    text = path.read_text(encoding="utf-8")
    new = fn(text, name)
    assert new != text, name
    path.write_text(new, encoding="utf-8")


EN = ["White", "Orange", "Magenta", "Light Blue", "Yellow", "Lime", "Pink", "Gray", "Light Gray", "Cyan", "Purple",
      "Blue", "Brown", "Green", "Red", "Black"]
PT_M = ["Branco", "Laranja", "Magenta", "Azul-Claro", "Amarelo", "Verde-Limão", "Rosa", "Cinza", "Cinza-Claro", "Ciano",
        "Roxo", "Azul", "Marrom", "Verde", "Vermelho", "Preto"]
PT_F = ["Branca", "Laranja", "Magenta", "Azul-Clara", "Amarela", "Verde-Limão", "Rosa", "Cinza", "Cinza-Clara", "Ciano",
        "Roxa", "Azul", "Marrom", "Verde", "Vermelha", "Preta"]
COLOURS = ("colour words in the order of the Run line, en_us " + ", ".join(EN) + "; pt_br masculine " + ", ".join(PT_M)
           + "; pt_br feminine " + ", ".join(PT_F))

NAMES = {
    "materials": "items (`item.good-old-times.<id>`): red_alloy_ingot Red Alloy Ingot / Lingote de Liga Vermelha; blue_alloy_ingot Blue Alloy Ingot / Lingote de Liga Azul; brass_ingot Brass Ingot / Lingote de Latão; silicon_boule Silicon Boule / Tarugo de Silício; silicon_wafer Silicon Wafer / Pastilha de Silício; blue_doped_wafer Blue-Doped Wafer / Pastilha Dopada Azul; red_doped_wafer Red-Doped Wafer / Pastilha Dopada Vermelha; tinplate Tinplate / Folha de Flandres; fine_copper_wire Fine Copper Wire / Fio Fino de Cobre; fine_iron_wire Fine Iron Wire / Fio Fino de Ferro; silver_nugget Silver Nugget / Pepita de Prata; tin_nugget Tin Nugget / Pepita de Estanho; <colour>_lumar <Colour> Lumar / Lumar <cor, masculine> (" + COLOURS + "). Tags (`tag.item.c.<path with dots>`): ingots.red_alloy Red Alloy Ingots / Lingotes de Liga Vermelha; ingots.blue_alloy Blue Alloy Ingots / Lingotes de Liga Azul; ingots.brass Brass Ingots / Lingotes de Latão; nuggets.silver Silver Nuggets / Pepitas de Prata; nuggets.tin Tin Nuggets / Pepitas de Estanho.",
    "ores": "items and blocks (`item.good-old-times.<id>`, `block.good-old-times.<id>`): ruby Ruby / Rubi; sapphire Sapphire / Safira; nikolite Nikolite / Nikolita; ruby_ore Ruby Ore / Minério de Rubi; sapphire_ore Sapphire Ore / Minério de Safira; silver_ore Silver Ore / Minério de Prata; tungsten_ore Tungsten Ore / Minério de Tungstênio; nikolite_ore Nikolite Ore / Minério de Nikolita; ruby_block Ruby Block / Bloco de Rubi; sapphire_block Sapphire Block / Bloco de Safira. Tags, each new tag file of the `c` namespace gets its name in both lang files (`tag.item.c.<path with dots>`, and `tag.block.c.<…>` for the block side): ores.ruby Ruby Ores / Minérios de Rubi; ores.sapphire Sapphire Ores / Minérios de Safira; ores.tungsten Tungsten Ores / Minérios de Tungstênio; ores.nikolite Nikolite Ores / Minérios de Nikolita (the four on both sides); block side ores.silver Silver Ores / Minérios de Prata (the item side already has its name); gems.ruby Ruby Gems / Gemas de Rubi; gems.sapphire Sapphire Gems / Gemas de Safira (item side only); storage_blocks.ruby Ruby Storage Blocks / Blocos de Rubi; storage_blocks.sapphire Sapphire Storage Blocks / Blocos de Safira (both sides). A tag this list lacks and the lane creates in `c`: name it in the same pattern and say so in the report.",
    "stone": "blocks (`block.good-old-times.<id>`): marble Marble / Mármore; basalt Basalt / Basalto; marble_brick Marble Brick / Tijolo de Mármore; basalt_cobblestone Basalt Cobblestone / Pedregulho de Basalto; basalt_brick Basalt Brick / Tijolo de Basalto.",
    "plants": "indigo_flower Indigo Flower / Flor Índigo (block); indigo_dye Indigo Dye / Corante Índigo (item); flax Flax / Linho (block); flax_seeds Flax Seeds / Sementes de Linho (item).",
    "alloy": "alloy_furnace Alloy Furnace / Fornalha de Liga (block; the menu title is the block name). The screen (lane alloydata) draws only that title and the game's own inventory label: no other text key.",
    "tools": "items (`item.good-old-times.<id>`): <gem>_<tool> = <Gem> <Tool> / <Ferramenta> de <Gema>, with Ruby / Rubi, Emerald / Esmeralda, Sapphire / Safira and Pickaxe / Picareta, Shovel / Pá, Axe / Machado, Sword / Espada, Hoe / Enxada (ruby_pickaxe Ruby Pickaxe / Picareta de Rubi); sickles wooden_sickle Wooden Sickle / Foice de Madeira; stone_sickle Stone Sickle / Foice de Pedra; iron_sickle Iron Sickle / Foice de Ferro; golden_sickle Golden Sickle / Foice de Ouro; diamond_sickle Diamond Sickle / Foice de Diamante; ruby_sickle Ruby Sickle / Foice de Rubi; emerald_sickle Emerald Sickle / Foice de Esmeralda; sapphire_sickle Sapphire Sickle / Foice de Safira; athame Athame / Athame. Enchantment (`enchantment.good-old-times.disjunction`): Disjunction / Disjunção.",
    "paint": "items (`item.good-old-times.<id>`): diamond_drawplate Diamond Drawplate / Trefila de Diamante; wool_card Wool Card / Carda de Lã; paint_can Paint Can / Lata de Tinta; <colour>_paint_can <Colour> Paint / Tinta <cor, feminine>; paint_brush Paint Brush / Pincel; <colour>_paint_brush <Colour> Paint Brush / Pincel com Tinta <cor, feminine> (" + COLOURS + ").",
    "lighting": "blocks (`block.good-old-times.<id>`): <colour>_lamp <Colour> Lamp / Lâmpada <cor, feminine> (" + COLOURS + ").",
    "alloydata": "advancements (`advancements.good-old-times.redpower.<name>.title` and `.description`): root RedPower 2 / RedPower 2, Alloys, gems and coloured lamps / Ligas, gemas e lâmpadas coloridas; alloy_furnace Alloy Furnace / Fornalha de Liga, Build an alloy furnace from eight blocks of bricks / Monte uma fornalha de liga com oito blocos de tijolos; red_alloy Red Alloy / Liga Vermelha, Melt redstone with iron or copper into a red alloy ingot / Funda redstone com ferro ou cobre num lingote de liga vermelha; blue_alloy Blue Alloy / Liga Azul, Melt silver and nikolite into a blue alloy ingot / Funda prata e nikolita num lingote de liga azul; brass Brass / Latão, Melt tin and copper into brass ingots / Funda estanho e cobre em lingotes de latão. The screen draws the block's name and the game's inventory label: no new key.",
}


def names_line(lane):
    return ("Names (en_us / pt_br, written for this plan: copy them exactly into both lang files, never the original mod's "
            "lang file): " + NAMES[lane] + "\n")


def with_names(text, lane):
    head, sep, rest = text.partition("\n## ")
    assert sep, lane
    return head + "\n" + names_line(lane) + sep.lstrip("\n") + rest if False else head + "\n" + names_line(lane).rstrip("\n") + sep + rest


def gametest_lane(text, name):
    lane = name[:-3]
    area = {"materials": "Materials", "ores": "Ores", "stone": "Stone", "plants": "Plants", "alloy": "Alloy",
            "tweaks": "Tweaks", "tools": "Tools", "paint": "Paint", "lighting": "Lighting"}[lane]
    cls = f"RedPower{area}GameTests"
    text = sub(text, f"`{GT}{cls}.java` (new)", f"`{GT}{cls}.java` (the empty class lane assets created)", 1, name)
    text = sub(text, " " + GMOD + " `docs/modpack/ids.md`", " `docs/modpack/ids.md`", 1, name)
    pattern = re.compile(r"(New |new )?`" + cls + r"` \(listed in " + re.escape(GMOD) + r"( after `RedPowerGameTests`| after the RedPower entries)?")
    hits = pattern.findall(text)
    if len(hits) != 1:
        sys.exit(f"{name}: gametest phrase found {len(hits)} times")
    text = pattern.sub(f"`{cls}` (the class exists empty and is already listed, both from lane assets: this lane fills it "
                       "and adds no entry to the gametest mod json nor to EntryPointsTest", text)
    return text


def simple_lane(lane):
    def fn(text, name):
        text = gametest_lane(text, name)
        if lane in NAMES:
            text = with_names(text, lane)
        return text
    return fn


for lane in ("materials", "ores", "stone", "plants", "tweaks", "tools", "paint", "lighting"):
    edit(lane + ".md", simple_lane(lane))

MENU_TEST = "grep -q 'menuSyncsTheThreeCounters' " + GT + "RedPowerAlloyGameTests.java && "
COUNTERS = "grep -q 'countersSurviveSaveAndLoad' " + GT + "RedPowerAlloyGameTests.java && "


def alloy(text, name):
    text = gametest_lane(text, name)
    text = with_names(text, "alloy")
    text = sub(text, "`alloy_furnace` block with item: stone, hardness 2, pickaxe tier ANY,",
               "`alloy_furnace` block with item: stone, hardness 2 and resistance 2 (the original sets only the hardness, "
               "which in 1.2.5 leaves the blast resistance equal to it: `strength(2.0F)`), pickaxe tier ANY,", 1, name)
    text = sub(text, "`lavaBucketLeavesABucket`, `breakingDropsTheContents`.",
               "`lavaBucketLeavesABucket`, `breakingDropsTheContents`, `menuSyncsTheThreeCounters` (a menu opened on a "
               "furnace burning a lava bucket: its three accessors return the block entity's total burn 20000, burn time and "
               "cook time; the original saved the three as shorts and the largest furnace fuel is 20000, so one data slot "
               "each, no packing). The 200-tick tests set `@GameTest(maxTicks = …)` with a literal above their waits (the "
               "default window is 20 ticks).", 1, name)
    text = sub(text, COUNTERS, COUNTERS + MENU_TEST, 1, name)
    return text


edit("alloy.md", alloy)

SCREEN_OLD = ("test -f src/client/java/com/goodoldtimes/client/redpower/AlloyFurnaceScreen.java && grep -q 'AlloyFurnaceScreen' "
              "src/client/java/com/goodoldtimes/client/redpower/RedPowerClient.java && " + JH
              + " ./gradlew compileJava compileClientJava -q && ")
SCREEN_NEW = ("test -f src/client/java/com/goodoldtimes/client/redpower/AlloyFurnaceScreen.java && test -f "
              "src/test/java/com/goodoldtimes/client/redpower/AlloyFurnaceGeometryTest.java && grep -q 'AlloyFurnaceScreen' "
              "src/client/java/com/goodoldtimes/client/redpower/RedPowerClient.java && " + JH
              + " ./gradlew compileJava compileClientJava test --tests "
              "\"com.goodoldtimes.client.redpower.AlloyFurnaceGeometryTest\" -q && ")


def alloydata(text, name):
    text = sub(text, "· 3 items · 5 files (~11 lines today)", "· 3 items · 7 files (~11 lines today)", 1, name)
    text = sub(text, " " + GMOD + " `docs/modpack/ids.md`", " `docs/modpack/ids.md`", 1, name)
    text = sub(text, "`src/client/java/com/goodoldtimes/client/redpower/AlloyFurnaceScreen.java` (new)",
               "`src/client/java/com/goodoldtimes/client/redpower/AlloyFurnaceScreen.java` (new) "
               "`src/client/java/com/goodoldtimes/client/redpower/AlloyFurnaceGeometry.java` (new) "
               "`src/test/java/com/goodoldtimes/client/redpower/AlloyFurnaceGeometryTest.java` (new)", 1, name)
    text = sub(text, "Values come from the menu's three synced numbers.",
               "Values come from the menu's three synced numbers. The arithmetic lives in a pure class "
               "`AlloyFurnaceGeometry` beside the screen (no Minecraft import; pattern "
               "`src/client/java/com/goodoldtimes/client/musicbox/MusicBoxScreenGeometry.java` and its test): from l, the "
               "flame rectangle (x 17, y 25 + 12 - l, u 176, v 12 - l, width 14, height l + 2); from the scaled cook value "
               "c, the arrow rectangle (x 107, y 34, u 176, v 14, width c + 1, height 16); no clamp the original does not "
               "have. `AlloyFurnaceGeometryTest` (JUnit, `src/test/java/com/goodoldtimes/client/redpower/`) checks l = 0, 1 "
               "and 12 and c = 0 and 24 against those formulas; the screen only draws what the class returns.", 1, name)
    text = sub(text, SCREEN_OLD, SCREEN_NEW, 1, name)
    return with_names(text, "alloydata")


edit("alloydata.md", alloydata)

ENTRY = ("test \"$(grep -c 'REDPOWER_AREA_GAMETESTS' src/test/java/com/goodoldtimes/EntryPointsTest.java)\" = 2 && grep -q "
         "'com.goodoldtimes.gametest.RedPowerLightingGameTests' src/gametest/resources/fabric.mod.json && test -f " + GT
         + "RedPowerTweaksGameTests.java && " + JH + " ./gradlew test --tests \"com.goodoldtimes.EntryPointsTest\" -q && " + JH
         + " ./gradlew runGameTest -q")
ITEM56_TITLE = "Gametest classes of the nine areas, listed and pinned"
ITEM56 = (
    "\n\n## redpower-world-56 · " + ITEM56_TITLE + " · internal\n"
    "Unrelated to the sprites; it is here because it is mechanical and every later lane needs it. "
    "`src/test/java/com/goodoldtimes/EntryPointsTest.java` (`gametestModListsItsClassesInOrder`) compares the whole "
    "`fabric-gametest` list of `src/gametest/resources/fabric.mod.json` by equality, so the nine classes of the run enter "
    "the list and the test once, here, and no later lane touches either file. (a) Nine classes in `" + GT + "`: "
    + ", ".join(f"`RedPower{a}GameTests`" for a in AREAS)
    + ", each as `RedPowerGameTests.java` is today (package line, a one-line javadoc saying which area it checks, an empty "
    "public class). (b) In `src/gametest/resources/fabric.mod.json`, nine entries `com.goodoldtimes.gametest.<class>` in "
    "that order right after `com.goodoldtimes.gametest.RedPowerGameTests` and before the Wireless Redstone entry. (c) In "
    "`EntryPointsTest`: a constant `REDPOWER_AREA_GAMETESTS` with the nine names in the same order, declared after "
    "`FORESTRY_AREA_GAMETESTS` with a javadoc in the shape of its neighbours, and one line "
    "`expected.addAll(expected.indexOf(\"RedPowerGameTests\") + 1, REDPOWER_AREA_GAMETESTS);` after the Forestry one. "
    "Nothing else in the test changes. Acceptance: `" + ENTRY + "`.\n")


def assets(text, name):
    text = sub(text, "· 4 items · 2 files (~0 lines today)", "· 5 items · 12 files (~604 lines today)", 1, name)
    text = sub(text,
               "DEPENDENCY: `tools/cut-sprites.py` is created by the run `bc-builders-gates`; this lane adds rows to its table (read the file for the exact row shape: destination path -> archive, entry, `whole` or tile index; `--check`; `--reference <dir>`). If the file is missing at the base, the lane is BLOCKED: do not write the tool.",
               "`tools/cut-sprites.py` exists (465 lines, from the run `bc-builders-gates`; at the base its check prints `sprites OK: 234`): this lane only adds rows to its `SPRITES` table and the constants they need, in the shape already there: an archive constant (`BC_CORE = \"<file under original/mods/>\"`), a source pair (`BC_BLOCKS = (BC_CORE, \"<entry>\")`), then `\"block/<name>.png\": _tile(<SOURCE>, <index>)` for a tile and `\"gui/container/<name>.png\": _whole(<ARCHIVE>, \"<entry>\")` for a whole file; the sixteen-colour rows go in a loop after the table like the ender pouch buttons (`ENDER_COLOURS` is the same colour order). Nothing else in the tool changes (decoder, `--check`, `--reference`). One comment line per group naming the original class the indices come from, as the neighbours do.",
               1, name)
    text = sub(text, "`tools/cut-sprites.py` (new) `tools/textures/redpower.py` (new)",
               "`tools/cut-sprites.py` (465) `tools/textures/redpower.py` (new) "
               + " ".join(f"`{GT}RedPower{a}GameTests.java` (new)" for a in AREAS)
               + " `src/test/java/com/goodoldtimes/EntryPointsTest.java` (139)", 1, name)
    text = sub(text, "\nUnion: —\n", "\nUnion: " + GMOD + "\n", 1, name)
    return text.rstrip("\n") + ITEM56


edit("assets.md", assets)


def base(text, name):
    text = sub(text, "12 files (~774 lines today)", "12 files (~929 lines today)", 1, name)
    text = sub(text, "`docs/modpack/ids.md` (659)", "`docs/modpack/ids.md` (814)", 1, name)
    text = sub(text, "Parte 1 rule 8 gets one more paragraph, after the BuildCraft one:",
               "Parte 1 rule 8 gets one more paragraph, after the last one there (Forestry's, which follows BuildCraft's) and before rule 9:", 1, name)
    text = sub(text, "gametests `RedPower<Area>GameTests` plus `RedPowerTweaksGameTests`,",
               "gametests `RedPower<Area>GameTests` plus `RedPowerTweaksGameTests` (nine classes, pinned by `EntryPointsTest.REDPOWER_AREA_GAMETESTS`),", 1, name)
    return text


edit("base.md", base)


def shell(text, name):
    text = sub(text, "11 files (~418 lines today)", "11 files (~419 lines today)", 1, name)
    text = sub(text, "`src/client/java/com/goodoldtimes/client/datagen/CoreData.java` (406)",
               "`src/client/java/com/goodoldtimes/client/datagen/CoreData.java` (407)", 1, name)
    text = sub(text, "(`Ic2ResourcesData.worldgen()`, `BuildCraftData.worldgen()` and whatever other runs added)",
               "(`Ic2ResourcesData.worldgen()`, `BuildCraftData.worldgen()`, `ForestryData.worldgen()` at the base, and whatever other runs added)", 1, name)
    return text


edit("shell.md", shell)


def plan(text, name):
    text = sub(text, "(redpower-world) · 2026-12-13\n", "(redpower-world) · 2026-12-13, refreshed 2026-12-15 at `master` cafb5a93\n", 1, name)
    text = sub(text,
               "DEPENDENCY, read first: this plan assumes the run `bc-builders-gates` is merged into `master` before it starts: that run creates `tools/cut-sprites.py`, to which lane `assets` only adds rows. The four Acceptances of lane `assets` exit 1 with the message \"tools/cut-sprites.py is missing: bc-builders-gates must be merged before this lane\" when the tool is absent.",
               "Dependency met (refresh of 2026-12-15): `bc-builders-gates` is merged and `tools/cut-sprites.py` exists (465 lines, `sprites OK: 234` at the tip); lane `assets` only adds rows. The guard in front of its four sprite Acceptances stays and no longer fires.",
               1, name)
    text = sub(text, "Size: large: 16 lanes in 3 waves, 55 items", "Size: large: 16 lanes in 3 waves, 56 items", 1, name)
    text = sub(text, "Lane `assets` owns texture folders by glob (about 190 images): its limit is read on its 2 source files.",
               "Lane `assets` owns texture folders by glob (about 190 images): its limit is read on its 12 source files (the sprite tool, the drawn module, and the ten files of item 56).", 1, name)
    text = sub(text,
               "`src/gametest/resources/fabric.mod.json` and `docs/modpack/ids.md` are treated as union files in this plan (each lane only appends: one entry after the RedPower ones; rows inside its own `### RedPower 2: <área>` section, created empty by lane `base`): they are on the `Union:` line of the lanes; the owner may add both to profile § Union files.",
               "`docs/modpack/ids.md` is treated as a union file in this plan (each lane only appends rows inside its own `### RedPower 2: <área>` section, created empty by lane `base`): it is on the `Union:` line of the lanes; the owner may add it to profile § Union files. `src/gametest/resources/fabric.mod.json` is NOT appended lane by lane: `EntryPointsTest.gametestModListsItsClassesInOrder` pins its whole list, so item 56 (lane `assets`, wave 1) creates the nine empty gametest classes, lists them and adds `REDPOWER_AREA_GAMETESTS` to the test; the later lanes only fill their class.",
               1, name)
    text = sub(text, "the RedPower row of `docs/OBJETIVO.md` to \"parte 1 de 7 feita\" and the line \"O minério de prata vem com o RedPower 2\" updated; `.claude/profile/_common.md` § Limits still forbids copying textures (the owner's file).",
               "the RedPower row of `docs/OBJETIVO.md` to \"parte 1 de 7 feita\" and the line \"O minério de prata vem com o RedPower 2\" updated; the closing-docs commit deletes `docs/plans/redpower-world/` (profile § Enricher reading, Prebuilt plan).",
               1, name)
    text = sub(text, COUNTERS, COUNTERS + MENU_TEST, 1, name)
    text = sub(text, SCREEN_OLD, SCREEN_NEW, 1, name)
    text = sub(text, "| redpower-world-53 | Screen of the alloy furnace (alloydata) | AlloyFurnaceScreen, RedPowerClient.register |",
               "| redpower-world-53 | Screen of the alloy furnace (alloydata) | AlloyFurnaceScreen, AlloyFurnaceGeometry, RedPowerClient.register |", 1, name)
    row56 = ("| redpower-world-56 | " + ITEM56_TITLE + " (assets) | RedPower<Area>GameTests x9, gametest fabric.mod.json, "
             "EntryPointsTest.REDPOWER_AREA_GAMETESTS | internal | `" + ENTRY + "` |\n")
    text = sub(text, "\n\n| Wave | Lane | Items | Port | Files (lines) |", "\n" + row56 + "\n| Wave | Lane | Items | Port | Files (lines) |", 1, name)
    text = sub(text, "| W1 | base (mechanical) | 1–3 (3) | — | 12 (774) |", "| W1 | base (mechanical) | 1–3 (3) | — | 12 (929) |", 1, name)
    text = sub(text, "| W1 | shell (structural) | 4–6 (3) | — | 11 (418) |", "| W1 | shell (structural) | 4–6 (3) | — | 11 (419) |", 1, name)
    text = sub(text, "| W1 | assets (mechanical) | 7–10 (4) | — | 2 (0) |", "| W1 | assets (mechanical) | 7–10, 56 (5) | — | 12 (604) |", 1, name)
    text = sub(text, "| W3 | alloydata (structural) | 53–55 (3) | — | 5 (11) |", "| W3 | alloydata (structural) | 53–55 (3) | — | 7 (11) |", 1, name)
    names = ("\n## Names\nen_us / pt_br, written for this plan (never taken from the original mod's lang file); each data lane "
             "carries its own rows on its `Names` line. Keys: `item.good-old-times.<id>`, `block.good-old-times.<id>`, "
             "`tag.item.c.<path with dots>` / `tag.block.c.<…>`, `enchantment.good-old-times.disjunction`, "
             "`advancements.good-old-times.redpower.<name>.title|description`.\n"
             + "".join(f"- {lane}: {NAMES[lane]}\n" for lane in
                       ("materials", "ores", "stone", "plants", "alloy", "tools", "paint", "lighting", "alloydata")))
    return text.rstrip("\n") + "\n" + names


edit("PLAN.md", plan)


def analysis(text, name):
    text = sub(text, "- Sprites: `tools/cut-sprites.py` does NOT exist at f6c9341 [code `git ls-files tools`]; the running `bc-builders-gates` creates it (one table: destination → archive, entry, `whole` or tile index; `--check`, `--reference <dir>`) [doc .impl/bc-builders-gates/assets.md, read-only].",
               "- Sprites: `tools/cut-sprites.py` exists since `bc-builders-gates` merged (465 lines; table `SPRITES`: destination → `_tile(<source pair>, <index>)` or `_whole(<archive>, <entry>)`; `--check`, `--reference <dir>`) [code tools/cut-sprites.py:63-73,291-293 at cafb5a93; § 7].", 1, name)
    text = sub(text, "- `tools/cut-sprites.py` comes from another run in progress: if this run starts before it lands, the sprite lane creates the tool by the same interface and the later merge conflicts on one file.",
               "- `tools/cut-sprites.py`: the run it came from is merged (§ 7); no risk left.", 1, name)
    text = sub(text, "- `.claude/profile/_common.md` § Limits still forbids copying textures; `docs/modpack/README.md` allows it since 2026-12-13: the owner's file to update.",
               "- `.claude/profile/_common.md` § Limits now allows reusing original sprites and sounds (owner, 2026-12-13) [doc .claude/profile/_common.md § Limits]: no conflict left.", 1, name)
    text = sub(text, "Coordinator: the plan assumes `bc-builders-gates` merges first (`tools/cut-sprites.py` is its file); the Acceptances of lane `assets` exit 1 naming the missing tool.",
               "Coordinator: the plan assumed `bc-builders-gates` merges first (`tools/cut-sprites.py` is its file); it did (§ 7).", 1, name)
    text = sub(text, "- `src/gametest/resources/fabric.mod.json` and `docs/modpack/ids.md` are append-only for every lane (one entry; rows in the lane's own section): declared on the lanes' `Union:` line.",
               "- `docs/modpack/ids.md` is append-only for every lane (rows in the lane's own section): declared on the lanes' `Union:` line. `src/gametest/resources/fabric.mod.json` is not (§ 7: one item lists the nine classes).", 1, name)
    refresh = """
## 7. Refresh (2026-12-15, tip `master` cafb5a93; replaces the sections above where they differ)
What `master` moved since f6c9341 and what it changed here:
- `tools/cut-sprites.py` exists (465 lines) and `python3 -I tools/cut-sprites.py --reference /home/walter/good-old-times/.reference/ftb-retro --check` prints `sprites OK: 234` at the tip; `python3 -I tools/gen-textures.py --check` prints `textures OK: 778` (was 758) [measured]. Lane `assets` only adds rows; texture modules are found by `pkgutil`, so the new `tools/textures/redpower.py` needs no list edit [code tools/gen-textures.py:46].
- `EntryPointsTest.gametestModListsItsClassesInOrder` compares the whole gametest list by equality, with one constant per mod split by area [code src/test/java/com/goodoldtimes/EntryPointsTest.java:89-123]. The test already did so at f6c9341 (the plan missed it); profile § Tests now states the rule. Nine lanes appending one entry each would have turned it red at every merge and met on one file. Correction: new item redpower-world-56 in lane `assets` (wave 1, mechanical, the only lane of that wave with room: 5 items, 12 files) creates the nine empty classes, the nine entries and `REDPOWER_AREA_GAMETESTS`; the lanes of waves 2 and 3 own their class as an existing file and no longer have the gametest mod json on `Union:`. Discarded: a lane of its own (one item, under the floor of three); lane `base` or `shell` (22 and 21 files, above the profile's 12).
- `CoreData.java` gained `ForestryData.worldgen();` (407 lines) [code src/client/java/com/goodoldtimes/client/datagen/CoreData.java:104]; item 5 already said "whatever other runs added". `docs/modpack/ids.md` has 814 lines; rule 8 now ends with a Forestry paragraph (base item 2 corrected); the `Tipo` sentence still lacks `encantamento` [doc docs/modpack/ids.md line 31]. None of the 132 ids of § 4.1 (each colour and gem expanded) is in the table, and no texture name of lane `assets` exists under `textures/` [measured: grep of each id, ls of each glob].
- `src/main/resources/fabric.mod.json` gained a client mixin config; lane `tweaks` edits only `good-old-times.mixins.json`, unchanged. `BuildCraft.java`, `BuildCraftData.java`: more calls, the cited patterns hold.
- Profile § Limits (`_common.md`) allows original sprites and sounds. Profile § Enricher reading, new rules applied: names in both languages written in the plan (PLAN § Names and a `Names` line in each data lane, the `tag.<kind>.c.<path>` names of every new `c` tag included); the screen's arithmetic in a pure `AlloyFurnaceGeometry` with a JUnit test (item 53); a gametest reading the menu's three counters back (item 39; no packing: the original saved them as shorts [code C/eloraam/base/TileAlloyFurnace.java:259-261] and the largest furnace fuel is 20000); the alloy furnace's resistance stated (2: `BlockAppliance` sets only the hardness [code C/eloraam/base/BlockAppliance.java:9-12]).
- `docs/PLANO-MESTRE.md` row 21 is `planejada` with the copy in `docs/plans/redpower-world/`: that copy is NOT updated by this refresh (the enricher writes only under `.impl/`); the closing-docs commit deletes it.
- Not re-derived: the behaviour sections 4.2 to 4.4 and the five owner decisions; nothing that moved touches them.
"""
    return text.rstrip("\n") + "\n" + refresh


edit("ANALYSIS.md", analysis)
print("refresh applied")
