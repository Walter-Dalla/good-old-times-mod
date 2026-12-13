package com.goodoldtimes.ic2.reactor;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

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
	/** Hull heat from which the reactor looks active even with no output. */
	public static final int ACTIVE_HEAT = 1000;
	/** A damaged plating cools itself by 1 with chance 1 in this. */
	private static final int PLATING_COOL_CHANCE = 10;
	/** A water bucket works only above this hull heat. */
	private static final int WATER_ABOVE = 4000;
	private static final int WATER_COOLING = 250;
	private static final int LAVA_HEAT = 2000;
	/** An ice works only above this hull heat, and takes this much. */
	private static final int ICE_COOLING = 300;
	private static final int DISPERSER_SIDE_STEP = 6;
	private static final int DISPERSER_HULL_STEP = 25;
	/** Damage a depleted isotope cell loses per enrichment step. */
	private static final int ENRICH_STEP = 2;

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
	 * What a reactor tick leaves for the world side.
	 *
	 * @param thrownOut cells taken out of columns beyond the size, to drop in the world
	 * @param effects   what the hot hull does around the reactor; with
	 *                  {@link ReactorHeat.Effect#EXPLODE} the chambers were not processed
	 */
	public record Tick(List<ReactorGrid.Cell> thrownOut, Set<ReactorHeat.Effect> effects) {
	}

	/**
	 * One reactor tick: throw out what does not fit, cool the hull from outside, apply the heat
	 * effects while heat remains (stopping at an explosion), then reset the output and process
	 * the chambers.
	 *
	 * @param outsideCooling {@link ReactorHeat#outsideCooling} of the blocks around
	 * @param producing      false while the reactor gets a redstone signal
	 */
	public Tick tick(int outsideCooling, boolean producing) {
		List<ReactorGrid.Cell> thrownOut = throwOut();
		Set<ReactorHeat.Effect> effects = EnumSet.noneOf(ReactorHeat.Effect.class);
		if (heat > 0) {
			heat -= outsideCooling;
			if (heat <= 0) {
				heat = 0;
			} else {
				effects = ReactorHeat.effects(heat, maxHeat(), random);
				if (effects.contains(ReactorHeat.Effect.EXPLODE)) {
					return new Tick(thrownOut, effects);
				}
			}
		}
		output = 0;
		processChambers(producing);
		return new Tick(thrownOut, effects);
	}

	/**
	 * Empties stacks left with no item anywhere in the grid, and takes out every cell in a
	 * column beyond the size.
	 */
	private List<ReactorGrid.Cell> throwOut() {
		List<ReactorGrid.Cell> out = new ArrayList<>();
		for (int x = 0; x < ReactorGrid.COLUMNS; x++) {
			for (int y = 0; y < ReactorGrid.ROWS; y++) {
				ReactorGrid.Cell cell = grid.get(x, y);
				if (cell == null) {
					continue;
				}
				if (cell.count() <= 0) {
					grid.set(x, y, null);
				} else if (x >= size) {
					out.add(cell);
					grid.set(x, y, null);
				}
			}
		}
		return out;
	}

	private int countInSize(ReactorPart part) {
		int n = 0;
		for (int y = 0; y < ReactorGrid.ROWS; y++) {
			for (int x = 0; x < size; x++) {
				if (grid.is(x, y, part)) {
					n++;
				}
			}
		}
		return n;
	}

	/** Hull heat at which this reactor explodes, from its size and platings. */
	public int maxHeat() {
		return ReactorHeat.maxHeat(size, countInSize(ReactorPart.REACTOR_PLATING));
	}

	/** Power of this reactor's explosion, from its uranium cells and platings. */
	public float explosionPower() {
		return ReactorHeat.explosionPower(countInSize(ReactorPart.URANIUM_CELL),
				countInSize(ReactorPart.REACTOR_PLATING), ReactorHeat.EXPLOSION_CAP);
	}

	/** The reactor looks active with hull heat from {@value #ACTIVE_HEAT} or any output. */
	public boolean active() {
		return heat >= ACTIVE_HEAT || output > 0;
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
		switch (cell.part()) {
			case COOLANT_CELL -> {
				if (cell.damage() > 0) {
					grid.damage(x, y, -1);
				}
			}
			case REACTOR_PLATING -> {
				if (cell.damage() > 0 && random.nextInt(PLATING_COOL_CHANCE) == 0) {
					grid.damage(x, y, -1);
				}
			}
			case NEAR_DEPLETED_URANIUM_CELL, DEPLETED_ISOTOPE_CELL, RE_ENRICHED_URANIUM_CELL -> heat++;
			case WATER_BUCKET -> {
				if (heat > WATER_ABOVE) {
					heat -= WATER_COOLING;
					cell.setPart(ReactorPart.EMPTY_BUCKET);
				}
			}
			case LAVA_BUCKET -> {
				heat += LAVA_HEAT;
				cell.setPart(ReactorPart.EMPTY_BUCKET);
			}
			case ICE -> {
				if (heat > ICE_COOLING) {
					heat -= ICE_COOLING;
					cell.setCount(cell.count() - 1);
					if (cell.count() <= 0) {
						grid.set(x, y, null);
					}
				}
			}
			case HEAT_DISPERSER -> disperse(x, y);
			case URANIUM_CELL -> {
				if (producing) {
					pulse(x, y);
				}
			}
			case EMPTY_BUCKET -> {
			}
		}
	}

	/**
	 * A heat disperser evens its damage with each coolant or plating neighbour, then with the
	 * hull.
	 */
	private void disperse(int x, int y) {
		exchange(x, y, x - 1, y);
		exchange(x, y, x + 1, y);
		exchange(x, y, x, y - 1);
		exchange(x, y, x, y + 1);
		int toHull = (grid.get(x, y).damage() - heat + 1) / 2;
		if (toHull > 0) {
			toHull = Math.min(toHull, DISPERSER_HULL_STEP);
			heat += toHull;
			grid.damage(x, y, -toHull);
		} else {
			int fromHull = Math.min(-toHull, DISPERSER_HULL_STEP);
			heat -= fromHull;
			grid.damage(x, y, fromHull);
		}
	}

	/**
	 * Half the damage difference between a disperser and a coolant or plating neighbour, at most
	 * {@value #DISPERSER_SIDE_STEP}, moves to the cooler one. Heat that reaches a plating is
	 * passed on to its coolant neighbours.
	 */
	private void exchange(int x, int y, int nx, int ny) {
		ReactorGrid.Cell neighbour = grid.get(nx, ny);
		if (neighbour == null
				|| !neighbour.is(ReactorPart.COOLANT_CELL) && !neighbour.is(ReactorPart.REACTOR_PLATING)) {
			return;
		}
		ReactorGrid.Cell self = grid.get(x, y);
		int own = self.damage();
		int theirs = neighbour.damage();
		int moved = (own - theirs) / 2;
		if (moved > 0) {
			moved = Math.min(moved, DISPERSER_SIDE_STEP);
			self.setDamage(own - moved);
			if (neighbour.is(ReactorPart.COOLANT_CELL)) {
				grid.damage(nx, ny, moved);
			} else {
				spreadHeat(nx, ny, moved, false);
			}
		} else {
			moved = Math.min(-moved, DISPERSER_SIDE_STEP);
			grid.damage(x, y, moved);
			neighbour.setDamage(theirs - moved);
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

	/**
	 * A depleted isotope neighbour of a pulsing cell: on a lucky roll (likelier as the hull heats)
	 * it takes a step, becoming re-enriched when it has no damage left, else losing 2 damage.
	 * Either way it adds one heat round to the pulse; any other neighbour adds none.
	 */
	private int enrich(int x, int y) {
		if (!grid.is(x, y, ReactorPart.DEPLETED_ISOTOPE_CELL)) {
			return 0;
		}
		int oneIn = heat >= 9000 ? 1 : heat >= 6000 ? 2 : heat >= 3000 ? 4 : 8;
		if (random.nextInt(oneIn) != 0) {
			return 1;
		}
		if (grid.get(x, y).damage() <= 0) {
			grid.set(x, y, ReactorGrid.Cell.of(ReactorPart.RE_ENRICHED_URANIUM_CELL));
		} else {
			grid.damage(x, y, -ENRICH_STEP);
		}
		return 1;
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
