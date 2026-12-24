package com.goodoldtimes.forestry.apiculture;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.apiculture.BeeTables.Direction;
import com.goodoldtimes.forestry.apiculture.BeeTables.Tolerance;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GenomeTest {
	private static Genome with(Gene gene, String primary, String secondary) {
		List<Pair> pairs = new ArrayList<>(Genome.template("forest").pairs());
		pairs.set(gene.ordinal(), new Pair(primary, secondary));
		return new Genome(pairs);
	}

	private static void assertActive(String active, String inactive, Gene gene, String primary, String secondary) {
		Genome genome = with(gene, primary, secondary);
		assertEquals(active, genome.active(gene));
		assertEquals(inactive, genome.inactive(gene));
	}

	@Test
	void theThirteenGenesInTheirSavedOrder() {
		assertEquals(List.of("species", "speed", "lifespan", "fertility", "temperature_tolerance", "nocturnal", "humidity_tolerance",
				"tolerant_flyer", "cave_dwelling", "flower_provider", "flowering", "territory", "effect"),
				Arrays.stream(Gene.values()).map(Gene::key).toList());
	}

	@Test
	void thePrimaryIsActiveWhenBothAreDominant() {
		assertActive("speed_slowest", "speed_fast", Gene.SPEED, "speed_slowest", "speed_fast");
		assertActive("forest", "common", Gene.SPECIES, "forest", "common");
	}

	@Test
	void theDominantIsActiveOnEitherSide() {
		assertActive("speed_slowest", "speed_norm", Gene.SPEED, "speed_slowest", "speed_norm");
		assertActive("speed_slowest", "speed_norm", Gene.SPEED, "speed_norm", "speed_slowest");
		assertActive("forest", "noble", Gene.SPECIES, "noble", "forest");
	}

	@Test
	void thePrimaryIsActiveWhenBothAreRecessive() {
		assertActive("speed_norm", "speed_fastest", Gene.SPEED, "speed_norm", "speed_fastest");
		assertActive("noble", "wintry", Gene.SPECIES, "noble", "wintry");
	}

	@Test
	void bothBooleansAreRecessiveSoThePrimaryWins() {
		assertTrue(with(Gene.NOCTURNAL, "bool_true", "bool_false").nocturnal());
		assertFalse(with(Gene.NOCTURNAL, "bool_false", "bool_true").nocturnal());
	}

	@Test
	void theTemplateOfEverySpeciesComesBackFromText() {
		for (String species : BeeTables.SPECIES.keySet()) {
			Genome genome = Genome.template(species);
			assertEquals(species, genome.species());
			assertEquals(species, genome.inactive(Gene.SPECIES));
			assertEquals(26, genome.asText().size());
			assertEquals(genome, Genome.fromText(genome.asText()));
		}
	}

	@Test
	void theTextKeepsTheOrderOfThePair() {
		Genome genome = with(Gene.SPEED, "speed_norm", "speed_slowest");
		assertEquals(List.of("forest", "forest", "speed_norm", "speed_slowest", "lifespan_shorter", "lifespan_shorter"),
				genome.asText().subList(0, 6));
		assertEquals(genome, Genome.fromText(genome.asText()));
	}

	@Test
	void theGettersReadTheActiveAllele() {
		Genome genome = with(Gene.SPEED, "speed_norm", "speed_slowest");
		assertEquals(0.3F, genome.speed());
		assertEquals(20, genome.lifespan());
		assertEquals(3, genome.fertility());
		assertEquals(20, genome.flowering());
		assertEquals("flowers_vanilla", genome.flowerProvider());
		assertEquals("effect_none", genome.effect());
		assertArrayEquals(new int[] {9, 3, 9}, genome.territory());
		assertEquals(new Tolerance(Direction.NONE, 0), genome.humidityTolerance());
		assertEquals(new Tolerance(Direction.UP, 1), with(Gene.TEMPERATURE_TOLERANCE, "tolerance_none", "tolerance_up_1").temperatureTolerance());
		assertTrue(with(Gene.TOLERANT_FLYER, "bool_true", "bool_true").tolerantFlyer());
		assertTrue(with(Gene.CAVE_DWELLING, "bool_true", "bool_true").caveDwelling());
		assertFalse(genome.tolerantFlyer());
		assertFalse(genome.caveDwelling());
	}

	@Test
	void theTwoSidesBecomeThePrimaryAndTheSecondary() {
		Map<String, String> forest = side("forest");
		Map<String, String> noble = side("noble");
		Genome genome = Genome.of(noble, forest);
		for (Gene gene : Gene.values()) {
			assertEquals(new Pair(noble.get(gene.key()), forest.get(gene.key())), genome.pair(gene));
		}
		assertEquals("forest", genome.species());

		forest.remove("effect");
		assertRejected(() -> Genome.of(noble, forest));
		forest.put("humidity", "effect_none");
		assertRejected(() -> Genome.of(noble, forest));
	}

	private static Map<String, String> side(String species) {
		Map<String, String> side = new HashMap<>(BeeTables.SPECIES.get(species).template());
		side.put("species", species);
		return side;
	}

	@Test
	void aWrongLengthIsRejected() {
		List<String> text = Genome.template("forest").asText();
		assertRejected(() -> Genome.fromText(List.of()));
		assertRejected(() -> Genome.fromText(text.subList(0, 25)));
		assertRejected(() -> Genome.fromText(text.subList(0, 24)));
		List<String> longer = new ArrayList<>(text);
		longer.addAll(List.of("effect_none", "effect_none"));
		assertRejected(() -> Genome.fromText(longer));
		assertRejected(() -> new Genome(Genome.template("forest").pairs().subList(0, 12)));
	}

	@Test
	void anUnknownIdIsRejected() {
		assertRejected(() -> Genome.template("bumble"));
		assertRejected(() -> with(Gene.SPECIES, "forest", "bumble"));
		assertRejected(() -> with(Gene.SPEED, "speed_warp", "speed_slow"));
		assertRejected(() -> with(Gene.SPEED, "speed_slow", null));
	}

	@Test
	void anIdOfAnotherKindIsRejected() {
		assertRejected(() -> with(Gene.SPEED, "lifespan_short", "speed_slow"));
		assertRejected(() -> with(Gene.SPECIES, "forest", "speed_slow"));
		assertRejected(() -> with(Gene.EFFECT, "effect_none", "forest"));
		assertRejected(() -> with(Gene.FLOWERING, "flowers_vanilla", "flowering_slow"));
	}

	private static void assertRejected(org.junit.jupiter.api.function.Executable action) {
		assertThrows(IllegalArgumentException.class, action);
	}
}
