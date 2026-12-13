package com.goodoldtimes.ic2.crop;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Crossing on an empty double stick: neighbour plants join as parents and a new plant is drawn among
 * every registered species, weighted by how close each is to the parents.
 */
public final class CrossingRule {
	/** Ratio of a species to itself. */
	public static final int SAME_SPECIES = 500;

	private CrossingRule() {
	}

	/**
	 * One try, 1 crop tick in 3. With two or more parents the stick gets a plant of size 1 and becomes
	 * a single stick again.
	 *
	 * @param crop an empty double stick
	 * @return whether a plant was made
	 */
	public static boolean attempt(CropState crop, CropSite site, RandomGenerator random) {
		if (random.nextInt(3) != 0) {
			return false;
		}
		List<CropState> parents = new ArrayList<>();
		for (CropSite.Side side : CropSite.Side.values()) {
			CropState neighbour = site.neighbour(side);
			if (neighbour != null && joins(crop, site, neighbour, random)) {
				parents.add(neighbour);
			}
		}
		if (parents.size() < 2) {
			return false;
		}
		List<CropCard> species = CropSpecies.all();
		int[] ratios = new int[species.size()];
		int total = 0;
		for (int i = 1; i < species.size(); i++) {
			CropCard candidate = species.get(i);
			if (candidate.canGrow(crop, site)) {
				for (CropState parent : parents) {
					ratios[i] += ratio(candidate, parent.card());
				}
			}
			total += ratios[i];
		}
		int roll = random.nextInt(total);
		int child = 0;
		for (int i = 0; i < ratios.length; i++) {
			if (ratios[i] > 0 && ratios[i] > roll) {
				child = i;
				break;
			}
			roll -= ratios[i];
		}

		crop.upgraded = false;
		crop.species = child;
		crop.dirty = true;
		crop.size = 1;
		int count = parents.size();
		int growth = 0;
		int gain = 0;
		int resistance = 0;
		for (CropState parent : parents) {
			growth += parent.growth;
			gain += parent.gain;
			resistance += parent.resistance;
		}
		crop.growth = mutate(growth / count, count, random);
		crop.gain = mutate(gain / count, count, random);
		crop.resistance = mutate(resistance / count, count, random);
		return true;
	}

	/**
	 * Whether a neighbour plant joins as a parent: a plant (not the weed) of a species that could
	 * grow on this stick and is big enough to cross, then a draw of 0 to 19 not above its chance (4, +1
	 * from growth 16, +1 from growth 30, and from resistance 28 on, 27 - resistance more).
	 */
	public static boolean joins(CropState crop, CropSite site, CropState neighbour, RandomGenerator random) {
		if (neighbour.species <= 0) {
			return false;
		}
		CropCard card = neighbour.card();
		if (!card.canGrow(crop, site) || !card.canCross(neighbour)) {
			return false;
		}
		int base = 4;
		if (neighbour.growth >= 16) {
			base++;
		}
		if (neighbour.growth >= 30) {
			base++;
		}
		if (neighbour.resistance >= 28) {
			base += 27 - neighbour.resistance;
		}
		return base >= random.nextInt(20);
	}

	/**
	 * Weight of species {@code a} for a parent of species {@code b}. Per stat, by the difference: 0
	 * gives +3, 1 gives +1, 2 gives 0, 3 or more gives +2 (the original's cases fall into each other).
	 * +5 per shared attribute, ignoring case. A parent two or more tiers below loses 2 per tier of
	 * difference; a parent more than 3 tiers above loses the difference. Never below 0.
	 */
	public static int ratio(CropCard a, CropCard b) {
		if (a == b) {
			return SAME_SPECIES;
		}
		int value = 0;
		for (int i = 0; i < 5; i++) {
			int difference = Math.abs(a.stat(i) - b.stat(i));
			value += switch (difference) {
				case 0 -> 3;
				case 1 -> 1;
				case 2 -> 0;
				default -> 2;
			};
		}
		for (String attributeA : a.attributes()) {
			for (String attributeB : b.attributes()) {
				if (attributeA.equalsIgnoreCase(attributeB)) {
					value += 5;
				}
			}
		}
		if (b.tier() < a.tier() - 1) {
			value -= 2 * (a.tier() - b.tier());
		}
		if (b.tier() - 3 > a.tier()) {
			value -= b.tier() - a.tier();
		}
		return Math.max(0, value);
	}

	/** The parents' mean plus a draw from -count to +count, kept in 0..31. */
	private static int mutate(int mean, int count, RandomGenerator random) {
		return Math.clamp(mean + random.nextInt(1 + 2 * count) - count, 0, 31);
	}
}
