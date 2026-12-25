package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.RedPowerLogicParts;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;

/** Data of RedPower logic parts: tags, recipes, loot and models of the plain blocks and items of {@link RedPowerLogicParts}. */
final class RedPowerLogicPartsData {
	private RedPowerLogicPartsData() {
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
	}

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
					// The builder makes one item; the recipe saved in its place makes two.
					SimpleCookingRecipeBuilder.smelting(Ingredient.of(Items.SMOOTH_STONE), RecipeCategory.MISC, CookingBookCategory.MISC,
									RedPowerLogicParts.STONE_WAFER, 0.0F, 200)
							.unlockedBy("has_smooth_stone", has(Items.SMOOTH_STONE))
							.save(new ReplacingRecipeOutput(output, new SmeltingRecipe(new Recipe.CommonInfo(true),
									new AbstractCookingRecipe.CookingBookInfo(CookingBookCategory.MISC, ""), Ingredient.of(Items.SMOOTH_STONE),
									new ItemStackTemplate(RedPowerLogicParts.STONE_WAFER, 2), 0.0F, 200)), key("stone_wafer"));
					shaped(RecipeCategory.MISC, RedPowerLogicParts.STONE_WIRE, 1).pattern("R").pattern("B")
							.define('B', RedPowerLogicParts.STONE_WAFER)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_stone_wafer", has(RedPowerLogicParts.STONE_WAFER))
							.save(output, key("stone_wire"));
					shaped(RecipeCategory.MISC, RedPowerLogicParts.STONE_ANODE, 3).pattern(" R ").pattern("RRR").pattern("BBB")
							.define('B', RedPowerLogicParts.STONE_WAFER)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_stone_wafer", has(RedPowerLogicParts.STONE_WAFER))
							.save(output, key("stone_anode"));
					shaped(RecipeCategory.MISC, RedPowerLogicParts.STONE_CATHODE, 1).pattern("T").pattern("B")
							.define('B', RedPowerLogicParts.STONE_WAFER)
							.define('T', Items.REDSTONE_TORCH)
							.unlockedBy("has_stone_wafer", has(RedPowerLogicParts.STONE_WAFER))
							.save(output, key("stone_cathode"));
					shaped(RecipeCategory.MISC, RedPowerLogicParts.STONE_POINTER, 1).pattern("S").pattern("T").pattern("B")
							.define('B', RedPowerLogicParts.STONE_WAFER)
							.define('S', Items.STONE)
							.define('T', Items.REDSTONE_TORCH)
							.unlockedBy("has_stone_wafer", has(RedPowerLogicParts.STONE_WAFER))
							.save(output, key("stone_pointer"));
					shaped(RecipeCategory.MISC, RedPowerLogicParts.STONE_REDWIRE, 1).pattern("W").pattern("B")
							.define('B', RedPowerLogicParts.STONE_WAFER)
							.define('W', modItem("red_alloy_wire"))
							.unlockedBy("has_stone_wafer", has(RedPowerLogicParts.STONE_WAFER))
							.save(output, key("stone_redwire"));
					shaped(RecipeCategory.MISC, RedPowerLogicParts.PLATE_ASSEMBLY, 1).pattern(" B ").pattern("SRS").pattern("BCB")
							.define('B', RedPowerLogicParts.STONE_WAFER)
							.define('C', RedPowerLogicParts.STONE_CATHODE)
							.define('R', modItem("red_alloy_ingot"))
							.define('S', Items.STICK)
							.unlockedBy("has_stone_wafer", has(RedPowerLogicParts.STONE_WAFER))
							.save(output, key("plate_assembly"));
					shaped(RecipeCategory.MISC, RedPowerLogicParts.SILICON_CHIP, 3).pattern(" R ").pattern("BBB")
							.define('B', RedPowerLogicParts.STONE_WAFER)
							.define('R', modItem("red_doped_wafer"))
							.unlockedBy("has_stone_wafer", has(RedPowerLogicParts.STONE_WAFER))
							.save(output, key("silicon_chip"));
					shapeless(RecipeCategory.MISC, RedPowerLogicParts.TAINTED_SILICON_CHIP, 1)
							.requires(RedPowerLogicParts.SILICON_CHIP)
							.requires(Items.GLOWSTONE_DUST)
							.unlockedBy("has_silicon_chip", has(RedPowerLogicParts.SILICON_CHIP))
							.save(output, key("tainted_silicon_chip"));
					shaped(RecipeCategory.MISC, RedPowerLogicParts.STONE_BUNDLE, 1).pattern("W").pattern("B")
							.define('B', RedPowerLogicParts.STONE_WAFER)
							.define('W', modItem("bundled_cable"))
							.unlockedBy("has_stone_wafer", has(RedPowerLogicParts.STONE_WAFER))
							.save(output, key("stone_bundle"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower logic parts recipes";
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
			generators.generateFlatItem(RedPowerLogicParts.STONE_WAFER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.STONE_WIRE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.STONE_ANODE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.STONE_CATHODE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.STONE_POINTER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.STONE_REDWIRE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.PLATE_ASSEMBLY, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.SILICON_CHIP, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.TAINTED_SILICON_CHIP, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerLogicParts.STONE_BUNDLE, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "RedPower logic parts models";
		}
	}
}
