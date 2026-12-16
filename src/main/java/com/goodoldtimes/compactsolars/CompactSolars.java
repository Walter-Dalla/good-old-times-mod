package com.goodoldtimes.compactsolars;

import java.util.EnumMap;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.Ic2Energy;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of Compact Solars ({@code docs/modpack/compact-solars.md}): a block and its item per
 * {@link SolarArrayKind}, under the kind's id; the three share the block entity type and the menu
 * type {@code good-old-times:solar_array}.
 */
public final class CompactSolars {
	/** Shared id of the block entity type and the menu type. */
	private static final String SOLAR_ARRAY = "solar_array";

	private static final Map<SolarArrayKind, SolarArrayBlock> BLOCKS = new EnumMap<>(SolarArrayKind.class);
	private static final Map<SolarArrayKind, BlockItem> ITEMS = new EnumMap<>(SolarArrayKind.class);

	static {
		for (SolarArrayKind kind : SolarArrayKind.values()) {
			SolarArrayBlock block = CoreBlocks.register(kind.id(), properties -> new SolarArrayBlock(kind, properties),
					arrayProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
			BLOCKS.put(kind, block);
			ITEMS.put(kind, CoreItems.register(kind.id(), properties -> new BlockItem(block, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
		}
	}

	/** One type for the three arrays, id {@code good-old-times:solar_array}. */
	public static final BlockEntityType<SolarArrayBlockEntity> BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id(SOLAR_ARRAY),
			FabricBlockEntityTypeBuilder.create(SolarArrayBlockEntity::new, BLOCKS.values().toArray(Block[]::new)).build());

	/** The screen of the three arrays, id {@code good-old-times:solar_array}. */
	public static final MenuType<SolarArrayMenu> MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(SOLAR_ARRAY),
			new MenuType<>(SolarArrayMenu::client, FeatureFlags.VANILLA_SET));

	private CompactSolars() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		for (SolarArrayKind kind : SolarArrayKind.values()) {
			CoreCreativeTab.add(CoreCreativeTab.Tab.COMPACT_SOLARS, ITEMS.get(kind));
		}
		Ic2Energy.EU.registerSelf(BLOCK_ENTITY);
	}

	public static SolarArrayBlock block(SolarArrayKind kind) {
		return BLOCKS.get(kind);
	}

	public static BlockItem item(SolarArrayKind kind) {
		return ITEMS.get(kind);
	}

	/** Hardness 3 (blast resistance following it), the default sound, dropped only when mined with a pickaxe. */
	private static BlockBehaviour.Properties arrayProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.METAL)
				.strength(3.0F)
				.requiresCorrectToolForDrops();
	}
}
