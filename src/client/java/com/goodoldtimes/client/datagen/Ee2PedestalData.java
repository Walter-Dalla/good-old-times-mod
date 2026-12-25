package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonObject;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Pedestal;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the pedestal of Equivalent Exchange 2: recipe, loot and models. */
final class Ee2PedestalData {
	private Ee2PedestalData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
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
					shaped(RecipeCategory.DECORATIONS, Ee2Pedestal.DARK_MATTER_PEDESTAL).pattern("RDR").pattern("RDR").pattern("DDD")
							.define('R', Ee2Materials.RED_MATTER)
							.define('D', Ee2Materials.DARK_MATTER_BLOCK_ITEM)
							.unlockedBy("has_red_matter", has(Ee2Materials.RED_MATTER))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id("dark_matter_pedestal")));
				}
			};
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 pedestal recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(Ee2Pedestal.DARK_MATTER_PEDESTAL);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 pedestal loot";
		}
	}

	/** Foot, stem and plate in the world; in a slot and in the hand the original draws a foot and one thick column. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier block = GoodOldTimes.id("block/dark_matter_pedestal");
			Identifier item = GoodOldTimes.id("block/dark_matter_pedestal_item");
			JsonObject foot = box(3.2, 0.0, 12.8, 2.4);
			generators.modelOutput.accept(block, () -> model(foot, box(6.4, 2.4, 9.6, 10.4), box(4.8, 10.4, 11.2, 11.2)));
			generators.modelOutput.accept(item, () -> model(foot, box(4.8, 2.4, 11.2, 11.2)));
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(Ee2Pedestal.DARK_MATTER_PEDESTAL,
					BlockModelGenerators.plainVariant(block)));
			generators.registerSimpleItemModel(Ee2Pedestal.DARK_MATTER_PEDESTAL, item);
		}

		private static JsonObject model(JsonObject... boxes) {
			String side = GoodOldTimes.id("block/dark_matter_pedestal_side").toString();
			return BoxModels.model(BoxModels.BLOCK, BoxModels.textures("particle", side, "side", side), List.of(boxes));
		}

		/** A box as wide in x as in z, in pixels, with the part of the picture that lies where the box does. */
		private static JsonObject box(double low, double bottom, double high, double top) {
			return BoxModels.element(new double[] {low, bottom, low}, new double[] {high, top, high},
					BoxModels.faces("#side", "#side", "#side"), Map.of(), bottom == 0.0 ? List.of("down") : List.of());
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 pedestal models";
		}
	}
}
