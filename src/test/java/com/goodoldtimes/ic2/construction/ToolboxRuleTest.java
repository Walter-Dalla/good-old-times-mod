package com.goodoldtimes.ic2.construction;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;

/** What fits in the toolbox and where its stacks go; the generated tags of the items that say so. */
class ToolboxRuleTest {
	private static final Path TAGS = Path.of("src/main/generated/data/good-old-times/tags/item");
	@Test
	void anItemThatSaysItselfDecides() {
		assertTrue(ToolboxRule.fits(true, true, 64, false));
		assertFalse(ToolboxRule.fits(true, false, 1, false));
		assertFalse(ToolboxRule.fits(true, false, 64, true));
	}

	@Test
	void otherwiseOneToAStackOrScaffoldOrPipe() {
		assertTrue(ToolboxRule.fits(false, false, 1, false));
		assertFalse(ToolboxRule.fits(false, false, 16, false));
		assertFalse(ToolboxRule.fits(false, true, 64, false));
		assertTrue(ToolboxRule.fits(false, false, 64, true));
	}

	@Test
	void packTakesTheFittingSlotsInOrderSkippingTheToolbox() {
		boolean[] fits = {true, false, true, true, false, false, true, false, true};
		assertEquals(List.of(0, 3, 6, 8), ToolboxRule.pack(fits, 2));
		assertEquals(List.of(0, 2, 3, 6, 8), ToolboxRule.pack(fits, -1));
		assertEquals(List.of(), ToolboxRule.pack(new boolean[9], 0));
	}

	@Test
	void packKeepsAtMostEight() {
		boolean[] fits = {true, true, true, true, true, true, true, true, true};
		assertEquals(List.of(0, 1, 2, 3, 4, 5, 6, 7), ToolboxRule.pack(fits, -1));
		assertEquals(List.of(0, 1, 2, 3, 5, 6, 7, 8), ToolboxRule.pack(fits, 4));
	}

	@Test
	void unpackFillsTheEmptySlotsFromTheLeftAndDropsTheRest() {
		boolean[] empty = {false, true, false, true, false, false, false, false, true};
		assertArrayEquals(new int[] {1, 3, 8, -1, -1}, ToolboxRule.unpack(empty, 5));
		assertArrayEquals(new int[] {1, 3}, ToolboxRule.unpack(empty, 2));
		assertArrayEquals(new int[] {-1}, ToolboxRule.unpack(new boolean[9], 1));
	}

	/** The lists of industrialcraft-2-espuma.md § Caixa de ferramentas. */
	@Test
	void boxableTagsHoldTheItemsThatSaySo() throws IOException {
		assertEquals(Set.of("re_battery", "single_use_battery", "dynamite", "sticky_dynamite", "fertilizer", "hydration_cell",
				"copper_cable", "uninsulated_copper_cable", "gold_cable", "insulated_gold_cable", "double_insulated_gold_cable",
				"hv_cable", "insulated_hv_cable", "double_insulated_hv_cable", "quad_insulated_hv_cable", "glass_fibre_cable",
				"ultra_low_current_cable", "eu_detector_cable", "eu_splitter_cable"), tag("boxable"));
		assertEquals(Set.of("toolbox", "fuel_can", "filled_fuel_can", "uranium_cell", "coolant_cell", "depleted_isotope_cell",
				"reactor_plating", "heat_disperser"), tag("not_boxable"));
	}

	/** The paths of a generated item tag's values, each checked to be in the mod's namespace. */
	private static Set<String> tag(String name) throws IOException {
		Set<String> paths = new HashSet<>();
		try (Reader reader = Files.newBufferedReader(TAGS.resolve(name + ".json"))) {
			JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("values").forEach(value -> {
				String id = value.getAsString();
				assertTrue(id.startsWith("good-old-times:"), id);
				paths.add(id.substring("good-old-times:".length()));
			});
		}
		return paths;
	}
}
