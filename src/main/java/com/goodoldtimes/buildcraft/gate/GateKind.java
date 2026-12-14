package com.goodoldtimes.buildcraft.gate;

/**
 * What a pipe carries as a gate, in the original's order (the ordinal is the tier): how many
 * trigger and action pairs it has, whether triggers of the same action combine by AND, and which
 * wire colours it can read and drive.
 */
public enum GateKind {
	NONE(0, false),
	SINGLE(1, false),
	AND_2(2, true),
	OR_2(2, false),
	AND_3(4, true),
	OR_3(4, false),
	AND_4(8, true),
	OR_4(8, false);

	/** Most pairs any gate has: the arrays a pipe keeps are this long. */
	public static final int MAX_SLOTS = 8;

	private final int slots;
	private final boolean and;

	GateKind(int slots, boolean and) {
		this.slots = slots;
		this.and = and;
	}

	/** Trigger and action pairs shown on the gate screen. */
	public int slots() {
		return slots;
	}

	/** True when several triggers of one action must all hold; false when any one is enough. */
	public boolean and() {
		return and;
	}

	/** Whether the screen has a parameter slot beside each trigger (only the two upper tiers). */
	public boolean parameterSlots() {
		return slots >= 4;
	}

	/** Whether this gate offers the triggers and the action of a wire of {@code color}. */
	public boolean unlocks(WireColor color) {
		GateKind from = switch (color) {
			case RED -> AND_2;
			case BLUE -> AND_3;
			case GREEN, YELLOW -> AND_4;
		};
		return ordinal() >= from.ordinal();
	}
}
