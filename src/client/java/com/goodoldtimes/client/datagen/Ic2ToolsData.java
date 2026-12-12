package com.goodoldtimes.client.datagen;

import com.goodoldtimes.ic2.Ic2Tools;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.world.item.Item;

/** Data of the IndustrialCraft 2 tools; called from {@link Ic2Data#addProviders}. */
final class Ic2ToolsData {
	private Ic2ToolsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
	}

	/** Each tool is held like the game's tools, textured by {@code item/<id>}, whatever its charge. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : Ic2Tools.items()) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_HANDHELD_ITEM);
			}
		}

		@Override
		public String getName() {
			return "IC2 tool models";
		}
	}
}
