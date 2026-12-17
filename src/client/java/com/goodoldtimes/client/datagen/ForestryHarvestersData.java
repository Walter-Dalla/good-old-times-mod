package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryHarvesters;
import com.goodoldtimes.forestry.ForestryItems;
import com.goodoldtimes.forestry.ForestrySoil;
import com.goodoldtimes.forestry.HarvesterBlock;
import com.goodoldtimes.forestry.cultivation.HarvesterKind;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

/**
 * Data of Forestry's nine harvesters: models, loot, recipes, and their place among the blocks a
 * planter never clears. Called from {@link ForestryData#addProviders}.
 */
final class ForestryHarvestersData {
	private ForestryHarvestersData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.blockTag(ForestrySoil.PLANTER_HOLY, ForestryHarvesters.BLOCKS.toArray(Block[]::new));
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/**
	 * Each harvester has glass at the centre of each side. The first three stand on a sturdy machine,
	 * the others on a logger. The rubber harvester, which nothing makes, turns into a logger.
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
					Block logger = ForestryHarvesters.block(HarvesterKind.LOGGER);
					save(HarvesterKind.LOGGER, sameCorners(HarvesterKind.LOGGER, ForestryItems.STURDY_MACHINE).define('X', Items.DIAMOND));
					save(HarvesterKind.COMBINE, sameCorners(HarvesterKind.COMBINE, ForestryItems.STURDY_MACHINE)
							.define('X', ConventionalItemTags.IRON_INGOTS));
					save(HarvesterKind.TURBARY, sameCorners(HarvesterKind.TURBARY, ForestryItems.STURDY_MACHINE).define('X', Items.CLAY_BALL));
					save(HarvesterKind.PUMPKIN_HARVESTER, around(HarvesterKind.PUMPKIN_HARVESTER, logger, "Z#X", "X#Z")
							.define('X', Items.PUMPKIN).define('Z', Items.MELON));
					save(HarvesterKind.CACTI_HARVESTER, sameCorners(HarvesterKind.CACTI_HARVESTER, logger).define('X', Items.CACTUS));
					save(HarvesterKind.MUSHROOM_PICKER, around(HarvesterKind.MUSHROOM_PICKER, logger, "X#Z", "Z#X")
							.define('X', Items.BROWN_MUSHROOM).define('Z', Items.RED_MUSHROOM));
					save(HarvesterKind.SUGAR_CANE_HARVESTER, sameCorners(HarvesterKind.SUGAR_CANE_HARVESTER, logger)
							.define('X', Items.SUGAR_CANE));
					save(HarvesterKind.INFERNAL_COMBINE, sameCorners(HarvesterKind.INFERNAL_COMBINE, logger).define('X', Items.NETHER_WART));

					Block rubber = ForestryHarvesters.block(HarvesterKind.RUBBER_HARVESTER);
					shapeless(RecipeCategory.MISC, logger).requires(rubber)
							.unlockedBy("has_rubber_harvester", has(rubber))
							.save(output, key("logger_from_rubber_harvester"));
				}

				private ShapedRecipeBuilder sameCorners(HarvesterKind kind, ItemLike centre) {
					return around(kind, centre, "X#X", "X#X");
				}

				/** The machine in the middle, glass at its four sides and the corners still to define. */
				private ShapedRecipeBuilder around(HarvesterKind kind, ItemLike centre, String top, String bottom) {
					return shaped(RecipeCategory.MISC, ForestryHarvesters.block(kind)).pattern(top).pattern("#Y#").pattern(bottom)
							.define('#', Items.GLASS).define('Y', centre)
							.unlockedBy("has_machine", has(centre));
				}

				private void save(HarvesterKind kind, ShapedRecipeBuilder recipe) {
					recipe.save(output, key(kind.id()));
				}

				private ResourceKey<Recipe<?>> key(String name) {
					return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(name));
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry harvesters recipes";
		}
	}

	/** Each harvester drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			ForestryHarvesters.BLOCKS.forEach(this::dropSelf);
		}

		@Override
		public String getName() {
			return "Forestry harvesters loot";
		}
	}

	/** A cube with a sprite for each face, {@code block/<id>_<face>}, that never turns; its particles are of the bottom, as in 1.2.5. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (HarvesterBlock block : ForestryHarvesters.BLOCKS) {
				TextureMapping faces = new TextureMapping()
						.put(TextureSlot.UP, TextureMapping.getBlockTexture(block, "_top"))
						.put(TextureSlot.DOWN, TextureMapping.getBlockTexture(block, "_bottom"))
						.put(TextureSlot.NORTH, TextureMapping.getBlockTexture(block, "_north"))
						.put(TextureSlot.SOUTH, TextureMapping.getBlockTexture(block, "_south"))
						.put(TextureSlot.WEST, TextureMapping.getBlockTexture(block, "_west"))
						.put(TextureSlot.EAST, TextureMapping.getBlockTexture(block, "_east"))
						.put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(block, "_bottom"));
				Identifier cube = ModelTemplates.CUBE.create(block, faces, generators.modelOutput);
				generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(cube)));
				generators.registerSimpleItemModel(block, cube);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Forestry harvesters models";
		}
	}
}
