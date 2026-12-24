package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.CovalenceRepairRecipe;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the repair with covalence dust of Equivalent Exchange 2; the keys and the charge have none. */
final class Ee2PowerData {
	private Ee2PowerData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
	}

	/** The one recipe that stands for every row of the repair table. */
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
					SpecialRecipeBuilder.special(() -> CovalenceRepairRecipe.INSTANCE)
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id("ee2_covalence_repair")));
				}
			};
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 covalence repair";
		}
	}
}
