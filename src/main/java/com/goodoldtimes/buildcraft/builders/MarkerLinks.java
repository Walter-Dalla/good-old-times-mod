package com.goodoldtimes.buildcraft.builders;

import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import java.util.ArrayList;
import java.util.List;

/**
 * The link state of one group of land marks: an origin mark and up to one mark on each axis (0 x,
 * 1 y, 2 z). Every mark holds a group; a mark that is in none holds an empty group (no origin).
 * Marks of the same group share the same instance. The world is reached through {@link Marks}.
 */
public final class MarkerLinks {
	/** Reach of a land mark: partners are looked for 1 to {@code MAX_SIZE - 1} blocks away. */
	public static final int MAX_SIZE = 64;
	/** Number of axes: 0 x, 1 y, 2 z. */
	public static final int AXES = 3;

	/** The coordinate of a cell on an axis (0 x, 1 y, 2 z). */
	static int coordinate(Cell cell, int axis) {
		return switch (axis) {
			case 0 -> cell.x();
			case 1 -> cell.y();
			default -> cell.z();
		};
	}

	/** The cell moved by {@code offset} along an axis. */
	static Cell offset(Cell cell, int axis, int offset) {
		return switch (axis) {
			case 0 -> new Cell(cell.x() + offset, cell.y(), cell.z());
			case 1 -> new Cell(cell.x(), cell.y() + offset, cell.z());
			default -> new Cell(cell.x(), cell.y(), cell.z() + offset);
		};
	}

	/** The land marks of the world. */
	public interface Marks {
		/** Whether a land mark stands at the cell. */
		boolean isMark(Cell cell);

		/** The group of the land mark at the cell (never null for a mark). */
		MarkerLinks group(Cell cell);

		/** Makes the land mark at the cell hold the group. */
		void setGroup(Cell cell, MarkerLinks group);
	}

	private Cell origin;
	private final Cell[] axes = new Cell[AXES];

	/** An empty group: no origin, no axis mark. */
	public MarkerLinks() {
	}

	/** Whether the group exists (it has an origin). */
	public boolean isSet() {
		return origin != null;
	}

	/** The origin mark, or null when the group is empty. */
	public Cell origin() {
		return origin;
	}

	/** The mark on an axis, or null. */
	public Cell axis(int axis) {
		return axes[axis];
	}

	/** Whether the group has a mark on the axis. */
	public boolean hasAxis(int axis) {
		return axes[axis] != null;
	}

	/**
	 * The box of the group: on each axis from the origin to the axis mark, or the origin's coordinate
	 * alone when the axis has no mark. Null when the group is empty.
	 */
	public Box box() {
		if (origin == null) {
			return null;
		}
		int[] min = new int[AXES];
		int[] max = new int[AXES];
		for (int n = 0; n < AXES; n++) {
			int o = coordinate(origin, n);
			int a = axes[n] == null ? o : coordinate(axes[n], n);
			min[n] = Math.min(o, a);
			max[n] = Math.max(o, a);
		}
		return new Box(min[0], min[1], min[2], max[0], max[1], max[2]);
	}

	/** The area a land mark offers: its group's box, or its own block when it is in no group. */
	public static Box area(Marks marks, Cell mark) {
		MarkerLinks group = marks.group(mark);
		return group.isSet() ? group.box() : Box.of(mark.x(), mark.y(), mark.z());
	}

	/**
	 * A click on the mark: on each axis, in order x, y, z, where the mark is in no group or its group
	 * has no mark on that axis, looks for a partner. Returns whether any link was made.
	 */
	public static boolean tryConnection(Marks marks, Cell mark) {
		boolean linked = false;
		for (int n = 0; n < AXES; n++) {
			linked |= scanAxis(marks, mark, n);
		}
		return linked;
	}

