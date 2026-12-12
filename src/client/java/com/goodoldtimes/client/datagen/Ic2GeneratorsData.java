package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.ic2.GeneratorBlock;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.generator.GeneratorKind;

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

/** Data of the IndustrialCraft 2 generators: loot tables and models; called from {@link Ic2Data#addProviders}. */
final class Ic2GeneratorsData {
	private Ic2GeneratorsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** Mined, the water mill drops itself and every other generator a fuel generator ({@link GeneratorKind#drop()}). */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (GeneratorKind kind : Ic2Generators.kinds()) {
				dropOther(Ic2Generators.block(kind), Ic2Generators.item(kind.drop()));
			}
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 generators loot";
		}
	}

	/**
	 * The {@code facingMachine} form of {@code Ic2Data.Models}, turned only horizontally: a cube
	 * per look, {@code block/<id>_front} on the north face, {@code block/<id>_side} on the others,
	 * or {@code block/<id>_top} on the top for the solar panel, the {@code _active} pair for the
	 * lit look; the item shows the unlit cube.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (GeneratorKind kind : Ic2Generators.kinds()) {
				facingMachine(generators, Ic2Generators.block(kind));
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		private static void facingMachine(BlockModelGenerators generators, GeneratorBlock block) {
			Identifier idle = ModelTemplates.CUBE.create(block, faces(block, ""), generators.modelOutput);
			Identifier lit = ModelTemplates.CUBE.createWithSuffix(block, "_active", faces(block, "_active"), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
					.with(PropertyDispatch.initial(GeneratorBlock.ACTIVE)
							.select(false, BlockModelGenerators.plainVariant(idle))
							.select(true, BlockModelGenerators.plainVariant(lit)))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(block, idle);
		}

		private static TextureMapping faces(GeneratorBlock block, String look) {
			Material front = TextureMapping.getBlockTexture(block, "_front" + look);
			Material side = TextureMapping.getBlockTexture(block, "_side" + look);
			Material top = hasTop(block) ? TextureMapping.getBlockTexture(block, "_top") : side;
			return new TextureMapping()
					.put(TextureSlot.NORTH, front)
					.put(TextureSlot.SOUTH, side)
					.put(TextureSlot.EAST, side)
					.put(TextureSlot.WEST, side)
					.put(TextureSlot.UP, top)
					.put(TextureSlot.DOWN, side)
					.put(TextureSlot.PARTICLE, side);
		}

		/** The solar panel shows its cells on top, the same in both looks. */
		static boolean hasTop(Block block) {
			return block instanceof GeneratorBlock generator && generator.kind() == GeneratorKind.SOLAR_PANEL;
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 generators models";
		}
	}
}
