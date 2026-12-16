#!/usr/bin/env python3
"""Self-test of tools/gen-simple.py.

Usage (from any folder):
    python3 -I tools/tests/test_gen_simple.py [case...]      (no argument: every case)

Each case runs the generator on a throwaway tree in a temporary folder (two lang files with one key,
an ids.md with one section, a copy of CoreCreativeTab.java) and compares what it wrote, by equality,
with the text held here: whole files, or whole methods. Exit 0 = every case passed, 1 = a case failed
(the first differing line is printed), 2 = unknown case name.
"""

import json
import subprocess
import sys
import tempfile
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent.parent
GENERATOR = REPO / "tools/gen-simple.py"
EXAMPLE = REPO / "tools/gen-simple.example.json"
JAVA = "src/main/java/com/goodoldtimes"
DATAGEN = "src/client/java/com/goodoldtimes/client/datagen"
TEST = "src/test/java/com/goodoldtimes"
TABS = JAVA + "/core/CoreCreativeTab.java"
EN = "src/main/resources/assets/good-old-times/lang/en_us.json"
PT = "src/main/resources/assets/good-old-times/lang/pt_br.json"
IDS = "docs/modpack/ids.md"

START_EN = '{\n\t"item.good-old-times.start": "Start"\n}\n'
START_PT = '{\n\t"item.good-old-times.start": "Início"\n}\n'
START_IDS = """\
# Ids

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:start` | item | `core` | start |

### Teste

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:other` | item | `core` | start |
"""


class Failure(Exception):
    pass


class Tree:
    """A throwaway root; the tables handed to the generator stay outside it."""

    def __init__(self, folder):
        self.root = folder / "root"
        self.table = folder / "table.json"
        for path, text in ((EN, START_EN), (PT, START_PT), (IDS, START_IDS), (TABS, (REPO / TABS).read_text(encoding="utf-8"))):
            self.write(path, text)

    def write(self, path, text):
        (self.root / path).parent.mkdir(parents=True, exist_ok=True)
        (self.root / path).write_bytes(text.encode("utf-8"))

    def read(self, path):
        if not (self.root / path).is_file():
            raise Failure("%s was not written" % path)
        return (self.root / path).read_bytes().decode("utf-8")

    def files(self):
        return {str(path.relative_to(self.root)): path.read_bytes() for path in self.root.rglob("*") if path.is_file()}

    def generate(self, table, *options):
        """The finished run on `table`, a dictionary or the path of a table file."""
        if isinstance(table, dict):
            self.table.write_text(json.dumps(table, ensure_ascii=False), encoding="utf-8")
            table = self.table
        return subprocess.run([sys.executable, "-I", str(GENERATOR), "--root", str(self.root), *options, str(table)],
                              capture_output=True, text=True, encoding="utf-8")

    def run(self, table, *options):
        """A run that must pass; gives the paths it changed."""
        before = self.files()
        done = self.generate(table, *options)
        if done.returncode != 0:
            raise Failure("the generator failed: %s" % done.stderr.strip())
        after = self.files()
        return sorted(path for path in before.keys() | after.keys() if before.get(path) != after.get(path))

    def refuses(self, table, message, *options):
        """A run that must fail with `message` in its error and write nothing."""
        before = self.files()
        done = self.generate(table, *options)
        if done.returncode != 1 or message not in done.stderr:
            raise Failure("expected exit 1 and %r, got exit %d and %r" % (message, done.returncode, done.stderr.strip()))
        if self.files() != before:
            raise Failure("files were written although the table was refused (%s)" % message)


def same(what, expected, got):
    if expected == got:
        return
    if not isinstance(expected, str):
        raise Failure("%s: expected %r, got %r" % (what, expected, got))
    left, right = expected.split("\n"), got.split("\n")
    at = next((index for index, pair in enumerate(zip(left, right)) if pair[0] != pair[1]), min(len(left), len(right)))
    line = [repr(lines[at]) if at < len(lines) else "the end" for lines in (left, right)]
    raise Failure("%s, line %d: expected %s, got %s" % (what, at + 1, line[0], line[1]))


def table_of(*rows, **fields):
    return {"class": "ZzCase", "package": "core", "label": "Case", "section": "### Teste", "run": "test", "rows": list(rows), **fields}


def item(name, **fields):
    return {"id": name, "kind": "item", "en": "Name " + name, "pt": "Nome " + name, **fields}


def block(name, **fields):
    return {"id": name, "kind": "block", "en": "Name " + name, "pt": "Nome " + name, "hardness": 3, "resistance": 3, "color": "STONE",
            "tool": "PICKAXE", "tier": "IRON", "requires_tool": True, "drop": "self", **fields}


