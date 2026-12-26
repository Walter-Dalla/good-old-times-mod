package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.redpower.RedPowerMaterials;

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
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of RedPower materials: tags, recipes, loot and models of the plain blocks and items of {@link RedPowerMaterials}. */
final class RedPowerMaterialsData {
	private RedPowerMaterialsData() {
	}

	private static final TagKey<Item> RED_ALLOY_INGOTS = item("ingots/red_alloy");
	private static final TagKey<Item> BLUE_ALLOY_INGOTS = item("ingots/blue_alloy");
	private static final TagKey<Item> BRASS_INGOTS = item("ingots/brass");
	static final TagKey<Item> SILVER_NUGGETS = item("nuggets/silver");
	static final TagKey<Item> TIN_NUGGETS = item("nuggets/tin");

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(RED_ALLOY_INGOTS, RedPowerMaterials.RED_ALLOY_INGOT);
		CoreData.itemTag(BLUE_ALLOY_INGOTS, RedPowerMaterials.BLUE_ALLOY_INGOT);
		CoreData.itemTag(BRASS_INGOTS, RedPowerMaterials.BRASS_INGOT);
		CoreData.itemTag(ConventionalItemTags.INGOTS, RedPowerMaterials.RED_ALLOY_INGOT, RedPowerMaterials.BLUE_ALLOY_INGOT,
				RedPowerMaterials.BRASS_INGOT);
		CoreData.itemTag(SILVER_NUGGETS, RedPowerMaterials.SILVER_NUGGET);
		CoreData.itemTag(TIN_NUGGETS, RedPowerMaterials.TIN_NUGGET);
		CoreData.itemTag(ConventionalItemTags.NUGGETS, RedPowerMaterials.SILVER_NUGGET, RedPowerMaterials.TIN_NUGGET);
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
	}

	private static TagKey<Item> item(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
	}

	private static ResourceKey<Recipe<?>> key(String id) {
		return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
	}

	/**
	 * The 16 lumar (redstone, two dyes of the colour and glowstone dust make two) and the nuggets of
	 * silver and tin: nine from an ingot, nine back to the ingot; the coil and the motor.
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
					RedPowerMaterials.lumar().forEach((colour, lumar) -> {
						Ingredient dye = tag(ConventionalItemTags.COLOR_DYES.pick(colour));
						shapeless(RecipeCategory.DECORATIONS, lumar, 2).requires(Items.REDSTONE).requires(dye).requires(dye)
								.requires(Items.GLOWSTONE_DUST).unlockedBy("has_glowstone_dust", has(Items.GLOWSTONE_DUST))
								.save(output, key(colour.getName() + "_lumar"));
					});
					nuggets(RedPowerMaterials.SILVER_NUGGET, CoreItems.SILVER_INGOT, CoreTags.SILVER_INGOTS, SILVER_NUGGETS, "silver");
					nuggets(RedPowerMaterials.TIN_NUGGET, CoreItems.TIN_INGOT, CoreTags.TIN_INGOTS, TIN_NUGGETS, "tin");
					shaped(RecipeCategory.MISC, RedPowerMaterials.COPPER_COIL).pattern("FBF").pattern("BIB").pattern("FBF")
							.define('F', RedPowerMaterials.FINE_COPPER_WIRE).define('B', Items.IRON_BARS).define('I', Items.IRON_INGOT)
							.unlockedBy("has_fine_copper_wire", has(RedPowerMaterials.FINE_COPPER_WIRE)).save(output, key("copper_coil"));
					shaped(RecipeCategory.MISC, RedPowerMaterials.BLULECTRIC_MOTOR).pattern("ICI").pattern("ICI").pattern("IBI")
							.define('C', RedPowerMaterials.COPPER_COIL).define('B', RedPowerMaterials.BLUE_ALLOY_INGOT).define('I', Items.IRON_INGOT)
							.unlockedBy("has_copper_coil", has(RedPowerMaterials.COPPER_COIL)).save(output, key("blulectric_motor"));
				}

				private void nuggets(Item nugget, Item ingot, TagKey<Item> ingots, TagKey<Item> nuggets, String metal) {
					shapeless(RecipeCategory.MISC, nugget, 9).requires(tag(ingots)).unlockedBy("has_" + metal + "_ingot", has(ingots))
							.save(output, key(metal + "_nugget"));
					shaped(RecipeCategory.MISC, ingot).pattern("NNN").pattern("NNN").pattern("NNN").define('N', nuggets)
							.unlockedBy("has_" + metal + "_nugget", has(nuggets)).save(output, key(metal + "_ingot_from_nuggets"));
				}
			};
		}

		@Override
		public String getName() {
			return "RedPower materials recipes";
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
			generators.generateFlatItem(RedPowerMaterials.RED_ALLOY_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.BLUE_ALLOY_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.BRASS_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.SILICON_BOULE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.SILICON_WAFER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.BLUE_DOPED_WAFER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.RED_DOPED_WAFER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.TINPLATE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.FINE_COPPER_WIRE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.FINE_IRON_WIRE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.COPPER_COIL, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.BLULECTRIC_MOTOR, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.SILVER_NUGGET, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerMaterials.TIN_NUGGET, ModelTemplates.FLAT_ITEM);
			for (Item lumar : RedPowerMaterials.lumar().values()) {
				generators.generateFlatItem(lumar, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "RedPower materials models";
		}
	}
}
