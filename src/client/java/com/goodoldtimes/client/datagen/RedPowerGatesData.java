package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.RedPowerGates;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of RedPower gates: the recipes of the items of {@link RedPowerGates}. */
final class RedPowerGatesData {
	private RedPowerGatesData() {
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
	}

	static final class Recipes extends FabricRecipeProvider {
		Recipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					shaped(RecipeCategory.REDSTONE, RedPowerGates.REDPOWER_TIMER, 1).pattern("BWB").pattern("WPW").pattern("ACA")
							.define('B', modItem("stone_wafer"))
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('P', modItem("stone_pointer"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("redpower_timer"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.SEQUENCER, 1).pattern("BCB").pattern("CPC").pattern("BCB")
							.define('B', modItem("stone_wafer"))
							.define('C', modItem("stone_cathode"))
							.define('P', modItem("stone_pointer"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("sequencer"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.STATE_CELL, 1).pattern("BAC").pattern("WSP").pattern("BWB")
							.define('B', modItem("stone_wafer"))
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('P', modItem("stone_pointer"))
							.define('S', modItem("silicon_chip"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("state_cell"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.RS_LATCH, 1).pattern("WWA").pattern("CBC").pattern("AWW")
							.define('B', modItem("stone_wafer"))
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("rs_latch"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.NOR_GATE, 1).pattern("BAB").pattern("WCW").pattern("BWB")
							.define('B', modItem("stone_wafer"))
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("nor_gate"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.REDPOWER_OR_GATE, 1).pattern("BCB").pattern("WCW").pattern("BWB")
							.define('B', modItem("stone_wafer"))
							.define('C', modItem("stone_cathode"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("redpower_or_gate"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.NAND_GATE, 1).pattern("AAA").pattern("CCC").pattern("BWB")
							.define('B', modItem("stone_wafer"))
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("nand_gate"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.REDPOWER_AND_GATE, 1).pattern("ACA").pattern("CCC").pattern("BWB")
							.define('B', modItem("stone_wafer"))
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("redpower_and_gate"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.XNOR_GATE, 1).pattern("ACA").pattern("CAC").pattern("WCW")
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_anode", has(modItem("stone_anode")))
							.save(output, key("xnor_gate"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.XOR_GATE, 1).pattern("AWA").pattern("CAC").pattern("WCW")
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_anode", has(modItem("stone_anode")))
							.save(output, key("xor_gate"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.PULSE_FORMER, 1).pattern("ACA").pattern("CAC").pattern("WWB")
							.define('B', modItem("stone_wafer"))
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("pulse_former"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.TOGGLE_LATCH, 1).pattern("BCB").pattern("WLW").pattern("BCB")
							.define('B', modItem("stone_wafer"))
							.define('C', modItem("stone_cathode"))
							.define('L', Items.LEVER)
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("toggle_latch"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.NOT_GATE, 1).pattern("BAB").pattern("ACA").pattern("BWB")
							.define('B', modItem("stone_wafer"))
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("not_gate"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.BUFFER_GATE, 1).pattern("ACA").pattern("WCW").pattern("BWB")
							.define('B', modItem("stone_wafer"))
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("buffer_gate"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.MULTIPLEXER, 1).pattern("ACA").pattern("CBC").pattern("ACW")
							.define('B', modItem("stone_wafer"))
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("multiplexer"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.REDPOWER_REPEATER, 1).pattern("BCW").pattern("BAW").pattern("BWC")
							.define('B', modItem("stone_wafer"))
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("redpower_repeater"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.SYNCHRONIZER, 1).pattern("WCW").pattern("SAS").pattern("WWW")
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('S', modItem("silicon_chip"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_anode", has(modItem("stone_anode")))
							.save(output, key("synchronizer"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.RANDOMIZER, 1).pattern("BSB").pattern("WWW").pattern("SWS")
							.define('B', modItem("stone_wafer"))
							.define('S', modItem("tainted_silicon_chip"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("randomizer"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.TRANSPARENT_LATCH, 1).pattern("ACW").pattern("CCC").pattern("CWB")
							.define('B', modItem("stone_wafer"))
							.define('A', modItem("stone_anode"))
							.define('C', modItem("stone_cathode"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("transparent_latch"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.LIGHT_SENSOR, 1).pattern("BWB").pattern("BSB").pattern("BBB")
							.define('B', modItem("stone_wafer"))
							.define('S', modItem("blue_doped_wafer"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("light_sensor"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.NULL_CELL, 1).pattern("BRB").pattern("RRR").pattern("BRB")
							.define('B', modItem("stone_wafer"))
							.define('R', modItem("stone_redwire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("null_cell"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.INVERT_CELL, 1).pattern("BRB").pattern("RPR").pattern("BRB")
							.define('B', modItem("stone_wafer"))
							.define('P', modItem("plate_assembly"))
							.define('R', modItem("stone_redwire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("invert_cell"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.NON_INVERT_CELL, 1).pattern("BRB").pattern("RPR").pattern("BRC")
							.define('B', modItem("stone_wafer"))
							.define('C', modItem("stone_cathode"))
							.define('P', modItem("plate_assembly"))
							.define('R', modItem("stone_redwire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("non_invert_cell"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.REDPOWER_COUNTER, 1).pattern("BWB").pattern("CPC").pattern("BWB")
							.define('B', modItem("stone_wafer"))
							.define('C', modItem("stone_cathode"))
							.define('P', modItem("stone_pointer"))
							.define('W', modItem("stone_wire"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("redpower_counter"));
					shaped(RecipeCategory.REDSTONE, RedPowerGates.BUS_TRANSCEIVER, 1).pattern("CCC").pattern("WBW").pattern("CCC")
							.define('B', modItem("stone_wafer"))
							.define('C', modItem("stone_bundle"))
							.define('W', modItem("red_doped_wafer"))
							.unlockedBy("has_stone_wafer", has(modItem("stone_wafer")))
							.save(output, key("bus_transceiver"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower gates recipes";
		}
	}
}
