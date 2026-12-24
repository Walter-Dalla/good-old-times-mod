package com.goodoldtimes.client.datagen;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.MicroCraftingRecipe;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.goodoldtimes.redpower.RedPowerMicro;
import com.goodoldtimes.redpower.RedPowerPaint;
import com.goodoldtimes.redpower.RedPowerSaws;
import com.goodoldtimes.redpower.micro.Micro;

import java.util.concurrent.CompletableFuture;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the recipes that make or take RedPower 2's microblocks, added from {@link RedPowerData}. */
final class RedPowerCuttingData {
	private RedPowerCuttingData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
	}

	/**
	 * Cutting and joining itself, the drawplate, the wafers, and the diamonds and ingots that come back from thin
	 * pieces ({@code docs/modpack/redpower-2-serras.md} § Receitas com microblocos).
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
					SpecialRecipeBuilder.special(() -> MicroCraftingRecipe.INSTANCE).save(output, key("microblock_crafting"));
					shaped(RecipeCategory.TOOLS, RedPowerPaint.DIAMOND_DRAWPLATE).pattern(" I ").pattern("IDI").pattern(" I ")
							.define('I', piece(Micro.Family.STRIP, 2, "iron")).define('D', piece(Micro.Family.COVER, 2, "diamond"))
							.unlockedBy("has_microblock", has(RedPowerMicro.ITEM)).save(output);
					shapeless(RecipeCategory.MISC, RedPowerMaterials.SILICON_WAFER, 16)
							.requires(RedPowerMaterials.SILICON_BOULE).requires(RedPowerSaws.DIAMOND_HANDSAW)
							.unlockedBy("has_silicon_boule", has(RedPowerMaterials.SILICON_BOULE)).save(output);
					back("diamonds_from_panel", Items.DIAMOND, 2, "diamond");
					back("diamond_from_cover", Items.DIAMOND, 1, "diamond");
					back("iron_ingots_from_panel", Items.IRON_INGOT, 2, "iron");
					back("iron_ingot_from_cover", Items.IRON_INGOT, 1, "iron");
				}

				/** One cover alone gives as many as it is thick, in eighths of a block. */
				private void back(String id, Item item, int eighths, String material) {
					shapeless(RecipeCategory.MISC, item, eighths).requires(piece(Micro.Family.COVER, eighths, material))
							.unlockedBy("has_microblock", has(RedPowerMicro.ITEM)).save(output, key(id));
				}
			};
		}

		/** Only the microblock of this shape and material. */
		private static Ingredient piece(Micro.Family family, int eighths, String material) {
			return DefaultCustomIngredients.components(Ingredient.of(RedPowerMicro.ITEM),
					patch -> patch.set(RedPowerMicro.PART, new MicroPart(new Micro.Shape(family, eighths), material)));
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower microblock recipes";
		}
	}
}
