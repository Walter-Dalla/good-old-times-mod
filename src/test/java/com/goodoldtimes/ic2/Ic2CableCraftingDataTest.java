package com.goodoldtimes.ic2;

import static com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.shaped;
import static com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.shapeless;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.Crafting;

/**
 * Reads the cable and transformer recipes that ic2-energy left waiting (ic2-machines-37), as
 * plain JSON: each is written with its shape, key and count, and the BatBox, MFE, MFSU and HV
 * transformer still have none (they wait for the RE battery and the crystals). No game class is loaded.
 */
class Ic2CableCraftingDataTest {
	static Stream<Crafting> table() {
		return Stream.of(
				shaped("copper_cable", "copper_cable", 6, "RRR/CCC/RRR", "R", "rubber", "C", "#c:ingots/copper"),
				shaped("copper_cable_alt", "copper_cable", 6, "RCR/RCR/RCR", "R", "rubber", "C", "#c:ingots/copper"),
				shaped("insulated_gold_cable", "insulated_gold_cable", 4, " R /RIR/ R ", "R", "rubber", "I", "#c:ingots/gold"),
				shaped("hv_cable", "hv_cable", 12, "III", "I", "#c:ingots/refined_iron"),
				shaped("insulated_hv_cable", "insulated_hv_cable", 4, " R /RIR/ R ", "R", "rubber", "I", "#c:ingots/refined_iron"),
				shaped("glass_fibre_cable_from_silver_ingot", "glass_fibre_cable", 6, "GGG/SDS/GGG",
						"G", "#c:glass_blocks/colorless", "S", "#c:ingots/silver", "D", "#c:gems/diamond"),
				shaped("eu_detector_cable", "eu_detector_cable", 1, " C /RIR/ R ",
						"C", "electronic_circuit", "R", "#c:dusts/redstone", "I", "quad_insulated_hv_cable"),
				shaped("eu_splitter_cable", "eu_splitter_cable", 1, " R /ILI/ R ",
						"R", "#c:dusts/redstone", "I", "quad_insulated_hv_cable", "L", "minecraft:lever"),
				shapeless("copper_cable_from_uninsulated_copper_cable", "copper_cable", 1, "uninsulated_copper_cable", "rubber"),
				shapeless("insulated_gold_cable_from_gold_cable", "insulated_gold_cable", 1, "gold_cable", "rubber"),
				shapeless("double_insulated_gold_cable", "double_insulated_gold_cable", 1, "insulated_gold_cable", "rubber"),
				shapeless("double_insulated_gold_cable_from_gold_cable", "double_insulated_gold_cable", 1, "gold_cable", "rubber", "rubber"),
				shapeless("insulated_hv_cable_from_hv_cable", "insulated_hv_cable", 1, "hv_cable", "rubber"),
				shapeless("double_insulated_hv_cable", "double_insulated_hv_cable", 1, "insulated_hv_cable", "rubber"),
				shapeless("double_insulated_hv_cable_from_hv_cable", "double_insulated_hv_cable", 1, "hv_cable", "rubber", "rubber"),
				shapeless("quad_insulated_hv_cable", "quad_insulated_hv_cable", 1, "double_insulated_hv_cable", "rubber"),
				shapeless("quad_insulated_hv_cable_from_insulated_hv_cable", "quad_insulated_hv_cable", 1, "insulated_hv_cable", "rubber", "rubber"),
				shapeless("quad_insulated_hv_cable_from_hv_cable", "quad_insulated_hv_cable", 1, "hv_cable", "rubber", "rubber", "rubber"),
				shaped("lv_transformer", "lv_transformer", 1, "PCP/ccc/PCP", "P", "#minecraft:planks", "C", "copper_cable", "c", "#c:ingots/copper"),
				shaped("mv_transformer", "mv_transformer", 1, " C / M / C ", "C", "copper_cable", "M", "machine_block"));
	}

	@ParameterizedTest
	@MethodSource("table")
	void recipeIsWrittenAsTheTableSays(Crafting expected) throws IOException {
		Ic2MaterialCraftingDataTest.assertWritten(expected);
	}

	@Test
	void theBlocksWaitingForBatteriesAndCrystalsHaveNoRecipe() throws IOException {
		Set<String> waiting = Set.of("good-old-times:batbox", "good-old-times:mfe", "good-old-times:mfsu", "good-old-times:hv_transformer");
		assertEquals(Set.of(), Ic2MaterialCraftingDataTest.craftingRecipesMaking(waiting));
	}
}
