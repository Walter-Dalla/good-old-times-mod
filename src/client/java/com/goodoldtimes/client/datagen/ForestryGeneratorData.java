package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryGenerator;
import com.goodoldtimes.forestry.ForestryItems;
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

/**
 * Data of Forestry's bio generator: its models, loot and recipe. Called from {@link ForestryData#addProviders}.
 */
final class ForestryGeneratorData {
	private ForestryGeneratorData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/**
	 * The generator, shaped 3 x 3 on the crafting table: gold ingots down the left and right
	 * columns, glass at the top and bottom centre, a sturdy machine in the middle.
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
					shaped(RecipeCategory.MISC, ForestryGenerator.ITEM).pattern("X#X").pattern("XYX").pattern("X#X")
							.define('#', Items.GLASS).define('X', Items.GOLD_INGOT).define('Y', ForestryItems.STURDY_MACHINE)
							.unlockedBy("has_sturdy_machine", has(ForestryItems.STURDY_MACHINE))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(ForestryGenerator.ID)));
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry generator recipes";
		}
	}

	/** The generator drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(ForestryGenerator.BLOCK);
		}

		@Override
		public String getName() {
			return "Forestry generator loot";
		}
	}

	/**
	 * The generator in the world has a model with no elements, {@code block/bio_generator_particle}
	 * (only the particle of its body sheet), for every facing: its block entity renderer draws the
	 * whole machine, turned by the facing. The item shows the machine upright with both tanks empty,
	 * {@code block/bio_generator}: a 16 x 4 x 16 plate at the bottom and one at the top, and between
	 * them, 12 wide and 16 high, the resource tank (6 deep, the north half) and the product tank (6
	 * deep, the south half). The sheets are 64 x 32 box unwraps: a box of width w, height h and depth
	 * d has its bottom at (d, 0), its top at (d + w, 0) and its four sides in a row from (0, d), each
	 * h high.
	 */
	static final class Models extends FabricModelProvider {
		/** Sheet width and height in pixels. */
		private static final int SHEET_WIDTH = 64;
		private static final int SHEET_HEIGHT = 32;

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier particle = GoodOldTimes.id("block/" + ForestryGenerator.ID + "_particle");
			Identifier whole = GoodOldTimes.id("block/" + ForestryGenerator.ID);
			generators.modelOutput.accept(particle, Models::particleModel);
			generators.modelOutput.accept(whole, Models::wholeModel);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(ForestryGenerator.BLOCK,
					BlockModelGenerators.plainVariant(particle)));
			generators.registerSimpleItemModel(ForestryGenerator.BLOCK, whole);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		private static String sheet(String name) {
			return GoodOldTimes.id("block/" + ForestryGenerator.ID + "_" + name).toString();
		}

		/** Only the particle: the body's sheet. */
		private static JsonObject particleModel() {
			JsonObject model = new JsonObject();
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", sheet("base"));
			model.add("textures", textures);
			return model;
		}

		/** The two plates and the two empty tanks, upright. */
		private static JsonObject wholeModel() {
			JsonObject model = new JsonObject();
			model.addProperty("parent", "minecraft:block/block");
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", sheet("base"));
			textures.addProperty("base", sheet("base"));
			textures.addProperty("resource", sheet("tank_empty"));
			textures.addProperty("product", sheet("tank_product_empty"));
			model.add("textures", textures);
			JsonArray elements = new JsonArray();
			elements.add(box("#base", 0, 0, 0, 16, 4, 16));
			elements.add(box("#base", 0, 12, 0, 16, 4, 16));
			elements.add(box("#resource", 2, 0, 2, 12, 16, 6));
			elements.add(box("#product", 2, 0, 8, 12, 16, 6));
			model.add("elements", elements);
			return model;
		}

		/**
		 * A box at ({@code x}, {@code y}, {@code z}) of {@code w} x {@code h} x {@code d} pixels,
		 * textured with the unwrap of {@code texture} from the sheet's corner.
		 */
		private static JsonObject box(String texture, int x, int y, int z, int w, int h, int d) {
			JsonObject element = new JsonObject();
			element.add("from", vector(x, y, z));
			element.add("to", vector(x + w, y + h, z + d));
			JsonObject faces = new JsonObject();
			face(faces, Direction.DOWN, texture, d, 0, w, d);
			face(faces, Direction.UP, texture, d + w, 0, w, d);
			face(faces, Direction.WEST, texture, 0, d, d, h);
			face(faces, Direction.NORTH, texture, d, d, w, h);
			face(faces, Direction.EAST, texture, d + w, d, d, h);
			face(faces, Direction.SOUTH, texture, d + w + d, d, w, h);
			element.add("faces", faces);
			return element;
		}

		/** One face showing the sheet's rectangle at pixel ({@code u}, {@code v}), {@code width} x {@code height}. */
		private static void face(JsonObject faces, Direction face, String texture, int u, int v, int width, int height) {
			JsonArray uv = new JsonArray();
			uv.add(16.0F * u / SHEET_WIDTH);
			uv.add(16.0F * v / SHEET_HEIGHT);
			uv.add(16.0F * (u + width) / SHEET_WIDTH);
			uv.add(16.0F * (v + height) / SHEET_HEIGHT);
			JsonObject entry = new JsonObject();
			entry.add("uv", uv);
			entry.addProperty("texture", texture);
			faces.add(face.getSerializedName(), entry);
		}

		private static JsonArray vector(int x, int y, int z) {
			JsonArray vector = new JsonArray();
			vector.add(x);
			vector.add(y);
			vector.add(z);
			return vector;
		}

		@Override
		public String getName() {
			return "Forestry generator models";
		}
	}
}
