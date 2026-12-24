package com.goodoldtimes.ee2;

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
import net.minecraft.world.level.material.MapColor;

/** Registration of the alchemical chest of Equivalent Exchange 2 and of the menu it shares with the alchemy bags. */
public final class Ee2Chest {
	/** Hardness 1.5 (BlockEEChest.getHardness); the original never gives it a blast resistance, so it has none. */
	public static final AlchemicalChestBlock ALCHEMICAL_CHEST = CoreBlocks.register("alchemical_chest", AlchemicalChestBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.STONE)
					.requiresCorrectToolForDrops()
					.strength(1.5F, 0.0F)
					.noOcclusion()
					.isRedstoneConductor((state, level, pos) -> false)
					.isSuffocating((state, level, pos) -> false)
					.isViewBlocking((state, level, pos, box) -> false),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem ALCHEMICAL_CHEST_ITEM = CoreItems.register("alchemical_chest",
			properties -> new BlockItem(ALCHEMICAL_CHEST, properties), new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockEntityType<AlchemicalChestBlockEntity> ALCHEMICAL_CHEST_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("alchemical_chest"),
			FabricBlockEntityTypeBuilder.create(AlchemicalChestBlockEntity::new, ALCHEMICAL_CHEST).build());
	public static final MenuType<AlchemicalStorageMenu> ALCHEMICAL_STORAGE_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("ee2_alchemical_storage"), new MenuType<>(AlchemicalStorageMenu::new, FeatureFlags.VANILLA_SET));

	private Ee2Chest() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, ALCHEMICAL_CHEST_ITEM);
	}
}
