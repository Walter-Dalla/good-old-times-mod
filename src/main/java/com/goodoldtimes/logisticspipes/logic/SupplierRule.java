package com.goodoldtimes.logisticspipes.logic;

import java.util.ArrayList;
import java.util.List;

/** What a supplier pipe asks the network for, to keep the inventory or tank beside it stocked. */
public final class SupplierRule {
	/** Ticks between two rounds of requests. */
	public static final int PERIOD = 100;
	/** Ticks with something on the way and no arrival after which a supplier pipe takes it all for lost: 5 minutes. */
	public static final int FORGET_AFTER = 6000;

	private SupplierRule() {
	}

	/** How many items are missing, never below 0. */
	public static int needed(int wanted, int have, int onTheWay) {
		return (int) Math.clamp((long) wanted - have - onTheWay, 0, Integer.MAX_VALUE);
	}

	/**
	 * Whether what is on the way is taken for lost.
	 *
	 * @param sinceArrival ticks with something on the way since the last item came
	 * @param after        {@link #FORGET_AFTER}, or a shorter wait in a test
	 */
	public static boolean forgets(int sinceArrival, int after) {
		return sinceArrival >= after;
	}

	/**
	 * The amounts to request in turn, until the network accepts one.
	 *
	 * @param partial whether less than the whole amount will do: each refusal then halves it, down to 1
	 * @return empty when nothing is needed
	 */
	public static List<Integer> attempts(int needed, boolean partial) {
		if (needed < 1) {
			return List.of();
		}
		if (!partial) {
			return List.of(needed);
		}
		List<Integer> amounts = new ArrayList<>();
		for (int amount = needed; amount > 0; amount /= 2) {
			amounts.add(amount);
		}
		return List.copyOf(amounts);
	}

	/**
	 * How many filled containers are missing: the whole ones that fit under the wanted amount, less those
	 * already asked for, never below 0.
	 *
	 * @param wanted       the amount of liquid to keep in the tank
	 * @param have         the amount in the tank now
	 * @param perContainer the amount one container holds, in the same unit
	 * @param onTheWay     containers asked for that have not arrived
	 */
	public static int containers(long wanted, long have, long perContainer, int onTheWay) {
		return (int) Math.clamp((wanted - have) / perContainer - onTheWay, 0, Integer.MAX_VALUE);
	}
}
