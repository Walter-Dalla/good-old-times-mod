package com.goodoldtimes.wirelessredstone.ether;

import java.util.random.RandomGenerator;

/**
 * The redstone ether pulse, with no game class: when it is thrown or goes off, and how many bolts it
 * lets out. The spec is the section "REP" of {@code docs/modpack/wireless-redstone.md}.
 */
public final class RepRule {
	/** How many fit in a stack. */
	public static final int STACK = 16;
	/** Ticks between two throws. */
	public static final int THROW_DELAY = 40;
	/** No bolt is added once there are more than this. */
	public static final int BOLT_LIMIT = 50;
	/** Bolts at each living creature. */
	public static final int BOLTS_PER_CREATURE = 2;
	/** Bolts at random places, at most. */
	public static final int STRAY_BOLTS = 16;
	/** How far creatures and random places are from the pulse, in blocks. */
	public static final double RANGE = 10.0;

	/** What using the item does. */
	public enum Use {
		/** The one in the air goes off; nothing is spent. */
		DETONATE,
		THROW,
		NOTHING
	}

	/**
	 * What a pulse hits.
	 *
	 * @param creatures how many of the creatures in range are hit, by two bolts each
	 * @param nodes     how many of the wireless blocks in range are hit, by one bolt each
	 * @param strays    bolts at random places
	 */
	public record Volley(int creatures, int nodes, int strays) {
		public int bolts() {
			return creatures * BOLTS_PER_CREATURE + nodes + strays;
		}
	}

	private RepRule() {
	}

	/**
	 * What using the item does.
	 *
	 * @param inTheAir   whether a pulse the player threw is still flying
	 * @param ticksToGo  what is left of {@link #THROW_DELAY} since the last throw
	 */
	public static Use use(boolean inTheAir, int ticksToGo) {
		if (inTheAir) {
			return Use.DETONATE;
		}
		return ticksToGo <= 0 ? Use.THROW : Use.NOTHING;
	}

	/** Whether a creature at this distance, squared, is hit; at 10 blocks sharp it still is, a block is not ({@link JamRule#isInRange}). */
	public static boolean reachesCreature(double distanceSquared) {
		return distanceSquared <= RANGE * RANGE;
	}

	/** Shares the bolts out: the creatures first, the one who threw it included, then the blocks, then random places. */
	public static Volley volley(int creaturesInRange, int nodesInRange) {
		int bolts = 0;
		int creatures = 0;
		while (creatures < creaturesInRange && bolts <= BOLT_LIMIT) {
			creatures++;
			bolts += BOLTS_PER_CREATURE;
		}
		int nodes = 0;
		while (nodes < nodesInRange && bolts <= BOLT_LIMIT) {
			nodes++;
			bolts++;
		}
		int strays = 0;
		while (strays < STRAY_BOLTS && bolts <= BOLT_LIMIT) {
			strays++;
			bolts++;
		}
		return new Volley(creatures, nodes, strays);
	}

	/** One coordinate of a random place, from the pulse. */
	public static double stray(RandomGenerator random) {
		return RANGE * 2.0 * random.nextFloat() - RANGE;
	}
}
