package com.goodoldtimes.ic2.item;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.ic2.item.ScannerRule.Ore;
import com.goodoldtimes.ic2.item.ScannerRule.Scanner;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The ore scanners. */
class ScannerRuleTest {
	@Test
	void numbersOfTheTwoScanners() {
		assertEquals(2, Scanner.DENSITY.range());
		assertEquals(50, Scanner.DENSITY.cost());
		assertEquals(1, Scanner.DENSITY.tier());
		assertEquals(4, Scanner.VALUE.range());
		assertEquals(250, Scanner.VALUE.cost());
		assertEquals(2, Scanner.VALUE.tier());
		assertEquals(10000, ScannerRule.CAPACITY);
		assertEquals(50, ScannerRule.LIMIT);
	}

	@Test
	void oreValuesOfThePackConfigInOrder() {
		assertEquals(11, Ore.values().length);
		assertEquals("ores/gold", Ore.GOLD.tagPath());
		assertEquals(3, Ore.GOLD.value());
		assertEquals(4, Ore.IRON.value());
		assertEquals(1, Ore.COAL.value());
		assertEquals(3, Ore.LAPIS.value());
		assertEquals(5, Ore.DIAMOND.value());
		assertEquals(3, Ore.REDSTONE.value());
	}

	@Test
	void copperIsWorthTwoAndAnyOtherOreOne() {
		Ore[] expected = {Ore.GOLD, Ore.IRON, Ore.COAL, Ore.LAPIS, Ore.DIAMOND, Ore.REDSTONE,
				Ore.COPPER, Ore.TIN, Ore.URANIUM, Ore.EMERALD, Ore.OTHER};
		assertArrayEquals(expected, Ore.values());
		assertEquals("ores/copper", Ore.COPPER.tagPath());
		assertEquals(2, Ore.COPPER.value());
		assertEquals("ores/tin", Ore.TIN.tagPath());
		assertEquals(2, Ore.TIN.value());
		assertEquals("ores/uranium", Ore.URANIUM.tagPath());
		assertEquals(4, Ore.URANIUM.value());
		assertEquals("ores/emerald", Ore.EMERALD.tagPath());
		assertEquals(4, Ore.EMERALD.value());
		assertEquals("ores", Ore.OTHER.tagPath());
		assertEquals(1, Ore.OTHER.value());
	}

	@Test
	void theColumnHasTheRightSizeFromThePlayerLayerDown() {
		Set<String> seen = new HashSet<>();
		ScannerRule.scan(Scanner.DENSITY, 100, 10, -50, 0, (x, y, z) -> {
			seen.add(x + "," + y + "," + z);
			return 0;
		});
		assertEquals(11 * 25, seen.size());
		assertEquals(true, seen.contains("98,10,-52"));
		assertEquals(true, seen.contains("102,0,-48"));
		assertEquals(false, seen.contains("100,11,-50"));
		assertEquals(false, seen.contains("100,-1,-50"));
		assertEquals(false, seen.contains("103,5,-50"));
	}

	@Test
	void valueScannerSumsTheValues() {
		// One iron ore in 11 layers of 81 blocks: 1000 * 4 / 891 = 4.48, cut to 4.
		assertEquals(4, ScannerRule.scan(Scanner.VALUE, 0, 10, 0, 0, (x, y, z) -> x == 1 && y == 3 && z == -4 ? 4 : 0));
		// Two diamonds and a coal in one layer of 81: 1000 * 11 / 81 = 135.8.
		assertEquals(135, ScannerRule.scan(Scanner.VALUE, 0, 0, 0, 0,
				(x, y, z) -> x == 0 && z == 0 ? 5 : x == 1 && z == 1 ? 5 : x == 2 && z == 2 ? 1 : 0));
	}

	@Test
	void densityScannerCountsValuableBlocksWhateverTheirValue() {
		// Three ores in one layer of 25 blocks: 1000 * 3 / 25 = 120.
		assertEquals(120, ScannerRule.scan(Scanner.DENSITY, 0, 0, 0, 0,
				(x, y, z) -> x == 0 && z == 0 ? 5 : x == 1 && z == 1 ? 1 : x == -2 && z == 2 ? 3 : 0));
		// A diamond outside the 5 x 5 column does not count.
		assertEquals(0, ScannerRule.scan(Scanner.DENSITY, 0, 0, 0, 0, (x, y, z) -> x == 3 ? 5 : 0));
		// Every block an ore.
		assertEquals(1000, ScannerRule.scan(Scanner.DENSITY, 0, 5, 0, -64, (x, y, z) -> 1));
	}

	@Test
	void nothingScannedGivesZero() {
		assertEquals(0, ScannerRule.scan(Scanner.VALUE, 0, -70, 0, -64, (x, y, z) -> 5));
	}
}
