package com.goodoldtimes.ic2.crop;

import java.util.ArrayList;
import java.util.List;

/**
 * The cropnalyzer's scan of a seed bag: what raising the scan level costs and what each level shows.
 * The spec is the "Cropnalyzer" section of {@code docs/modpack/industrialcraft-2-plantacoes.md}.
 */
public final class ScanRule {
	/** The highest scan level: a bag there shows everything and is not scanned again. */
	public static final int MAX_LEVEL = 4;
	/** Highest tier of the electric item the scan draws from. */
	public static final int SOURCE_TIER = 2;
	/** Level from which the name shows. */
	public static final int NAME_FROM = 1;
	/** Level from which the tier and the discoverer show. */
	public static final int TIER_FROM = 2;
	/** Level from which the attributes show. */
	public static final int ATTRIBUTES_FROM = 3;
	/** Level from which growth, gain and resistance show. */
	public static final int STATS_FROM = 4;

	/** One piece of what the screen shows of a scanned bag. */
	public enum Field {
		/** Level 0: the bag is not known; no value. */
		UNKNOWN,
		NAME,
		/** The tier in Roman numerals. */
		TIER,
		DISCOVERER,
		/** The first two attributes, a comma after them when there are more. */
		ATTRIBUTES_1,
		/** The third and fourth attributes. */
		ATTRIBUTES_2,
		GROWTH,
		GAIN,
		RESISTANCE
	}

	public record Line(Field field, String value) {
	}

	private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII",
			"XIII", "XIV", "XV", "XVI"};

	private ScanRule() {
	}

	/** EU to raise a bag from {@code level} to the next; 0 at the highest level, which is not scanned. */
	public static int cost(int level) {
		return switch (level) {
			case 1 -> 90;
			case 2 -> 900;
			case 3 -> 9000;
			default -> level >= MAX_LEVEL ? 0 : 10;
		};
	}

	/** Whether a bag at {@code level} is scanned with {@code charge} EU drawn for it. */
	public static boolean canScan(int level, int charge) {
		return level < MAX_LEVEL && charge >= cost(level);
	}

	/** The tier as the screen writes it: I to XVI, "0" outside that. */
	public static String tier(int tier) {
		return tier >= 1 && tier <= ROMAN.length ? ROMAN[tier - 1] : "0";
	}

	/** The two attribute lines of a species: {@code index} 0 or 1; "" when there is nothing for that line. */
	public static String attributeLine(String[] attributes, int index) {
		if (attributes.length == 0) {
			return "";
		}
		if (index == 0) {
			String line = attributes[0];
			if (attributes.length >= 2) {
				line += ", " + attributes[1];
				if (attributes.length >= 3) {
					line += ",";
				}
			}
			return line;
		}
		if (attributes.length < 3) {
			return "";
		}
		return attributes.length >= 4 ? attributes[2] + ", " + attributes[3] : attributes[2];
	}

	/** What a bag shows at its scan level, in the order the screen draws it. */
	public static List<Line> lines(CropCard.Seed seed) {
		List<Line> lines = new ArrayList<>();
		int level = seed.scanLevel();
		if (level < NAME_FROM) {
			lines.add(new Line(Field.UNKNOWN, ""));
			return lines;
		}
		CropCard card = CropSpecies.byId(seed.species());
		lines.add(new Line(Field.NAME, card.name()));
		if (level >= TIER_FROM) {
			lines.add(new Line(Field.TIER, tier(card.tier())));
			lines.add(new Line(Field.DISCOVERER, card.discoveredBy()));
		}
		if (level >= ATTRIBUTES_FROM) {
			String[] attributes = card.attributes();
			lines.add(new Line(Field.ATTRIBUTES_1, attributeLine(attributes, 0)));
			lines.add(new Line(Field.ATTRIBUTES_2, attributeLine(attributes, 1)));
		}
		if (level >= STATS_FROM) {
			lines.add(new Line(Field.GROWTH, Integer.toString(seed.growth())));
			lines.add(new Line(Field.GAIN, Integer.toString(seed.gain())));
			lines.add(new Line(Field.RESISTANCE, Integer.toString(seed.resistance())));
		}
		return lines;
	}

	/** Whether a crop stick told to a cropnalyzer names its plant (scan level 1 or more, a plant there). */
	public static boolean namesCrop(CropState crop) {
		return crop.species >= 0 && crop.scanLevel >= NAME_FROM;
	}

	/** Whether the stick's report adds growth, gain and resistance. */
	public static boolean showsStats(CropState crop) {
		return namesCrop(crop) && crop.scanLevel >= STATS_FROM;
	}
}
