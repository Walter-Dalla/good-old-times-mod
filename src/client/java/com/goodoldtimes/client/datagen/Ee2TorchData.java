package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Stone;
import com.goodoldtimes.ee2.Ee2Torch;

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

/** Data of the interdiction torch of Equivalent Exchange 2: recipe, loot and models. */
final class Ee2TorchData {
	private Ee2TorchData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** The stone stays in the grid by its own crafting remainder. */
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
					shaped(RecipeCategory.DECORATIONS, Ee2Torch.INTERDICTION_TORCH_ITEM, 2).pattern("TDT").pattern("DPD").pattern("GGG")
							.define('T', Items.REDSTONE_TORCH)
							.define('D', Items.DIAMOND)
							.define('P', Ee2Stone.PHILOSOPHERS_STONE)
							.define('G', Items.GLOWSTONE_DUST)
							.unlockedBy("has_philosophers_stone", has(Ee2Stone.PHILOSOPHERS_STONE))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id("interdiction_torch")));
				}
			};
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 torch recipes";
		}
	}

	/** The torch on a wall drops the one item both share. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(Ee2Torch.INTERDICTION_TORCH);
			dropOther(Ee2Torch.INTERDICTION_WALL_TORCH, Ee2Torch.INTERDICTION_TORCH_ITEM);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 torch loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createNormalTorch(Ee2Torch.INTERDICTION_TORCH, Ee2Torch.INTERDICTION_WALL_TORCH);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 torch models";
		}
	}
}
