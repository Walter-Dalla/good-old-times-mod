package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.FlaxBlock;
import com.goodoldtimes.redpower.RedPowerPlants;
import com.goodoldtimes.redpower.world.FlaxRule;

import net.fabricmc.fabric.api.biome.v1.data.BiomeModifier;
import net.fabricmc.fabric.api.biome.v1.data.BiomeModifiers;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FeatureTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.SimpleBlockFeature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.BlockPredicateFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.OffsetPlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Data of RedPower 2's plants, added from {@link RedPowerData}. */
final class RedPowerPlantsData {
	/** {@code minecraft:small_flowers}, item side: the game has a constant only for the block side. */
	private static final TagKey<Item> SMALL_FLOWER_ITEMS = TagKey.create(Registries.ITEM, BlockTags.SMALL_FLOWERS.location());

	static final ResourceKey<Feature> INDIGO_FLOWER = ResourceKey.create(Registries.FEATURE, GoodOldTimes.id("indigo_flower"));
	static final ResourceKey<PlacedFeature> INDIGO_FLOWER_PLAINS = placed("indigo_flower_plains");
	static final ResourceKey<PlacedFeature> INDIGO_FLOWER_WOODS = placed("indigo_flower_woods");
	static final ResourceKey<BiomeModifier> ADD_INDIGO_FLOWER_PLAINS = modifier("add_indigo_flower_plains");
	static final ResourceKey<BiomeModifier> ADD_INDIGO_FLOWER_WOODS = modifier("add_indigo_flower_woods");

	private RedPowerPlantsData() {
	}

	/** Queues into {@link CoreData}; called only from its static initializer, through {@link RedPowerData#worldgen}. */
	static void worldgen() {
		CoreData.features(context -> context.register(INDIGO_FLOWER,
				new SimpleBlockFeature(BlockStateProvider.of(RedPowerPlants.INDIGO_FLOWER))));
		CoreData.placedFeatures(RedPowerPlantsData::placedFeatures);
		CoreData.biomeModifiers(RedPowerPlantsData::biomeModifiers);
	}

	private static void placedFeatures(BootstrapContext<PlacedFeature> context) {
		context.register(INDIGO_FLOWER_PLAINS, scattered(context, 4));
		context.register(INDIGO_FLOWER_WOODS, scattered(context, 1));
	}

	/**
	 * {@code patches} points of the chunk at Y 0 to 127, each with 64 tries around it, up to 7 blocks
	 * sideways and 3 up or down, denser near the point: the game's flower patch, at 1.2.5's heights.
	 */
	private static PlacedFeature scattered(BootstrapContext<PlacedFeature> context, int patches) {
		return new PlacedFeature(context.lookup(Registries.FEATURE).getOrThrow(INDIGO_FLOWER), List.of(
				CountPlacement.of(patches),
				InSquarePlacement.spread(),
				HeightRangePlacement.uniform(VerticalAnchor.absolute(0), VerticalAnchor.absolute(127)),
				BiomeFilter.biome(),
				CountPlacement.of(64),
				OffsetPlacement.ofTriangle(7, 3),
				BlockPredicateFilter.forPredicate(BlockPredicate.ONLY_IN_AIR_PREDICATE)));
	}

	private static void biomeModifiers(BootstrapContext<BiomeModifier> context) {
		HolderGetter<PlacedFeature> placed = context.lookup(Registries.PLACED_FEATURE);
		HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
		context.register(ADD_INDIGO_FLOWER_PLAINS, BiomeModifiers.addFeatures(HolderSet.direct(biomes.getOrThrow(Biomes.PLAINS)),
				HolderSet.direct(placed.getOrThrow(INDIGO_FLOWER_PLAINS)), GenerationStep.Decoration.VEGETAL_DECORATION));
		context.register(ADD_INDIGO_FLOWER_WOODS, BiomeModifiers.addFeatures(
				HolderSet.direct(biomes.getOrThrow(Biomes.FOREST), biomes.getOrThrow(Biomes.JUNGLE)),
				HolderSet.direct(placed.getOrThrow(INDIGO_FLOWER_WOODS)), GenerationStep.Decoration.VEGETAL_DECORATION));
	}

	private static ResourceKey<PlacedFeature> placed(String id) {
		return ResourceKey.create(Registries.PLACED_FEATURE, GoodOldTimes.id(id));
	}

