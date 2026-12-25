package com.goodoldtimes.client.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.goodoldtimes.client.forestry.BeealyzerGeometry.Combination;
import com.goodoldtimes.client.forestry.BeealyzerGeometry.Point;
import com.goodoldtimes.client.forestry.FactoryScreenGeometry.Part;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.BeeTables.Direction;
import com.goodoldtimes.forestry.apiculture.BeeTables.Mutation;
import com.goodoldtimes.forestry.apiculture.BeeTables.Product;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class BeealyzerGeometryTest {
	private static final String KEY = "gui.good-old-times.beealyzer.";
	/**
	 * Pixels each character of the default font takes, its gap included: the last painted column of its cell plus
	 * one, measured on ascii.png, accented.png and nonlatin_european.png of the 26.4 client jar, whose cells
	 * assets/minecraft/font/include/default.json gives; the space is 4 in include/space.json.
	 */
	private static final Map<Integer, String> WIDTHS = Map.of(
			2, "!',.:;i|",
			3, "`lí",
			4, " \"()*I[]t{}Í",
			5, "<>fk",
			6, "#$%&+-/0123456789=?ABCDEFGHJKLMNOPQRSTUVWXYZ\\^_abcdeghjmnopqrsuvwxyzÀÁÂÃÇÉÊÓÔÕÚàáâãçéêóôõú±",
			7, "@~");

	private static int width(String text) {
		return text.chars().map(character -> {
			for (Map.Entry<Integer, String> entry : WIDTHS.entrySet()) {
				if (entry.getValue().indexOf(character) >= 0) {
					return entry.getKey();
				}
			}
			throw new AssertionError("no width for '" + (char) character + "' of " + text);
		}).sum();
	}

	private static JsonObject lang(String language) throws IOException {
		return JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/good-old-times/lang/" + language + ".json")))
				.getAsJsonObject();
	}

	private static String text(JsonObject lang, String key) {
		assertTrue(lang.has(key), key);
		return lang.get(key).getAsString();
	}

	private static void checkWidth(String key, String text, int limit) {
		assertTrue(width(text) <= limit, () -> key + ": \"" + text + "\" takes " + width(text) + " of " + limit);
	}

	/** Every name the columns can show, as the screen picks it: whole if it fits, else the short one. */
	@ParameterizedTest
	@ValueSource(strings = {"en_us", "pt_br"})
	void namesFitTheirColumn(String language) throws IOException {
		JsonObject lang = lang(language);
		List<String> names = new ArrayList<>();
		BeeTables.SPECIES.keySet().forEach(id -> names.add("species." + id));
		for (Gene gene : List.of(Gene.LIFESPAN, Gene.SPEED, Gene.FLOWER_PROVIDER, Gene.EFFECT, Gene.NOCTURNAL)) {
			BeeTables.ALLELES.keySet().stream().filter(gene::accepts).forEach(id -> names.add("allele." + id));
		}
		assertEquals(32 + 9 + 7 + 8 + 12 + 2, names.size());
		for (String name : names) {
			String full = text(lang, "bee.good-old-times." + name);
			String abbreviated = lang.has(KEY + "short." + name) ? text(lang, KEY + "short." + name) : full;
			checkWidth(name, BeealyzerGeometry.fitting(full, abbreviated, BeealyzerGeometryTest::width), BeealyzerGeometry.ALLELE_WIDTH);
		}
		for (String key : lang.keySet()) {
			if (key.startsWith("bee.good-old-times.temperature.") || key.startsWith("bee.good-old-times.humidity.")) {
				checkWidth(key, text(lang, key), BeealyzerGeometry.ALLELE_WIDTH);
			}
		}
		checkWidth("largest area", "15x9x15", BeealyzerGeometry.ALLELE_WIDTH);
	}

	@ParameterizedTest
	@ValueSource(strings = {"en_us", "pt_br"})
	void labelsFitTheirPlace(String language) throws IOException {
		JsonObject lang = lang(language);
		for (String row : List.of("species", "lifespan", "speed", "flowers", "fertility", "area", "effect", "temperature",
				"temperature_tolerance", "humidity", "humidity_tolerance", "nocturnal", "rain", "cave")) {
			checkWidth(row, text(lang, KEY + row), BeealyzerGeometry.LABEL_WIDTH);
		}
		for (String heading : List.of("active", "inactive")) {
			checkWidth(heading, text(lang, KEY + heading), BeealyzerGeometry.ALLELE_WIDTH);
		}
		for (String line : List.of("help_1", "help_2", "pages", "page_1", "page_2", "page_3", "page_4", "products", "specialties", "mutations")) {
			checkWidth(line, text(lang, KEY + line), BeealyzerGeometry.LINE_WIDTH);
		}
		checkWidth("title", text(lang, KEY + "title"), 166 - 60);
	}

	@ParameterizedTest
	@ValueSource(strings = {"en_us", "pt_br"})
	void textsOfTheHabitatLocatorFitItsDisplay(String language) throws IOException {
		for (String line : List.of("title", "help")) {
			checkWidth(line, text(lang(language), "gui.good-old-times.habitat_locator." + line), HabitatLocatorScreen.TEXT_WIDTH);
		}
	}

	@Test
	void theFullNameIsShownWhileItFits() {
		assertEquals("a".repeat(8), BeealyzerGeometry.fitting("a".repeat(8), "b", BeealyzerGeometryTest::width));
		assertEquals("b", BeealyzerGeometry.fitting("a".repeat(9), "b", BeealyzerGeometryTest::width));
	}

	@Test
	void rowsAreTwelvePixelsApart() {
		assertEquals(List.of(18, 30, 102), List.of(BeealyzerGeometry.rowY(0), BeealyzerGeometry.rowY(1), BeealyzerGeometry.rowY(7)));
	}

	@ParameterizedTest
	@CsvSource({"DOWN, 196", "UP, 211", "BOTH, 226", "NONE, 241"})
	void toleranceHasItsArrows(Direction direction, int u) {
		assertEquals(new Part(60, 41, u, 34, 15, 9), BeealyzerGeometry.tolerance(direction, 60, 42));
	}

	@Test
	void droneIsBesideTheFertility() {
		assertEquals(new Part(132, 78, 196, 43, 12, 9), BeealyzerGeometry.drone(113, 78));
	}

	/** Both sides of every limit of the original's scale. */
	@ParameterizedTest
	@CsvSource({"100, 226, 9", "20, 226, 9", "19, 211, 9", "15, 211, 9", "14, 196, 9", "12, 196, 9", "11, 226, 0", "10, 226, 0", "9, 211, 0",
			"5, 211, 0", "4, 196, 0", "0, 196, 0"})
	void arrowFollowsTheChance(int chance, int u, int v) {
		assertEquals(new Part(26, 24, u, v, 15, 9), BeealyzerGeometry.arrow(chance, new Point(8, 20)));
	}

	@Test
	void itemsGoEightToARow() {
		assertEquals(new Point(10, 30), BeealyzerGeometry.item(0, 30));
		assertEquals(new Point(136, 30), BeealyzerGeometry.item(7, 30));
		assertEquals(new Point(10, 48), BeealyzerGeometry.item(8, 30));
	}

	@Test
	void mutationsGoSevenToAColumn() {
		assertEquals(new Point(8, 20), BeealyzerGeometry.mutation(0));
		assertEquals(new Point(8, 128), BeealyzerGeometry.mutation(6));
		assertEquals(new Point(61, 20), BeealyzerGeometry.mutation(7));
	}

	/** A bee with these species, dominant or not, in this order. */
	private static Genome hybrid(String primary, String secondary) {
		List<Pair> pairs = new ArrayList<>(Genome.template("forest").pairs());
		pairs.set(Gene.SPECIES.ordinal(), new Pair(primary, secondary));
		return new Genome(pairs);
	}

	/** Three columns hold the mutations of any two species, all of them known. */
	@Test
	void everyListOfMutationsFitsTheDisplay() {
		for (String one : BeeTables.SPECIES.keySet()) {
			for (String other : BeeTables.SPECIES.keySet()) {
				int count = BeealyzerGeometry.combinations(hybrid(one, other), mutation -> true).size();
				assertTrue(count <= 21, one + " and " + other + ": " + count);
			}
		}
	}

	@Test
	void productsOfTwoSpeciesAreShownTwice() {
		assertEquals(List.of("good-old-times:honey_comb"), BeealyzerGeometry.products(hybrid("forest", "forest")).stream().map(Product::item).toList());
		assertEquals(List.of("good-old-times:honey_comb", "good-old-times:honey_comb"),
				BeealyzerGeometry.products(hybrid("forest", "meadows")).stream().map(Product::item).toList());
	}

	/** The secret mutation of forest and meadows shows only once known; the others show their chance before that. */
	@Test
	void unknownMutationsShowOnlyTheirChance() {
		Genome forest = hybrid("forest", "forest");
		List<Combination> unknown = BeealyzerGeometry.combinations(forest, mutation -> false);
		assertEquals(5, unknown.size());
		assertTrue(unknown.stream().noneMatch(Combination::known));
		assertTrue(unknown.contains(new Combination("meadows", "common", 15, false)));
		assertTrue(unknown.contains(new Combination("common", "cultivated", 8, false)));
		List<Combination> all = BeealyzerGeometry.combinations(forest, mutation -> true);
		assertEquals(6, all.size());
		assertTrue(all.contains(new Combination("meadows", "leporine", 10, true)));
	}

	/** A mutation of the bee's own two species is listed once, with the active one as the partner. */
	@Test
	void mutationOfItsOwnSpeciesIsListedOnce() {
		Genome genome = hybrid("forest", "meadows");
		Set<String> knownOnly = Set.of("common_a");
		List<Combination> common = BeealyzerGeometry.combinations(genome, (Mutation mutation) -> knownOnly.contains(mutation.id())).stream()
				.filter(Combination::known).toList();
		assertEquals(List.of(new Combination("forest", "common", 15, true)), common);
	}

	/** The unregistered mutations never show. */
	@Test
	void unregisteredMutationsAreNotListed() {
		Map<String, Integer> results = new HashMap<>();
		BeealyzerGeometry.combinations(hybrid("modest", "wintry"), mutation -> true).forEach(combination -> results.merge(combination.result(), 1, Integer::sum));
		assertEquals(1, results.get("darkened"), "registered, whatever it asks for");
		assertEquals(null, results.get("vindictive"));
	}
}
