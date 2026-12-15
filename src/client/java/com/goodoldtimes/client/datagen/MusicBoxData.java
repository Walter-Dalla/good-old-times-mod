package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.musicbox.MusicBox;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;

/** Data of MusicBox: the loot table and the models of the box. No recipe: the creative list only. */
final class MusicBoxData {
	private MusicBoxData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** The box drops itself (with the right tool, from {@code requiresCorrectToolForDrops}). */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(MusicBox.BLOCK);
		}

		@Override
		public String getName() {
			return "MusicBox loot";
		}
	}

	/** A cube with the game's note block texture on every face; the item shows the cube. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			TextureMapping noteBlock = TextureMapping.cube(new Material(Identifier.withDefaultNamespace("block/note_block")));
			Identifier model = ModelTemplates.CUBE_ALL.create(MusicBox.BLOCK, noteBlock, generators.modelOutput);
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(MusicBox.BLOCK, BlockModelGenerators.plainVariant(model)));
			generators.registerSimpleItemModel(MusicBox.BLOCK, model);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "MusicBox models";
		}
	}
}
