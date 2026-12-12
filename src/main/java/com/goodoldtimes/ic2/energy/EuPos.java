package com.goodoldtimes.ic2.energy;

/** A block position in the EU network, free of any game class. */
public record EuPos(int x, int y, int z) {
	/** The position one block away through {@code side}. */
	public EuPos offset(EuSide side) {
		return new EuPos(x + side.dx(), y + side.dy(), z + side.dz());
	}
}
