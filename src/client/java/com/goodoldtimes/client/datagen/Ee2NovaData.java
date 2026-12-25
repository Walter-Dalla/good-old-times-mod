package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Nova;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the novas of Equivalent Exchange 2: recipes, loot and models. */
final class Ee2NovaData {
	private Ee2NovaData() {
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
					two("nova_catalyst", Ee2Nova.NOVA_CATALYST_ITEM, Items.TNT, Ee2Materials.MOBIUS_FUEL);
					two("nova_cataclysm", Ee2Nova.NOVA_CATACLYSM_ITEM, Ee2Nova.NOVA_CATALYST_ITEM, Ee2Materials.AETERNALIS_FUEL);
				}

				private void two(String path, Item nova, Item explosive, Item fuel) {
					shapeless(RecipeCategory.REDSTONE, nova, 2).requires(explosive).requires(fuel)
							.unlockedBy("has_fuel", has(fuel))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(path)));
				}
			};
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 nova recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(Ee2Nova.NOVA_CATALYST);
			dropSelf(Ee2Nova.NOVA_CATACLYSM);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 nova loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialBlock(Ee2Nova.NOVA_CATALYST, TexturedModel.CUBE_BOTTOM_TOP);
			generators.createTrivialBlock(Ee2Nova.NOVA_CATACLYSM, TexturedModel.CUBE_BOTTOM_TOP);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 nova models";
		}
	}
}
