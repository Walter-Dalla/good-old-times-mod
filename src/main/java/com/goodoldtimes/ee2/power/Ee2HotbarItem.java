package com.goodoldtimes.ee2.power;

import com.goodoldtimes.ee2.Ee2KeyItem;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * An item that works by itself while it is one of the nine stacks of the hotbar
 * ({@code docs/modpack/equivalent-exchange-2-poder.md} § Barra rápida). {@link HotbarTicker} calls the hooks once per
 * server tick for each such stack, on the live stack of a player who may act.
 */
public interface Ee2HotbarItem extends Ee2KeyItem {
	/** The stack is the one in the main hand; before {@link #passive}. */
	default void held(ItemStack stack, ServerLevel level, ServerPlayer player) {
	}

	/** Every tick, switched on or off. */
	default void passive(ItemStack stack, ServerLevel level, ServerPlayer player) {
	}

	/** The stack is switched on and there is time left; called once more in the same tick for a {@link #secondMode}. */
	default void active(ItemStack stack, ServerLevel level, ServerPlayer player) {
	}

	/** Whether being switched on spends time. Without it {@link #active} is never called. */
	default boolean hasDuration() {
		return false;
	}

	/** Ticks of duration one tick switched on costs. */
	default int drain(ItemStack stack) {
		return 1;
	}

	/** The time ran out: buys more, which replaces what was left. An item whose effect is free sets its time here instead. */
	default void renew(ItemStack stack, ServerPlayer player) {
		int ticks = PowerPayer.buyDuration(player);
		if (ticks > 0) {
			PowerPayer.setDuration(player, stack.getItem(), ticks);
		}
	}

	/** Whether a second mode, apart from {@link com.goodoldtimes.ee2.Ee2Components#ACTIVE}, is on; it costs 2 more ticks. */
	default boolean secondMode(ItemStack stack) {
		return false;
	}

	/** The second mode could not be paid. The first one is switched off with {@link #onToggle}. */
	default void switchOffSecondMode(ItemStack stack, ServerLevel level, ServerPlayer player) {
	}
}
