package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.FaceFrame.BACK;
import static com.goodoldtimes.redpower.logic.FaceFrame.FRONT;
import static com.goodoldtimes.redpower.logic.FaceFrame.LEFT;
import static com.goodoldtimes.redpower.logic.FaceFrame.RIGHT;
import static com.goodoldtimes.redpower.logic.GateState.ACTIVE;
import static com.goodoldtimes.redpower.logic.GateState.DISABLED;
import static com.goodoldtimes.redpower.logic.GateState.POWERED;

/**
 * Which picture the plate of a gate shows. The original's three sheets hold 16 x 16 tiles each, numbered row by row;
 * the top of a tile is the FRONT of the gate and its right is RIGHT. No Minecraft class.
 * {@code tools/extract/redpower-gate-index.py --check} compares every state with the original.
 *
 * <p>Two slips of the original are kept. The randomizer draws the trace of LEFT when FRONT is lit and the trace of
 * FRONT when LEFT is lit; its three chips are right. A buffer with both side outputs turned off shows, for the 2 ticks
 * between the rise of its back and its answer, the picture of a buffer with the right output turned off.
 */
public final class GateIndex {
	/** What {@link #sheet} answers for the array cells and the bus transceiver, which are models. */
	public static final int NO_PLATE = -1;
	/** The sheets: {@code logic1.png}, {@code logic2.png} and {@code sensor.png}. */
	public static final int LOGIC_1 = 0;
	public static final int LOGIC_2 = 1;
	public static final int SENSOR = 2;

	// The first tile of each configuration, in the order of the screwdriver.
	private static final int[] NOR = {16, 32, 40, 48, 64, 60, 56};
	private static final int[] OR = {120, 128, 132, 136, 164, 162, 160};
	private static final int[] NAND = {80, 96, 104, 112, 76, 72, 68};
	private static final int[] AND = {144, 152, 156, 140, 170, 168, 166};
	private static final int[] NOT_DARK = {176, 192, 208, 200, 172, 216, 220};
	private static final int[] NOT_LIT = {176, 224, 230, 226, 234, 228, 232};
	private static final int[] BUFFER_DARK = {240, 248, 252, 1};
	private static final int[] BUFFER_LIT = {240, 2, 4, 6};

	private GateIndex() {
	}

	/** The sheet of a kind, or {@link #NO_PLATE}. */
	public static int sheet(GateKind kind) {
		return switch (kind) {
			case NOR, OR, NAND, AND, NOT, BUFFER, REPEATER -> LOGIC_2;
			case LIGHT_SENSOR -> SENSOR;
			case NULL_CELL, INVERT_CELL, NON_INVERT_CELL, BUS_TRANSCEIVER -> NO_PLATE;
			default -> LOGIC_1;
		};
	}

	/**
	 * The tile, 0-255, in the sheet of the kind. Throws {@link IllegalArgumentException} for a kind without a plate.
	 *
	 * @param inputs the sides the gate keeps: of a table gate those of {@link GateTable#shown}, of another the
	 *     {@code inputSides} of its rule
	 * @param outputs the sides lit now: what tells a table gate that is on, whatever its flags
	 * @param flags those of {@link GateState}
	 * @param count the number of the counter, which no plate shows
	 */
	public static int tile(GateKind kind, int inputs, int outputs, int flags, int config, int count) {
		boolean lit = outputs != 0;
		boolean powered = (flags & POWERED) != 0;
		boolean disabled = (flags & DISABLED) != 0;
		boolean active = (flags & ACTIVE) != 0;
		return switch (kind) {
			case TIMER -> 16 + (inputs | (powered ? RIGHT | LEFT : 0));
			case SEQUENCER -> 3 + config;
			case STATE_CELL -> 32 + 32 * config + (inputs | outputs) + (active && !powered && !disabled ? 0 : 16);
			case RS_LATCH -> config < 2 ? 24 + 4 * config + pair(inputs | outputs) : 64 + 16 * config + (inputs | outputs);
			case NOR -> NOR[config] + squeeze(inputs | (lit ? FRONT : 0), inputsOff(kind, config));
			case OR -> OR[config] + squeeze(inputs, inputsOff(kind, config));
			case NAND -> NAND[config] + squeeze(inputs | (lit ? FRONT : 0), inputsOff(kind, config));
			case AND -> AND[config] + squeeze(inputs, inputsOff(kind, config));
			case XNOR -> 128 + pair(inputs);
			case XOR -> 132 + pair(inputs) + (lit || (inputs & FRONT) != 0 ? 4 : 0);
			case PULSE_FORMER -> powered == active ? 5 : powered ? 6 : 7;
			case TOGGLE_LATCH -> 140 + pair(inputs);
			case NOT -> output(kind, inputs, outputs, config, NOT_DARK, NOT_LIT);
			case BUFFER -> output(kind, inputs, outputs, config, BUFFER_DARK, BUFFER_LIT);
			case MULTIPLEXER -> 144 + 8 * config + inputs;
			case REPEATER -> 236 + (inputs >> 1) + (powered ? 0 : 2);
			case SYNCHRONIZER -> 160 + inputs + (active ? 8 : 0) + (disabled ? 16 : 0);
			// Not the lit sides: FRONT and LEFT trade places.
			case RANDOMIZER -> 192 + (inputs | (active ? RIGHT : 0) | (powered ? LEFT : 0) | (disabled ? FRONT : 0));
			case TRANSPARENT_LATCH -> (config == 0 ? 208 + (inputs >> 1) : 216 + inputs) + (lit ? 4 : 0);
			case LIGHT_SENSOR -> lit || inputs != 0 ? 2 : 1;
			case COUNTER -> 224 + 4 * config + pair(inputs);
			case NULL_CELL, INVERT_CELL, NON_INVERT_CELL, BUS_TRANSCEIVER ->
					throw new IllegalArgumentException(kind.id() + " has no plate");
		};
	}

	/** NOT and the buffer: with a side turned off, the picture of a lit gate depends only on its back. */
	private static int output(GateKind kind, int inputs, int outputs, int config, int[] dark, int[] lit) {
		if (outputs == 0) {
			return dark[config] + squeeze(inputs, (RIGHT | LEFT | FRONT) & ~GateTable.outputSides(kind, config));
		}
		return lit[config] + (config == 0 ? inputs | outputs & GateTable.shown(kind, config) : (inputs & BACK) >> 1);
	}

	/** The inputs a configuration of NOR, OR, NAND and AND turns off. */
	private static int inputsOff(GateKind kind, int config) {
		return (RIGHT | BACK | LEFT) & ~GateTable.inputs(kind, config);
	}

	/** RIGHT as 1 and LEFT as 2. */
	private static int pair(int sides) {
		return sides & RIGHT | (sides & LEFT) >> 1;
	}

	/** The sides without those turned off, the ones above each moved down into its place. */
	private static int squeeze(int sides, int off) {
		int squeezed = 0;
		int place = 0;
		for (int side = RIGHT; side <= FRONT; side <<= 1) {
			if ((off & side) == 0) {
				squeezed |= (sides & side) != 0 ? 1 << place : 0;
				place++;
			}
		}
		return squeezed;
	}
}
