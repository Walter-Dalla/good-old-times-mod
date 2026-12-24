package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.forestry.BogEarthBlock;
import com.goodoldtimes.forestry.BogEarthRule;
import com.goodoldtimes.forestry.ForestryFluids;
import com.goodoldtimes.forestry.ForestryItems;
import com.goodoldtimes.forestry.ForestryResources;

import net.fabricmc.fabric.api.biome.v1.data.BiomeModifier;
import net.fabricmc.fabric.api.biome.v1.data.BiomeModifiers;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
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
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Data of Forestry: the models, loot, tags and recipes of the world resources, the parts and the
 * fluid buckets, and the apatite generation. Called from {@code GoodOldTimesDataGenerator}; the
 * worldgen from {@link CoreData}'s static initializer.
 */
final class ForestryData {
	static final TagKey<Item> BRONZE_GEARS = itemTag("gears/bronze");
	static final TagKey<Item> COPPER_GEARS = itemTag("gears/copper");
	static final TagKey<Item> TIN_GEARS = itemTag("gears/tin");
	static final TagKey<Item> APATITE_GEMS = itemTag("gems/apatite");
	static final TagKey<Item> ASH_DUSTS = itemTag("dusts/ash");
	static final TagKey<Item> APATITE_ORE_ITEMS = itemTag("ores/apatite");
	static final TagKey<Block> APATITE_ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/apatite"));

	/** Apatite veins tried per chunk. */
	static final int APATITE_VEINS = 8;
	/** Blocks per apatite vein. */
	static final int APATITE_VEIN_SIZE = 8;
	/** Lowest and highest origin height of an apatite vein, absolute, as in 1.2.5. */
	static final int APATITE_MIN_Y = 16;
	static final int APATITE_MAX_Y = 91;

	static final ResourceKey<Feature> ORE_APATITE = ResourceKey.create(Registries.FEATURE, GoodOldTimes.id("ore_apatite"));
	static final ResourceKey<PlacedFeature> PLACED_ORE_APATITE = ResourceKey.create(Registries.PLACED_FEATURE, GoodOldTimes.id("ore_apatite"));
	static final ResourceKey<BiomeModifier> ADD_APATITE_ORE = ResourceKey.create(BiomeModifiers.REGISTRY_KEY, GoodOldTimes.id("add_apatite_ore"));

	private ForestryData() {
	}

	/**
	 * Queues the apatite generation through {@link CoreData#features}, {@link CoreData#placedFeatures}
	 * and {@link CoreData#biomeModifiers}; called only from the static initializer of {@link CoreData}.
	 */
	static void worldgen() {
		CoreData.features(ForestryData::features);
		CoreData.placedFeatures(ForestryData::placedFeatures);
		CoreData.biomeModifiers(ForestryData::biomeModifiers);
	}

