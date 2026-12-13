package com.goodoldtimes.ic2.reactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The reactor grid and the wear rule. */
class ReactorGridTest {
	private final ReactorGrid grid = new ReactorGrid();

	@Test
	void holdsFiftyFourPlaces() {
		assertEquals(54, ReactorGrid.CELLS);
		for (int y = 0; y < 6; y++) {
			for (int x = 0; x < 9; x++) {
				ReactorGrid.Cell cell = ReactorGrid.Cell.of(ReactorPart.ICE);
				grid.set(x, y, cell);
				assertSame(cell, grid.get(x, y));
			}
		}
	}

	@ParameterizedTest
	@CsvSource({ "-1,0", "9,0", "0,-1", "0,6", "9,6" })
	void outsideIsNullAndIgnoresSet(int x, int y) {
		grid.set(x, y, ReactorGrid.Cell.of(ReactorPart.URANIUM_CELL));
		assertNull(grid.get(x, y));
		grid.damage(x, y, 5);
	}

	@Test
	void emptyPlaceIsNull() {
		assertNull(grid.get(4, 3));
		grid.set(4, 3, ReactorGrid.Cell.of(ReactorPart.ICE));
		grid.set(4, 3, null);
		assertNull(grid.get(4, 3));
	}

	@Test
	void wearAddsDamage() {
		grid.set(2, 1, ReactorGrid.Cell.of(ReactorPart.COOLANT_CELL));
		grid.damage(2, 1, 10);
		grid.damage(2, 1, 4);
		assertEquals(14, grid.get(2, 1).damage());
		grid.damage(2, 1, -6);
		assertEquals(8, grid.get(2, 1).damage());
		assertEquals(1, grid.get(2, 1).count());
	}

	@Test
	void damageAtTheMaximumKeepsTheItem() {
		grid.set(0, 0, new ReactorGrid.Cell(ReactorPart.URANIUM_CELL, 9999, 1));
		grid.damage(0, 0, 1);
		assertEquals(10000, grid.get(0, 0).damage());
		assertEquals(1, grid.get(0, 0).count());
	}

	@Test
	void damagePastTheMaximumLosesOneItemAndResets() {
		grid.set(0, 0, new ReactorGrid.Cell(ReactorPart.REACTOR_PLATING, 9995, 3));
		grid.damage(0, 0, 10);
		assertEquals(0, grid.get(0, 0).damage());
		assertEquals(2, grid.get(0, 0).count());
	}

	@Test
	void countNeverGoesBelowZeroAndTheCellStays() {
		grid.set(0, 0, new ReactorGrid.Cell(ReactorPart.HEAT_DISPERSER, 10000, 0));
		grid.damage(0, 0, 1);
		assertEquals(0, grid.get(0, 0).count());
		assertEquals(0, grid.get(0, 0).damage());
	}

	@Test
	void repairBelowZeroIsKept() {
		grid.set(0, 0, new ReactorGrid.Cell(ReactorPart.DEPLETED_ISOTOPE_CELL, 1, 1));
		grid.damage(0, 0, -2);
		assertEquals(-1, grid.get(0, 0).damage());
	}

	@Test
	void partsThatNeverWearAreLeftAlone() {
		grid.set(5, 5, new ReactorGrid.Cell(ReactorPart.RE_ENRICHED_URANIUM_CELL, 0, 1));
		grid.damage(5, 5, 20000);
		assertEquals(0, grid.get(5, 5).damage());
		assertEquals(1, grid.get(5, 5).count());
	}

	@Test
	void tableOfParts() {
		assertEquals(11, ReactorPart.values().length);
		for (ReactorPart part : new ReactorPart[] { ReactorPart.URANIUM_CELL, ReactorPart.COOLANT_CELL,
				ReactorPart.REACTOR_PLATING, ReactorPart.HEAT_DISPERSER, ReactorPart.DEPLETED_ISOTOPE_CELL }) {
			assertEquals(10000, part.maxDamage(), part.name());
		}
		for (ReactorPart part : new ReactorPart[] { ReactorPart.RE_ENRICHED_URANIUM_CELL,
				ReactorPart.NEAR_DEPLETED_URANIUM_CELL, ReactorPart.ICE, ReactorPart.WATER_BUCKET,
				ReactorPart.LAVA_BUCKET, ReactorPart.EMPTY_BUCKET }) {
			assertEquals(0, part.maxDamage(), part.name());
		}
	}

	@Test
	void ruleHoldsTheStateAndASizeFromThreeToNine() {
		ReactorRule rule = new ReactorRule(new Random(1));
		assertEquals(0, rule.heat());
		assertEquals(0, rule.output());
		assertEquals(9, rule.size());
		rule.setSize(3);
		assertEquals(3, rule.size());
		assertThrows(IllegalArgumentException.class, () -> rule.setSize(2));
		assertThrows(IllegalArgumentException.class, () -> rule.setSize(10));
	}
}
