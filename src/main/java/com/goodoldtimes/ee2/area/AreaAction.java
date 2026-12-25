package com.goodoldtimes.ee2.area;

import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

import com.goodoldtimes.ee2.area.Shape.Cell;

/**
 * What one use of a power item does to an area ({@code docs/modpack/equivalent-exchange-2-areas.md}, Ações). The
 * actions of the original are made by {@link AreaRule}, which also runs them. Pure: no game class.
 *
 * @param visits           the cells, in order
 * @param filter           whether the block of a cell is acted on, given it and the one the walk to it began at
 *                         ({@link Shape.Visitor}). A locked block is refused before being asked about
 * @param gate             what the fuel must be
 * @param charge           the units that acting on a block costs, which may be none
 * @param buysBeforeFilter whether, without fuel, a purchase is tried at every cell before its block is read, and not
 *                         only at the ones that pass the filter
 * @param before           done at each cell first of all, whatever is there and at no cost
 */
public record AreaAction(Shape visits, BiPredicate<Target, Target> filter, Gate gate, ToIntFunction<Target> charge, boolean buysBeforeFilter,
		Consumer<Cell> before) {
	/** An action that does nothing before looking at a cell. */
	public AreaAction(Shape visits, BiPredicate<Target, Target> filter, Gate gate, ToIntFunction<Target> charge, boolean buysBeforeFilter) {
		this(visits, filter, gate, charge, buysBeforeFilter, cell -> {
		});
	}

	/** What the fuel must be for a block to be acted on. */
	public enum Gate {
		/** At least one unit, after one purchase is tried if there is less. */
		FUEL,
		/** Less than one unit; nothing is bought, and the charge makes a debt. */
		NO_FUEL,
		/** Anything. */
		ANY
	}

	/** The sets of blocks the filters name. */
	public enum Kind {
		/** Where a vein of the pickaxe may start. */
		ORE,
		LOG,
		LEAVES,
		/** What the shears take, leaves included. */
		SHEARED,
		/** What a pickaxe mines. */
		PICKAXE,
		/** What a shovel mines. */
		SHOVEL
	}

	/** The block of a cell, as it was when the cell was visited. */
	public interface Target {
		/** Its registry id, or one id for all the blocks that were a single one in the original: a vein links equal ones. */
		String block();

		boolean is(Kind kind);

		boolean air();

		boolean blockEntity();

		/** Whether it fills its cell. */
		boolean cube();

		/** Whether it is lava other than a source. */
		boolean flowingLava();

		/** The time to break it; negative for what cannot be. */
		float hardness();

		/** Whether the player may not change it. */
		boolean locked();
	}
}
