package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.EngineBlock;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.OilDepositFeature;
import com.goodoldtimes.client.core.UprightTurn;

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
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Data of BuildCraft: the recipes of the gears, the wrench and the engines, the engines' loot, the
 * models of the items, the engines and the oil block, the oil's fluid tag, and the oil in the
 * world generation. The pipes' data is in {@link BuildCraftTransportData}, added from here.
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
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		BuildCraftTransportData.addProviders(pack);
		BuildCraftFactoryData.addProviders(pack);
		BuildCraftBuildersData.addProviders(pack);
		BuildCraftBlueprintsData.addProviders(pack);
		BuildCraftSiliconData.addProviders(pack);
	}

	/** Each engine drops itself, mined with or without a tool. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (EngineKind kind : EngineKind.values()) {
				dropSelf(BuildCraftEnergy.block(kind));
			}
		}

		@Override
		public String getName() {
			return "BuildCraft loot";
		}
	}

	/** The crafting-table recipes of BuildCraft 3.1.5, shaped 3 × 3. */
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
					save(shaped(BuildCraftItems.WOODEN_GEAR, " S ", "S S", " S ").define('S', Items.STICK)
							.unlockedBy("has_stick", has(Items.STICK)), "wooden_gear");
					gear(BuildCraftItems.STONE_GEAR, Items.COBBLESTONE, BuildCraftItems.WOODEN_GEAR, "stone_gear");
					gear(BuildCraftItems.IRON_GEAR, Items.IRON_INGOT, BuildCraftItems.STONE_GEAR, "iron_gear");
					gear(BuildCraftItems.GOLD_GEAR, Items.GOLD_INGOT, BuildCraftItems.IRON_GEAR, "gold_gear");
					gear(BuildCraftItems.DIAMOND_GEAR, Items.DIAMOND, BuildCraftItems.GOLD_GEAR, "diamond_gear");
					save(shaped(BuildCraftItems.WRENCH, "I I", " G ", " I ").define('I', Items.IRON_INGOT)
							.define('G', BuildCraftItems.STONE_GEAR)
							.unlockedBy("has_stone_gear", has(BuildCraftItems.STONE_GEAR)), "buildcraft_wrench");
					save(engine(EngineKind.REDSTONE, BuildCraftItems.WOODEN_GEAR).define('w', ItemTags.PLANKS), EngineKind.REDSTONE.id());
					save(engine(EngineKind.STEAM, BuildCraftItems.STONE_GEAR).define('w', Items.COBBLESTONE), EngineKind.STEAM.id());
					save(engine(EngineKind.COMBUSTION, BuildCraftItems.IRON_GEAR).define('w', Items.IRON_INGOT), EngineKind.COMBUSTION.id());
				}

				/** An engine: three of its material ({@code w}, defined by the caller) on top, glass in the middle, a piston between two gears below. */
				private ShapedRecipeBuilder engine(EngineKind kind, Item gear) {
					return shaped(BuildCraftEnergy.item(kind), "www", " g ", "GpG").define('g', Items.GLASS).define('p', Items.PISTON)
							.define('G', gear).unlockedBy("has_gear", has(gear));
				}

				/** A gear from four of {@code material} around the gear before it. */
				private void gear(Item result, ItemLike material, Item previous, String id) {
					save(shaped(result, " I ", "IGI", " I ").define('I', material).define('G', previous)
							.unlockedBy("has_previous_gear", has(previous)), id);
				}

				private ShapedRecipeBuilder shaped(ItemLike result, String top, String middle, String bottom) {
					return shaped(RecipeCategory.MISC, result).pattern(top).pattern(middle).pattern(bottom);
				}

				private void save(ShapedRecipeBuilder builder, String id) {
					builder.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id)));
				}
			};
		}

		@Override
		public String getName() {
			return "BuildCraft recipes";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		/**
		 * The oil block as the game does the water: a blockstate over a model with only a particle, the
		 * still sprite. Each engine in the world: its hand-written base slab {@code block/<kind>_base},
		 * pointing up, turned by {@code facing} (the block entity renderer draws the moving parts);
		 * the item shows the whole engine, {@code block/<kind>}.
		 */
		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (EngineKind kind : EngineKind.values()) {
				Identifier model = GoodOldTimes.id("block/" + kind.id());
				Identifier base = GoodOldTimes.id("block/" + kind.id() + "_base");
				generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(BuildCraftEnergy.block(kind),
						BlockModelGenerators.plainVariant(base)).with(PropertyDispatch.modify(EngineBlock.FACING).generate(UprightTurn::variant)));
				generators.registerSimpleItemModel(BuildCraftEnergy.block(kind), model);
			}
			TextureMapping particle = TextureMapping.particle(new Material(GoodOldTimes.id("block/oil_still")));
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(BuildCraftFluids.OIL_BLOCK,
					BlockModelGenerators.plainVariant(ModelTemplates.PARTICLE_ONLY.create(BuildCraftFluids.OIL_BLOCK, particle,
							generators.modelOutput))));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item gear : BuildCraftItems.GEARS) {
				generators.generateFlatItem(gear, ModelTemplates.FLAT_ITEM);
			}
			generators.generateFlatItem(BuildCraftItems.WRENCH, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(BuildCraftFluids.OIL_BUCKET, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(BuildCraftFluids.FUEL_BUCKET, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "BuildCraft models";
		}
	}
}
