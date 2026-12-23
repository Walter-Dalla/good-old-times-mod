package com.goodoldtimes.forestry.apiculture;

/** The life of a queen in her apiary: when she works, what she makes and how she ages. */
public final class BeeRule {
	/** Why an apiary does nothing, by the names of the errors its screen shows. */
	public enum Status {
		OK, INVALID_BIOME, NO_SKY, IS_RAINING, NOT_DAY, NOT_LUCID, NO_FLOWER, NO_QUEEN, NO_DRONE, NO_SPACE
	}

	/** What the bee sees of the world around her apiary. */
	public interface World {
		boolean raining();

		/** Whether the rain of this place stops no bee. */
		boolean rainExempt();

		boolean day();

		/** The light one block above the apiary, from 0 to 15. */
		int light();

		boolean openSky();

		/** Null in a biome without a level, where no bee works. */
		ClimateRule.Temperature temperature();

		/** Null in a biome without a level, where no bee works. */
		ClimateRule.Humidity humidity();
	}

	/** At this light or less it is too dark for a bee that is not nocturnal. */
	private static final int DARK = 11;

	private BeeRule() {
	}

	/** Whether the bee works, or the first thing that stops her. */
	public static Status working(Genome genome, World at) {
		if (at.raining() && !genome.tolerantFlyer() && !at.rainExempt()) {
			return Status.IS_RAINING;
		}
		if (!at.day() && !genome.nocturnal()) {
			return Status.NOT_DAY;
		}
		if (at.light() <= DARK && !genome.nocturnal()) {
			return Status.NOT_LUCID;
		}
		if (!at.openSky() && !genome.caveDwelling()) {
			return Status.NO_SKY;
		}
		return ClimateRule.accepts(genome, at.temperature(), at.humidity()) ? Status.OK : Status.INVALID_BIOME;
	}
}
