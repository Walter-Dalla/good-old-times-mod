package com.goodoldtimes.buildcraft;

import java.util.List;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/**
 * The items of BuildCraft Core 3.1.5: the five gears, crafted one from the other (wood, stone,
 * iron, gold, diamond), and the wrench that turns an engine. Plain items, 64 to the stack; the
 * wrench has no durability. Called from {@link BuildCraft#register()}, before the fluids, so they
 * come first in the creative tab.
 */
public final class BuildCraftItems {
	public static final Item WOODEN_GEAR = plain("wooden_gear");
	public static final Item STONE_GEAR = plain("stone_gear");
	public static final Item IRON_GEAR = plain("iron_gear");
	public static final Item GOLD_GEAR = plain("gold_gear");
	public static final Item DIAMOND_GEAR = plain("diamond_gear");
	/** Turns an engine to the next face with a receiver; {@code buildcraft_wrench}, the mod word in front (ids.md rule 2). */
	public static final Item WRENCH = plain("buildcraft_wrench");

	/** The gears from the cheapest to the dearest, each made from the one before. */
	public static final List<Item> GEARS = List.of(WOODEN_GEAR, STONE_GEAR, IRON_GEAR, GOLD_GEAR, DIAMOND_GEAR);

	private BuildCraftItems() {
	}

	private static Item plain(String path) {
		return CoreItems.register(path, Item::new, new Item.Properties());
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_CORE, WOODEN_GEAR, STONE_GEAR, IRON_GEAR, GOLD_GEAR, DIAMOND_GEAR, WRENCH);
	}
}
