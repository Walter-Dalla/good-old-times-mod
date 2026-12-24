package com.goodoldtimes.ee2;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/** Registration of the plain blocks and items of Equivalent Exchange 2 passive items; each creative tab lists its items in this order. */
public final class Ee2Passive {
	public static final Item TALISMAN_OF_REPAIR = CoreItems.register("talisman_of_repair", Item::new, new Item.Properties()
			.stacksTo(1));
	public static final Item GEM_OF_ETERNAL_DENSITY = CoreItems.register("gem_of_eternal_density", Item::new, new Item.Properties()
			.stacksTo(1));
	public static final Item BLACK_HOLE_BAND = CoreItems.register("black_hole_band", Item::new, new Item.Properties()
			.stacksTo(1));
	public static final Item VOID_RING = CoreItems.register("void_ring", Item::new, new Item.Properties()
			.stacksTo(1));

	private Ee2Passive() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, TALISMAN_OF_REPAIR, GEM_OF_ETERNAL_DENSITY, BLACK_HOLE_BAND,
				VOID_RING);
	}
}
