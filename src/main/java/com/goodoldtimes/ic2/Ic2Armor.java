package com.goodoldtimes.ic2;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/**
 * Registration of the IndustrialCraft 2 armour pieces and what they need
 * ({@code docs/modpack/industrialcraft-2-armaduras.md}); called from {@link Ic2#register()}.
 */
public final class Ic2Armor {
	/** The quantum suit's part. */
	public static final Item IRIDIUM_PLATE = CoreItems.register("iridium_plate", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON));

	private Ic2Armor() {
	}

	public static void register() {
		CoreCreativeTab.add(IRIDIUM_PLATE);
	}
}
