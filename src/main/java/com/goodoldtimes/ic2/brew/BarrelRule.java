package com.goodoldtimes.ic2.brew;

import java.util.Random;

/**
 * The state of one booze barrel: what fills it, how it ages and how it is drawn. The spec is the
 * "Barril", "Cerveja" and "Tirar a bebida" sections of {@code docs/modpack/industrialcraft-2-bebidas.md}.
 */
public final class BarrelRule {
	/** Barrel types; the number is the one packed into a {@link Booze} value. */
	public static final int EMPTY = 0;
	public static final int BEER = 1;
	public static final int RUM = 2;

	/** Most litres a barrel holds. */
	public static final int MAX_AMOUNT = 32;
	/** Most wheat and most hops a barrel holds. */
	public static final int MAX_INGREDIENT = 64;
	/** Sugar cane is accepted only while the age is at most this. */
	public static final int RUM_FILL_MAX_AGE = 600;
	/** Highest time ratio; at this ratio a beer is the black stuff. */
	public static final int BLACK_STUFF = 5;
	/** Ticks of the first beer ageing step; each later step takes three times the one before. */
	public static final int BEER_STEP = 24000;

	/** What a right-click puts in. */
	public enum Input {
		WATER_BUCKET, WATER_CELL, WHEAT, HOPS, SUGAR_CANE
	}

	private int type = EMPTY;
	private int amount;
	private int age;
	private boolean detailed = true;
	private int treetapSide;
	private int wheat;
	private int hops;
	private int solidRatio;
	private int hopsRatio;
	private int timeRatio;

	/** A new barrel: empty, detailed, everything at zero. */
	public BarrelRule() {
	}

	/** A barrel with every field given, as saved. */
	public static BarrelRule restore(int type, int amount, int age, boolean detailed, int treetapSide, int wheat,
			int hops, int solidRatio, int hopsRatio, int timeRatio) {
		BarrelRule barrel = new BarrelRule();
		barrel.type = type;
		barrel.amount = amount;
		barrel.age = age;
		barrel.detailed = detailed;
		barrel.treetapSide = treetapSide;
		barrel.wheat = wheat;
		barrel.hops = hops;
		barrel.solidRatio = solidRatio;
		barrel.hopsRatio = hopsRatio;
		barrel.timeRatio = timeRatio;
		return barrel;
	}

	public int type() {
		return type;
	}

	public int amount() {
		return amount;
	}

	public int age() {
		return age;
	}

	public boolean detailed() {
		return detailed;
	}

	public int treetapSide() {
		return treetapSide;
	}

	public int wheat() {
		return wheat;
	}

	public int hops() {
		return hops;
	}

	public int solidRatio() {
		return solidRatio;
	}

	public int hopsRatio() {
		return hopsRatio;
	}

	public int timeRatio() {
		return timeRatio;
	}

	/** Puts a treetap on a face (0 to 5); 0 and 1, bottom and top, count as no treetap. */
	public void setTreetapSide(int side) {
		treetapSide = side;
	}

	/** Whether a treetap is in: it stops the ageing and is where a mug draws. */
	public boolean hasTreetap() {
		return treetapSide >= 2;
	}

	/** Empty: no type, or nothing in it. */
	public boolean isEmpty() {
		return type == EMPTY || amount <= 0;
	}

	/**
	 * A right-click with an input in hand.
	 *
	 * @param stackSize items in the held stack
	 * @param sneaking a sneaking player gives only one
	 * @param random the coin for the recipe disturbance of wheat and hops
	 * @return how many items the barrel took (0 = refused); a water bucket counts 1 and turns into an
	 *     empty bucket
	 */
	public int fill(Input input, int stackSize, boolean sneaking, Random random) {
		switch (input) {
			case WATER_BUCKET -> {
				if (!detailed || amount >= MAX_AMOUNT || type > BEER) {
					return 0;
				}
				type = BEER;
				amount++;
				return 1;
			}
			case WATER_CELL -> {
				if (!detailed || type > BEER) {
					return 0;
				}
				type = BEER;
				int given = take(stackSize, sneaking, MAX_AMOUNT - amount);
				amount += given;
				return given;
			}
			case WHEAT -> {
				if (!detailed || type > BEER) {
					return 0;
				}
				type = BEER;
				int given = take(stackSize, sneaking, MAX_INGREDIENT - wheat);
				if (given > 0) {
					wheat += given;
					alterComposition(random);
				}
				return given;
			}
			case HOPS -> {
				if (!detailed || type > BEER) {
					return 0;
				}
				type = BEER;
				int given = take(stackSize, sneaking, MAX_INGREDIENT - hops);
				if (given > 0) {
					hops += given;
					alterComposition(random);
				}
				return given;
			}
			case SUGAR_CANE -> {
				if (age > RUM_FILL_MAX_AGE || (type > EMPTY && type != RUM)) {
					return 0;
				}
				type = RUM;
				int given = take(stackSize, sneaking, MAX_AMOUNT - amount);
				amount += given;
				return given;
			}
			default -> throw new IllegalArgumentException(String.valueOf(input));
		}
	}

	private static int take(int stackSize, boolean sneaking, int room) {
		int given = sneaking ? 1 : stackSize;
		return Math.max(0, Math.min(given, room));
	}

	/** Wheat or hops added to a beer disturbs its ageing, by the time ratio it had. */
	void alterComposition(Random random) {
		if (timeRatio == 0) {
			age = 0;
		}
		if (timeRatio == 1) {
			if (random.nextBoolean()) {
				timeRatio = 0;
			} else if (random.nextBoolean()) {
				timeRatio = BLACK_STUFF;
			}
		}
		if (timeRatio == 2 && random.nextBoolean()) {
			timeRatio = BLACK_STUFF;
		}
		if (timeRatio > 2) {
			timeRatio = BLACK_STUFF;
		}
	}

	/** One tick of ageing: only while not empty and with no treetap in. */
	public void tick() {
		if (isEmpty() || hasTreetap()) {
			return;
		}
		age++;
		if (type == BEER && timeRatio < BLACK_STUFF && age >= beerStepAge(timeRatio)) {
			age = 0;
			timeRatio++;
		}
	}

	/** The age at which a beer at this time ratio (0 to 4) moves one step up. */
	public static double beerStepAge(int timeRatio) {
		int x = timeRatio == 4 ? 6 : timeRatio;
		return BEER_STEP * Math.pow(3.0, x);
	}
}
