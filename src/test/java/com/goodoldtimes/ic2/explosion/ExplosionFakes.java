package com.goodoldtimes.ic2.explosion;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Fake worlds and random sources for the explosion rules. */
final class ExplosionFakes {
	private ExplosionFakes() {}

	/** A world of air with the blocks put in it, loaded everywhere unless a column is unloaded. */
	static final class FakeWorld implements ExplosionWorld {
		private final Map<String, Double> resistances = new HashMap<>();
		private final Set<String> whitelist = new HashSet<>();
		private final Set<String> unloadedColumns = new HashSet<>();
		long reads;
		int minReadY = Integer.MAX_VALUE;
		int maxReadY = Integer.MIN_VALUE;

		private static String key(int x, int y, int z) {
			return x + "," + y + "," + z;
		}

		FakeWorld block(int x, int y, int z, double resistance) {
			resistances.put(key(x, y, z), resistance);
			return this;
		}

		FakeWorld whitelist(int x, int y, int z) {
			whitelist.add(key(x, y, z));
			return this;
		}

		FakeWorld unload(int x, int z) {
			unloadedColumns.add(x + "," + z);
			return this;
		}

		@Override
		public double resistance(int x, int y, int z) {
			reads++;
			minReadY = Math.min(minReadY, y);
			maxReadY = Math.max(maxReadY, y);
			return resistances.getOrDefault(key(x, y, z), -1.0);
		}

		@Override
		public boolean whitelisted(int x, int y, int z) {
			return whitelist.contains(key(x, y, z));
		}

		@Override
		public boolean loaded(int x, int y, int z) {
			return !unloadedColumns.contains(x + "," + z);
		}

		@Override
		public int minY() {
			return -64;
		}

		@Override
		public int maxY() {
			return 319;
		}
	}

	/** A seeded random source that counts the doubles drawn. */
	static final class CountingRandom extends Random {
		int doubles;

		CountingRandom(long seed) {
			super(seed);
		}

		@Override
		public double nextDouble() {
			doubles++;
			return super.nextDouble();
		}
	}
}
