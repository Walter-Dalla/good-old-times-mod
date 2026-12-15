package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of RedPower 2's tweaks to the game's own recipes and blocks, added from {@link RedPowerData}. */
final class RedPowerTweaksData {
	private RedPowerTweaksData() {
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
					shaped(RecipeCategory.BUILDING_BLOCKS, Items.CHISELED_STONE_BRICKS, 4).pattern("BB").pattern("BB")
							.define('B', Items.STONE_BRICKS)
							.unlockedBy("has_stone_bricks", has(Items.STONE_BRICKS))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id("chiseled_stone_bricks_from_stone_bricks")));
				}
			};
		}

		@Override
		public String getName() {
			return "RedPower tweaks recipes";
		}
	}
}
