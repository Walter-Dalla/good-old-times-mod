package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.WirelessPartBlock;
import com.goodoldtimes.wirelessredstone.WirelessPartItems;
import com.goodoldtimes.wirelessredstone.WirelessParts;
import com.google.gson.JsonObject;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Data of the wireless blocks, transmitter, receiver and jammer, and how their items are drawn. */
final class WirelessPartsData {
	private static final List<WirelessPartBlock> BLOCKS = List.of(WirelessParts.TRANSMITTER, WirelessParts.RECEIVER, WirelessParts.JAMMER);

	private WirelessPartsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(BlockStates::new);
		pack.addProvider(ItemModels::new);
		WirelessPartItemsData.addProviders(pack);
	}

	/** Empty: what a block drops is its part and its cover, which only the code knows. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			BLOCKS.forEach(block -> add(block, noDrop()));
		}

		@Override
		public String getName() {
			return "Wireless part loot";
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
			return CompletableFuture.allOf(BLOCKS.stream()
					.map(block -> DataProvider.saveStable(cache, blockState, blockStates.json(BuiltInRegistries.BLOCK.getKey(block))))
					.toArray(CompletableFuture[]::new));
		}

		@Override
		public String getName() {
			return "Wireless part block states";
		}
	}

	/** The item names only the type of its model: the part is drawn in code. */
	static final class ItemModels implements DataProvider {
		private final PackOutput.PathProvider items;

		ItemModels(FabricPackOutput output) {
			this.items = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "items");
		}

		@Override
		public CompletableFuture<?> run(CachedOutput cache) {
			JsonObject model = new JsonObject();
			model.addProperty("type", GoodOldTimes.id("wireless_part").toString());
			JsonObject item = new JsonObject();
			item.add("model", model);
			return CompletableFuture.allOf(
					Stream.of(WirelessPartItems.WIRELESS_TRANSMITTER, WirelessPartItems.WIRELESS_RECEIVER, WirelessPartItems.WIRELESS_JAMMER)
							.map(part -> DataProvider.saveStable(cache, item, items.json(BuiltInRegistries.ITEM.getKey(part))))
							.toArray(CompletableFuture[]::new));
		}

		@Override
		public String getName() {
			return "Wireless part item models";
		}
	}
}
