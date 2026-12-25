package com.goodoldtimes.ee2.pedestal;

import java.util.HashMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The effect of each item a pedestal holds. An item without one is no pedestal item, and the pedestal throws it out. */
public final class PedestalEffects {
	private static final Map<Item, PedestalEffect> EFFECTS = new HashMap<>();

	private PedestalEffects() {
	}

	/** Called while the mod starts, once per item. */
	public static void register(Item item, PedestalEffect effect) {
		if (EFFECTS.putIfAbsent(item, effect) != null) {
			throw new IllegalStateException("Two pedestal effects for " + item);
		}
	}

	static @Nullable PedestalEffect get(ItemStack stack) {
		return stack.isEmpty() ? null : EFFECTS.get(stack.getItem());
	}
}
