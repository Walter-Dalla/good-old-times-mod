package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.datagen.Ee2StoneRecipes.StoneRecipe;
import com.goodoldtimes.ee2.Ee2Stone;
import com.goodoldtimes.ee2.Ee2Tablet;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the Philosopher's Stone of Equivalent Exchange 2 ({@link Ee2Stone}): its recipes, those it is an ingredient of, and its model. */
final class Ee2StoneData {
	private Ee2StoneData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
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
					// The same stone with the two dusts in each other's place.
					stone("LRL", "RXR").save(output, key("philosophers_stone"));
					stone("RLR", "LXL").save(output, key("philosophers_stone_alt"));
					shaped(RecipeCategory.MISC, Ee2Tablet.TRANSMUTATION_TABLET_ITEM).pattern("DSD").pattern("SPS").pattern("DSD")
							.define('D', Items.OBSIDIAN)
							.define('S', Items.STONE)
							.define('P', Ee2Stone.PHILOSOPHERS_STONE)
							.unlockedBy("has_philosophers_stone", has(Ee2Stone.PHILOSOPHERS_STONE))
							.save(output, key("transmutation_tablet"));
					Ee2StoneRecipes.ALL.forEach(this::withStone);
				}

				/** The stone is one more ingredient; it stays in the grid. */
				private void withStone(StoneRecipe recipe) {
					ShapelessRecipeBuilder builder = shapeless(RecipeCategory.MISC, item(recipe.output()), recipe.count())
							.requires(Ee2Stone.PHILOSOPHERS_STONE)
							.unlockedBy("has_philosophers_stone", has(Ee2Stone.PHILOSOPHERS_STONE));
					recipe.inputs().forEach(input -> builder.requires(item(input)));
					builder.save(output, key("philosophers_stone/" + recipe.name()));
				}

				private ShapedRecipeBuilder stone(String outer, String middle) {
					return shaped(RecipeCategory.MISC, Ee2Stone.PHILOSOPHERS_STONE, 1).pattern(outer).pattern(middle).pattern(outer)
							.define('L', Items.GLOWSTONE_DUST)
							.define('R', Items.REDSTONE)
							.define('X', Items.DIAMOND)
							.unlockedBy("has_diamond", has(Items.DIAMOND));
				}
			};
		}

		private static Item item(String id) {
			return BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 Philosopher's Stone recipes";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ee2Stone.PHILOSOPHERS_STONE, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 Philosopher's Stone models";
		}
	}
}
