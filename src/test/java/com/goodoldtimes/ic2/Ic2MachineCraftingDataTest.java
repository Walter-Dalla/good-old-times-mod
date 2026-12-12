package com.goodoldtimes.ic2;

import static com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.shaped;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.Crafting;

/**
 * Reads the crafting recipes of the machines, generators and upgrades (ic2-machines-38) as plain
 * JSON: each is written with its shape, key and count, no other crafting recipe makes those
 * results, and the fuel generator, the energy storage upgrade and the mass fabricator have none. No game
 * class is loaded.
 */
class Ic2MachineCraftingDataTest {
	static Stream<Crafting> table() {
		return Stream.of(
				shaped("iron_furnace", "iron_furnace", 1, "III/I I/III", "I", "#c:ingots/iron"),
				shaped("iron_furnace_from_furnace", "iron_furnace", 1, " I /I I/IFI", "I", "#c:ingots/iron", "F", "#c:player_workstations/furnaces"),
				shaped("electric_furnace", "electric_furnace", 1, " C /RFR", "C", "electronic_circuit", "R", "#c:dusts/redstone", "F", "iron_furnace"),
				shaped("macerator", "macerator", 1, "FFF/SMS/ C ",
						"F", "minecraft:flint", "S", "#c:cobblestones/normal", "M", "machine_block", "C", "electronic_circuit"),
				shaped("extractor", "extractor", 1, "TMT/TCT", "T", "treetap", "M", "machine_block", "C", "electronic_circuit"),
				shaped("compressor", "compressor", 1, "S S/SMS/SCS", "S", "minecraft:stone", "M", "machine_block", "C", "electronic_circuit"),
				shaped("recycler", "recycler", 1, " G /DMD/IDI",
						"G", "#c:dusts/glowstone", "D", "minecraft:dirt", "M", "compressor", "I", "#c:ingots/refined_iron"),
				shaped("geothermal_generator", "geothermal_generator", 1, "gCg/gCg/IGI",
						"g", "#c:glass_blocks/colorless", "C", "empty_cell", "I", "#c:ingots/refined_iron", "G", "ic2_generator"),
				shaped("water_mill", "water_mill", 2, "SPS/PGP/SPS", "S", "#c:rods/wooden", "P", "#minecraft:planks", "G", "ic2_generator"),
				shaped("ic2_solar_panel", "ic2_solar_panel", 1, "CgC/gCg/cGc",
						"C", "#c:dusts/coal", "g", "#c:glass_blocks/colorless", "c", "electronic_circuit", "G", "ic2_generator"),
				shaped("wind_mill", "wind_mill", 1, "I I/ G /I I", "I", "#c:ingots/iron", "G", "ic2_generator"),
				shaped("overclocker_upgrade", "overclocker_upgrade", 1, "CCC/WEW", "C", "coolant_cell", "W", "copper_cable", "E", "electronic_circuit"),
				shaped("transformer_upgrade", "transformer_upgrade", 1, "GGG/WTW/GEG",
						"G", "#c:glass_blocks/colorless", "W", "double_insulated_gold_cable", "T", "mv_transformer", "E", "electronic_circuit"));
	}

	@ParameterizedTest
	@MethodSource("table")
	void recipeIsWrittenAsTheTableSays(Crafting expected) throws IOException {
		Ic2MaterialCraftingDataTest.assertWritten(expected);
	}

	@Test
	void noOtherCraftingRecipeMakesTheseResults() throws IOException {
		Set<String> results = new TreeSet<>();
		Set<String> files = new TreeSet<>();
		table().forEach(row -> {
			results.add(row.result());
			files.add(row.file());
		});
		assertEquals(files, Ic2MaterialCraftingDataTest.craftingRecipesMaking(results));
	}

	/** The fuel generator and the energy storage upgrade take the RE battery, the mass fabricator the lapotron crystal. */
	@Test
	void theBatteryRecipesWait() throws IOException {
		Set<String> waiting = Set.of("good-old-times:ic2_generator", "good-old-times:energy_storage_upgrade", "good-old-times:mass_fabricator");
		assertEquals(Set.of(), Ic2MaterialCraftingDataTest.craftingRecipesMaking(waiting));
	}
}
