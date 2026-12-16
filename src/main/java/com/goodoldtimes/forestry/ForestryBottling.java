package com.goodoldtimes.forestry;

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

/** Forestry's rain tank and bottler: blocks, block entities and menus. Called from {@link Forestry#register()}. */
public final class ForestryBottling {
	/** The id of the rain tank's block, item, block entity type and menu. */
	public static final String RAIN_TANK_ID = "rain_tank";
	/** The id of the bottler's block, item, block entity type and menu. */
	public static final String BOTTLER_ID = "bottler";

	public static final FactoryMachineBlock RAIN_TANK = CoreBlocks.register(RAIN_TANK_ID,
			properties -> new FactoryMachineBlock(properties, RainTankBlockEntity::new), FactoryMachineBlock.machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem RAIN_TANK_ITEM = CoreItems.register(RAIN_TANK_ID, properties -> new BlockItem(RAIN_TANK, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final BlockEntityType<RainTankBlockEntity> RAIN_TANK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(RAIN_TANK_ID), FabricBlockEntityTypeBuilder.create(RainTankBlockEntity::new, RAIN_TANK).build());

	/** The rain tank's screen. */
	public static final MenuType<RainTankMenu> RAIN_TANK_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(RAIN_TANK_ID),
			new MenuType<>(RainTankMenu::client, FeatureFlags.VANILLA_SET));

	public static final FactoryMachineBlock BOTTLER = CoreBlocks.register(BOTTLER_ID,
			properties -> new FactoryMachineBlock(properties, BottlerBlockEntity::new), FactoryMachineBlock.machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem BOTTLER_ITEM = CoreItems.register(BOTTLER_ID, properties -> new BlockItem(BOTTLER, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final BlockEntityType<BottlerBlockEntity> BOTTLER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(BOTTLER_ID), FabricBlockEntityTypeBuilder.create(BottlerBlockEntity::new, BOTTLER).build());

	/** The bottler's screen. */
	public static final MenuType<BottlerMenu> BOTTLER_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(BOTTLER_ID),
			new MenuType<>(BottlerMenu::client, FeatureFlags.VANILLA_SET));

	private ForestryBottling() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, RAIN_TANK_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, BOTTLER_ITEM);
		FactoryMachineBlockEntity.registerLookups(RAIN_TANK_ENTITY);
		FactoryMachineBlockEntity.registerLookups(BOTTLER_ENTITY);
	}
}
