package com.goodoldtimes.client.datagen;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.buildcraft.OilDepositFeature;

import net.fabricmc.fabric.api.biome.v1.data.BiomeModifier;
import net.fabricmc.fabric.api.biome.v1.data.BiomeModifiers;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Data of BuildCraft: the models of the oil block and of the two buckets, the oil's fluid tag, and
 * the oil in the world generation.
 */
final class BuildCraftData {
	static final ResourceKey<Feature> OIL_DEPOSIT = ResourceKey.create(Registries.FEATURE, GoodOldTimes.id("oil_deposit"));
	static final ResourceKey<PlacedFeature> PLACED_OIL_DEPOSIT = ResourceKey.create(Registries.PLACED_FEATURE, GoodOldTimes.id("oil_deposit"));
	static final ResourceKey<BiomeModifier> ADD_OIL_DEPOSIT = ResourceKey.create(BiomeModifiers.REGISTRY_KEY, GoodOldTimes.id("add_oil_deposit"));

	private BuildCraftData() {
	}

	/**
	 * Queues the oil deposit through {@link CoreData#features}, {@link CoreData#placedFeatures} and
	 * {@link CoreData#biomeModifiers}; called only from the static initializer of {@link CoreData}.
	 */
	static void worldgen() {
		CoreData.features(BuildCraftData::features);
		CoreData.placedFeatures(BuildCraftData::placedFeatures);
		CoreData.biomeModifiers(BuildCraftData::biomeModifiers);
	}

	private static void features(BootstrapContext<Feature> context) {
		context.register(OIL_DEPOSIT, new OilDepositFeature());
	}

	/** No placement modifier: every chunk tries once at its own corner; the feature rolls 1.2.5's chances itself. */
	private static void placedFeatures(BootstrapContext<PlacedFeature> context) {
		context.register(PLACED_OIL_DEPOSIT, new PlacedFeature(context.lookup(Registries.FEATURE).getOrThrow(OIL_DEPOSIT), List.of()));
	}

	/** Every Overworld biome, in the last decoration step: 1.2.5 ran the oil after the game's own population. */
	private static void biomeModifiers(BootstrapContext<BiomeModifier> context) {
		context.register(ADD_OIL_DEPOSIT, BiomeModifiers.addFeatures(
				context.lookup(Registries.BIOME).getOrThrow(BiomeTags.IS_OVERWORLD),
				HolderSet.direct(context.lookup(Registries.PLACED_FEATURE).getOrThrow(PLACED_OIL_DEPOSIT)),
				GenerationStep.Decoration.TOP_LAYER_MODIFICATION));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		// Entities swim in oil as in water (1.2.5 gave oil the water material).
		CoreData.fluidTag(FluidTags.SWIMMABLE, BuildCraftFluids.OIL);
		pack.addProvider(Models::new);
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		/** The oil block as the game does the water: a blockstate over a model with only a particle, the still sprite. */
		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			TextureMapping particle = TextureMapping.particle(new Material(GoodOldTimes.id("block/oil_still")));
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(BuildCraftFluids.OIL_BLOCK,
					BlockModelGenerators.plainVariant(ModelTemplates.PARTICLE_ONLY.create(BuildCraftFluids.OIL_BLOCK, particle,
							generators.modelOutput))));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(BuildCraftFluids.OIL_BUCKET, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(BuildCraftFluids.FUEL_BUCKET, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "BuildCraft models";
		}
	}
}
