package com.goodoldtimes.portalgun.rule;

import java.util.OptionalInt;

/**
 * The dissolving field, with no game class: the gap two emitters fill, when its cells stay and which
 * portals it closes. The spec is the section "Campo de desintegração" of
 * {@code docs/modpack/portal-gun-dispositivos.md}.
 */
public final class FieldRule {
	/** The widest gap between two emitters, in cells. */
	public static final int REACH = 13;
	/** Pack option {@code fizzlerMode = 1}: the field only closes portals. */
	public static final int FIELD_MODE = 1;
	/** Pack option {@code fizzlerCubeMode = 0}: the field leaves cubes and the radio alone. */
	public static final int CUBE_MODE = 0;
	/** Pack option {@code fizzlerPowered = 0}: the field needs no redstone. */
	public static final boolean POWERED = false;

	private FieldRule() {
	}

	/** What a cell in front of an emitter holds. */
	public enum Cell {
		/** Air, fire or a snow layer: the field takes its place. */
		EMPTY,
		/** An emitter whose field runs along the same axis. */
		EMITTER_SAME_AXIS,
		/** Anything else. */
		OTHER
	}

	/** The cells in front of an emitter, away from its wall. */
	@FunctionalInterface
	public interface Row {
		/** The cell {@code steps} blocks from the emitter; 1 is the one next to it. */
		Cell at(int steps);
	}

	/**
	 * How many cells to fill between an emitter and the one that faces it, 0 when they touch; empty
	 * when something else is on the way or the gap is wider than {@link #REACH}.
	 */
	public static OptionalInt span(Row row) {
		for (int gap = 0; gap <= REACH; gap++) {
			Cell cell = row.at(gap + 1);
			if (cell == Cell.EMITTER_SAME_AXIS) {
				return OptionalInt.of(gap);
			}
			if (cell != Cell.EMPTY) {
				return OptionalInt.empty();
			}
		}
		return OptionalInt.empty();
	}

	/**
	 * Whether an emitter keeps its support.
	 *
	 * @param solidOnEitherSideAlongAxis a solid block touches it on at least one side along its axis
	 */
	public static boolean emitterStays(boolean solidOnEitherSideAlongAxis) {
		return solidOnEitherSideAlongAxis;
	}

	/**
	 * Whether an emitter acts on what touches it, as a field cell always does.
	 *
	 * @param fieldOrEmitterOfItsAxisOnEitherSide a field or emitter cell of its own axis touches it on
	 *                                            at least one side along that axis
	 * @param solidOnBothSides                    solid blocks stand on both of those sides
	 */
	public static boolean emitterOn(boolean fieldOrEmitterOfItsAxisOnEitherSide, boolean solidOnBothSides) {
		return fieldOrEmitterOfItsAxisOnEitherSide || solidOnBothSides;
	}

	/**
	 * Whether a field cell stays; since each cell asks this again when a neighbour changes, one
	 * missing cell takes the whole row with it.
	 *
	 * @param fieldOrEmitterOnBothSides a field or emitter cell, of any axis, touches it on both sides
	 *                                  along its axis
	 */
	public static boolean fieldStays(boolean fieldOrEmitterOnBothSides) {
		return fieldOrEmitterOnBothSides;
	}

	/**
	 * Whether carrying a gun through the field closes its pair's portal of {@code colour}: both
	 * colours, or only its own for a gun of one colour.
	 */
	public static boolean closes(GunRule.Single gunSingle, PortalColour colour) {
		return GunRule.canFire(gunSingle, colour);
	}
}
