package com.goodoldtimes.ic2.item;

/**
 * The electric armour's numbers and the rubber boots' fall rule, with numbers in and out: the
 * part of a hit each piece holds, the limit its charge allows, the EU it spends and the armour
 * points it shows. Spec: {@code docs/modpack/industrialcraft-2-armaduras.md}.
 */
public final class ArmorRule {
	/** Armour points the bar shows for a share of 1. */
	public static final int DISPLAY_SCALE = 20;
	/** A fall hit below this is held whole by the rubber boots. */
	public static final double RUBBER_BOOTS_FULL_BELOW = 8.0;
	/** Part of a fall hit of {@link #RUBBER_BOOTS_FULL_BELOW} or more the rubber boots hold. */
	public static final double RUBBER_BOOTS_LARGE_FALL = 0.875;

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

	/** Most damage points a piece can hold with this charge; 0 when the piece spends no EU. */
	public static int limit(int charge, int euPerDamage) {
		return euPerDamage > 0 ? Math.max(0, charge) / euPerDamage : 0;
	}

	/** Damage points one piece holds of a hit, alone. */
	public static double absorbed(double hit, double share, int limit) {
		if (hit <= 0 || share <= 0) {
			return 0;
		}
		return Math.min(hit * share, limit);
	}

	/**
	 * Damage points each worn piece holds of one hit. When the shares add up to more than 1 each
	 * is divided by their sum, so the suit never holds more than the hit.
	 *
	 * @param shares one per worn piece, {@link #share}
	 * @param limits one per worn piece, {@link #limit}
	 */
	public static double[] absorbedAll(double hit, double[] shares, int[] limits) {
		if (shares.length != limits.length) {
			throw new IllegalArgumentException("one limit per share");
		}
		double sum = 0;
		for (double share : shares) {
			sum += Math.max(0, share);
		}
		double scale = sum > 1 ? 1 / sum : 1;
		double[] out = new double[shares.length];
		for (int i = 0; i < shares.length; i++) {
			out[i] = absorbed(hit, Math.max(0, shares[i]) * scale, limits[i]);
		}
		return out;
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
