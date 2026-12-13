package com.goodoldtimes.ic2.item;

/**
 * The ore scanners: the column they scan and the number they report. The spec is the "Scanners"
 * section of {@code docs/modpack/industrialcraft-2-ferramentas.md}.
 */
public final class ScannerRule {
	private ScannerRule() {
	}

	/** The two scanners. */
	public enum Scanner {
		/** Counts the valuable blocks. */
		DENSITY(2, 50, 1),
		/** Sums the values of the blocks. */
		VALUE(4, 250, 2);

		private final int range;
		private final int cost;
		private final int tier;

		Scanner(int range, int cost, int tier) {
			this.range = range;
			this.cost = cost;
			this.tier = tier;
		}

		/** Blocks scanned on each side of the player's column. */
		public int range() {
			return range;
		}

		/** EU per scan. */
		public int cost() {
			return cost;
		}

		/** Tier of the item. */
		public int tier() {
			return tier;
		}
	}

	/** Charge and transfer limit of both scanners. */
	public static final int CAPACITY = 10000;
	public static final int LIMIT = 50;

	/**
	 * The ores that count, in the order a block is checked against them: the six values of the pack
	 * config, then the ore-dictionary values, the generic ore tag last so a block takes the value of
	 * the first tag it has.
	 */
	public enum Ore {
		GOLD("ores/gold", 3),
		IRON("ores/iron", 4),
		COAL("ores/coal", 1),
		LAPIS("ores/lapis", 3),
		DIAMOND("ores/diamond", 5),
		REDSTONE("ores/redstone", 3),
		COPPER("ores/copper", 2),
		TIN("ores/tin", 2),
		URANIUM("ores/uranium", 4),
		EMERALD("ores/emerald", 4),
		/** Any other block of the generic ore tag. */
		OTHER("ores", 1);

		private final String tagPath;
		private final int value;

		Ore(String tagPath, int value) {
			this.tagPath = tagPath;
			this.value = value;
		}

		/** Path of the {@code c} namespace tag of the ore. */
		public String tagPath() {
			return tagPath;
		}

		/** Points the ore is worth. */
		public int value() {
			return value;
		}
	}

	/** The ore value of the block at a position; 0 for a block that is no ore. */
	@FunctionalInterface
	public interface OreValue {
		int at(int x, int y, int z);
	}

	/**
	 * The scan result: 1000 x score / blocks scanned, cut to an int; 0 when nothing was scanned.
	 *
	 * @param scanner which scanner
	 * @param x       the player's block x
	 * @param y       the player's block y, the top layer scanned
	 * @param z       the player's block z
	 * @param minY    the lowest layer scanned (inclusive)
	 * @param values  the ore value of each position
	 */
	public static int scan(Scanner scanner, int x, int y, int z, int minY, OreValue values) {
		int range = scanner.range();
		long score = 0;
		long scanned = 0;
		for (int by = y; by >= minY; by--) {
			for (int bx = x - range; bx <= x + range; bx++) {
				for (int bz = z - range; bz <= z + range; bz++) {
					int value = values.at(bx, by, bz);
					if (scanner == Scanner.VALUE) {
						score += value;
					} else if (value > 0) {
						score++;
					}
					scanned++;
				}
			}
		}
		return scanned > 0 ? (int) (1000.0 * score / scanned) : 0;
	}
}
