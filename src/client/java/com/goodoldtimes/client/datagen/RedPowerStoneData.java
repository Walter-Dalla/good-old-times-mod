package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.RedPowerStone;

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
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of RedPower stone: tags, recipes, loot and models of the plain blocks and items of {@link RedPowerStone}. */
final class RedPowerStoneData {
	private RedPowerStoneData() {
	}

	/** Queues into {@link CoreData}; called only from its static initializer, through {@link RedPowerData#worldgen}. */
	static void worldgen() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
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
					SimpleCookingRecipeBuilder.smelting(Ingredient.of(RedPowerStone.BASALT_COBBLESTONE_ITEM), RecipeCategory.MISC, CookingBookCategory.MISC,
									RedPowerStone.BASALT_ITEM, 0.1F, 200)
							.unlockedBy("has_basalt_cobblestone", has(RedPowerStone.BASALT_COBBLESTONE_ITEM))
							.save(output, key("basalt_from_smelting_basalt_cobblestone"));
					shaped(RecipeCategory.MISC, RedPowerStone.MARBLE_BRICK_ITEM, 4).pattern("MM").pattern("MM")
							.define('M', RedPowerStone.MARBLE_ITEM)
							.unlockedBy("has_marble", has(RedPowerStone.MARBLE_ITEM))
							.save(output, key("marble_brick"));
					shaped(RecipeCategory.MISC, RedPowerStone.BASALT_BRICK_ITEM, 4).pattern("BB").pattern("BB")
							.define('B', RedPowerStone.BASALT_ITEM)
							.unlockedBy("has_basalt", has(RedPowerStone.BASALT_ITEM))
							.save(output, key("basalt_brick"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower stone recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(RedPowerStone.MARBLE);
			add(RedPowerStone.BASALT, createSingleItemTableWithSilkTouch(RedPowerStone.BASALT, RedPowerStone.BASALT_COBBLESTONE_ITEM));
			dropSelf(RedPowerStone.MARBLE_BRICK);
			dropSelf(RedPowerStone.BASALT_COBBLESTONE);
			dropSelf(RedPowerStone.BASALT_BRICK);
		}

		@Override
		public String getName() {
			return "RedPower stone loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(RedPowerStone.MARBLE);
			generators.createTrivialCube(RedPowerStone.BASALT);
			generators.createTrivialCube(RedPowerStone.MARBLE_BRICK);
			generators.createTrivialCube(RedPowerStone.BASALT_COBBLESTONE);
			generators.createTrivialCube(RedPowerStone.BASALT_BRICK);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "RedPower stone models";
		}
	}
}
