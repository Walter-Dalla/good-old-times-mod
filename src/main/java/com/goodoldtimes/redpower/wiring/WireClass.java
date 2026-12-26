package com.goodoldtimes.redpower.wiring;

/**
 * Which kinds of RedPower 2 wire and machine join: every side of a node has a class number, and two sides that touch
 * join when their classes do. No Minecraft class.
 */
public final class WireClass {
	/** The game's redstone and the sides of a gate. */
	public static final int REDSTONE = 0;
	public static final int RED_ALLOY = 1;
	/** Insulated wire of colour 0; the other colours follow, up to 17. */
	public static final int INSULATED = 2;
	/** Cable with no colour, and the bus side of a machine. */
	public static final int CABLE = 18;
	/** Cable of colour 0; the other colours follow, up to 34. */
	public static final int COLOURED_CABLE = 19;
	public static final int BLUE_ALLOY = 64;
	/** A machine that takes blue electricity: it also joins redstone. */
	public static final int BLUE_MACHINE = 65;
	/** The ribbon cable and the computer parts: joins only itself. */
	public static final int RIBBON = 66;

	private static final int LAST_INSULATED = INSULATED + 15;
	private static final int LAST_CABLE = COLOURED_CABLE + 15;

	private WireClass() {
	}

	/** The class of a wire; {@code colour} is 0-15, or -1 for a cable with none. An array cell has the class of a gate. */
	public static int of(WireKind kind, int colour) {
		return switch (kind) {
			case RED_ALLOY -> RED_ALLOY;
			case INSULATED -> INSULATED + colour;
			case CABLE -> COLOURED_CABLE + colour;
			case BLUE_ALLOY -> BLUE_ALLOY;
			case ARRAY -> REDSTONE;
			case BUS -> CABLE;
			case RIBBON -> RIBBON;
		};
	}

	/** Whether two classes join, in either order. Two colours never do, except insulated wire of any colour with any cable. */
	public static boolean joins(int a, int b) {
		if (a == b) {
			return true;
		}
		int low = Math.min(a, b);
		int high = Math.max(a, b);
		if (high <= LAST_INSULATED) {
			return low >= REDSTONE && low < INSULATED;
		}
		if (high <= LAST_CABLE) {
			return low >= INSULATED && low <= CABLE;
		}
		return high == BLUE_MACHINE && (low >= REDSTONE && low <= LAST_INSULATED || low == BLUE_ALLOY);
	}
}
