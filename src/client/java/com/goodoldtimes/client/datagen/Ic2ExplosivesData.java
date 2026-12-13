package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.Ic2Explosives;
import com.goodoldtimes.ic2.Ic2Materials;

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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the IndustrialCraft 2 explosives area: models, loot and recipes; called from {@link Ic2Data#addProviders}. */
final class Ic2ExplosivesData {
	private Ic2ExplosivesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Recipes::new);
	}

	/** Each explosive is a cube with its own side, top and bottom, as the game's TNT. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialBlock(Ic2Explosives.INDUSTRIAL_TNT, TexturedModel.CUBE_BOTTOM_TOP);
			generators.createTrivialBlock(Ic2Explosives.NUKE_BLOCK, TexturedModel.CUBE_BOTTOM_TOP);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 explosive models";
		}
	}

	/**
	 * Each explosive drops itself when a player breaks it and the block does not prime instead
	 * (see {@code ExplosiveBlock#playerDestroy}); an explosion primes it and never drops it.
	 */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(Ic2Explosives.INDUSTRIAL_TNT);
			dropSelf(Ic2Explosives.NUKE_BLOCK);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 explosive loot";
		}
	}

	/** The recipes of {@code docs/modpack/industrialcraft-2-explosivos.md} § Receitas. */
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
					shaped(RecipeCategory.REDSTONE, Ic2Explosives.INDUSTRIAL_TNT_ITEM, 4).pattern("FFF").pattern("TTT").pattern("FFF")
							.define('F', Items.FLINT).define('T', Items.TNT)
							.unlockedBy("has_tnt", has(Items.TNT))
							.save(output, key("industrial_tnt"));
					shaped(RecipeCategory.REDSTONE, Ic2Explosives.INDUSTRIAL_TNT_ITEM, 4).pattern("FTF").pattern("FTF").pattern("FTF")
							.define('F', Items.FLINT).define('T', Items.TNT)
							.unlockedBy("has_tnt", has(Items.TNT))
							.save(output, key("industrial_tnt_columns"));
					shaped(RecipeCategory.REDSTONE, Ic2Explosives.NUKE_ITEM).pattern("GUG").pattern("UGU").pattern("GUG")
							.define('G', Items.GUNPOWDER).define('U', Ic2Materials.URANIUM_INGOT)
							.unlockedBy("has_uranium_ingot", has(Ic2Materials.URANIUM_INGOT))
							.save(output, key("nuke"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String path) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(path));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 explosive recipes";
		}
	}
}
