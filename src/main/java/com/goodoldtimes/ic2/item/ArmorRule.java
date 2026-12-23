package com.goodoldtimes.ic2.item;

import java.util.Arrays;
import java.util.List;

/**
 * The electric armour's numbers and the rubber boots' fall rule, with numbers in and out: the
 * part of a hit each piece holds, the limit its charge allows, the EU it spends and the armour
 * points it shows; and {@link #apply}, the armour step the worn pieces go through together. Spec:
 * {@code docs/modpack/industrialcraft-2-armaduras.md}.
 */
public final class ArmorRule {
	/** Armour points the bar shows for a share of 1. */
	public static final int DISPLAY_SCALE = 20;
	/** A fall hit below this is held whole by the rubber boots. */
	public static final double RUBBER_BOOTS_FULL_BELOW = 8.0;
	/** Part of a fall hit of {@link #RUBBER_BOOTS_FULL_BELOW} or more the rubber boots hold. */
	public static final double RUBBER_BOOTS_LARGE_FALL = 0.875;

	/** The armour step counts a hit in this many parts of a damage point. */
	public static final int SCALE = 25;

	/** The four armour slots and the part of a hit each holds at ratio 1. */
	public enum Slot {
		HELMET(0.15),
		CHESTPLATE(0.40),
		LEGGINGS(0.30),
		BOOTS(0.15);

		private final double fraction;

		Slot(double fraction) {
			this.fraction = fraction;
		}

		public double fraction() {
			return fraction;
		}
	}

	private ArmorRule() {
	}

	/** Part of a hit a piece holds: the slot's fraction times the piece's ratio. */
	public static double share(Slot slot, double ratio) {
		return slot.fraction() * ratio;
	}

	/**
	 * The {@link Piece#max} of an electric piece with this charge; 0 when the piece spends no EU. The step
	 * compares it against the hit times {@link #SCALE}, so the piece holds at most limit / 25 damage points.
	 */
	public static int limit(int charge, int euPerDamage) {
		return euPerDamage > 0 ? Math.max(0, charge) / euPerDamage : 0;
	}

	/**
	 * A worn piece in the armour step.
	 *
	 * @param priority pieces of a higher priority take their part first, the others share what is left
	 * @param ratio    part of the hit it holds, before the limit
	 * @param max      most it holds, in {@link #SCALE}ths of a damage point
	 */
	public record Piece(int priority, double ratio, int max) {
	}

	/**
	 * What the armour step did with a hit; the arrays follow the order of the list of pieces.
	 *
	 * @param left     damage points no piece held, with their fraction; never below 0, although the original's
	 *                 sharing can hold a little more than the hit once a piece has reached its limit
	 * @param absorbed damage points each piece held
	 * @param wear     damage each piece takes for it, {@link ArmorRule#wear}
	 */
	public record Result(double left, double[] absorbed, int[] wear) {
	}

	/**
	 * The armour step of the pack's Forge on one hit. The pieces go by priority, higher first, and each
	 * priority level holds its part of what the levels before it left. Within a level, ratios that add up
	 * to more than 1 are divided by their sum, and no piece holds more than its {@code max}, compared
	 * against the hit times {@link #SCALE}.
	 */
	public static Result apply(double hit, List<Piece> pieces) {
		int count = pieces.size();
		Integer[] order = new Integer[count];
		Arrays.setAll(order, i -> i);
		Arrays.sort(order, (a, b) -> compare(pieces.get(a), pieces.get(b)));
		Piece[] sorted = new Piece[count];
		Arrays.setAll(sorted, i -> pieces.get(order[i]));

		double scaled = hit * SCALE;
		double[] ratios = settle(scaled, sorted);
		double[] absorbed = new double[count];
		int[] wear = new int[count];
		for (int first = 0; first < count;) {
			int end = levelEnd(sorted, first);
			double level = 0;
			for (int i = first; i < end; i++) {
				level += ratios[i];
				absorbed[order[i]] = Math.max(0, scaled * ratios[i] / SCALE);
				wear[order[i]] = wear(absorbed[order[i]]);
			}
			scaled -= scaled * level;
			first = end;
		}
		return new Result(Math.max(0, scaled / SCALE), absorbed, wear);
	}

