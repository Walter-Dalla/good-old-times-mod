package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.Ic2Armor;
import com.goodoldtimes.ic2.Ic2Materials;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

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
import net.minecraft.world.item.crafting.Recipe;

/**
 * Data of the IndustrialCraft 2 armour: models and recipes; called from {@link Ic2Data#addProviders}.
 */
final class Ic2ArmorData {
	private Ic2ArmorData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/** Every item of the area is flat, textured by {@code item/<id>}. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ic2Armor.IRIDIUM_PLATE, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "IC2 armor models";
		}
	}

	/**
	 * The recipes of {@code docs/modpack/industrialcraft-2-armaduras.md} § Receitas. The iridium
	 * plate's shape with the industrial diamond is not written: the item does not exist.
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
					shaped(RecipeCategory.MISC, Ic2Armor.IRIDIUM_PLATE)
							.pattern("IAI").pattern("ADA").pattern("IAI")
							.define('I', Ic2Materials.IRIDIUM_ORE).define('A', Ic2Materials.ADVANCED_ALLOY).define('D', ConventionalItemTags.DIAMOND_GEMS)
							.unlockedBy("has_iridium_ore", has(Ic2Materials.IRIDIUM_ORE)).save(output, key("iridium_plate"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String name) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(name));
		}

		@Override
		public String getName() {
			return "IC2 armor recipes";
		}
	}
}
