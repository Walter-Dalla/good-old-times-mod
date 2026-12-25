package com.goodoldtimes.ee2.energy;

import java.util.HashMap;
import java.util.Map;

import com.goodoldtimes.ee2.energy.PedestalSlots.Place;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * How much faster the machines of Equivalent Exchange 2 work in each dimension, because of the time pedestals and of
 * the watches in use there ({@code docs/modpack/equivalent-exchange-2-energia.md}). In memory only: a pedestal that
 * was saved switched on calls {@link #pedestalOn} again on its first tick. Server only.
 */
public final class TimeFactor {
	/** The block entity of a pedestal, as the validation sees it. */
	public interface Pedestal {
		/** Whether it is switched on, whatever it holds now. */
		boolean activated();
	}

	private static final Map<ServerLevel, TimeFactor> LEVELS = new HashMap<>();

	static {
		// Nothing to validate or to forget before the first use of this class.
		ServerTickEvents.END_LEVEL_TICK.register(TimeFactor::validate);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LEVELS.keySet().removeIf(level -> level.getServer() == server));
	}

	private final PedestalSlots pedestals = new PedestalSlots();
	private int watches;

	private TimeFactor() {
	}

	/** What the machines of the dimension multiply their work by: 1 when nothing bends time. */
	public static float of(ServerLevel level) {
		TimeFactor factor = in(level);
		return TimeFactorRule.reciprocal(factor.pedestals.factor(place -> isOn(level, place)) * TimeFactorRule.watchFactor(factor.watches));
	}

	/** A pedestal holding the watch was switched on, or came back switched on with its chunk. */
	public static void pedestalOn(ServerLevel level, BlockPos pos) {
		in(level).pedestals.add(pos.getX(), pos.getY(), pos.getZ(), place -> isOn(level, place));
	}

	/** Forgets the pedestals that are gone or switched off; also done at the end of each tick. */
	public static void validate(ServerLevel level) {
		in(level).pedestals.validate(place -> isOn(level, place));
	}

	/** How many times the watches in use in the dimension count, all together. */
	public static void setWatches(ServerLevel level, int watches) {
		in(level).watches = watches;
	}

	private static TimeFactor in(ServerLevel level) {
		return LEVELS.computeIfAbsent(level, key -> new TimeFactor());
	}

	/** A pedestal in a chunk that is not loaded cannot have been switched off: it goes on counting. */
	private static boolean isOn(ServerLevel level, Place place) {
		BlockPos pos = new BlockPos(place.x(), place.y(), place.z());
		return !level.hasChunkAt(pos) || level.getBlockEntity(pos) instanceof Pedestal pedestal && pedestal.activated();
	}
}
