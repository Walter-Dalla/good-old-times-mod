package com.goodoldtimes.forestry;

import java.util.List;
import java.util.stream.Stream;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.forestry.cultivation.HarvesterKind;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Forestry's nine harvesters: one block and item for each {@link HarvesterKind}, under its id, and
 * one block entity type for all of them. Called from {@link Forestry#register()}.
 */
public final class ForestryHarvesters {
	/** The id of the block entity type. */
	public static final String BLOCK_ENTITY_ID = "forestry_harvester";

	/** The nine blocks, in the order of {@link HarvesterKind}. */
	public static final List<HarvesterBlock> BLOCKS = Stream.of(HarvesterKind.values()).map(ForestryHarvesters::registerBlock).toList();

	public static final BlockEntityType<HarvesterBlockEntity> BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(BLOCK_ENTITY_ID),
			FabricBlockEntityTypeBuilder.create(HarvesterBlockEntity::new, BLOCKS.toArray(HarvesterBlock[]::new)).build());

	private static final List<BlockItem> ITEMS = BLOCKS.stream().map(ForestryHarvesters::registerItem).toList();

	private ForestryHarvesters() {
	}

	/** The harvester of that kind. */
	public static HarvesterBlock block(HarvesterKind kind) {
		return BLOCKS.get(kind.ordinal());
	}

	private static HarvesterBlock registerBlock(HarvesterKind kind) {
		return CoreBlocks.register(kind.id(), properties -> new HarvesterBlock(kind, properties), HarvesterBlock.harvesterProperties(),
				CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	}

	private static BlockItem registerItem(HarvesterBlock block) {
		return CoreItems.register(block.kind().id(), properties -> new BlockItem(block, properties),
				new Item.Properties().useBlockDescriptionPrefix());
	}

	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, ITEMS.toArray(BlockItem[]::new));
		FactoryMachineBlockEntity.registerLookups(BLOCK_ENTITY);
	}
}