def part(text, first, last):
    """The lines of `text` from the one that is `first` to the next one that is `last`."""
    lines = text.split("\n")
    if first not in lines or last not in lines[lines.index(first):]:
        raise Failure("no lines from %r to %r" % (first, last))
    start = lines.index(first)
    return "\n".join(lines[start:lines.index(last, start) + 1]) + "\n"


# --- Cases ----------------------------------------------------------------------------------------

def example(tree):
    """The example table writes the five outputs of the header; a second run changes nothing."""
    expected = {
        JAVA + "/core/ZzExample.java": EXAMPLE_REGISTRATION,
        DATAGEN + "/ZzExampleData.java": EXAMPLE_DATA,
        TEST + "/core/ZzExampleDataTest.java": EXAMPLE_TEST,
        EN: EXAMPLE_EN,
        PT: EXAMPLE_PT,
        IDS: EXAMPLE_IDS,
    }
    same("files changed", sorted(expected), tree.run(EXAMPLE))
    for path, text in expected.items():
        same(path, text, tree.read(path))
    same("files changed by a second run", [], tree.run(EXAMPLE))


def refused_tab(tree):
    """A tab that is not the name of a constant is refused, and the error lists the names."""
    for tab in (True, False, None, ["IC2"], "ZZ_NO_TAB"):
        tree.refuses(table_of(item("zz_item", tab=tab)), "tab is %s: it must be the name of a CoreCreativeTab.Tab constant,"
                     " as \"tab\": \"IC2\" (one of IRON_CHESTS, IC2, " % json.dumps(tab))


def block_fields(tree):
    """sound and instrument in the registration; block_tags on the block only, in the data class, its test and the names."""
    row = block("zz_ore", tags=["c:ores/zz"], sound="METAL", instrument="BASEDRUM", block_tags=["c:zz_only_block"])
    tree.run(table_of(row, tag_names={"c:zz_only_block": {"en": "Tag", "pt": "Etiqueta"}}))
    java = tree.read(JAVA + "/core/ZzCase.java")
    same("registration", BLOCK_FIELDS_REGISTRATION, java[:java.index("\tpublic static final BlockItem")])
    data, test = tree.read(DATAGEN + "/ZzCaseData.java"), tree.read(TEST + "/core/ZzCaseDataTest.java")
    same("addProviders", BLOCK_FIELDS_TAGS, part(data, "\tstatic void addProviders(FabricDataGenerator.Pack pack) {", "\t}"))
    same("tags of the test", BLOCK_FIELDS_TEST, part(test, "\tstatic Stream<Arguments> tags() {", "\t}"))
    same("en_us.json", BLOCK_FIELDS_EN, tree.read(EN))
    only_block = {**table_of(block("zz_plain", block_tags=["c:zz"])), "class": "ZzOther"}
    tree.run(only_block)
    same("imports for a block tag alone", BLOCK_FIELDS_IMPORTS, part(tree.read(DATAGEN + "/ZzOtherData.java"),
         "import net.minecraft.client.data.models.BlockModelGenerators;", "import net.minecraft.world.level.block.Block;"))
    for fields, message in (({"sound": "metal"}, 'bad sound "metal"'), ({"instrument": 1}, "bad instrument 1"),
                            ({"block_tags": "c:zz"}, "block_tags must be a list"), ({"block_tags": ["zz"]}, 'bad tag "zz"'),
                            ({"tags": ["c:zz"], "block_tags": ["c:zz"]}, "the block already gets c:zz from tags")):
        tree.refuses(table_of(block("zz_bad", **fields)), message)
    tree.refuses(table_of(item("zz_bad", sound="METAL")), "unknown field 'sound'")


CASES = {case.__name__: case for case in (example, refused_tab, block_fields)}


# --- Expected text --------------------------------------------------------------------------------

EXAMPLE_REGISTRATION = r'''package com.goodoldtimes.core;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registration of the plain blocks and items of Example; each creative tab lists its items in this order. */
public final class ZzExample {
	public static final Block ZZ_EXAMPLE_BLOCK = CoreBlocks.register("zz_example_block", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.strength(1.5F, 6.0F), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.STONE);

	public static final BlockItem ZZ_EXAMPLE_BLOCK_ITEM = CoreItems.register("zz_example_block", properties -> new BlockItem(ZZ_EXAMPLE_BLOCK, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final Item ZZ_EXAMPLE_ITEM = CoreItems.register("zz_example_item", Item::new, new Item.Properties());
	public static final Item ZZ_EXAMPLE_DUST = CoreItems.register("zz_example_dust", Item::new, new Item.Properties());

	private ZzExample() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, ZZ_EXAMPLE_BLOCK_ITEM, ZZ_EXAMPLE_ITEM, ZZ_EXAMPLE_DUST);
	}
}
'''

