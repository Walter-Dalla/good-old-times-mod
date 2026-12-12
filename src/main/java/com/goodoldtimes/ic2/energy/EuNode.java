package com.goodoldtimes.ic2.energy;

/**
 * A block that takes part in the EU network. Two neighbours are linked when one emits through
 * the face turned to the other and the other accepts through the opposite face. A node may be
 * a source and a sink at once (storage blocks, transformers).
 */
public interface EuNode {
	/**
	 * @param side     this node's own face
	 * @param receiver the node beside that face
	 * @return whether this node sends energy out through {@code side}
	 */
	boolean emitsTo(EuSide side, EuNode receiver);

	/**
	 * @param side    this node's own face
	 * @param emitter the node beside that face
	 * @return whether this node takes energy in through {@code side}
	 */
	boolean acceptsFrom(EuSide side, EuNode emitter);
}
