package com.goodoldtimes.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * The other machines of BuildCraft Factory 3.1.5 in the world: the automatic crafting table, the
 * tank, the pump and the refinery. Called last from {@link BuildCraft#register()}.
 */
public final class BuildCraftFactoryMachines {
	/** Id of the automatic crafting table's block, item, block entity and menu. */
	static final String AUTO_WORKBENCH_ID = "auto_workbench";

	/** The automatic crafting table: wood, strength 1.0, an axe mines it fastest. */
	public static final AutoWorkbenchBlock AUTO_WORKBENCH = CoreBlocks.register(AUTO_WORKBENCH_ID, AutoWorkbenchBlock::new,
			BlockBehaviour.Properties.of().strength(1.0F).sound(BlockSoundSets.WOOD), CoreBlocks.Tool.AXE, CoreBlocks.Tier.ANY);
	public static final BlockItem AUTO_WORKBENCH_ITEM = CoreItems.register(AUTO_WORKBENCH_ID,
			properties -> new BlockItem(AUTO_WORKBENCH, properties), new Item.Properties().useBlockDescriptionPrefix());
	/** The automatic crafting table's block entity, {@code good-old-times:auto_workbench}. */
	public static final BlockEntityType<AutoWorkbenchBlockEntity> AUTO_WORKBENCH_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id(AUTO_WORKBENCH_ID),
			FabricBlockEntityTypeBuilder.create(AutoWorkbenchBlockEntity::new, AUTO_WORKBENCH).build());
	/** The screen of the automatic crafting table, {@code good-old-times:auto_workbench}. */
	private static final MenuType<AutoWorkbenchMenu> AUTO_WORKBENCH_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id(AUTO_WORKBENCH_ID), new MenuType<>(AutoWorkbenchMenu::client, FeatureFlags.VANILLA_SET));

	private BuildCraftFactoryMachines() {
	}

	/** The menu type of the automatic crafting table. */
	public static MenuType<AutoWorkbenchMenu> autoWorkbenchMenu() {
		return AUTO_WORKBENCH_MENU;
	}

	static void register() {
		CoreCreativeTab.add(AUTO_WORKBENCH_ITEM);
		ItemStorage.SIDED.registerForBlockEntity(AutoWorkbenchBlockEntity::itemStorage, AUTO_WORKBENCH_BLOCK_ENTITY);
	}
}
