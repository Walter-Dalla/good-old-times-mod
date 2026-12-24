package com.goodoldtimes.client.datagen;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.forestry.ApiaristChestGeometry;
import com.goodoldtimes.client.forestry.PlanterGeometry;
import com.goodoldtimes.forestry.ForestryApiarist;
import com.goodoldtimes.forestry.ForestryBackpacks;
import com.goodoldtimes.forestry.ForestryBeeProducts;
import com.goodoldtimes.forestry.apiculture.FlowerRule;
import com.goodoldtimes.redpower.RedPowerPlants;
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
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Data of Forestry's apiarist equipment. Called from {@link ForestryData#addProviders}. */
final class ForestryApiaristData {
	/** {@code #minecraft:small_flowers} of 26.4 and what this mod adds to it: a tag queued in {@link CoreData} takes blocks only. */
	private static final Block[] SMALL_FLOWERS = {
		Blocks.DANDELION, Blocks.OPEN_EYEBLOSSOM, Blocks.POPPY, Blocks.BLUE_ORCHID, Blocks.ALLIUM, Blocks.AZURE_BLUET, Blocks.RED_TULIP,
		Blocks.ORANGE_TULIP, Blocks.WHITE_TULIP, Blocks.PINK_TULIP, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.LILY_OF_THE_VALLEY,
		Blocks.WITHER_ROSE, Blocks.TORCHFLOWER, Blocks.CLOSED_EYEBLOSSOM, Blocks.GOLDEN_DANDELION, RedPowerPlants.INDIGO_FLOWER};

	private ForestryApiaristData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		flowers("vanilla", SMALL_FLOWERS);
		flowers("snow", SMALL_FLOWERS);
		flowers("nether", Blocks.NETHER_WART);
		flowers("wheat", Blocks.WHEAT);
		flowers("cacti", Blocks.CACTUS);
		flowers("end", Blocks.DRAGON_EGG);
		flowers("jungle", Blocks.VINE, Blocks.FERN);
		flowers("mushrooms", Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM);
		CoreData.blockTag(ForestryBackpacks.APIARIST_BAG_TARGETS, ForestryApiarist.CHEST);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/** The blocks that the bees of the allele {@code flowers_<name>} take for a flower. */
	private static void flowers(String name, Block... blocks) {
		Identifier tag = Identifier.parse(FlowerRule.PROVIDERS.get("flowers_" + name).acceptTag());
		CoreData.blockTag(TagKey.create(Registries.BLOCK, tag), blocks);
	}

	/** The chest drops itself; the bees spill with the block entity. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(ForestryApiarist.CHEST);
		}

		@Override
		public String getName() {
			return "Forestry apiarist loot";
		}
	}

	/**
	 * In the world the chest is a model with no elements and only the particle, as its renderer draws it; the
	 * item shows the box of {@link ApiaristChestGeometry}.
	 */
	static final class Models extends FabricModelProvider {
		private static final String SHEET = GoodOldTimes.id("block/" + ForestryApiarist.CHEST_ID + "_base").toString();

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier particle = GoodOldTimes.id("block/" + ForestryApiarist.CHEST_ID + "_particle");
			Identifier whole = GoodOldTimes.id("block/" + ForestryApiarist.CHEST_ID);
			generators.modelOutput.accept(particle, Models::particle);
			generators.modelOutput.accept(whole, Models::whole);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(ForestryApiarist.CHEST, BlockModelGenerators.plainVariant(particle)));
			generators.registerSimpleItemModel(ForestryApiarist.CHEST, whole);
		}

		private static JsonObject particle() {
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", SHEET);
			JsonObject model = new JsonObject();
			model.add("textures", textures);
			return model;
		}

		private static JsonObject whole() {
			Map<String, double[]> uvs = new HashMap<>();
			for (PlanterGeometry.Face face : PlanterGeometry.Face.values()) {
				PlanterGeometry.FaceUv uv = ApiaristChestGeometry.itemFace(face);
				uvs.put(name(face), new double[] {across(uv.u0()), down(uv.v0()), across(uv.u1()), down(uv.v1())});
			}
			JsonObject box = BoxModels.element(new int[] {0, 0, 0}, new int[] {16, 16, 16}, BoxModels.faces("#base", "#base", "#base"), uvs, List.of());
			for (PlanterGeometry.Face face : PlanterGeometry.Face.values()) {
				int rotation = ApiaristChestGeometry.itemFace(face).rotation();
				if (rotation != 0) {
					box.getAsJsonObject("faces").getAsJsonObject(name(face)).addProperty("rotation", rotation);
				}
			}
			return BoxModels.model(BoxModels.BLOCK, BoxModels.textures("particle", SHEET, "base", SHEET), List.of(box));
		}

		private static String name(PlanterGeometry.Face face) {
			return face.name().toLowerCase(Locale.ROOT);
		}

		/** A pixel of the sheet, in the 16 units of a model. */
		private static double across(int u) {
			return 16.0 * u / ApiaristChestGeometry.SHEET_WIDTH;
		}

		private static double down(int v) {
			return 16.0 * v / ApiaristChestGeometry.SHEET_HEIGHT;
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Forestry apiarist models";
		}
	}

	/**
	 * The chest: a chest in the middle, glass over it and honey combs around. The apiarist's bag is made as the
	 * other backpacks, of the apiarist's chest and sticks.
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
					shaped(RecipeCategory.MISC, ForestryApiarist.CHEST_ITEM).pattern(" # ").pattern("XYX").pattern("XXX")
							.define('#', Items.GLASS).define('X', ForestryBeeProducts.HONEY_COMB).define('Y', Items.CHEST)
							.unlockedBy("has_honey_comb", has(ForestryBeeProducts.HONEY_COMB))
							.save(output, key(ForestryApiarist.CHEST_ID));
					shaped(RecipeCategory.TOOLS, ForestryBackpacks.APIARIST_BAG).pattern("SWS").pattern("KCK").pattern("SWS")
							.define('S', Items.STRING).define('W', ItemTags.WOOL).define('K', Items.STICK).define('C', ForestryApiarist.CHEST_ITEM)
							.unlockedBy("has_apiarist_chest", has(ForestryApiarist.CHEST_ITEM))
							.save(output, key("apiarist_bag"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Forestry apiarist recipes";
		}
	}
}
