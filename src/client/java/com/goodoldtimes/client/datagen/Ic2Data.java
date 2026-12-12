package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.TransformerBlock;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.energy.TransformerTier;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Data of IndustrialCraft 2: loot tables and models of the electric blocks. */
final class Ic2Data {
	private Ic2Data() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (StorageTier tier : StorageTier.values()) {
				dropSelf(Ic2.storageBlock(tier));
			}
			for (TransformerTier tier : TransformerTier.values()) {
				dropSelf(Ic2.transformerBlock(tier));
			}
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 loot";
		}
	}

	/**
	 * A cube per block and per look: the front texture on the north face and the side texture on
	 * the other five, the {@code _active} pair for the lit look; the block state turns the cube
	 * so that the front sits on {@code facing}. The item shows the unlit cube.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (StorageTier tier : StorageTier.values()) {
				facingMachine(generators, Ic2.storageBlock(tier), EuStorageBlock.ACTIVE);
			}
			for (TransformerTier tier : TransformerTier.values()) {
				facingMachine(generators, Ic2.transformerBlock(tier), TransformerBlock.ACTIVE);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		/** Writes the two cubes, the block state over {@code active} and {@code facing}, and the item model. */
		private static void facingMachine(BlockModelGenerators generators, Block block, BooleanProperty active) {
			Identifier idle = ModelTemplates.CUBE.create(block, faces(block, ""), generators.modelOutput);
			Identifier lit = ModelTemplates.CUBE.createWithSuffix(block, "_active", faces(block, "_active"), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
					.with(PropertyDispatch.initial(active)
							.select(false, BlockModelGenerators.plainVariant(idle))
							.select(true, BlockModelGenerators.plainVariant(lit)))
					.with(BlockModelGenerators.ROTATION_FACING));
			generators.registerSimpleItemModel(block, idle);
		}

		/** {@code block/<id>_front<look>} on the north face, {@code block/<id>_side<look>} on the rest. */
		private static TextureMapping faces(Block block, String look) {
			Material front = TextureMapping.getBlockTexture(block, "_front" + look);
			Material side = TextureMapping.getBlockTexture(block, "_side" + look);
			return new TextureMapping()
					.put(TextureSlot.NORTH, front)
					.put(TextureSlot.SOUTH, side)
					.put(TextureSlot.EAST, side)
					.put(TextureSlot.WEST, side)
					.put(TextureSlot.UP, side)
					.put(TextureSlot.DOWN, side)
					.put(TextureSlot.PARTICLE, side);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 models";
		}
	}
}
