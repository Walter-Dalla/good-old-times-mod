package com.goodoldtimes.buildcraft.energy;

/** What a block exposes to receive MJ from the engine in front of it. */
public interface MjReceiver {
	/** An engine delivers nothing when it holds less than this. */
	int minReceived();

	/** The most an engine delivers in one stroke (the engine's own limit applies too). */
	int maxReceived();

	/**
	 * The MJ this receiver asks a power pipe for; a pipe sends only to a neighbour that asks. By
	 * default the most it takes in one delivery.
	 */
	default int powerRequest() {
		return maxReceived();
	}

	/** Takes {@code quantity} MJ coming through the face {@code from}. */
	void receive(float quantity, MjSide from);
}
