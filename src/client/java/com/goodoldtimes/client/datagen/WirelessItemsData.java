package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.WirelessItems;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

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
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

/** Data of Wireless Redstone items: tags, recipes, loot and models of the plain blocks and items of {@link WirelessItems}. */
final class WirelessItemsData {
	private static final TagKey<Item> OBSIDIAN_RODS = itemTag("c:rods/obsidian");

	private WirelessItemsData() {
	}

	private static TagKey<Item> itemTag(String id) {
		return TagKey.create(Registries.ITEM, Identifier.parse(id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(OBSIDIAN_RODS, WirelessItems.OBSIDIAN_STICK);
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
	}

	/** The recipes of the original; the transceiver takes any rod of {@code #c:rods/obsidian}, as it took any {@code obsidianRod}. */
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
					shaped(RecipeCategory.MISC, WirelessItems.OBSIDIAN_STICK, 2).pattern("O").pattern("O").define('O', Items.OBSIDIAN)
							.unlockedBy("has_obsidian", has(Items.OBSIDIAN)).save(output, key("obsidian_stick"));
					shaped(RecipeCategory.MISC, WirelessItems.STONE_BOWL).pattern("S S").pattern(" S ").define('S', Items.STONE)
							.unlockedBy("has_stone", has(Items.STONE)).save(output, key("stone_bowl"));
					pearl("rgr", "gpg", "rether_pearl");
					pearl("grg", "rpr", "rether_pearl_from_glowstone_corners");
					shaped(RecipeCategory.MISC, WirelessItems.WIRELESS_TRANSCEIVER).pattern("r").pattern("o")
							.define('r', WirelessItems.RETHER_PEARL).define('o', OBSIDIAN_RODS)
							.unlockedBy("has_rether_pearl", has(WirelessItems.RETHER_PEARL)).save(output, key("wireless_transceiver"));
					column(WirelessItems.BLAZE_TRANSCEIVER, WirelessItems.RETHER_PEARL, Items.BLAZE_ROD, "rether_pearl", "blaze_transceiver");
					column(WirelessItems.RECEIVER_DISH, WirelessItems.WIRELESS_TRANSCEIVER, WirelessItems.STONE_BOWL,
							"wireless_transceiver", "receiver_dish");
					column(WirelessItems.BLAZE_RECEIVER_DISH, WirelessItems.BLAZE_TRANSCEIVER, WirelessItems.STONE_BOWL,
							"blaze_transceiver", "blaze_receiver_dish");
				}

				/** The pearl from an ender pearl amid redstone and glowstone; {@code edge} is the first and the last row. */
				private void pearl(String edge, String middle, String id) {
					shaped(RecipeCategory.MISC, WirelessItems.RETHER_PEARL).pattern(edge).pattern(middle).pattern(edge)
							.define('r', Items.REDSTONE).define('g', Items.GLOWSTONE_DUST).define('p', Items.ENDER_PEARL)
							.unlockedBy("has_ender_pearl", has(Items.ENDER_PEARL)).save(output, key(id));
				}

				/** {@code top} over {@code bottom}; {@code topId} names the criterion. */
				private void column(ItemLike made, ItemLike top, ItemLike bottom, String topId, String id) {
					shaped(RecipeCategory.MISC, made).pattern("t").pattern("b").define('t', top).define('b', bottom)
							.unlockedBy("has_" + topId, has(top)).save(output, key(id));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Wireless Redstone items recipes";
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
			generators.generateFlatItem(WirelessItems.OBSIDIAN_STICK, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(WirelessItems.STONE_BOWL, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(WirelessItems.RETHER_PEARL, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(WirelessItems.WIRELESS_TRANSCEIVER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(WirelessItems.BLAZE_TRANSCEIVER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(WirelessItems.RECEIVER_DISH, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(WirelessItems.BLAZE_RECEIVER_DISH, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Wireless Redstone items models";
		}
	}
}
