package com.goodoldtimes.buildcraft.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Expected numbers stepped from the reference in jshell (column of stone with air at 8 and bedrock at 3). */
class MiningWellRuleTest {
	private static final int WELL_Y = 10;

	private enum Cell { AIR, STONE, PIPE, BEDROCK }

	/** A column from y = 0 (the bottom of the world) up to the well; each block drops its own name, stone twice when asked. */
	private static final class FakeShaft implements MiningWellRule.Shaft<String> {
		final Map<Integer, Cell> cells = new HashMap<>();
		final List<Integer> placed = new ArrayList<>();
		int dropsPerBlock = 1;

		FakeShaft() {
			for (int y = 0; y < WELL_Y; y++) {
				cells.put(y, Cell.STONE);
			}
		}

		@Override
		public boolean isPipe(int y) {
			return cells.get(y) == Cell.PIPE;
		}

		@Override
		public boolean belowWorld(int y) {
			return y < 0;
		}

		@Override
		public boolean blocking(int y) {
			return cells.get(y) == Cell.BEDROCK;
		}

		@Override
		public List<String> drops(int y) {
			Cell cell = cells.get(y);
			List<String> drops = new ArrayList<>();
			if (cell != Cell.AIR) {
				for (int i = 0; i < dropsPerBlock; i++) {
					drops.add(cell + "@" + y);
				}
			}
			return drops;
		}

		@Override
		public void placePipe(int y) {
			cells.put(y, Cell.PIPE);
			placed.add(y);
		}
	}

	private final MiningWellRule rule = new MiningWellRule();
	private final MjBuffer buffer = MiningWellRule.newBuffer();
	private final FakeShaft shaft = new FakeShaft();
	private final List<String> out = new ArrayList<>();
	private long time;

	private boolean tick() {
		time++;
		return buffer.tick(time, () -> rule.work(buffer, WELL_Y, shaft, out::add));
	}

	private void fill(float mj) {
		buffer.receive(mj, MjSide.UP);
	}

	@Test
	void theStoreHasTheWellsValues() {
		assertEquals(25, buffer.minReceived());
		assertEquals(25, buffer.maxReceived());
		assertEquals(25, buffer.minActivation());
		assertEquals(1000, buffer.capacity());
	}

	@Test
	void digsOneCellPerWorkingTickAndSpendsTwentyFiveEach() {
		shaft.cells.put(8, Cell.AIR);
		shaft.cells.put(3, Cell.BEDROCK);
		fill(1000);
		float[] stored = {975, 950, 925, 900, 875, 850};
		for (int t = 0; t < 6; t++) {
			assertTrue(tick());
			assertEquals(stored[t], buffer.stored());
			assertEquals(t + 1, shaft.placed.size());
			assertTrue(rule.digging());
			assertEquals(25, rule.powerRequest());
		}
		assertEquals(List.of(9, 8, 7, 6, 5, 4), shaft.placed);
		assertEquals(List.of("STONE@9", "STONE@7", "STONE@6", "STONE@5", "STONE@4"), out);
	}

	@Test
	void passesItsOwnPipes() {
		shaft.cells.put(9, Cell.PIPE);
		shaft.cells.put(8, Cell.PIPE);
		fill(25);
		tick();
		assertEquals(List.of(7), shaft.placed);
		assertEquals(List.of("STONE@7"), out);
	}

	@Test
	void airCostsTwentyFiveAndGivesNoDrop() {
		shaft.cells.put(9, Cell.AIR);
		fill(40);
		tick();
		assertEquals(List.of(9), shaft.placed);
		assertEquals(List.of(), out);
		assertEquals(15, buffer.stored());
	}

	@Test
	void everyStackABlockDropsIsSentOut() {
		shaft.dropsPerBlock = 3;
		fill(25);
		tick();
		assertEquals(List.of("STONE@9", "STONE@9", "STONE@9"), out);
	}

	@Test
	void theDropsAreTakenBeforeThePipeReplacesTheBlock() {
		fill(25);
		tick();
		assertEquals(List.of("STONE@9"), out);
		assertEquals(Cell.PIPE, shaft.cells.get(9));
	}

	@Test
	void stopsOnABlockingBlockAndAsksNoMoreAfter() {
		shaft.cells.put(9, Cell.PIPE);
		shaft.cells.put(8, Cell.BEDROCK);
		fill(100);
		tick();
		assertFalse(rule.digging());
		assertEquals(0, rule.powerRequest());
		assertEquals(75, buffer.stored());
		assertEquals(List.of(), shaft.placed);
		assertEquals(List.of(), out);
	}

	@Test
	void aStoppedWellStillPaysOnEachWorkingTickAndDigsAgainOnceTheCellIsFree() {
		shaft.cells.put(8, Cell.AIR);
		shaft.cells.put(3, Cell.BEDROCK);
		fill(1000);
		for (int t = 0; t < 7; t++) {
			tick();
		}
		assertFalse(rule.digging());
		assertEquals(825, buffer.stored());
		float[] stored = {800, 775, 750};
		for (float expected : stored) {
			assertTrue(tick());
			assertEquals(expected, buffer.stored());
			assertEquals(0, rule.powerRequest());
		}
		assertEquals(List.of(9, 8, 7, 6, 5, 4), shaft.placed);
		shaft.cells.put(3, Cell.STONE);
		tick();
		assertEquals(725, buffer.stored());
		assertEquals(List.of(9, 8, 7, 6, 5, 4, 3), shaft.placed);
		assertFalse(rule.digging());
		assertEquals(0, rule.powerRequest());
	}

	@Test
	void stopsAtTheBottomOfTheWorld() {
		for (int y = 0; y < WELL_Y; y++) {
			shaft.cells.put(y, Cell.PIPE);
		}
		fill(25);
		tick();
		assertFalse(rule.digging());
		assertEquals(0, rule.powerRequest());
		assertEquals(0, buffer.stored());
		assertEquals(List.of(), shaft.placed);
	}

	@Test
	void belowTwentyFiveNothingHappens() {
		fill(24);
		assertFalse(tick());
		rule.work(buffer, WELL_Y, shaft, out::add);
		assertEquals(24, buffer.stored());
		assertEquals(List.of(), shaft.placed);
		assertTrue(rule.digging());
	}

	@Test
	void aNewWellDigsAndAsksForItsMaximum() {
		assertTrue(rule.digging());
		assertEquals(25, rule.powerRequest());
	}
}
