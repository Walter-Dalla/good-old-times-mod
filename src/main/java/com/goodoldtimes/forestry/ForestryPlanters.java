package com.goodoldtimes.forestry;

import java.util.List;
import java.util.stream.Stream;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.forestry.cultivation.PlanterKind;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Forestry's seven planters: a block and an item for each {@link PlanterKind}, under its id, and one
 * block entity type and one menu for all. Called from {@link Forestry#register()}.
 */
public final class ForestryPlanters {
	/** The id of the block entity type and of the menu. */
	public static final String ID = "forestry_planter";

	/** The planters, in the order of {@link PlanterKind}. */
	public static final List<PlanterBlock> BLOCKS = Stream.of(PlanterKind.values()).map(ForestryPlanters::registerBlock).toList();
	/** Their items, in the same order. */
	public static final List<BlockItem> ITEMS = BLOCKS.stream().map(ForestryPlanters::registerItem).toList();

	public static final BlockEntityType<PlanterBlockEntity> BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(ID), FabricBlockEntityTypeBuilder.create(PlanterBlockEntity::new, BLOCKS.toArray(PlanterBlock[]::new)).build());

	/** The screen of every planter; the opening data is the planter's position. */
	public static final ExtendedMenuType<PlanterMenu, BlockPos> MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(ID),
			new ExtendedMenuType<>(PlanterMenu::client, BlockPos.STREAM_CODEC));

	/** The seven items. */
	public static final TagKey<Item> PLANTERS = TagKey.create(Registries.ITEM, GoodOldTimes.id("planters"));

	private ForestryPlanters() {
	}

	private static PlanterBlock registerBlock(PlanterKind kind) {
		return CoreBlocks.register(kind.id(), properties -> new PlanterBlock(kind, properties), FactoryMachineBlock.machineProperties(),
				CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	}

	private static BlockItem registerItem(PlanterBlock block) {
		return CoreItems.register(block.kind().id(), properties -> new BlockItem(block, properties),
				new Item.Properties().useBlockDescriptionPrefix());
	}

	public static PlanterBlock block(PlanterKind kind) {
		return BLOCKS.get(kind.ordinal());
	}

	public static BlockItem item(PlanterKind kind) {
		return ITEMS.get(kind.ordinal());
	}

	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, ITEMS.toArray(BlockItem[]::new));
		FactoryMachineBlockEntity.registerLookups(BLOCK_ENTITY);
	}
}
