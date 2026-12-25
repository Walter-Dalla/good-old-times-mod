package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.FaceFrame.ALL;
import static com.goodoldtimes.redpower.logic.FaceFrame.BACK;
import static com.goodoldtimes.redpower.logic.FaceFrame.FRONT;
import static com.goodoldtimes.redpower.logic.FaceFrame.LEFT;
import static com.goodoldtimes.redpower.logic.FaceFrame.RIGHT;

/**
 * The eleven gates whose lit sides follow from their inputs, their configuration and what is lit now. No Minecraft
 * class. Sides are the local ones of {@link FaceFrame}. Every method throws {@link IllegalArgumentException} for a kind
 * of another family; a configuration is 0 for a kind that has none.
 * {@code tools/oracle/run.sh redpower-gate-table} runs it beside the original.
 */
public final class GateTable {
	/** The inputs each configuration of NOR, OR, NAND and AND turns off. */
	private static final int[] INPUTS_OFF = {0, RIGHT, BACK, LEFT, BACK | LEFT, RIGHT | LEFT, RIGHT | BACK};
	/** The outputs each configuration of NOT turns off. */
	private static final int[] NOT_OFF = {0, RIGHT, FRONT, LEFT, LEFT | FRONT, RIGHT | LEFT, RIGHT | FRONT};
	/** The outputs each configuration of the buffer turns off: never the front. */
	private static final int[] BUFFER_OFF = {0, RIGHT, LEFT, RIGHT | LEFT};
	private static final int LIGHT_STEP = 4;

	private GateTable() {
	}

	/**
	 * The sides that become lit.
	 *
	 * @param inputs the lit sides around the gate, those that are no input of it ignored; for the light sensor, the
	 *     light at its block, 0-15
	 * @param outputs the sides lit now, which the transparent latch holds
	 */
	public static int outputs(GateKind kind, int inputs, int config, int outputs) {
		int sides = inputs(kind, config);
		int read = inputs & sides;
		boolean lit = switch (kind) {
			case NOR, NOT -> read == 0;
			case OR, BUFFER -> read != 0;
			case NAND -> read != sides;
			case AND -> read == sides;
			case XNOR -> read == 0 || read == sides;
			case XOR -> read == RIGHT || read == LEFT;
			case MULTIPLEXER -> (read & ((read & BACK) == 0 ? first(config) : second(config))) != 0;
			case TRANSPARENT_LATCH -> (read & BACK) == 0 ? outputs != 0 : (read & second(config)) != 0;
			case LIGHT_SENSOR -> inputs > config * LIGHT_STEP;
			default -> throw notInTable(kind);
		};
		return lit ? outputSides(kind, config) : 0;
	}

	/** The sides the rule reads, without those the configuration turns off; none for the light sensor. */
	public static int inputs(GateKind kind, int config) {
		return switch (kind) {
			case NOR, OR, NAND, AND -> (RIGHT | BACK | LEFT) & ~INPUTS_OFF[config];
			case XNOR, XOR -> RIGHT | LEFT;
			case NOT, BUFFER -> BACK;
			case MULTIPLEXER -> RIGHT | BACK | LEFT;
			case TRANSPARENT_LATCH -> BACK | second(config);
			case LIGHT_SENSOR -> 0;
			default -> throw notInTable(kind);
		};
	}

	/** The sides that are lit when the gate is on, without those the configuration turns off. */
	public static int outputSides(GateKind kind, int config) {
		return switch (kind) {
			case NOR, OR, NAND, AND, XNOR, XOR, MULTIPLEXER, LIGHT_SENSOR -> FRONT;
			case NOT -> (RIGHT | LEFT | FRONT) & ~NOT_OFF[config];
			case BUFFER -> (RIGHT | LEFT | FRONT) & ~BUFFER_OFF[config];
			case TRANSPARENT_LATCH -> FRONT | first(config);
			default -> throw notInTable(kind);
		};
	}

	/** The sides a wire joins: the inputs and the outputs; all four of the light sensor, though it reads none. */
	public static int joins(GateKind kind, int config) {
		return kind == GateKind.LIGHT_SENSOR ? ALL : inputs(kind, config) | outputSides(kind, config);
	}

	/**
	 * The sides whose state the gate keeps and its drawing shows, whatever the configuration turns off: more than the
	 * rule reads.
	 */
	public static int shown(GateKind kind, int config) {
		return switch (kind) {
			case NOR, NAND, NOT -> ALL;
			case OR, AND, BUFFER, MULTIPLEXER -> RIGHT | BACK | LEFT;
			case XNOR -> RIGHT | LEFT;
			case XOR -> RIGHT | LEFT | FRONT;
			case TRANSPARENT_LATCH -> inputs(kind, config);
			case LIGHT_SENSOR -> FRONT;
			default -> throw notInTable(kind);
		};
	}

	/** The second configuration of the multiplexer and of the transparent latch swaps their right and left. */
	private static int first(int config) {
		return config == 0 ? RIGHT : LEFT;
	}

	private static int second(int config) {
		return config == 0 ? LEFT : RIGHT;
	}

	private static IllegalArgumentException notInTable(GateKind kind) {
		return new IllegalArgumentException(kind.id() + " is not a table gate");
	}
}
