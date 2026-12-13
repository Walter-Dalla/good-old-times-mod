package com.goodoldtimes.client.datagen;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Laser;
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
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the IndustrialCraft 2 mining laser: its model and recipe; called from {@link Ic2Data#addProviders}. */
final class Ic2LaserData {
	private Ic2LaserData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/** The laser is flat, textured by {@code item/mining_laser}, in every mode and charge. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ic2Laser.MINING_LASER, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "IC2 laser models";
		}
	}

	/**
	 * The laser's recipe of {@code docs/modpack/industrialcraft-2-ferramentas.md} § Receitas, an
	 * electric shaped recipe: the laser is born with the charge of its two energy crystals.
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
					ElectricRecipes.shaped(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id("mining_laser")), Ic2Laser.MINING_LASER, 1,
							"Rcc/AAC/ AA",
							Map.of('R', tag(ConventionalItemTags.REDSTONE_DUSTS), 'c', Ingredient.of(Ic2ElectricItems.ENERGY_CRYSTAL),
									'A', Ingredient.of(Ic2Materials.ADVANCED_ALLOY), 'C', Ingredient.of(Ic2Materials.ADVANCED_CIRCUIT)),
							"has_energy_crystal", has(Ic2ElectricItems.ENERGY_CRYSTAL));
				}
			};
		}

		@Override
		public String getName() {
			return "IC2 laser recipes";
		}
	}
}