EXAMPLE_DATA = r'''package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.ZzExample;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of Example: tags, recipes, loot and models of the plain blocks and items of {@link ZzExample}. */
final class ZzExampleData {
	private ZzExampleData() {
	}

	private static TagKey<Item> itemTag(String id) {
		return TagKey.create(Registries.ITEM, Identifier.parse(id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(itemTag("c:gems/zz_example"), ZzExample.ZZ_EXAMPLE_ITEM);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	static final class Recipes extends FabricRecipeProvider {
		Recipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					shaped(RecipeCategory.MISC, ZzExample.ZZ_EXAMPLE_BLOCK_ITEM, 1).pattern("EE").pattern("EE")
							.define('E', ZzExample.ZZ_EXAMPLE_ITEM)
							.unlockedBy("has_zz_example_item", has(ZzExample.ZZ_EXAMPLE_ITEM))
							.save(output, key("zz_example_block"));
					SimpleCookingRecipeBuilder.smelting(Ingredient.of(Items.STONE), RecipeCategory.MISC, CookingBookCategory.MISC,
									ZzExample.ZZ_EXAMPLE_ITEM, 0.1F, 200)
							.unlockedBy("has_stone", has(Items.STONE))
							.save(output, key("zz_example_item_from_smelting_stone"));
					shapeless(RecipeCategory.MISC, ZzExample.ZZ_EXAMPLE_DUST, 2)
							.requires(itemTag("c:gems/zz_example"))
							.requires(Items.REDSTONE)
							.unlockedBy("has_gems_zz_example", has(itemTag("c:gems/zz_example")))
							.save(output, key("zz_example_dust"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Example recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(ZzExample.ZZ_EXAMPLE_BLOCK, createSingleItemTableWithSilkTouch(ZzExample.ZZ_EXAMPLE_BLOCK, ZzExample.ZZ_EXAMPLE_ITEM));
		}

		@Override
		public String getName() {
			return "Example loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(ZzExample.ZZ_EXAMPLE_BLOCK);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(ZzExample.ZZ_EXAMPLE_ITEM, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ZzExample.ZZ_EXAMPLE_DUST, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Example models";
		}
	}
}
'''

EXAMPLE_TEST = r'''package com.goodoldtimes.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

/**
 * Reads the data of Example written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class ZzExampleDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("block.good-old-times.zz_example_block", "Example Block", "Bloco de Exemplo"),
				Arguments.of("item.good-old-times.zz_example_item", "Example Item", "Item de Exemplo"),
				Arguments.of("item.good-old-times.zz_example_dust", "Example Dust", "Pó de Exemplo"),
				Arguments.of("tag.item.c.gems.zz_example", "Example Gems", "Gemas de Exemplo"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Id, folder of its model, texture slot, parent. */
	static Stream<Arguments> models() {
		return Stream.of(
				Arguments.of("zz_example_block", "block", "all", "minecraft:block/cube_all"),
				Arguments.of("zz_example_item", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("zz_example_dust", "item", "layer0", "minecraft:item/generated"));
	}

	@ParameterizedTest
	@MethodSource("models")
	void modelShowsItsOwnTexture(String id, String folder, String slot, String parent) throws IOException {
		String path = NS + folder + "/" + id;
		JsonObject model = read(ASSETS.resolve("models/" + folder + "/" + id + ".json"));
		assertEquals(parent, model.get("parent").getAsString(), id);
		assertEquals(path, model.getAsJsonObject("textures").get(slot).getAsString(), id);
		assertEquals(path, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString(), id);
	}

	/** Id, items its loot table names (the block first when Silk Touch matters), mining tool, lowest tier. */
	static Stream<Arguments> blocks() {
		return Stream.of(
				Arguments.of("zz_example_block", List.of(NS + "zz_example_block", NS + "zz_example_item"), "pickaxe", "stone"));
	}

	@ParameterizedTest
	@MethodSource("blocks")
	void blockDropsAndIsMinedAsTheTableSays(String id, List<String> drops, String tool, String tier) throws IOException {
		List<String> named = new ArrayList<>();
		itemNames(read(DATA.resolve("good-old-times/loot_table/blocks/" + id + ".json")), named);
		assertEquals(drops, named, id + " loot");
		for (String one : List.of("pickaxe", "axe", "shovel", "hoe")) {
			assertEquals(one.equals(tool), tagged("minecraft/tags/block/mineable/" + one, id), id + " mineable/" + one);
		}
		for (String one : List.of("stone", "iron", "diamond")) {
			assertEquals(one.equals(tier), tagged("minecraft/tags/block/needs_" + one + "_tool", id), id + " needs_" + one);
		}
	}

	/** Tag file, id it holds. */
	static Stream<Arguments> tags() {
		return Stream.of(
				Arguments.of("c/tags/item/gems/zz_example", "zz_example_item"));
	}

	@ParameterizedTest
	@MethodSource("tags")
	void tagHoldsTheId(String tag, String id) throws IOException {
		assertTrue(tagged(tag, id), tag + " without " + id);
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("zz_example_block", "{\"result\": {\"id\": \"good-old-times:zz_example_block\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"EE\", \"EE\"], \"key\": {\"E\": \"good-old-times:zz_example_item\"}}"),
				Arguments.of("zz_example_item_from_smelting_stone", "{\"result\": {\"id\": \"good-old-times:zz_example_item\"}, \"type\": \"minecraft:smelting\", \"cookingtime\": 200, \"ingredient\": \"minecraft:stone\", \"experience\": 0.1}"),
				Arguments.of("zz_example_dust", "{\"result\": {\"id\": \"good-old-times:zz_example_dust\", \"count\": 2}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"#c:gems/zz_example\", \"minecraft:redstone\"]}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}

	/** Whether the generated tag holds the id; a tag with no file holds nothing. */
	private static boolean tagged(String tag, String id) throws IOException {
		Path file = DATA.resolve(tag + ".json");
		return Files.isRegularFile(file) && read(file).getAsJsonArray("values").contains(new JsonPrimitive(NS + id));
	}

	/** Every {@code name} under {@code json}, in file order. */
	private static void itemNames(JsonElement json, List<String> into) {
		if (json.isJsonArray()) {
			json.getAsJsonArray().forEach(one -> itemNames(one, into));
		} else if (json.isJsonObject()) {
			json.getAsJsonObject().entrySet().forEach(entry -> {
				if (entry.getKey().equals("name")) {
					into.add(entry.getValue().getAsString());
				} else {
					itemNames(entry.getValue(), into);
				}
			});
		}
	}
}
'''

