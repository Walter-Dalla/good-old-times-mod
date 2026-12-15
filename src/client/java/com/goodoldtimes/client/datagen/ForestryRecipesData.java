package com.goodoldtimes.client.datagen;

import com.goodoldtimes.forestry.ForestryRecipes;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;

/** Data of Forestry recipes: tags, recipes, loot and models of the plain blocks and items of {@link ForestryRecipes}. */
final class ForestryRecipesData {
	private ForestryRecipesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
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
			generators.generateFlatItem(ForestryRecipes.MOULDY_WHEAT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryRecipes.DECAYING_WHEAT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryRecipes.MULCH, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryRecipes.HARDENED_MACHINE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryRecipes.IMPREGNATED_STICK, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryRecipes.WOOD_PULP, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Forestry recipes models";
		}
	}
}
