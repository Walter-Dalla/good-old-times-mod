package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Reactor;
import com.goodoldtimes.ic2.ReactorBlock;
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
import net.minecraft.world.item.Item;

/** Data of the IndustrialCraft 2 reactor: models and loot tables; called from {@link Ic2Data#addProviders}. */
final class Ic2ReactorData {
	private Ic2ReactorData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Loot::new);
	}

	/**
	 * Mined, the reactor drops a fuel generator (in 1.2.5 it was one of the generator block's kinds,
	 * which all dropped the generator but the water mill) and the chamber a machine block.
	 */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropOther(Ic2Reactor.NUCLEAR_REACTOR, Ic2Generators.item(GeneratorKind.GENERATOR));
			dropOther(Ic2Reactor.REACTOR_CHAMBER, Ic2Materials.MACHINE_BLOCK_ITEM);
		}

		@Override
		public String getName() {
			return "IC2 reactor loot";
		}
	}

	/**
	 * The reactor is a cube with {@code block/nuclear_reactor_side} around and
	 * {@code block/nuclear_reactor_top} above and below, the {@code _active} pair while it is on;
	 * the chamber has {@code block/reactor_chamber_side} around and the machine block above and
	 * below. The items show the idle cubes; the parts are flat items, each textured by
	 * {@code item/<id>}.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			ReactorBlock reactor = Ic2Reactor.NUCLEAR_REACTOR;
			Identifier idle = ModelTemplates.CUBE_BOTTOM_TOP.create(reactor, reactorFaces(""), generators.modelOutput);
			Identifier on = ModelTemplates.CUBE_BOTTOM_TOP.createWithSuffix(reactor, "_active", reactorFaces("_active"), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(reactor)
					.with(PropertyDispatch.initial(ReactorBlock.ACTIVE)
							.select(false, BlockModelGenerators.plainVariant(idle))
							.select(true, BlockModelGenerators.plainVariant(on))));
			generators.registerSimpleItemModel(reactor, idle);

			Material casing = TextureMapping.getBlockTexture(Ic2Materials.MACHINE_BLOCK);
			TextureMapping chamberFaces = new TextureMapping()
					.put(TextureSlot.SIDE, TextureMapping.getBlockTexture(Ic2Reactor.REACTOR_CHAMBER, "_side"))
					.put(TextureSlot.TOP, casing)
					.put(TextureSlot.BOTTOM, casing);
			Identifier chamber = ModelTemplates.CUBE_BOTTOM_TOP.create(Ic2Reactor.REACTOR_CHAMBER, chamberFaces, generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(Ic2Reactor.REACTOR_CHAMBER,
					BlockModelGenerators.plainVariant(chamber)));
			generators.registerSimpleItemModel(Ic2Reactor.REACTOR_CHAMBER, chamber);
		}

		private static TextureMapping reactorFaces(String look) {
			Material top = TextureMapping.getBlockTexture(Ic2Reactor.NUCLEAR_REACTOR, "_top" + look);
			return new TextureMapping()
					.put(TextureSlot.SIDE, TextureMapping.getBlockTexture(Ic2Reactor.NUCLEAR_REACTOR, "_side" + look))
					.put(TextureSlot.TOP, top)
					.put(TextureSlot.BOTTOM, top);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : new Item[] {Ic2Reactor.URANIUM_CELL, Ic2Reactor.NEAR_DEPLETED_URANIUM_CELL, Ic2Reactor.DEPLETED_ISOTOPE_CELL,
					Ic2Reactor.RE_ENRICHED_URANIUM_CELL, Ic2Reactor.REACTOR_PLATING, Ic2Reactor.HEAT_DISPERSER}) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "IC2 reactor models";
		}
	}
}
