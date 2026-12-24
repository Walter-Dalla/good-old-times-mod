package com.goodoldtimes.redpower;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;

/** Registration of RedPower 2's saws ({@code docs/modpack/redpower-2-serras.md}): each lasts 1.2.5's own number of uses plus one. */
public final class RedPowerSaws {
	public static final SawItem IRON_HANDSAW = CoreItems.register("iron_handsaw", properties -> new SawItem(properties, 321, 0), new Item.Properties());
	public static final SawItem RUBY_HANDSAW = CoreItems.register("ruby_handsaw", properties -> new SawItem(properties, 641, 1), new Item.Properties());
	public static final SawItem EMERALD_HANDSAW = CoreItems.register("emerald_handsaw", properties -> new SawItem(properties, 641, 1), new Item.Properties());
	public static final SawItem SAPPHIRE_HANDSAW = CoreItems.register("sapphire_handsaw", properties -> new SawItem(properties, 641, 1), new Item.Properties());
	public static final SawItem DIAMOND_HANDSAW = CoreItems.register("diamond_handsaw", properties -> new SawItem(properties, 1281, 2), new Item.Properties());

	private RedPowerSaws() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_CORE, IRON_HANDSAW, RUBY_HANDSAW, EMERALD_HANDSAW, SAPPHIRE_HANDSAW,
				DIAMOND_HANDSAW);
	}
}
