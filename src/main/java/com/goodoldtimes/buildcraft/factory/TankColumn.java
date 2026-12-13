package com.goodoldtimes.buildcraft.factory;

import java.util.List;
import java.util.Objects;

/**
 * The fluid of a column of stacked tanks, free of any game class. Each tank block holds up to
 * {@link #CAPACITY} units of one fluid; the column is given bottom to top. Filling, from any
 * block of the column, starts at the bottom and spills upwards; emptying, from any block, starts
 * at the top and goes down.
 */
public final class TankColumn {
	/** Units one tank block holds; a unit is a thousandth of a bucket. */
	public static final int CAPACITY = 16000;

	private TankColumn() {
	}

	/**
	 * One tank block of the column.
	 *
	 * @param <F> the caller's fluid; only compared with {@link Object#equals}
	 */
	public static final class Cell<F> {
		private F fluid;
		private int amount;

		/** An empty tank. */
		public Cell() {
		}

		/**
		 * A tank as saved: with no fluid the amount reads 0, whatever was stored.
		 *
		 * @param fluid  the fluid held, or {@code null} for none
		 * @param amount units held
		 */
		public Cell(F fluid, int amount) {
			this.fluid = fluid;
			this.amount = fluid == null ? 0 : Math.max(0, Math.min(amount, CAPACITY));
		}

		/** The fluid held, or {@code null} when the tank holds nothing. */
		public F fluid() {
			return amount == 0 ? null : fluid;
		}

		public int amount() {
			return amount;
		}

		/** Whether this tank takes {@code other}: it is empty or holds that same fluid. */
		boolean takes(F other) {
			return amount == 0 || Objects.equals(fluid, other);
		}
	}

	/** What emptying gave: the fluid (or {@code null}) and the units. */
	public record Drained<F>(F fluid, int amount) {
	}

	/** The whole column as one tank: its fluid (or {@code null}), the units and the room. */
	public record Contents<F>(F fluid, int amount, int capacity) {
	}

	/**
	 * Fills the column from the bottom block up. A block takes what fits when it is empty or holds
	 * the same fluid and passes the rest to the block above; a block holding another fluid takes
	 * nothing and passes nothing on.
	 *
	 * @param column   the tank blocks, bottom to top
	 * @param fluid    the fluid offered; not {@code null}
	 * @param quantity units offered
	 * @param doFill   false only asks: the column does not change
	 * @return the units taken (or that would be taken)
	 */
	public static <F> int fill(List<Cell<F>> column, F fluid, int quantity, boolean doFill) {
		Objects.requireNonNull(fluid, "fluid");
		int used = 0;
		for (Cell<F> cell : column) {
			if (used >= quantity || !cell.takes(fluid)) {
				break;
			}
			int taken = Math.min(quantity - used, CAPACITY - cell.amount);
			if (doFill && taken > 0) {
				cell.fluid = fluid;
				cell.amount += taken;
			}
			used += taken;
		}
		return used;
	}

	/**
	 * Empties the column from the top block down while more is asked. The fluid given is the one
	 * of the top-most block holding any; a lower block holding another fluid stops the emptying.
	 *
	 * @param column   the tank blocks, bottom to top
	 * @param maxQuantity units asked
	 * @param doEmpty  false only asks: the column does not change
	 * @return the fluid and the units given (or that would be given)
	 */
	public static <F> Drained<F> empty(List<Cell<F>> column, int maxQuantity, boolean doEmpty) {
		F given = null;
		int result = 0;
		for (int i = column.size() - 1; i >= 0 && result < maxQuantity; i--) {
			Cell<F> cell = column.get(i);
			if (cell.amount == 0) {
				continue;
			}
			if (given == null) {
				given = cell.fluid;
			} else if (!Objects.equals(given, cell.fluid)) {
				break;
			}
			int taken = Math.min(maxQuantity - result, cell.amount);
			if (doEmpty) {
				cell.amount -= taken;
				if (cell.amount == 0) {
					cell.fluid = null;
				}
			}
			result += taken;
		}
		return new Drained<>(result == 0 ? null : given, result);
	}

	/**
	 * The column read as one tank: the fluid of the top-most block holding any, the units of every
	 * block and {@link #CAPACITY} per block.
	 */
	public static <F> Contents<F> contents(List<Cell<F>> column) {
		F fluid = null;
		int amount = 0;
		for (Cell<F> cell : column) {
			if (cell.amount > 0) {
				fluid = cell.fluid;
			}
			amount += cell.amount;
		}
		return new Contents<>(fluid, amount, CAPACITY * column.size());
	}
}
