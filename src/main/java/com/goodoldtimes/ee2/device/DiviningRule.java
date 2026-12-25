package com.goodoldtimes.ee2.device;

/**
 * The numbers of the divining rods and what a reading tells ({@code docs/modpack/equivalent-exchange-2-dispositivos.md},
 * Varas de adivinhação). Pure: no game class.
 */
public final class DiviningRule {
	/** The kinds of rod, from the one with the longest wait to the one that tells most. */
	public static final int LOW = 0;
	public static final int MEDIUM = 1;
	public static final int HIGH = 2;

	private static final int[] DEPTH = {3, 16, 64};
	private static final int[] COST = {2, 4, 8};
	private static final int COOLDOWN = 60;

	private DiviningRule() {
	}

	/** How many blocks inside the clicked face the rod reads. */
	public static int depth(int range) {
		return DEPTH[range];
	}

	/** The fuel a reading takes, paid or not. */
	public static int cost(int range) {
		return COST[range];
	}

	/** Ticks until the rod reads again. */
	public static int cooldown(int kind) {
		return COOLDOWN / (kind + 1);
	}

	/** The range after {@code range}: a rod has as many as its kind plus one. */
	public static int nextRange(int kind, int range) {
		return range >= kind ? 0 : range + 1;
	}

	/** The values met so far. */
	public static final class Reading {
		private float sum;
		private int count;
		private int best;
		private int beaten;
		private int second;
		private int beatenSecond;
		private int third;

		/**
		 * Adds the value of one block. As in the original, second and third are bests that were beaten later on: a value
		 * below the best of its time is never one of them.
		 */
		public void add(int value) {
			if (value <= 0) {
				return;
			}
			if (value > best) {
				beaten = best;
				best = value;
			}
			if (beaten > second) {
				beatenSecond = second;
				second = beaten;
			}
			if (beatenSecond > third) {
				third = beatenSecond;
			}
			sum += value;
			count++;
		}

		/** The average as the original writes it: rounded down, with its ".0"; "NaN" when nothing had a value. */
		public String average() {
			return String.valueOf(Math.floor(sum / count));
		}

		public int best() {
			return best;
		}

		public int second() {
			return second;
		}

		public int third() {
			return third;
		}
	}
}
