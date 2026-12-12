package com.goodoldtimes.ic2.energy;

/** A node that receives EU from the network. */
public interface EuSink extends EuNode {
	/** Whether the sink wants energy now; a sink that does not demand gets no share. */
	boolean demands();

	/**
	 * Delivers a packet. The sink itself blows up on a packet above its limit, and then returns 0.
	 *
	 * @param from   the sink's own face the energy enters by
	 * @param amount the packet size
	 * @return the part that did not fit
	 */
	int inject(EuSide from, int amount);
}
