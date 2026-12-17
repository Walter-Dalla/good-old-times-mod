package com.goodoldtimes.client.datagen;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.forestry.MillGeometry;
import com.goodoldtimes.client.forestry.PlanterGeometry;
import com.goodoldtimes.forestry.ForestryItems;
import com.goodoldtimes.forestry.ForestryMills;
import com.goodoldtimes.forestry.ForestryPlanters;
import com.goodoldtimes.forestry.ForestrySoil;
import com.goodoldtimes.ic2.Ic2Resources;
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
import net.minecraft.client.data.models.model.ModelTemplates;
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
 * Data of Forestry's mills, the catalyst and the rain charges: models, loot, the recipes of the
 * treetap mill and the forester and the mills' place among the blocks a planter spares. Called from {@link ForestryData#addProviders}.
 */
final class ForestryMillsData {
	private ForestryMillsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.blockTag(ForestrySoil.PLANTER_HOLY, ForestryMills.FORESTER, ForestryMills.RAINMAKER, ForestryMills.TREETAP);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/**
	 * Both mills have glass at the centre of each side. The treetap mill: IC2's treetaps in the corners
	 * and a sturdy machine in the middle. The forester: diamonds and any planter.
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
					shaped(RecipeCategory.MISC, ForestryMills.TREETAP_ITEM).pattern("X#X").pattern("#Y#").pattern("X#X")
							.define('#', Items.GLASS).define('X', Ic2Resources.TREETAP).define('Y', ForestryItems.STURDY_MACHINE)
							.unlockedBy("has_sturdy_machine", has(ForestryItems.STURDY_MACHINE))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(ForestryMills.TREETAP_ID)));
					shaped(RecipeCategory.MISC, ForestryMills.FORESTER_ITEM).pattern("X#X").pattern("#Y#").pattern("X#X")
							.define('#', Items.GLASS).define('X', Items.DIAMOND).define('Y', ForestryPlanters.PLANTERS)
							.unlockedBy("has_planter", has(ForestryPlanters.PLANTERS))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(ForestryMills.FORESTER_ID)));
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry mill recipes";
		}
	}

	/** Each mill drops itself. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(ForestryMills.FORESTER);
			dropSelf(ForestryMills.RAINMAKER);
			dropSelf(ForestryMills.TREETAP);
		}

		@Override
		public String getName() {
			return "Forestry mill loot";
		}
	}

	/**
	 * A mill in the world is a model with no elements and only the particle of its pedestal
	 * ({@code block/<id>_particle}): the block entity renderer draws it. The item shows the mill at
	 * rest ({@code block/<id>}): the boxes of {@code block/forestry_mill} over the mill's own skins.
	 */
	static final class Models extends FabricModelProvider {
		private static final Identifier SHAPE = GoodOldTimes.id("block/forestry_mill");

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.modelOutput.accept(SHAPE, Models::shape);
			mill(generators, ForestryMills.FORESTER, ForestryMills.FORESTER_ID);
			mill(generators, ForestryMills.RAINMAKER, ForestryMills.RAINMAKER_ID);
			mill(generators, ForestryMills.TREETAP, ForestryMills.TREETAP_ID);
		}

		private static void mill(BlockModelGenerators generators, Block block, String id) {
			Identifier particle = GoodOldTimes.id("block/" + id + "_particle");
			Identifier whole = GoodOldTimes.id("block/" + id);
			JsonObject particleTexture = new JsonObject();
			particleTexture.addProperty("particle", skin(id, "pedestal"));
			generators.modelOutput.accept(particle, () -> textured(null, particleTexture));
			JsonObject skins = particleTexture.deepCopy();
			MillGeometry.restBoxes().forEach(box -> skins.addProperty(box.part(), skin(id, box.part())));
			generators.modelOutput.accept(whole, () -> textured(SHAPE, skins));
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(particle)));
			generators.registerSimpleItemModel(block, whole);
		}

		private static JsonObject textured(Identifier parent, JsonObject textures) {
			JsonObject model = new JsonObject();
			if (parent != null) {
				model.addProperty("parent", parent.toString());
			}
			model.add("textures", textures);
			return model;
		}

		private static String skin(String id, String part) {
			return GoodOldTimes.id("block/" + id + "_" + part).toString();
		}

		/** The boxes of every mill, each face over the texture named as its part. */
		private static JsonObject shape() {
			List<JsonObject> boxes = MillGeometry.restBoxes().stream().map(Models::element).toList();
			return BoxModels.model(BoxModels.BLOCK, Map.of(), boxes);
		}

		private static JsonObject element(PlanterGeometry.Box box) {
			Map<String, String> textures = new HashMap<>();
			Map<String, double[]> uvs = new HashMap<>();
			for (PlanterGeometry.Face face : PlanterGeometry.Face.values()) {
				PlanterGeometry.FaceUv uv = PlanterGeometry.faceUv(box, face);
				textures.put(name(face), "#" + box.part());
				uvs.put(name(face), new double[] {across(uv.u0()), down(uv.v0()), across(uv.u1()), down(uv.v1())});
			}
			float[] corners = box.corners();
			JsonObject element = BoxModels.element(new double[] {corners[0], corners[1], corners[2]},
					new double[] {corners[3], corners[4], corners[5]}, textures, uvs, List.of());
			for (PlanterGeometry.Face face : PlanterGeometry.Face.values()) {
				int rotation = PlanterGeometry.faceUv(box, face).rotation();
				if (rotation != 0) {
					element.getAsJsonObject("faces").getAsJsonObject(name(face)).addProperty("rotation", rotation);
				}
			}
			return element;
		}

		private static String name(PlanterGeometry.Face face) {
			return face.name().toLowerCase(Locale.ROOT);
		}

		/** A pixel across a skin, in the 16 units of a model. */
		private static double across(int u) {
			return 16.0 * u / PlanterGeometry.SKIN_WIDTH;
		}

		/** A pixel down a skin, in the 16 units of a model. */
		private static double down(int v) {
			return 16.0 * v / PlanterGeometry.SKIN_HEIGHT;
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(ForestryMills.CATALYST, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryMills.IODINE_CHARGE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryMills.DISSIPATION_CHARGE, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Forestry mill models";
		}
	}
}
