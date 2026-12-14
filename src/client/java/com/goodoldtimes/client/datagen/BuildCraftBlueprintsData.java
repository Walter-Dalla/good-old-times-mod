package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BlueprintItem;
import com.goodoldtimes.buildcraft.BuildCraftBlueprints;
import com.goodoldtimes.buildcraft.BuildCraftBuilders;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/**
 * Data of BuildCraft's blueprints: the models, block states, loot and the five recipes of the
 * template and blueprint items and of the architect table, the builder and the library. Called from
 * {@link BuildCraftData#addProviders}.
 */
final class BuildCraftBlueprintsData {
	private BuildCraftBlueprintsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
	}

	/** The three blocks drop themselves. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(BuildCraftBlueprints.ARCHITECT_TABLE);
			dropSelf(BuildCraftBlueprints.BUILDER);
			dropSelf(BuildCraftBlueprints.BLUEPRINT_LIBRARY);
		}

		@Override
		public String getName() {
			return "BuildCraft Blueprints loot";
		}
	}

	/** The five crafting-table recipes of the blueprint items and blocks in 3.1.5, one result each. */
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
					shaped(RecipeCategory.MISC, BuildCraftBlueprints.TEMPLATE).pattern("ppp").pattern("pip").pattern("ppp")
							.define('p', Items.PAPER).define('i', Items.INK_SAC).unlockedBy("has_paper", has(Items.PAPER))
							.save(output, key("template"));
					shaped(RecipeCategory.MISC, BuildCraftBlueprints.BLUEPRINT).pattern("ppp").pattern("pip").pattern("ppp")
							.define('p', Items.PAPER).define('i', Items.LAPIS_LAZULI).unlockedBy("has_paper", has(Items.PAPER))
							.save(output, key("blueprint"));
					shaped(RecipeCategory.MISC, BuildCraftBlueprints.BUILDER_ITEM).pattern("btb").pattern("ycy").pattern("gCg")
							.define('b', Items.INK_SAC).define('t', BuildCraftBuilders.LAND_MARK_ITEM).define('y', Items.DYE.yellow())
							.define('c', Items.CRAFTING_TABLE).define('g', BuildCraftItems.DIAMOND_GEAR).define('C', Items.CHEST)
							.unlockedBy("has_diamond_gear", has(BuildCraftItems.DIAMOND_GEAR)).save(output, key("builder"));
					shaped(RecipeCategory.MISC, BuildCraftBlueprints.ARCHITECT_TABLE_ITEM).pattern("btb").pattern("ycy").pattern("gCg")
							.define('b', Items.INK_SAC).define('t', BuildCraftBuilders.LAND_MARK_ITEM).define('y', Items.DYE.yellow())
							.define('c', Items.CRAFTING_TABLE).define('g', BuildCraftItems.DIAMOND_GEAR)
							.define('C', BuildCraftBlueprints.TEMPLATE).unlockedBy("has_template", has(BuildCraftBlueprints.TEMPLATE))
							.save(output, key("architect_table"));
					shaped(RecipeCategory.MISC, BuildCraftBlueprints.BLUEPRINT_LIBRARY_ITEM).pattern("bbb").pattern("bBb").pattern("bbb")
							.define('b', BuildCraftBlueprints.BLUEPRINT).define('B', Items.BOOKSHELF)
							.unlockedBy("has_blueprint", has(BuildCraftBlueprints.BLUEPRINT)).save(output, key("blueprint_library"));
				}

				private ResourceKey<Recipe<?>> key(String id) {
					return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
				}
			};
		}

		@Override
		public String getName() {
			return "BuildCraft Blueprints recipes";
		}
	}

	/**
	 * The architect table and the builder as oriented cubes written here (front on the north face of
	 * the model, turned to {@code facing}); the library as a cube with top and side; the template and
	 * the blueprint draw their {@code _used} texture while they hold the blueprint component.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			facing(generators, BuildCraftBlueprints.ARCHITECT_TABLE, BuildCraftBlueprints.ARCHITECT_TABLE_ID);
			facing(generators, BuildCraftBlueprints.BUILDER, BuildCraftBlueprints.BUILDER_ID);
			Block library = BuildCraftBlueprints.BLUEPRINT_LIBRARY;
			Identifier model = ModelTemplates.CUBE_COLUMN.create(library,
					TextureMapping.column(TextureMapping.getBlockTexture(library, "_side"), TextureMapping.getBlockTexture(library, "_top")),
					generators.modelOutput);
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(library, BlockModelGenerators.plainVariant(model)));
			generators.registerSimpleItemModel(library, model);
		}

		/** Front, top, and the side texture on the other four faces; four facings. */
		private static void facing(BlockModelGenerators generators, Block block, String name) {
			Identifier front = sprite(block, "_front");
			Identifier side = sprite(block, "_side");
			Identifier top = sprite(block, "_top");
			Identifier model = GoodOldTimes.id("block/" + name);
			generators.modelOutput.accept(model, () -> cube(side, top, front, side, side, side));
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(block, model);
		}

		private static Identifier sprite(Block block, String suffix) {
			return TextureMapping.getBlockTexture(block, suffix).sprite();
		}

		/** A full cube, one texture per face. */
		private static JsonObject cube(Identifier down, Identifier up, Identifier north, Identifier south, Identifier west,
				Identifier east) {
			JsonObject model = new JsonObject();
			model.addProperty("parent", "minecraft:block/block");
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", west.toString());
			textures.addProperty("down", down.toString());
			textures.addProperty("up", up.toString());
			textures.addProperty("north", north.toString());
			textures.addProperty("south", south.toString());
			textures.addProperty("west", west.toString());
			textures.addProperty("east", east.toString());
			model.add("textures", textures);
			JsonObject element = new JsonObject();
			element.add("from", vector(0, 0, 0));
			element.add("to", vector(16, 16, 16));
			JsonObject faces = new JsonObject();
			for (Direction face : Direction.values()) {
				JsonObject side = new JsonObject();
				side.addProperty("texture", "#" + face.getSerializedName());
				side.addProperty("cullface", face.getSerializedName());
				faces.add(face.getSerializedName(), side);
			}
			element.add("faces", faces);
			JsonArray elements = new JsonArray();
			elements.add(element);
			model.add("elements", elements);
			return model;
		}

		private static JsonArray vector(int x, int y, int z) {
			JsonArray vector = new JsonArray();
			vector.add(x);
			vector.add(y);
			vector.add(z);
			return vector;
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			written(generators, BuildCraftBlueprints.TEMPLATE);
			written(generators, BuildCraftBlueprints.BLUEPRINT);
		}

		/** The plain texture while blank, the {@code _used} one once the stack holds the blueprint component. */
		private static void written(ItemModelGenerators generators, BlueprintItem item) {
			Identifier blank = generators.createFlatItemModel(item, ModelTemplates.FLAT_ITEM);
			Identifier used = generators.createFlatItemModel(item, "_used", ModelTemplates.FLAT_ITEM);
			generators.generateBooleanDispatch(item, ItemModelUtils.hasComponent(BlueprintItem.WRITTEN), ItemModelUtils.plainModel(used),
					ItemModelUtils.plainModel(blank));
		}

		@Override
		public String getName() {
			return "BuildCraft Blueprints models";
		}
	}
}
