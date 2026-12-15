package com.goodoldtimes.redpower.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.redpower.world.SickleRule.Cell;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The sickle rule, with no game; the order of the cells was stepped in jshell from the original loops. */
class SickleRuleTest {
	/** Plants in a set; those in {@code stuck} refuse to go. */
	private static final class Field implements SickleRule.World {
		private final Set<Cell> plants = new HashSet<>();
		private final Set<Cell> stuck = new HashSet<>();
		private final List<Cell> dropped = new ArrayList<>();

		@Override
		public boolean isPlant(int x, int y, int z) {
			return plants.contains(new Cell(x, y, z));
		}

		@Override
		public boolean remove(int x, int y, int z) {
			Cell cell = new Cell(x, y, z);
			return !stuck.contains(cell) && plants.remove(cell);
		}

		@Override
		public void drop(int x, int y, int z) {
			Cell cell = new Cell(x, y, z);
			assertFalse(plants.contains(cell), "dropped before it was removed");
			dropped.add(cell);
		}
	}

	@Test
	void cellsAreTheSquareAtTheSameHeightInOrder() {
		assertEquals(List.of(
			new Cell(8, 64, -7), new Cell(8, 64, -6), new Cell(8, 64, -5), new Cell(8, 64, -4), new Cell(8, 64, -3),
			new Cell(9, 64, -7), new Cell(9, 64, -6), new Cell(9, 64, -5), new Cell(9, 64, -4), new Cell(9, 64, -3),
			new Cell(10, 64, -7), new Cell(10, 64, -6), new Cell(10, 64, -5), new Cell(10, 64, -4), new Cell(10, 64, -3),
			new Cell(11, 64, -7), new Cell(11, 64, -6), new Cell(11, 64, -5), new Cell(11, 64, -4), new Cell(11, 64, -3),
			new Cell(12, 64, -7), new Cell(12, 64, -6), new Cell(12, 64, -5), new Cell(12, 64, -4), new Cell(12, 64, -3)
		), SickleRule.cells(10, 64, -5));
	}

	@Test
	void nothingCutCostsNoUse() {
		Field field = new Field();
		assertFalse(SickleRule.harvest(field, 10, 64, -5));
		assertEquals(List.of(), field.dropped);
	}

	/** The broken block itself is already gone, so a full field leaves 24 plants and still answers once. */
	@Test
	void twentyFourPlantsAreCutInOneSwing() {
		Field field = new Field();
		List<Cell> expected = new ArrayList<>(SickleRule.cells(10, 64, -5));
		expected.remove(new Cell(10, 64, -5));
		field.plants.addAll(expected);
		assertTrue(SickleRule.harvest(field, 10, 64, -5));
		assertEquals(24, field.dropped.size());
		assertEquals(expected, field.dropped);
		assertEquals(Set.of(), field.plants);
	}

	/** When the middle cell still holds a plant, it is cut with the others, in its turn. */
	@Test
	void aPlantInTheBrokenCellIsCutToo() {
		Field field = new Field();
		field.plants.addAll(SickleRule.cells(10, 64, -5));
		assertTrue(SickleRule.harvest(field, 10, 64, -5));
		assertEquals(25, field.dropped.size());
		assertEquals(SickleRule.cells(10, 64, -5), field.dropped);
		assertEquals(Set.of(), field.plants);
	}

	@Test
	void otherHeightsAndCellsOutsideTheSquareStay() {
		Field field = new Field();
		Set<Cell> outside = Set.of(new Cell(10, 63, -5), new Cell(10, 65, -5), new Cell(11, 65, -4),
			new Cell(13, 64, -5), new Cell(7, 64, -5), new Cell(10, 64, -2), new Cell(10, 64, -8));
		field.plants.addAll(outside);
		assertFalse(SickleRule.harvest(field, 10, 64, -5));
		assertEquals(outside, field.plants);
		assertEquals(List.of(), field.dropped);
	}

	@Test
	void aPlantThatStaysDropsNothingAndCostsNothing() {
		Field field = new Field();
		field.plants.add(new Cell(9, 64, -5));
		field.stuck.add(new Cell(9, 64, -5));
		assertFalse(SickleRule.harvest(field, 10, 64, -5));
		assertEquals(List.of(), field.dropped);
	}
}
