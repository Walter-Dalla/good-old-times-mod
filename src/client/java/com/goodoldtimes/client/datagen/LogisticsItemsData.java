package com.goodoldtimes.client.datagen;

import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;

/** Models of the items of {@link LogisticsItems}, all flat. */
final class LogisticsItemsData {
	private LogisticsItemsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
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
			generators.generateFlatItem(LogisticsItems.NETWORK_MONITOR, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(LogisticsItems.REMOTE_ORDERER, ModelTemplates.FLAT_ITEM);
			for (ModuleKind kind : ModuleKind.values()) {
				generators.generateFlatItem(LogisticsItems.module(kind), ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "Logistics Pipes item models";
		}
	}
}
