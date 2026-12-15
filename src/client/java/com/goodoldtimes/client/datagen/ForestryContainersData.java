package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.forestry.ForestryResources;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.material.Fluids;

/** Data of Forestry's cans and capsules: the item models and the recipes. Called from {@link ForestryData}. */
final class ForestryContainersData {
	private ForestryContainersData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/**
	 * Twelve cans from five tin ingots, and bog earth from a can or a capsule of water in place of the
	 * bucket: eight instead of six, the container is used up.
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
					shaped(RecipeCategory.MISC, ForestryContainers.CAN, 12).pattern(" # ").pattern("# #").define('#', CoreTags.TIN_INGOTS)
							.unlockedBy("has_tin_ingot", has(CoreTags.TIN_INGOTS)).save(output, key("forestry_can"));
					bogEarth(ForestryContainers.CAN, "bog_earth_from_water_can");
					bogEarth(ForestryContainers.WAX_CAPSULE, "bog_earth_from_wax_capsule");
					bogEarth(ForestryContainers.REFRACTORY_CAPSULE, "bog_earth_from_refractory_capsule");
				}

				private void bogEarth(Item container, String id) {
					Item water = ForestryContainers.filled(container, Fluids.WATER);
					shaped(RecipeCategory.MISC, ForestryResources.BOG_EARTH_ITEM, 8).pattern("#Y#").pattern("YXY").pattern("#Y#")
							.define('#', Items.DIRT).define('Y', Items.SAND).define('X', water)
							.unlockedBy("has_water_container", has(water)).save(output, key(id));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Forestry containers recipes";
		}
	}

	/** Every can and capsule is a flat item. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : ForestryContainers.all()) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "Forestry containers models";
		}
	}
}
