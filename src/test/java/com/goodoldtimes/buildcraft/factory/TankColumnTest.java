package com.goodoldtimes.buildcraft.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.goodoldtimes.buildcraft.factory.TankColumn.Cell;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The fluid of stacked tanks, filled bottom up and emptied top down, with no game. */
class TankColumnTest {
	@SafeVarargs
	private static List<Cell<String>> column(Cell<String>... cells) {
		return List.of(cells);
	}

	@Test
	void oneBlockHoldsSixteenBuckets() {
		assertEquals(16000, TankColumn.CAPACITY);
	}

	@Test
	void fillStartsAtTheBottomAndSpillsUpAcrossThreeBlocks() {
		List<Cell<String>> column = column(new Cell<>(), new Cell<>(), new Cell<>());
		assertEquals(40000, TankColumn.fill(column, "water", 40000, true));
		assertEquals(16000, column.get(0).amount());
		assertEquals(16000, column.get(1).amount());
		assertEquals(8000, column.get(2).amount());
		assertEquals("water", column.get(2).fluid());
	}

	@Test
	void whatPassesTheTopIsRefused() {
		List<Cell<String>> column = column(new Cell<>("water", 15000), new Cell<>("water", 16000));
		assertEquals(1000, TankColumn.fill(column, "water", 5000, true));
		assertEquals(16000, column.get(0).amount());
		assertEquals(0, TankColumn.fill(column, "water", 1000, true));
	}

	@Test
	void aForeignFluidInTheMiddleTakesNothingAndPassesNothingUp() {
		List<Cell<String>> column = column(new Cell<>("water", 15000), new Cell<>("lava", 1000), new Cell<>());
		assertEquals(1000, TankColumn.fill(column, "water", 5000, true));
		assertEquals(16000, column.get(0).amount());
		assertEquals(1000, column.get(1).amount());
		assertEquals(0, column.get(2).amount());
	}

	@Test
	void aForeignFluidAtTheBottomRefusesEverything() {
		List<Cell<String>> column = column(new Cell<>("lava", 1000), new Cell<>());
		assertEquals(0, TankColumn.fill(column, "water", 1000, true));
		assertNull(column.get(1).fluid());
	}

	@Test
	void emptyStartsAtTheTopAndGoesDown() {
		List<Cell<String>> column = column(new Cell<>("water", 16000), new Cell<>("water", 3000), new Cell<>());
		TankColumn.Drained<String> drained = TankColumn.empty(column, 5000, true);
		assertEquals(new TankColumn.Drained<>("water", 5000), drained);
		assertEquals(0, column.get(1).amount());
		assertNull(column.get(1).fluid());
		assertEquals(14000, column.get(0).amount());
	}

	@Test
	void emptyGivesWhatThereIsWhenLessIsHeld() {
		List<Cell<String>> column = column(new Cell<>("water", 500));
		assertEquals(new TankColumn.Drained<>("water", 500), TankColumn.empty(column, 1000, true));
		assertEquals(new TankColumn.Drained<String>(null, 0), TankColumn.empty(column, 1000, true));
	}

	@Test
	void emptyGivesTheTopFluidAndStopsAtAnotherOne() {
		List<Cell<String>> column = column(new Cell<>("lava", 4000), new Cell<>("water", 1000));
		assertEquals(new TankColumn.Drained<>("water", 1000), TankColumn.empty(column, 3000, true));
		assertEquals(4000, column.get(0).amount());
	}

	@Test
	void simulationLeavesTheColumnUntouched() {
		List<Cell<String>> column = column(new Cell<>("water", 10000), new Cell<>());
		assertEquals(20000, TankColumn.fill(column, "water", 20000, false));
		assertEquals(new TankColumn.Drained<>("water", 6000), TankColumn.empty(column, 6000, false));
		assertEquals(10000, column.get(0).amount());
		assertEquals(0, column.get(1).amount());
		assertNull(column.get(1).fluid());
	}

	@Test
	void aBlockLoadedWithNoFluidHoldsNothing() {
		Cell<String> cell = new Cell<>(null, 7000);
		assertEquals(0, cell.amount());
		assertNull(cell.fluid());
	}

	@Test
	void theColumnReadsAsOneTank() {
		List<Cell<String>> column = column(new Cell<>("water", 16000), new Cell<>("water", 2000), new Cell<>());
		assertEquals(new TankColumn.Contents<>("water", 18000, 48000), TankColumn.contents(column));
	}
}
