package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.FlaxBlock;
import com.goodoldtimes.redpower.RedPowerPlants;
import com.goodoldtimes.redpower.world.FlaxRule;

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
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

/** Data of RedPower 2's plants, added from {@link RedPowerData}. */
final class RedPowerPlantsData {
	/** {@code minecraft:small_flowers}, item side: the game has a constant only for the block side. */
	private static final TagKey<Item> SMALL_FLOWER_ITEMS = TagKey.create(Registries.ITEM, BlockTags.SMALL_FLOWERS.location());

	private RedPowerPlantsData() {
	}

	/** Queues into {@link CoreData}; called only from its static initializer, through {@link RedPowerData#worldgen}. */
	static void worldgen() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.blockTag(BlockTags.SMALL_FLOWERS, RedPowerPlants.INDIGO_FLOWER);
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
