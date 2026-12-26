package com.goodoldtimes.redpower.control;

/**
 * The world as {@link RedbusSearch} sees it. Faces are 0-5 = down, up, north, south, west, east. No Minecraft class.
 *
 * @param <P> a position; two equal ones are the same cell
 */
public interface BusWorld<P> {
	int NO_DEVICE = -1;

	/** The neighbour of a cell on a face. */
	P beside(P cell, int face);

	/** The bus address, 0-255, of the device at a cell, or {@link #NO_DEVICE}. A chunk that is not there has none. */
	int address(P cell);

	/**
	 * The places on which the wire at a cell, of any kind, is joined to what is straight beside it, numbered as
	 * {@link com.goodoldtimes.redpower.wiring.WireMask} says. 0 for anything that is no wire: a gate or a device is not
	 * a way through.
	 */
	int joined(P cell);

	/** The edges on which the wire at a cell is joined around an outer corner; 0 for anything that is no wire. */
	int joinedAround(P cell);
}
