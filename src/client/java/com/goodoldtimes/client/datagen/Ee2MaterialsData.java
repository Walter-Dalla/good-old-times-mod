package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Materials;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of Equivalent Exchange 2 materials: tags, recipes, loot and models of the plain blocks and items of {@link Ee2Materials}. */
final class Ee2MaterialsData {
	private Ee2MaterialsData() {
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
					shapeless(RecipeCategory.MISC, Ee2Materials.LOW_COVALENCE_DUST, 40)
							.requires(Items.COBBLESTONE)
							.requires(Items.COBBLESTONE)
							.requires(Items.COBBLESTONE)
							.requires(Items.COBBLESTONE)
							.requires(Items.COBBLESTONE)
							.requires(Items.COBBLESTONE)
							.requires(Items.COBBLESTONE)
							.requires(Items.COBBLESTONE)
							.requires(Items.CHARCOAL)
							.unlockedBy("has_cobblestone", has(Items.COBBLESTONE))
							.save(output, key("low_covalence_dust"));
					shapeless(RecipeCategory.MISC, Ee2Materials.MEDIUM_COVALENCE_DUST, 40)
							.requires(Items.IRON_INGOT)
							.requires(Items.REDSTONE)
							.unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
							.save(output, key("medium_covalence_dust"));
					shapeless(RecipeCategory.MISC, Ee2Materials.HIGH_COVALENCE_DUST, 40)
							.requires(Items.DIAMOND)
							.requires(Items.COAL)
							.unlockedBy("has_diamond", has(Items.DIAMOND))
							.save(output, key("high_covalence_dust"));
					shaped(RecipeCategory.MISC, Ee2Materials.DARK_MATTER, 1).pattern("FFF").pattern("FDF").pattern("FFF")
							.define('F', Ee2Materials.AETERNALIS_FUEL)
							.define('D', Items.DIAMOND_BLOCK)
							.unlockedBy("has_aeternalis_fuel", has(Ee2Materials.AETERNALIS_FUEL))
							.save(output, key("dark_matter"));
					shaped(RecipeCategory.MISC, Ee2Materials.RED_MATTER, 1).pattern("FFF").pattern("DDD").pattern("FFF")
							.define('F', Ee2Materials.AETERNALIS_FUEL)
							.define('D', Ee2Materials.DARK_MATTER)
							.unlockedBy("has_aeternalis_fuel", has(Ee2Materials.AETERNALIS_FUEL))
							.save(output, key("red_matter"));
					shaped(RecipeCategory.BUILDING_BLOCKS, Ee2Materials.DARK_MATTER_BLOCK_ITEM, 4).pattern("DD").pattern("DD")
							.define('D', Ee2Materials.DARK_MATTER)
							.unlockedBy("has_dark_matter", has(Ee2Materials.DARK_MATTER))
							.save(output, key("dark_matter_block"));
					shaped(RecipeCategory.BUILDING_BLOCKS, Ee2Materials.RED_MATTER_BLOCK_ITEM, 4).pattern("DD").pattern("DD")
							.define('D', Ee2Materials.RED_MATTER)
							.unlockedBy("has_red_matter", has(Ee2Materials.RED_MATTER))
							.save(output, key("red_matter_block"));
					shaped(RecipeCategory.MISC, Ee2Materials.IRON_BAND, 1).pattern("III").pattern("ILI").pattern("III")
							.define('I', Items.IRON_INGOT)
							.define('L', Items.LAVA_BUCKET)
							.unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
							.save(output, key("iron_band"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 materials recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(Ee2Materials.DARK_MATTER_BLOCK);
			dropSelf(Ee2Materials.RED_MATTER_BLOCK);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 materials loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(Ee2Materials.DARK_MATTER_BLOCK);
			generators.createTrivialCube(Ee2Materials.RED_MATTER_BLOCK);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ee2Materials.LOW_COVALENCE_DUST, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Materials.MEDIUM_COVALENCE_DUST, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Materials.HIGH_COVALENCE_DUST, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Materials.ALCHEMICAL_COAL, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Materials.MOBIUS_FUEL, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Materials.AETERNALIS_FUEL, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Materials.DARK_MATTER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Materials.RED_MATTER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Materials.IRON_BAND, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 materials models";
		}
	}
}
