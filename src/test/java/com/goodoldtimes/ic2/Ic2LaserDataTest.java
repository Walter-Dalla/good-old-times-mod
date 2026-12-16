package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the mining laser's data written by {@code runDatagen}, the lang files and the ids doc as
 * plain files: its flat model and texture, every text it shows in both languages, its id row and
 * its recipe ({@code docs/modpack/industrialcraft-2-ferramentas.md} § Receitas). No game class is
 * loaded.
 */
class Ic2LaserDataTest {
	private static final Path IDS = Path.of("docs/modpack/ids.md");
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";

	/** Lang key, English text, Portuguese text: the item, the seven modes, the two chat lines, the three keys and their category. */
	static Stream<Arguments> names() {
		String mode = "item.good-old-times.mining_laser.mode.";
		return Stream.of(
				Arguments.of("item.good-old-times.mining_laser", "Mining Laser", "Laser de Mineração"),
				Arguments.of(mode + "mining", "Mining", "Mineração"),
				Arguments.of(mode + "low_focus", "Low-Focus", "Foco Curto"),
				Arguments.of(mode + "long_range", "Long-Range", "Longo Alcance"),
				Arguments.of(mode + "horizontal", "Horizontal", "Horizontal"),
				Arguments.of(mode + "super_heat", "Super-Heat", "Superaquecimento"),
				Arguments.of(mode + "scatter", "Scatter", "Dispersão"),
				Arguments.of(mode + "explosive", "Explosive", "Explosivo"),
				Arguments.of("message.good-old-times.laser_mode", "Laser Mode: %s", "Modo do laser: %s"),
				Arguments.of("message.good-old-times.laser_angle_too_steep", "The mining laser cannot fire at such a steep angle",
						"O laser de mineração não dispara num ângulo tão inclinado"),
				Arguments.of("key.good-old-times.alt", "ALT Key", "Tecla ALT"),
				Arguments.of("key.good-old-times.boost", "Boost Key", "Tecla de Impulso"),
				Arguments.of("key.good-old-times.mode_switch", "Mode Switch Key", "Tecla de Troca de Modo"),
				Arguments.of("key.category.good-old-times.main", "Good Old Times", "Good Old Times"));
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static String name(String key, String lang) throws IOException {
		JsonElement value = read(LANG.resolve(lang + ".json")).get(key);
		return value == null ? null : value.getAsString();
	}

	@Test
	void laserHasFlatModelAndTexture() throws IOException {
		JsonObject model = read(ASSETS.resolve("items/mining_laser.json")).getAsJsonObject("model");
		assertEquals(NS + "item/mining_laser", model.get("model").getAsString());
		JsonObject flat = read(ASSETS.resolve("models/item/mining_laser.json"));
		assertEquals("minecraft:item/generated", flat.get("parent").getAsString());
		assertEquals(NS + "item/mining_laser", flat.getAsJsonObject("textures").get("layer0").getAsString());
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("item/mining_laser.png"));
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("entity/mining_laser.png"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void textIsNamedInBothLanguages(String key, String english, String portuguese) throws IOException {
		assertEquals(english, name(key, "en_us"), "en_us " + key);
		assertEquals(portuguese, name(key, "pt_br"), "pt_br " + key);
	}

	@Test
	void laserHasItsIdRow() throws IOException {
		List<String> rows = new ArrayList<>();
		boolean inside = false;
		for (String line : Files.readAllLines(IDS)) {
			if (line.startsWith("#")) {
				inside = line.equals("### IC2: laser");
			} else if (inside && line.startsWith("| `")) {
				rows.add(line);
			}
		}
		assertEquals(List.of("| `" + NS + "mining_laser` | item | `ic2` | ic2-electric-items |"), rows);
	}

	/**
	 * Redstone, two energy crystals; two advanced alloys and an advanced circuit; a gap and two
	 * advanced alloys. Electric shaped: the laser keeps the crystals' charge.
	 */
	@Test
	void recipeIsTheOriginalShape() throws IOException {
		JsonObject json = read(RECIPES.resolve("mining_laser.json"));
		assertEquals(NS + "electric_shaped", json.get("type").getAsString());
		assertEquals(List.of("Rcc", "AAC", " AA"), json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
		Map<String, String> key = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(entry -> key.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(Map.of("R", "#c:dusts/redstone", "c", NS + "energy_crystal", "A", NS + "advanced_alloy", "C", NS + "advanced_circuit"), key);
		JsonObject result = json.getAsJsonObject("result");
		assertNotNull(result);
		assertEquals(NS + "mining_laser", result.get("id").getAsString());
		assertFalse(result.has("count") && result.get("count").getAsInt() != 1, "count " + result.get("count"));
	}
}
