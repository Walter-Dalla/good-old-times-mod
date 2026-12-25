package com.goodoldtimes.ee2;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * An item that answers the keys of Equivalent Exchange 2 while it is in the main hand
 * ({@link Ee2Power}). Each hook runs once per press, on the server thread; the stack is the live
 * one in the player's hand and stays the player's.
 */
public interface Ee2KeyItem {
	/** The highest charge level the charge key brings the item to; 0 = it cannot be charged. */
	default int maxCharge() {
		return 0;
	}

	/** The release key. */
	default void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
	}

	/** The toggle key. */
	default void onToggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
	}

	/** The extra key, the original's alternate action. */
	default void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
	}

	/** The attack button, once per press and whatever it points at; the game's own attack or digging goes on apart. */
	default void onLeftClick(ItemStack stack, ServerLevel level, ServerPlayer player) {
	}
}
