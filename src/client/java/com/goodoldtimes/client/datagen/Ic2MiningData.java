package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Mining;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.core.HolderLookup;

/**
 * Data of the IndustrialCraft 2 mining area: the pump's loot and models. The pump's crafting recipe
 * needs the mining pipe and is written with it.
 */
final class Ic2MiningData {
	private Ic2MiningData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** As in 1.2.5 the pump drops a machine casing (the wrench saves the pump itself). */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropOther(Ic2Mining.PUMP, Ic2Materials.MACHINE_BLOCK_ITEM);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 mining loot";
		}
	}

	/** The pump as a machine: front and side cubes, idle and working, turned to its {@code facing}. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Ic2MachinesData.Models.facingMachine(generators, Ic2Mining.PUMP);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 mining models";
		}
	}
}
