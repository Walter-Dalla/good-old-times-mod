package com.goodoldtimes.logisticspipes.request;

/**
 * What a provider always leaves in an inventory. First and last are slots of the inventory,
 * whatever they hold. Spec: {@code docs/modpack/logistics-pipes-pedidos.md}.
 */
public enum ExtractionMode {
	/** Leaves nothing. */
	NORMAL,
	/** Leaves the first slot alone. */
	LEAVE_FIRST,
	/** Leaves the last slot alone. */
	LEAVE_LAST,
	/** Leaves the first and the last slots alone. */
	LEAVE_FIRST_AND_LAST,
	/** Leaves one item of every stack. */
	LEAVE_ONE;

	private static final ExtractionMode[] VALUES = values();

	/** The mode the screen's button changes to; the last one goes back to the first. */
	public ExtractionMode next() {
		return VALUES[(ordinal() + 1) % VALUES.length];
	}

	/** Whether a slot of an inventory of {@code size} slots is out of the provider's sight. */
	boolean hides(int slot, int size) {
		return switch (this) {
			case NORMAL, LEAVE_ONE -> false;
			case LEAVE_FIRST -> slot == 0;
			case LEAVE_LAST -> slot == size - 1;
			case LEAVE_FIRST_AND_LAST -> slot == 0 || slot == size - 1;
		};
	}
}
