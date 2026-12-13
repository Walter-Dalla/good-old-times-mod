package com.goodoldtimes.client.datagen;

import com.goodoldtimes.ic2.FoamWallBlock;
import com.goodoldtimes.ic2.Ic2Foam;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.resources.Identifier;

/**
 * Data of the IndustrialCraft 2 construction foam: models and recipes. Called from
 * {@link Ic2Data#addProviders}.
 */
final class Ic2FoamData {
	private Ic2FoamData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
	}

	/** The foam one texture all round; the wall one cube per colour ({@code construction_foam_wall_<colour>}). */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(Ic2Foam.CONSTRUCTION_FOAM);
			FoamWallBlock wall = Ic2Foam.CONSTRUCTION_FOAM_WALL;
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(wall).with(PropertyDispatch.initial(FoamWallBlock.COLOR)
					.generate(color -> {
						String suffix = "_" + color.getName();
						Identifier model = ModelTemplates.CUBE_ALL.createWithSuffix(wall, suffix,
								TextureMapping.cube(TextureMapping.getBlockTexture(wall, suffix)), generators.modelOutput);
						return BlockModelGenerators.plainVariant(model);
					})));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 foam models";
		}
	}
}
