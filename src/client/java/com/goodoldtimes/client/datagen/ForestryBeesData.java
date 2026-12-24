package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.forestry.ForestryBeesClient;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.HiveFeature;
import com.goodoldtimes.forestry.HiveFeature.Support;
import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.BreedingRule;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;

import net.fabricmc.fabric.api.biome.v1.data.BiomeModifier;
import net.fabricmc.fabric.api.biome.v1.data.BiomeModifiers;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Data of Forestry's bees and hives. Called from {@link ForestryData#addProviders}. */
final class ForestryBeesData {
	private ForestryBeesData() {
	}

	/** Heights a try may start at, from the lowest one. */
	private static final int HEIGHTS = 50;

	/** Queues the hives through {@link CoreData}; called only from its static initializer. */
	static void worldgen() {
		hive("forest", 3, 42, BiomeTags.IS_OVERWORLD, context -> climate("forest", List.of(Temperature.NORMAL), List.of(), Support.FOREST_LEAVES));
		hive("jungle", 2, 62, BiomeTags.IS_OVERWORLD,
				context -> climate("jungle", List.of(Temperature.WARM), List.of(Humidity.DAMP), Support.JUNGLE_LEAVES));
		hive("meadows", 1, 42, BiomeTags.IS_OVERWORLD, context -> biomes("meadows", Support.GRASS, HolderSet.direct(
				context.lookup(Registries.BIOME)::getOrThrow, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.WINDSWEPT_HILLS,
				Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_FOREST, Biomes.MEADOW, Biomes.CHERRY_GROVE, Biomes.SWAMP, Biomes.MANGROVE_SWAMP)));
		hive("desert", 2, 42, BiomeTags.IS_OVERWORLD,
				context -> climate("desert", List.of(Temperature.HOT), List.of(Humidity.ARID), Support.SAND));
		hive("end", 2, 42, BiomeTags.IS_END,
				context -> biomes("end", Support.END_STONE, context.lookup(Registries.BIOME).getOrThrow(BiomeTags.IS_END)));
		hive("snow", 2, 42, BiomeTags.IS_OVERWORLD,
				context -> climate("snow", List.of(Temperature.ICY, Temperature.COLD), List.of(), Support.SNOW));
	}

	private static HiveFeature climate(String kind, List<Temperature> temperatures, List<Humidity> humidities, Support support) {
		return new HiveFeature(ForestryBees.hive(kind), temperatures.stream().map(ForestryBees.TEMPERATURE::get).toList(),
				humidities.stream().map(ForestryBees.HUMIDITY::get).toList(), Optional.empty(), support);
	}

	private static HiveFeature biomes(String kind, Support support, HolderSet<Biome> biomes) {
		return new HiveFeature(ForestryBees.hive(kind), List.of(), List.of(), Optional.of(biomes), support);
	}

	/**
	 * One hive: {@code tries} per chunk, each on a random column and at a height drawn from {@link #HEIGHTS} ones up from
	 * {@code minY}. It comes last in a chunk, after the plants and the snow.
	 */
	private static void hive(String kind, int tries, int minY, TagKey<Biome> dimension, Function<BootstrapContext<Feature>, HiveFeature> hive) {
		ResourceKey<Feature> feature = ResourceKey.create(Registries.FEATURE, GoodOldTimes.id("beehive_" + kind));
		ResourceKey<PlacedFeature> placed = ResourceKey.create(Registries.PLACED_FEATURE, GoodOldTimes.id("beehive_" + kind));
		ResourceKey<BiomeModifier> modifier = ResourceKey.create(BiomeModifiers.REGISTRY_KEY, GoodOldTimes.id("add_beehive_" + kind));
		CoreData.features(context -> context.register(feature, hive.apply(context)));
		CoreData.placedFeatures(context -> context.register(placed, new PlacedFeature(context.lookup(Registries.FEATURE).getOrThrow(feature), List.of(
				CountPlacement.of(tries),
				InSquarePlacement.spread(),
				HeightRangePlacement.uniform(VerticalAnchor.absolute(minY), VerticalAnchor.absolute(minY + HEIGHTS - 1)),
				BiomeFilter.biome()))));
		CoreData.biomeModifiers(context -> context.register(modifier, BiomeModifiers.addFeatures(
				context.lookup(Registries.BIOME).getOrThrow(dimension),
				HolderSet.direct(context.lookup(Registries.PLACED_FEATURE).getOrThrow(placed)),
				GenerationStep.Decoration.TOP_LAYER_MODIFICATION)));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(ForestryBees.BEES, ForestryBees.QUEEN, ForestryBees.PRINCESS, ForestryBees.DRONE);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
		pack.addProvider(BiomeTagsData::new);
	}

	/**
	 * The climate of every biome of the game, one temperature and one humidity each, and the biomes that stand for
	 * the ones of 1.2.5 some mutations ask for.
	 */
	static final class BiomeTagsData extends FabricTagsProvider<Biome> {
		private record Climate(Temperature temperature, Humidity humidity, List<ResourceKey<Biome>> biomes) {
		}

		private static final List<ResourceKey<Biome>> NETHER = List.of(Biomes.NETHER_WASTES, Biomes.SOUL_SAND_VALLEY, Biomes.CRIMSON_FOREST,
				Biomes.WARPED_FOREST, Biomes.BASALT_DELTAS);