	/**
	 * Looks for a partner along one axis, 1 to 63 blocks away, the positive side before the negative
	 * one at each distance, and stops at the first mark that links. Does nothing when the mark's group
	 * already has a mark on that axis.
	 */
	public static boolean scanAxis(Marks marks, Cell mark, int axis) {
		MarkerLinks group = marks.group(mark);
		if (group.isSet() && group.hasAxis(axis)) {
			return false;
		}
		for (int d = 1; d < MAX_SIZE; d++) {
			if (linkTo(marks, mark, offset(mark, axis, d), axis)) {
				return true;
			}
			if (linkTo(marks, mark, offset(mark, axis, -d), axis)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Links the mark to the one at {@code other} on an axis: refused when there is no mark there or
	 * both are in a group; when neither is, a group is born with {@code mark} as the origin; otherwise
	 * the one in no group joins the other's group as the mark of that axis (taking the axis even when
	 * the group had a mark there).
	 */
	public static boolean linkTo(Marks marks, Cell mark, Cell other, int axis) {
		if (!marks.isMark(other)) {
			return false;
		}
		MarkerLinks mine = marks.group(mark);
		MarkerLinks theirs = marks.group(other);
		if (mine.isSet() && theirs.isSet()) {
			return false;
		}
		if (!mine.isSet() && !theirs.isSet()) {
			MarkerLinks group = new MarkerLinks();
			group.origin = mark;
			group.axes[axis] = other;
			marks.setGroup(mark, group);
			marks.setGroup(other, group);
		} else if (!mine.isSet()) {
			theirs.axes[axis] = mark;
			marks.setGroup(mark, theirs);
		} else {
			mine.axes[axis] = other;
			marks.setGroup(other, mine);
		}
		return true;
	}

	/**
	 * The mark is broken: its whole group dissolves. The axis marks and the origin that still stand,
	 * other than the broken mark, go back to an empty group. Returns those marks (axis marks first,
	 * then the origin), whose signal lines change.
	 */
	public static List<Cell> destroy(Marks marks, Cell mark) {
		MarkerLinks group = marks.group(mark);
		List<Cell> freed = new ArrayList<>();
		if (!group.isSet()) {
			return freed;
		}
		for (Cell member : group.axes) {
			free(marks, mark, member, freed);
		}
		free(marks, mark, group.origin, freed);
		return freed;
	}

	private static void free(Marks marks, Cell broken, Cell member, List<Cell> freed) {
		if (member != null && !member.equals(broken) && marks.isMark(member)) {
			marks.setGroup(member, new MarkerLinks());
			freed.add(member);
		}
	}

	/** Whether the mark shows a signal line along the axis under redstone power: the axis has no mark. */
	public boolean showsSignal(int axis) {
		return !isSet() || !hasAxis(axis);
	}

	/**
	 * The signal line of a mark along an axis: from the mark to 63 blocks ahead on the positive side,
	 * from 63 blocks behind to the mark on the negative side.
	 */
	public static Box signalLine(Cell mark, int axis, boolean positive) {
		Cell far = offset(mark, axis, positive ? MAX_SIZE - 1 : -(MAX_SIZE - 1));
		return new Box(Math.min(mark.x(), far.x()), Math.min(mark.y(), far.y()), Math.min(mark.z(), far.z()),
				Math.max(mark.x(), far.x()), Math.max(mark.y(), far.y()), Math.max(mark.z(), far.z()));
	}

	/** Whether the mark saves the group: only the origin does. */
	public boolean savesAt(Cell mark) {
		return origin != null && origin.equals(mark);
	}

	/**
	 * A loaded origin rebuilds its group: a group with the mark as origin, then each saved axis mark
	 * (null when none was saved) linked again by {@link #linkTo}.
	 */
	public static void relink(Marks marks, Cell mark, Cell[] savedAxes) {
		MarkerLinks group = new MarkerLinks();
		group.origin = mark;
		marks.setGroup(mark, group);
		for (int n = 0; n < AXES; n++) {
			if (savedAxes[n] != null) {
				linkTo(marks, mark, savedAxes[n], n);
			}
		}
	}
}
