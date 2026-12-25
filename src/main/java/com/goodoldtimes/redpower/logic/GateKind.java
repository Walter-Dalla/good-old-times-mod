package com.goodoldtimes.redpower.logic;

import org.jspecify.annotations.Nullable;

/** The 25 logic gates of RedPower 2, in the original's order. No Minecraft class. */
public enum GateKind {
	TIMER("redpower_timer", Family.CLOCK, 0),
	SEQUENCER("sequencer", Family.CLOCK, 2),
	STATE_CELL("state_cell", Family.CLOCK, 2),
	RS_LATCH("rs_latch", Family.EDGE, 4),
	NOR("nor_gate", Family.TABLE, 7),
	OR("redpower_or_gate", Family.TABLE, 7),
	NAND("nand_gate", Family.TABLE, 7),
	AND("redpower_and_gate", Family.TABLE, 7),
	XNOR("xnor_gate", Family.TABLE, 0),
	XOR("xor_gate", Family.TABLE, 0),
	PULSE_FORMER("pulse_former", Family.EDGE, 0),
	TOGGLE_LATCH("toggle_latch", Family.EDGE, 0),
	NOT("not_gate", Family.TABLE, 7),
	BUFFER("buffer_gate", Family.TABLE, 4),
	MULTIPLEXER("multiplexer", Family.TABLE, 2),
	/** Its nine delays are chosen by a click, never by the screwdriver. */
	REPEATER("redpower_repeater", Family.EDGE, 0),
	SYNCHRONIZER("synchronizer", Family.EDGE, 0),
	RANDOMIZER("randomizer", Family.EDGE, 0),
	TRANSPARENT_LATCH("transparent_latch", Family.TABLE, 2),
	LIGHT_SENSOR("light_sensor", Family.TABLE, 4),
	NULL_CELL("null_cell", Family.ARRAY, 0),
	INVERT_CELL("invert_cell", Family.ARRAY, 0),
	NON_INVERT_CELL("non_invert_cell", Family.ARRAY, 0),
	COUNTER("redpower_counter", Family.COUNTER, 2),
	BUS_TRANSCEIVER("bus_transceiver", Family.BUS, 2);

	/** Which rule a kind follows. */
	public enum Family {
		/** What is lit follows from the inputs, the configuration and what is lit now: {@link GateTable}. */
		TABLE,
		/** It remembers something of its inputs: an edge, a delay, a draw. */
		EDGE,
		/** It follows the clock. */
		CLOCK,
		/** It holds a number. */
		COUNTER,
		/** It is a crossing of wires. */
		ARRAY,
		/** It joins two bundled cables. */
		BUS
	}

	private final String id;
	private final Family family;
	private final int configs;

	GateKind(String id, Family family, int configs) {
		this.id = id;
		this.family = family;
		this.configs = configs;
	}

	/** The path of its item id, which is also the text a world saves. */
	public String id() {
		return id;
	}

	public Family family() {
		return family;
	}

	/** How many configurations the screwdriver cycles through; 0 when it has none to choose. */
	public int configs() {
		return configs;
	}

	/** The kind saved under this text; null when there is none. */
	public static @Nullable GateKind byId(String id) {
		for (GateKind kind : values()) {
			if (kind.id.equals(id)) {
				return kind;
			}
		}
		return null;
	}
}
