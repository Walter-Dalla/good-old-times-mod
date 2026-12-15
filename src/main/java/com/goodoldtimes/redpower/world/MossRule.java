package com.goodoldtimes.redpower.world;

/**
 * The random ticks RedPower 2.0pr5b2 gives to three blocks of the game, as rules over an abstract
 * world and dice: no Minecraft class, so the unit tests drive them with a map and scripted rolls.
 * Mossy cobblestone and mossy stone bricks spread moss to their wet neighbours under a roof
 * ({@link #spread}); plain stone bricks crack between lava and water ({@link #cracks}).
 */
public final class MossRule {
	/** A conversion happens on a 0 of a draw of this many values. */
	public static final int DRAW = 2;

	/** North, south, west, east: the order the neighbours are looked at. */
	private static final int[][] HORIZONTAL = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};

	/** What moss may grow on. */
	public enum Kind {
		COBBLE,
		/** Plain stone bricks only: not mossy, cracked nor chiseled. */
		STONE_BRICK,
		OTHER
	}

	/** The world the rules read and write; implemented over the level by the tweak, by a map in the test. */
	public interface World {
		Kind kind(int x, int y, int z);

		boolean isAir(int x, int y, int z);

		boolean seesSky(int x, int y, int z);

		/** Water, still or flowing. */
		boolean isWater(int x, int y, int z);

		/** Lava, still or flowing. */
		boolean isLava(int x, int y, int z);

		/** Turns the cobblestone or stone brick there into its mossy block. */
		void setMossy(int x, int y, int z, Kind kind);
	}

	/** The rolls. */
	public interface Dice {
		int nextInt(int bound);
	}

	private MossRule() {
	}

	/**
	 * One random tick of the mossy block at {@code (x, y, z)}. A neighbour with air above it that
	 * sees the sky ends the whole tick: the ones after it are not looked at.
	 */
	public static void spread(World world, Dice dice, int x, int y, int z) {
		if (!world.isAir(x, y + 1, z) || world.seesSky(x, y + 1, z)) {
			return;
		}
		for (int[] side : HORIZONTAL) {
			int nx = x + side[0];
			int nz = z + side[1];
			Kind kind = world.kind(nx, y, nz);
			if (kind == Kind.OTHER || !world.isAir(nx, y + 1, nz)) {
				continue;
			}
			if (world.seesSky(nx, y + 1, nz)) {
				return;
			}
			if (isWet(world, nx, y, nz) && dice.nextInt(DRAW) == 0) {
				world.setMossy(nx, y, nz, kind);
			}
		}
	}

	/**
	 * Whether the plain stone brick at {@code (x, y, z)} cracks on this random tick: lava and water
	 * both among its six neighbours, then the draw (made only then).
	 */
	public static boolean cracks(World world, Dice dice, int x, int y, int z) {
		boolean lava = world.isLava(x, y - 1, z) || world.isLava(x, y + 1, z);
		boolean water = world.isWater(x, y - 1, z) || world.isWater(x, y + 1, z);
		for (int[] side : HORIZONTAL) {
			lava |= world.isLava(x + side[0], y, z + side[1]);
			water |= world.isWater(x + side[0], y, z + side[1]);
		}
		return lava && water && dice.nextInt(DRAW) == 0;
	}

	private static boolean isWet(World world, int x, int y, int z) {
		for (int[] side : HORIZONTAL) {
			if (world.isWater(x + side[0], y, z + side[1])) {
				return true;
			}
		}
		return false;
	}
}
