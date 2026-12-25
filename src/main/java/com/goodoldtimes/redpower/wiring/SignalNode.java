package com.goodoldtimes.redpower.wiring;

/**
 * What a cell of the signal network of RedPower 2 answers to {@link SignalEngine}: a wire, or a gate that reads and
 * feeds wires. No Minecraft class.
 *
 * <p>Faces are 0-5 = down, up, north, south, west, east: {@code Direction.get3DDataValue()}, the side numbers of 1.2.5.
 * A connection place of a cell is one bit: an edge, bit face*4+turn (0-23), the wire lying on {@code face} leaving
 * toward {@code WireMask.TOWARDS[face][turn]}; or a centre, bit 24+face, leaving the middle of the cell toward
 * {@code face}.
 */
public interface SignalNode {
	/** Edges and centres on which it accepts a connection now, covers already taken out. */
	int offered();

	/** Its {@link WireClass} number toward the neighbour on that face (0 for a gate side). */
	int connectClass(int face);

	/** 0 never joined around a corner (gates, machines), 1 joined around corners (wires). */
	int cornerMode();

	/**
	 * Places on which it is a source of the channel now. A node that is not a {@link Wire} (a plain gate) gives the
	 * neighbour wire 255. A {@link Wire} that powers (an array cell, the transceiver) feeds its OWN net with 255, so the
	 * wire beside it gets 254.
	 */
	int powering(int channel);

	/**
	 * Told after an engine call, never during the flood: once per node with a place whose strength changed, and ALWAYS
	 * every node joined to the cell the call was made for (two gates that touch keep no wire between them to compare).
	 * When that cell holds a wire, every node beside it that is not a {@link Wire} and offers a place toward it is told,
	 * also when the call changed no strength, and also when the two are no longer joined.
	 * It must be harmless when nothing changed. It may call {@link SignalEngine#changed}.
	 */
	void inputChanged();

	/** A node that carries signal: a wire, a cell of a logic array or the bus transceiver. */
	interface Wire extends SignalNode {
		WireKind kind();

		/** One mask of places per network of the cell: one for a wire (all its faces are one node), two for an array gate. */
		int[] nets();

		/** 0-255, or -1 when the net does not carry that channel. */
		int strength(int net, int channel);

		/**
		 * Written only by the engine. One value per net and LANE, not per channel: an insulated wire is ONE node that
		 * answers on channel 0 and on 1+colour with the same strength; a cable or a transceiver has 16 lanes, one per
		 * channel 1-16.
		 */
		void strength(int net, int channel, int value);
	}
}