	private static ResourceKey<BiomeModifier> modifier(String id) {
		return ResourceKey.create(BiomeModifiers.REGISTRY_KEY, GoodOldTimes.id(id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.blockTag(BlockTags.SMALL_FLOWERS, RedPowerPlants.INDIGO_FLOWER);
		CoreData.featureTag(FeatureTags.CAN_SPAWN_FROM_BONE_MEAL, INDIGO_FLOWER);
		CoreData.itemTag(SMALL_FLOWER_ITEMS, RedPowerPlants.INDIGO_FLOWER_ITEM);
		CoreData.itemTag(ConventionalItemTags.BLUE_DYES, RedPowerPlants.INDIGO_DYE);
		CoreData.itemTag(ConventionalItemTags.DYES, RedPowerPlants.INDIGO_DYE);
		CoreData.itemTag(ItemTags.SHEEP_WOOL_DYES, RedPowerPlants.INDIGO_DYE);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** The flower gives two indigo dyes; the dye makes blue wool and the mixed dyes that blue makes. */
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
					shapeless(RecipeCategory.MISC, RedPowerPlants.INDIGO_DYE, 2).requires(RedPowerPlants.INDIGO_FLOWER_ITEM)
							.unlockedBy("has_indigo_flower", has(RedPowerPlants.INDIGO_FLOWER_ITEM)).save(output, key("indigo_dye"));
					save(withIndigo(RecipeCategory.BUILDING_BLOCKS, Items.WOOL.blue(), 1).requires(ItemTags.WOOL),
							"blue_wool_from_indigo_dye");
					save(withIndigo(RecipeCategory.MISC, Items.DYE.lightBlue(), 2).requires(Items.DYE.white()),
							"light_blue_dye_from_indigo_dye");
					save(withIndigo(RecipeCategory.MISC, Items.DYE.cyan(), 2).requires(Items.DYE.green()), "cyan_dye_from_indigo_dye");
					save(withIndigo(RecipeCategory.MISC, Items.DYE.purple(), 2).requires(Items.DYE.red()), "purple_dye_from_indigo_dye");
					save(withIndigo(RecipeCategory.MISC, Items.DYE.magenta(), 3).requires(Items.DYE.red()).requires(Items.DYE.pink()),
							"magenta_dye_from_indigo_dye_and_pink");
					save(withIndigo(RecipeCategory.MISC, Items.DYE.magenta(), 4).requires(Items.DYE.red()).requires(Items.DYE.red())
							.requires(Items.DYE.white()), "magenta_dye_from_indigo_dye_and_white");
				}

				private ShapelessRecipeBuilder withIndigo(RecipeCategory category, ItemLike result, int count) {
					return shapeless(category, result, count).requires(RedPowerPlants.INDIGO_DYE);
				}

				private void save(ShapelessRecipeBuilder recipe, String id) {
					recipe.unlockedBy("has_indigo_dye", has(RedPowerPlants.INDIGO_DYE)).save(output, key(id));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower plants recipes";
		}
	}

	/** The indigo flower drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(RedPowerPlants.INDIGO_FLOWER);
		}

		@Override
		public String getName() {
			return "RedPower plants loot";
		}
	}

	/** The flower is a cross, its item the flat block texture; flax has the crop model, one texture per age. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createCrossBlockWithDefaultItem(RedPowerPlants.INDIGO_FLOWER, BlockModelGenerators.PlantType.NOT_TINTED);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(RedPowerPlants.FLAX)
					.with(PropertyDispatch.initial(FlaxBlock.AGE).generate(age -> BlockModelGenerators.plainVariant(flax(generators, age)))));
		}

		private static Identifier flax(BlockModelGenerators generators, int age) {
			String look = switch (age) {
				case FlaxRule.LOWER_HALF -> "_bottom";
				case FlaxRule.UPPER_HALF -> "_top";
				default -> "_stage" + age;
			};
			return ModelTemplates.CROP.createWithSuffix(RedPowerPlants.FLAX, look,
					TextureMapping.crop(TextureMapping.getBlockTexture(RedPowerPlants.FLAX, look)), generators.modelOutput);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(RedPowerPlants.INDIGO_DYE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerPlants.FLAX_SEEDS, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "RedPower plants models";
		}
	}
}
