package com.goodoldtimes.ee2.pedestal;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** The pedestal as its effect sees it. */
public interface PedestalContext {
	ServerLevel level();

	BlockPos pos();

	/** The held stack itself, never empty. */
	ItemStack stack();

	boolean activated();

	/**
	 * Whether it was switched on since the last tick, or came back switched on with the world. Switched on and off
	 * between two ticks, this and {@link #justDeactivated()} are both true and {@link #activated()} is false.
	 */
	boolean justActivated();

	/** Whether it was switched off since the last tick by a player, a projectile or redstone, not by its effect. */
	boolean justDeactivated();

	/** The effect switches the pedestal off by itself. */
	void deactivate();

	/** Ticks until it can be switched again, counted down after the effect ran. Not saved. */
	int cooldown();

	void setCooldown(int ticks);

	/** The player who last switched it; null after redstone, after a reload, and while that player is not in the server. */
	@Nullable ServerPlayer activator();

	/** A number for the effect alone, saved with the pedestal; 0 when the held item changes. */
	int timer();

	void setTimer(int value);
}
