package com.goodoldtimes.buildcraft.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.factory.LiquidPumpRule.Cell;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The pump stepped tick by tick over a fake world. The tube's tick counts come from a jshell
 * script that steps the reference descent statement.
 */
class LiquidPumpRuleTest {
	/** Cells holding a fluid (source or flowing), solid cells, and the order sources were removed. */
	private static final class FakeLevel implements LiquidPumpRule.Level<String> {
		final Map<Cell, String> fluids = new HashMap<>();
		final Set<Cell> sources = new HashSet<>();
		final Set<Cell> solids = new HashSet<>();
		final List<Cell> removed = new ArrayList<>();

		FakeLevel addSource(int x, int y, int z) {
			Cell cell = new Cell(x, y, z);
			fluids.put(cell, "water");
			sources.add(cell);
			return this;
		}

		FakeLevel addFlowing(int x, int y, int z) {
			fluids.put(new Cell(x, y, z), "water");
			return this;
		}

		@Override
		public String fluid(int x, int y, int z) {
			return fluids.get(new Cell(x, y, z));
		}

		@Override
		public boolean source(int x, int y, int z) {
			return sources.contains(new Cell(x, y, z));
		}

		@Override
		public boolean air(int x, int y, int z) {
			Cell cell = new Cell(x, y, z);
			return !fluids.containsKey(cell) && !solids.contains(cell);
		}

		@Override
		public void remove(int x, int y, int z) {
			Cell cell = new Cell(x, y, z);
			fluids.remove(cell);
			sources.remove(cell);
			removed.add(cell);
		}

		@Override
		public int minY() {
			return 0;
		}
	}

	private static final LiquidPumpRule.Outlet<String> NOBODY = (side, fluid, amount) -> 0;
	private static final LiquidPumpRule.Outlet<String> EVERYBODY = (side, fluid, amount) -> amount;

	/** A pump at (0, 70, 0) with its tube already down at {@code aim}. */
	private static LiquidPumpRule<String> pumpAimedAt(int aim) {
		LiquidPumpRule<String> pump = new LiquidPumpRule<>(0, 70, 0);
		pump.load(aim, aim, null, 0);
		return pump;
	}

	@Test
	void theTubeGoesDownOneHundredthABlockPerTick() {
		FakeLevel level = new FakeLevel().addSource(0, 60, 0);
		LiquidPumpRule<String> pump = new LiquidPumpRule<>(0, 64, 0);
		pump.tick(0, level, NOBODY);
		assertEquals(60, pump.aimY());
		assertEquals(64.0, pump.tubeY());
		for (long t = 1; t <= 399; t++) {
			pump.tick(t, level, NOBODY);
		}
		assertTrue(pump.tubeY() - 60 > 0.01);
		pump.tick(400, level, NOBODY);
		assertTrue(pump.tubeY() - 60 <= 0.01);
		pump.tick(500, level, NOBODY);
		assertEquals(List.of(new Cell(0, 60, 0)), pump.queued());
	}

	@Test
	void oneSourceCostsTenMjAndGivesOneBucket() {
		FakeLevel level = new FakeLevel().addSource(0, 60, 0);
		LiquidPumpRule<String> pump = pumpAimedAt(60);
		pump.tick(100, level, NOBODY);
		pump.store().receive(9, MjSide.UP);
		pump.tick(101, level, NOBODY);
		assertEquals(0, pump.internal());
		assertEquals(9, pump.store().stored());
		pump.store().receive(5, MjSide.UP);
		pump.tick(102, level, NOBODY);
		assertEquals(1000, pump.internal());
		assertEquals("water", pump.fluid());
		assertEquals(4, pump.store().stored());
		assertEquals(List.of(new Cell(0, 60, 0)), level.removed);
		assertEquals(List.of(), pump.queued());
		assertEquals(10, pump.store().powerRequest());
	}

	@Test
	void theHighestLayerGoesFirstAndInsideALayerTheLastFound() {
		FakeLevel level = new FakeLevel().addSource(0, 60, 0).addSource(1, 60, 0).addSource(0, 61, 0).addSource(1, 61, 0);
		LiquidPumpRule<String> pump = pumpAimedAt(60);
		pump.tick(100, level, NOBODY);
		List<Cell> order = List.of(new Cell(1, 61, 0), new Cell(0, 61, 0), new Cell(1, 60, 0), new Cell(0, 60, 0));
		assertEquals(order, pump.queued());
		for (long t = 101; t <= 104; t++) {
			pump.store().receive(10, MjSide.UP);
			pump.tick(t, level, EVERYBODY);
		}
		assertEquals(order, level.removed);
	}

