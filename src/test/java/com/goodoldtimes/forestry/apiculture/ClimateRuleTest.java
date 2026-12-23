package com.goodoldtimes.forestry.apiculture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ClimateRuleTest {
	/** One species of each temperature, in the order of the levels. */
	private static final List<String> BY_TEMPERATURE = List.of("wintry", "ended", "forest", "tropical", "modest", "sinister");
	/** One species of each humidity, in the order of the levels. */
	private static final List<String> BY_HUMIDITY = List.of("modest", "forest", "tropical");

	/** Tolerance | the temperatures where a bee works that is icy | cold | normal | warm | hot | hellish: printed by the original's rule. */
	private static final String TEMPERATURES = """
			tolerance_none | icy | cold | normal | warm | hot | hellish
			tolerance_both_1 | icy cold normal | icy cold normal | cold normal warm | normal warm hot | warm hot hellish | hot hellish
			tolerance_both_2 | icy cold normal | icy cold normal warm | icy cold normal warm hot | cold normal warm hot hellish | normal warm hot hellish | warm hot hellish
			tolerance_both_3 | icy | cold | normal | warm | hot | hellish
			tolerance_both_4 | icy | cold | normal | warm | hot | hellish
			tolerance_both_5 | icy | cold | normal | warm | hot | hellish
			tolerance_up_1 | icy cold | cold normal | normal warm | warm hot | hot hellish | hellish
			tolerance_up_2 | icy cold normal | cold normal warm | normal warm hot | warm hot hellish | hot hellish | hellish
			tolerance_up_3 | icy | cold | normal | warm | hot | hellish
			tolerance_up_4 | icy | cold | normal | warm | hot | hellish
			tolerance_up_5 | icy | cold | normal | warm | hot | hellish
			tolerance_down_1 | icy normal | icy cold | cold normal | normal warm | warm hot | hot hellish
			tolerance_down_2 | icy normal | icy cold normal | icy cold normal | cold normal warm | normal warm hot | warm hot hellish
			tolerance_down_3 | icy | cold | normal | warm | hot | hellish
			tolerance_down_4 | icy | cold | normal | warm | hot | hellish
			tolerance_down_5 | icy | cold | normal | warm | hot | hellish
			""";

	/** Tolerance | the humidities where a bee works that is arid | normal | damp: printed by the original's rule. */
	private static final String HUMIDITIES = """
			tolerance_none | arid | normal | damp
			tolerance_both_1 | arid normal | arid normal damp | normal damp
			tolerance_both_2 | arid | normal | damp
			tolerance_both_3 | arid | normal | damp
			tolerance_both_4 | arid | normal | damp
			tolerance_both_5 | arid | normal | damp
			tolerance_up_1 | arid normal | normal damp | damp
			tolerance_up_2 | arid | normal | damp
			tolerance_up_3 | arid | normal | damp
			tolerance_up_4 | arid | normal | damp
			tolerance_up_5 | arid | normal | damp
			tolerance_down_1 | arid | arid normal | normal damp
			tolerance_down_2 | arid | normal | damp
			tolerance_down_3 | arid | normal | damp
			tolerance_down_4 | arid | normal | damp
			tolerance_down_5 | arid | normal | damp
			""";

	private static Genome bee(String species, Gene gene, String primary, String secondary) {
		List<Pair> pairs = new ArrayList<>(Genome.template(species).pairs());
		pairs.set(Gene.TEMPERATURE_TOLERANCE.ordinal(), new Pair("tolerance_none", "tolerance_none"));
		pairs.set(Gene.HUMIDITY_TOLERANCE.ordinal(), new Pair("tolerance_none", "tolerance_none"));
		pairs.set(gene.ordinal(), new Pair(primary, secondary));
		return new Genome(pairs);
	}

	private static Temperature temperatureOf(String species) {
		return Temperature.of(BeeTables.SPECIES.get(species).temperature());
	}

	private static Humidity humidityOf(String species) {
		return Humidity.of(BeeTables.SPECIES.get(species).humidity());
	}

	private static String tolerances() {
		return BeeTables.ALLELES.keySet().stream().filter(id -> id.startsWith("tolerance_")).collect(Collectors.joining(","));
	}

	@Test
	void theSpeciesOfTheMatrixCoverEveryLevel() {
		assertEquals(List.of(Temperature.values()), BY_TEMPERATURE.stream().map(ClimateRuleTest::temperatureOf).toList());
		assertEquals(List.of(Humidity.values()), BY_HUMIDITY.stream().map(ClimateRuleTest::humidityOf).toList());
		assertEquals(tolerances(), TEMPERATURES.lines().map(row -> row.split(" ")[0]).collect(Collectors.joining(",")));
		assertEquals(tolerances(), HUMIDITIES.lines().map(row -> row.split(" ")[0]).collect(Collectors.joining(",")));
	}

	@Test
	void everyTemperatureWithEveryTolerance() {
		StringBuilder actual = new StringBuilder();
		for (String tolerance : tolerances().split(",")) {
			actual.append(tolerance);
			for (String species : BY_TEMPERATURE) {
				Genome bee = bee(species, Gene.TEMPERATURE_TOLERANCE, tolerance, tolerance);
				actual.append(" | ").append(Stream.of(Temperature.values()).filter(at -> ClimateRule.accepts(bee, at, humidityOf(species)))
						.map(at -> at.name().toLowerCase()).collect(Collectors.joining(" ")));
			}
			actual.append('\n');
		}
		assertEquals(TEMPERATURES, actual.toString());
	}

	@Test
	void everyHumidityWithEveryTolerance() {
		StringBuilder actual = new StringBuilder();
		for (String tolerance : tolerances().split(",")) {
			actual.append(tolerance);
			for (String species : BY_HUMIDITY) {
				Genome bee = bee(species, Gene.HUMIDITY_TOLERANCE, tolerance, tolerance);
				actual.append(" | ").append(Stream.of(Humidity.values()).filter(at -> ClimateRule.accepts(bee, temperatureOf(species), at))
						.map(at -> at.name().toLowerCase()).collect(Collectors.joining(" ")));
			}
			actual.append('\n');
		}
		assertEquals(HUMIDITIES, actual.toString());
	}

	@Test
	void bothAxesMustFit() {
		Genome forest = Genome.template("forest");
		assertTrue(ClimateRule.accepts(forest, Temperature.NORMAL, Humidity.NORMAL));
		assertFalse(ClimateRule.accepts(forest, Temperature.WARM, Humidity.NORMAL));
		assertFalse(ClimateRule.accepts(forest, Temperature.NORMAL, Humidity.DAMP));
	}

	@Test
	void theActiveSpeciesAndTheActiveToleranceDecide() {
		assertTrue(ClimateRule.accepts(bee("forest", Gene.TEMPERATURE_TOLERANCE, "tolerance_none", "tolerance_up_1"),
				Temperature.WARM, Humidity.NORMAL));
		assertFalse(ClimateRule.accepts(bee("forest", Gene.TEMPERATURE_TOLERANCE, "tolerance_none", "tolerance_up_2"),
				Temperature.WARM, Humidity.NORMAL));
		assertTrue(ClimateRule.accepts(bee("wintry", Gene.SPECIES, "wintry", "forest"), Temperature.NORMAL, Humidity.NORMAL));
	}

	@Test
	void noBeeWorksWhereTheBiomeHasNoLevel() {
		Genome forest = Genome.template("forest");
		assertFalse(ClimateRule.accepts(forest, null, Humidity.NORMAL));
		assertFalse(ClimateRule.accepts(forest, Temperature.NORMAL, null));
	}

	@Test
	void theClimateOfTheBiomesOf125() {
		assertEquals(Temperature.COLD, ClimateRule.temperature125("the_end"));
		assertEquals(Humidity.NORMAL, ClimateRule.humidity125("the_end"));
		assertEquals(Temperature.HELLISH, ClimateRule.temperature125("hell"));
		assertEquals(Humidity.ARID, ClimateRule.humidity125("hell"));
		assertEquals(Temperature.WARM, ClimateRule.temperature125("jungle"));
		assertEquals(Humidity.DAMP, ClimateRule.humidity125("jungle"));
		assertNull(ClimateRule.temperature125("cherry_grove"));
		assertNull(ClimateRule.humidity125("cherry_grove"));
	}
}
