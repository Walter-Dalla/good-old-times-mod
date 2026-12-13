package com.goodoldtimes.client.datagen;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.CropBlock;
import com.goodoldtimes.ic2.Ic2Crops;
import com.goodoldtimes.ic2.crop.CropCard;
import com.goodoldtimes.ic2.crop.CropSpecies;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;

/**
 * Data of the IndustrialCraft 2 crops; called from {@link Ic2Data#addProviders}. The crop sticks
 * drop themselves; their models are the game's crop shape (four planes in a hash, as 1.2.5 drew
 * them): the single stick, the double stick, and one per species and size, built from the species
 * list so that species registered later get theirs.
 */
final class Ic2CropsData {
	private Ic2CropsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** The texture and model name of a species at a size: {@code crop/<species>_<size>}. */
	static String plantName(CropCard card, int size) {
		return "crop/" + card.name().toLowerCase(Locale.ROOT).replace(' ', '_') + "_" + size;
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		/** One crop stick, double or not, whatever grew on it (as 1.2.5). */
		@Override
		public void generate() {
			dropSelf(Ic2Crops.CROP);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 crop loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier single = cropModel(generators, "crop/stick");
			Identifier upgraded = cropModel(generators, "crop/double_stick");
			List<CropCard> species = CropSpecies.all();
			Map<String, Identifier> plants = new HashMap<>();
			for (CropCard card : species) {
				for (int size = 1; size <= card.maxSize(); size++) {
					String name = plantName(card, size);
					plants.put(name, cropModel(generators, name));
				}
			}
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(Ic2Crops.CROP)
					.with(PropertyDispatch.initial(CropBlock.SPECIES, CropBlock.SIZE, CropBlock.DOUBLE).generate((plant, size, isDouble) -> {
						if (plant == 0) {
							return variant(isDouble ? upgraded : single);
						}
						CropCard card = species.get(plant - 1);
						return variant(plants.get(plantName(card, Math.min(size, card.maxSize()))));
					})));
		}

		private static MultiVariant variant(Identifier model) {
			return BlockModelGenerators.plainVariant(model);
		}

		/** The game's crop shape with the texture {@code good-old-times:block/<name>}, saved under the same name. */
		private static Identifier cropModel(BlockModelGenerators generators, String name) {
			return ModelTemplates.CROP.create(GoodOldTimes.id("block/" + name),
					TextureMapping.crop(TextureMapping.getBlockTexture(Ic2Crops.CROP, name.substring("crop".length()))),
					generators.modelOutput);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ic2Crops.CROP_ITEM, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Crops.CROP_SEED, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 crop models";
		}
	}
}
