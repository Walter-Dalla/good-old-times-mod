package com.goodoldtimes.ic2.crop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.crop.ScanRule.Field;
import com.goodoldtimes.ic2.crop.ScanRule.Line;

/** The cropnalyzer's scan: the 1.95b costs and what each level shows. */
class ScanRuleTest {
	@Test
	void eachLevelCostsAsIn195b() {
		assertEquals(10, ScanRule.cost(0));
		assertEquals(90, ScanRule.cost(1));
		assertEquals(900, ScanRule.cost(2));
		assertEquals(9000, ScanRule.cost(3));
		assertEquals(0, ScanRule.cost(4));
		assertEquals(4, ScanRule.MAX_LEVEL);
	}

	@Test
	void scansOnlyWithTheFullCostBelowTheHighestLevel() {
		assertFalse(ScanRule.canScan(0, 9));
		assertTrue(ScanRule.canScan(0, 10));
		assertFalse(ScanRule.canScan(3, 8999));
		assertTrue(ScanRule.canScan(3, 9000));
		assertFalse(ScanRule.canScan(4, Integer.MAX_VALUE));
	}

	@Test
	void tierIsWrittenInRomanNumerals() {
		assertEquals("I", ScanRule.tier(1));
		assertEquals("IV", ScanRule.tier(4));
		assertEquals("IX", ScanRule.tier(9));
		assertEquals("XVI", ScanRule.tier(16));
		assertEquals("0", ScanRule.tier(0));
		assertEquals("0", ScanRule.tier(17));
	}

	@Test
	void attributesFillTwoLines() {
		assertEquals("Weed, Bad", ScanRule.attributeLine(new String[] {"Weed", "Bad"}, 0));
		assertEquals("", ScanRule.attributeLine(new String[] {"Weed", "Bad"}, 1));
		assertEquals("Yellow, Food,", ScanRule.attributeLine(new String[] {"Yellow", "Food", "Wheat"}, 0));
		assertEquals("Wheat", ScanRule.attributeLine(new String[] {"Yellow", "Food", "Wheat"}, 1));
		assertEquals("Tulip, Poison", ScanRule.attributeLine(new String[] {"Purple", "Flower", "Tulip", "Poison"}, 1));
		assertEquals("Reed", ScanRule.attributeLine(new String[] {"Reed"}, 0));
		assertEquals("", ScanRule.attributeLine(new String[0], 0));
	}

	@Test
	void levelZeroIsUnknown() {
		assertEquals(List.of(new Line(Field.UNKNOWN, "")), ScanRule.lines(new CropCard.Seed(CropSpecies.WHEAT.id(), 1, 2, 3, 0)));
	}

	@Test
	void eachLevelShowsMore() {
		int wheat = CropSpecies.WHEAT.id();
		assertEquals(List.of(new Line(Field.NAME, "Wheat")), ScanRule.lines(new CropCard.Seed(wheat, 1, 2, 3, 1)));
		assertEquals(List.of(new Line(Field.NAME, "Wheat"), new Line(Field.TIER, "I"), new Line(Field.DISCOVERER, "Notch")),
				ScanRule.lines(new CropCard.Seed(wheat, 1, 2, 3, 2)));
		assertEquals(List.of(new Line(Field.NAME, "Wheat"), new Line(Field.TIER, "I"), new Line(Field.DISCOVERER, "Notch"),
				new Line(Field.ATTRIBUTES_1, "Yellow, Food,"), new Line(Field.ATTRIBUTES_2, "Wheat")),
				ScanRule.lines(new CropCard.Seed(wheat, 1, 2, 3, 3)));
		assertEquals(List.of(new Line(Field.NAME, "Wheat"), new Line(Field.TIER, "I"), new Line(Field.DISCOVERER, "Notch"),
				new Line(Field.ATTRIBUTES_1, "Yellow, Food,"), new Line(Field.ATTRIBUTES_2, "Wheat"),
				new Line(Field.GROWTH, "1"), new Line(Field.GAIN, "2"), new Line(Field.RESISTANCE, "3")),
				ScanRule.lines(new CropCard.Seed(wheat, 1, 2, 3, 4)));
	}

	@Test
	void theDiscovererIsWhatTheCardSays() {
		CropCard carrot = ModernCropSpecies.CARROT;
		List<Line> lines = ScanRule.lines(new CropCard.Seed(carrot.id(), 1, 1, 1, 2));
		assertEquals(new Line(Field.DISCOVERER, carrot.discoveredBy()), lines.get(2));
		assertEquals("Mojang", carrot.discoveredBy());
	}

	@Test
	void aStickNamesItsPlantFromLevelOneAndItsStatsFromLevelFour() {
		CropState crop = new CropState();
		crop.species = CropSpecies.WHEAT.id();
		crop.scanLevel = 0;
		assertFalse(ScanRule.namesCrop(crop));
		crop.scanLevel = 3;
		assertTrue(ScanRule.namesCrop(crop));
		assertFalse(ScanRule.showsStats(crop));
		crop.scanLevel = 4;
		assertTrue(ScanRule.showsStats(crop));
		crop.species = -1;
		assertFalse(ScanRule.namesCrop(crop));
	}
}
