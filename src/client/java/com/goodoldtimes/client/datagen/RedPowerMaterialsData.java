package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.RedPowerMaterials;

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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of RedPower materials: tags, recipes, loot and models of the plain blocks and items of {@link RedPowerMaterials}. */
final class RedPowerMaterialsData {
	private RedPowerMaterialsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
	}

	private static ResourceKey<Recipe<?>> key(String id) {
		return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
	}

	/** The 16 lumar: redstone, two dyes of the colour and glowstone dust make two. */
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
					RedPowerMaterials.lumar().forEach((colour, lumar) -> {
						Ingredient dye = tag(ConventionalItemTags.COLOR_DYES.pick(colour));
						shapeless(RecipeCategory.DECORATIONS, lumar, 2).requires(Items.REDSTONE).requires(dye).requires(dye)
								.requires(Items.GLOWSTONE_DUST).unlockedBy("has_glowstone_dust", has(Items.GLOWSTONE_DUST))
								.save(output, key(colour.getName() + "_lumar"));
					});
				}
			};
		}

		@Override
		public String getName() {
			return "RedPower materials recipes";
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
			generators.generateFlatItem(RedPowerMaterials.RED_ALLOY_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.BLUE_ALLOY_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.BRASS_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.SILICON_BOULE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.SILICON_WAFER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.BLUE_DOPED_WAFER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.RED_DOPED_WAFER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.TINPLATE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.FINE_COPPER_WIRE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.FINE_IRON_WIRE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.SILVER_NUGGET, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.TIN_NUGGET, ModelTemplates.FLAT_ITEM);
			for (Item lumar : RedPowerMaterials.lumar().values()) {
				generators.generateFlatItem(lumar, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "RedPower materials models";
		}
	}
}
