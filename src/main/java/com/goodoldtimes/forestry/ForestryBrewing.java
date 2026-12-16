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

/** Forestry's fermenter, still and squeezer: blocks, block entities and menus. Called from {@link Forestry#register()}. */
public final class ForestryBrewing {
	/** The id of the fermenter's block, item, block entity type and menu. */
	public static final String FERMENTER_ID = "fermenter";

	public static final FactoryMachineBlock FERMENTER = CoreBlocks.register(FERMENTER_ID,
			properties -> new FactoryMachineBlock(properties, FermenterBlockEntity::new), FactoryMachineBlock.machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem FERMENTER_ITEM = CoreItems.register(FERMENTER_ID, properties -> new BlockItem(FERMENTER, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final BlockEntityType<FermenterBlockEntity> FERMENTER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(FERMENTER_ID), FabricBlockEntityTypeBuilder.create(FermenterBlockEntity::new, FERMENTER).build());

	/** The fermenter's screen. */
	public static final MenuType<FermenterMenu> FERMENTER_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(FERMENTER_ID),
			new MenuType<>(FermenterMenu::client, FeatureFlags.VANILLA_SET));

	/** The id of the still's block, item, block entity type and menu. */
	public static final String STILL_ID = "still";

	public static final FactoryMachineBlock STILL = CoreBlocks.register(STILL_ID,
			properties -> new FactoryMachineBlock(properties, StillBlockEntity::new), FactoryMachineBlock.machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem STILL_ITEM = CoreItems.register(STILL_ID, properties -> new BlockItem(STILL, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final BlockEntityType<StillBlockEntity> STILL_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(STILL_ID), FabricBlockEntityTypeBuilder.create(StillBlockEntity::new, STILL).build());

	/** The still's screen. */
	public static final MenuType<StillMenu> STILL_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(STILL_ID),
			new MenuType<>(StillMenu::client, FeatureFlags.VANILLA_SET));

	/** The id of the squeezer's block, item, block entity type and menu. */
	public static final String SQUEEZER_ID = "squeezer";

	public static final FactoryMachineBlock SQUEEZER = CoreBlocks.register(SQUEEZER_ID,
			properties -> new FactoryMachineBlock(properties, SqueezerBlockEntity::new), FactoryMachineBlock.machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem SQUEEZER_ITEM = CoreItems.register(SQUEEZER_ID, properties -> new BlockItem(SQUEEZER, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final BlockEntityType<SqueezerBlockEntity> SQUEEZER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(SQUEEZER_ID), FabricBlockEntityTypeBuilder.create(SqueezerBlockEntity::new, SQUEEZER).build());

	/** The squeezer's screen. */
	public static final MenuType<SqueezerMenu> SQUEEZER_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(SQUEEZER_ID),
			new MenuType<>(SqueezerMenu::client, FeatureFlags.VANILLA_SET));

	private ForestryBrewing() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, FERMENTER_ITEM, STILL_ITEM, SQUEEZER_ITEM);
		FactoryMachineBlockEntity.registerLookups(FERMENTER_ENTITY);
		FactoryMachineBlockEntity.registerLookups(STILL_ENTITY);
		FactoryMachineBlockEntity.registerLookups(SQUEEZER_ENTITY);
	}
}
