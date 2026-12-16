package com.goodoldtimes.logisticspipes;

import java.util.EnumMap;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * The pipes of Logistics Pipes 0.2.5B in the world: one block and item per
 * {@link LogisticsPipeKind}, under the kind's id, and the one block entity type they share, which
 * takes items by face as BuildCraft's item pipes do.
 */
public final class LogisticsBlocks {
	private static final Map<LogisticsPipeKind, LogisticsPipeBlock> BLOCKS = new EnumMap<>(LogisticsPipeKind.class);
	private static final Map<LogisticsPipeKind, BlockItem> ITEMS = new EnumMap<>(LogisticsPipeKind.class);

	static {
		for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
			LogisticsPipeBlock block = CoreBlocks.register(kind.id(), properties -> new LogisticsPipeBlock(kind, properties),
					BuildCraftTransport.pipeProperties(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
			BLOCKS.put(kind, block);
			ITEMS.put(kind, CoreItems.register(kind.id(), properties -> new BlockItem(block, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
		}
	}

	/** The block entity of every logistics pipe, {@code good-old-times:logistics_pipe}. */
	public static final BlockEntityType<LogisticsPipeBlockEntity> PIPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("logistics_pipe"),
			FabricBlockEntityTypeBuilder.create(LogisticsPipeBlockEntity::new, BLOCKS.values().toArray(Block[]::new)).build());

	/** The list of the basic pipe and of three modules, {@code good-old-times:logistics_item_sink}. */
	public static final ExtendedMenuType<ItemSinkMenu, ItemSinkMenu.Opening> ITEM_SINK_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("logistics_item_sink"), new ExtendedMenuType<>(ItemSinkMenu::client, ItemSinkMenu.Opening.CODEC));

	private LogisticsBlocks() {
	}

	/** Called from {@code LogisticsPipes.register()}. */
	public static void register() {
		ITEMS.values().forEach(item -> CoreCreativeTab.add(CoreCreativeTab.Tab.LOGISTICS_PIPES, item));
		ItemStorage.SIDED.registerForBlockEntity(ItemPipeBlockEntity::itemStorage, PIPE);
		LogisticsLevel.register();
		LogisticsDisplay.register();
		PipeLogics.register(LogisticsPipeKind.BASIC, BasicLogic::new);
	}

	public static LogisticsPipeBlock block(LogisticsPipeKind kind) {
		return BLOCKS.get(kind);
	}

	public static BlockItem item(LogisticsPipeKind kind) {
		return ITEMS.get(kind);
	}
}
