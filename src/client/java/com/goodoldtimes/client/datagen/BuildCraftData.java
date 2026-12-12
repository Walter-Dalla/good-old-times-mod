package com.goodoldtimes.client.datagen;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftFluids;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.tags.FluidTags;

/** Data of BuildCraft: the models of the oil block and of the two buckets, and the oil's fluid tag. */
final class BuildCraftData {
	private BuildCraftData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		// Entities swim in oil as in water (1.2.5 gave oil the water material).
		CoreData.fluidTag(FluidTags.SWIMMABLE, BuildCraftFluids.OIL);
		pack.addProvider(Models::new);
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		/** The oil block as the game does the water: a blockstate over a model with only a particle, the still sprite. */
		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			TextureMapping particle = TextureMapping.particle(new Material(GoodOldTimes.id("block/oil_still")));
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(BuildCraftFluids.OIL_BLOCK,
					BlockModelGenerators.plainVariant(ModelTemplates.PARTICLE_ONLY.create(BuildCraftFluids.OIL_BLOCK, particle,
							generators.modelOutput))));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(BuildCraftFluids.OIL_BUCKET, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(BuildCraftFluids.FUEL_BUCKET, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "BuildCraft models";
		}
	}
}