	/** Apatite veins of 8 with the game's vein, in common stone only. */
	private static void features(BootstrapContext<Feature> context) {
		context.register(ORE_APATITE, new OreFeature(new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES),
				ForestryResources.APATITE_ORE.defaultBlockState(), APATITE_VEIN_SIZE));
	}

	/** Eight veins per chunk, each on a random column of the chunk, origin uniform from Y 16 to 91. */
	private static void placedFeatures(BootstrapContext<PlacedFeature> context) {
		context.register(PLACED_ORE_APATITE, new PlacedFeature(context.lookup(Registries.FEATURE).getOrThrow(ORE_APATITE), List.of(
				CountPlacement.of(APATITE_VEINS),
				InSquarePlacement.spread(),
				HeightRangePlacement.uniform(VerticalAnchor.absolute(APATITE_MIN_Y), VerticalAnchor.absolute(APATITE_MAX_Y)),
				BiomeFilter.biome())));
	}

	/** The apatite veins in every Overworld biome, among the underground ores. */
	private static void biomeModifiers(BootstrapContext<BiomeModifier> context) {
		context.register(ADD_APATITE_ORE, BiomeModifiers.addFeatures(
				context.lookup(Registries.BIOME).getOrThrow(BiomeTags.IS_OVERWORLD),
				HolderSet.direct(context.lookup(Registries.PLACED_FEATURE).getOrThrow(PLACED_ORE_APATITE)),
				GenerationStep.Decoration.UNDERGROUND_ORES));
	}

	private static TagKey<Item> itemTag(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(BRONZE_GEARS, ForestryItems.BRONZE_GEAR);
		CoreData.itemTag(COPPER_GEARS, ForestryItems.COPPER_GEAR);
		CoreData.itemTag(TIN_GEARS, ForestryItems.TIN_GEAR);
		CoreData.itemTag(APATITE_GEMS, ForestryResources.APATITE);
		CoreData.itemTag(ASH_DUSTS, ForestryResources.ASH);
		CoreData.itemTag(APATITE_ORE_ITEMS, ForestryResources.APATITE_ORE_ITEM);
		CoreData.blockTag(APATITE_ORES, ForestryResources.APATITE_ORE);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
		ForestryEnergyData.addProviders(pack);
		ForestryGeneratorData.addProviders(pack);
		ForestryContainersData.addProviders(pack);
		ForestryRecipesData.addProviders(pack);
		ForestryBottlingData.addProviders(pack);
		ForestryBrewingData.addProviders(pack);
		ForestryWorkshopData.addProviders(pack);
		ForestrySoilData.addProviders(pack);
		ForestryPlantersData.addProviders(pack);
		ForestryHarvestersData.addProviders(pack);
		ForestryMillsData.addProviders(pack);
		ForestryBeeProductsData.addProviders(pack);
		ForestryBeesData.addProviders(pack);
		ForestryApiaryData.addProviders(pack);
		ForestryApiaristData.addProviders(pack);
		ForestryBackpacksData.addProviders(pack);
		ForestryCratesData.addProviders(pack);
		ForestryGearData.addProviders(pack);
	}

	/**
	 * The recipes of the base, all shaped 3 x 3 on the crafting table, metals by tag: bog earth,
	 * Forestry's fertilizer and compost (each also from ash), the sturdy machine, the three gears
	 * around BuildCraft's stone gear and the wrench. The furnace turns peat into ash (furnace only,
	 * its 200 ticks, no experience). No bronze ingot (off in the pack) and no bituminous peat (it
	 * needs propolis, a later part).
	 */
	static final class Recipes extends FabricRecipeProvider {
		/** Ticks of the peat to ash smelting: the furnace's own time. */
		static final int PEAT_SMELTING_TICKS = 200;

		Recipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					save(shaped(ForestryResources.BOG_EARTH_ITEM, 6, "DSD", "SWS", "DSD").define('D', Items.DIRT).define('S', Items.SAND)
							.define('W', Items.WATER_BUCKET).unlockedBy("has_dirt", has(Items.DIRT)), "bog_earth");
					save(shaped(ForestryResources.FORESTRY_FERTILIZER, 8, " S ", " A ", " S ").define('S', Items.SAND)
							.define('A', ForestryResources.APATITE).unlockedBy("has_apatite", has(ForestryResources.APATITE)), "forestry_fertilizer");
					save(shaped(ForestryResources.FORESTRY_FERTILIZER, 2, "AAA", "ASA", "AAA").define('A', ForestryResources.ASH)
							.define('S', Items.SAND).unlockedBy("has_ash", has(ForestryResources.ASH)), "forestry_fertilizer_from_ash");
					save(shaped(ForestryResources.COMPOST, 4, " W ", "WDW", " W ").define('W', Items.WHEAT).define('D', Items.DIRT)
							.unlockedBy("has_wheat", has(Items.WHEAT)), "compost");
					save(shaped(ForestryResources.COMPOST, 1, " A ", "ADA", " A ").define('A', ForestryResources.ASH).define('D', Items.DIRT)
							.unlockedBy("has_ash", has(ForestryResources.ASH)), "compost_from_ash");
					save(shaped(ForestryItems.STURDY_MACHINE, 1, "BBB", "B B", "BBB").define('B', CoreTags.BRONZE_INGOTS)
							.unlockedBy("has_bronze_ingot", has(CoreTags.BRONZE_INGOTS)), "sturdy_machine");
					gear(ForestryItems.BRONZE_GEAR, CoreTags.BRONZE_INGOTS, "bronze_gear");
					gear(ForestryItems.COPPER_GEAR, ConventionalItemTags.COPPER_INGOTS, "copper_gear");
					gear(ForestryItems.TIN_GEAR, CoreTags.TIN_INGOTS, "tin_gear");
					save(shaped(ForestryItems.WRENCH, 1, "B B", " B ", " B ").define('B', CoreTags.BRONZE_INGOTS)
							.unlockedBy("has_bronze_ingot", has(CoreTags.BRONZE_INGOTS)), "forestry_wrench");
					SimpleCookingRecipeBuilder.smelting(Ingredient.of(ForestryResources.PEAT), RecipeCategory.MISC, CookingBookCategory.MISC,
									ForestryResources.ASH, 0.0F, PEAT_SMELTING_TICKS)
							.unlockedBy("has_peat", has(ForestryResources.PEAT))
							.save(output, key("ash_from_smelting_peat"));
				}

				/** A gear: four of {@code metal} in a plus around BuildCraft's stone gear. */
				private void gear(Item result, TagKey<Item> metal, String id) {
					save(shaped(result, 1, " I ", "IGI", " I ").define('I', metal).define('G', BuildCraftItems.STONE_GEAR)
							.unlockedBy("has_stone_gear", has(BuildCraftItems.STONE_GEAR)), id);
				}

				private ShapedRecipeBuilder shaped(ItemLike result, int count, String top, String middle, String bottom) {
					return shaped(RecipeCategory.MISC, result, count).pattern(top).pattern(middle).pattern(bottom);
				}

				private void save(ShapedRecipeBuilder builder, String id) {
					builder.save(output, key(id));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Forestry recipes";
		}
	}

	/**
	 * The apatite ore drops one apatite (no Fortune bonus), or itself with Silk Touch. Bog earth at
	 * the last maturity drops one peat and one dirt, else one fresh bog earth.
	 */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(ForestryResources.APATITE_ORE, createSilkTouchDispatchTable(ForestryResources.APATITE_ORE,
					applyExplosionDecay(ForestryResources.APATITE_ORE, LootItem.lootTableItem(ForestryResources.APATITE))));
			add(ForestryResources.BOG_EARTH, LootTable.lootTable()
					.withPool(bogEarthPool(ForestryResources.PEAT, mature()))
					.withPool(bogEarthPool(Items.DIRT, mature()))
					.withPool(bogEarthPool(ForestryResources.BOG_EARTH_ITEM, mature().invert())));
		}

		/** Bog earth at {@link BogEarthRule#MAX_MATURITY}. */
		private LootItemCondition.Builder mature() {
			return MatchBlock.blockMatches(blocks, ForestryResources.BOG_EARTH,
					StatePropertiesPredicate.Builder.properties().hasProperty(BogEarthBlock.MATURITY, BogEarthRule.MAX_MATURITY));
		}

		private LootPool.Builder bogEarthPool(ItemLike item, LootItemCondition.Builder condition) {
			return applyExplosionCondition(ForestryResources.BOG_EARTH, LootPool.lootPool()
					.setRolls(ContextIntProviders.exactly(1))
					.when(condition)
					.add(LootItem.lootTableItem(item)));
		}

		@Override
		public String getName() {
			return "Forestry loot";
		}
	}

	/**
	 * The apatite ore is a plain cube. Bog earth shows {@code block/bog_earth} below the last
	 * maturity and {@code block/bog_earth_mature} at it; its item is the fresh look. The items are flat.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(ForestryResources.APATITE_ORE);
			BogEarthBlock bog = ForestryResources.BOG_EARTH;
			Identifier fresh = ModelTemplates.CUBE_ALL.create(bog, TextureMapping.cube(bog), generators.modelOutput);
			Identifier mature = ModelTemplates.CUBE_ALL.createWithSuffix(bog, "_mature",
					TextureMapping.cube(TextureMapping.getBlockTexture(bog, "_mature")), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(bog).with(PropertyDispatch.initial(BogEarthBlock.MATURITY)
					.generate(maturity -> BlockModelGenerators.plainVariant(maturity >= BogEarthRule.MAX_MATURITY ? mature : fresh))));
			generators.registerSimpleItemModel(bog, fresh);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : new Item[] {ForestryResources.APATITE, ForestryResources.PEAT, ForestryResources.BITUMINOUS_PEAT,
					ForestryResources.ASH, ForestryResources.FORESTRY_FERTILIZER, ForestryResources.COMPOST, ForestryItems.BRONZE_GEAR,
					ForestryItems.COPPER_GEAR, ForestryItems.TIN_GEAR, ForestryItems.STURDY_MACHINE, ForestryItems.WRENCH,
					ForestryFluids.BIOMASS_BUCKET, ForestryFluids.BIOFUEL_BUCKET}) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "Forestry models";
		}
	}
}
