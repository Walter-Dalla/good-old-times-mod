package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.advancedmachines.AdvancedKind;
import com.goodoldtimes.advancedmachines.AdvancedMachines;
import com.goodoldtimes.client.datagen.Ic2MachinesData.Faces;
import com.goodoldtimes.ic2.Ic2Machines;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.machine.MachineKind;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

/**
 * Data of Advanced Machines: what the three machines drop (the advanced machine casing; the
 * content spills as any container's), their block states and models in the form of
 * {@link Ic2MachinesData.Models#facingMachine}, the refined iron dust's flat item model, and the
 * recipes of 4.1 (the three machines at the crafting table, the dust back to refined iron). The
 * mining tags come from the annotation of {@code CoreBlocks.register}.
 */
final class AdvancedMachinesData {
	private AdvancedMachinesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/** Mined, each machine drops an advanced machine casing; the wrench takes it out whole. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (AdvancedKind kind : AdvancedKind.values()) {
				dropOther(AdvancedMachines.block(kind), Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM);
			}
		}

		@Override
		public String getName() {
			return "Advanced Machines loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (AdvancedKind kind : AdvancedKind.values()) {
				Faces working = switch (kind) {
					case ROTARY_MACERATOR -> Faces.LIT_TOP;
					case SINGULARITY_COMPRESSOR -> Faces.LIT_FRONT;
					case CENTRIFUGE_EXTRACTOR -> Faces.LIT_AROUND;
				};
				Ic2MachinesData.Models.facingMachine(generators, AdvancedMachines.block(kind), MachineBlock.ACTIVE, Faces.IDLE, working);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(AdvancedMachines.REFINED_IRON_DUST, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Advanced Machines models";
		}
	}

	/**
	 * As 4.1 registered them: each machine from its IC2 machine in an advanced machine casing, ringed
	 * by refined iron, obsidian or electrolyzed water cells, saved under the machine's id; the refined
	 * iron dust smelts back to refined iron as the other dusts of {@link Ic2MaterialsData.Recipes}
	 * (furnace 200 ticks, blast furnace 100 ticks, no experience).
	 */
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
					machine(AdvancedKind.ROTARY_MACERATOR, MachineKind.MACERATOR)
							.define('R', Ic2MaterialsData.REFINED_IRON_INGOTS)
							.save(output, key(AdvancedMachines.item(AdvancedKind.ROTARY_MACERATOR)));
					machine(AdvancedKind.SINGULARITY_COMPRESSOR, MachineKind.COMPRESSOR)
							.define('R', Items.OBSIDIAN)
							.save(output, key(AdvancedMachines.item(AdvancedKind.SINGULARITY_COMPRESSOR)));
					machine(AdvancedKind.CENTRIFUGE_EXTRACTOR, MachineKind.EXTRACTOR)
							.define('R', Ic2Materials.ELECTROLYZED_WATER_CELL)
							.save(output, key(AdvancedMachines.item(AdvancedKind.CENTRIFUGE_EXTRACTOR)));
					Item dust = AdvancedMachines.REFINED_IRON_DUST;
					Item ingot = Ic2Materials.REFINED_IRON_INGOT;
					SimpleCookingRecipeBuilder.smelting(Ingredient.of(dust), RecipeCategory.MISC, CookingBookCategory.MISC, ingot, 0.0F, 200)
							.unlockedBy("has_" + path(dust), has(dust))
							.save(output, cookingKey(ingot, "smelting", dust));
					SimpleCookingRecipeBuilder.blasting(Ingredient.of(dust), RecipeCategory.MISC, CookingBookCategory.MISC, ingot, 0.0F, 100)
							.unlockedBy("has_" + path(dust), has(dust))
							.save(output, cookingKey(ingot, "blasting", dust));
				}

				/** {@code RRR / RMR / RAR}, A the advanced machine casing, M the IC2 machine; R is defined by the caller. */
				private ShapedRecipeBuilder machine(AdvancedKind kind, MachineKind base) {
					return shaped(RecipeCategory.MISC, AdvancedMachines.item(kind)).pattern("RRR").pattern("RMR").pattern("RAR")
							.define('M', Ic2Machines.electricItem(base))
							.define('A', Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM)
							.unlockedBy("has_advanced_machine_block", has(Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM));
				}
			};
		}

		/** Saved under the result's id. */
		private static ResourceKey<Recipe<?>> key(ItemLike result) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(path(result.asItem())));
		}

		/** {@code good-old-times:<result>_from_<method>_<input>}, the form of the other dusts. */
		private static ResourceKey<Recipe<?>> cookingKey(Item result, String method, Item input) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(path(result) + "_from_" + method + "_" + path(input)));
		}

		private static String path(Item item) {
			return BuiltInRegistries.ITEM.getKey(item).getPath();
		}

		@Override
		public String getName() {
			return "Advanced Machines recipes";
		}
	}
}
