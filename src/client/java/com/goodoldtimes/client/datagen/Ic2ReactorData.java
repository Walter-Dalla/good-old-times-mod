package com.goodoldtimes.client.datagen;

import com.goodoldtimes.ic2.Ic2Reactor;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.world.item.Item;

/** Data of the IndustrialCraft 2 reactor: models; called from {@link Ic2Data#addProviders}. */
final class Ic2ReactorData {
	private Ic2ReactorData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
	}

	/** The parts are flat items, each textured by {@code item/<id>}. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : new Item[] {Ic2Reactor.URANIUM_CELL, Ic2Reactor.NEAR_DEPLETED_URANIUM_CELL, Ic2Reactor.DEPLETED_ISOTOPE_CELL,
					Ic2Reactor.RE_ENRICHED_URANIUM_CELL, Ic2Reactor.REACTOR_PLATING, Ic2Reactor.HEAT_DISPERSER}) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "IC2 reactor models";
		}
	}
}
