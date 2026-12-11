package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ironchests.ChestUpgrade;
import com.goodoldtimes.ironchests.ChestVariant;
import com.goodoldtimes.ironchests.IronChests;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

/**
 * Data of Iron Chests: the chest and upgrade recipes (shaped 3 × 3, as in 1.2.5, with the game's
 * copper chests as the copper tier), the five loot tables and the pickaxe tag.
 */
final class IronChestsData {
	private static final TagKey<Item> IRON = tag("c", "ingots/iron");
	private static final TagKey<Item> GOLD = tag("c", "ingots/gold");
	private static final TagKey<Item> DIAMOND = tag("c", "gems/diamond");
	private static final TagKey<Item> COPPER = tag("c", "ingots/copper");
	private static final TagKey<Item> SILVER = tag("c", "ingots/silver");
	/** The game's eight copper chests; no Java constant exists for the item tag. */
	private static final TagKey<Item> COPPER_CHESTS = tag("minecraft", "copper_chests");

	private IronChestsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(BlockTagsData::new);
	}

	private static TagKey<Item> tag(String namespace, String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(namespace, path));
	}

	private static Item chest(ChestVariant variant) {
		return IronChests.item(variant);
	}

	private static Item upgrade(ChestUpgrade upgrade) {
		return IronChests.upgradeItem(upgrade);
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
					Item iron = chest(ChestVariant.IRON);
					Item gold = chest(ChestVariant.GOLD);
					Item diamond = chest(ChestVariant.DIAMOND);
					Item silver = chest(ChestVariant.SILVER);
					Item crystal = chest(ChestVariant.CRYSTAL);

					save(shaped(iron, "III", "IWI", "III").define('I', IRON).define('W', Items.CHEST)
							.unlockedBy("has_iron_ingot", has(IRON)), "iron_chest");
					save(shaped(iron, "IGI", "GKG", "IGI").define('I', IRON).define('G', Items.GLASS).define('K', COPPER_CHESTS)
							.unlockedBy("has_copper_chest", has(COPPER_CHESTS)), "iron_chest_from_copper_chest");
					save(shaped(gold, "OOO", "OiO", "OOO").define('O', GOLD).define('i', iron)
							.unlockedBy("has_iron_chest", has(iron)), "gold_chest");
					save(shaped(gold, "OGO", "GsG", "OGO").define('O', GOLD).define('G', Items.GLASS).define('s', silver)
							.unlockedBy("has_silver_chest", has(silver)), "gold_chest_from_silver_chest");
					save(shaped(diamond, "GGG", "DoD", "GGG").define('G', Items.GLASS).define('D', DIAMOND).define('o', gold)
							.unlockedBy("has_gold_chest", has(gold)), "diamond_chest");
					save(shaped(diamond, "GGG", "GsG", "DDD").define('G', Items.GLASS).define('s', silver).define('D', DIAMOND)
							.unlockedBy("has_silver_chest", has(silver)), "diamond_chest_from_silver_chest");
					save(shaped(silver, "SSS", "SiS", "SSS").define('S', SILVER).define('i', iron)
							.unlockedBy("has_iron_chest", has(iron)), "silver_chest");
					save(shaped(silver, "SGS", "GKG", "SGS").define('S', SILVER).define('G', Items.GLASS).define('K', COPPER_CHESTS)
							.unlockedBy("has_copper_chest", has(COPPER_CHESTS)), "silver_chest_from_copper_chest");
					save(shaped(crystal, "GGG", "GdG", "GGG").define('G', Items.GLASS).define('d', diamond)
							.unlockedBy("has_diamond_chest", has(diamond)), "crystal_chest");

					save(shaped(upgrade(ChestUpgrade.IRON_TO_GOLD), "OOO", "OIO", "OOO").define('O', GOLD).define('I', IRON)
							.unlockedBy("has_iron_chest", has(iron)), ChestUpgrade.IRON_TO_GOLD.id());
					save(shaped(upgrade(ChestUpgrade.GOLD_TO_DIAMOND), "GGG", "DOD", "GGG").define('G', Items.GLASS).define('D', DIAMOND)
							.define('O', GOLD).unlockedBy("has_gold_chest", has(gold)), ChestUpgrade.GOLD_TO_DIAMOND.id());
					save(shaped(upgrade(ChestUpgrade.COPPER_TO_SILVER), "SSS", "SUS", "SSS").define('S', SILVER).define('U', COPPER)
							.unlockedBy("has_copper_chest", has(COPPER_CHESTS)), ChestUpgrade.COPPER_TO_SILVER.id());
					save(shaped(upgrade(ChestUpgrade.SILVER_TO_GOLD), "OGO", "GSG", "OGO").define('O', GOLD).define('G', Items.GLASS)
							.define('S', SILVER).unlockedBy("has_silver_chest", has(silver)), ChestUpgrade.SILVER_TO_GOLD.id());
					save(shaped(upgrade(ChestUpgrade.COPPER_TO_IRON), "IGI", "GUG", "IGI").define('I', IRON).define('G', Items.GLASS)
							.define('U', COPPER).unlockedBy("has_copper_chest", has(COPPER_CHESTS)), ChestUpgrade.COPPER_TO_IRON.id());
					save(shaped(upgrade(ChestUpgrade.DIAMOND_TO_CRYSTAL), "GGG", "GBG", "GGG").define('G', Items.GLASS)
							.define('B', Items.OBSIDIAN).unlockedBy("has_diamond_chest", has(diamond)), ChestUpgrade.DIAMOND_TO_CRYSTAL.id());
				}

				private ShapedRecipeBuilder shaped(ItemLike result, String top, String middle, String bottom) {
					return shaped(RecipeCategory.DECORATIONS, result).pattern(top).pattern(middle).pattern(bottom);
				}

				private void save(ShapedRecipeBuilder builder, String id) {
					builder.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id)));
				}
			};
		}

		@Override
		public String getName() {
			return "Iron Chests recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (ChestVariant variant : ChestVariant.values()) {
				add(IronChests.block(variant), this::createNameableBlockEntityTable);
			}
		}
	}

	static final class BlockTagsData extends FabricTagsProvider.BlockTagsProvider {
		BlockTagsData(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected void addTags(HolderLookup.Provider registries) {
			var pickaxe = builder(BlockTags.MINEABLE_WITH_PICKAXE);
			for (ChestVariant variant : ChestVariant.values()) {
				pickaxe.add(BuiltInRegistries.BLOCK.getResourceKey(IronChests.block(variant)).orElseThrow());
			}
		}
	}
}
