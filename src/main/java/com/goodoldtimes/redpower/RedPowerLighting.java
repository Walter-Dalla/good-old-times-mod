package com.goodoldtimes.redpower;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;

/**
 * RedPower 2's lighting: one {@link LampBlock} per dye colour, ids {@code good-old-times:<colour>_lamp}.
 * {@link RedPowerLamps} registers them; here they are found by colour.
 */
public final class RedPowerLighting {
	private static final Map<DyeColor, LampBlock> LAMPS = byColour(RedPowerLamps.DYE_LAMP);
	private static final Map<DyeColor, BlockItem> LAMP_ITEMS = byColour(RedPowerLamps.DYE_LAMP_ITEM);

	private RedPowerLighting() {
	}

	static void register() {
		RedPowerLamps.register();
	}

	/** The 16 lamps, one per dye colour, in the order of {@link DyeColor}. */
	public static Map<DyeColor, LampBlock> lamps() {
		return LAMPS;
	}

	/** The items of {@link #lamps()}, in the same order. */
	public static Map<DyeColor, BlockItem> lampItems() {
		return LAMP_ITEMS;
	}

	/** @param family one per colour, in the order of {@link DyeColor}, as the table lists them */
	private static <T> Map<DyeColor, T> byColour(List<T> family) {
		Map<DyeColor, T> map = new EnumMap<>(DyeColor.class);
		for (DyeColor colour : DyeColor.values()) {
			map.put(colour, family.get(colour.ordinal()));
		}
		return Collections.unmodifiableMap(map);
	}
}
