package com.goodoldtimes.buildcraft.transport;

/** Which neighbouring pipes join, free of any game class. */
public final class PipeConnections {
	private PipeConnections() {
	}

	/**
	 * Whether two neighbouring pipes join: only with the same transport, and never two materials
	 * that refuse each other. Symmetric.
	 */
	public static boolean joins(PipeKind a, PipeKind b) {
		if (a.transport() != b.transport()) {
			return false;
		}
		return !refuses(a, b) && !refuses(b, a);
	}

	/** Whether {@code a} refuses {@code b}, both with the same transport. */
	private static boolean refuses(PipeKind a, PipeKind b) {
		PipeMaterial mine = a.material();
		PipeMaterial theirs = b.material();
		return switch (mine) {
			case WOOD -> theirs == PipeMaterial.WOOD;
			case STONE -> theirs == PipeMaterial.COBBLESTONE;
			case OBSIDIAN, STRIPES -> theirs == PipeMaterial.OBSIDIAN || theirs == PipeMaterial.STRIPES;
			case GOLD -> a.transport() == PipeTransport.ITEMS && theirs == PipeMaterial.GOLD;
			default -> false;
		};
	}
}
