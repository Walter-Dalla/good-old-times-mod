package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryApiary;
import com.goodoldtimes.forestry.ForestryItems;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of Forestry's apiary. Called from {@link ForestryData#addProviders}. */
final class ForestryApiaryData {
	private ForestryApiaryData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/** The apiary drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(ForestryApiary.APIARY);
		}

		@Override
		public String getName() {
			return "Forestry apiary loot";
		}
	}

	/** The apiary's models, by {@link ForestryBottlingData#machineModels}. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			ForestryBottlingData.machineModels(generators, ForestryApiary.APIARY, ForestryApiary.APIARY_ID);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Forestry apiary models";
		}
	}

	/** A sturdy machine in the middle, glass on its four sides and tin gears in the corners. */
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
					shaped(RecipeCategory.MISC, ForestryApiary.APIARY_ITEM).pattern("X#X").pattern("#Y#").pattern("X#X")
							.define('#', Items.GLASS).define('X', ForestryData.TIN_GEARS).define('Y', ForestryItems.STURDY_MACHINE)
							.unlockedBy("has_sturdy_machine", has(ForestryItems.STURDY_MACHINE))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(ForestryApiary.APIARY_ID)));
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry apiary recipes";
		}
	}
}
