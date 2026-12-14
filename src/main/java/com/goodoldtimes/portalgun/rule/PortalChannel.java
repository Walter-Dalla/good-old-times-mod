package com.goodoldtimes.portalgun.rule;

/**
 * The pair of portals a gun opens. The default gun and the two dyed ones share one pair per
 * dimension among every player; the porkchop gun has one pair per player. A single-colour gun
 * always uses {@link #DEF}.
 */
public enum PortalChannel {
	/** The plain gun. */
	DEF("def"),
	/** The gun crafted with light blue dye. */
	COOP_A("coop_a"),
	/** The gun crafted with yellow dye. */
	COOP_B("coop_b"),
	/** The gun crafted with a porkchop: colours from the player's name, one pair per player. */
	SELF("self");

	private final String serialName;

	PortalChannel(String serialName) {
		this.serialName = serialName;
	}

	/** Name written in saved data and components; never renamed. */
	public String serialName() {
		return serialName;
	}

	/** Whether each player has an own pair of this channel. */
	public boolean perPlayer() {
		return this == SELF;
	}
}
