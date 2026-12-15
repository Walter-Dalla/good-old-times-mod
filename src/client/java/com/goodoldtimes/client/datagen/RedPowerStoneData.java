package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.MarbleFeature;
import com.goodoldtimes.redpower.RedPowerStone;
import com.goodoldtimes.redpower.VolcanoFeature;

import net.fabricmc.fabric.api.biome.v1.data.BiomeModifier;
import net.fabricmc.fabric.api.biome.v1.data.BiomeModifiers;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.WeightedListInt;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Data of RedPower 2's stones: recipes, loot and models of the blocks of {@link RedPowerStone}, and
 * the marble and the volcano in the world generation. Added from {@link RedPowerData}.
 */
final class RedPowerStoneData {
	static final ResourceKey<Feature> MARBLE = ResourceKey.create(Registries.FEATURE, GoodOldTimes.id("marble"));
	static final ResourceKey<PlacedFeature> PLACED_MARBLE = ResourceKey.create(Registries.PLACED_FEATURE, GoodOldTimes.id("marble"));
	static final ResourceKey<Feature> VOLCANO = ResourceKey.create(Registries.FEATURE, GoodOldTimes.id("volcano"));
	static final ResourceKey<PlacedFeature> PLACED_VOLCANO = ResourceKey.create(Registries.PLACED_FEATURE, GoodOldTimes.id("volcano"));
	static final ResourceKey<BiomeModifier> ADD_REDPOWER_STONE = ResourceKey.create(BiomeModifiers.REGISTRY_KEY, GoodOldTimes.id("add_redpower_stone"));

	private RedPowerStoneData() {
	}

	/** Queues into {@link CoreData}; called only from its static initializer, through {@link RedPowerData#worldgen}. */
	static void worldgen() {
		CoreData.features(RedPowerStoneData::features);
		CoreData.placedFeatures(RedPowerStoneData::placedFeatures);
		CoreData.biomeModifiers(RedPowerStoneData::biomeModifiers);
	}

	private static void features(BootstrapContext<Feature> context) {
		context.register(MARBLE, new MarbleFeature());
		context.register(VOLCANO, new VolcanoFeature());
	}

	/**
	 * Both on random columns of the chunk. Marble: four tries, origin uniform from Y 32 to 63.
	 * Volcano: one try in 8 of 10 chunks, four in 1 and nine in 1; origin uniform from Y -64 to -33,
	 * the lowest 32 blocks of today's world as 1.2.5's Y 0 to 31 were of its own.
	 */
	private static void placedFeatures(BootstrapContext<PlacedFeature> context) {
		HolderGetter<Feature> features = context.lookup(Registries.FEATURE);
		context.register(PLACED_MARBLE, new PlacedFeature(features.getOrThrow(MARBLE), List.of(
				CountPlacement.of(4),
				InSquarePlacement.spread(),
				HeightRangePlacement.uniform(VerticalAnchor.absolute(32), VerticalAnchor.absolute(63)),
				BiomeFilter.biome())));
		WeightedList<IntProvider> tries = WeightedList.<IntProvider>builder()
				.add(ConstantInt.of(1), 8).add(ConstantInt.of(4), 1).add(ConstantInt.of(9), 1).build();
		context.register(PLACED_VOLCANO, new PlacedFeature(features.getOrThrow(VOLCANO), List.of(
				CountPlacement.of(new WeightedListInt(tries)),
				InSquarePlacement.spread(),
				HeightRangePlacement.uniform(VerticalAnchor.absolute(-64), VerticalAnchor.absolute(-33)),
				BiomeFilter.biome())));
	}

	/** Every Overworld biome, among the underground ores. */
	private static void biomeModifiers(BootstrapContext<BiomeModifier> context) {
		HolderGetter<PlacedFeature> placed = context.lookup(Registries.PLACED_FEATURE);
		context.register(ADD_REDPOWER_STONE, BiomeModifiers.addFeatures(
				context.lookup(Registries.BIOME).getOrThrow(BiomeTags.IS_OVERWORLD),
				HolderSet.direct(placed.getOrThrow(PLACED_MARBLE), placed.getOrThrow(PLACED_VOLCANO)),
				GenerationStep.Decoration.UNDERGROUND_ORES));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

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
					SimpleCookingRecipeBuilder.smelting(Ingredient.of(RedPowerStone.BASALT_COBBLESTONE_ITEM), RecipeCategory.MISC, CookingBookCategory.MISC,
									RedPowerStone.BASALT_ITEM, 0.1F, 200)
							.unlockedBy("has_basalt_cobblestone", has(RedPowerStone.BASALT_COBBLESTONE_ITEM))
							.save(output, key("basalt_from_smelting_basalt_cobblestone"));
					shaped(RecipeCategory.MISC, RedPowerStone.MARBLE_BRICK_ITEM, 4).pattern("MM").pattern("MM")
							.define('M', RedPowerStone.MARBLE_ITEM)
							.unlockedBy("has_marble", has(RedPowerStone.MARBLE_ITEM))
							.save(output, key("marble_brick"));
					shaped(RecipeCategory.MISC, RedPowerStone.BASALT_BRICK_ITEM, 4).pattern("BB").pattern("BB")
							.define('B', RedPowerStone.BASALT_ITEM)
							.unlockedBy("has_basalt", has(RedPowerStone.BASALT_ITEM))
							.save(output, key("basalt_brick"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower stone recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(RedPowerStone.MARBLE);
			add(RedPowerStone.BASALT, createSingleItemTableWithSilkTouch(RedPowerStone.BASALT, RedPowerStone.BASALT_COBBLESTONE_ITEM));
			dropSelf(RedPowerStone.MARBLE_BRICK);
			dropSelf(RedPowerStone.BASALT_COBBLESTONE);
			dropSelf(RedPowerStone.BASALT_BRICK);
		}

		@Override
		public String getName() {
			return "RedPower stone loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(RedPowerStone.MARBLE);
			generators.createTrivialCube(RedPowerStone.BASALT);
			generators.createTrivialCube(RedPowerStone.MARBLE_BRICK);
			generators.createTrivialCube(RedPowerStone.BASALT_COBBLESTONE);
			generators.createTrivialCube(RedPowerStone.BASALT_BRICK);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "RedPower stone models";
		}
	}
}
