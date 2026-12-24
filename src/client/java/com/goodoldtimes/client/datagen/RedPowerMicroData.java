package com.goodoldtimes.client.datagen;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.RedPowerMicro;
import com.google.gson.JsonObject;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

/** Data of the microblocks, added from {@link RedPowerData}. */
final class RedPowerMicroData {
	private RedPowerMicroData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** Empty: what a block drops is its parts, which only the code knows. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(RedPowerMicro.BLOCK, noDrop());
		}

		@Override
		public String getName() {
			return "RedPower microblock loot";
		}
	}

	/** The block state and the item name only the type of their model: {@code MicroModels} draws both in code. */
	static final class Models implements DataProvider {
		private static final Identifier MODEL_TYPE = GoodOldTimes.id("microblock");

		private final PackOutput.PathProvider blockStates;
		private final PackOutput.PathProvider items;

		Models(FabricPackOutput output) {
			this.blockStates = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "blockstates");
			this.items = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "items");
		}

		@Override
		public CompletableFuture<?> run(CachedOutput cache) {
			return CompletableFuture.allOf(
					save(cache, blockStates.json(MODEL_TYPE), nested("variants", nested("", type("fabric:type")))),
					save(cache, items.json(MODEL_TYPE), nested("model", type("type"))));
		}

		private static CompletableFuture<?> save(CachedOutput cache, Path path, JsonObject json) {
			return DataProvider.saveStable(cache, json, path);
		}

		private static JsonObject nested(String key, JsonObject value) {
			JsonObject json = new JsonObject();
			json.add(key, value);
			return json;
		}

		private static JsonObject type(String key) {
			JsonObject json = new JsonObject();
			json.addProperty(key, MODEL_TYPE.toString());
			return json;
		}

		@Override
		public String getName() {
			return "RedPower microblock models";
		}
	}
}
