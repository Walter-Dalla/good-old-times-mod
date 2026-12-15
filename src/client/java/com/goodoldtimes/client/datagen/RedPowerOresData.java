package com.goodoldtimes.client.datagen;

import com.goodoldtimes.redpower.RedPowerOres;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;

/** Data of RedPower 2's ores, added from {@link RedPowerData}. */
final class RedPowerOresData {
	private RedPowerOresData() {
	}

	/** Queues into {@link CoreData}; called only from its static initializer, through {@link RedPowerData#worldgen}. */
	static void worldgen() {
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
			generators.createTrivialCube(RedPowerOres.RUBY_ORE);
			generators.createTrivialCube(RedPowerOres.SAPPHIRE_ORE);
			generators.createTrivialCube(RedPowerOres.SILVER_ORE);
			generators.createTrivialCube(RedPowerOres.TUNGSTEN_ORE);
			generators.createTrivialCube(RedPowerOres.NIKOLITE_ORE);
			generators.createTrivialCube(RedPowerOres.RUBY_BLOCK);
			generators.createTrivialCube(RedPowerOres.SAPPHIRE_BLOCK);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(RedPowerOres.RUBY, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerOres.SAPPHIRE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerOres.NIKOLITE, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "RedPower ores models";
		}
	}
}