		private static final List<Climate> CLIMATES = List.of(
				new Climate(Temperature.ICY, Humidity.NORMAL, List.of(
						Biomes.SNOWY_PLAINS, Biomes.ICE_SPIKES, Biomes.FROZEN_RIVER, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN,
						Biomes.SNOWY_SLOPES, Biomes.FROZEN_PEAKS, Biomes.JAGGED_PEAKS, Biomes.ICE_CAVES)),
				new Climate(Temperature.COLD, Humidity.NORMAL, List.of(
						Biomes.TAIGA, Biomes.SNOWY_TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.GROVE,
						Biomes.SNOWY_BEACH,
						Biomes.THE_END, Biomes.END_HIGHLANDS, Biomes.END_MIDLANDS, Biomes.SMALL_END_ISLANDS, Biomes.END_BARRENS)),
				new Climate(Temperature.NORMAL, Humidity.NORMAL, List.of(
						Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW, Biomes.CHERRY_GROVE,
						Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DAPPLED_FOREST,
						Biomes.DARK_FOREST, Biomes.PALE_GARDEN,
						Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_FOREST, Biomes.STONY_PEAKS,
						Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.MUSHROOM_FIELDS,
						Biomes.RIVER, Biomes.BEACH, Biomes.STONY_SHORE,
						Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN, Biomes.LUKEWARM_OCEAN,
						Biomes.DEEP_LUKEWARM_OCEAN, Biomes.WARM_OCEAN,
						Biomes.DRIPSTONE_CAVES, Biomes.LUSH_CAVES, Biomes.SULFUR_CAVES, Biomes.DEEP_DARK, Biomes.THE_VOID)),
				new Climate(Temperature.WARM, Humidity.DAMP, List.of(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE)),
				new Climate(Temperature.HOT, Humidity.ARID, List.of(
						Biomes.DESERT, Biomes.BADLANDS, Biomes.ERODED_BADLANDS, Biomes.WOODED_BADLANDS,
						Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.WINDSWEPT_SAVANNA)),
				new Climate(Temperature.HELLISH, Humidity.ARID, NETHER));

		BiomeTagsData(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, Registries.BIOME, registries);
		}

		@Override
		protected void addTags(HolderLookup.Provider registries) {
			for (Climate climate : CLIMATES) {
				builder(ForestryBees.TEMPERATURE.get(climate.temperature())).addAll(climate.biomes());
				builder(ForestryBees.HUMIDITY.get(climate.humidity())).addAll(climate.biomes());
			}
			for (String biome125 : BreedingRule.BIOMES_125) {
				builder(TagKey.create(Registries.BIOME, GoodOldTimes.id("bee_biome/" + biome125))).addAll(today(biome125));
			}
		}

		/** The biomes that are the one of 1.2.5 or were split from it; the hills of forest and desert left no heir. */
		private static List<ResourceKey<Biome>> today(String biome125) {
			return switch (biome125) {
				case "hell" -> NETHER;
				case "forest" -> List.of(Biomes.FOREST, Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST,
						Biomes.DAPPLED_FOREST, Biomes.DARK_FOREST, Biomes.PALE_GARDEN);
				case "desert" -> List.of(Biomes.DESERT);
				case "plains" -> List.of(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS);
				case "forest_hills", "desert_hills" -> List.of();
				default -> throw new IllegalArgumentException("No biome of today for " + biome125);
			};
		}

		@Override
		public String getName() {
			return "Forestry biome tags";
		}
	}

	/** The scoop: sticks in the top corners, across the middle and at the bottom, any wool at the top. */
	static final class Recipes extends FabricRecipeProvider {
		Recipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					shaped(RecipeCategory.TOOLS, ForestryBees.SCOOP).pattern("SWS").pattern("SSS").pattern(" S ")
							.define('S', Items.STICK).define('W', ItemTags.WOOL)
							.unlockedBy("has_wool", has(ItemTags.WOOL))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id("scoop")));
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry bees recipes";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (String kind : BeeTables.HIVES.keySet()) {
				hive(generators, ForestryBees.hive(kind));
			}
		}

		/** A cube with its own top, bottom and sides, in the world and as an item. */
		private static void hive(BlockModelGenerators generators, Block hive) {
			Identifier model = ModelTemplates.CUBE_BOTTOM_TOP.create(hive, TextureMapping.cubeBottomTop(hive), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(hive, BlockModelGenerators.plainVariant(model)));
			generators.registerSimpleItemModel(hive, model);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			bee(generators, ForestryBees.QUEEN, "bee_queen");
			bee(generators, ForestryBees.PRINCESS, "bee_princess");
			bee(generators, ForestryBees.DRONE, "bee_drone");
			generators.generateFlatItem(ForestryBees.SCOOP, ModelTemplates.FLAT_HANDHELD_ITEM);
		}

		/** The outline all kinds share, in the colour of the species, under the kind's own painted body, one of three by species. */
		private static void bee(ItemModelGenerators generators, Item item, String id) {
			generators.itemModelOutput.accept(item, ItemModelUtils.select(new ForestryBeesClient.LookProperty(), look(generators, id, ""),
					ItemModelUtils.when(BeeData.Look.LEPORINE.id(), look(generators, id, "_leporine")),
					ItemModelUtils.when(BeeData.Look.DARK.id(), look(generators, id, "_dark"))));
		}

		private static ItemModel.Unbaked look(ItemModelGenerators generators, String id, String suffix) {
			Identifier model = ModelTemplates.TWO_LAYERED_ITEM.create(GoodOldTimes.id("item/" + id + suffix),
					TextureMapping.layered(texture("bee_outline"), texture(id + "_body" + suffix)), generators.modelOutput);
			return ItemModelUtils.tintedModel(model, new ForestryBeesClient.SpeciesTint());
		}

		private static Material texture(String name) {
			return new Material(GoodOldTimes.id("item/" + name));
		}

		@Override
		public String getName() {
			return "Forestry bees models";
		}
	}
}
