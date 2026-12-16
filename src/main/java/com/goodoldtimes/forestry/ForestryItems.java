package com.goodoldtimes.forestry;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/**
 * The parts of Forestry: the bronze, copper and tin gears, the sturdy machine and the wrench.
 * Plain items, 64 to the stack (the original's items all stacked to 64, the wrench too). Called
 * from {@link Forestry#register()}, after the resources, so they follow them in the creative tab.
 */
public final class ForestryItems {
	public static final Item BRONZE_GEAR = plain("bronze_gear");
	public static final Item COPPER_GEAR = plain("copper_gear");
	public static final Item TIN_GEAR = plain("tin_gear");
	public static final Item STURDY_MACHINE = plain("sturdy_machine");
	/** Forestry's wrench, {@code forestry_wrench}, the mod word in front (ids.md rule 2). */
	public static final Item WRENCH = plain("forestry_wrench");

	private ForestryItems() {
	}

	private static Item plain(String path) {
		return CoreItems.register(path, Item::new, new Item.Properties());
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, BRONZE_GEAR, COPPER_GEAR, TIN_GEAR, STURDY_MACHINE, WRENCH);
	}
}
