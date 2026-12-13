package com.goodoldtimes.compactsolars;

import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;

/**
 * One solar array's tick, with no game class: the look at the sun on its own counter, then the
 * production split between the item in the slot and one packet. Nothing is stored. The spec is
 * {@code docs/modpack/compact-solars.md} § Geração. The caller does not tick the rule in a
 * dimension without sky.
 */
public final class SolarArrayRule {
	/** Value the counter goes back to after a look: the next look comes this many ticks + 1 later. */
	public static final int COUNTER_RESET = 64;

	private final SolarArrayKind kind;
	private final BooleanSupplier sunVisible;
	private int counter;
	private boolean sun;

	/**
	 * @param startPhase 0 … 63, random per array; the first look comes on tick {@code startPhase + 1}
	 * @param sunVisible day, open sky over the block above the array, and no rain or thunder unless
	 *                   the biome has none; asked at each look
	 */
	public SolarArrayRule(SolarArrayKind kind, int startPhase, BooleanSupplier sunVisible) {
		this.kind = kind;
		this.counter = startPhase;
		this.sunVisible = sunVisible;
	}

	public SolarArrayKind kind() {
		return kind;
	}

	/** Whether the sun was visible at the last look; false before the first. */
	public boolean sun() {
		return sun;
	}

	/**
	 * One tick.
	 *
	 * @param charge given the production, returns the EU the item in the slot took (0 with no
	 *               electric item)
	 * @param emit   given what is left, sends it as one packet; its return value is ignored
	 */
	public void tick(IntUnaryOperator charge, IntUnaryOperator emit) {
		if (counter-- == 0) {
			sun = sunVisible.getAsBoolean();
			counter = COUNTER_RESET;
		}
		if (!sun) {
			return;
		}
		int production = kind.output();
		production -= charge.applyAsInt(production);
		if (production > 0) {
			emit.applyAsInt(production);
		}
	}
}
