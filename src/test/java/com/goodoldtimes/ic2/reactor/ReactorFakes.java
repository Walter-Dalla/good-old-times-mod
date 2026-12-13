package com.goodoldtimes.ic2.reactor;

import java.util.Random;

/** Reactor layouts drawn as text, one string per row. */
final class ReactorFakes {
	private ReactorFakes() {
	}

	/**
	 * U uranium cell, C coolant cell, P plating, D heat disperser, I depleted isotope cell,
	 * R re-enriched cell, N near-depleted cell, i ice, W water bucket, L lava bucket,
	 * B empty bucket, '.' empty.
	 */
	static ReactorPart part(char c) {
		return switch (c) {
			case 'U' -> ReactorPart.URANIUM_CELL;
			case 'C' -> ReactorPart.COOLANT_CELL;
			case 'P' -> ReactorPart.REACTOR_PLATING;
			case 'D' -> ReactorPart.HEAT_DISPERSER;
			case 'I' -> ReactorPart.DEPLETED_ISOTOPE_CELL;
			case 'R' -> ReactorPart.RE_ENRICHED_URANIUM_CELL;
			case 'N' -> ReactorPart.NEAR_DEPLETED_URANIUM_CELL;
			case 'i' -> ReactorPart.ICE;
			case 'W' -> ReactorPart.WATER_BUCKET;
			case 'L' -> ReactorPart.LAVA_BUCKET;
			case 'B' -> ReactorPart.EMPTY_BUCKET;
			case '.' -> null;
			default -> throw new IllegalArgumentException("part " + c);
		};
	}

	/** A reactor of full size with the given seed and layout. */
	static ReactorRule reactor(long seed, String... rows) {
		ReactorRule rule = new ReactorRule(new Random(seed));
		for (int y = 0; y < rows.length; y++) {
			for (int x = 0; x < rows[y].length(); x++) {
				ReactorPart part = part(rows[y].charAt(x));
				if (part != null) {
					rule.grid().set(x, y, ReactorGrid.Cell.of(part));
				}
			}
		}
		return rule;
	}

	/** A random source whose float rolls are the given values, in order; it counts them. */
	static final class Rolls extends Random {
		private final float[] floats;
		int used;

		Rolls(float... floats) {
			this.floats = floats;
		}

		@Override
		public float nextFloat() {
			return floats[used++];
		}
	}

	static int damage(ReactorRule rule, int x, int y) {
		return rule.grid().get(x, y).damage();
	}
}
