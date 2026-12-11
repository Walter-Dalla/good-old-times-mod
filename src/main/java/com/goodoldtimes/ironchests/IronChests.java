package com.goodoldtimes.ironchests;

import java.util.EnumMap;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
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
 * Registration of Iron Chests: the five chest blocks and their items, the one block entity type
 * they share, one menu type per chest, the six upgrade items, and their place in the creative tab.
 * Ids come from {@link ChestVariant#id()} and {@link ChestUpgrade#id()}.
 */
public final class IronChests {
	private static final Map<ChestVariant, IronChestBlock> BLOCKS = new EnumMap<>(ChestVariant.class);
	private static final Map<ChestVariant, BlockItem> ITEMS = new EnumMap<>(ChestVariant.class);

	static {
		for (ChestVariant variant : ChestVariant.values()) {
			IronChestBlock block = registerBlock(variant);
			BLOCKS.put(variant, block);
			ITEMS.put(variant, CoreItems.register(variant.id(), properties -> new BlockItem(block, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
		}
	}

	/** One type for the five chests, id {@code good-old-times:iron_chest}. */
	public static final BlockEntityType<IronChestBlockEntity> BLOCK_ENTITY_TYPE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("iron_chest"),
			FabricBlockEntityTypeBuilder.create(IronChestBlockEntity::new, BLOCKS.values().toArray(Block[]::new)).build());

	private static final Map<ChestVariant, MenuType<IronChestMenu>> MENU_TYPES = new EnumMap<>(ChestVariant.class);

	static {
		for (ChestVariant variant : ChestVariant.values()) {
			MENU_TYPES.put(variant, Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(variant.id()),
					new MenuType<>((containerId, inventory) -> IronChestMenu.client(variant, containerId, inventory), FeatureFlags.VANILLA_SET)));
		}
	}

	private static final Map<ChestUpgrade, ChestUpgradeItem> UPGRADES = new EnumMap<>(ChestUpgrade.class);

	static {
		for (ChestUpgrade upgrade : ChestUpgrade.values()) {
			UPGRADES.put(upgrade, CoreItems.register(upgrade.id(), properties -> new ChestUpgradeItem(upgrade, properties),
					new Item.Properties().stacksTo(1)));
		}
	}

	private IronChests() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}, after {@code Core.register()}. */
	public static void register() {
		for (ChestVariant variant : ChestVariant.values()) {
			CoreCreativeTab.add(ITEMS.get(variant));
		}
		for (ChestUpgrade upgrade : ChestUpgrade.values()) {
			CoreCreativeTab.add(UPGRADES.get(upgrade));
		}
		UseBlockCallback.EVENT.register(ChestUpgradeItem::onUseBlock);
	}

	public static ChestUpgradeItem upgradeItem(ChestUpgrade upgrade) {
		return UPGRADES.get(upgrade);
	}

	public static IronChestBlock block(ChestVariant variant) {
		return BLOCKS.get(variant);
	}

	public static BlockItem item(ChestVariant variant) {
		return ITEMS.get(variant);
	}

	/** Menu type of the chest screen of {@code variant}, id {@code good-old-times:<variant.id()>}. */
	public static MenuType<IronChestMenu> menuType(ChestVariant variant) {
		return MENU_TYPES.get(variant);
	}

	private static IronChestBlock registerBlock(ChestVariant variant) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, GoodOldTimes.id(variant.id()));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(3.0F)
				.sound(BlockSoundSets.METAL)
				.requiresCorrectToolForDrops()
				.setId(key);
		return Registry.register(BuiltInRegistries.BLOCK, key, new IronChestBlock(variant, properties));
	}
}
