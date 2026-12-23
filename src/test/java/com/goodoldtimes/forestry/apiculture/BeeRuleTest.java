package com.goodoldtimes.forestry.apiculture;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.forestry.ForestryError;
import com.goodoldtimes.forestry.apiculture.BeeRule.Status;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;
import java.util.ArrayList;
import java.util.List;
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
}
