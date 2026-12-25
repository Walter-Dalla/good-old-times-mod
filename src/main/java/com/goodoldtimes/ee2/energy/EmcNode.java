package com.goodoldtimes.ee2.energy;

/**
 * A machine that takes EMC packets from the collectors and relays beside it
 * ({@code docs/modpack/equivalent-exchange-2-energia.md}). Amounts are scaled: {@link #SCALE} for 1 EMC.
 */
public interface EmcNode {
	/** Scaled units in 1 EMC. */
	int SCALE = 80;

	/**
	 * Asks whether a packet is taken, and takes it when {@code commit}. The answer may differ between the question
	 * and the delivery. The side it comes from does not matter to any machine.
	 *
	 * @param scaled the whole packet: it is never taken in part
	 */
	boolean receive(int scaled, boolean commit);

	/** What a collector adds to each packet it offers and sends here; only relays have one. */
	default int relayBonus() {
		return 0;
	}

	/** Relays send nothing to each other. */
	default boolean isRelay() {
		return false;
	}
}
