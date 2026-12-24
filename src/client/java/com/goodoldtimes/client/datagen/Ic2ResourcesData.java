package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.RubberTreeFeature;
import com.goodoldtimes.ic2.RubberWoodBlock;
import com.goodoldtimes.ic2.RubberWoodBlock.Resin;

import net.fabricmc.fabric.api.biome.v1.data.BiomeModifier;
import net.fabricmc.fabric.api.biome.v1.data.BiomeModifiers;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.ClampedNormalInt;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.WeightedListInt;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Data of the IndustrialCraft 2 world resources: the rubber tree's tags, loot, models and
 * generation, the recipes of its wood, of rubber and of the treetap. Called from
 * {@link Ic2Data#addProviders}; the worldgen from {@link CoreData}'s static initializer.
 */
final class Ic2ResourcesData {
	/** A mined rubber wood that grew with its tree drops a sticky resin on one chance in this many. */
	static final int WOOD_RESIN_CHANCE = 6;
	/** Rubber leaves drop a sapling on one chance in this many. */
	static final int LEAVES_SAPLING_CHANCE = 35;
	/** A broken resin sheet gives its resin back with this chance. */
	static final float SHEET_RESIN_CHANCE = 0.8F;
	/** {@code minecraft:logs_that_burn}, block side: the game has a constant only for the item side. */
	private static final TagKey<Block> LOGS_THAT_BURN = TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("logs_that_burn"));
	private static final TagKey<Block> URANIUM_ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/uranium"));
	static final TagKey<Item> URANIUM_ORE_ITEMS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ores/uranium"));
	static final TagKey<Item> URANIUM_RAW_MATERIALS = TagKey.create(Registries.ITEM,
			Identifier.fromNamespaceAndPath("c", "raw_materials/uranium"));

	static final ResourceKey<Feature> ORE_URANIUM = ResourceKey.create(Registries.FEATURE, GoodOldTimes.id("ore_uranium"));
	static final ResourceKey<PlacedFeature> PLACED_ORE_URANIUM = ResourceKey.create(Registries.PLACED_FEATURE, GoodOldTimes.id("ore_uranium"));
	static final ResourceKey<BiomeModifier> ADD_URANIUM_ORE = ResourceKey.create(BiomeModifiers.REGISTRY_KEY, GoodOldTimes.id("add_uranium_ore"));

	private Ic2ResourcesData() {
	}

	/**
	 * Queues the IndustrialCraft 2 worldgen through {@link CoreData#features}, {@link CoreData#placedFeatures}
	 * and {@link CoreData#biomeModifiers}; called only from the static initializer of {@link CoreData}.
	 */
	static void worldgen() {
		CoreData.features(Ic2ResourcesData::features);
		CoreData.placedFeatures(Ic2ResourcesData::placedFeatures);
		CoreData.biomeModifiers(Ic2ResourcesData::biomeModifiers);
	}

	/** The rubber tree, the feature the sapling grows and the world generation places; uranium veins of 3 in stone only. */
	private static void features(BootstrapContext<Feature> context) {
		context.register(Ic2Resources.RUBBER_TREE, new RubberTreeFeature());
		context.register(ORE_URANIUM, new OreFeature(new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES), Ic2Resources.URANIUM_ORE.defaultBlockState(), 3));
	}

	/**
	 * One placed feature per biome group: a chunk passes the rarity, then tries the tree a weighted
	 * number of times, each on a random column of the chunk at the surface (the first air above the
	 * highest block, as 1.2.5 walked down to it).
	 */
	private static void placedFeatures(BootstrapContext<PlacedFeature> context) {
		HolderGetter<Feature> features = context.lookup(Registries.FEATURE);
		// 1.2.5 rounded a normal of mean 20 and deviation sqrt(20); the game truncates, hence 20.5.
		context.register(PLACED_ORE_URANIUM, new PlacedFeature(features.getOrThrow(ORE_URANIUM), List.of(
				CountPlacement.of(ClampedNormalInt.of(20.5F, (float) Math.sqrt(20.0), 0, 256)),
				InSquarePlacement.spread(),
				HeightRangePlacement.uniform(VerticalAnchor.absolute(0), VerticalAnchor.absolute(63)),
				BiomeFilter.biome())));
		Holder<Feature> tree = features.getOrThrow(Ic2Resources.RUBBER_TREE);
		for (TreeGroup group : TreeGroup.values()) {
			WeightedList.Builder<IntProvider> count = WeightedList.builder();
			group.weights().forEach((trees, weight) -> count.add(ConstantInt.of(trees), weight));
			context.register(group.placed(), new PlacedFeature(tree, List.of(
					RarityFilter.onAverageOnceEvery(group.rarity()),
					CountPlacement.of(new WeightedListInt(count.build())),
					InSquarePlacement.spread(),
					HeightmapPlacement.onHeightmap(Heightmap.Types.WORLD_SURFACE),
					BiomeFilter.biome())));
		}
	}

	/**
	 * The uranium veins in every Overworld biome, among the underground ores; each rubber tree biome
	 * tag adds its group's trees among the vegetation, the jungle sharing the forest's.
	 */
	private static void biomeModifiers(BootstrapContext<BiomeModifier> context) {
		HolderGetter<PlacedFeature> placed = context.lookup(Registries.PLACED_FEATURE);
		HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
		context.register(ADD_URANIUM_ORE, BiomeModifiers.addFeatures(biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
				HolderSet.direct(placed.getOrThrow(PLACED_ORE_URANIUM)), GenerationStep.Decoration.UNDERGROUND_ORES));
		addTrees(context, "add_rubber_tree_taiga", biomes.getOrThrow(BiomeTags.IS_TAIGA), placed.getOrThrow(TreeGroup.TAIGA.placed()));
		addTrees(context, "add_rubber_tree_forest", biomes.getOrThrow(BiomeTags.IS_FOREST), placed.getOrThrow(TreeGroup.FOREST.placed()));
		addTrees(context, "add_rubber_tree_jungle", biomes.getOrThrow(BiomeTags.IS_JUNGLE), placed.getOrThrow(TreeGroup.FOREST.placed()));
		addTrees(context, "add_rubber_tree_swamp", biomes.getOrThrow(ConventionalBiomeTags.IS_SWAMP), placed.getOrThrow(TreeGroup.SWAMP.placed()));
	}

	private static void addTrees(BootstrapContext<BiomeModifier> context, String id, HolderSet<Biome> biomes, Holder<PlacedFeature> trees) {
		context.register(ResourceKey.create(BiomeModifiers.REGISTRY_KEY, GoodOldTimes.id(id)),
				BiomeModifiers.addFeatures(biomes, HolderSet.direct(trees), GenerationStep.Decoration.VEGETAL_DECORATION));
	}

	/**
	 * The trees per chunk of 1.2.5, by biome group. 1.2.5 drew a number n of trees (taiga 0 to 2,
	 * forest or jungle 1 to 5, swamp 5 to 14), tried a cluster on a chance of 2n in 100, and the
	 * cluster tried n trees. Here a chunk passes on one chance in {@code rarity} and then tries n
	 * trees, n drawn with weight n (the bigger n, the likelier the cluster) and 0 filling the rest:
	 * the same chance of each n per chunk as in 1.2.5.
	 */
	enum TreeGroup {
		TAIGA("rubber_tree_taiga", 50, Map.of(1, 1, 2, 2)),
		FOREST("rubber_tree_forest", 10, Map.of(0, 10, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5)),
		SWAMP("rubber_tree_swamp", 5, swampWeights());

		private final ResourceKey<PlacedFeature> placed;
		private final int rarity;
		private final Map<Integer, Integer> weights;

		TreeGroup(String id, int rarity, Map<Integer, Integer> weights) {
			this.placed = ResourceKey.create(Registries.PLACED_FEATURE, GoodOldTimes.id(id));
			this.rarity = rarity;
			this.weights = new TreeMap<>(weights);
		}

		ResourceKey<PlacedFeature> placed() {
			return placed;
		}

		int rarity() {
			return rarity;
		}

		/** Trees tried in a chunk that passed the rarity, and the weight of each count. */
		Map<Integer, Integer> weights() {
			return weights;
		}

		private static Map<Integer, Integer> swampWeights() {
			Map<Integer, Integer> weights = new TreeMap<>();
			weights.put(0, 5);
			for (int trees = 5; trees <= 14; trees++) {
				weights.put(trees, trees);
			}
			return weights;
		}
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.blockTag(BlockTags.LOGS, Ic2Resources.RUBBER_WOOD);
		CoreData.blockTag(LOGS_THAT_BURN, Ic2Resources.RUBBER_WOOD);
		CoreData.blockTag(BlockTags.LEAVES, Ic2Resources.RUBBER_LEAVES);
		CoreData.blockTag(BlockTags.SAPLINGS, Ic2Resources.RUBBER_SAPLING);
		CoreData.itemTag(ItemTags.LOGS, Ic2Resources.RUBBER_WOOD_ITEM);
		CoreData.itemTag(ItemTags.LOGS_THAT_BURN, Ic2Resources.RUBBER_WOOD_ITEM);
		CoreData.itemTag(ItemTags.LEAVES, Ic2Resources.RUBBER_LEAVES_ITEM);
		CoreData.itemTag(ItemTags.SAPLINGS, Ic2Resources.RUBBER_SAPLING_ITEM);
		CoreData.blockTag(URANIUM_ORES, Ic2Resources.URANIUM_ORE);
		CoreData.blockTag(ConventionalBlockTags.ORES, Ic2Resources.URANIUM_ORE);
		CoreData.blockTag(ConventionalBlockTags.ORES_IN_GROUND_STONE, Ic2Resources.URANIUM_ORE);
		CoreData.itemTag(URANIUM_ORE_ITEMS, Ic2Resources.URANIUM_ORE_ITEM);
		CoreData.itemTag(ConventionalItemTags.ORES, Ic2Resources.URANIUM_ORE_ITEM);
		CoreData.itemTag(URANIUM_RAW_MATERIALS, Ic2Resources.URANIUM_DROP);
		CoreData.itemTag(ConventionalItemTags.RAW_MATERIALS, Ic2Resources.URANIUM_DROP);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/**
	 * 1.2.5's two recipes of the rubber wood: the furnace turns it into one jungle log (no
	 * experience, the furnace's 200 ticks) and the crafting grid into three jungle planks. The
	 * furnace also turns sticky resin into rubber (furnace only, no experience), and any planks make
	 * the treetap.
	 */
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
					SimpleCookingRecipeBuilder.smelting(Ingredient.of(Ic2Resources.RUBBER_WOOD_ITEM), RecipeCategory.MISC,
									CookingBookCategory.BLOCKS, Items.JUNGLE_LOG, 0.0F, 200)
							.unlockedBy("has_rubber_wood", has(Ic2Resources.RUBBER_WOOD_ITEM))
							.save(output, key("jungle_log_from_smelting_rubber_wood"));
					shapeless(RecipeCategory.BUILDING_BLOCKS, Items.JUNGLE_PLANKS, 3)
							.requires(Ic2Resources.RUBBER_WOOD_ITEM)
							.unlockedBy("has_rubber_wood", has(Ic2Resources.RUBBER_WOOD_ITEM))
							.save(output, key("jungle_planks_from_rubber_wood"));
					SimpleCookingRecipeBuilder.smelting(Ingredient.of(Ic2Resources.STICKY_RESIN), RecipeCategory.MISC,
									CookingBookCategory.MISC, Ic2Resources.RUBBER, 0.0F, 200)
							.unlockedBy("has_sticky_resin", has(Ic2Resources.STICKY_RESIN))
							.save(output, key("rubber_from_smelting_sticky_resin"));
					shaped(RecipeCategory.TOOLS, Ic2Resources.TREETAP)
							.pattern(" P ").pattern("PPP").pattern("P  ")
							.define('P', ItemTags.PLANKS)
							.unlockedBy("has_planks", has(ItemTags.PLANKS))
							.save(output, key("treetap"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 resource recipes";
		}
	}

	/**
	 * The rubber wood drops itself, plus a sticky resin on one chance in six when it grew with its
	 * tree; the leaves drop themselves to shears, else a sapling on one chance in 35; the sapling
	 * drops itself; the resin sheet gives its resin back on four chances in five. The uranium ore
	 * drops one uranium (no Fortune bonus), or itself with Silk Touch.
	 */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(Ic2Resources.RUBBER_WOOD, createSingleItemTable(Ic2Resources.RUBBER_WOOD)
					.withPool(applyExplosionCondition(Ic2Resources.RUBBER_WOOD, LootPool.lootPool()
							.setRolls(ContextIntProviders.exactly(1))
							.when(MatchBlock.blockMatches(blocks, Ic2Resources.RUBBER_WOOD,
									StatePropertiesPredicate.Builder.properties().hasProperty(RubberWoodBlock.RESIN, Resin.NONE)).invert())
							.when(LootItemRandomChanceCondition.randomChance(1.0F / WOOD_RESIN_CHANCE))
							.add(LootItem.lootTableItem(Ic2Resources.STICKY_RESIN)))));
			add(Ic2Resources.RUBBER_LEAVES, createShearsDispatchTable(Ic2Resources.RUBBER_LEAVES,
					applyExplosionCondition(Ic2Resources.RUBBER_LEAVES, LootItem.lootTableItem(Ic2Resources.RUBBER_SAPLING))
							.when(LootItemRandomChanceCondition.randomChance(1.0F / LEAVES_SAPLING_CHANCE))));
			dropSelf(Ic2Resources.RUBBER_SAPLING);
			add(Ic2Resources.URANIUM_ORE, createSilkTouchDispatchTable(Ic2Resources.URANIUM_ORE,
					applyExplosionDecay(Ic2Resources.URANIUM_ORE, LootItem.lootTableItem(Ic2Resources.URANIUM_DROP))));
			add(Ic2Resources.RESIN_SHEET, LootTable.lootTable().withPool(applyExplosionCondition(Ic2Resources.RESIN_SHEET, LootPool.lootPool()
					.setRolls(ContextIntProviders.exactly(1))
					.add(LootItem.lootTableItem(Ic2Resources.STICKY_RESIN)
							.when(LootItemRandomChanceCondition.randomChance(SHEET_RESIN_CHANCE))))));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 resource loot";
		}
	}

	/**
	 * The rubber wood has one model per look: the plain log (rings on top and bottom, bark around)
	 * and the log with a wet or a dry hole on its north face, turned to {@code facing}. The leaves
	 * are the game's oak leaves in its birch colour, the sapling a cross. The resin sheet is the game's two-pixel snow
	 * layer with its own texture. The treetap is held like a tool.
	 */
	static final class Models extends FabricModelProvider {
		/** The game's two-pixel layer, {@code minecraft:block/snow_height2}, retextured. */
		private static final ModelTemplate RESIN_SHEET = new ModelTemplate(Optional.of(Identifier.withDefaultNamespace("block/snow_height2")),
				Optional.empty(), TextureSlot.TEXTURE, TextureSlot.PARTICLE);

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			rubberWood(generators);
			generators.createTintedLeaves(Ic2Resources.RUBBER_LEAVES,
					TexturedModel.LEAVES.updateTexture(mapping -> mapping.put(TextureSlot.ALL, TextureMapping.getBlockTexture(Blocks.OAK_LEAVES))),
					FoliageColor.FOLIAGE_BIRCH);
			generators.createCrossBlockWithDefaultItem(Ic2Resources.RUBBER_SAPLING, BlockModelGenerators.PlantType.NOT_TINTED);
			generators.createTrivialCube(Ic2Resources.URANIUM_ORE);
			Identifier sheet = RESIN_SHEET.create(Ic2Resources.RESIN_SHEET,
					new TextureMapping().put(TextureSlot.TEXTURE, TextureMapping.getBlockTexture(Ic2Resources.RESIN_SHEET))
							.put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(Ic2Resources.RESIN_SHEET)),
					generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(Ic2Resources.RESIN_SHEET, BlockModelGenerators.plainVariant(sheet)));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ic2Resources.TREETAP, ModelTemplates.FLAT_HANDHELD_ITEM);
			generators.generateFlatItem(Ic2Resources.STICKY_RESIN, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Resources.RUBBER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Resources.URANIUM_DROP, ModelTemplates.FLAT_ITEM);
		}

		private static void rubberWood(BlockModelGenerators generators) {
			RubberWoodBlock block = Ic2Resources.RUBBER_WOOD;
			Material top = TextureMapping.getBlockTexture(block, "_top");
			Material side = TextureMapping.getBlockTexture(block);
			Identifier plain = ModelTemplates.CUBE_COLUMN.create(block,
					new TextureMapping().put(TextureSlot.END, top).put(TextureSlot.SIDE, side), generators.modelOutput);
			Identifier wet = ModelTemplates.CUBE.createWithSuffix(block, "_wet", hole(top, side, "_wet"), generators.modelOutput);
			Identifier dry = ModelTemplates.CUBE.createWithSuffix(block, "_dry", hole(top, side, "_dry"), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
					.with(PropertyDispatch.initial(RubberWoodBlock.RESIN, RubberWoodBlock.FACING).generate((resin, facing) -> switch (resin) {
						case NONE, NATURAL -> BlockModelGenerators.plainVariant(plain);
						case WET -> turned(wet, facing);
						case DRY -> turned(dry, facing);
					})));
			generators.registerSimpleItemModel(block, plain);
		}

		/** Rings on top and bottom, the hole on the north face, bark on the other three. */
		private static TextureMapping hole(Material top, Material side, String look) {
			Material hole = TextureMapping.getBlockTexture(Ic2Resources.RUBBER_WOOD, look);
			return new TextureMapping()
					.put(TextureSlot.UP, top)
					.put(TextureSlot.DOWN, top)
					.put(TextureSlot.NORTH, hole)
					.put(TextureSlot.SOUTH, side)
					.put(TextureSlot.EAST, side)
					.put(TextureSlot.WEST, side)
					.put(TextureSlot.PARTICLE, side);
		}

		/** The north-facing hole model turned to {@code facing}. */
		private static MultiVariant turned(Identifier model, Direction facing) {
			MultiVariant north = BlockModelGenerators.plainVariant(model);
			return switch (facing) {
				case EAST -> north.with(BlockModelGenerators.Y_ROT_90);
				case SOUTH -> north.with(BlockModelGenerators.Y_ROT_180);
				case WEST -> north.with(BlockModelGenerators.Y_ROT_270);
				default -> north;
			};
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 resource models";
		}
	}
}
