package com.goodoldtimes.forestry.apiculture;

import com.goodoldtimes.forestry.apiculture.BreedingRule.Rolls;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Where a bee looks for her flowers, which blocks count as one and what she does to make them grow. */
public final class FlowerRule {
	/** What a bee does at the spot where she tries to grow a flower. */
	public enum Growth {
		/** Puts a poppy or a dandelion in air over dirt or grass. */
		PLANT_FLOWER,
		/** See {@link #grownWart}. */
		ADVANCE_NETHER_WART,
		/** See {@link #grownWheat}. */
		ADVANCE_WHEAT,
		/** Changes nothing and counts as done, whatever the block is. */
		NOTHING
	}

	/** A flower allele: its id, the block tag of the flowers it accepts, and how they grow. */
	public record Provider(String id, String acceptTag, Growth growth) {
	}

	/** The providers by the id of their allele. */
	public static final Map<String, Provider> PROVIDERS = providers();

	/** The spots a bee tries, once she tries at all; the first where something grows ends it. */
	public static final int TRIES = 10;

	private FlowerRule() {
	}

	private static Map<String, Provider> providers() {
		Map<String, Provider> providers = new LinkedHashMap<>();
		add(providers, "vanilla", Growth.PLANT_FLOWER);
		add(providers, "nether", Growth.ADVANCE_NETHER_WART);
		add(providers, "cacti", Growth.NOTHING);
		add(providers, "mushrooms", Growth.NOTHING);
		add(providers, "end", Growth.NOTHING);
		add(providers, "jungle", Growth.NOTHING);
		add(providers, "snow", Growth.PLANT_FLOWER);
		add(providers, "wheat", Growth.ADVANCE_WHEAT);
		return Collections.unmodifiableMap(providers);
	}

	private static void add(Map<String, Provider> providers, String name, Growth growth) {
		String id = "flowers_" + name;
		providers.put(id, new Provider(id, "good-old-times:bee_flowers/" + name, growth));
	}

	/**
	 * The places looked at, in order, as x, y and z from the apiary: z runs fastest, then x, then y. The very first
	 * corner is left out: the original steps before it looks.
	 */
	public static Iterable<int[]> scan(int[] territory) {
		List<int[]> spots = new ArrayList<>();
		for (int y = 0; y < territory[1]; y++) {
			for (int x = 0; x < territory[0]; x++) {
				for (int z = 0; z < territory[2]; z++) {
					if (x + y + z > 0) {
						spots.add(fromApiary(territory, x, y, z));
					}
				}
			}
		}
		return spots;
	}

	/** One spot of the area, from the apiary, where a flower may grow. */
	public static int[] randomSpot(int[] territory, Rolls rolls) {
		int x = rolls.below(territory[0]);
		int y = rolls.below(territory[1]);
		int z = rolls.below(territory[2]);
		return fromApiary(territory, x, y, z);
	}

	/** The area is centred on the apiary. */
	private static int[] fromApiary(int[] territory, int x, int y, int z) {
		return new int[] {x - territory[0] / 2, y - territory[1] / 2, z - territory[2] / 2};
	}

	/** The next age of a nether wart, or -1 when it is ripe. */
	public static int grownWart(int age) {
		if (age >= 3) {
			return -1;
		}
		return age == 2 ? 3 : 2;
	}

	/** The next age of wheat, or -1 when it is ripe. */
	public static int grownWheat(int age) {
		return age > 6 ? -1 : Math.min(7, age + 2);
	}
}
