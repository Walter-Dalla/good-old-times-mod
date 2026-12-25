package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.RedPowerLogic;
import com.google.gson.JsonObject;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Data of RedPower 2's logic gates. */
final class RedPowerLogicData {
	private RedPowerLogicData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** Empty: what the block drops is its gate and its cover, which only the code knows. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(RedPowerLogic.GATE_BLOCK, noDrop());
		}

		@Override
		public String getName() {
			return "RedPower gate loot";
		}
	}

	/** The block state names only the type of its model, the one of every block with covers: {@code MicroModels} draws it in code. */
	static final class Models implements DataProvider {
		private final PackOutput.PathProvider blockStates;

		Models(FabricPackOutput output) {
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
			return DataProvider.saveStable(cache, blockState, blockStates.json(GoodOldTimes.id("redpower_gate")));
		}

		@Override
		public String getName() {
			return "RedPower gate models";
		}
	}
}
