package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * No recipe gives more EMC than its cheapest inputs cost, or a player could buy the inputs and sell the
 * result without end. Reads every recipe of the game (from the jar on the test classpath) and of the
 * project (as {@code runDatagen} wrote them) as plain files; no game class is loaded.
 *
 * <p>An input with no value of its own costs what its cheapest recipe costs. A fluid costs nothing, and a
 * recipe with an input that nothing valued leads to is left out: nobody can buy it. The gains the original
 * modpack already had are in {@code src/test/resources/ee2/emc_gain_exceptions.json}, recipe id to reason.
 */
class EmcDuplicationTest {
	private static final String EXCEPTIONS = "/ee2/emc_gain_exceptions.json";
	private static final Path GENERATED = Path.of("src/main/generated/data");
	private static final Path RESOURCES = Path.of("src/main/resources/data");
	private static final double ROUNDING = 1.0e-6;
	private static final String STONE = "good-old-times:philosophers_stone";

	/** Inputs that hand their container back; the Philosopher's Stone hands itself back, so it costs nothing. */
	private static final Map<String, String> CONTAINERS = Map.of(
			"minecraft:water_bucket", "minecraft:bucket",
			"minecraft:lava_bucket", "minecraft:bucket",
			"minecraft:milk_bucket", "minecraft:bucket",
			"good-old-times:oil_bucket", "minecraft:bucket",
			"minecraft:honey_bottle", "minecraft:glass_bottle",
			STONE, STONE);

	/** Types whose result is a fluid, a potion or a changed copy of one input: no item of the table comes out of nothing. */
	private static final Set<String> NO_NEW_ITEM = Set.of(
			"minecraft:brewing",
			"minecraft:crafting_dye",
			"minecraft:crafting_decorated_pot",
			"minecraft:crafting_imbue",
			"minecraft:crafting_special_bannerduplicate",
			"minecraft:crafting_special_bookcloning",
			"minecraft:crafting_special_firework_rocket",
			"minecraft:crafting_special_firework_star",
			"minecraft:crafting_special_firework_star_fade",
			"minecraft:crafting_special_mapextending",
			"minecraft:crafting_special_repairitem",
			"minecraft:crafting_special_shielddecoration",
			"minecraft:smithing_trim",
			"good-old-times:ee2_klein_merge", // gives a star: Ee2KleinDataTest compares its value with the four that make it
			// Cuts and joins pieces of one block: RedPowerCuttingDataTest.nothingComesOutBiggerThanItWentIn.
			"good-old-times:microblock_crafting",
			// Has no value and melts into what went in its centre: four jackets are one ingot, one cable's is that cable.
			"good-old-times:redpower_jacket",
			// The same item, repaired: what it gains over a worn one is the original's.
			"good-old-times:ee2_covalence_repair",
			"good-old-times:ender_chest_dye",
			"good-old-times:forestry_fermenter",
			"good-old-times:forestry_still",
			"good-old-times:sprayer_refill");

	private static final Map<String, Set<String>> TAGS = new HashMap<>();
	private static final List<Recipe> RECIPES = new ArrayList<>();
	private static final Set<String> UNKNOWN = new TreeSet<>();

	/** {@code outputs}: item to how many of it come out, on average when there is a chance. {@code inputs}: what each one accepts. */
	private record Recipe(String id, Map<String, Double> outputs, List<Set<String>> inputs) {
	}

	private record Raw(String id, JsonObject json) {
	}

	@BeforeAll
	static void read() throws IOException {
		List<Raw> raw = new ArrayList<>();
		try (FileSystem game = jarOf("/data/minecraft/recipe/iron_door.json");
				FileSystem conventions = jarOf("/data/c/tags/item/ingots/iron.json")) {
			for (Path data : List.of(game.getPath("/data"), conventions.getPath("/data"), GENERATED, RESOURCES)) {
				readTags(data);
				readRecipes(data, raw);
			}
		}
		for (Raw recipe : raw) {
			add(recipe);
		}
	}

	@Test
	void everyRecipeIsUnderstood() {
		assertEquals(Set.of(), UNKNOWN, "recipes this test cannot read; teach it the type or add it to NO_NEW_ITEM");
		assertTrue(RECIPES.stream().filter(recipe -> recipe.id().startsWith("minecraft:")).count() > 1000, "the game's recipes");
		assertTrue(RECIPES.stream().filter(recipe -> recipe.id().startsWith("good-old-times:")).count() > 700, "the project's recipes");
	}

	@Test
	void noRecipeCreatesEmc() throws IOException {
		Map<String, String> gains = gains();
		gains.keySet().removeAll(exceptions().keySet());
		assertEquals("", String.join("\n", gains.values()),
				"recipes whose result is worth more than their inputs; lower the value in tools/tables/ee2-emc.json, or, when the"
						+ " modpack had the same recipe, add it to src/test/resources" + EXCEPTIONS);
	}