	@Test
	void cellsPastSixtyFourBlocksAreNotTaken() {
		FakeLevel level = new FakeLevel();
		for (int x = 0; x <= 70; x++) {
			level.addSource(x, 60, 0);
		}
		LiquidPumpRule<String> pump = pumpAimedAt(60);
		pump.tick(100, level, NOBODY);
		assertEquals(65, pump.queued().size());
		assertEquals(new Cell(64, 60, 0), pump.queued().getFirst());
	}

	@Test
	void flowingCellsAreWalkedThroughButNotQueued() {
		FakeLevel level = new FakeLevel().addFlowing(0, 60, 0).addFlowing(1, 60, 0).addSource(2, 60, 0);
		LiquidPumpRule<String> pump = pumpAimedAt(60);
		pump.tick(100, level, NOBODY);
		assertEquals(List.of(new Cell(2, 60, 0)), pump.queued());
	}

	@Test
	void aFlowingStartCellAloneQueuesNothing() {
		FakeLevel level = new FakeLevel().addFlowing(0, 60, 0);
		LiquidPumpRule<String> pump = new LiquidPumpRule<>(0, 70, 0);
		pump.tick(100, level, NOBODY);
		assertEquals(60, pump.aimY());
		pump.load(60, 60, null, 0);
		pump.tick(200, level, NOBODY);
		assertEquals(List.of(), pump.queued());
		assertEquals(60, pump.aimY());
	}

	@Test
	void theLookDownStopsAtASolidBlock() {
		FakeLevel level = new FakeLevel().addSource(0, 60, 0);
		level.solids.add(new Cell(0, 65, 0));
		LiquidPumpRule<String> pump = new LiquidPumpRule<>(0, 70, 0);
		pump.tick(100, level, NOBODY);
		assertEquals(70, pump.aimY());
	}

	@Test
	void theSearchRunsOnlyEveryHundredTicks() {
		FakeLevel level = new FakeLevel().addSource(0, 60, 0);
		LiquidPumpRule<String> pump = new LiquidPumpRule<>(0, 70, 0);
		pump.tick(99, level, NOBODY);
		assertEquals(70, pump.aimY());
		pump.tick(100, level, NOBODY);
		assertEquals(60, pump.aimY());
	}

	@Test
	void aStaleHeadIsGoneAfterTheNextRebuild() {
		FakeLevel level = new FakeLevel().addSource(0, 60, 0).addSource(1, 60, 0);
		LiquidPumpRule<String> pump = pumpAimedAt(60);
		pump.tick(100, level, NOBODY);
		assertEquals(new Cell(1, 60, 0), pump.queued().getFirst());
		level.sources.remove(new Cell(1, 60, 0));
		pump.store().receive(10, MjSide.UP);
		pump.tick(101, level, NOBODY);
		assertEquals(0, pump.internal());
		pump.tick(200, level, NOBODY);
		assertEquals(List.of(new Cell(0, 60, 0)), pump.queued());
	}

	@Test
	void outputGoesDownUpNorthSouthWestEastEachTakingWhatItCan() {
		LiquidPumpRule<String> pump = pumpAimedAt(70);
		pump.load(70, 70, "water", 1000);
		Map<MjSide, Integer> takes = Map.of(MjSide.UP, 300, MjSide.SOUTH, 500, MjSide.WEST, 1000);
		List<String> offers = new ArrayList<>();
		pump.tick(1, new FakeLevel(), (side, fluid, amount) -> {
			offers.add(side + " " + amount);
			return Math.min(amount, takes.getOrDefault(side, 0));
		});
		assertEquals(List.of("DOWN 1000", "UP 1000", "NORTH 700", "SOUTH 700", "WEST 200"), offers);
		assertEquals(0, pump.internal());
	}

	@Test
	void nothingIsOfferedWhileTheTubeMoves() {
		LiquidPumpRule<String> pump = new LiquidPumpRule<>(0, 70, 0);
		pump.load(70, 60, "water", 1000);
		pump.tick(1, new FakeLevel(), EVERYBODY);
		assertEquals(1000, pump.internal());
		assertEquals(70 - LiquidPumpRule.TUBE_STEP, pump.tubeY());
	}
}
