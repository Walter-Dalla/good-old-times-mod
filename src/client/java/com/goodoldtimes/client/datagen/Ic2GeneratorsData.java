package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.client.datagen.Ic2MachinesData.Faces;
import com.goodoldtimes.ic2.GeneratorBlock;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.generator.GeneratorKind;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.core.HolderLookup;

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
	 * The cubes of {@link Ic2MachinesData.Models#facingMachine}, one texture per face as in the original
	 * sheet. The water mill, the solar panel and the wind mill look the same lit and unlit, as in 1.95b.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (GeneratorKind kind : Ic2Generators.kinds()) {
				Faces idle = switch (kind) {
					case GENERATOR, GEOTHERMAL -> Faces.IDLE;
					// All four sides alike: the wheel on the mill, the bare casing on the panel.
					case WATER_MILL, SOLAR_PANEL -> Faces.of("_top", "_side", "_side");
					// The rotor sits on the west and east faces; the front and the back are the bare casing.
					case WIND_MILL -> new Faces("_bottom", "_top", "_front", "_front", "_side", "_side");
				};
				Faces lit = kind == GeneratorKind.GENERATOR || kind == GeneratorKind.GEOTHERMAL ? Faces.LIT_FRONT : idle;
				Ic2MachinesData.Models.facingMachine(generators, Ic2Generators.block(kind), GeneratorBlock.ACTIVE, idle, lit);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 generators models";
		}
	}
}
