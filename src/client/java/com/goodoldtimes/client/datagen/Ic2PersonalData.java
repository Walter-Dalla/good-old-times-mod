package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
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
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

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
	 * ingots make sixteen coins, nine coins make one ingot back.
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

	/** The safe drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(Ic2Personal.PERSONAL_SAFE);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 personal loot";
		}
	}

	/**
	 * The safe as an orientable cube ({@code block/personal_safe_front} on the front,
	 * {@code _side} around, {@code _top} on top and bottom), turned to its horizontal
	 * {@code facing}; it has no working look. The coin as a flat item.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier safe = ModelTemplates.CUBE_ORIENTABLE.create(Ic2Personal.PERSONAL_SAFE,
					TextureMapping.orientableCube(Ic2Personal.PERSONAL_SAFE), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(Ic2Personal.PERSONAL_SAFE, BlockModelGenerators.plainVariant(safe))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(Ic2Personal.PERSONAL_SAFE, safe);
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