	/**
	 * Higher priority first; within one, the piece the smallest hit brings to its limit first. Limits less
	 * than 1 apart on that measure count as equal, as in the original.
	 */
	private static int compare(Piece a, Piece b) {
		return a.priority() != b.priority() ? Integer.compare(b.priority(), a.priority()) : (int) (reach(a) - reach(b));
	}

	private static double reach(Piece piece) {
		return piece.ratio() == 0 ? 0 : piece.max() * 100.0 / piece.ratio();
	}

	/** Index after the last piece of the priority level that has the piece {@code from}. */
	private static int levelEnd(Piece[] sorted, int from) {
		int end = from + 1;
		while (end < sorted.length && sorted[end].priority() == sorted[from].priority()) {
			end++;
		}
		return end;
	}

	/** The part of what reaches its level each piece holds in the end; 0 below a level that used the hit up. */
	private static double[] settle(double scaled, Piece[] sorted) {
		double[] ratios = new double[sorted.length];
		double reaching = scaled;
		int first = 0;
		while (first < sorted.length && (first == 0 || reaching > 0)) {
			int end = levelEnd(sorted, first);
			int next = first; // the level's pieces before this one have their final ratio
			double sum = 0; // final ratios up to next, plus the own ratios of the rest
			boolean split = false;
			while (next < end && !split) {
				for (int i = next; i < end; i++) {
					ratios[i] = sorted[i].ratio();
					sum += ratios[i];
				}
				if (sum <= 1) {
					for (int i = next; i < end; i++) {
						sum -= ratios[i];
						ratios[i] = capped(ratios[i], reaching, sorted[i]);
						sum += ratios[i];
					}
					next = end;
				} else {
					int start = next;
					boolean limited = false;
					while (next < end && !limited) {
						ratios[next] /= sum;
						limited = ratios[next] * reaching > sorted[next].max();
						ratios[next] = capped(ratios[next], reaching, sorted[next]);
						next++;
					}
					if (limited) {
						// What the limited piece gives up goes back to the pieces after it.
						sum = 0;
						for (int i = first; i < next; i++) {
							sum += ratios[i];
						}
						// The original's quirk: with a lower level to come, a limited piece after one that
						// was not closes the level there, and the rest of it shares what is left.
						split = end < sorted.length && next - start > 1;
					}
				}
			}
			reaching -= reaching * sum;
			first = next;
		}
		return ratios;
	}

	/** The ratio, cut to the piece's limit when its part of {@code reaching} passes it. */
	private static double capped(double ratio, double reaching, Piece piece) {
		return ratio * reaching > piece.max() ? piece.max() / reaching : ratio;
	}

	/** A piece of common armour in the armour step: its points / 25 of the hit, up to its durability left + 1. */
	public static Piece common(double points, int durabilityLeft) {
		return new Piece(0, points / SCALE, durabilityLeft == Integer.MAX_VALUE ? durabilityLeft : durabilityLeft + 1);
	}

	/** Damage a piece takes for what it held: the whole part, at least 1 when it held anything. */
	public static int wear(double absorbed) {
		if (absorbed <= 0) {
			return 0;
		}
		return Math.max(1, (int) absorbed);
	}

	/** EU an electric piece spends for what it held. */
	public static int energy(double absorbed, int euPerDamage) {
		return wear(absorbed) * euPerDamage;
	}

	/** Armour points a piece shows: round(20 x share). */
	public static int display(double share) {
		return (int) Math.round(DISPLAY_SCALE * share);
	}

	/** Part of a fall hit the rubber boots hold, with no limit. */
	public static double rubberBootsShare(double fallHit) {
		return fallHit < RUBBER_BOOTS_FULL_BELOW ? 1.0 : RUBBER_BOOTS_LARGE_FALL;
	}

	/** Durability the rubber boots lose for a fall they held part of. */
	public static int rubberBootsWear(double absorbed) {
		int damage = wear(absorbed);
		return damage == 0 ? 0 : (damage + 1) / 2;
	}
}
