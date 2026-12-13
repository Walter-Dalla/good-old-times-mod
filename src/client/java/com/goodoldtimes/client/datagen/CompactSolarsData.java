package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.compactsolars.CompactSolars;
import com.goodoldtimes.compactsolars.SolarArrayKind;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

/**
 * Data of Compact Solars: loot tables and models of the three arrays. The mining tags come from
 * {@code CoreBlocks.register} through {@code CoreData}.
 */
final class CompactSolarsData {
	private CompactSolarsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** Each array drops itself; the item in its slot spills on its own. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (SolarArrayKind kind : SolarArrayKind.values()) {
				dropSelf(CompactSolars.block(kind));
			}
		}

		@Override
		public String getName() {
			return "Compact Solars loot";
		}
	}

	/** One cube per array, {@code block/<id>_top}, {@code _bottom} and {@code _side}; the item shows the cube. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (SolarArrayKind kind : SolarArrayKind.values()) {
				Block block = CompactSolars.block(kind);
				Identifier model = TexturedModel.CUBE_BOTTOM_TOP.create(block, generators.modelOutput);
				generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
				generators.registerSimpleItemModel(block, model);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Compact Solars models";
		}
	}
}
