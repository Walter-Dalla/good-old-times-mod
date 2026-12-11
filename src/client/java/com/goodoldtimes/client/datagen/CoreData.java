package com.goodoldtimes.client.datagen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.CoreTags;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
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
		pack.addProvider(BlockTagsData::new);
		pack.addProvider(ItemTagsData::new);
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

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(CoreItems.SILVER_INGOT, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Core models";
		}
	}
}
