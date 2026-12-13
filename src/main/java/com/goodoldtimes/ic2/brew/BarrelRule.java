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

	/** Ticks a rum of this many litres needs to be finished. */
	public static int rumTimeNeeded(int amount) {
		return (int) (1200 * amount * Math.pow(0.95, amount - 1));
	}

	/** A barrel placed from a barrel item holding this value. */
	public static BarrelRule placed(Booze booze) {
		BarrelRule barrel = new BarrelRule();
		barrel.type = booze.type();
		if (barrel.type > EMPTY) {
			barrel.amount = booze.amount();
		}
		if (barrel.type == BEER) {
			barrel.detailed = false;
			barrel.hopsRatio = booze.hopsRatio();
			barrel.solidRatio = booze.solidRatio();
			barrel.timeRatio = booze.timeRatio();
		}
		if (barrel.type == RUM) {
			barrel.detailed = true;
			barrel.age = rumTimeNeeded(barrel.amount) * booze.rumProgress() / 100;
		}
		return barrel;
	}

	/**
	 * Draws one mug: the value of the barrel before drawing, or {@code null} when nothing could be
	 * drawn. The treetap face check belongs to the caller.
	 */
	public Booze drawMug() {
		Booze value = Booze.of(this);
		return drain(1) ? value : null;
	}

	/**
	 * Takes litres out. Fails on an empty barrel or one holding less. The first draw fixes the
	 * recipe; rum redoes its age by the integer progress; at zero the barrel is reset.
	 */
	public boolean drain(int litres) {
		if (isEmpty() || litres > amount) {
			return false;
		}
		enforceUndetailed();
		if (type == RUM) {
			int progress = age * 100 / rumTimeNeeded(amount);
			amount -= litres;
			age = progress / 100 * rumTimeNeeded(amount);
		} else {
			amount -= litres;
		}
		if (amount <= 0) {
			if (type == BEER) {
				hops = 0;
				wheat = 0;
				hopsRatio = 0;
				solidRatio = 0;
				timeRatio = 0;
			}
			type = EMPTY;
			detailed = true;
			amount = 0;
		}
		return true;
	}

	/** Rum progress in percent, at most 100; 0 for an empty barrel. */
	public int rumProgress() {
		if (amount <= 0) {
			return 0;
		}
		int progress = age * 100 / rumTimeNeeded(amount);
		return Math.min(progress, 100);
	}

	/** Turns the counts of a detailed beer into its ratios; a barrel is detailed until then. */
	public void enforceUndetailed() {
		if (!detailed) {
			return;
		}
		detailed = false;
		if (type != BEER) {
			return;
		}
		float hopsPerWheat = wheat > 0 ? (float) hops / wheat : 10.0f;
		if (hops <= 0 && wheat <= 0) {
			hopsPerWheat = 0.0f;
		}
		float solid = amount > 0 ? (float) (hops + wheat) / amount : 10.0f;

		if (hopsPerWheat <= 0.25f) {
			hopsRatio = 0;
		}
		if (hopsPerWheat > 0.25f && hopsPerWheat <= 0.33333334f) {
			hopsRatio = 1;
		}
		if (hopsPerWheat > 0.33333334f && hopsPerWheat <= 0.5f) {
			hopsRatio = 2;
		}
		if (hopsPerWheat > 0.5f && hopsPerWheat < 2.0f) {
			hopsRatio = 3;
		}
		if (hopsPerWheat >= 2.0f && hopsPerWheat < 3.0f) {
			hopsRatio = 4;
		}
		if (hopsPerWheat >= 3.0f && hopsPerWheat < 4.0f) {
			hopsRatio = 5;
		}
		if (hopsPerWheat >= 4.0f && hopsPerWheat < 5.0f) {
			hopsRatio = 6;
		}
		if (hopsPerWheat >= 5.0f) {
			timeRatio = BLACK_STUFF;
		}

		// The first band can never match in 1.95b, so a beer below 0.4167 stays at ratio 0; kept.
		if (solid <= 0.41666666f && solid > 0.41666666f && solid <= 0.5f) {
			solidRatio = 1;
		}
		if (solid > 0.5f && solid < 1.0f) {
			solidRatio = 2;
		}
		if (solid == 1.0f) {
			solidRatio = 3;
		}
		if (solid > 1.0f && solid < 2.0f) {
			solidRatio = 4;
		}
		if (solid >= 2.0f && solid < 2.4f) {
			solidRatio = 5;
		}
		if (solid >= 2.4f && solid < 4.0f) {
			solidRatio = 6;
		}
		if (solid >= 4.0f) {
			timeRatio = BLACK_STUFF;
		}
	}
}
