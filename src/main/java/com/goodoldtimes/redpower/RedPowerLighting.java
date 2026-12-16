package com.goodoldtimes.redpower;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** RedPower 2's lighting: one {@link LampBlock} per dye colour, ids {@code good-old-times:<colour>_lamp}. */
public final class RedPowerLighting {
	private static final Map<DyeColor, LampBlock> LAMPS = new EnumMap<>(DyeColor.class);
	private static final Map<DyeColor, BlockItem> LAMP_ITEMS = new EnumMap<>(DyeColor.class);

	static {
		for (DyeColor colour : DyeColor.values()) {
			String id = colour.getName() + "_lamp";
			LampBlock lamp = CoreBlocks.register(id, LampBlock::new,
					BlockBehaviour.Properties.of()
							.mapColor(MapColor.WOOD)
							.strength(0.5F)
							.lightLevel(state -> state.getValue(LampBlock.LIT) ? LampBlock.LIGHT : 0),
					CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
			LAMPS.put(colour, lamp);
			LAMP_ITEMS.put(colour, CoreItems.register(id, properties -> new BlockItem(lamp, properties),
					new Item.Properties().useBlockDescriptionPrefix()));
		}
	}

	private RedPowerLighting() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_LIGHTING, LAMP_ITEMS.values().toArray(new Item[0]));
	}

	/** The 16 lamps, one per dye colour, in the order of {@link DyeColor}. */
	public static Map<DyeColor, LampBlock> lamps() {
		return Collections.unmodifiableMap(LAMPS);
	}

	/** The items of {@link #lamps()}, in the same order. */
	public static Map<DyeColor, BlockItem> lampItems() {
		return Collections.unmodifiableMap(LAMP_ITEMS);
	}
}
