package com.goodoldtimes.buildcraft.transport;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.function.Predicate;

/**
 * The face a wooden or an iron pipe points at, one of the six or none, and the pure choice of
 * the next one. The caller says which faces are valid; the block keeps the answer in its state.
 *
 * <p>Iron points at its only open exit; a valid face is a neighbour that takes items (or
 * liquids) and is not a wooden pipe. Wood points at the block it pulls from; a valid face is a
 * neighbour it can pull from that is not a pipe.
 */
public enum PipeTarget {
	DOWN(MjSide.DOWN),
	UP(MjSide.UP),
	NORTH(MjSide.NORTH),
	SOUTH(MjSide.SOUTH),
	WEST(MjSide.WEST),
	EAST(MjSide.EAST),
	NONE(null);

	private final MjSide side;

	PipeTarget(MjSide side) {
		this.side = side;
	}

	/** The face, or null for {@link #NONE}. */
	public MjSide side() {
		return side;
	}

	public static PipeTarget of(MjSide side) {
		return side == null ? NONE : values()[side.ordinal()];
	}

	/**
	 * An iron pipe just placed: the first valid face counting from north (down and up last), or
	 * up when no face is valid.
	 */
	public static PipeTarget ironPlaced(Predicate<MjSide> valid) {
		return ironNext(UP, valid);
	}

	/**
	 * An iron pipe turned by a wrench click or by a change of its redstone signal (on or off):
	 * the next valid face after the current one, in face order and round; the current face is
	 * tried last. With no valid face it stays where it is.
	 */
	public static PipeTarget ironNext(PipeTarget current, Predicate<MjSide> valid) {
		PipeTarget found = nextValid(current, valid);
		return found == NONE ? current : found;
	}

	/**
	 * A wooden pipe turned by a wrench click: the next valid face after the current one, in face
	 * order and round (from none, counting from up); the current face is tried last. None when no
	 * face is valid.
	 */
	public static PipeTarget woodNext(PipeTarget current, Predicate<MjSide> valid) {
		return nextValid(current, valid);
	}

	/**
	 * A wooden pipe checking its face (when loaded and when a neighbour changes): it keeps a face
	 * that is still valid, else turns as on a wrench click.
	 */
	public static PipeTarget woodKeep(PipeTarget current, Predicate<MjSide> valid) {
		if (current != NONE && valid.test(current.side)) {
			return current;
		}
		return woodNext(current, valid);
	}

	/** The first valid face after {@code current}, the six in order and round; none if none. */
	private static PipeTarget nextValid(PipeTarget current, Predicate<MjSide> valid) {
		MjSide[] sides = MjSide.values();
		for (int step = 1; step <= sides.length; step++) {
			MjSide side = sides[(current.ordinal() + step) % sides.length];
			if (valid.test(side)) {
				return of(side);
			}
		}
		return NONE;
	}
}
