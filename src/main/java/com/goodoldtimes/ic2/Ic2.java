package com.goodoldtimes.ic2;

import java.util.EnumMap;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.energy.StorageTier;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of IndustrialCraft 2: the three storage blocks (BatBox, MFE, MFSU) and their
 * items, the block entity type and the menu type they share, and the EU network binding of
 * {@link Ic2Energy}.
 * Ids come from {@link StorageTier#id()}.
 */
public final class Ic2 {
	private static final Map<StorageTier, EuStorageBlock> STORAGE_BLOCKS = new EnumMap<>(StorageTier.class);
	private static final Map<StorageTier, BlockItem> STORAGE_ITEMS = new EnumMap<>(StorageTier.class);

	static {
		for (StorageTier tier : StorageTier.values()) {
			EuStorageBlock block = CoreBlocks.register(tier.id(), properties -> new EuStorageBlock(tier, properties),
					machineProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
			STORAGE_BLOCKS.put(tier, block);
			STORAGE_ITEMS.put(tier, CoreItems.register(tier.id(), properties -> new BlockItem(block, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
		}
	}

	/** One type for the three storage blocks, id {@code good-old-times:eu_storage}. */
	public static final BlockEntityType<EuStorageBlockEntity> EU_STORAGE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("eu_storage"),
			FabricBlockEntityTypeBuilder.create(EuStorageBlockEntity::new, STORAGE_BLOCKS.values().toArray(Block[]::new)).build());

	/** The screen of the three storage blocks, id {@code good-old-times:eu_storage}. */
	public static final MenuType<EuStorageMenu> EU_STORAGE_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id("eu_storage"),
			new MenuType<>(EuStorageMenu::client, FeatureFlags.VANILLA_SET));

	private Ic2() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}, after {@code Core.register()}. */
	public static void register() {
		for (StorageTier tier : StorageTier.values()) {
			CoreCreativeTab.add(STORAGE_ITEMS.get(tier));
		}
		Ic2Energy.EU.registerSelf(EU_STORAGE);
		Ic2Energy.register();
	}

	public static EuStorageBlock storageBlock(StorageTier tier) {
		return STORAGE_BLOCKS.get(tier);
	}

	public static BlockItem storageItem(StorageTier tier) {
		return STORAGE_ITEMS.get(tier);
	}

	/** The electric blocks of 1.2.5: hardness 1.5, metal, dropped only when mined with a pickaxe. */
	private static BlockBehaviour.Properties machineProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(1.5F)
				.sound(BlockSoundSets.METAL)
				.requiresCorrectToolForDrops();
	}
}
