package com.goodoldtimes.client.datagen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.CoreTags;

import net.fabricmc.fabric.api.biome.v1.data.BiomeModifier;
import net.fabricmc.fabric.api.biome.v1.data.BiomeModifiers;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.ClampedNormalInt;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import net.minecraft.world.level.material.Fluid;

/**
 * Data of the core, and the single writer of every block, item and fluid tag of the pack (two tag
 * providers of one registry overwrite each other's files). The block tags start with the mining
 * tags of {@link CoreBlocks#mined()}; any {@code <Mod>Data.addProviders} adds its own tags through
 * {@link #blockTag}, {@link #itemTag} and {@link #fluidTag}, which the providers read once every
 * {@code addProviders} has returned. It is also the single writer of the worldgen data (ore features, placed features,
 * biome modifiers), queued through {@link #features}, {@link #placedFeatures} and {@link #biomeModifiers},
 * and of the enchantments, queued through {@link #enchantments}.
 */
final class CoreData {
	private static final Map<TagKey<Block>, List<Block>> BLOCK_TAGS = new LinkedHashMap<>();
	private static final Map<TagKey<Item>, List<ItemLike>> ITEM_TAGS = new LinkedHashMap<>();
	private static final Map<TagKey<Item>, List<TagKey<Item>>> ITEM_TAGS_IN = new LinkedHashMap<>();
	private static final Map<TagKey<Fluid>, List<Fluid>> FLUID_TAGS = new LinkedHashMap<>();
	private static final Map<TagKey<Feature>, List<ResourceKey<Feature>>> FEATURE_TAGS = new LinkedHashMap<>();

	private static final List<Consumer<BootstrapContext<Feature>>> FEATURES = new ArrayList<>();
	private static final List<Consumer<BootstrapContext<PlacedFeature>>> PLACED_FEATURES = new ArrayList<>();
	private static final List<Consumer<BootstrapContext<BiomeModifier>>> BIOME_MODIFIERS = new ArrayList<>();
	private static final List<Consumer<BootstrapContext<Enchantment>>> ENCHANTMENTS = new ArrayList<>();

	static final ResourceKey<Feature> ORE_TIN = ResourceKey.create(Registries.FEATURE, GoodOldTimes.id("ore_tin"));
	static final ResourceKey<Feature> ORE_TIN_LARGE = ResourceKey.create(Registries.FEATURE, GoodOldTimes.id("ore_tin_large"));
	static final ResourceKey<PlacedFeature> PLACED_ORE_TIN = ResourceKey.create(Registries.PLACED_FEATURE, GoodOldTimes.id("ore_tin"));
	static final ResourceKey<PlacedFeature> PLACED_ORE_TIN_LARGE = ResourceKey.create(Registries.PLACED_FEATURE, GoodOldTimes.id("ore_tin_large"));
	static final ResourceKey<BiomeModifier> ADD_TIN_ORE = ResourceKey.create(BiomeModifiers.REGISTRY_KEY, GoodOldTimes.id("add_tin_ore"));

	/*
	 * The worldgen queues are filled here, in the class initializer, and nowhere else: Fabric runs
	 * buildRegistry on a background thread started before onInitializeDataGenerator (measured on
	 * fabric-data-generation-api-v1 28.0.14, FabricDataGenHelper.runInternal), so a queue filled
	 * from addProviders could come too late. A later <Mod>Data with ores adds one line here,
	 * calling its own static worldgen() that queues through features/placedFeatures/biomeModifiers.
	 */
	static {
		features(CoreData::tinFeatures);
		placedFeatures(CoreData::tinPlacedFeatures);
		biomeModifiers(CoreData::tinBiomeModifiers);
		Ic2ResourcesData.worldgen();
		BuildCraftData.worldgen();
		ForestryData.worldgen();
		ForestryBeesData.worldgen();
		RedPowerData.worldgen();
	}

	private CoreData() {
	}

	/**
	 * Called from {@code GoodOldTimesDataGenerator.buildRegistry}: adds the three worldgen
	 * registries and the enchantments once each, every queued bootstrap writing into them.
	 */
	static void buildRegistry(RegistrySetBuilder builder) {
		builder.add(Registries.FEATURE, context -> FEATURES.forEach(bootstrap -> bootstrap.accept(context)));
		builder.add(Registries.PLACED_FEATURE, context -> PLACED_FEATURES.forEach(bootstrap -> bootstrap.accept(context)));
		builder.add(BiomeModifiers.REGISTRY_KEY, context -> BIOME_MODIFIERS.forEach(bootstrap -> bootstrap.accept(context)));
		builder.add(Registries.ENCHANTMENT, context -> ENCHANTMENTS.forEach(bootstrap -> bootstrap.accept(context)));
	}

