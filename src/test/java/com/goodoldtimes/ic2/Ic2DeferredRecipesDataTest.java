package com.goodoldtimes.ic2;

import static com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.shaped;

import java.io.IOException;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.Crafting;

/**
 * Reads, as plain JSON, the crafting recipes that waited for the RE battery and the crystals: the
 * storage blocks and the HV transformer ({@code industrialcraft-2.md} § Receitas), the fuel
 * generator, the energy storage upgrade and the mass fabricator ({@code industrialcraft-2-materiais.md}
 * § Máquinas, geradores e melhorias). Each is written with its shape, key and count. The tests that
 * check no other recipe makes a result of their area take these rows through {@link #storage()} and
 * {@link #machines()}. No game class is loaded.
 */
class Ic2DeferredRecipesDataTest {
	/** The storage blocks and the HV transformer: blocks of the EU network. */
	static Stream<Crafting> storage() {
		return Stream.of(
				shaped("batbox", "batbox", 1, "PCP/BBB/PPP", "P", "#minecraft:planks", "C", "copper_cable", "B", "re_battery"),
				shaped("mfe", "mfe", 1, "cCc/CMC/cCc", "c", "copper_cable", "C", "energy_crystal", "M", "machine_block"),
				shaped("mfsu", "mfsu", 1, "LCL/LML/LAL", "L", "lapotron_crystal", "C", "advanced_circuit", "M", "mfe", "A", "advanced_machine_block"),
				shaped("hv_transformer", "hv_transformer", 1, " c /CED/ c ",
						"c", "copper_cable", "C", "electronic_circuit", "E", "mv_transformer", "D", "energy_crystal"));
	}

	/** The fuel generator, the energy storage upgrade and the mass fabricator. */
	static Stream<Crafting> machines() {
		return Stream.of(
				shaped("ic2_generator", "ic2_generator", 1, "B/M/F", "B", "re_battery", "M", "machine_block", "F", "#c:player_workstations/furnaces"),
				shaped("ic2_generator_alt", "ic2_generator", 1, " B /III/ F ", "B", "re_battery", "I", "#c:ingots/refined_iron", "F", "iron_furnace"),
				shaped("energy_storage_upgrade", "energy_storage_upgrade", 1, "www/WBW/wEw",
						"w", "#minecraft:planks", "W", "copper_cable", "B", "re_battery", "E", "electronic_circuit"),
				shaped("mass_fabricator", "mass_fabricator", 1, "GCG/ALA/GCG",
						"G", "#c:dusts/glowstone", "C", "advanced_circuit", "A", "advanced_machine_block", "L", "lapotron_crystal"));
	}

	static Stream<Crafting> table() {
		return Stream.concat(storage(), machines());
	}

	@ParameterizedTest
	@MethodSource("table")
	void recipeIsWrittenAsTheTableSays(Crafting expected) throws IOException {
		Ic2MaterialCraftingDataTest.assertWritten(expected);
	}
}
