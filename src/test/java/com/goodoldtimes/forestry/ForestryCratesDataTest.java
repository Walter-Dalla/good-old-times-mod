package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of Forestry crates written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class ForestryCratesDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Every crate and the item it holds. */
	private static final Map<String, String> CONTENTS = Map.ofEntries(
				Map.entry("crated_oak_log", "minecraft:oak_log"),
				Map.entry("crated_cobblestone", "minecraft:cobblestone"),
				Map.entry("crated_dirt", "minecraft:dirt"),
				Map.entry("crated_stone", "minecraft:stone"),
				Map.entry("crated_bricks", "minecraft:bricks"),
				Map.entry("crated_cactus", "minecraft:cactus"),
				Map.entry("crated_sand", "minecraft:sand"),
				Map.entry("crated_obsidian", "minecraft:obsidian"),
				Map.entry("crated_netherrack", "minecraft:netherrack"),
				Map.entry("crated_soul_sand", "minecraft:soul_sand"),
				Map.entry("crated_sandstone", "minecraft:sandstone"),
				Map.entry("crated_bog_earth", "good-old-times:bog_earth"),
				Map.entry("crated_humus", "good-old-times:humus"),
				Map.entry("crated_nether_bricks", "minecraft:nether_bricks"),
				Map.entry("crated_peat", "good-old-times:peat"),
				Map.entry("crated_apatite", "good-old-times:apatite"),
				Map.entry("crated_forestry_fertilizer", "good-old-times:forestry_fertilizer"),
				Map.entry("crated_tin_ingot", "good-old-times:tin_ingot"),
				Map.entry("crated_copper_ingot", "minecraft:copper_ingot"),
				Map.entry("crated_bronze_ingot", "good-old-times:bronze_ingot"),
				Map.entry("crated_wheat", "minecraft:wheat"),
				Map.entry("crated_mycelium", "minecraft:mycelium"),
				Map.entry("crated_mulch", "good-old-times:mulch"),
				Map.entry("crated_silver_ingot", "good-old-times:silver_ingot"),
				Map.entry("crated_brass_ingot", "good-old-times:brass_ingot"),
				Map.entry("crated_nikolite", "good-old-times:nikolite"),
				Map.entry("crated_cookie", "minecraft:cookie"),
				Map.entry("crated_beeswax", "good-old-times:beeswax"),
				Map.entry("crated_pollen", "good-old-times:pollen"),
				Map.entry("crated_propolis", "good-old-times:propolis"),
				Map.entry("crated_honeydew", "good-old-times:honeydew"),
				Map.entry("crated_royal_jelly", "good-old-times:royal_jelly"),
				Map.entry("crated_redstone", "minecraft:redstone"),
				Map.entry("crated_lapis_lazuli", "minecraft:lapis_lazuli"),
				Map.entry("crated_sugar_cane", "minecraft:sugar_cane"),
				Map.entry("crated_clay_ball", "minecraft:clay_ball"),
				Map.entry("crated_glowstone_dust", "minecraft:glowstone_dust"),
				Map.entry("crated_apple", "minecraft:apple"),
				Map.entry("crated_nether_wart", "minecraft:nether_wart"),
				Map.entry("crated_sticky_resin", "good-old-times:sticky_resin"),
				Map.entry("crated_rubber", "good-old-times:rubber"),
				Map.entry("crated_scrap", "good-old-times:scrap"),
				Map.entry("crated_uu_matter", "good-old-times:uu_matter"),
				Map.entry("crated_honey_comb", "good-old-times:honey_comb"),
				Map.entry("crated_cocoa_comb", "good-old-times:cocoa_comb"),
				Map.entry("crated_simmering_comb", "good-old-times:simmering_comb"),
				Map.entry("crated_stringy_comb", "good-old-times:stringy_comb"),
				Map.entry("crated_frozen_comb", "good-old-times:frozen_comb"),
				Map.entry("crated_dripping_comb", "good-old-times:dripping_comb"),
				Map.entry("crated_refractory_wax", "good-old-times:refractory_wax"),
				Map.entry("crated_phosphor", "good-old-times:phosphor"),
				Map.entry("crated_ash", "good-old-times:ash"),
				Map.entry("crated_charcoal", "minecraft:charcoal"),
				Map.entry("crated_gravel", "minecraft:gravel"),
				Map.entry("crated_coal", "minecraft:coal"),
				Map.entry("crated_wheat_seeds", "minecraft:wheat_seeds"),
				Map.entry("crated_oak_sapling", "minecraft:oak_sapling"));

	/** The 57 crates of the original and the empty one, no more. */
	@Test
	void theItemsAreTheCratesAndTheEmptyOne() throws IOException {
		assertEquals(57, CONTENTS.size());
		try (Stream<Path> files = Files.list(ASSETS.resolve("items"))) {
			assertEquals(CONTENTS.keySet(), files.map(file -> file.getFileName().toString().replace(".json", ""))
					.filter(id -> id.startsWith("crated_")).collect(Collectors.toSet()));
		}
		assertTrue(Files.isRegularFile(ASSETS.resolve("items/crate.json")));
	}

	/** A content of this mod is one of its items; the game's own are checked by {@code runDatagen}, which reads each recipe. */
	@Test
	void everyContentIsARegisteredItem() {
		assertEquals(57, Set.copyOf(CONTENTS.values()).size(), "two crates of one item");
		for (Map.Entry<String, String> crate : CONTENTS.entrySet()) {
			String content = crate.getValue();
			assertEquals("crated_" + content.substring(content.indexOf(':') + 1), crate.getKey());
			if (content.startsWith(NS)) {
				assertTrue(Files.isRegularFile(ASSETS.resolve("items/" + content.substring(NS.length()) + ".json")), content);
			}
		}
	}

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.crate", "Crate", "Caixa Vazia"),
				Arguments.of("item.good-old-times.crated_oak_log", "Crated Oak Logs", "Caixa de Troncos de Carvalho"),
				Arguments.of("item.good-old-times.crated_cobblestone", "Crated Cobblestone", "Caixa de Pedregulho"),
				Arguments.of("item.good-old-times.crated_dirt", "Crated Dirt", "Caixa de Terra"),
				Arguments.of("item.good-old-times.crated_stone", "Crated Stone", "Caixa de Pedra"),
				Arguments.of("item.good-old-times.crated_bricks", "Crated Bricks", "Caixa de Tijolos"),
				Arguments.of("item.good-old-times.crated_cactus", "Crated Cacti", "Caixa de Cactos"),
				Arguments.of("item.good-old-times.crated_sand", "Crated Sand", "Caixa de Areia"),
				Arguments.of("item.good-old-times.crated_obsidian", "Crated Obsidian", "Caixa de Obsidiana"),
				Arguments.of("item.good-old-times.crated_netherrack", "Crated Netherrack", "Caixa de Netherrack"),
				Arguments.of("item.good-old-times.crated_soul_sand", "Crated Soul Sand", "Caixa de Areia das Almas"),
				Arguments.of("item.good-old-times.crated_sandstone", "Crated Sandstone", "Caixa de Arenito"),
				Arguments.of("item.good-old-times.crated_bog_earth", "Crated Bog Earth", "Caixa de Solo de Pântano"),
				Arguments.of("item.good-old-times.crated_humus", "Crated Humus", "Caixa de Húmus"),
				Arguments.of("item.good-old-times.crated_nether_bricks", "Crated Nether Bricks", "Caixa de Tijolos do Nether"),
				Arguments.of("item.good-old-times.crated_peat", "Crated Peat", "Caixa de Turfa"),
				Arguments.of("item.good-old-times.crated_apatite", "Crated Apatite", "Caixa de Apatita"),
				Arguments.of("item.good-old-times.crated_forestry_fertilizer", "Crated Fertilizer", "Caixa de Fertilizante"),
				Arguments.of("item.good-old-times.crated_tin_ingot", "Crated Tin Ingots", "Caixa de Lingotes de Estanho"),
				Arguments.of("item.good-old-times.crated_copper_ingot", "Crated Copper Ingots", "Caixa de Lingotes de Cobre"),
				Arguments.of("item.good-old-times.crated_bronze_ingot", "Crated Bronze Ingots", "Caixa de Lingotes de Bronze"),
				Arguments.of("item.good-old-times.crated_wheat", "Crated Wheat", "Caixa de Trigo"),
				Arguments.of("item.good-old-times.crated_mycelium", "Crated Mycelium", "Caixa de Micélio"),
				Arguments.of("item.good-old-times.crated_mulch", "Crated Mulch", "Caixa de Palhada"),
				Arguments.of("item.good-old-times.crated_silver_ingot", "Crated Silver Ingots", "Caixa de Lingotes de Prata"),
				Arguments.of("item.good-old-times.crated_brass_ingot", "Crated Brass Ingots", "Caixa de Lingotes de Latão"),
				Arguments.of("item.good-old-times.crated_nikolite", "Crated Nikolite", "Caixa de Nikolita"),
				Arguments.of("item.good-old-times.crated_cookie", "Crated Cookies", "Caixa de Biscoitos"),
				Arguments.of("item.good-old-times.crated_beeswax", "Crated Beeswax", "Caixa de Cera de Abelha"),
				Arguments.of("item.good-old-times.crated_pollen", "Crated Pollen", "Caixa de Pólen"),
				Arguments.of("item.good-old-times.crated_propolis", "Crated Propolis", "Caixa de Própolis"),
				Arguments.of("item.good-old-times.crated_honeydew", "Crated Honeydew", "Caixa de Melada"),
				Arguments.of("item.good-old-times.crated_royal_jelly", "Crated Royal Jelly", "Caixa de Geleia Real"),
				Arguments.of("item.good-old-times.crated_redstone", "Crated Redstone Dust", "Caixa de Pó de Redstone"),
				Arguments.of("item.good-old-times.crated_lapis_lazuli", "Crated Lapis Lazuli", "Caixa de Lápis-lazúli"),
				Arguments.of("item.good-old-times.crated_sugar_cane", "Crated Sugar Canes", "Caixa de Canas-de-açúcar"),
				Arguments.of("item.good-old-times.crated_clay_ball", "Crated Clay Balls", "Caixa de Bolas de Argila"),
				Arguments.of("item.good-old-times.crated_glowstone_dust", "Crated Glowstone Dust", "Caixa de Pó de Pedra Luminosa"),
				Arguments.of("item.good-old-times.crated_apple", "Crated Apples", "Caixa de Maçãs"),
				Arguments.of("item.good-old-times.crated_nether_wart", "Crated Nether Wart", "Caixa de Fungos do Nether"),
				Arguments.of("item.good-old-times.crated_sticky_resin", "Crated Sticky Resin", "Caixa de Resina Pegajosa"),
				Arguments.of("item.good-old-times.crated_rubber", "Crated Rubber", "Caixa de Borracha"),
				Arguments.of("item.good-old-times.crated_scrap", "Crated Scrap", "Caixa de Sucata"),
				Arguments.of("item.good-old-times.crated_uu_matter", "Crated UU-Matter", "Caixa de Matéria UU"),
				Arguments.of("item.good-old-times.crated_honey_comb", "Crated Honey Combs", "Caixa de Favos de Mel"),
				Arguments.of("item.good-old-times.crated_cocoa_comb", "Crated Cocoa Combs", "Caixa de Favos de Cacau"),
				Arguments.of("item.good-old-times.crated_simmering_comb", "Crated Simmering Combs", "Caixa de Favos Ferventes"),
				Arguments.of("item.good-old-times.crated_stringy_comb", "Crated Stringy Combs", "Caixa de Favos Fibrosos"),
				Arguments.of("item.good-old-times.crated_frozen_comb", "Crated Frozen Combs", "Caixa de Favos Congelados"),
				Arguments.of("item.good-old-times.crated_dripping_comb", "Crated Dripping Combs", "Caixa de Favos Gotejantes"),
				Arguments.of("item.good-old-times.crated_refractory_wax", "Crated Refractory Wax", "Caixa de Cera Refratária"),
				Arguments.of("item.good-old-times.crated_phosphor", "Crated Phosphor", "Caixa de Fósforo"),
				Arguments.of("item.good-old-times.crated_ash", "Crated Ash", "Caixa de Cinzas"),
				Arguments.of("item.good-old-times.crated_charcoal", "Crated Charcoal", "Caixa de Carvão Vegetal"),
				Arguments.of("item.good-old-times.crated_gravel", "Crated Gravel", "Caixa de Cascalho"),
				Arguments.of("item.good-old-times.crated_coal", "Crated Coal", "Caixa de Carvão"),
				Arguments.of("item.good-old-times.crated_wheat_seeds", "Crated Wheat Seeds", "Caixa de Sementes de Trigo"),
				Arguments.of("item.good-old-times.crated_oak_sapling", "Crated Oak Saplings", "Caixa de Mudas de Carvalho"));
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
				Arguments.of("crate", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_oak_log", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_cobblestone", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_dirt", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_stone", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_bricks", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_cactus", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_sand", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_obsidian", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_netherrack", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_soul_sand", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_sandstone", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_bog_earth", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_humus", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_nether_bricks", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_peat", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_apatite", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_forestry_fertilizer", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_tin_ingot", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_copper_ingot", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_bronze_ingot", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_wheat", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_mycelium", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_mulch", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_silver_ingot", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_brass_ingot", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_nikolite", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_cookie", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_beeswax", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_pollen", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_propolis", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_honeydew", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_royal_jelly", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_redstone", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_lapis_lazuli", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_sugar_cane", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_clay_ball", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_glowstone_dust", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_apple", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_nether_wart", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_sticky_resin", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_rubber", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_scrap", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_uu_matter", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_honey_comb", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_cocoa_comb", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_simmering_comb", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_stringy_comb", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_frozen_comb", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_dripping_comb", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_refractory_wax", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_phosphor", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_ash", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_charcoal", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_gravel", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_coal", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_wheat_seeds", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("crated_oak_sapling", "item", "layer0", "minecraft:item/generated"));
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

	/** Recipe type, recipe id. */
	static Stream<Arguments> machineRecipes() {
		return Stream.of(
				Arguments.of("forestry_carpenter", "crate"),
				Arguments.of("forestry_carpenter", "crating_oak_log"),
				Arguments.of("forestry_carpenter", "uncrating_oak_log"),
				Arguments.of("forestry_carpenter", "crating_cobblestone"),
				Arguments.of("forestry_carpenter", "uncrating_cobblestone"),
				Arguments.of("forestry_carpenter", "crating_dirt"),
				Arguments.of("forestry_carpenter", "uncrating_dirt"),
				Arguments.of("forestry_carpenter", "crating_stone"),
				Arguments.of("forestry_carpenter", "uncrating_stone"),
				Arguments.of("forestry_carpenter", "crating_bricks"),
				Arguments.of("forestry_carpenter", "uncrating_bricks"),
				Arguments.of("forestry_carpenter", "crating_cactus"),
				Arguments.of("forestry_carpenter", "uncrating_cactus"),
				Arguments.of("forestry_carpenter", "crating_sand"),
				Arguments.of("forestry_carpenter", "uncrating_sand"),
				Arguments.of("forestry_carpenter", "crating_obsidian"),
				Arguments.of("forestry_carpenter", "uncrating_obsidian"),
				Arguments.of("forestry_carpenter", "crating_netherrack"),
				Arguments.of("forestry_carpenter", "uncrating_netherrack"),
				Arguments.of("forestry_carpenter", "crating_soul_sand"),
				Arguments.of("forestry_carpenter", "uncrating_soul_sand"),
				Arguments.of("forestry_carpenter", "crating_sandstone"),
				Arguments.of("forestry_carpenter", "uncrating_sandstone"),
				Arguments.of("forestry_carpenter", "crating_bog_earth"),
				Arguments.of("forestry_carpenter", "uncrating_bog_earth"),
				Arguments.of("forestry_carpenter", "crating_humus"),
				Arguments.of("forestry_carpenter", "uncrating_humus"),
				Arguments.of("forestry_carpenter", "crating_nether_bricks"),
				Arguments.of("forestry_carpenter", "uncrating_nether_bricks"),
				Arguments.of("forestry_carpenter", "crating_peat"),
				Arguments.of("forestry_carpenter", "uncrating_peat"),
				Arguments.of("forestry_carpenter", "crating_apatite"),
				Arguments.of("forestry_carpenter", "uncrating_apatite"),
				Arguments.of("forestry_carpenter", "crating_forestry_fertilizer"),
				Arguments.of("forestry_carpenter", "uncrating_forestry_fertilizer"),
				Arguments.of("forestry_carpenter", "crating_tin_ingot"),
				Arguments.of("forestry_carpenter", "uncrating_tin_ingot"),
				Arguments.of("forestry_carpenter", "crating_copper_ingot"),
				Arguments.of("forestry_carpenter", "uncrating_copper_ingot"),
				Arguments.of("forestry_carpenter", "crating_bronze_ingot"),
				Arguments.of("forestry_carpenter", "uncrating_bronze_ingot"),
				Arguments.of("forestry_carpenter", "crating_wheat"),
				Arguments.of("forestry_carpenter", "uncrating_wheat"),
				Arguments.of("forestry_carpenter", "crating_mycelium"),
				Arguments.of("forestry_carpenter", "uncrating_mycelium"),
				Arguments.of("forestry_carpenter", "crating_mulch"),
				Arguments.of("forestry_carpenter", "uncrating_mulch"),
				Arguments.of("forestry_carpenter", "crating_silver_ingot"),
				Arguments.of("forestry_carpenter", "uncrating_silver_ingot"),
				Arguments.of("forestry_carpenter", "crating_brass_ingot"),
				Arguments.of("forestry_carpenter", "uncrating_brass_ingot"),
				Arguments.of("forestry_carpenter", "crating_nikolite"),
				Arguments.of("forestry_carpenter", "uncrating_nikolite"),
				Arguments.of("forestry_carpenter", "crating_cookie"),
				Arguments.of("forestry_carpenter", "uncrating_cookie"),
				Arguments.of("forestry_carpenter", "crating_beeswax"),
				Arguments.of("forestry_carpenter", "uncrating_beeswax"),
				Arguments.of("forestry_carpenter", "crating_pollen"),
				Arguments.of("forestry_carpenter", "uncrating_pollen"),
				Arguments.of("forestry_carpenter", "crating_propolis"),
				Arguments.of("forestry_carpenter", "uncrating_propolis"),
				Arguments.of("forestry_carpenter", "crating_honeydew"),
				Arguments.of("forestry_carpenter", "uncrating_honeydew"),
				Arguments.of("forestry_carpenter", "crating_royal_jelly"),
				Arguments.of("forestry_carpenter", "uncrating_royal_jelly"),
				Arguments.of("forestry_carpenter", "crating_redstone"),
				Arguments.of("forestry_carpenter", "uncrating_redstone"),
				Arguments.of("forestry_carpenter", "crating_lapis_lazuli"),
				Arguments.of("forestry_carpenter", "uncrating_lapis_lazuli"),
				Arguments.of("forestry_carpenter", "crating_sugar_cane"),
				Arguments.of("forestry_carpenter", "uncrating_sugar_cane"),
				Arguments.of("forestry_carpenter", "crating_clay_ball"),
				Arguments.of("forestry_carpenter", "uncrating_clay_ball"),
				Arguments.of("forestry_carpenter", "crating_glowstone_dust"),
				Arguments.of("forestry_carpenter", "uncrating_glowstone_dust"),
				Arguments.of("forestry_carpenter", "crating_apple"),
				Arguments.of("forestry_carpenter", "uncrating_apple"),
				Arguments.of("forestry_carpenter", "crating_nether_wart"),
				Arguments.of("forestry_carpenter", "uncrating_nether_wart"),
				Arguments.of("forestry_carpenter", "crating_sticky_resin"),
				Arguments.of("forestry_carpenter", "uncrating_sticky_resin"),
				Arguments.of("forestry_carpenter", "crating_rubber"),
				Arguments.of("forestry_carpenter", "uncrating_rubber"),
				Arguments.of("forestry_carpenter", "crating_scrap"),
				Arguments.of("forestry_carpenter", "uncrating_scrap"),
				Arguments.of("forestry_carpenter", "crating_uu_matter"),
				Arguments.of("forestry_carpenter", "uncrating_uu_matter"),
				Arguments.of("forestry_carpenter", "crating_honey_comb"),
				Arguments.of("forestry_carpenter", "uncrating_honey_comb"),
				Arguments.of("forestry_carpenter", "crating_cocoa_comb"),
				Arguments.of("forestry_carpenter", "uncrating_cocoa_comb"),
				Arguments.of("forestry_carpenter", "crating_simmering_comb"),
				Arguments.of("forestry_carpenter", "uncrating_simmering_comb"),
				Arguments.of("forestry_carpenter", "crating_stringy_comb"),
				Arguments.of("forestry_carpenter", "uncrating_stringy_comb"),
				Arguments.of("forestry_carpenter", "crating_frozen_comb"),
				Arguments.of("forestry_carpenter", "uncrating_frozen_comb"),
				Arguments.of("forestry_carpenter", "crating_dripping_comb"),
				Arguments.of("forestry_carpenter", "uncrating_dripping_comb"),
				Arguments.of("forestry_carpenter", "crating_refractory_wax"),
				Arguments.of("forestry_carpenter", "uncrating_refractory_wax"),
				Arguments.of("forestry_carpenter", "crating_phosphor"),
				Arguments.of("forestry_carpenter", "uncrating_phosphor"),
				Arguments.of("forestry_carpenter", "crating_ash"),
				Arguments.of("forestry_carpenter", "uncrating_ash"),
				Arguments.of("forestry_carpenter", "crating_charcoal"),
				Arguments.of("forestry_carpenter", "uncrating_charcoal"),
				Arguments.of("forestry_carpenter", "crating_gravel"),
				Arguments.of("forestry_carpenter", "uncrating_gravel"),
				Arguments.of("forestry_carpenter", "crating_coal"),
				Arguments.of("forestry_carpenter", "uncrating_coal"),
				Arguments.of("forestry_carpenter", "crating_wheat_seeds"),
				Arguments.of("forestry_carpenter", "uncrating_wheat_seeds"),
				Arguments.of("forestry_carpenter", "crating_oak_sapling"),
				Arguments.of("forestry_carpenter", "uncrating_oak_sapling"));
	}

	@ParameterizedTest
	@MethodSource("machineRecipes")
	void machineRecipeIsWritten(String type, String id) throws IOException {
		assertEquals(NS + type, read(DATA.resolve("good-old-times/recipe/" + type + "/" + id + ".json")).get("type").getAsString(), id);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
