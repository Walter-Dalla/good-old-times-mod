package com.goodoldtimes.logisticspipes.logic;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.logisticspipes.routing.SinkReply;
import java.util.List;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

/**
 * Which face a chassis points at, and how it accepts an item through its modules.
 * Spec: {@code docs/modpack/logistics-pipes-chassis.md}.
 */
public final class ChassisRule {
	private static final MjSide[] SIDES = MjSide.values();

	/** What a module in a chassis slot answers about an item. The chassis puts the room of its inventory in place of the reply's own limit. */
	@FunctionalInterface
	public interface Module<K> {
		/** Null when the module does not want the item. */
		@Nullable SinkReply sinks(K item);
	}

	/**
	 * A stack that arrived at the chassis, divided by the room left for it.
	 *
	 * @param stays       how many the chassis keeps
	 * @param routedAgain how many go on to look for another destination
	 */
	public record Split(int stays, int routedAgain) {
	}

	private ChassisRule() {
	}

	/**
	 * The next face to point at: the first usable one after {@code current}, which is itself tried last.
	 *
	 * @param current the face pointed at now; null searches as from {@link MjSide#DOWN}
	 * @param usable  whether the arm of a face is connected, to a plain pipe too, and is not a routed exit
	 * @return null when no face is usable: the chassis then stays as it is
	 */
	public static @Nullable MjSide nextOrientation(@Nullable MjSide current, Predicate<MjSide> usable) {
		int start = current == null ? MjSide.DOWN.ordinal() : current.ordinal();
		for (int step = 1; step <= SIDES.length; step++) {
			MjSide side = SIDES[(start + step) % SIDES.length];
			if (usable.test(side)) {
				return side;
			}
		}
		return null;
	}

	/** Whether the chassis may keep its face; when not, it takes the {@link #nextOrientation}. */
	public static boolean valid(@Nullable MjSide current, Predicate<MjSide> usable) {
		return current != null && usable.test(current);
	}

	/**
	 * The chassis' answer about an item: that of the first module that wants it, limited to the room.
	 *
	 * @param room how many of the item still fit in the pointed inventory; 0 when there is none
	 * @return null when nothing fits or no module wants the item
	 */
	public static <K> @Nullable SinkReply sink(List<? extends Module<K>> modulesInSlotOrder, K item, int room) {
		if (room < 1) {
			return null;
		}
		for (Module<K> module : modulesInSlotOrder) {
			SinkReply reply = module.sinks(item);
			if (reply != null) {
				return new SinkReply(reply.priority(), reply.isDefault(), room);
			}
		}
		return null;
	}

	/** Divides an arrived stack: what fits stays, the rest is routed again. */
	public static Split split(int stack, int room) {
		int stays = Math.clamp(room, 0, stack);
		return new Split(stays, stack - stays);
	}
}
