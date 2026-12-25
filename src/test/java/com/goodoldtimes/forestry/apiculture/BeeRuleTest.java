package com.goodoldtimes.forestry.apiculture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.ForestryError;
import com.goodoldtimes.forestry.apiculture.BeeRule.Status;
import com.goodoldtimes.forestry.apiculture.BeeTables.Ee2Block;
import com.goodoldtimes.forestry.apiculture.BeeTables.Product;
import com.goodoldtimes.forestry.apiculture.BreedingRuleTest.ScriptedRolls;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BeeRuleTest {
	private record Place(boolean raining, boolean rainExempt, boolean day, int light, boolean openSky, Temperature temperature,
			Humidity humidity) implements BeeRule.World {
	}

	/** Everything stops the forest bee here. */
	private static final Place WORST = new Place(true, false, false, 0, false, Temperature.HELLISH, Humidity.ARID);

	/** A forest bee, neither nocturnal nor tolerant of rain or caves, with some genes changed. */
	private static Genome bee(Gene gene, String primary, String secondary) {
		List<Pair> pairs = new ArrayList<>(Genome.template("forest").pairs());
		pairs.set(gene.ordinal(), new Pair(primary, secondary));
		return new Genome(pairs);
	}

	private static Genome bee(Gene gene) {
		return bee(gene, "bool_true", "bool_true");
	}

	@Test
	void theFirstThingThatStopsHerIsTheAnswer() {
		Genome forest = Genome.template("forest");
		assertEquals(Status.IS_RAINING, BeeRule.working(forest, WORST));
		assertEquals(Status.NOT_DAY, BeeRule.working(forest, new Place(false, false, false, 0, false, Temperature.HELLISH, Humidity.ARID)));
		assertEquals(Status.NOT_LUCID, BeeRule.working(forest, new Place(false, false, true, 11, false, Temperature.HELLISH, Humidity.ARID)));
		assertEquals(Status.NO_SKY, BeeRule.working(forest, new Place(false, false, true, 12, false, Temperature.HELLISH, Humidity.ARID)));
		assertEquals(Status.INVALID_BIOME, BeeRule.working(forest, new Place(false, false, true, 12, true, Temperature.HELLISH, Humidity.ARID)));
		assertEquals(Status.OK, BeeRule.working(forest, new Place(false, false, true, 12, true, Temperature.NORMAL, Humidity.NORMAL)));
	}

	@Test
	void eachExemptionSkipsOnlyItsOwnCheck() {
		assertEquals(Status.NOT_DAY, BeeRule.working(bee(Gene.TOLERANT_FLYER), WORST));
		assertEquals(Status.NOT_DAY, BeeRule.working(Genome.template("forest"),
				new Place(true, true, false, 0, false, Temperature.HELLISH, Humidity.ARID)));
		Place dryNight = new Place(false, false, false, 0, false, Temperature.HELLISH, Humidity.ARID);
		assertEquals(Status.NO_SKY, BeeRule.working(bee(Gene.NOCTURNAL), dryNight), "neither the night nor the dark");
		Place roofed = new Place(false, false, true, 15, false, Temperature.HELLISH, Humidity.ARID);
		assertEquals(Status.INVALID_BIOME, BeeRule.working(bee(Gene.CAVE_DWELLING), roofed));
	}

	@Test
	void aNocturnalBeeWorksByDayToo() {
		assertEquals(Status.OK, BeeRule.working(bee(Gene.NOCTURNAL), new Place(false, false, true, 15, true, Temperature.NORMAL, Humidity.NORMAL)));
	}

	@Test
	void theActiveAlleleExempts() {
		// yes and no are both recessive: the first of the pair is the active one
		assertEquals(Status.NOT_DAY, BeeRule.working(bee(Gene.TOLERANT_FLYER, "bool_true", "bool_false"), WORST));
		assertEquals(Status.IS_RAINING, BeeRule.working(bee(Gene.TOLERANT_FLYER, "bool_false", "bool_true"), WORST));
	}

	@Test
	void noBeeWorksInABiomeWithoutALevel() {
		assertEquals(Status.INVALID_BIOME, BeeRule.working(Genome.template("forest"), new Place(false, false, true, 15, true, null, null)));
	}

	@Test
	void everyStatusHasItsError() {
		for (Status status : Status.values()) {
			assertEquals(status.name(), ForestryError.of(status).name());
		}
	}

	/** A bee of two species with the other genes of {@code genes}. */
	private static Genome mixed(String primary, String secondary, String genes) {
		List<Pair> pairs = new ArrayList<>(Genome.template(genes).pairs());
		pairs.set(Gene.SPECIES.ordinal(), new Pair(primary, secondary));
		return new Genome(pairs);
	}

	/** The paths of the items made with these rolls, one for each product tried. */
	private static List<String> made(Genome genome, boolean jubilant, boolean jubilantSecondary, int... rolls) {
		ScriptedRolls scripted = new ScriptedRolls().numbers(rolls);
		List<Product> products = BeeRule.produce(genome, jubilant, jubilantSecondary, scripted);
		assertEquals(rolls.length, scripted.bounds().size(), "the rolls asked for");
		return products.stream().map(product -> product.item().substring(product.item().indexOf(':') + 1)).toList();
	}

	@Test
	void eachProductHasItsOwnRollInTheOrderOfTheTable() {
		// imperial: 20 and 15, at a speed of 0.6: a roll below 12 and one below 9; then the same bee as secondary, 6 and 4.2
		Genome imperial = Genome.template("imperial");
		assertEquals(List.of("dripping_comb", "royal_jelly", "dripping_comb", "royal_jelly"), made(imperial, false, false, 11, 8, 5, 4));
		assertEquals(List.of(), made(imperial, false, false, 12, 9, 6, 5));
		assertEquals(List.of("royal_jelly"), made(imperial, false, false, 12, 8, 6, 5));
	}

	@Test
	void theInactiveSpeciesGivesHalfAndAnOddChanceLosesItsHalf() {
		// majestic is active: 30 at a speed of 1; of imperial 20 becomes 10 and 15 becomes 7
		for (Genome bee : List.of(mixed("majestic", "imperial", "majestic"), mixed("imperial", "majestic", "majestic"))) {
			assertEquals(List.of("dripping_comb", "dripping_comb", "royal_jelly"), made(bee, false, false, 29, 9, 6));
			assertEquals(List.of(), made(bee, false, false, 30, 10, 7));
		}
	}

	@Test
	void theSpecialtiesAskForTheJubilanceOfBoth() {
		// valiant: 30 and a specialty of 15, at a speed of 0.8: below 24, below 12 as secondary, and below 12
		Genome valiant = Genome.template("valiant");
		assertEquals(List.of("cocoa_comb", "cocoa_comb", "sugar"), made(valiant, true, true, 23, 11, 11));
		assertEquals(List.of(), made(valiant, true, true, 24, 12, 12));
		assertEquals(List.of(), made(valiant, true, false, 24, 12));
		assertEquals(List.of(), made(valiant, false, true, 24, 12));
		// only the active species has its specialty rolled: the one of austere is not
		assertEquals(List.of("sugar"), made(mixed("valiant", "austere", "valiant"), true, true, 99, 99, 0));
	}

	@Test
	void aSpeciesIsJubilantOnlyInItsOwnClimate() {
		assertTrue(BeeRule.jubilant("modest", Temperature.HOT, Humidity.ARID, on(null)));
		// her tolerances let her work in these
		assertFalse(BeeRule.jubilant("modest", Temperature.WARM, Humidity.ARID, on(null)));
		assertFalse(BeeRule.jubilant("modest", Temperature.HOT, Humidity.NORMAL, on(null)));
		assertFalse(BeeRule.jubilant("modest", null, null, on(null)));
	}

	@Test
	void theThreeOfEquivalentExchangeAreJubilantOnTheirBlockInAnyClimate() {
		Ee2Block dark = new Ee2Block("ee_stone", 8);
		Ee2Block red = new Ee2Block("ee_stone", 9);
		Map.of("darkened", dark, "reddened", red, "omega", red).forEach((species, block) -> {
			for (Temperature temperature : Temperature.values()) {
				for (Humidity humidity : Humidity.values()) {
					assertTrue(BeeRule.jubilant(species, temperature, humidity, on(block)), species);
					assertFalse(BeeRule.jubilant(species, temperature, humidity, on(block == dark ? red : dark)), species);
					assertFalse(BeeRule.jubilant(species, temperature, humidity, on(null)), species);
				}
			}
			assertTrue(BeeRule.jubilant(species, null, null, on(block)), species);
		});
		assertFalse(BeeRule.jubilant("modest", Temperature.WARM, Humidity.ARID, on(dark)), "the block is nothing to the others");
	}

	/** An apiary on this block, null for any other, without relays. */
	private static BreedingRule.Ee2Site on(Ee2Block below) {
		return new BreedingRule.Ee2Site() {
			@Override
			public boolean below(Ee2Block block) {
				return block.equals(below);
			}

			@Override
			public boolean take(int side, int relay, int scaled) {
				return false;
			}
		};
	}

	@Test
	void sheDiesAfterExactlyTheCyclesOfHerLifespan() {
		// 35 is dominant, 40 is not
		Genome queen = bee(Gene.LIFESPAN, "lifespan_normal", "lifespan_shortened");
		int health = BeeRule.maxHealth(queen);
		int cycles = 0;
		while (BeeRule.alive(health)) {
			health = BeeRule.age(health);
			cycles++;
		}
		assertEquals(35, cycles);
		assertEquals(0, BeeRule.age(0));
	}
}
