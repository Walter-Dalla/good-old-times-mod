package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.google.gson.JsonObject;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Data of RedPower 2's wires and cables. */
final class RedPowerWiringData {
	private RedPowerWiringData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(BlockStates::new);
	}

	/** The block state names only the type of its model, the one of every block with covers: {@code MicroModels} draws it in code. */
	static final class BlockStates implements DataProvider {
		private final PackOutput.PathProvider blockStates;

		BlockStates(FabricPackOutput output) {
			this.blockStates = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "blockstates");
		}

		@Override
		public CompletableFuture<?> run(CachedOutput cache) {
			JsonObject model = new JsonObject();
			model.addProperty("fabric:type", GoodOldTimes.id("microblock").toString());
			JsonObject variants = new JsonObject();
			variants.add("", model);
			JsonObject blockState = new JsonObject();
			blockState.add("variants", variants);
			return DataProvider.saveStable(cache, blockState, blockStates.json(GoodOldTimes.id("redpower_wire")));
		}

		@Override
		public String getName() {
			return "RedPower wire block states";
		}
	}
}
