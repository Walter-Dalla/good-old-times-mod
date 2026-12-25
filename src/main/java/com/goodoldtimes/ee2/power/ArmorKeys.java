package com.goodoldtimes.ee2.power;

import com.goodoldtimes.ee2.Ee2Power;

import net.minecraft.server.level.ServerPlayer;

/**
 * What the worn armour does with a key that no item in the main hand answers ({@link Ee2Power#setArmorKeys}). Each hook
 * runs once per press, on the server thread, for a player who may act; it looks for itself at what is worn.
 */
public interface ArmorKeys {
	/** The extra key. */
	void extra(ServerPlayer player);

	/** The charge key, sneaking or not. */
	void charge(ServerPlayer player);

	/** The toggle key. */
	void toggle(ServerPlayer player);

	/** The release key. */
	void release(ServerPlayer player);
}
