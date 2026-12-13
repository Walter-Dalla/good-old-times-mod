package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Materials;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

/**
 * Data of the IndustrialCraft 2 construction blocks: tags, recipes, loot and models. Called from
 * {@link Ic2Data#addProviders}.
 */
final class Ic2ConstructionData {
	private static final TagKey<Block> BRONZE_STORAGE_BLOCKS = blockTag("storage_blocks/bronze");
	private static final TagKey<Block> URANIUM_STORAGE_BLOCKS = blockTag("storage_blocks/uranium");
	private static final TagKey<Item> BRONZE_STORAGE_BLOCK_ITEMS = itemTag("storage_blocks/bronze");
	private static final TagKey<Item> URANIUM_STORAGE_BLOCK_ITEMS = itemTag("storage_blocks/uranium");
	private static final TagKey<Item> URANIUM_INGOTS = itemTag("ingots/uranium");

	private Ic2ConstructionData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.blockTag(BRONZE_STORAGE_BLOCKS, Ic2Construction.BRONZE_BLOCK);
		CoreData.blockTag(URANIUM_STORAGE_BLOCKS, Ic2Construction.URANIUM_BLOCK);
		CoreData.blockTag(ConventionalBlockTags.STORAGE_BLOCKS, Ic2Construction.BRONZE_BLOCK, Ic2Construction.URANIUM_BLOCK);
		CoreData.itemTag(BRONZE_STORAGE_BLOCK_ITEMS, Ic2Construction.BRONZE_BLOCK_ITEM);
		CoreData.itemTag(URANIUM_STORAGE_BLOCK_ITEMS, Ic2Construction.URANIUM_BLOCK_ITEM);
		CoreData.itemTag(ConventionalItemTags.STORAGE_BLOCKS, Ic2Construction.BRONZE_BLOCK_ITEM, Ic2Construction.URANIUM_BLOCK_ITEM);
		CoreData.blockTag(BlockTags.DOORS, Ic2Construction.REINFORCED_DOOR);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	private static TagKey<Block> blockTag(String path) {
		return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", path));
	}

	private static TagKey<Item> itemTag(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
	}

	/**
	 * Nine ingots make a metal block and the block gives the nine back, for bronze and uranium; the
	 * reinforced stone, glass and door as 1.2.5 made them.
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
					storage(Ic2Construction.BRONZE_BLOCK_ITEM, CoreTags.BRONZE_INGOTS, CoreItems.BRONZE_INGOT, "bronze");
					storage(Ic2Construction.URANIUM_BLOCK_ITEM, URANIUM_INGOTS, Ic2Materials.URANIUM_INGOT, "uranium");
					shaped(RecipeCategory.BUILDING_BLOCKS, Ic2Construction.REINFORCED_STONE_ITEM, 8)
							.pattern("SSS").pattern("SAS").pattern("SSS")
							.define('S', Items.STONE)
							.define('A', Ic2Materials.ADVANCED_ALLOY)
							.unlockedBy("has_advanced_alloy", has(Ic2Materials.ADVANCED_ALLOY))
							.save(output, key("reinforced_stone"));
					shaped(RecipeCategory.BUILDING_BLOCKS, Ic2Construction.REINFORCED_GLASS_ITEM, 7)
							.pattern("GAG").pattern("GGG").pattern("GAG")
							.define('G', Items.GLASS)
							.define('A', Ic2Materials.ADVANCED_ALLOY)
							.unlockedBy("has_advanced_alloy", has(Ic2Materials.ADVANCED_ALLOY))
							.save(output, key("reinforced_glass"));
					shaped(RecipeCategory.BUILDING_BLOCKS, Ic2Construction.REINFORCED_GLASS_ITEM, 7)
							.pattern("GGG").pattern("AGA").pattern("GGG")
							.define('G', Items.GLASS)
							.define('A', Ic2Materials.ADVANCED_ALLOY)
							.unlockedBy("has_advanced_alloy", has(Ic2Materials.ADVANCED_ALLOY))
							.save(output, key("reinforced_glass_sideways"));
					shaped(RecipeCategory.REDSTONE, Ic2Construction.REINFORCED_DOOR_ITEM)
							.pattern("SS").pattern("SS").pattern("SS")
							.define('S', Ic2Construction.REINFORCED_STONE_ITEM)
							.unlockedBy("has_reinforced_stone", has(Ic2Construction.REINFORCED_STONE_ITEM))
							.save(output, key("reinforced_door"));
				}

				private void storage(ItemLike block, TagKey<Item> ingots, ItemLike ingot, String metal) {
					shaped(RecipeCategory.BUILDING_BLOCKS, block)
							.pattern("###").pattern("###").pattern("###")
							.define('#', ingots)
							.unlockedBy("has_" + metal + "_ingot", has(ingots))
							.save(output, key(metal + "_block"));
					shapeless(RecipeCategory.MISC, ingot, 9)
							.requires(block)
							.unlockedBy("has_" + metal + "_block", has(block))
							.save(output, key(metal + "_ingot_from_" + metal + "_block"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 construction recipes";
		}
	}

	/**
	 * The construction blocks drop themselves, except the reinforced glass (only to Silk Touch, like
	 * the game's glass) and the door (one item, from its lower half).
	 */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(Ic2Construction.BRONZE_BLOCK);
			dropSelf(Ic2Construction.URANIUM_BLOCK);
			dropSelf(Ic2Construction.REINFORCED_STONE);
			dropWhenSilkTouch(Ic2Construction.REINFORCED_GLASS);
			add(Ic2Construction.REINFORCED_DOOR, createDoorTable(Ic2Construction.REINFORCED_DOOR));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 construction loot";
		}
	}

	/**
	 * The bronze block, the reinforced stone and glass are one texture all round; the uranium block
	 * has its own top and bottom; the door uses the game's door models and a flat item.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(Ic2Construction.BRONZE_BLOCK);
			generators.createTrivialBlock(Ic2Construction.URANIUM_BLOCK, TexturedModel.COLUMN);
			generators.createTrivialCube(Ic2Construction.REINFORCED_STONE);
			generators.createTrivialCube(Ic2Construction.REINFORCED_GLASS);
			generators.createDoor(Ic2Construction.REINFORCED_DOOR);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 construction models";
		}
	}
}