	@Test
	void everyExceptionStillGains() throws IOException {
		Set<String> stale = new TreeSet<>(exceptions().keySet());
		stale.removeAll(gains().keySet());
		assertEquals(Set.of(), stale, "exceptions that no longer gain; remove them");
	}

	@Test
	void everyExceptionHasAReason() throws IOException {
		assertFalse(exceptions().containsValue(""));
	}

	/** Id of each recipe that gains, with the account to show. */
	private static Map<String, String> gains() {
		Map<String, Double> costs = costs();
		Map<String, String> gains = new TreeMap<>();
		for (Recipe recipe : RECIPES) {
			double cost = cost(recipe, costs);
			double value = 0;
			for (Map.Entry<String, Double> output : recipe.outputs().entrySet()) {
				value += EmcTable.get().base(output.getKey()) * output.getValue();
			}
			if (value > cost + ROUNDING) {
				gains.put(recipe.id(), String.format(Locale.ROOT, "%s: %s is worth %.1f, the inputs cost %.1f", recipe.id(), recipe.outputs(), value, cost));
			}
		}
		return gains;
	}

	/** What each item costs: its value or, without one, its cheapest recipe, down to items with a value. */
	private static Map<String, Double> costs() {
		Map<String, Double> costs = new HashMap<>();
		boolean changed = true;
		while (changed) {
			changed = false;
			for (Recipe recipe : RECIPES) {
				if (recipe.outputs().size() != 1) {
					continue;
				}
				Map.Entry<String, Double> output = recipe.outputs().entrySet().iterator().next();
				double cost = cost(recipe, costs) / output.getValue();
				if (EmcTable.get().base(output.getKey()) == 0 && cost < price(output.getKey(), costs) - ROUNDING) {
					costs.put(output.getKey(), cost);
					changed = true;
				}
			}
		}
		return costs;
	}

	private static double cost(Recipe recipe, Map<String, Double> costs) {
		double sum = 0;
		for (Set<String> accepted : recipe.inputs()) {
			double cheapest = Double.POSITIVE_INFINITY;
			for (String item : accepted) {
				String container = CONTAINERS.get(item);
				double back = container == null ? 0 : EmcTable.get().base(container);
				cheapest = Math.min(cheapest, item.equals(container) ? 0 : price(item, costs) - back);
			}
			sum += cheapest;
		}
		return sum;
	}

	private static double price(String item, Map<String, Double> costs) {
		int value = EmcTable.get().base(item);
		return value > 0 ? value : costs.getOrDefault(item, Double.POSITIVE_INFINITY);
	}

	private static void add(Raw raw) {
		JsonObject json = raw.json();
		boolean copiesAnInput = json.get("result") instanceof JsonObject result && !result.has("id");
		if (copiesAnInput || NO_NEW_ITEM.contains(json.get("type").getAsString())) {
			return;
		}
		Map<String, Double> outputs = outputs(json);
		List<Set<String>> inputs = inputs(json);
		if (outputs.isEmpty() && (json.has("fluid") || json.has("products"))) {
			return; // a squeezer that only gives its fluid, or a comb that gives nothing
		}
		if (outputs.isEmpty() || inputs.isEmpty()) {
			UNKNOWN.add(raw.id() + " (" + json.get("type").getAsString() + ")");
			return;
		}
		RECIPES.add(new Recipe(raw.id(), outputs, inputs));
	}

	private static Map<String, Double> outputs(JsonObject json) {
		Map<String, Double> outputs = new TreeMap<>();
		if (json.has("result")) {
			JsonElement result = json.get("result");
			if (result.isJsonPrimitive()) {
				outputs.put(result.getAsString(), 1.0);
			} else {
				addOutput(outputs, result.getAsJsonObject(), 100);
			}
		}
		if (json.has("products")) {
			for (JsonElement product : json.getAsJsonArray("products")) {
				addOutput(outputs, product.getAsJsonObject(), product.getAsJsonObject().get("chance").getAsDouble());
			}
		}
		if (json.has("remnant")) {
			addOutput(outputs, json.getAsJsonObject("remnant"), json.get("chance").getAsDouble());
		}
		return outputs;
	}

	private static void addOutput(Map<String, Double> outputs, JsonObject stack, double percent) {
		outputs.merge(stack.get("id").getAsString(), count(stack) * percent / 100, Double::sum);
	}

	private static int count(JsonObject json) {
		return json.has("count") ? json.get("count").getAsInt() : 1;
	}

