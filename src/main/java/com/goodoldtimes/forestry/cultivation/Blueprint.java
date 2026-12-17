package com.goodoldtimes.forestry.cultivation;

/**
 * A square box of cells around a planter, with no game class: what the planter does on each one. Every
 * layer of the box is the same. The blueprint never changes; each planter goes over it with its own
 * {@link Walk}.
 */
public final class Blueprint {
	/** What the planter does on a cell. */
	public enum Cell {
		/** Nothing. */
		IGNORE,
		/** Removes the block. */
		CLEAR,
		/** Keeps the kind's ground. */
		GROUND,
		/** Keeps a water source. */
		WATER,
		/** Plants a germling. */
		PLANT
	}

	/** One layer, {@code x} from west to east and {@code z} from north to south, both from 0. */
	@FunctionalInterface
	interface Plane {
		Cell at(int x, int z);
	}

	private final int side;
	private final int height;
	private final int offset;
	private final int offsetY;
	private final Cell[][] plane;

	/**
	 * @param side how many cells the box has along x and along z
	 * @param offset where the box starts along x and along z, from the planter
	 * @param offsetY where the box starts along y, from the planter
	 */
	Blueprint(int side, int height, int offset, int offsetY, Plane plane) {
		this.side = side;
		this.height = height;
		this.offset = offset;
		this.offsetY = offsetY;
		this.plane = new Cell[side][side];
		for (int x = 0; x < side; x++) {
			for (int z = 0; z < side; z++) {
				this.plane[x][z] = plane.at(x, z);
			}
		}
	}

	/** A new walk, at the first cell. */
	public Walk walk() {
		return new Walk();
	}

	/**
	 * The way of one planter over the cells, z first, then x, then y. Unlike a harvester, a planter
	 * looks at the cell first and then calls {@link #advance}. The position is told from the planter.
	 */
	public final class Walk {
		private final AreaCursor cursor = new AreaCursor(side, height, side);

		private Walk() {
		}

		/** The cell here; {@link Cell#IGNORE} when a loaded position is outside the box. */
		public Cell cell() {
			int x = cursor.x();
			int z = cursor.z();
			return x < 0 || x >= side || z < 0 || z >= side ? Cell.IGNORE : plane[x][z];
		}

		public int x() {
			return cursor.x() + offset;
		}

		public int y() {
			return cursor.y() + offsetY;
		}

		public int z() {
			return cursor.z() + offset;
		}

		/** To the next cell; past the last one the walk is {@link #finished}. */
		public void advance() {
			cursor.advance();
		}

		public boolean finished() {
			return cursor.finished();
		}

		/** Back to the first cell. */
		public void reset() {
			cursor.reset();
		}

		/** The position inside the box, from 0, as it is saved. */
		public AreaCursor.Saved save() {
			return cursor.save();
		}

		/** For loading: the saved values, as they are. */
		public void load(AreaCursor.Saved saved) {
			cursor.load(saved.x(), saved.y(), saved.z(), saved.finished());
		}
	}
}
