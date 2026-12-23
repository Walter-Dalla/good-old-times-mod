package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the crafting recipes of the IndustrialCraft 2 materials written by {@code runDatagen} as
 * plain JSON (ic2-machines-36): every row of the table, which {@code industrialcraft-2-materiais.md}
 * mirrors, is there with its pattern or ingredients, key and result, and no other crafting recipe
 * makes one of the table's results. No game class is loaded. The table form and the readers are
 * shared with the other crafting tests of the run.
 */
class Ic2MaterialCraftingDataTest {
	static final Path GENERATED = Path.of("src/main/generated/data");
	static final Path RECIPES = GENERATED.resolve("good-old-times/recipe");
	static final String NS = "good-old-times:";

	/**
	 * One crafting recipe: the file (without {@code .json}, under {@code recipe/}), the result id and
	 * count, and either the pattern and key (shaped) or the ingredients (shapeless). Ids without a
	 * namespace are of this mod; a tag starts with {@code #}.
	 */
	record Crafting(String file, String result, int count, List<String> pattern, Map<String, String> key, List<String> ingredients) {
		boolean isShaped() {
			return !pattern.isEmpty();
		}

		@Override
		public String toString() {
			return file;
		}
	}

	/** A shaped recipe; {@code rows} separated by {@code /}; {@code key} as symbol, ingredient pairs. */
	static Crafting shaped(String file, String result, int count, String rows, String... key) {
		Map<String, String> map = new TreeMap<>();
		for (int i = 0; i < key.length; i += 2) {
			map.put(key[i], id(key[i + 1]));
		}
		return new Crafting(file, id(result), count, List.of(rows.split("/")), map, List.of());
	}

	static Crafting shapeless(String file, String result, int count, String... ingredients) {
		return new Crafting(file, id(result), count, List.of(), Map.of(), Arrays.stream(ingredients).map(Ic2MaterialCraftingDataTest::id).sorted().toList());
	}

	/** {@code name} with this mod's namespace when it has none; tags keep their {@code #}. */
	static String id(String name) {
		boolean tag = name.startsWith("#");
		String bare = tag ? name.substring(1) : name;
		return (tag ? "#" : "") + (bare.contains(":") ? bare : NS + bare);
	}

	static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static int countOr1(JsonObject object) {
		JsonElement count = object.get("count");
		return count == null ? 1 : count.getAsInt();
	}

