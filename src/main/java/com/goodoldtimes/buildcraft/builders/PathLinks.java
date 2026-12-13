package com.goodoldtimes.buildcraft.builders;

import com.goodoldtimes.buildcraft.builders.MarkerLinks.Cell;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The links of one path mark: at most two, each to another path mark, and the search a click
 * starts. The world is reached through {@link PathMarks}.
 */
public final class PathLinks {
	/** Radius of the search a click starts. */
	public static final int SEARCH_SIZE = 64;
	/** Cells the search looks at per tick, the mark's own cell included. */
	public static final int CELLS_PER_TICK = 1000;

	/** The path marks of the world. */
	public interface PathMarks {
		/** The links of the path mark at the cell, or null when there is none. */
		PathLinks at(Cell cell);
	}

	private final Cell self;
	private final Cell[] links = new Cell[2];
	private RadiusOrder search;

	/** A path mark at the cell, with no link and no search. */
	public PathLinks(Cell self) {
		this.self = self;
	}

	public Cell self() {
		return self;
	}

	/** The first (0) or second (1) link, or null. */
	public Cell link(int index) {
		return links[index];
	}

	/** Whether both links are taken. */
	public boolean isFullyConnected() {
		return links[0] != null && links[1] != null;
	}

	/** Whether the mark is linked to the one at the cell. */
	public boolean isLinkedTo(Cell other) {
		return other.equals(links[0]) || other.equals(links[1]);
	}

	/** Whether a search is under way. */
	public boolean searching() {
		return search != null;
	}

	/** A click: starts a search when the mark is not fully linked and none is under way. */
	public boolean tryConnection() {
		if (isFullyConnected() || search != null) {
			return false;
		}
		search = new RadiusOrder(SEARCH_SIZE);
		return true;
	}

	/**
	 * One tick of the search: up to {@link #CELLS_PER_TICK} cells in radius order. The first other
	 * path mark that is not fully linked and not linked to this one is linked both ways and the search
	 * ends; it also ends when the cells run out. Returns the mark linked, or null.
	 */
	public Cell tick(PathMarks marks) {
		if (search == null) {
			return null;
		}
		for (int i = 0; i < CELLS_PER_TICK; i++) {
			Cell offset = search.next();
			if (offset == null) {
				search = null;
				return null;
			}
			if (offset.x() == 0 && offset.y() == 0 && offset.z() == 0) {
				continue;
			}
			Cell cell = new Cell(self.x() + offset.x(), self.y() + offset.y(), self.z() + offset.z());
			PathLinks other = marks.at(cell);
			if (other != null && !other.isFullyConnected() && !isLinkedTo(cell)) {
				connectBoth(other);
				search = null;
				return cell;
			}
		}
		return null;
	}

	/** Links both ways; a side with no free link keeps none, as in the original. */
	private void connectBoth(PathLinks other) {
		connect(other.self);
		other.connect(self);
	}

	private void connect(Cell other) {
		if (links[0] == null) {
			links[0] = other;
		} else if (links[1] == null) {
			links[1] = other;
		}
	}

	private void unlink(Cell other) {
		if (other.equals(links[0])) {
			links[0] = null;
		}
		if (other.equals(links[1])) {
			links[1] = null;
		}
	}

	/**
	 * The path from this mark: from each mark to its first link not yet visited, else its second,
	 * until neither is left.
	 */
	public List<Cell> path(PathMarks marks) {
		Set<Cell> visited = new HashSet<>();
		List<Cell> path = new ArrayList<>();
		PathLinks next = this;
		while (next != null) {
			visited.add(next.self);
			path.add(next.self);
			PathLinks current = next;
			next = null;
			for (Cell link : current.links) {
				if (link != null && !visited.contains(link)) {
					next = marks.at(link);
					break;
				}
			}
		}
		return path;
	}

	/** The mark is removed: each linked mark loses its link to it, and this one keeps none. */
	public void remove(PathMarks marks) {
		for (Cell link : links) {
			if (link != null) {
				PathLinks other = marks.at(link);
				if (other != null) {
					other.unlink(self);
				}
			}
		}
		links[0] = null;
		links[1] = null;
		search = null;
	}

	/**
	 * A loaded mark restores its saved links (null when none was saved): each one where a path mark
	 * still stands and is not linked to this one yet is linked both ways.
	 */
	public void restore(PathMarks marks, Cell saved0, Cell saved1) {
		for (Cell saved : new Cell[] { saved0, saved1 }) {
			if (saved != null && !isLinkedTo(saved)) {
				PathLinks other = marks.at(saved);
				if (other != null) {
					connectBoth(other);
				}
			}
		}
	}

	/**
	 * The offsets of the cube of a radius around a centre, (0, 0, 0) included, by squared distance
	 * from the centre; at the same distance x rising, then y, then z. Built one distance at a time.
	 */
	public static final class RadiusOrder {
		private final int radius;
		private final int lastShell;
		private int shell = -1;
		private final List<Cell> current = new ArrayList<>();
		private int position;

		public RadiusOrder(int radius) {
			this.radius = radius;
			this.lastShell = 3 * radius * radius;
		}

		/** The next offset, or null when the cube is done. */
		public Cell next() {
			while (position >= current.size()) {
				if (shell >= lastShell) {
					return null;
				}
				shell++;
				fill(shell);
			}
			return current.get(position++);
		}

		private void fill(int squared) {
			current.clear();
			position = 0;
			for (int x = -radius; x <= radius; x++) {
				int restX = squared - x * x;
				if (restX < 0) {
					continue;
				}
				for (int y = -radius; y <= radius; y++) {
					int rest = restX - y * y;
					if (rest < 0) {
						continue;
					}
					int z = (int) Math.sqrt(rest);
					while (z * z > rest) {
						z--;
					}
					while ((z + 1) * (z + 1) <= rest) {
						z++;
					}
					if (z * z != rest || z > radius) {
						continue;
					}
					current.add(new Cell(x, y, -z));
					if (z > 0) {
						current.add(new Cell(x, y, z));
					}
				}
			}
		}
	}
}
