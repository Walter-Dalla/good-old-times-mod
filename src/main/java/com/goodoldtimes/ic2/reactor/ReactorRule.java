package com.goodoldtimes.ic2.reactor;

import java.util.Random;

/**
 * The nuclear reactor simulation, with no game class: hull heat, the EU output of the last
 * reactor tick and the grid. The world side counts the chambers (the size), runs a reactor
 * tick every {@link #TICK_PERIOD} game ticks and acts on what it returns.
 */
public final class ReactorRule {
	/** Game ticks between two reactor ticks. */
	public static final int TICK_PERIOD = 20;
	/** Columns with no chamber. */
	public static final int MIN_SIZE = 3;
	/** Columns with a chamber on each of the six faces. */
	public static final int MAX_SIZE = ReactorGrid.COLUMNS;
	/** EU per game tick of one pulse (the pack's energyGeneratorNuclear). */
	public static final int PULSE_EU = 10;
	/** The most a reactor declares it emits per game tick. */
	public static final int MAX_OUTPUT = 240 * PULSE_EU;
	/** Damage of a uranium cell on its last use: then 1 chance in 3 to turn near-depleted. */
	private static final int LAST_USE = 9999;

	private final ReactorGrid grid = new ReactorGrid();
	private final Random random;
	private int heat;
	private int output;
	private int size = MAX_SIZE;

	public ReactorRule(Random random) {
		this.random = random;
	}

	public ReactorGrid grid() {
		return grid;
	}

	Random random() {
		return random;
	}

	/** Hull heat. */
	public int heat() {
		return heat;
	}

	public void setHeat(int heat) {
		this.heat = heat;
	}

	/** EU per game tick produced by the last reactor tick. */
	public int output() {
		return output;
	}

	public void setOutput(int output) {
		this.output = output;
	}

	/** Columns in use: 3 plus the chambers touching the reactor. */
	public int size() {
		return size;
	}

	public void setSize(int size) {
		if (size < MIN_SIZE || size > MAX_SIZE) {
			throw new IllegalArgumentException("reactor size " + size);
		}
		this.size = size;
	}

	/**
	 * Visits every place of the current size in scan order: row by row, left to right.
	 *
	 * @param producing false while the reactor gets a redstone signal: uranium does not pulse
	 */
	public void processChambers(boolean producing) {
		for (int y = 0; y < ReactorGrid.ROWS; y++) {
			for (int x = 0; x < size; x++) {
				processChamber(x, y, producing);
			}
		}
	}

	private void processChamber(int x, int y, boolean producing) {
		ReactorGrid.Cell cell = grid.get(x, y);
		if (cell == null) {
			return;
		}
		if (cell.is(ReactorPart.URANIUM_CELL) && producing) {
			pulse(x, y);
		}
	}

	private int uranium(int x, int y) {
		return grid.is(x, y, ReactorPart.URANIUM_CELL) ? 1 : 0;
	}

	private void pulse(int x, int y) {
		int pulses = 1 + uranium(x + 1, y) + uranium(x - 1, y) + uranium(x, y + 1) + uranium(x, y - 1);
		output += pulses * PULSE_EU;
		int rounds = pulses + enrich(x + 1, y) + enrich(x - 1, y) + enrich(x, y + 1) + enrich(x, y - 1);
		for (; rounds > 0; rounds--) {
			int takers = takes(x + 1, y, true, true) + takes(x - 1, y, true, true)
					+ takes(x, y + 1, true, true) + takes(x, y - 1, true, true);
			int roundHeat = switch (takers) {
				case 2 -> 4;
				case 3 -> 2;
				case 4 -> 1;
				default -> 10;
			};
			if (takers == 0) {
				heat += roundHeat;
			} else {
				giveHeat(x + 1, y, roundHeat);
				giveHeat(x - 1, y, roundHeat);
				giveHeat(x, y + 1, roundHeat);
				giveHeat(x, y - 1, roundHeat);
			}
		}
		if (grid.get(x, y).damage() == LAST_USE && random.nextInt(3) == 0) {
			grid.set(x, y, ReactorGrid.Cell.of(ReactorPart.NEAR_DEPLETED_URANIUM_CELL));
		} else {
			grid.damage(x, y, 1);
		}
	}

	/** Heat rounds a depleted isotope neighbour adds to a pulse. */
	private int enrich(int x, int y) {
		return 0;
	}

	/**
	 * 1 when the place takes heat: a coolant cell always, a plating when {@code plating}, a
	 * heat disperser when {@code disperser}.
	 */
	private int takes(int x, int y, boolean plating, boolean disperser) {
		ReactorGrid.Cell cell = grid.get(x, y);
		if (cell == null) {
			return 0;
		}
		ReactorPart part = cell.part();
		boolean taker = part == ReactorPart.COOLANT_CELL
				|| part == ReactorPart.REACTOR_PLATING && plating
				|| part == ReactorPart.HEAT_DISPERSER && disperser;
		return taker ? 1 : 0;
	}

	/** Heat a pulse hands to a neighbour: a plating passes it on, coolant and disperser keep it. */
	private void giveHeat(int x, int y, int amount) {
		if (takes(x, y, true, true) == 0) {
			return;
		}
		if (grid.is(x, y, ReactorPart.REACTOR_PLATING)) {
			spreadHeat(x, y, amount, true);
		} else {
			grid.damage(x, y, amount);
		}
	}

	/**
	 * A plating splits heat among its coolant neighbours (and its plating neighbours when it got
	 * the heat straight from uranium), first spending its own damage to make the heat divide
	 * evenly; what does not divide, and everything when nobody takes, stays in the plating.
	 */
	private void spreadHeat(int x, int y, int amount, boolean primary) {
		int takers = takes(x + 1, y, primary, false) + takes(x - 1, y, primary, false)
				+ takes(x, y + 1, primary, false) + takes(x, y - 1, primary, false);
		if (takers == 0) {
			grid.damage(x, y, amount);
			return;
		}
		while (amount % takers != 0 && grid.get(x, y).damage() > 0) {
			amount++;
			grid.damage(x, y, -1);
		}
		int share = amount / takers;
		int rest = amount - share * takers;
		if (rest > 0) {
			grid.damage(x, y, rest);
		}
		spreadHeatTo(x - 1, y, share, primary);
		spreadHeatTo(x + 1, y, share, primary);
		spreadHeatTo(x, y - 1, share, primary);
		spreadHeatTo(x, y + 1, share, primary);
	}

	private void spreadHeatTo(int x, int y, int amount, boolean toPlatings) {
		if (takes(x, y, toPlatings, false) == 0) {
			return;
		}
		if (toPlatings && grid.is(x, y, ReactorPart.REACTOR_PLATING)) {
			spreadHeat(x, y, amount, false);
		} else {
			grid.damage(x, y, amount);
		}
	}
}
