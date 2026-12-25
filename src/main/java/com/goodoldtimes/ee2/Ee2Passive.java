package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ee2.ring.BlackHoleBandItem;
import com.goodoldtimes.ee2.ring.EternalDensityItem;
import com.goodoldtimes.ee2.ring.RepairTalismanItem;
import com.goodoldtimes.ee2.ring.VoidRingItem;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/** Registration of the passive items of Equivalent Exchange 2; each creative tab lists its items in this order. */
public final class Ee2Passive {
	/**
	 * What the Gem of Eternal Density or the Void Ring is eating in the hotbar, kept when it is switched off. An id and
	 * not an item, so that one that is gone does not take the gem with it.
	 */
	public static final DataComponentType<Identifier> DENSITY_TARGET = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("ee2_density_target"), DataComponentType.<Identifier>builder()
					.persistent(Identifier.CODEC)
					.networkSynchronized(Identifier.STREAM_CODEC)
					// The held item would replay its raise animation at every change.
					.ignoreSwapAnimation()
					.build());

	public static final RepairTalismanItem TALISMAN_OF_REPAIR = CoreItems.register("talisman_of_repair", RepairTalismanItem::new, new Item.Properties()
			.stacksTo(1));
	public static final EternalDensityItem GEM_OF_ETERNAL_DENSITY = CoreItems.register("gem_of_eternal_density", EternalDensityItem::new, new Item.Properties()
			.stacksTo(1));
	public static final BlackHoleBandItem BLACK_HOLE_BAND = CoreItems.register("black_hole_band", BlackHoleBandItem::new, new Item.Properties()
			.stacksTo(1));
	public static final VoidRingItem VOID_RING = CoreItems.register("void_ring", VoidRingItem::new, new Item.Properties()
			.stacksTo(1));

	private Ee2Passive() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, TALISMAN_OF_REPAIR, GEM_OF_ETERNAL_DENSITY, BLACK_HOLE_BAND,
				VOID_RING);
	}
}
