package com.goodoldtimes.logisticspipes.logic;

import com.goodoldtimes.buildcraft.energy.MjSide;

/** Through which face of the pointed inventory an extractor module takes its items. */
public enum SneakySide {
	/** The face touching the chassis. */
	DEFAULT,
	TOP,
	/** One fixed horizontal face, wherever the chassis points. */
	SIDE,
	BOTTOM;

	/** The following side, the first one after the last. */
	public SneakySide next() {
		return values()[(ordinal() + 1) % values().length];
	}

	/**
	 * The face of the inventory.
	 *
	 * @param pointed the face of the chassis the inventory is on
	 */
	public MjSide face(MjSide pointed) {
		return switch (this) {
			case DEFAULT -> pointed.opposite();
			case TOP -> MjSide.UP;
			case SIDE -> MjSide.SOUTH;
			case BOTTOM -> MjSide.DOWN;
		};
	}
}
