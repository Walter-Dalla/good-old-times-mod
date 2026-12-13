package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.ic2.Ic2Brewing;
import com.goodoldtimes.ic2.Ic2Construction;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** Data of the IndustrialCraft 2 brewing area: loot and models. */
final class Ic2BrewingData {
	private Ic2BrewingData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** A barrel broken other than by hitting it gives the wooden scaffold back and an empty barrel item. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(Ic2Brewing.BARREL, createSingleItemTable(Ic2Construction.SCAFFOLD_ITEM)
					.withPool(applyExplosionCondition(Ic2Brewing.BARREL_ITEM, LootPool.lootPool()
							.setRolls(ContextIntProviders.exactly(1))
							.add(LootItem.lootTableItem(Ic2Brewing.BARREL_ITEM)))));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 brewing loot";
		}
	}

	/**
	 * The barrel block: {@code block/booze_barrel_top} on top and bottom, {@code block/booze_barrel_side}
	 * around. The barrel item is a flat item of its own.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Material top = TextureMapping.getBlockTexture(Ic2Brewing.BARREL, "_top");
			Material side = TextureMapping.getBlockTexture(Ic2Brewing.BARREL, "_side");
			Identifier plain = ModelTemplates.CUBE_COLUMN.create(Ic2Brewing.BARREL,
					new TextureMapping().put(TextureSlot.END, top).put(TextureSlot.SIDE, side), generators.modelOutput);
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(Ic2Brewing.BARREL,
					BlockModelGenerators.plainVariant(plain)));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ic2Brewing.BARREL_ITEM, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 brewing models";
		}
	}
}
