package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryBottling;
import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.forestry.ForestryGenerator;
import com.goodoldtimes.forestry.ForestryItems;
import com.google.gson.JsonObject;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/** Data of Forestry's rain tank and bottler: models, loot and recipes. Called from {@link ForestryData}. */
final class ForestryBottlingData {
	private ForestryBottlingData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/**
	 * The models of a Forestry machine, whose sheets are {@code block/<id>_base} and
	 * {@code block/<id>_tank_..._empty}. In the world, for every facing, a model with no elements
	 * and only the particle of the base sheet ({@code block/<id>_particle}): the block entity
	 * renderer draws the machine. The item shows the upright machine with both tanks empty
	 * ({@code block/<id>}): the boxes are those of the bio generator, which has the same shape.
	 */
	static void machineModels(BlockModelGenerators generators, Block block, String id) {
		Identifier particle = GoodOldTimes.id("block/" + id + "_particle");
		Identifier whole = GoodOldTimes.id("block/" + id);
		generators.modelOutput.accept(particle, () -> {
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", sheet(id, "base"));
			JsonObject model = new JsonObject();
			model.add("textures", textures);
			return model;
		});
		generators.modelOutput.accept(whole, () -> {
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", sheet(id, "base"));
			textures.addProperty("base", sheet(id, "base"));
			textures.addProperty("resource", sheet(id, "tank_resource_empty"));
			textures.addProperty("product", sheet(id, "tank_product_empty"));
			JsonObject model = new JsonObject();
			model.addProperty("parent", GoodOldTimes.id("block/" + ForestryGenerator.ID).toString());
			model.add("textures", textures);
			return model;
		});
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(particle)));
		generators.registerSimpleItemModel(block, whole);
	}

	private static String sheet(String id, String name) {
		return GoodOldTimes.id("block/" + id + "_" + name).toString();
	}

	/**
	 * The rain tank, shaped 3 x 3 on the crafting table: iron ingots down the left and right
	 * columns, glass at the top and bottom centre, a sturdy machine in the middle. The bottler:
	 * empty cans in the corners, glass at the centre of each side, a sturdy machine in the middle.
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
					shaped(RecipeCategory.MISC, ForestryBottling.RAIN_TANK_ITEM).pattern("X#X").pattern("XYX").pattern("X#X")
							.define('#', Items.GLASS).define('X', ConventionalItemTags.IRON_INGOTS).define('Y', ForestryItems.STURDY_MACHINE)
							.unlockedBy("has_sturdy_machine", has(ForestryItems.STURDY_MACHINE))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(ForestryBottling.RAIN_TANK_ID)));
					shaped(RecipeCategory.MISC, ForestryBottling.BOTTLER_ITEM).pattern("X#X").pattern("#Y#").pattern("X#X")
							.define('#', Items.GLASS).define('X', ForestryContainers.CAN).define('Y', ForestryItems.STURDY_MACHINE)
							.unlockedBy("has_sturdy_machine", has(ForestryItems.STURDY_MACHINE))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(ForestryBottling.BOTTLER_ID)));
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry bottling recipes";
		}
	}

	/** Each machine drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(ForestryBottling.RAIN_TANK);
			dropSelf(ForestryBottling.BOTTLER);
		}

		@Override
		public String getName() {
			return "Forestry bottling loot";
		}
	}

	/** Each machine's models, by {@link #machineModels}. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			machineModels(generators, ForestryBottling.RAIN_TANK, ForestryBottling.RAIN_TANK_ID);
			machineModels(generators, ForestryBottling.BOTTLER, ForestryBottling.BOTTLER_ID);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Forestry bottling models";
		}
	}
}
