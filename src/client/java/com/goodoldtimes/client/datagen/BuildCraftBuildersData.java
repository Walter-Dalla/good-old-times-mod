package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftBuilders;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.FillerBlock;
import com.goodoldtimes.buildcraft.LandMarkBlock;
import com.goodoldtimes.buildcraft.PathMarkBlock;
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
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/**
 * Data of BuildCraft Builders: the models, block states, loot and recipes of the two marks and the
 * filler. Called from {@link BuildCraftData#addProviders}.
 */
final class BuildCraftBuildersData {
	private BuildCraftBuildersData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
	}

	/** Every block drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(BuildCraftBuilders.LAND_MARK);
			dropSelf(BuildCraftBuilders.PATH_MARK);
			dropSelf(BuildCraftBuilders.FILLER);
		}

		@Override
		public String getName() {
			return "BuildCraft Builders loot";
		}
	}

	/** The three crafting-table recipes of 3.1.5: the two marks and the filler. */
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
					shaped(RecipeCategory.MISC, BuildCraftBuilders.LAND_MARK_ITEM).pattern("l").pattern("r")
							.define('l', Items.LAPIS_LAZULI).define('r', Items.REDSTONE_TORCH)
							.unlockedBy("has_lapis_lazuli", has(Items.LAPIS_LAZULI)).save(output, key("land_mark"));
					shaped(RecipeCategory.MISC, BuildCraftBuilders.PATH_MARK_ITEM).pattern("g").pattern("r")
							.define('g', Items.DYE.green()).define('r', Items.REDSTONE_TORCH)
							.unlockedBy("has_green_dye", has(Items.DYE.green())).save(output, key("path_mark"));
					shaped(RecipeCategory.MISC, BuildCraftBuilders.FILLER_ITEM).pattern("btb").pattern("ycy").pattern("gCg")
							.define('b', Items.INK_SAC).define('t', BuildCraftBuilders.LAND_MARK_ITEM).define('y', Items.DYE.yellow())
							.define('c', Items.CRAFTING_TABLE).define('g', BuildCraftItems.GOLD_GEAR).define('C', Items.CHEST)
							.unlockedBy("has_land_mark", has(BuildCraftBuilders.LAND_MARK_ITEM)).save(output, key("filler"));
				}

				private ResourceKey<Recipe<?>> key(String id) {
					return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
				}
			};
		}

		@Override
		public String getName() {
			return "BuildCraft Builders recipes";
		}
	}

	/**
	 * The marks as a thin post written here (its foot on the support, pointing up, turned to
	 * {@code facing}; the path mark has a second model for {@code active}, whose faces but the top
	 * one use the active sprite) and the filler as a cube with its working variant. The marks' items
	 * are flat, from the block sprite.
	 */
	static final class Models extends FabricModelProvider {
		/** Width of the post and its length, in sixteenths of a block, as the post's collision shape. */
		private static final double LOW = 8 - 2.4;
		private static final double HIGH = 8 + 2.4;
		private static final double LENGTH = 10.4;

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier landSprite = sprite(BuildCraftBuilders.LAND_MARK, "");
			Identifier land = GoodOldTimes.id("block/land_mark");
			generators.modelOutput.accept(land, () -> post(landSprite, landSprite));
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(BuildCraftBuilders.LAND_MARK)
					.with(PropertyDispatch.initial(LandMarkBlock.FACING).generate(facing -> turned(land, facing))));

			Identifier pathSprite = sprite(BuildCraftBuilders.PATH_MARK, "");
			Identifier activeSprite = sprite(BuildCraftBuilders.PATH_MARK, "_active");
			Identifier path = GoodOldTimes.id("block/path_mark");
			Identifier pathActive = GoodOldTimes.id("block/path_mark_active");
			generators.modelOutput.accept(path, () -> post(pathSprite, pathSprite));
			generators.modelOutput.accept(pathActive, () -> post(activeSprite, pathSprite));
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(BuildCraftBuilders.PATH_MARK)
					.with(PropertyDispatch.initial(PathMarkBlock.FACING, PathMarkBlock.ACTIVE)
							.generate((facing, active) -> turned(active ? pathActive : path, facing))));

			Block filler = BuildCraftBuilders.FILLER;
			Identifier side = sprite(filler, "_side");
			Identifier idle = GoodOldTimes.id("block/filler");
			Identifier working = GoodOldTimes.id("block/filler_active");
			generators.modelOutput.accept(idle, () -> cube(sprite(filler, "_bottom"), sprite(filler, "_top"), side));
			generators.modelOutput.accept(working, () -> cube(sprite(filler, "_bottom_active"), sprite(filler, "_top_active"), side));
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(filler)
					.with(PropertyDispatch.initial(FillerBlock.ACTIVE)
							.select(false, BlockModelGenerators.plainVariant(idle))
							.select(true, BlockModelGenerators.plainVariant(working))));
			generators.registerSimpleItemModel(filler, idle);
		}

		/** The model, an upward post, turned so that its tip points to {@code facing}. */
		private static MultiVariant turned(Identifier model, Direction facing) {
			MultiVariant up = BlockModelGenerators.plainVariant(model);
			return switch (facing) {
				case UP -> up;
				case DOWN -> up.with(BlockModelGenerators.X_ROT_180);
				case NORTH -> up.with(BlockModelGenerators.X_ROT_90);
				case EAST -> up.with(BlockModelGenerators.X_ROT_90).with(BlockModelGenerators.Y_ROT_90);
				case SOUTH -> up.with(BlockModelGenerators.X_ROT_90).with(BlockModelGenerators.Y_ROT_180);
				case WEST -> up.with(BlockModelGenerators.X_ROT_90).with(BlockModelGenerators.Y_ROT_270);
			};
		}

		private static Identifier sprite(Block block, String suffix) {
			return TextureMapping.getBlockTexture(block, suffix).sprite();
		}

		/** The post: {@code side} on the four long faces and the foot, {@code tip} on the top face. */
		private static JsonObject post(Identifier side, Identifier tip) {
			JsonObject model = new JsonObject();
			model.addProperty("parent", "minecraft:block/block");
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", side.toString());
			textures.addProperty("side", side.toString());
			textures.addProperty("tip", tip.toString());
			model.add("textures", textures);
			JsonObject element = new JsonObject();
			element.add("from", vector(LOW, 0, LOW));
			element.add("to", vector(HIGH, LENGTH, HIGH));
			JsonObject faces = new JsonObject();
			for (Direction face : Direction.values()) {
				JsonObject entry = new JsonObject();
				entry.addProperty("texture", face == Direction.UP ? "#tip" : "#side");
				faces.add(face.getSerializedName(), entry);
			}
			element.add("faces", faces);
			JsonArray elements = new JsonArray();
			elements.add(element);
			model.add("elements", elements);
			return model;
		}

		/** A full cube: {@code bottom} down, {@code top} up, {@code side} on the other four faces. */
		private static JsonObject cube(Identifier bottom, Identifier top, Identifier side) {
			JsonObject model = new JsonObject();
			model.addProperty("parent", "minecraft:block/block");
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", side.toString());
			textures.addProperty("bottom", bottom.toString());
			textures.addProperty("top", top.toString());
			textures.addProperty("side", side.toString());
			model.add("textures", textures);
			JsonObject element = new JsonObject();
			element.add("from", vector(0, 0, 0));
			element.add("to", vector(16, 16, 16));
			JsonObject faces = new JsonObject();
			for (Direction face : Direction.values()) {
				JsonObject entry = new JsonObject();
				entry.addProperty("texture", switch (face) {
					case DOWN -> "#bottom";
					case UP -> "#top";
					default -> "#side";
				});
				entry.addProperty("cullface", face.getSerializedName());
				faces.add(face.getSerializedName(), entry);
			}
			element.add("faces", faces);
			JsonArray elements = new JsonArray();
			elements.add(element);
			model.add("elements", elements);
			return model;
		}

		private static JsonArray vector(double x, double y, double z) {
			JsonArray vector = new JsonArray();
			vector.add(x);
			vector.add(y);
			vector.add(z);
			return vector;
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			flat(generators, BuildCraftBuilders.LAND_MARK_ITEM, BuildCraftBuilders.LAND_MARK);
			flat(generators, BuildCraftBuilders.PATH_MARK_ITEM, BuildCraftBuilders.PATH_MARK);
		}

		private static void flat(ItemModelGenerators generators, Item item, Block block) {
			Identifier model = ModelTemplates.FLAT_ITEM.create(item, TextureMapping.layer0(TextureMapping.getBlockTexture(block)),
					generators.modelOutput);
			generators.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
		}

		@Override
		public String getName() {
			return "BuildCraft Builders models";
		}
	}
}
