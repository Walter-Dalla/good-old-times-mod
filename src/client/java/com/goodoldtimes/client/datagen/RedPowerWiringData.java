package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.RedPowerWires;
import com.goodoldtimes.redpower.RedPowerWiring;
import com.google.gson.JsonObject;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;

/** Data of RedPower 2's wires and cables. */
final class RedPowerWiringData {
	private RedPowerWiringData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(BlockStates::new);
		pack.addProvider(ItemModels::new);
		RedPowerWiresData.addProviders(pack);
	}

	/** Empty: what the block drops is its wires and covers, which only the code knows. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(RedPowerWiring.WIRE_BLOCK, noDrop());
		}

		@Override
		public String getName() {
			return "RedPower wire loot";
		}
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

	/** The item names only the type of its model: the wire is drawn in code. */
	static final class ItemModels implements DataProvider {
		private final PackOutput.PathProvider items;

		ItemModels(FabricPackOutput output) {
			this.items = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "items");
		}

		@Override
		public CompletableFuture<?> run(CachedOutput cache) {
			JsonObject model = new JsonObject();
			model.addProperty("type", GoodOldTimes.id("redpower_wire").toString());
			JsonObject item = new JsonObject();
			item.add("model", model);
			return CompletableFuture.allOf(wires().map(wire -> DataProvider.saveStable(cache, item, items.json(BuiltInRegistries.ITEM.getKey(wire))))
					.toArray(CompletableFuture[]::new));
		}

		private static Stream<Item> wires() {
			return Stream.of(List.of(RedPowerWires.RED_ALLOY_WIRE, RedPowerWires.BUNDLED_CABLE, RedPowerWires.BLUE_ALLOY_WIRE,
							RedPowerWires.RIBBON_CABLE, RedPowerWires.JACKETED_WIRE, RedPowerWires.JACKETED_CABLE, RedPowerWires.JACKETED_BLUE_ALLOY_WIRE),
					RedPowerWires.DYE_INSULATED_WIRE, RedPowerWires.DYE_BUNDLED_CABLE).flatMap(List::stream);
		}

		@Override
		public String getName() {
			return "RedPower wire item models";
		}
	}
}
