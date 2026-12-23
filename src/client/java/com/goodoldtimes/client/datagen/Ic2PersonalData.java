package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.datagen.Ic2MachinesData.Faces;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Personal;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/**
 * Data of the IndustrialCraft 2 personal area ({@code docs/modpack/industrialcraft-2-pessoais.md}):
 * recipes, loot and models.
 */
final class Ic2PersonalData {
	private Ic2PersonalData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/**
	 * The personal safe and the coin as 1.95b made them (the pack crafts coins): four refined iron
	 * ingots make sixteen coins, nine coins make one ingot back. The trade-o-mat: three redstone
	 * over a chest, a machine block and a chest.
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
					shaped(RecipeCategory.DECORATIONS, Ic2Personal.PERSONAL_SAFE_ITEM)
							.pattern("c").pattern("M").pattern("C")
							.define('c', Ic2Materials.ELECTRONIC_CIRCUIT)
							.define('M', Ic2Materials.MACHINE_BLOCK_ITEM)
							.define('C', Items.CHEST)
							.unlockedBy("has_machine_block", has(Ic2Materials.MACHINE_BLOCK_ITEM))
							.save(output, key("personal_safe"));
					shaped(RecipeCategory.MISC, Ic2Personal.COIN, 16)
							.pattern("II").pattern("II")
							.define('I', Ic2MaterialsData.REFINED_IRON_INGOTS)
							.unlockedBy("has_refined_iron_ingot", has(Ic2MaterialsData.REFINED_IRON_INGOTS))
							.save(output, key("coin"));
					shaped(RecipeCategory.MISC, Ic2Materials.REFINED_IRON_INGOT)
							.pattern("III").pattern("III").pattern("III")
							.define('I', Ic2Personal.COIN)
							.unlockedBy("has_coin", has(Ic2Personal.COIN))
							.save(output, key("refined_iron_ingot_from_coin"));
						shaped(RecipeCategory.DECORATIONS, Ic2Personal.TRADE_O_MAT_ITEM)
								.pattern("RRR").pattern("CMC")
								.define('R', Items.REDSTONE)
								.define('C', Items.CHEST)
								.define('M', Ic2Materials.MACHINE_BLOCK_ITEM)
								.unlockedBy("has_machine_block", has(Ic2Materials.MACHINE_BLOCK_ITEM))
								.save(output, key("trade_o_mat"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 personal recipes";
		}
	}

	/** The safe and the trade-o-mat drop themselves. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(Ic2Personal.PERSONAL_SAFE);
			dropSelf(Ic2Personal.TRADE_O_MAT);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 personal loot";
		}
	}

	/**
	 * The safe and the trade-o-mat as cubes with the faces of an idle machine ({@link Faces#IDLE}),
	 * turned to their horizontal {@code facing} while the pictures on top and bottom stay put;
	 * neither has a working look. The coin as a flat item.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			facingCube(generators, Ic2Personal.PERSONAL_SAFE);
			facingCube(generators, Ic2Personal.TRADE_O_MAT);
		}

		private static void facingCube(BlockModelGenerators generators, Block block) {
			Identifier model = ModelTemplates.CUBE.create(block, Faces.IDLE.textures(block), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING)
					.with(BlockModelGenerators.UV_LOCK));
			generators.registerSimpleItemModel(block, model);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ic2Personal.COIN, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 personal models";
		}
	}
}
