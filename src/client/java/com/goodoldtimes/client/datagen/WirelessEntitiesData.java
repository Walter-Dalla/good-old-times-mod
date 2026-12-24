package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.wirelessredstone.TrackerRenderer;
import com.goodoldtimes.wirelessredstone.WirelessEntities;
import com.goodoldtimes.wirelessredstone.WirelessItems;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the thrown devices of Wireless Redstone, {@link WirelessEntities}: recipes and item models. */
final class WirelessEntitiesData {
	private WirelessEntitiesData() {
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
					shaped(RecipeCategory.REDSTONE, WirelessEntities.WIRELESS_TRACKER).pattern(" p ").pattern("OOO").pattern(" s ")
							.define('p', WirelessItems.RETHER_PEARL).define('O', Items.OBSIDIAN).define('s', Items.SLIME_BALL)
							.unlockedBy("has_rether_pearl", has(WirelessItems.RETHER_PEARL)).save(output, key("wireless_tracker"));
					// The original also names redstone and glowstone, which its pattern does not use.
					shaped(RecipeCategory.REDSTONE, WirelessEntities.REP).pattern(" Ot").pattern("OpO").pattern("tO ")
							.define('O', Items.OBSIDIAN).define('t', WirelessItems.BLAZE_TRANSCEIVER).define('p', WirelessItems.RETHER_PEARL)
							.unlockedBy("has_blaze_transceiver", has(WirelessItems.BLAZE_TRANSCEIVER)).save(output, key("rep"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Wireless Redstone thrown devices recipes";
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
			generators.generateFlatItem(WirelessEntities.REP, ModelTemplates.FLAT_ITEM);
			Identifier base = GoodOldTimes.id("item/wireless_tracker");
			generators.modelOutput.accept(base, Models::trackerPlacements);
			generators.itemModelOutput.accept(WirelessEntities.WIRELESS_TRACKER,
					new TrackerRenderer.Moving.Unbaked(ItemModelUtils.specialModel(base, new TrackerRenderer.Item.Unbaked())));
		}

		/** The three placements of the original's item: in the inventory, in the hand and on the ground. */
		private static JsonObject trackerPlacements() {
			JsonObject display = new JsonObject();
			display.add("gui", placement(30, 225, 1.25, 0.0, -6.06, -3.5));
			display.add("thirdperson_righthand", placement(75, 45, 0.75, -0.42, 1.78, -1.05));
			display.add("firstperson_righthand", placement(0, 45, 0.8, -0.45, -1.28, 0.45));
			display.add("ground", placement(0, 0, 0.95, 0.0, 0.0, 0.0));
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", "minecraft:block/obsidian");
			JsonObject model = new JsonObject();
			model.add("display", display);
			model.add("textures", textures);
			return model;
		}

		private static JsonObject placement(int pitch, int yaw, double scale, double x, double y, double z) {
			JsonObject placement = new JsonObject();
			placement.add("rotation", array(pitch, yaw, 0));
			placement.add("translation", array(x, y, z));
			placement.add("scale", array(scale, scale, scale));
			return placement;
		}

		private static JsonArray array(Number... numbers) {
			JsonArray array = new JsonArray();
			for (Number number : numbers) {
				array.add(number);
			}
			return array;
		}

		@Override
		public String getName() {
			return "Wireless Redstone thrown devices models";
		}
	}
}
