package com.goodoldtimes.client.datagen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.CoreTags;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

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
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

/**
 * Data of the core, and the single writer of every block and item tag of the pack (two tag
 * providers of one registry overwrite each other's files). The block tags start with the mining
 * tags of {@link CoreBlocks#mined()}; any {@code <Mod>Data.addProviders} adds its own tags through
 * {@link #blockTag} and {@link #itemTag}, which the providers read once every {@code addProviders}
 * has returned.
 */
final class CoreData {
	private static final Map<TagKey<Block>, List<Block>> BLOCK_TAGS = new LinkedHashMap<>();
	private static final Map<TagKey<Item>, List<ItemLike>> ITEM_TAGS = new LinkedHashMap<>();

	private CoreData() {
	}

	/** Called first from {@code GoodOldTimesDataGenerator}. */
	static void addProviders(FabricDataGenerator.Pack pack) {
		itemTag(CoreTags.SILVER_INGOTS, CoreItems.SILVER_INGOT);
		itemTag(CoreTags.TIN_INGOTS, CoreItems.TIN_INGOT);
		itemTag(CoreTags.BRONZE_INGOTS, CoreItems.BRONZE_INGOT);
		itemTag(ConventionalItemTags.INGOTS, CoreItems.SILVER_INGOT, CoreItems.TIN_INGOT, CoreItems.BRONZE_INGOT);
		itemTag(CoreTags.TIN_ORE_ITEMS, CoreItems.TIN_ORE);
		itemTag(ConventionalItemTags.ORES, CoreItems.TIN_ORE);
		itemTag(CoreTags.TIN_STORAGE_BLOCK_ITEMS, CoreItems.TIN_BLOCK);
		itemTag(ConventionalItemTags.STORAGE_BLOCKS, CoreItems.TIN_BLOCK);
		blockTag(CoreTags.TIN_ORES, CoreBlocks.TIN_ORE);
		blockTag(ConventionalBlockTags.ORES, CoreBlocks.TIN_ORE);
		blockTag(ConventionalBlockTags.ORES_IN_GROUND_STONE, CoreBlocks.TIN_ORE);
		blockTag(CoreTags.TIN_STORAGE_BLOCKS, CoreBlocks.TIN_BLOCK);
		blockTag(ConventionalBlockTags.STORAGE_BLOCKS, CoreBlocks.TIN_BLOCK);
		pack.addProvider(BlockTagsData::new);
		pack.addProvider(ItemTagsData::new);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/** Queues {@code blocks} for {@code tag}, written after the mining tags. */
	static void blockTag(TagKey<Block> tag, Block... blocks) {
		BLOCK_TAGS.computeIfAbsent(tag, key -> new ArrayList<>()).addAll(List.of(blocks));
	}

	/** Queues {@code items} for {@code tag}. */
	static void itemTag(TagKey<Item> tag, ItemLike... items) {
		ITEM_TAGS.computeIfAbsent(tag, key -> new ArrayList<>()).addAll(List.of(items));
	}

	private static TagKey<Block> toolTag(CoreBlocks.Tool tool) {
		return switch (tool) {
			case PICKAXE -> BlockTags.MINEABLE_WITH_PICKAXE;
			case AXE -> BlockTags.MINEABLE_WITH_AXE;
			case SHOVEL -> BlockTags.MINEABLE_WITH_SHOVEL;
			case HOE -> BlockTags.MINEABLE_WITH_HOE;
			case NONE -> null;
		};
	}

	private static TagKey<Block> tierTag(CoreBlocks.Tier tier) {
		return switch (tier) {
			case STONE -> BlockTags.NEEDS_STONE_TOOL;
			case IRON -> BlockTags.NEEDS_IRON_TOOL;
			case DIAMOND -> BlockTags.NEEDS_DIAMOND_TOOL;
			case ANY -> null;
		};
	}

	private static void add(Map<TagKey<Block>, Set<Block>> tags, TagKey<Block> tag, Block block) {
		if (tag != null) {
			tags.computeIfAbsent(tag, key -> new LinkedHashSet<>()).add(block);
		}
	}

	static final class BlockTagsData extends FabricTagsProvider.BlockTagsProvider {
		BlockTagsData(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected void addTags(HolderLookup.Provider registries) {
			Map<TagKey<Block>, Set<Block>> tags = new LinkedHashMap<>();
			for (CoreBlocks.Mined mined : CoreBlocks.mined()) {
				add(tags, toolTag(mined.tool()), mined.block());
				add(tags, tierTag(mined.tier()), mined.block());
			}
			BLOCK_TAGS.forEach((tag, blocks) -> blocks.forEach(block -> add(tags, tag, block)));
			tags.forEach((tag, blocks) -> {
				var builder = builder(tag);
				for (Block block : blocks) {
					builder.add(BuiltInRegistries.BLOCK.getResourceKey(block).orElseThrow());
				}
			});
		}
	}

	static final class ItemTagsData extends FabricTagsProvider.ItemTagsProvider {
		ItemTagsData(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected void addTags(HolderLookup.Provider registries) {
			ITEM_TAGS.forEach((tag, items) -> {
				Set<Item> unique = new LinkedHashSet<>();
				items.forEach(item -> unique.add(item.asItem()));
				var builder = builder(tag);
				for (Item item : unique) {
					builder.add(BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow());
				}
			});
		}
	}

	/**
	 * Tin: smelting and blasting of the ore, nine ingots (by {@code #c:ingots/tin}) to a block and the
	 * block back to nine. No recipe makes bronze.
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
					Ingredient ore = Ingredient.of(CoreItems.TIN_ORE);
					SimpleCookingRecipeBuilder.smelting(ore, RecipeCategory.MISC, CookingBookCategory.MISC, CoreItems.TIN_INGOT, 0.7F, 200)
							.unlockedBy("has_tin_ore", has(CoreItems.TIN_ORE))
							.save(output, key("tin_ingot_from_smelting_tin_ore"));
					SimpleCookingRecipeBuilder.blasting(ore, RecipeCategory.MISC, CookingBookCategory.MISC, CoreItems.TIN_INGOT, 0.7F, 100)
							.unlockedBy("has_tin_ore", has(CoreItems.TIN_ORE))
							.save(output, key("tin_ingot_from_blasting_tin_ore"));
					shaped(RecipeCategory.BUILDING_BLOCKS, CoreItems.TIN_BLOCK)
							.pattern("###").pattern("###").pattern("###")
							.define('#', CoreTags.TIN_INGOTS)
							.unlockedBy("has_tin_ingot", has(CoreTags.TIN_INGOTS))
							.save(output, key("tin_block"));
					shapeless(RecipeCategory.MISC, CoreItems.TIN_INGOT, 9)
							.requires(CoreItems.TIN_BLOCK)
							.unlockedBy("has_tin_block", has(CoreItems.TIN_BLOCK))
							.save(output, key("tin_ingot_from_tin_block"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Core recipes";
		}
	}

	/** The tin ore and the tin block drop themselves. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(CoreBlocks.TIN_ORE);
			dropSelf(CoreBlocks.TIN_BLOCK);
		}

		@Override
		public String getName() {
			return "Core loot";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(CoreBlocks.TIN_ORE);
			generators.createTrivialCube(CoreBlocks.TIN_BLOCK);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(CoreItems.SILVER_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(CoreItems.TIN_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(CoreItems.BRONZE_INGOT, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Core models";
		}
	}
}
