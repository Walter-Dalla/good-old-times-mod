package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Registration of the apiarist's chest ({@code docs/modpack/forestry-apicultor.md}). */
public final class ForestryApiarist {
	/** The id of the chest's block, item, block entity type and menu. */
	public static final String CHEST_ID = "apiarist_chest";

	public static final FactoryMachineBlock CHEST = CoreBlocks.register(CHEST_ID, ChestBlock::new, FactoryMachineBlock.machineProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem CHEST_ITEM = CoreItems.register(CHEST_ID, properties -> new BlockItem(CHEST, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockEntityType<ApiaristChestBlockEntity> CHEST_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(CHEST_ID), FabricBlockEntityTypeBuilder.create(ApiaristChestBlockEntity::new, CHEST).build());
	public static final MenuType<ApiaristChestMenu> CHEST_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(CHEST_ID),
			new MenuType<>(ApiaristChestMenu::client, FeatureFlags.VANILLA_SET));

	private ForestryApiarist() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, CHEST_ITEM);
		// The chest uses no MJ, so engines and power pipes must not find a receiver in it.
		ItemStorage.SIDED.registerForBlockEntity(ContainerStorage::of, CHEST_ENTITY);
	}

	/** A machine that does nothing by itself, so it never ticks. */
	private static final class ChestBlock extends FactoryMachineBlock {
		private ChestBlock(Properties properties) {
			super(properties, ApiaristChestBlockEntity::new);
		}

		@Override
		public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
			return null;
		}
	}
}