	/** Queues ore features (and any other feature); only from the class initializer above. */
	static void features(Consumer<BootstrapContext<Feature>> bootstrap) {
		FEATURES.add(bootstrap);
	}

	/** Queues placed features; only from the class initializer above. */
	static void placedFeatures(Consumer<BootstrapContext<PlacedFeature>> bootstrap) {
		PLACED_FEATURES.add(bootstrap);
	}

	/** Queues Fabric biome modifiers; only from the class initializer above. */
	static void biomeModifiers(Consumer<BootstrapContext<BiomeModifier>> bootstrap) {
		BIOME_MODIFIERS.add(bootstrap);
	}

	/** Queues enchantments; only from the class initializer above. */
	static void enchantments(Consumer<BootstrapContext<Enchantment>> bootstrap) {
		ENCHANTMENTS.add(bootstrap);
	}

	/**
	 * Tin veins: IndustrialCraft 2's pass (veins of 6) and RedPower 2's (veins of 8), both
	 * replacing only stone, deepslate excluded.
	 */
	private static void tinFeatures(BootstrapContext<Feature> context) {
		RuleTest stone = new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES);
		context.register(ORE_TIN, new OreFeature(stone, CoreBlocks.TIN_ORE.defaultBlockState(), 6));
		context.register(ORE_TIN_LARGE, new OreFeature(stone, CoreBlocks.TIN_ORE.defaultBlockState(), 8));
	}

	/**
	 * IndustrialCraft 2: a rounded normal count of mean 25 and deviation 5 (25.5 here, since the
	 * game truncates the sample), origins at Y 0 to 39. RedPower 2: 10 veins, origins at Y 0 to 47
	 * in its own vein code, which lifts a vein 2 to 4 blocks; Y 4 to 51 with the game's vein.
	 */
	private static void tinPlacedFeatures(BootstrapContext<PlacedFeature> context) {
		HolderGetter<Feature> features = context.lookup(Registries.FEATURE);
		context.register(PLACED_ORE_TIN, new PlacedFeature(features.getOrThrow(ORE_TIN), List.of(
				CountPlacement.of(ClampedNormalInt.of(25.5F, 5.0F, 0, 256)),
				InSquarePlacement.spread(),
				HeightRangePlacement.uniform(VerticalAnchor.absolute(0), VerticalAnchor.absolute(39)),
				BiomeFilter.biome())));
		context.register(PLACED_ORE_TIN_LARGE, new PlacedFeature(features.getOrThrow(ORE_TIN_LARGE), List.of(
				CountPlacement.of(10),
				InSquarePlacement.spread(),
				HeightRangePlacement.uniform(VerticalAnchor.absolute(4), VerticalAnchor.absolute(51)),
				BiomeFilter.biome())));
	}

	/** Both tin passes in every Overworld biome, among the underground ores. */
	private static void tinBiomeModifiers(BootstrapContext<BiomeModifier> context) {
		HolderGetter<PlacedFeature> placed = context.lookup(Registries.PLACED_FEATURE);
		HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
		context.register(ADD_TIN_ORE, BiomeModifiers.addFeatures(
				biomes.getOrThrow(BiomeTags.IS_OVERWORLD),
				HolderSet.direct(placed.getOrThrow(PLACED_ORE_TIN), placed.getOrThrow(PLACED_ORE_TIN_LARGE)),
				GenerationStep.Decoration.UNDERGROUND_ORES));
	}

	/** Called first from {@code GoodOldTimesDataGenerator}. */
	static void addProviders(FabricDataGenerator.Pack pack) {
		itemTag(CoreTags.SILVER_INGOTS, CoreItems.SILVER_INGOT);
		itemTag(CoreTags.TIN_INGOTS, CoreItems.TIN_INGOT);
		itemTag(CoreTags.BRONZE_INGOTS, CoreItems.BRONZE_INGOT);
		itemTag(ConventionalItemTags.INGOTS, CoreItems.SILVER_INGOT, CoreItems.TIN_INGOT, CoreItems.BRONZE_INGOT);
		itemTag(CoreTags.TIN_ORE_ITEMS, CoreItems.TIN_ORE);
		itemTag(ConventionalItemTags.ORES, CoreItems.TIN_ORE);
		itemTag(CoreTags.TIN_STORAGE_BLOCK_ITEMS, CoreItems.TIN_BLOCK);
		itemTag(ConventionalItemTags.STORAGE_BLOCKS, CoreItems.TIN_BLOCK);
		blockTag(CoreTags.TIN_ORES, CoreBlocks.TIN_ORE);
		blockTag(ConventionalBlockTags.ORES, CoreBlocks.TIN_ORE);
		blockTag(ConventionalBlockTags.ORES_IN_GROUND_STONE, CoreBlocks.TIN_ORE);
		blockTag(CoreTags.TIN_STORAGE_BLOCKS, CoreBlocks.TIN_BLOCK);
		blockTag(ConventionalBlockTags.STORAGE_BLOCKS, CoreBlocks.TIN_BLOCK);
		pack.addProvider(BlockTagsData::new);
		pack.addProvider(ItemTagsData::new);
		pack.addProvider(FluidTagsData::new);
		pack.addProvider(FeatureTagsData::new);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Worldgen::new);
	}

	/** Queues {@code blocks} for {@code tag}, written after the mining tags. */
	static void blockTag(TagKey<Block> tag, Block... blocks) {
		BLOCK_TAGS.computeIfAbsent(tag, key -> new ArrayList<>()).addAll(List.of(blocks));
	}

	/** Queues {@code items} for {@code tag}. */
	static void itemTag(TagKey<Item> tag, ItemLike... items) {
		ITEM_TAGS.computeIfAbsent(tag, key -> new ArrayList<>()).addAll(List.of(items));
	}

	/** Queues whole {@code tags} for {@code tag}, written after its items. With an empty list the tag exists, even with nothing in it. */
	static void itemTagsIn(TagKey<Item> tag, List<TagKey<Item>> tags) {
		ITEM_TAGS_IN.computeIfAbsent(tag, key -> new ArrayList<>()).addAll(tags);
	}

	/** Queues {@code fluids} for {@code tag}. */
	static void fluidTag(TagKey<Fluid> tag, Fluid... fluids) {
		FLUID_TAGS.computeIfAbsent(tag, key -> new ArrayList<>()).addAll(List.of(fluids));
	}

	/** Queues {@code feature} for {@code tag}. */
	static void featureTag(TagKey<Feature> tag, ResourceKey<Feature> feature) {
		FEATURE_TAGS.computeIfAbsent(tag, key -> new ArrayList<>()).add(feature);
	}

	private static TagKey<Block> toolTag(CoreBlocks.Tool tool) {
		return switch (tool) {
			case PICKAXE -> BlockTags.MINEABLE_WITH_PICKAXE;
			case AXE -> BlockTags.MINEABLE_WITH_AXE;
			case SHOVEL -> BlockTags.MINEABLE_WITH_SHOVEL;
			case HOE -> BlockTags.MINEABLE_WITH_HOE;
			case NONE -> null;
		};
	}

	private static TagKey<Block> tierTag(CoreBlocks.Tier tier) {
		return switch (tier) {
			case STONE -> BlockTags.NEEDS_STONE_TOOL;
			case IRON -> BlockTags.NEEDS_IRON_TOOL;
			case DIAMOND -> BlockTags.NEEDS_DIAMOND_TOOL;
			case ANY -> null;
		};
	}

	private static void add(Map<TagKey<Block>, Set<Block>> tags, TagKey<Block> tag, Block block) {
		if (tag != null) {
			tags.computeIfAbsent(tag, key -> new LinkedHashSet<>()).add(block);
		}
	}

	static final class BlockTagsData extends FabricTagsProvider.BlockTagsProvider {
		BlockTagsData(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected void addTags(HolderLookup.Provider registries) {
			Map<TagKey<Block>, Set<Block>> tags = new LinkedHashMap<>();
			for (CoreBlocks.Mined mined : CoreBlocks.mined()) {
				add(tags, toolTag(mined.tool()), mined.block());
				add(tags, tierTag(mined.tier()), mined.block());
			}
			BLOCK_TAGS.forEach((tag, blocks) -> blocks.forEach(block -> add(tags, tag, block)));
			tags.forEach((tag, blocks) -> {
				var builder = builder(tag);
				for (Block block : blocks) {
					builder.add(BuiltInRegistries.BLOCK.getResourceKey(block).orElseThrow());
				}
			});
		}
	}

	static final class ItemTagsData extends FabricTagsProvider.ItemTagsProvider {
		ItemTagsData(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected void addTags(HolderLookup.Provider registries) {
			ITEM_TAGS.forEach((tag, items) -> {
				Set<Item> unique = new LinkedHashSet<>();
				items.forEach(item -> unique.add(item.asItem()));
				var builder = builder(tag);
				for (Item item : unique) {
					builder.add(BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow());
				}
			});
			ITEM_TAGS_IN.forEach((tag, tags) -> {
				var builder = builder(tag);
				new LinkedHashSet<>(tags).forEach(builder::forceAddTag);
			});
		}
	}

	static final class FluidTagsData extends FabricTagsProvider.FluidTagsProvider {
		FluidTagsData(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected void addTags(HolderLookup.Provider registries) {
			FLUID_TAGS.forEach((tag, fluids) -> {
				var builder = builder(tag);
				for (Fluid fluid : new LinkedHashSet<>(fluids)) {
					builder.add(BuiltInRegistries.FLUID.getResourceKey(fluid).orElseThrow());
				}
			});
		}

		@Override
		public String getName() {
			return "Core fluid tags";
		}
	}

	static final class FeatureTagsData extends FabricTagsProvider<Feature> {
		FeatureTagsData(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, Registries.FEATURE, registries);
		}

		@Override
		protected void addTags(HolderLookup.Provider registries) {
			FEATURE_TAGS.forEach((tag, features) -> {
				var builder = builder(tag);
				features.forEach(builder::add);
			});
		}

		@Override
		public String getName() {
			return "Core feature tags";
		}
	}

	/**
	 * Tin: smelting and blasting of the ore, nine ingots (by {@code #c:ingots/tin}) to a block and the
	 * block back to nine. Bronze comes from bronze dust, in the IC2 data.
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
					Ingredient ore = Ingredient.of(CoreItems.TIN_ORE);
					SimpleCookingRecipeBuilder.smelting(ore, RecipeCategory.MISC, CookingBookCategory.MISC, CoreItems.TIN_INGOT, 0.7F, 200)
							.unlockedBy("has_tin_ore", has(CoreItems.TIN_ORE))
							.save(output, key("tin_ingot_from_smelting_tin_ore"));
					SimpleCookingRecipeBuilder.blasting(ore, RecipeCategory.MISC, CookingBookCategory.MISC, CoreItems.TIN_INGOT, 0.7F, 100)
							.unlockedBy("has_tin_ore", has(CoreItems.TIN_ORE))
							.save(output, key("tin_ingot_from_blasting_tin_ore"));
					shaped(RecipeCategory.BUILDING_BLOCKS, CoreItems.TIN_BLOCK)
							.pattern("###").pattern("###").pattern("###")
							.define('#', CoreTags.TIN_INGOTS)
							.unlockedBy("has_tin_ingot", has(CoreTags.TIN_INGOTS))
							.save(output, key("tin_block"));
					shapeless(RecipeCategory.MISC, CoreItems.TIN_INGOT, 9)
							.requires(CoreItems.TIN_BLOCK)
							.unlockedBy("has_tin_block", has(CoreItems.TIN_BLOCK))
							.save(output, key("tin_ingot_from_tin_block"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Core recipes";
		}
	}

	/**
	 * The single writer of the pack's features, placed features, biome modifiers and enchantments:
	 * every entry that {@link #buildRegistry} filled (the mod's own only). The enchantment lookup
	 * also holds the game's, so that registry is filtered by namespace.
	 */
	static final class Worldgen extends FabricDynamicRegistryProvider {
		Worldgen(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected void configure(HolderLookup.Provider registries, Entries entries) {
			entries.addAll(registries.lookupOrThrow(Registries.FEATURE));
			entries.addAll(registries.lookupOrThrow(Registries.PLACED_FEATURE));
			entries.addAll(registries.lookupOrThrow(BiomeModifiers.REGISTRY_KEY));
			registries.lookupOrThrow(Registries.ENCHANTMENT).listElements()
					.filter(enchantment -> enchantment.key().identifier().getNamespace().equals(GoodOldTimes.MOD_ID))
					.forEach(entries::add);
		}

		@Override
		public String getName() {
			return "Core worldgen";
		}
	}

	/** The tin ore and the tin block drop themselves. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(CoreBlocks.TIN_ORE);
			dropSelf(CoreBlocks.TIN_BLOCK);
		}

		@Override
		public String getName() {
			return "Core loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(CoreBlocks.TIN_ORE);
			generators.createTrivialCube(CoreBlocks.TIN_BLOCK);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(CoreItems.SILVER_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(CoreItems.TIN_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(CoreItems.BRONZE_INGOT, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Core models";
		}
	}
}
