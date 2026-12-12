package com.goodoldtimes.buildcraft.world;

/**
 * The oil of BuildCraft Energy 3.1.5's world generation, as a rule over an abstract world and dice:
 * no Minecraft class, so the unit tests drive it with a map and scripted rolls. Once per chunk, at
 * the chunk's corner {@code (x, z)}:
 * <ol>
 * <li>in a desert, a small surface pool on 3 % of the chunks, where the top block of a random
 * column is sand above {@value #DESERT_POOL_MIN_Y};</li>
 * <li>everywhere, a medium deposit on {@value #MEDIUM_CHANCE} of the chunks or a large one on
 * {@value #LARGE_CHANCE}: a sphere of oil underground, a column of oil from it up to the surface, a
 * pool around the column at the surface and a spout of oil standing above it.</li>
 * </ol>
 * The statements and the rolls follow the original in order; a roll the original made
 * unconditionally is made unconditionally here. Adaptations: the walks down start at the column's
 * top instead of y 128, the spout is not capped at y 128, and the large pool's radius is capped at
 * {@value #MAX_POOL_RADIUS} (the generation step writes only one chunk around its own).
 */
public final class OilDeposit {
	/** Chance a desert chunk is tried for a surface pool: a float above this. */
	public static final float DESERT_POOL_ROLL = 0.97F;
	/** A desert pool sits only on sand strictly above this height. */
	public static final int DESERT_POOL_MIN_Y = 65;
	/** Radius of the desert surface pool. */
	public static final int DESERT_POOL_RADIUS = 3;
	/** A double at or below this makes a medium deposit. */
	public static final double MEDIUM_CHANCE = 0.0015;
	/** A double at or below this makes a large deposit (it wins over a medium one). */
	public static final double LARGE_CHANCE = 0.00005;
	/** Lowest centre height of a deposit's sphere; up to 9 more. */
	public static final int SPHERE_BASE_Y = 20;
	/** The large surface pool's radius never goes above this. */
	public static final int MAX_POOL_RADIUS = 16;
	/** Height of the spout of oil above the surface: large deposit. */
	public static final int LARGE_SPOUT = 30;
	/** Height of the spout of oil above the surface: medium deposit. */
	public static final int MEDIUM_SPOUT = 4;

	/** The world the rule reads and writes; implemented over the level by the feature, by a map in the test. */
	public interface World {
		boolean isAir(int x, int y, int z);

		/** Oil, still or flowing. */
		boolean isOil(int x, int y, int z);

		/** Water, still or flowing. */
		boolean isWater(int x, int y, int z);

		boolean isSand(int x, int y, int z);

		/** Leaves, logs, grass block: skipped when looking for the surface. */
		boolean isCanopy(int x, int y, int z);

		/** y of the highest block that is not air. */
		int top(int x, int z);

		/** Puts an oil source there. */
		void setOil(int x, int y, int z);

		void setAir(int x, int y, int z);
	}

	/** The rolls. */
	public interface Dice {
		float nextFloat();

		double nextDouble();

		int nextInt(int bound);
	}

	private OilDeposit() {
	}

	/** The oil of the chunk whose corner is {@code (x, z)}; {@code desert} = the biome there is the desert. */
	public static void populate(World world, Dice dice, int x, int z, boolean desert) {
		if (desert && dice.nextFloat() > DESERT_POOL_ROLL) {
			int i = x + dice.nextInt(10) + 2;
			int k = z + dice.nextInt(10) + 2;
			for (int j = world.top(i, k); j > DESERT_POOL_MIN_Y; j--) {
				if (!world.isAir(i, j, k)) {
					if (world.isSand(i, j, k)) {
						surfacePool(world, dice, i, j, k, DESERT_POOL_RADIUS);
					}
					break;
				}
			}
		}

		boolean medium = dice.nextDouble() <= MEDIUM_CHANCE;
		boolean large = dice.nextDouble() <= LARGE_CHANCE;
		if (!medium && !large) {
			return;
		}

		int cy = SPHERE_BASE_Y + dice.nextInt(10);
		int r = large ? 8 + dice.nextInt(9) : 4 + dice.nextInt(4);
		int r2 = r * r;
		for (int bx = -r; bx <= r; bx++) {
			for (int by = -r; by <= r; by++) {
				for (int bz = -r; bz <= r; bz++) {
					if (bx * bx + by * by + bz * bz <= r2) {
						world.setOil(x + bx, cy + by, z + bz);
					}
				}
			}
		}

		boolean started = false;
		for (int y = world.top(x, z); y >= cy; y--) {
			if (!started && !world.isAir(x, y, z) && !world.isCanopy(x, y, z)) {
				started = true;
				int radius = large ? Math.min(20 + dice.nextInt(20), MAX_POOL_RADIUS) : 5 + dice.nextInt(5);
				surfacePool(world, dice, x, y, z, radius);
				int spoutTop = y + (large ? LARGE_SPOUT : MEDIUM_SPOUT);
				for (int h = y + 1; h <= spoutTop; h++) {
					world.setOil(x, h, z);
				}
			} else if (started) {
				world.setOil(x, y, z);
			}
		}
	}

	/**
	 * A pool around {@code (x, y, z)}: the centre forced, then rings outward, each block on a chance
	 * that falls with the distance; last, every block of the area whose four neighbours below are oil
	 * (and itself below is not) is forced too, to fill the holes.
	 */
	static void surfacePool(World world, Dice dice, int x, int y, int z, int radius) {
		setOilWithChance(world, dice, 1.0F, x, y, z, true);
		for (int w = 1; w <= radius; w++) {
			float chance = (float) (radius - w + 4) / (radius + 4);
			for (int d = -w; d <= w; d++) {
				setOilWithChance(world, dice, chance, x + d, y, z + w, false);
				setOilWithChance(world, dice, chance, x + d, y, z - w, false);
				setOilWithChance(world, dice, chance, x + w, y, z + d, false);
				setOilWithChance(world, dice, chance, x - w, y, z + d, false);
			}
		}
		for (int dx = x - radius; dx <= x + radius; dx++) {
			for (int dz = z - radius; dz <= z + radius; dz++) {
				if (!world.isOil(dx, y - 1, dz)
						&& world.isOil(dx + 1, y - 1, dz)
						&& world.isOil(dx - 1, y - 1, dz)
						&& world.isOil(dx, y - 1, dz + 1)
						&& world.isOil(dx, y - 1, dz - 1)) {
					setOilWithChance(world, dice, 1.0F, dx, y, dz, true);
				}
			}
		}
	}

	/**
	 * One block of a pool. The roll is always made; the block counts when the roll passes and the
	 * block two below is not air, or when forced. It needs oil below it or beside its block below,
	 * unless forced. Then the block below becomes oil, and the block itself oil if it was water or
	 * oil, air otherwise.
	 */
	static void setOilWithChance(World world, Dice dice, float chance, int x, int y, int z, boolean force) {
		boolean roll = dice.nextFloat() <= chance;
		if (roll && !world.isAir(x, y - 2, z) || force) {
			boolean adjacentOil = false;
			for (int d = -1; d <= 1; d++) {
				if (world.isOil(x + d, y - 1, z) || world.isOil(x - d, y - 1, z) || world.isOil(x, y - 1, z + d)
						|| world.isOil(x, y - 1, z - d)) {
					adjacentOil = true;
				}
			}
			if (adjacentOil || force) {
				if (!world.isWater(x, y, z) && !world.isOil(x, y, z)) {
					world.setAir(x, y, z);
				} else {
					world.setOil(x, y, z);
				}
				world.setOil(x, y - 1, z);
			}
		}
	}
}
