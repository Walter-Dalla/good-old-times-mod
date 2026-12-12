package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.Ic2Materials;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/**
 * Data of the IndustrialCraft 2 plain materials: the common tags of the dusts and ingots, the
 * furnace recipes that turn dusts into ingots (and iron into refined iron), the flat item models,
 * and the cubes and loot of the two machine casings.
 */
final class Ic2MaterialsData {
	private static final TagKey<Item> COAL_DUSTS = item("dusts/coal");
	private static final TagKey<Item> IRON_DUSTS = item("dusts/iron");
	private static final TagKey<Item> GOLD_DUSTS = item("dusts/gold");
	private static final TagKey<Item> COPPER_DUSTS = item("dusts/copper");
	private static final TagKey<Item> TIN_DUSTS = item("dusts/tin");
	private static final TagKey<Item> BRONZE_DUSTS = item("dusts/bronze");
	private static final TagKey<Item> SILVER_DUSTS = item("dusts/silver");
	private static final TagKey<Item> CLAY_DUSTS = item("dusts/clay");
	private static final TagKey<Item> REFINED_IRON_INGOTS = item("ingots/refined_iron");
	private static final TagKey<Item> URANIUM_INGOTS = item("ingots/uranium");

	private Ic2MaterialsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(COAL_DUSTS, Ic2Materials.COAL_DUST);
		CoreData.itemTag(IRON_DUSTS, Ic2Materials.IRON_DUST);
		CoreData.itemTag(GOLD_DUSTS, Ic2Materials.GOLD_DUST);
		CoreData.itemTag(COPPER_DUSTS, Ic2Materials.COPPER_DUST);
		CoreData.itemTag(TIN_DUSTS, Ic2Materials.TIN_DUST);
		CoreData.itemTag(BRONZE_DUSTS, Ic2Materials.BRONZE_DUST);
		CoreData.itemTag(SILVER_DUSTS, Ic2Materials.SILVER_DUST);
		CoreData.itemTag(CLAY_DUSTS, Ic2Materials.CLAY_DUST);
		CoreData.itemTag(ConventionalItemTags.DUSTS, Ic2Materials.COAL_DUST, Ic2Materials.IRON_DUST, Ic2Materials.GOLD_DUST,
				Ic2Materials.COPPER_DUST, Ic2Materials.TIN_DUST, Ic2Materials.BRONZE_DUST, Ic2Materials.SILVER_DUST, Ic2Materials.CLAY_DUST);
		CoreData.itemTag(REFINED_IRON_INGOTS, Ic2Materials.REFINED_IRON_INGOT);
		CoreData.itemTag(URANIUM_INGOTS, Ic2Materials.URANIUM_INGOT);
		CoreData.itemTag(ConventionalItemTags.INGOTS, Ic2Materials.REFINED_IRON_INGOT, Ic2Materials.URANIUM_INGOT);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	private static TagKey<Item> item(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
	}

	/**
	 * The furnace recipes of 1.2.5: each dust back to its ingot and the iron ingot to refined iron,
	 * in the furnace (200 ticks) and the blast furnace (100 ticks), no experience; the hydrated coal
	 * dust dries back to coal dust in the furnace only.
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
					smeltAndBlast(Items.IRON_INGOT, Ic2Materials.REFINED_IRON_INGOT);
					smeltAndBlast(Ic2Materials.IRON_DUST, Items.IRON_INGOT);
					smeltAndBlast(Ic2Materials.GOLD_DUST, Items.GOLD_INGOT);
					smeltAndBlast(Ic2Materials.COPPER_DUST, Items.COPPER_INGOT);
					smeltAndBlast(Ic2Materials.TIN_DUST, CoreItems.TIN_INGOT);
					smeltAndBlast(Ic2Materials.BRONZE_DUST, CoreItems.BRONZE_INGOT);
					smeltAndBlast(Ic2Materials.SILVER_DUST, CoreItems.SILVER_INGOT);
					smelt(Ic2Materials.HYDRATED_COAL_DUST, Ic2Materials.COAL_DUST);
				}

				private void smeltAndBlast(Item input, Item result) {
					smelt(input, result);
					SimpleCookingRecipeBuilder.blasting(Ingredient.of(input), RecipeCategory.MISC, CookingBookCategory.MISC, result, 0.0F, 100)
							.unlockedBy("has_" + path(input), has(input))
							.save(output, key(result, "blasting", input));
				}

				private void smelt(Item input, Item result) {
					SimpleCookingRecipeBuilder.smelting(Ingredient.of(input), RecipeCategory.MISC, CookingBookCategory.MISC, result, 0.0F, 200)
							.unlockedBy("has_" + path(input), has(input))
							.save(output, key(result, "smelting", input));
				}
			};
		}

		/** {@code good-old-times:<result>_from_<method>_<input>}, the form of the tin recipes. */
		private static ResourceKey<Recipe<?>> key(Item result, String method, Item input) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(path(result) + "_from_" + method + "_" + path(input)));
		}

		private static String path(Item item) {
			return BuiltInRegistries.ITEM.getKey(item).getPath();
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 material recipes";
		}
	}

	/** The two machine casings drop themselves. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(Ic2Materials.MACHINE_BLOCK);
			dropSelf(Ic2Materials.ADVANCED_MACHINE_BLOCK);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 material loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		/** The two machine casings: a cube with one texture on every face; the item shows the cube. */
		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(Ic2Materials.MACHINE_BLOCK);
			generators.createTrivialCube(Ic2Materials.ADVANCED_MACHINE_BLOCK);
		}

		/** Every item that is not a block item is flat, textured by {@code item/<id>}. */
		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : Ic2Materials.items()) {
				if (!(item instanceof BlockItem)) {
					generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
				}
			}
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 material models";
		}
	}
}
