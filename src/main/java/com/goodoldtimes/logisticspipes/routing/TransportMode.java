package com.goodoldtimes.logisticspipes.routing;

/** Why an item is travelling, which sets the least speed it has in a logistics pipe. */
public enum TransportMode {
	/** Nobody has given the item a destination yet. */
	UNKNOWN(1),
	/** On its way to a default route. */
	DEFAULT(10),
	/** On its way to a pipe that takes the item by itself. */
	PASSIVE(20),
	/** Sent because somebody asked for it. */
	ACTIVE(30);

	private final int boost;

	TransportMode(int boost) {
		this.boost = boost;
	}

	/** How many times the normal pipe speed the item travels at, at least. */
	public int boost() {
		return boost;
	}
}
