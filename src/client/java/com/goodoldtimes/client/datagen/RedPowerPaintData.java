package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.goodoldtimes.redpower.RedPowerPaint;
import com.goodoldtimes.redpower.RedPowerPlants;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of RedPower 2's paint, added from {@link RedPowerData}. */
final class RedPowerPaintData {
	private RedPowerPaintData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
	}

	/** The fine wires, the wool card and its string, the paint cans and brushes. The one of the drawplate takes microblocks: {@code RedPowerCuttingData}. */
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
					shapeless(RecipeCategory.MISC, RedPowerMaterials.FINE_COPPER_WIRE).requires(tag(ConventionalItemTags.COPPER_INGOTS))
							.requires(RedPowerPaint.DIAMOND_DRAWPLATE)
							.unlockedBy("has_diamond_drawplate", has(RedPowerPaint.DIAMOND_DRAWPLATE)).save(output, key("fine_copper_wire"));
					shapeless(RecipeCategory.MISC, RedPowerMaterials.FINE_IRON_WIRE).requires(Items.IRON_INGOT)
							.requires(RedPowerPaint.DIAMOND_DRAWPLATE)
							.unlockedBy("has_diamond_drawplate", has(RedPowerPaint.DIAMOND_DRAWPLATE)).save(output, key("fine_iron_wire"));
					shapeless(RecipeCategory.MISC, Items.STRING, 4).requires(RedPowerPaint.WOOL_CARD).requires(tag(ItemTags.WOOL))
							.unlockedBy("has_wool_card", has(RedPowerPaint.WOOL_CARD)).save(output, key("string_from_wool"));
					shaped(RecipeCategory.TOOLS, RedPowerPaint.WOOL_CARD).pattern("W").pattern("P").pattern("S")
							.define('W', RedPowerMaterials.FINE_IRON_WIRE).define('P', ItemTags.PLANKS).define('S', Items.STICK)
							.unlockedBy("has_fine_iron_wire", has(RedPowerMaterials.FINE_IRON_WIRE)).save(output, key("wool_card"));
					shaped(RecipeCategory.TOOLS, RedPowerPaint.PAINT_CAN).pattern("T T").pattern("T T").pattern("TTT")
							.define('T', RedPowerMaterials.TINPLATE)
							.unlockedBy("has_tinplate", has(RedPowerMaterials.TINPLATE)).save(output, key("paint_can"));
					RedPowerPaint.paintCans().forEach((colour, can) -> shapeless(RecipeCategory.TOOLS, can)
							.requires(RedPowerPaint.PAINT_CAN).requires(tag(ConventionalItemTags.COLOR_DYES.pick(colour)))
							.requires(RedPowerPlants.FLAX_SEEDS).requires(RedPowerPlants.FLAX_SEEDS)
							.unlockedBy("has_paint_can", has(RedPowerPaint.PAINT_CAN)).save(output, key(colour.getName() + "_paint_can")));
					shaped(RecipeCategory.TOOLS, RedPowerPaint.PAINT_BRUSH).pattern("W ").pattern(" S")
							.define('W', ItemTags.WOOL).define('S', Items.STICK)
							.unlockedBy("has_wool", has(ItemTags.WOOL)).save(output, key("paint_brush"));
					RedPowerPaint.paintBrushes().forEach((colour, brush) -> {
						Item can = RedPowerPaint.paintCans().get(colour);
						shapeless(RecipeCategory.TOOLS, brush).requires(can).requires(RedPowerPaint.PAINT_BRUSH)
								.unlockedBy("has_" + colour.getName() + "_paint_can", has(can))
								.save(output, key(colour.getName() + "_paint_brush"));
					});
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower paint recipes";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(RedPowerPaint.DIAMOND_DRAWPLATE, ModelTemplates.FLAT_HANDHELD_ITEM);
			generators.generateFlatItem(RedPowerPaint.WOOL_CARD, ModelTemplates.FLAT_HANDHELD_ITEM);
			generators.generateFlatItem(RedPowerPaint.PAINT_CAN, ModelTemplates.FLAT_ITEM);
			for (Item can : RedPowerPaint.paintCans().values()) {
				generators.generateFlatItem(can, ModelTemplates.FLAT_ITEM);
			}
			generators.generateFlatItem(RedPowerPaint.PAINT_BRUSH, ModelTemplates.FLAT_ITEM);
			for (Item brush : RedPowerPaint.paintBrushes().values()) {
				generators.generateFlatItem(brush, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "RedPower paint models";
		}
	}
}
