package com.goodoldtimes.ic2.reactor;

/** The 9 x 6 grid of a reactor: column x from 0 to 8, row y from 0 to 5. */
public final class ReactorGrid {
	public static final int COLUMNS = 9;
	public static final int ROWS = 6;
	public static final int CELLS = COLUMNS * ROWS;

	/** One occupied place of the grid: what it holds, its damage and how many. */
	public static final class Cell {
		private ReactorPart part;
		private int damage;
		private int count;

		public Cell(ReactorPart part, int damage, int count) {
			this.part = part;
			this.damage = damage;
			this.count = count;
		}

		/** A single fresh item. */
		public static Cell of(ReactorPart part) {
			return new Cell(part, 0, 1);
		}

		public ReactorPart part() {
			return part;
		}

		public void setPart(ReactorPart part) {
			this.part = part;
		}

		public int damage() {
			return damage;
		}

		/** Sets the damage as is, without the wear rule. */
		public void setDamage(int damage) {
			this.damage = damage;
		}

		public int count() {
			return count;
		}

		public void setCount(int count) {
			this.count = count;
		}

		public boolean is(ReactorPart other) {
			return part == other;
		}
	}

	private final Cell[] cells = new Cell[CELLS];

	private static boolean inside(int x, int y) {
		return x >= 0 && x < COLUMNS && y >= 0 && y < ROWS;
	}

	/** The cell at (x, y); null when empty or outside the grid. */
	public Cell get(int x, int y) {
		return inside(x, y) ? cells[x + y * COLUMNS] : null;
	}

	/** Puts a cell (null empties the place); ignored outside the grid. */
	public void set(int x, int y, Cell cell) {
		if (inside(x, y)) {
			cells[x + y * COLUMNS] = cell;
		}
	}

	public boolean is(int x, int y, ReactorPart part) {
		Cell cell = get(x, y);
		return cell != null && cell.part == part;
	}

	/**
	 * The wear rule: adds {@code amount} (negative repairs) to a part that wears; when the damage
	 * passes the maximum, the stack loses one item (never below 0) and the damage returns to 0.
	 * Damage below 0 is kept. Empty places and parts that never wear are left alone.
	 */
	public void damage(int x, int y, int amount) {
		Cell cell = get(x, y);
		if (cell == null || !cell.part.wears()) {
			return;
		}
		cell.damage += amount;
		if (cell.damage > cell.part.maxDamage()) {
			cell.count = Math.max(0, cell.count - 1);
			cell.damage = 0;
		}
	}
}