	private static List<Set<String>> inputs(JsonObject json) {
		List<Set<String>> inputs = new ArrayList<>();
		if (json.has("pattern")) {
			JsonObject key = json.getAsJsonObject("key");
			for (JsonElement row : json.getAsJsonArray("pattern")) {
				row.getAsString().chars().filter(sign -> sign != ' ')
						.forEach(sign -> inputs.add(accepted(key.get(String.valueOf((char) sign)))));
			}
		} else if (json.has("ingredients")) {
			for (JsonElement ingredient : json.getAsJsonArray("ingredients")) {
				int count = ingredient.isJsonObject() ? count(ingredient.getAsJsonObject()) : 1;
				inputs.addAll(Collections.nCopies(count, accepted(ingredient)));
			}
		} else if (json.has("ingredient")) {
			inputs.addAll(Collections.nCopies(count(json), accepted(json.get("ingredient"))));
		} else {
			for (String field : List.of("template", "base", "addition", "input", "material")) {
				if (json.has(field)) {
					inputs.add(accepted(json.get(field)));
				}
			}
		}
		return inputs;
	}

	/** The items an ingredient accepts: an id, a tag, a list of them, or one of these with a count or with components. */
	private static Set<String> accepted(JsonElement ingredient) {
		Set<String> items = new HashSet<>();
		if (ingredient instanceof JsonArray list) {
			list.forEach(one -> items.addAll(accepted(one)));
		} else if (ingredient instanceof JsonObject object) {
			items.addAll(accepted(object.has("ingredient") ? object.get("ingredient") : object.get("base")));
		} else if (ingredient.getAsString().startsWith("#")) {
			items.addAll(members(ingredient.getAsString().substring(1), new HashSet<>()));
		} else {
			items.add(ingredient.getAsString());
		}
		return items;
	}

	private static Set<String> members(String tag, Set<String> visited) {
		Set<String> items = new HashSet<>();
		if (visited.add(tag)) {
			for (String value : TAGS.getOrDefault(tag, Set.of())) {
				if (value.startsWith("#")) {
					items.addAll(members(value.substring(1), visited));
				} else {
					items.add(value);
				}
			}
		}
		return items;
	}

	private static void readTags(Path data) throws IOException {
		for (Path file : jsonFiles(data, "tags/item")) {
			for (JsonElement value : parse(file).getAsJsonArray("values")) {
				String member = value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString();
				TAGS.computeIfAbsent(id(data, file, "tags/item"), tag -> new HashSet<>()).add(member);
			}
		}
	}

	private static void readRecipes(Path data, List<Raw> raw) throws IOException {
		for (Path file : jsonFiles(data, "recipe")) {
			raw.add(new Raw(id(data, file, "recipe"), parse(file)));
		}
	}

	/** The JSON files of a kind, of every namespace under a data folder. */
	private static List<Path> jsonFiles(Path data, String kind) throws IOException {
		List<Path> files = new ArrayList<>();
		try (Stream<Path> namespaces = Files.list(data)) {
			for (Path namespace : namespaces.toList()) {
				Path folder = namespace.resolve(kind);
				if (Files.isDirectory(folder)) {
					try (Stream<Path> walk = Files.walk(folder)) {
						walk.filter(file -> file.toString().endsWith(".json")).forEach(files::add);
					}
				}
			}
		}
		return files;
	}

	/** {@code <namespace>:<path under the kind's folder>}, as the game names the file. */
	private static String id(Path data, Path file, String kind) {
		Path namespace = data.relativize(file).getName(0);
		String path = data.resolve(namespace).resolve(kind).relativize(file).toString().replace('\\', '/');
		return namespace.toString().replace("/", "") + ":" + path.substring(0, path.length() - ".json".length());
	}

	/** The jar on the test classpath that holds a file, opened. */
	private static FileSystem jarOf(String resource) throws IOException {
		for (URL url : Collections.list(EmcDuplicationTest.class.getClassLoader().getResources(resource.substring(1)))) {
			if (url.getProtocol().equals("jar")) {
				return FileSystems.newFileSystem(URI.create(url.toString().substring(0, url.toString().indexOf("!/"))), Map.of());
			}
		}
		throw new IOException("no jar on the test classpath has " + resource);
	}

	private static JsonObject parse(Path file) throws IOException {
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static Map<String, String> exceptions() throws IOException {
		URL file = EmcDuplicationTest.class.getResource(EXCEPTIONS);
		assertNotNull(file, EXCEPTIONS);
		Map<String, String> exceptions = new TreeMap<>();
		try (Reader reader = new InputStreamReader(file.openStream(), StandardCharsets.UTF_8)) {
			JsonParser.parseReader(reader).getAsJsonObject().asMap().forEach((id, reason) -> exceptions.put(id, reason.getAsString().strip()));
		}
		return exceptions;
	}
}
