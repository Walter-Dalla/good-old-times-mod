package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonObject;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.PortalGunCubes;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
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

/** Data of the test cubes, their vents, the radio and the music discs. Called from {@link PortalGunData#addProviders}. */
final class PortalGunCubesData {
	private PortalGunCubesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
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

	/** The cubes' items are full cubes, the prism's lens on the north face. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			cube(generators, PortalGunCubes.WEIGHT_CUBE, "weight_cube", "weight_cube");
			cube(generators, PortalGunCubes.FRIENDLY_CUBE, "friendly_cube", "friendly_cube");
			cube(generators, PortalGunCubes.PRISM_CUBE, "prism_cube", "prism_cube_lens");
		}

		private static void cube(ItemModelGenerators generators, Item item, String name, String front) {
			String side = texture(name);
			model(generators, item, name, BoxModels.cube(side, side, texture(front), side, side, side));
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
