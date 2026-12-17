package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.forestry.PlanterGeometry;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.forestry.ForestryItems;
import com.goodoldtimes.forestry.ForestryPlanters;
import com.goodoldtimes.forestry.ForestrySoil;
import com.goodoldtimes.forestry.PlanterBlock;
import com.goodoldtimes.forestry.cultivation.PlanterKind;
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
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/** Data of Forestry's seven planters: tags, loot, models and recipes. Called from {@link ForestryData#addProviders}. */
final class ForestryPlantersData {
	private ForestryPlantersData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.blockTag(ForestrySoil.PLANTER_HOLY, ForestryPlanters.BLOCKS.toArray(Block[]::new));
		CoreData.itemTag(ForestryPlanters.PLANTERS, ForestryPlanters.ITEMS.toArray(Item[]::new));
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/**
	 * Glass on the four sides. Around a sturdy machine, ingots in the corners: gold makes the arboretum,
	 * bronze the farm, copper the peat bog. Around an arboretum, what the farm grows in the corners: the
	 * two kinds of the pumpkin and mushroom farms each in opposite ones. The rubber plantation has no
	 * recipe and turns into an arboretum.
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
					machine(PlanterKind.ARBORETUM, ConventionalItemTags.GOLD_INGOTS);
					machine(PlanterKind.FORESTRY_FARM, CoreTags.BRONZE_INGOTS);
					machine(PlanterKind.PEAT_BOG, ConventionalItemTags.COPPER_INGOTS);
					farm(PlanterKind.PUMPKIN_FARM, Items.MELON, Items.PUMPKIN);
					farm(PlanterKind.MUSHROOM_FARM, Items.BROWN_MUSHROOM, Items.RED_MUSHROOM);
					BlockItem arboretum = ForestryPlanters.item(PlanterKind.ARBORETUM);
					shaped(RecipeCategory.MISC, ForestryPlanters.item(PlanterKind.NETHERWART_FARM))
							.pattern("X#X").pattern("#Y#").pattern("X#X")
							.define('#', Items.GLASS).define('X', Items.NETHER_WART).define('Y', arboretum)
							.unlockedBy("has_arboretum", has(arboretum))
							.save(output, key(PlanterKind.NETHERWART_FARM.id()));
					BlockItem plantation = ForestryPlanters.item(PlanterKind.RUBBER_PLANTATION);
					shapeless(RecipeCategory.MISC, arboretum).requires(plantation)
							.unlockedBy("has_rubber_plantation", has(plantation))
							.save(output, key("arboretum_from_rubber_plantation"));
				}

				private void machine(PlanterKind kind, TagKey<Item> ingots) {
					shaped(RecipeCategory.MISC, ForestryPlanters.item(kind)).pattern("X#X").pattern("#Y#").pattern("X#X")
							.define('#', Items.GLASS).define('X', ingots).define('Y', ForestryItems.STURDY_MACHINE)
							.unlockedBy("has_sturdy_machine", has(ForestryItems.STURDY_MACHINE))
							.save(output, key(kind.id()));
				}

				/** {@code first} in the top left and bottom right corners, {@code second} in the other two. */
				private void farm(PlanterKind kind, Item first, Item second) {
					BlockItem arboretum = ForestryPlanters.item(PlanterKind.ARBORETUM);
					shaped(RecipeCategory.MISC, ForestryPlanters.item(kind)).pattern("X#Z").pattern("#Y#").pattern("Z#X")
							.define('#', Items.GLASS).define('X', first).define('Z', second).define('Y', arboretum)
							.unlockedBy("has_arboretum", has(arboretum))
							.save(output, key(kind.id()));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Forestry planters recipes";
		}
	}

	/** Each planter drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			ForestryPlanters.BLOCKS.forEach(this::dropSelf);
		}

		@Override
		public String getName() {
			return "Forestry planters loot";
		}
	}

	/**
	 * In the world, a model with no elements and only the particle of the base skin
	 * ({@code block/<id>_particle}): the block entity renderer draws the planter. The item shows the
	 * four boxes of {@link PlanterGeometry#itemBoxes}, held by {@code block/forestry_planter}, with the
	 * planter's own skins ({@code block/<id>}).
	 */
	static final class Models extends FabricModelProvider {
		private static final Identifier BOXES = GoodOldTimes.id("block/" + ForestryPlanters.ID);

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.modelOutput.accept(BOXES, Models::boxes);
			for (PlanterBlock block : ForestryPlanters.BLOCKS) {
				String id = block.kind().id();
				Identifier particle = GoodOldTimes.id("block/" + id + "_particle");
				Identifier whole = GoodOldTimes.id("block/" + id);
				generators.modelOutput.accept(particle, () -> {
					JsonObject model = new JsonObject();
					model.add("textures", particle(id));
					return model;
				});
				generators.modelOutput.accept(whole, () -> {
					JsonObject textures = particle(id);
					for (PlanterGeometry.Box box : PlanterGeometry.itemBoxes()) {
						textures.addProperty(box.part(), skin(id, box.part()));
					}
					JsonObject model = new JsonObject();
					model.addProperty("parent", BOXES.toString());
					model.add("textures", textures);
					return model;
				});
				generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(particle)));
				generators.registerSimpleItemModel(block, whole);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		private static String skin(String id, String part) {
			return GoodOldTimes.id("block/" + id + "_" + part).toString();
		}

		private static JsonObject particle(String id) {
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", skin(id, "base"));
			return textures;
		}

		/** The boxes, each face with its part of the skin named after the box. */
		private static JsonObject boxes() {
			List<JsonObject> elements = PlanterGeometry.itemBoxes().stream().map(Models::element).toList();
			JsonObject model = BoxModels.model(BoxModels.BLOCK, BoxModels.textures(), elements);
			model.remove("textures");
			return model;
		}

		private static JsonObject element(PlanterGeometry.Box box) {
			JsonObject faces = new JsonObject();
			for (PlanterGeometry.Face face : PlanterGeometry.Face.values()) {
				PlanterGeometry.FaceUv uv = PlanterGeometry.faceUv(box, face);
				JsonObject entry = new JsonObject();
				entry.add("uv", numbers(across(uv.u0()), down(uv.v0()), across(uv.u1()), down(uv.v1())));
				if (uv.rotation() != 0) {
					entry.addProperty("rotation", uv.rotation());
				}
				entry.addProperty("texture", "#" + box.part());
				faces.add(face.name().toLowerCase(Locale.ROOT), entry);
			}
			float[] corners = box.corners();
			JsonObject element = new JsonObject();
			element.add("from", numbers(corners[0], corners[1], corners[2]));
			element.add("to", numbers(corners[3], corners[4], corners[5]));
			element.add("faces", faces);
			return element;
		}

		/** A pixel of the skin in the 16 units a model counts across any texture. */
		private static float across(int u) {
			return 16.0F * u / PlanterGeometry.SKIN_WIDTH;
		}

		private static float down(int v) {
			return 16.0F * v / PlanterGeometry.SKIN_HEIGHT;
		}

		private static JsonArray numbers(float... values) {
			JsonArray numbers = new JsonArray();
			for (float value : values) {
				numbers.add(value);
			}
			return numbers;
		}

		@Override
		public String getName() {
			return "Forestry planters models";
		}
	}
}
