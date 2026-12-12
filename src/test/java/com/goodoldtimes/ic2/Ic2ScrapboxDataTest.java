package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Reads the scrap box's data as plain JSON (ic2-machines-40): its recipe, its loot table entry by
 * entry against the table of {@code industrialcraft-2-materiais.md} § Caixa de sucata (parsed from
 * the doc, so the two cannot drift) and the sum the doc states, and its model, texture and names.
 * No game class is loaded.
 */
class Ic2ScrapboxDataTest {
	private static final Path DOC = Path.of("docs/modpack/industrialcraft-2-materiais.md");
	private static final Path LOOT = Ic2MaterialCraftingDataTest.GENERATED.resolve("good-old-times/loot_table/gameplay/scrap_box.json");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Pattern ROW = Pattern.compile("^\\| `([a-z0-9_.-]+:[a-z0-9_/.-]+)` \\| (\\d+) \\|");
	private static final Pattern SUM = Pattern.compile("Soma dos pesos: \\*\\*(\\d+)\\*\\*");

	private record Entry(String item, int weight) {
	}

	/** The section of the doc from its heading to the next heading of the same level. */
	private static List<String> section() throws IOException {
		List<String> lines = Files.readAllLines(DOC);
		int start = lines.indexOf("## Caixa de sucata");
		assertTrue(start >= 0, "no § Caixa de sucata in " + DOC);
		int end = start + 1;
		while (end < lines.size() && !lines.get(end).startsWith("## ")) {
			end++;
		}
		return lines.subList(start, end);
	}

	private static List<Entry> documented() throws IOException {
		List<Entry> entries = new ArrayList<>();
		for (String line : section()) {
			Matcher row = ROW.matcher(line);
			if (row.find()) {
				entries.add(new Entry(row.group(1), Integer.parseInt(row.group(2))));
			}
		}
		return entries;
	}

	private static List<Entry> written() throws IOException {
		JsonObject table = Ic2MaterialCraftingDataTest.read(LOOT);
		assertEquals(1, table.getAsJsonArray("pools").size(), "pools");
		JsonObject pool = table.getAsJsonArray("pools").get(0).getAsJsonObject();
		JsonElement rolls = pool.get("rolls");
		assertTrue(rolls == null || rolls.getAsDouble() == 1.0, "rolls: " + rolls);
		List<Entry> entries = new ArrayList<>();
		for (JsonElement element : pool.getAsJsonArray("entries")) {
			JsonObject entry = element.getAsJsonObject();
			assertEquals("minecraft:item", entry.get("type").getAsString());
			assertTrue(!entry.has("functions") && !entry.has("conditions"), entry + " is not a plain item");
			entries.add(new Entry(entry.get("name").getAsString(), entry.has("weight") ? entry.get("weight").getAsInt() : 1));
		}
		return entries;
	}

	@Test
	void recipeIsNineScrap() throws IOException {
		Ic2MaterialCraftingDataTest.assertWritten(Ic2MaterialCraftingDataTest.shaped("scrap_box", "scrap_box", 1, "SSS/SSS/SSS", "S", "scrap"));
	}

	@Test
	void lootTableIsTheDocsTable() throws IOException {
		List<Entry> documented = documented();
		assertEquals(40, documented.size(), "rows in the doc");
		assertEquals(documented, written());
		assertEquals("minecraft:gift", Ic2MaterialCraftingDataTest.read(LOOT).get("type").getAsString());
	}

	@Test
	void theDocStatesTheSumOfTheWeights() throws IOException {
		int sum = written().stream().mapToInt(Entry::weight).sum();
		Integer stated = null;
		for (String line : section()) {
			Matcher match = SUM.matcher(line);
			if (match.find()) {
				stated = Integer.parseInt(match.group(1));
			}
		}
		assertEquals(sum, stated);
	}

	@Test
	void modelTextureAndNames() throws IOException {
		JsonObject model = Ic2MaterialCraftingDataTest.read(ASSETS.resolve("models/item/scrap_box.json"));
		assertEquals("minecraft:item/generated", model.get("parent").getAsString());
		assertEquals("good-old-times:item/scrap_box", model.getAsJsonObject("textures").get("layer0").getAsString());
		assertTrue(Files.isRegularFile(ASSETS.resolve("items/scrap_box.json")), "no item definition");
		assertTrue(Files.isRegularFile(Path.of("src/main/resources/assets/good-old-times/textures/item/scrap_box.png")), "no texture");
		assertEquals("Scrap Box", Ic2MaterialCraftingDataTest.read(LANG.resolve("en_us.json")).get("item.good-old-times.scrap_box").getAsString());
		assertEquals("Caixa de Sucata", Ic2MaterialCraftingDataTest.read(LANG.resolve("pt_br.json")).get("item.good-old-times.scrap_box").getAsString());
	}
}
