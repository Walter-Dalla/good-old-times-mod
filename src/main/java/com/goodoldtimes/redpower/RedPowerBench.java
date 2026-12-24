package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/** RedPower 2's project table: the block, its block entity and its menu. Spec: {@code docs/modpack/redpower-2-bancada.md}. */
public final class RedPowerBench {
	private static final String PROJECT_TABLE_ID = "project_table";

	/** Stone, hardness 2 (the blast resistance follows it), any pickaxe: the block of the alloy furnace in the original. */
	public static final ProjectTableBlock PROJECT_TABLE = CoreBlocks.register(PROJECT_TABLE_ID, ProjectTableBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.STONE)
					.instrument(NoteBlockInstrument.BASEDRUM)
					.requiresCorrectToolForDrops()
					.strength(2.0F),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem PROJECT_TABLE_ITEM = CoreItems.register(PROJECT_TABLE_ID, properties -> new BlockItem(PROJECT_TABLE, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	/** The block entity type, id {@code good-old-times:project_table}. */
	public static final BlockEntityType<ProjectTableBlockEntity> PROJECT_TABLE_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id(PROJECT_TABLE_ID),
			FabricBlockEntityTypeBuilder.create(ProjectTableBlockEntity::new, PROJECT_TABLE).build());

	/** The menu type, id {@code good-old-times:project_table}. */
	public static final MenuType<ProjectTableMenu> PROJECT_TABLE_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id(PROJECT_TABLE_ID), new MenuType<>(ProjectTableMenu::client, FeatureFlags.VANILLA_SET));

	private RedPowerBench() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_CORE, PROJECT_TABLE_ITEM);
	}
}
