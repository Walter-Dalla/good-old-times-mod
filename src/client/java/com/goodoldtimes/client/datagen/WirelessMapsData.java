package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.WirelessMaps;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

/** Data of the wireless map: its recipe and its model. */
final class WirelessMapsData {
	private static final Identifier MAP = GoodOldTimes.id("wireless_map");

	private WirelessMapsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(MapRecipe::new);
		pack.addProvider(Models::new);
	}

	/**
	 * Eight papers around a triangulator of any frequency. Written as text because the triangulator is
	 * named by its id; the condition leaves the recipe out where no such item is registered.
	 */
	static final class MapRecipe implements DataProvider {
		private static final String RECIPE = """
				{
				  "type": "minecraft:crafting_shaped",
				  "key": {"p": "minecraft:paper", "t": "good-old-times:wireless_triangulator"},
				  "pattern": ["ppp", "ptp", "ppp"],
				  "result": {"id": "good-old-times:wireless_map"}
				}""";
		private static final String ADVANCEMENT = """
				{
				  "parent": "minecraft:recipes/root",
				  "criteria": {
				    "has_the_recipe": {
				      "conditions": {"recipes": "good-old-times:wireless_map"},
				      "trigger": "minecraft:recipe_unlocked"
				    },
				    "has_wireless_triangulator": {
				      "conditions": {"items": [{"items": "good-old-times:wireless_triangulator"}]},
				      "trigger": "minecraft:inventory_changed"
				    }
				  },
				  "requirements": [["has_the_recipe", "has_wireless_triangulator"]],
				  "rewards": {"recipes": ["good-old-times:wireless_map"]}
				}""";
		private static final String CONDITION = """
				{"condition": "fabric:registry_contains", "values": ["good-old-times:wireless_triangulator"]}""";

		private final PackOutput.PathProvider recipes;
		private final PackOutput.PathProvider advancements;

		MapRecipe(FabricPackOutput output) {
			this.recipes = output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe");
			this.advancements = output.createPathProvider(PackOutput.Target.DATA_PACK, "advancement/recipes/misc");
		}

		@Override
		public CompletableFuture<?> run(CachedOutput cache) {
			return CompletableFuture.allOf(
					DataProvider.saveStable(cache, conditional(RECIPE), recipes.json(MAP)),
					DataProvider.saveStable(cache, conditional(ADVANCEMENT), advancements.json(MAP)));
		}

		private static JsonElement conditional(String text) {
			JsonObject json = JsonParser.parseString(text).getAsJsonObject();
			JsonArray conditions = new JsonArray();
			conditions.add(JsonParser.parseString(CONDITION));
			json.add("fabric:load_conditions", conditions);
			return json;
		}

		@Override
		public String getName() {
			return "Wireless Redstone map recipe";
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
			generators.generateFlatItem(WirelessMaps.WIRELESS_MAP, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Wireless Redstone map models";
		}
	}
}