EXAMPLE_EN = r'''{
	"item.good-old-times.start": "Start",
	"block.good-old-times.zz_example_block": "Example Block",
	"item.good-old-times.zz_example_item": "Example Item",
	"item.good-old-times.zz_example_dust": "Example Dust",
	"tag.item.c.gems.zz_example": "Example Gems"
}
'''

EXAMPLE_PT = r'''{
	"item.good-old-times.start": "Início",
	"block.good-old-times.zz_example_block": "Bloco de Exemplo",
	"item.good-old-times.zz_example_item": "Item de Exemplo",
	"item.good-old-times.zz_example_dust": "Pó de Exemplo",
	"tag.item.c.gems.zz_example": "Gemas de Exemplo"
}
'''

EXAMPLE_IDS = r'''# Ids

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:start` | item | `core` | start |

### Teste

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:other` | item | `core` | start |

### Exemplo

| Id | Tipo | Pacote | Execução |
|---|---|---|---|
| `good-old-times:zz_example_block` | bloco | `core` | example |
| `good-old-times:zz_example_block` | item | `core` | example |
| `good-old-times:zz_example_item` | item | `core` | example |
| `good-old-times:zz_example_dust` | item | `core` | example |
'''

BLOCK_FIELDS_REGISTRATION = r'''package com.goodoldtimes.core;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/** Registration of the plain blocks and items of Case; each creative tab lists its items in this order. */
public final class ZzCase {
	public static final Block ZZ_ORE = CoreBlocks.register("zz_ore", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(3.0F, 3.0F)
			.sound(BlockSoundSets.METAL), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.IRON);

'''

BLOCK_FIELDS_TAGS = r'''	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(itemTag("c:ores/zz"), ZzCase.ZZ_ORE_ITEM);
		CoreData.blockTag(blockTag("c:ores/zz"), ZzCase.ZZ_ORE);
		CoreData.blockTag(blockTag("c:zz_only_block"), ZzCase.ZZ_ORE);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}
'''

BLOCK_FIELDS_TEST = r'''	static Stream<Arguments> tags() {
		return Stream.of(
				Arguments.of("c/tags/item/ores/zz", "zz_ore"),
				Arguments.of("c/tags/block/ores/zz", "zz_ore"),
				Arguments.of("c/tags/block/zz_only_block", "zz_ore"));
	}
'''

BLOCK_FIELDS_EN = r'''{
	"item.good-old-times.start": "Start",
	"block.good-old-times.zz_ore": "Name zz_ore",
	"tag.block.c.zz_only_block": "Tag"
}
'''

BLOCK_FIELDS_IMPORTS = r'''import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
'''


# --- Main -----------------------------------------------------------------------------------------

def main(names):
    unknown = [name for name in names if name not in CASES]
    if unknown:
        print("unknown case %s; the cases are %s" % (", ".join(unknown), ", ".join(CASES)), file=sys.stderr)
        return 2
    failed = 0
    for name in names or CASES:
        with tempfile.TemporaryDirectory() as folder:
            try:
                CASES[name](Tree(Path(folder)))
                print("ok   %s" % name)
            except Failure as failure:
                failed += 1
                print("FAIL %s: %s" % (name, failure))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
