package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.enderstorage.EnderStorage;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** Data of EnderStorage: the ender chest's loot table and the interim models of the chest and the pouch. */
final class EnderStorageData {
	private EnderStorageData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** The chest drops itself with its frequency; the contents stay with the frequency. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(EnderStorage.ENDER_CHEST, LootTable.lootTable().withPool(applyExplosionCondition(EnderStorage.ENDER_CHEST, LootPool.lootPool()
					.setRolls(ContextIntProviders.exactly(1))
					.add(LootItem.lootTableItem(EnderStorage.ENDER_CHEST)
							.apply(CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)
									.include(EnderStorage.FREQUENCY))))));
		}

		@Override
		public String getName() {
			return "EnderStorage loot";
		}
	}

	/**
	 * Blockstate and a particle-only block model (obsidian breaking particles; a block entity
	 * renderer draws the chest), and an interim item model showing that block model; the pouch
	 * shows the game's bundle for now.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createParticleOnlyBlock(EnderStorage.ENDER_CHEST, Blocks.OBSIDIAN);
			generators.registerSimpleItemModel(EnderStorage.ENDER_CHEST_ITEM, ModelLocationUtils.getModelLocation(EnderStorage.ENDER_CHEST));
			generators.registerSimpleItemModel(EnderStorage.ENDER_POUCH, Identifier.withDefaultNamespace("item/bundle"));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "EnderStorage models";
		}
	}
}
