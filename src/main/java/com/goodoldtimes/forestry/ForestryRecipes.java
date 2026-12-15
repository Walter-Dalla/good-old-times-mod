package com.goodoldtimes.forestry;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/** Registration of the plain blocks and items of Forestry recipes; the creative tab lists them in this order. */
public final class ForestryRecipes {
	public static final Item MOULDY_WHEAT = CoreItems.register("mouldy_wheat", Item::new, new Item.Properties());
	public static final Item DECAYING_WHEAT = CoreItems.register("decaying_wheat", Item::new, new Item.Properties());
	public static final Item MULCH = CoreItems.register("mulch", Item::new, new Item.Properties());
	public static final Item HARDENED_MACHINE = CoreItems.register("hardened_machine", Item::new, new Item.Properties());
	public static final Item IMPREGNATED_STICK = CoreItems.register("impregnated_stick", Item::new, new Item.Properties());
	public static final Item WOOD_PULP = CoreItems.register("wood_pulp", Item::new, new Item.Properties());

	private ForestryRecipes() {
	}

	static void register() {
		CoreCreativeTab.add(MOULDY_WHEAT, DECAYING_WHEAT, MULCH, HARDENED_MACHINE, IMPREGNATED_STICK, WOOD_PULP);
	}
}
