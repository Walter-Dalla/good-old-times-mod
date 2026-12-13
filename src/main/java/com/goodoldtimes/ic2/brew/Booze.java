package com.goodoldtimes.ic2.brew;

import java.util.List;

/**
 * The value of a mug of booze or of a barrel item: what a barrel held when it was drawn or broken.
 * The spec is the "Tirar a bebida" section of {@code docs/modpack/industrialcraft-2-bebidas.md}.
 *
 * @param type {@link BarrelRule#EMPTY}, {@link BarrelRule#BEER} or {@link BarrelRule#RUM}
 * @param amount litres, 1 to 32 (0 when empty)
 * @param solidRatio beer only, 0 to 7
 * @param hopsRatio beer only, 0 to 7
 * @param timeRatio beer only, 0 to 7; 5 is the black stuff
 * @param rumProgress rum only, percent 0 to 100
 */
public record Booze(int type, int amount, int solidRatio, int hopsRatio, int timeRatio, int rumProgress) {
	/** Nothing: an empty mug or barrel. */
	public static final Booze EMPTY = new Booze(BarrelRule.EMPTY, 0, 0, 0, 0, 0);

	/** Words of a beer name by solid ratio, hops ratio and time ratio; "X" marks unused values. */
	public static final List<String> SOLID_WORDS = List.of("Watery ", "Clear ", "Lite ", "", "Strong ", "Thick ",
			"Stodge ", "X");
	public static final List<String> HOPS_WORDS = List.of("Soup ", "Alcfree ", "White ", "", "Dark ", "Full ",
			"Black ", "X");
	public static final List<String> TIME_WORDS = List.of("Brew", "Youngster", "Beer", "Ale", "Dragonblood", "X",
			"X", "X");

	/** The value of a barrel; a beer or rum barrel fixes its recipe on the way, as drawing does. */
	public static Booze of(BarrelRule barrel) {
		if (barrel.isEmpty()) {
			return EMPTY;
		}
		if (barrel.type() == BarrelRule.BEER) {
			barrel.enforceUndetailed();
			return new Booze(BarrelRule.BEER, barrel.amount(), barrel.solidRatio(), barrel.hopsRatio(),
					barrel.timeRatio(), 0);
		}
		if (barrel.type() == BarrelRule.RUM) {
			barrel.enforceUndetailed();
			return new Booze(BarrelRule.RUM, barrel.amount(), 0, 0, 0, barrel.rumProgress());
		}
		return EMPTY;
	}

	/**
	 * The value as one number, bit by bit from the lowest: type (2), amount - 1 (5), then solid,
	 * hops and time ratio (3 each) for a beer or the progress (7) for a rum. Empty is 0.
	 */
	public int packed() {
		if (type == BarrelRule.BEER) {
			return timeRatio << 13 | hopsRatio << 10 | solidRatio << 7 | (amount - 1) << 2 | type;
		}
		if (type == BarrelRule.RUM) {
			return rumProgress << 7 | (amount - 1) << 2 | type;
		}
		return 0;
	}

	/** The value of a packed number. */
	public static Booze unpack(int value) {
		int type = bits(value, 0, 2);
		int amount = type == BarrelRule.EMPTY ? 0 : bits(value, 2, 5) + 1;
		if (type == BarrelRule.BEER) {
			return new Booze(type, amount, bits(value, 7, 3), bits(value, 10, 3), bits(value, 13, 3), 0);
		}
		if (type == BarrelRule.RUM) {
			return new Booze(type, amount, 0, 0, 0, bits(value, 7, 7));
		}
		return new Booze(type, amount, 0, 0, 0, 0);
	}

	private static int bits(int value, int shift, int count) {
		return value >> shift & (1 << count) - 1;
	}

	/** Whether a beer is the black stuff. */
	public boolean isBlackStuff() {
		return type == BarrelRule.BEER && timeRatio == BarrelRule.BLACK_STUFF;
	}

	/** The name of the drink, as the original showed it. */
	public String name() {
		if (type == BarrelRule.BEER) {
			return isBlackStuff() ? "Black Stuff"
					: SOLID_WORDS.get(solidRatio) + HOPS_WORDS.get(hopsRatio) + TIME_WORDS.get(timeRatio);
		}
		return type == BarrelRule.RUM ? "Rum" : "Zero";
	}
}
