package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import com.google.gson.JsonObject;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.CubeVentBlock;
import com.goodoldtimes.portalgun.PortalGunCubes;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.color.item.CustomModelDataSource;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the test cubes, their vents, the radio and the music discs. Called from {@link PortalGunData#addProviders}. */
final class PortalGunCubesData {
	private PortalGunCubesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
		pack.addProvider(Loot::new);
		CoreData.itemTag(ConventionalItemTags.MUSIC_DISCS, PortalGunCubes.CLOSING_SONG_DISC, PortalGunCubes.RADIO_TUNE_DISC,
				PortalGunCubes.SECOND_CLOSING_SONG_DISC);
	}

	/** Nothing: the vent drops its item by itself, whatever removes it. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(PortalGunCubes.CUBE_VENT, noDrop());
		}

		@Override
		public String getName() {
			return "Portal Gun cubes loot";
		}
	}

	/** The friendly cube has no recipe: a weight cube in the world becomes one. */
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
					shaped(RecipeCategory.REDSTONE, PortalGunCubes.WEIGHT_CUBE).pattern("ISI").pattern("S S").pattern("ISI")
							.define('I', Items.IRON_INGOT).define('S', Items.STONE)
							.unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
							.save(output, key("weight_cube"));
					shaped(RecipeCategory.REDSTONE, PortalGunCubes.PRISM_CUBE).pattern("IGI").pattern("G D").pattern("IGI")
							.define('I', Items.IRON_INGOT).define('G', Items.GLASS).define('D', Items.DIAMOND)
							.unlockedBy("has_diamond", has(Items.DIAMOND))
							.save(output, key("prism_cube"));
					vent(PortalGunCubes.WEIGHT_CUBE_VENT, PortalGunCubes.WEIGHT_CUBE, "weight_cube");
					vent(PortalGunCubes.FRIENDLY_CUBE_VENT, PortalGunCubes.FRIENDLY_CUBE, "friendly_cube");
					vent(PortalGunCubes.PRISM_CUBE_VENT, PortalGunCubes.PRISM_CUBE, "prism_cube");
					smeltToDisc(PortalGunCubes.FRIENDLY_CUBE, "friendly_cube", PortalGunCubes.CLOSING_SONG_DISC, "music_disc_closing_song");
					smeltToDisc(PortalGunCubes.CLOSING_SONG_DISC, "closing_song", PortalGunCubes.RADIO_TUNE_DISC, "music_disc_radio_tune");
					shapeless(RecipeCategory.MISC, PortalGunCubes.SECOND_CLOSING_SONG_DISC).requires(PortalGunCubes.CLOSING_SONG_DISC, 2)
							.unlockedBy("has_closing_song", has(PortalGunCubes.CLOSING_SONG_DISC))
							.save(output, key("music_disc_second_closing_song"));
					shaped(RecipeCategory.DECORATIONS, PortalGunCubes.RADIO_ITEM).pattern("III").pattern("IDI")
							.define('I', Items.IRON_INGOT).define('D', PortalGunCubes.RADIO_TUNE_DISC)
							.unlockedBy("has_radio_tune", has(PortalGunCubes.RADIO_TUNE_DISC))
							.save(output, key("test_radio"));
				}

				/** In 1.2.5 no smelting gave experience. */
				private void smeltToDisc(Item from, String name, Item disc, String id) {
					SimpleCookingRecipeBuilder.smelting(Ingredient.of(from), RecipeCategory.MISC, CookingBookCategory.MISC, disc, 0.0F, 200)
							.unlockedBy("has_" + name, has(from))
							.save(output, key(id));
				}

				private void vent(Item vent, Item cube, String name) {
					shaped(RecipeCategory.REDSTONE, vent).pattern("IRI").pattern("PCP").pattern("III")
							.define('I', Items.IRON_INGOT).define('R', Items.REDSTONE).define('P', Items.GLASS_PANE).define('C', cube)
							.unlockedBy("has_" + name, has(cube))
							.save(output, key(name + "_vent"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String path) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(path));
		}

		@Override
		public String getName() {
			return "Portal Gun cubes recipes";
		}
	}

	/**
	 * The vent is a full cube, hollow from below while open. The cubes' items are full cubes, the
	 * prism's lens on the north face, tinted by the stack; the vents' and the discs are flat; the radio's is a box half a block wide in the
	 * middle, its front to the north.
	 */
	static final class Models extends FabricModelProvider {
		/** Opaque white: the tint that leaves a face as it is. */
		private static final int WHITE = 0xFFFFFFFF;

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier closed = GoodOldTimes.id("block/cube_vent");
			String side = texture("cube_vent_side");
			generators.modelOutput.accept(closed,
					() -> BoxModels.cube(texture("cube_vent_bottom"), texture("cube_vent_top"), side, side, side, side));
			Identifier open = GoodOldTimes.id("block/cube_vent_open");
			generators.modelOutput.accept(open, Models::openVent);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(PortalGunCubes.CUBE_VENT)
					.with(PropertyDispatch.initial(CubeVentBlock.OPEN)
							.select(false, BlockModelGenerators.plainVariant(closed))
							.select(true, BlockModelGenerators.plainVariant(open))));
		}

		/** A roof and four walls two pixels thick; the rim below keeps the edge of the bottom's texture. */
		private static JsonObject openVent() {
			Map<String, String> faces = BoxModels.faces("#bottom", "#top", "#side");
			String side = texture("cube_vent_side");
			return BoxModels.model(BoxModels.BLOCK,
					BoxModels.textures("particle", side, "side", side, "top", texture("cube_vent_top"), "bottom", texture("cube_vent_bottom")),
					List.of(BoxModels.element(new int[] {0, 14, 0}, new int[] {16, 16, 16}, BoxModels.faces("#top", "#top", "#side")),
							BoxModels.element(new int[] {0, 0, 0}, new int[] {16, 14, 2}, faces),
							BoxModels.element(new int[] {0, 0, 14}, new int[] {16, 14, 16}, faces),
							BoxModels.element(new int[] {0, 0, 2}, new int[] {2, 14, 14}, faces),
							BoxModels.element(new int[] {14, 0, 2}, new int[] {16, 14, 14}, faces)));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			cube(generators, PortalGunCubes.WEIGHT_CUBE, "weight_cube", "weight_cube");
			cube(generators, PortalGunCubes.FRIENDLY_CUBE, "friendly_cube", "friendly_cube");
			cube(generators, PortalGunCubes.PRISM_CUBE, "prism_cube", "prism_cube_lens");
			for (Item item : List.of(PortalGunCubes.WEIGHT_CUBE_VENT, PortalGunCubes.FRIENDLY_CUBE_VENT, PortalGunCubes.PRISM_CUBE_VENT,
					PortalGunCubes.CLOSING_SONG_DISC, PortalGunCubes.RADIO_TUNE_DISC, PortalGunCubes.SECOND_CLOSING_SONG_DISC)) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
			}
			model(generators, PortalGunCubes.RADIO_ITEM, "test_radio", radio());
		}

		/** Each face shows its whole texture. */
		private static JsonObject radio() {
			Map<String, String> faces = BoxModels.faces("#side", "#top", "#side");
			faces.put("north", "#front");
			double[] whole = {0, 0, 16, 16};
			Map<String, double[]> uvs = BoxModels.FACES.stream().collect(Collectors.toMap(face -> face, face -> whole));
			String side = texture("test_radio_side");
			return BoxModels.model(BoxModels.BLOCK,
					BoxModels.textures("particle", side, "side", side, "top", texture("test_radio_top"), "front", texture("test_radio_front")),
					List.of(BoxModels.element(new int[] {4, 4, 4}, new int[] {12, 12, 12}, faces, uvs, List.of())));
		}

		/**
		 * Every face takes tint 0 from the stack's custom model data, white when it has none: the cube's
		 * renderer gives a bouncy cube the original's cyan that way.
		 */
		private static void cube(ItemModelGenerators generators, Item item, String name, String front) {
			String side = texture(name);
			Identifier id = GoodOldTimes.id("item/" + name);
			JsonObject json = BoxModels.tinted(BoxModels.cube(side, side, texture(front), side, side, side), 0);
			generators.modelOutput.accept(id, () -> json);
			generators.itemModelOutput.accept(item, ItemModelUtils.tintedModel(id, new CustomModelDataSource(0, WHITE)));
		}

		private static String texture(String name) {
			return GoodOldTimes.id("block/" + name).toString();
		}

		private static void model(ItemModelGenerators generators, Item item, String name, JsonObject json) {
			Identifier id = GoodOldTimes.id("item/" + name);
			generators.modelOutput.accept(id, () -> json);
			generators.itemModelOutput.accept(item, ItemModelUtils.plainModel(id));
		}

		@Override
		public String getName() {
			return "Portal Gun cubes models";
		}
	}
}
