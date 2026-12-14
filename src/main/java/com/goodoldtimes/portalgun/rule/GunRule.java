package com.goodoldtimes.portalgun.rule;

/** The gun's own rules, with no game class. */
public final class GunRule {
	private GunRule() {
	}

	/** A gun that fires one colour only, or {@link #NONE} for a gun that fires both. */
	public enum Single {
		NONE,
		BLUE,
		ORANGE
	}
}
