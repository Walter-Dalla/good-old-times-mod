package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.KleinMergeRecipe;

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
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the Klein stars of Equivalent Exchange 2 ({@link Ee2Klein}): recipes and models. */
final class Ee2KleinData {
	private Ee2KleinData() {
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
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
					shaped(RecipeCategory.MISC, Ee2Klein.KLEIN_STAR_EIN, 1).pattern("FFF").pattern("FDF").pattern("FFF")
							.define('F', modItem("mobius_fuel"))
							.define('D', Items.DIAMOND)
							.unlockedBy("has_mobius_fuel", has(modItem("mobius_fuel")))
							.save(output, key("klein_star_ein"));
					SpecialRecipeBuilder.special(() -> KleinMergeRecipe.INSTANCE).save(output, key("ee2_klein_merge"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 Klein star recipes";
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
			generators.generateFlatItem(Ee2Klein.KLEIN_STAR_EIN, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Klein.KLEIN_STAR_ZWEI, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Klein.KLEIN_STAR_DREI, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Klein.KLEIN_STAR_VIER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Klein.KLEIN_STAR_SPHERE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Klein.KLEIN_STAR_OMEGA, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 Klein star models";
		}
	}
}
