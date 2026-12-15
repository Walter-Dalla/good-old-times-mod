package com.goodoldtimes.client.datagen;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.forestry.CarpenterRecipe;
import com.goodoldtimes.forestry.ForestryBrewing;
import com.goodoldtimes.forestry.ForestryItems;
import com.goodoldtimes.forestry.ForestryRecipes;
import com.goodoldtimes.forestry.ForestryResources;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.MoistenerRecipe;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.material.Fluids;

/** Data of Forestry's carpenter, moistener and centrifuge. Called from {@link ForestryData}. */
final class ForestryWorkshopData {
	private ForestryWorkshopData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/** Each machine drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(ForestryWorkshop.CARPENTER);
			dropSelf(ForestryWorkshop.MOISTENER);
			dropSelf(ForestryWorkshop.CENTRIFUGE);
		}

		@Override
		public String getName() {
			return "Forestry workshop loot";
		}
	}

	/** Each machine's models, by {@link ForestryBottlingData#machineModels}. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			ForestryBottlingData.machineModels(generators, ForestryWorkshop.CARPENTER, ForestryWorkshop.CARPENTER_ID);
			ForestryBottlingData.machineModels(generators, ForestryWorkshop.MOISTENER, ForestryWorkshop.MOISTENER_ID);
			ForestryBottlingData.machineModels(generators, ForestryWorkshop.CENTRIFUGE, ForestryWorkshop.CENTRIFUGE_ID);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Forestry workshop models";
		}
	}

	/**
	 * On the crafting table, the carpenter and the centrifuge: glass at the top and bottom centre, a
	 * sturdy machine in the middle and ingots around, bronze for the first and copper for the other.
	 * The moistener is made of a fermenter, with glass on its four sides and copper gears in the corners.
	 * Then the recipes of the carpenter, all with water and none with a box, and of the moistener,
	 * each as {@code good-old-times:<recipe type>/<path of the result>}. The centrifuge has none yet.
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
					machine(ForestryWorkshop.CARPENTER_ITEM, ForestryWorkshop.CARPENTER_ID, CoreTags.BRONZE_INGOTS);
					machine(ForestryWorkshop.CENTRIFUGE_ITEM, ForestryWorkshop.CENTRIFUGE_ID, ConventionalItemTags.COPPER_INGOTS);
					shaped(RecipeCategory.MISC, ForestryWorkshop.MOISTENER_ITEM).pattern("X#X").pattern("#Y#").pattern("X#X")
							.define('#', Items.GLASS).define('X', ForestryData.COPPER_GEARS).define('Y', ForestryBrewing.FERMENTER_ITEM)
							.unlockedBy("has_fermenter", has(ForestryBrewing.FERMENTER_ITEM))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(ForestryWorkshop.MOISTENER_ID)));

					Ingredient logs = tag(ItemTags.LOGS);
					carpenter(10, 250, new ItemStackTemplate(ForestryRecipes.IMPREGNATED_STICK, 2), Map.of('#', logs), "#", "#");
					carpenter(5, 250, new ItemStackTemplate(ForestryRecipes.WOOD_PULP, 4), Map.of('#', logs), "#");
					carpenter(5, 250, new ItemStackTemplate(Items.PAPER), Map.of('#', Ingredient.of(ForestryRecipes.WOOD_PULP)), "#", "#");
					carpenter(5, 1000, new ItemStackTemplate(ForestryResources.BOG_EARTH_ITEM, 8), Map.of('#', Ingredient.of(Items.DIRT),
							'X', Ingredient.of(Items.SAND), 'Y', Ingredient.of(ForestryRecipes.MULCH)), "#X#", "XYX", "#X#");
					carpenter(75, 5000, new ItemStackTemplate(ForestryRecipes.HARDENED_MACHINE), Map.of('#', Ingredient.of(Items.DIAMOND),
							'Y', Ingredient.of(ForestryItems.STURDY_MACHINE)), "# #", " Y ", "# #");

					moistener(Items.WHEAT_SEEDS, Items.MYCELIUM, 5000);
					moistener(Items.COBBLESTONE, Items.MOSSY_COBBLESTONE, 20000);
					moistener(Items.STONE_BRICKS, Items.MOSSY_STONE_BRICKS, 20000);
				}

				private void machine(Item machine, String id, TagKey<Item> ingots) {
					shaped(RecipeCategory.MISC, machine).pattern("X#X").pattern("XYX").pattern("X#X")
							.define('#', Items.GLASS).define('X', ingots).define('Y', ForestryItems.STURDY_MACHINE)
							.unlockedBy("has_sturdy_machine", has(ForestryItems.STURDY_MACHINE))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id)));
				}

				private void carpenter(int time, int water, ItemStackTemplate result, Map<Character, Ingredient> key, String... pattern) {
					output.accept(machineKey(CarpenterRecipe.ID, result.item().value()), new CarpenterRecipe(time,
							Optional.of(new ForestryRecipes.FluidAmount(Fluids.WATER, water)), Optional.empty(),
							ShapedRecipePattern.of(key, pattern), result), null);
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
