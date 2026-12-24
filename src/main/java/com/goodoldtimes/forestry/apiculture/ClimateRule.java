package com.goodoldtimes.forestry.apiculture;

import com.goodoldtimes.forestry.apiculture.BeeTables.Climate;
import com.goodoldtimes.forestry.apiculture.BeeTables.Direction;
import com.goodoldtimes.forestry.apiculture.BeeTables.Species;
import com.goodoldtimes.forestry.apiculture.BeeTables.Tolerance;
import java.util.Locale;

/** In which climates a bee can work: the levels of her species, widened by her active tolerances. */
public final class ClimateRule {
	/** From the coldest to the hottest: a tolerance walks along this order. */
	public enum Temperature {
		ICY, COLD, NORMAL, WARM, HOT, HELLISH;

		/** The level by its name in {@link BeeTables}. */
		public static Temperature of(String level) {
			return valueOf(level.toUpperCase(Locale.ROOT));
		}
	}

	/** From the driest to the wettest: a tolerance walks along this order. */
	public enum Humidity {
		ARID, NORMAL, DAMP;

		/** The level by its name in {@link BeeTables}. */
		public static Humidity of(String level) {
			return valueOf(level.toUpperCase(Locale.ROOT));
		}
	}

	/** The highest degree that has any effect; a higher one counts as no tolerance at all. */
	private static final int TEMPERATURE_DEGREES = 2;
	private static final int HUMIDITY_DEGREES = 1;

	private ClimateRule() {
	}

	/** Whether the bee works at these levels; null is a biome without a level, where no bee works. */
	public static boolean accepts(Genome genome, Temperature at, Humidity atHumidity) {
		if (at == null || atHumidity == null) {
			return false;
		}
		Species species = BeeTables.SPECIES.get(genome.species());
		return acceptsTemperature(Temperature.of(species.temperature()), genome.temperatureTolerance(), at)
				&& acceptsHumidity(Humidity.of(species.humidity()), genome.humidityTolerance(), atHumidity);
	}

	private static boolean acceptsTemperature(Temperature own, Tolerance tolerance, Temperature at) {
		int lowest = own.ordinal() - reach(tolerance, Direction.DOWN, TEMPERATURE_DEGREES);
		int highest = own.ordinal() + reach(tolerance, Direction.UP, TEMPERATURE_DEGREES);
		// one step below icy, the original has a nameless level that stands for the normal biomes
		boolean belowIcy = lowest < 0 && at == Temperature.NORMAL;
		return belowIcy || at.ordinal() >= lowest && at.ordinal() <= highest;
	}

	private static boolean acceptsHumidity(Humidity own, Tolerance tolerance, Humidity at) {
		return at.ordinal() >= own.ordinal() - reach(tolerance, Direction.DOWN, HUMIDITY_DEGREES)
				&& at.ordinal() <= own.ordinal() + reach(tolerance, Direction.UP, HUMIDITY_DEGREES);
	}

	/** How many levels the tolerance widens in this direction. */
	private static int reach(Tolerance tolerance, Direction direction, int degrees) {
		boolean applies = tolerance.direction() == direction || tolerance.direction() == Direction.BOTH;
		return applies && tolerance.degree() <= degrees ? tolerance.degree() : 0;
	}

	/** The temperature of a biome of 1.2.5, or null when it had none. */
	public static Temperature temperature125(String biome125) {
		Climate climate = BeeTables.CLIMATE.get(biome125);
		return climate == null ? null : Temperature.of(climate.temperature());
	}

	/** The humidity of a biome of 1.2.5, or null when it had none. */
	public static Humidity humidity125(String biome125) {
		Climate climate = BeeTables.CLIMATE.get(biome125);
		return climate == null ? null : Humidity.of(climate.humidity());
	}
}
