package com.goodoldtimes.buildcraft.factory;

/**
 * How a digging machine treats a block, free of any game class. The world adapter maps each
 * block to one kind; the rules read only the kind.
 */
public enum DigKind {
	/** Bedrock, lava (still or flowing) and every block that cannot be broken: never dug. */
	BLOCKING,
	/** Air, replaceable plants, the snow layer and any fluid but lava: passed over, not dug. */
	SOFT,
	/** Everything else: dug, with its normal drops. */
	SOLID
}
