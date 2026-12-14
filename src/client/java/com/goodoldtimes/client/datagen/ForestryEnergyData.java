package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.forestry.ForestryEnergy;
import com.goodoldtimes.forestry.ForestryEngineKind;
import com.goodoldtimes.forestry.ForestryItems;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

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
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/**
 * Data of Forestry's engines: their models, loot and recipes. Called from {@link ForestryData#addProviders}.
 */
final class ForestryEnergyData {
	private ForestryEnergyData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/**
	 * Each engine, shaped 3 x 3 on the crafting table: three of its metal (by tag) on top, glass in
	 * the middle, a piston between two of its gears below. Bronze makes the biogas engine, copper
	 * the peat-fired one, tin the electrical one.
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
					engine(ForestryEngineKind.BIOGAS, CoreTags.BRONZE_INGOTS, ForestryItems.BRONZE_GEAR);
					engine(ForestryEngineKind.PEAT_FIRED, ConventionalItemTags.COPPER_INGOTS, ForestryItems.COPPER_GEAR);
					engine(ForestryEngineKind.ELECTRICAL, CoreTags.TIN_INGOTS, ForestryItems.TIN_GEAR);
				}

				private void engine(ForestryEngineKind kind, TagKey<Item> metal, Item gear) {
					shaped(RecipeCategory.MISC, ForestryEnergy.item(kind)).pattern("###").pattern(" X ").pattern("YVY")
							.define('#', metal).define('X', Items.GLASS).define('Y', gear).define('V', Items.PISTON)
							.unlockedBy("has_gear", has(gear))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(kind.id())));
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry energy recipes";
		}
	}

	/** Each engine drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (ForestryEngineKind kind : ForestryEngineKind.values()) {
				dropSelf(ForestryEnergy.block(kind));
			}
		}

		@Override
		public String getName() {
			return "Forestry energy loot";
		}
	}

	/**
	 * Each engine in the world: its boiler, {@code block/<kind>_base}, pointing up and turned by
	 * {@code facing} (the block entity renderer draws the moving parts). The item shows the whole
	 * engine pointing up at rest, {@code block/<kind>}: boiler, cool trunk and piston. The sheets are
	 * 64 x 32 box unwraps: a box of width w, height h and depth d has its bottom at (d, 0), its top at
	 * (d + w, 0) and its four sides in a row from (0, d), each h high.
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
			for (ForestryEngineKind kind : ForestryEngineKind.values()) {
				Identifier base = GoodOldTimes.id("block/" + kind.id() + "_base");
				Identifier whole = GoodOldTimes.id("block/" + kind.id());
				generators.modelOutput.accept(base, () -> baseModel(kind));
				generators.modelOutput.accept(whole, () -> wholeModel(kind));
				generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(ForestryEnergy.block(kind),
						BlockModelGenerators.plainVariant(base)).with(BlockModelGenerators.ROTATIONS_COLUMN_WITH_FACING));
				generators.registerSimpleItemModel(ForestryEnergy.block(kind), whole);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		/** The boiler alone: 16 x 6 x 16 at the bottom. */
		private static JsonObject baseModel(ForestryEngineKind kind) {
			JsonObject model = model(kind);
			JsonArray elements = new JsonArray();
			elements.add(boiler());
			model.add("elements", elements);
			return model;
		}

		/** The boiler, the trunk (8 x 12 x 8, from 4 up) and the piston at rest (12 x 4 x 12, on the boiler). */
		private static JsonObject wholeModel(ForestryEngineKind kind) {
			JsonObject model = model(kind);
			model.getAsJsonObject("textures").addProperty("trunk", GoodOldTimes.id("block/forestry_engine_trunk_low").toString());
			model.getAsJsonObject("textures").addProperty("piston", GoodOldTimes.id("block/" + kind.id() + "_piston").toString());
			JsonArray elements = new JsonArray();
			elements.add(boiler());
			// the trunk's bottom is inside the boiler, the piston's bottom lies on the boiler's top
			elements.add(box("#trunk", 4, 4, 4, 8, 12, 8, Direction.DOWN));
			elements.add(box("#piston", 2, 6, 2, 12, 4, 12, Direction.DOWN));
			model.add("elements", elements);
			return model;
		}

		private static JsonObject model(ForestryEngineKind kind) {
			String base = GoodOldTimes.id("block/" + kind.id() + "_base").toString();
			JsonObject model = new JsonObject();
			model.addProperty("parent", "minecraft:block/block");
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", base);
			textures.addProperty("base", base);
			model.add("textures", textures);
			return model;
		}

		private static JsonObject boiler() {
			JsonObject boiler = box("#base", 0, 0, 0, 16, 6, 16, null);
			JsonObject faces = boiler.getAsJsonObject("faces");
			for (Direction face : Direction.values()) {
				if (face != Direction.UP) {
					faces.getAsJsonObject(face.getSerializedName()).addProperty("cullface", face.getSerializedName());
				}
			}
			return boiler;
		}

		/**
		 * A box at ({@code x}, {@code y}, {@code z}) of {@code w} x {@code h} x {@code d} pixels,
		 * textured with the unwrap of {@code texture} from the sheet's corner; {@code skipped} has no face.
		 */
		private static JsonObject box(String texture, int x, int y, int z, int w, int h, int d, Direction skipped) {
			JsonObject element = new JsonObject();
			element.add("from", vector(x, y, z));
			element.add("to", vector(x + w, y + h, z + d));
			JsonObject faces = new JsonObject();
			face(faces, Direction.DOWN, texture, d, 0, w, d, skipped);
			face(faces, Direction.UP, texture, d + w, 0, w, d, skipped);
			face(faces, Direction.WEST, texture, 0, d, d, h, skipped);
			face(faces, Direction.NORTH, texture, d, d, w, h, skipped);
			face(faces, Direction.EAST, texture, d + w, d, d, h, skipped);
			face(faces, Direction.SOUTH, texture, d + w + d, d, w, h, skipped);
			element.add("faces", faces);
			return element;
		}

		/** One face showing the sheet's rectangle at pixel ({@code u}, {@code v}), {@code width} x {@code height}. */
		private static void face(JsonObject faces, Direction face, String texture, int u, int v, int width, int height, Direction skipped) {
			if (face == skipped) {
				return;
			}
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
			return "Forestry energy models";
		}
	}
}
