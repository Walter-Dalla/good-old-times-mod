package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.MoistenerRecipe;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of Forestry's carpenter, moistener and centrifuge. Called from {@link ForestryData}. */
final class ForestryWorkshopData {
	private ForestryWorkshopData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
	}

	/** The moistener's recipes, each as {@code good-old-times:<recipe type>/<path of the result>}. */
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
					moistener(Items.WHEAT_SEEDS, Items.MYCELIUM, 5000);
					moistener(Items.COBBLESTONE, Items.MOSSY_COBBLESTONE, 20000);
					moistener(Items.STONE_BRICKS, Items.MOSSY_STONE_BRICKS, 20000);
				}

				private void moistener(Item resource, Item result, int time) {
					output.accept(machineKey(MoistenerRecipe.ID, result),
							new MoistenerRecipe(Ingredient.of(resource), new ItemStackTemplate(result), time), null);
				}
			};
		}

		private static ResourceKey<Recipe<?>> machineKey(Identifier type, Item result) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(type.getPath() + "/" + BuiltInRegistries.ITEM.getKey(result).getPath()));
		}

		@Override
		public String getName() {
			return "Forestry workshop recipes";
		}
	}
}
