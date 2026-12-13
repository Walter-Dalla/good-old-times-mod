package com.goodoldtimes.ic2.crop;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;

/** Fakes of the world for the crop rule tests. */
final class CropFakes {
	private CropFakes() {
	}

	/** A site whose every reading is a field. Blocks under the stick default to air. */
	static final class Site implements CropSite {
		int light = 15;
		boolean sky = true;
		Set<Biome> biome = EnumSet.noneOf(Biome.class);
		int moisture;
		int y = 64;
		/** Closed spots by "dx,dz"; the stick itself is always closed. */
		Set<String> closed = new java.util.HashSet<>(Set.of("0,0"));
		Map<Integer, String> below = new HashMap<>();
		boolean powered;
		Map<Side, CropState> neighbours = new EnumMap<>(Side.class);
		Map<Side, String> at = new EnumMap<>(Side.class);
		Map<Side, String> under = new EnumMap<>(Side.class);
		Set<Side> overgrown = EnumSet.noneOf(Side.class);

		@Override
		public int lightLevel() {
			return light;
		}

		@Override
		public boolean skyAbove() {
			return sky;
		}

		@Override
		public Set<Biome> biome() {
			return biome;
		}

		@Override
		public int farmlandMoisture() {
			return moisture;
		}

		@Override
		public int y() {
			return y;
		}

		@Override
		public boolean closedAt(int dx, int dz) {
			return closed.contains(dx + "," + dz);
		}

		@Override
		public String blockBelow(int depth) {
			return below.getOrDefault(depth, AIR);
		}

		@Override
		public boolean powered() {
			return powered;
		}

		@Override
		public CropState neighbour(Side side) {
			return neighbours.get(side);
		}

		@Override
		public String blockAt(Side side) {
			return at.getOrDefault(side, AIR);
		}

		@Override
		public String blockUnder(Side side) {
			return under.getOrDefault(side, "minecraft:stone");
		}

		@Override
		public void overgrow(Side side) {
			overgrown.add(side);
		}
	}

	/** Something walking through or clicking the plant. */
	static final class Walker implements CropSite.Walker {
		boolean living = true;
		boolean falling;
		boolean sprinting;
		boolean player;
		boolean sneaking;
		int poisonTicks;
		float hurt;

		@Override
		public boolean living() {
			return living;
		}

		@Override
		public boolean falling() {
			return falling;
		}

		@Override
		public boolean sprinting() {
			return sprinting;
		}

		@Override
		public boolean player() {
			return player;
		}

		@Override
		public boolean sneaking() {
			return sneaking;
		}

		@Override
		public void poison(int ticks) {
			poisonTicks = ticks;
		}

		@Override
		public void hurt(float amount) {
			hurt += amount;
		}
	}

	/**
	 * A random source that answers queued values in order: {@code nextInt} and {@code nextBoolean}
	 * take an int (a boolean is 1 or 0), {@code nextFloat} a float. Running out fails the test.
	 */
	static final class Rolls implements RandomGenerator {
		private final Deque<Number> values = new ArrayDeque<>();

		Rolls(Number... queued) {
			for (Number n : queued) {
				values.add(n);
			}
		}

		boolean used() {
			return values.isEmpty();
		}

		@Override
		public int nextInt(int bound) {
			int v = values.removeFirst().intValue();
			if (v < 0 || v >= bound) {
				throw new IllegalStateException("roll " + v + " outside 0.." + (bound - 1));
			}
			return v;
		}

		@Override
		public float nextFloat() {
			return values.removeFirst().floatValue();
		}

		@Override
		public boolean nextBoolean() {
			return values.removeFirst().intValue() != 0;
		}

		@Override
		public long nextLong() {
			throw new UnsupportedOperationException("not used by the crop rules");
		}
	}

	/** A plant of that species with the three stats. */
	static CropState plant(CropCard card, int size, int growth, int gain, int resistance) {
		CropState state = new CropState();
		state.species = card.id();
		state.size = size;
		state.growth = growth;
		state.gain = gain;
		state.resistance = resistance;
		return state;
	}
}
