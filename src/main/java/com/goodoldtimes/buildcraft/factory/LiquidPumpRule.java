package com.goodoldtimes.buildcraft.factory;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * The BuildCraft pump, free of any game class: a tube goes down to the liquid, the pump finds
 * the source cells of that liquid connected to it and takes them one at a time, highest layer
 * first, paying {@link #MJ_PER_SOURCE} MJ for each {@link #UNITS_PER_SOURCE} units, and hands
 * what it holds to its six neighbours.
 *
 * @param <F> the caller's fluid; only compared with {@link Object#equals}
 */
public final class LiquidPumpRule<F> {
	/** MJ one source cell costs. */
	public static final int MJ_PER_SOURCE = 10;
	/** Units one source cell gives; a unit is a thousandth of a bucket. */
	public static final int UNITS_PER_SOURCE = 1000;
	/** Blocks the tube moves per tick. */
	public static final double TUBE_STEP = 0.01;
	/** World ticks between two searches when nothing is queued. */
	public static final int SEARCH_PERIOD = 100;
	/** Squared horizontal distance from the pump past which a cell is not taken. */
	public static final int MAX_SQUARED_DISTANCE = 64 * 64;

	/** The cells around the pump, read and changed by the rule. */
	public interface Level<F> {
		/** The fluid in the cell, source or flowing, or {@code null} for none. */
		F fluid(int x, int y, int z);

		/** Whether the cell is a source of its fluid. */
		boolean source(int x, int y, int z);

		/** Whether the cell is air. */
		boolean air(int x, int y, int z);

		/** Removes the source in the cell (it becomes air). */
		void remove(int x, int y, int z);

		/** The lowest y the look down may reach, exclusive. */
		int minY();
	}

	/** The pump's six neighbours, offered what the pump holds. */
	public interface Outlet<F> {
		/**
		 * Offers {@code amount} units of {@code fluid} to what is beyond {@code side}.
		 *
		 * @return the units it took, from 0 to {@code amount}
		 */
		int accept(MjSide side, F fluid, int amount);
	}

	/** A cell of the world. */
	public record Cell(int x, int y, int z) {
		Cell above() {
			return new Cell(x, y + 1, z);
		}
	}

	/** The order the search visits a set of found cells in: x, then z, then y. */
	private static final Comparator<Cell> VISIT_ORDER =
			Comparator.comparingInt(Cell::x).thenComparingInt(Cell::z).thenComparingInt(Cell::y);

	private final int x;
	private final int y;
	private final int z;
	private final MjBuffer store = new MjBuffer(10, 10, 10, 100);
	private final TreeMap<Integer, Deque<Cell>> queue = new TreeMap<>();
	private double tubeY;
	private int aimY;
	private int internal;
	private F fluid;

	/** A pump at the given cell; the tube and the aim start at the pump's own height. */
	public LiquidPumpRule(int x, int y, int z) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.tubeY = y;
		this.aimY = y;
	}

	/** The MJ store; it asks for {@link MjBuffer#maxReceived()} always. */
	public MjBuffer store() {
		return store;
	}

	public double tubeY() {
		return tubeY;
	}

	public int aimY() {
		return aimY;
	}

	/** Units held, waiting for a neighbour to take them. */
	public int internal() {
		return internal;
	}

	/** The fluid held, or {@code null} when nothing is held. */
	public F fluid() {
		return internal > 0 ? fluid : null;
	}

	/** For loading the saved state; the queue is not saved and is searched again. */
	public void load(double tubeY, int aimY, F fluid, int internal) {
		this.tubeY = tubeY;
		this.aimY = aimY;
		this.fluid = fluid;
		this.internal = fluid == null ? 0 : Math.max(0, internal);
	}

	/** The queued cells, highest layer first and, inside a layer, in the order they are taken. */
	public List<Cell> queued() {
		List<Cell> cells = new ArrayList<>();
		for (Deque<Cell> layer : queue.descendingMap().values()) {
			cells.addAll(layer);
		}
		return cells;
	}

	/**
	 * One server tick: the store's own tick, then the tube, the pumping and the output.
	 *
	 * @param worldTime the world's game time
	 */
	public void tick(long worldTime, Level<F> level, Outlet<F> outlet) {
		store.tick(worldTime);
		if (tubeY - aimY > TUBE_STEP) {
			tubeY = tubeY - TUBE_STEP;
			return;
		}
		if (internal <= 0) {
			Cell next = next();
			if (next != null && level.source(next.x, next.y, next.z) && level.fluid(next.x, next.y, next.z) != null) {
				fluid = level.fluid(next.x, next.y, next.z);
				if (store.use(MJ_PER_SOURCE, MJ_PER_SOURCE, true) == MJ_PER_SOURCE) {
					take(next);
					level.remove(next.x, next.y, next.z);
					internal += UNITS_PER_SOURCE;
				}
			} else if (worldTime % SEARCH_PERIOD == 0) {
				search(level, new Cell(x, aimY, z));
				if (next() == null) {
					for (int down = y - 1; down > level.minY(); down--) {
						if (level.fluid(x, down, z) != null) {
							aimY = down;
							return;
						}
						if (!level.air(x, down, z)) {
							return;
						}
					}
				}
			}
		}
		if (internal > 0) {
			for (MjSide side : MjSide.values()) {
				internal -= outlet.accept(side, fluid, internal);
				if (internal <= 0) {
					break;
				}
			}
		}
	}

	/** The cell to pump next: the head of the highest layer, or {@code null}. */
	private Cell next() {
		Map.Entry<Integer, Deque<Cell>> top = queue.lastEntry();
		return top == null ? null : top.getValue().peekFirst();
	}

	private void take(Cell cell) {
		Map.Entry<Integer, Deque<Cell>> top = queue.lastEntry();
		top.getValue().remove(cell);
		if (top.getValue().isEmpty()) {
			queue.remove(top.getKey());
		}
	}

	/**
	 * Clears the queue and searches again from {@code start}: through every cell of the start's
	 * fluid, to the four sides and up, queueing the sources.
	 */
	private void search(Level<F> level, Cell start) {
		queue.clear();
		F wanted = level.fluid(start.x, start.y, start.z);
		if (wanted == null) {
			return;
		}
		Set<Cell> marked = new HashSet<>();
		List<Cell> found = new ArrayList<>();
		visit(level, start, wanted, marked, found);
		while (!found.isEmpty()) {
			List<Cell> round = new ArrayList<>(found);
			round.sort(VISIT_ORDER);
			found.clear();
			for (Cell cell : round) {
				visit(level, new Cell(cell.x + 1, cell.y, cell.z), wanted, marked, found);
				visit(level, new Cell(cell.x - 1, cell.y, cell.z), wanted, marked, found);
				visit(level, new Cell(cell.x, cell.y, cell.z + 1), wanted, marked, found);
				visit(level, new Cell(cell.x, cell.y, cell.z - 1), wanted, marked, found);
				visit(level, cell.above(), wanted, marked, found);
			}
		}
	}

	private void visit(Level<F> level, Cell cell, F wanted, Set<Cell> marked, List<Cell> found) {
		if (!Objects.equals(wanted, level.fluid(cell.x, cell.y, cell.z)) || !marked.add(cell)) {
			return;
		}
		int dx = cell.x - x;
		int dz = cell.z - z;
		if (dx * dx + dz * dz > MAX_SQUARED_DISTANCE) {
			return;
		}
		if (level.source(cell.x, cell.y, cell.z)) {
			queue.computeIfAbsent(cell.y, k -> new ArrayDeque<>()).push(cell);
		}
		found.add(cell);
	}
}
