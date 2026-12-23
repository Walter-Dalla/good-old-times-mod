package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.forestry.ForestryBeesClient;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.apiculture.BeeTables;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/** Data of Forestry's bees and hives. Called from {@link ForestryData#addProviders}. */
final class ForestryBeesData {
	private ForestryBeesData() {
	}

	static void worldgen() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(ForestryBees.BEES, ForestryBees.QUEEN, ForestryBees.PRINCESS, ForestryBees.DRONE);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/** The scoop: sticks in the top corners, across the middle and at the bottom, any wool at the top. */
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
					shaped(RecipeCategory.TOOLS, ForestryBees.SCOOP).pattern("SWS").pattern("SSS").pattern(" S ")
							.define('S', Items.STICK).define('W', ItemTags.WOOL)
							.unlockedBy("has_wool", has(ItemTags.WOOL))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id("scoop")));
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry bees recipes";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (String kind : BeeTables.HIVES.keySet()) {
				hive(generators, ForestryBees.hive(kind));
			}
		}

		/** A cube with its own top, bottom and sides, in the world and as an item. */
		private static void hive(BlockModelGenerators generators, Block hive) {
			Identifier model = ModelTemplates.CUBE_BOTTOM_TOP.create(hive, TextureMapping.cubeBottomTop(hive), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(hive, BlockModelGenerators.plainVariant(model)));
			generators.registerSimpleItemModel(hive, model);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			bee(generators, ForestryBees.QUEEN, "bee_queen");
			bee(generators, ForestryBees.PRINCESS, "bee_princess");
			bee(generators, ForestryBees.DRONE, "bee_drone");
			generators.generateFlatItem(ForestryBees.SCOOP, ModelTemplates.FLAT_HANDHELD_ITEM);
		}

		/** The outline all kinds share, in the colour of the species, under the kind's own painted body, one of three by species. */
		private static void bee(ItemModelGenerators generators, Item item, String id) {
			generators.itemModelOutput.accept(item, ItemModelUtils.select(new ForestryBeesClient.LookProperty(), look(generators, id, ""),
					ItemModelUtils.when(BeeData.Look.LEPORINE.id(), look(generators, id, "_leporine")),
					ItemModelUtils.when(BeeData.Look.DARK.id(), look(generators, id, "_dark"))));
		}

		private static ItemModel.Unbaked look(ItemModelGenerators generators, String id, String suffix) {
			Identifier model = ModelTemplates.TWO_LAYERED_ITEM.create(GoodOldTimes.id("item/" + id + suffix),
					TextureMapping.layered(texture("bee_outline"), texture(id + "_body" + suffix)), generators.modelOutput);
			return ItemModelUtils.tintedModel(model, new ForestryBeesClient.SpeciesTint());
		}

		private static Material texture(String name) {
			return new Material(GoodOldTimes.id("item/" + name));
		}

		@Override
		public String getName() {
			return "Forestry bees models";
		}
	}
}