	/** The file of {@code expected} holds exactly that recipe. */
	static void assertWritten(Crafting expected) throws IOException {
		JsonObject json = read(RECIPES.resolve(expected.file() + ".json"));
		String where = expected.file();
		if (expected.isShaped()) {
			assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(), where);
			assertEquals(expected.pattern(), json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), where);
			Map<String, String> key = new TreeMap<>();
			json.getAsJsonObject("key").entrySet().forEach(entry -> key.put(entry.getKey(), entry.getValue().getAsString()));
			assertEquals(expected.key(), key, where);
		} else {
			assertEquals("minecraft:crafting_shapeless", json.get("type").getAsString(), where);
			assertEquals(expected.ingredients(), json.getAsJsonArray("ingredients").asList().stream().map(JsonElement::getAsString).sorted().toList(),
					where);
		}
		JsonObject result = json.getAsJsonObject("result");
		assertEquals(expected.result(), result.get("id").getAsString(), where);
		assertEquals(expected.count(), countOr1(result), where);
	}

	/**
	 * The generated crafting recipes, in any namespace and sub-folder, whose result is one of
	 * {@code results}, as paths relative to their {@code recipe/} folder without {@code .json}
	 * (a recipe of another namespace keeps it as a prefix).
	 */
	static Set<String> craftingRecipesMaking(Set<String> results) throws IOException {
		List<Path> files = new ArrayList<>();
		try (Stream<Path> all = Files.walk(GENERATED)) {
			all.filter(path -> GENERATED.relativize(path).getNameCount() > 2
					&& GENERATED.relativize(path).getName(1).toString().equals("recipe") && path.toString().endsWith(".json"))
					.forEach(files::add);
		}
		Set<String> making = new TreeSet<>();
		for (Path file : files) {
			JsonObject json = read(file);
			String type = json.get("type").getAsString();
			JsonObject result = json.get("result") instanceof JsonObject object ? object : null;
			if (type.startsWith("minecraft:crafting_") && result != null && results.contains(result.get("id").getAsString())) {
				Path relative = GENERATED.relativize(file);
				String name = relative.subpath(2, relative.getNameCount()).toString().replace('\\', '/');
				String namespace = relative.getName(0).toString();
				name = name.substring(0, name.length() - ".json".length());
				making.add(namespace.equals("good-old-times") ? name : namespace + ":" + name);
			}
		}
		return making;
	}

	static Stream<Crafting> table() {
		String ring = "PPP/P P/PPP";
		return Stream.of(
				shaped("machine_block", "machine_block", 1, "III/I I/III", "I", "#c:ingots/refined_iron"),
				shapeless("refined_iron_ingot_from_machine_block", "refined_iron_ingot", 8, "machine_block"),
				shaped("refined_iron_ingot_from_coin", "refined_iron_ingot", 1, "III/III/III", "I", "coin"),
				shaped("advanced_machine_block", "advanced_machine_block", 1, " A /CMC/ A ",
						"A", "advanced_alloy", "C", "carbon_plate", "M", "machine_block"),
				shaped("advanced_machine_block_alt", "advanced_machine_block", 1, " C /AMA/ C ",
						"A", "advanced_alloy", "C", "carbon_plate", "M", "machine_block"),
				shaped("electronic_circuit", "electronic_circuit", 1, "CCC/RIR/CCC",
						"C", "copper_cable", "R", "#c:dusts/redstone", "I", "#c:ingots/refined_iron"),
				shaped("electronic_circuit_alt", "electronic_circuit", 1, "CRC/CIC/CRC",
						"C", "copper_cable", "R", "#c:dusts/redstone", "I", "#c:ingots/refined_iron"),
				shaped("advanced_circuit", "advanced_circuit", 1, "RGR/LCL/RGR",
						"R", "#c:dusts/redstone", "G", "#c:dusts/glowstone", "L", "#c:gems/lapis", "C", "electronic_circuit"),
				shaped("advanced_circuit_alt", "advanced_circuit", 1, "RLR/GCG/RLR",
						"R", "#c:dusts/redstone", "G", "#c:dusts/glowstone", "L", "#c:gems/lapis", "C", "electronic_circuit"),
				shaped("plantball", "plantball", 1, ring, "P", "#c:crops/wheat"),
				shaped("plantball_from_sugar_cane", "plantball", 1, ring, "P", "#c:crops/sugar_cane"),
				shaped("plantball_from_wheat_seeds", "plantball", 1, ring, "P", "#c:seeds/wheat"),
				shaped("plantball_from_leaves", "plantball", 1, ring, "P", "#minecraft:leaves"),
				shaped("plantball_from_saplings", "plantball", 2, ring, "P", "#minecraft:saplings"),
				shaped("plantball_from_short_grass", "plantball", 1, ring, "P", "minecraft:short_grass"),
				shaped("carbon_fibre", "carbon_fibre", 1, "CC/CC", "C", "#c:dusts/coal"),
				shapeless("carbon_mesh", "carbon_mesh", 1, "carbon_fibre", "carbon_fibre"),
				shaped("coal_ball", "coal_ball", 1, "CCC/CFC/CCC", "C", "#c:dusts/coal", "F", "minecraft:flint"),
				shaped("coal_chunk", "coal_chunk", 1, "###/#O#/###", "#", "compressed_coal_ball", "O", "#c:obsidians/normal"),
				shaped("coal_chunk_from_iron_block", "coal_chunk", 1, "###/#O#/###", "#", "compressed_coal_ball", "O", "#c:storage_blocks/iron"),
				shaped("coal_chunk_from_bricks", "coal_chunk", 1, "###/#O#/###", "#", "compressed_coal_ball", "O", "minecraft:bricks"),
				shaped("small_iron_dust", "small_iron_dust", 1, "CTC/TCT/CTC", "C", "#c:dusts/copper", "T", "#c:dusts/tin"),
				shaped("small_iron_dust_alt", "small_iron_dust", 1, "TCT/CTC/TCT", "C", "#c:dusts/copper", "T", "#c:dusts/tin"),
				shapeless("iron_dust_from_small_iron_dust", "iron_dust", 1, "small_iron_dust", "small_iron_dust"),
				shaped("hydrated_coal_dust", "hydrated_coal_dust", 8, "CCC/CWC/CCC", "C", "#c:dusts/coal", "W", "#c:buckets/water"),
				shaped("hydrated_coal_dust_from_water_cell", "hydrated_coal_dust", 8, "CCC/CWC/CCC", "C", "#c:dusts/coal", "W", "water_cell"),
				shapeless("hydrated_coal_dust_shapeless", "hydrated_coal_dust", 1, "#c:dusts/coal", "#c:buckets/water"),
				shapeless("hydrated_coal_dust_shapeless_from_water_cell", "hydrated_coal_dust", 1, "#c:dusts/coal", "water_cell"),
				shapeless("bronze_dust", "bronze_dust", 2, "#c:dusts/tin", "#c:dusts/copper", "#c:dusts/copper", "#c:dusts/copper"),
				shaped("mixed_metal_ingot", "mixed_metal_ingot", 2, "III/BBB/TTT",
						"I", "#c:ingots/refined_iron", "B", "#c:ingots/bronze", "T", "#c:ingots/tin"),
				shaped("empty_cell", "empty_cell", 16, " T /T T/ T ", "T", "#c:ingots/tin"),
				shapeless("water_cell", "water_cell", 1, "empty_cell", "#c:buckets/water"),
				shapeless("lava_cell", "lava_cell", 1, "empty_cell", "#c:buckets/lava"),
				shapeless("obsidian_from_cells", "minecraft:obsidian", 1, "water_cell", "water_cell", "lava_cell", "lava_cell"),
				shapeless("hydrated_coal_cell", "hydrated_coal_cell", 1, "empty_cell", "hydrated_coal"),
				shapeless("bio_cell", "bio_cell", 1, "empty_cell", "compressed_plants"),
				shaped("tin_can", "tin_can", 4, "T T/TTT", "T", "#c:ingots/tin"),
				shapeless("sticky_piston_from_sticky_resin", "minecraft:sticky_piston", 1, "minecraft:piston", "sticky_resin"),
				shaped("torch_from_sticky_resin", "minecraft:torch", 4, "R/I", "R", "sticky_resin", "I", "#c:rods/wooden"),
				shaped("torch_from_beeswax", "minecraft:torch", 2, "W/W/S", "W", "beeswax", "S", "minecraft:stick"),
				shaped("bucket_from_tin_ingot", "minecraft:bucket", 1, "T T/ T ", "T", "#c:ingots/tin"),
				shaped("glowstone_dust_from_gold_dust", "minecraft:glowstone_dust", 1, "RGR/GRG/RGR", "R", "#c:dusts/redstone", "G", "#c:dusts/gold"),
				shaped("gunpowder_from_coal_dust", "minecraft:gunpowder", 3, "RCR/CRC/RCR", "R", "#c:dusts/redstone", "C", "#c:dusts/coal"),
				shaped("rail_from_bronze_ingot", "minecraft:rail", 8, "B B/BsB/B B", "B", "#c:ingots/bronze", "s", "#c:rods/wooden"));
	}

	@ParameterizedTest
	@MethodSource("table")
	void recipeIsWrittenAsTheTableSays(Crafting expected) throws IOException {
		assertWritten(expected);
	}

	/**
	 * A crafting recipe making one of the table's results that the table does not list fails here;
	 * the UU-matter recipes of the same results (obsidian, gunpowder) are listed by {@link Ic2UuMatterDataTest}.
	 */
	@Test
	void noOtherCraftingRecipeMakesTheseResults() throws IOException {
		Set<String> results = new TreeSet<>();
		Set<String> files = new TreeSet<>();
		table().forEach(row -> {
			results.add(row.result());
			files.add(row.file());
		});
		Ic2UuMatterDataTest.table().filter(row -> results.contains(row.result())).forEach(row -> files.add(row.file()));
		assertEquals(files, craftingRecipesMaking(results));
	}
}
