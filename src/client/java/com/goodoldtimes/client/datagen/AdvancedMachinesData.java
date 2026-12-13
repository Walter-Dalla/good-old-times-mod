package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.advancedmachines.AdvancedKind;
import com.goodoldtimes.advancedmachines.AdvancedMachines;
import com.goodoldtimes.ic2.Ic2Materials;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;

/**
 * Data of Advanced Machines: what the three machines drop (the advanced machine casing; the
 * content spills as any container's), their block states and models in the form of
 * {@link Ic2MachinesData.Models#facingMachine}, and the refined iron dust's flat item model. The
 * mining tags come from the annotation of {@code CoreBlocks.register}.
 */
final class AdvancedMachinesData {
	private AdvancedMachinesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** Mined, each machine drops an advanced machine casing; the wrench takes it out whole. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (AdvancedKind kind : AdvancedKind.values()) {
				dropOther(AdvancedMachines.block(kind), Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM);
			}
		}

		@Override
		public String getName() {
			return "Advanced Machines loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (AdvancedKind kind : AdvancedKind.values()) {
				Ic2MachinesData.Models.facingMachine(generators, AdvancedMachines.block(kind));
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(AdvancedMachines.REFINED_IRON_DUST, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Advanced Machines models";
		}
	}
}
