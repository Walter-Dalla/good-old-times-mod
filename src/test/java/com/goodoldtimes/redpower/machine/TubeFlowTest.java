package com.goodoldtimes.redpower.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.redpower.machine.TubeRouterTest.Cell;
import com.goodoldtimes.redpower.machine.TubeRouterTest.Drawn;
import com.goodoldtimes.redpower.machine.TubeRouterTest.Pile;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Items moving over the maps of {@link TubeRouterTest}, the tubes ticking row by row. The ticks, sides and counts are what
 * the original did in the same scenes, printed by the oracle case redpower-tube.
 */
class TubeFlowTest {
	private static final int NORTH = 2;
	private static final int SOUTH = 3;
	private static final int WEST = 4;

	private static final class Line extends Drawn {
		private final Map<Cell, TubeFlow<Cell, Pile>> flows = new HashMap<>();
		private final Map<Cell, Integer> thrown = new HashMap<>();
		private int ticks;

		Line(String... rows) {
			super(rows);
			tubes().forEach(cell -> flows.put(cell, new TubeFlow<>()));
		}

		TubeFlow<Cell, Pile> at(int x, int z) {
			return flows.get(new Cell(x, 0, z));
		}

		void enter(int x, int z, int side, int count) {
			TubeItem<Pile> item = new TubeItem<>(new Pile(count));
			item.side = side;
			at(x, z).add(item);
		}

		void tick() {
			tubes().forEach(cell -> flows.get(cell).tick(this, cell));
			ticks++;
		}

		void runTo(int tick) {
			while (ticks < tick) {
				tick();
			}
		}

		int got(int x, int z, int roomAtFirst) {
			return roomAtFirst - room.get(new Cell(x, 0, z));
		}

		/** Every item, every counter and the room of every chest. */
		String state() {
			StringBuilder text = new StringBuilder(room.toString());
			for (Cell cell : tubes()) {
				text.append('\n').append(cell).append(" counter ").append(flows.get(cell).lastDir());
				for (TubeItem<Pile> item : flows.get(cell).items()) {
					text.append(" side ").append(item.side).append(" progress ").append(item.progress).append(" scheduled ").append(item.scheduled)
							.append(" mode ").append(item.mode);
				}
			}
			return text.toString();
		}

		/** The only item of a tube, as the oracle prints it. */
		String only(int x, int z) {
			List<TubeItem<Pile>> items = at(x, z).items();
			assertEquals(1, items.size());
			TubeItem<Pile> item = items.getFirst();
			return "side " + item.side + (item.scheduled ? " leaving" : " coming") + " mode " + item.mode + " x" + item.stack.count
					+ " counter " + at(x, z).lastDir();
		}

		@Override
		public void hand(Cell cell, TubeItem<Pile> item) {
			flows.get(cell).add(item);
		}

		@Override
		public void throwUp(Cell cell, Pile stack) {
			thrown.merge(cell, stack.count, Integer::sum);
		}
	}

	private static final int CHEST = 27 * 64;

	@Test
	void itemWithNoWayOutComesBackInFromTheLowestSide() {
		Line line = new Line(
				" + ",
				"+@+");
		line.enter(1, 1, NORTH, 1);
		line.runTo(8);
		assertEquals("side 0 leaving mode 1 x1 counter 4", line.only(1, 1));
		line.runTo(16);
		assertEquals("side 2 coming mode 1 x1 counter 4", line.only(1, 1));
		assertEquals(TubeItem.HALF, line.at(1, 1).items().getFirst().progress);
		line.runTo(17);
		assertEquals("side 4 leaving mode 1 x1 counter 5", line.only(1, 1));
		line.runTo(25);
		assertEquals("side 5 coming mode 1 x1 counter 0", line.only(0, 1));
	}

	@Test
	void refusedItemLeavesByTheCounterSide() {
		Line line = new Line(
				"+@o",
				" + ");
		line.enter(1, 0, SOUTH, 2);
		line.runTo(8);
		assertEquals("side 5 leaving mode 1 x2 counter 4", line.only(1, 0));
		line.runTo(16);
		assertEquals("side 5 coming mode 2 x1 counter 4", line.only(1, 0));
		assertEquals(1, line.got(2, 0, 1));
		line.runTo(24);
		assertEquals("side 4 leaving mode 1 x1 counter 3", line.only(1, 0));
		line.runTo(32);
		assertEquals("side 5 coming mode 1 x1 counter 0", line.only(0, 0));
	}

	/** The second item chooses the chest in the tick that fills it, and goes to the other one after the refusal. */
	@Test
	void centreChoosesBeforeTheDeliveriesOfItsTick() {
		Line line = new Line("o@+C");
		line.enter(1, 0, NORTH, 1);
		line.runTo(8);
		line.enter(1, 0, NORTH, 1);
		line.runTo(16);
		assertEquals("side 4 leaving mode 1 x1 counter 5", line.only(1, 0));
		assertEquals(1, line.got(0, 0, 1));
		line.runTo(24);
		assertEquals("side 4 coming mode 2 x1 counter 5", line.only(1, 0));
		line.runTo(55);
		assertEquals(1, line.got(3, 0, CHEST));
	}

	@Test
	void itemTurnsBackToAChestBehindIt() {
		Line line = new Line(
				" + ",
				"C@+");
		line.enter(1, 1, WEST, 1);
		line.runTo(8);
		assertEquals("side 4 leaving mode 2 x1 counter 0", line.only(1, 1));
		line.runTo(16);
		assertEquals(1, line.got(0, 1, CHEST));
	}

	@Test
	void tubeJoinedToNothingThrowsItsItemOut() {
		Line line = new Line("@");
		line.enter(0, 0, NORTH, 1);
		line.runTo(15);
		assertTrue(line.thrown.isEmpty());
		line.runTo(16);
		assertEquals(Map.of(line.centre, 1), line.thrown);
		assertTrue(line.at(0, 0).items().isEmpty());
	}

	@Test
	void counterSharesTheItemsAndCountsADeadBranch() {
		Line two = new Line(
				"C+@+C",
				"  +  ");
		feed(two, 2, 1);
		assertEquals(33, two.got(0, 0, CHEST));
		assertEquals(31, two.got(4, 0, CHEST));
		Line three = new Line(
				"  +  ",
				"C+@+C",
				"  +  ");
		feed(three, 2, 2);
		assertEquals(21, three.got(0, 1, CHEST));
		assertEquals(43, three.got(4, 1, CHEST));
	}

	/** An item every fourth tick, 64 in all, by the south face of a tube. */
	private static void feed(Line line, int x, int z) {
		for (int n = 0; n < 64; n++) {
			line.runTo(4 * n);
			line.enter(x, z, SOUTH, 1);
		}
		line.runTo(600);
	}

	@Test
	void powerIsLostAtTheCentreAndAtTheEnd() {
		TubeItem<Pile> item = new TubeItem<>(new Pile(1));
		item.power = 2;
		item.progress = TubeItem.HALF - 18;
		assertTrue(item.advance());
		assertEquals(1, item.power);
		assertTrue(item.advance());
		assertEquals(0, item.power);
		assertTrue(item.advance());
		assertEquals(0, item.power);
	}

	/** Saved between two choices of the same junction: the counter decides the side of the item still to come. */
	@Test
	void whatIsSavedGoesOnWhereItStopped() {
		Line line = threeItemsTwoChosen();
		Line undisturbed = threeItemsTwoChosen();
		assertNotEquals(0, line.at(2, 0).lastDir());
		for (Cell cell : line.tubes()) {
			TubeFlow<Cell, Pile> before = line.flows.get(cell);
			TubeFlow<Cell, Pile> after = new TubeFlow<>();
			after.restore(before.items(), before.lastDir());
			line.flows.put(cell, after);
		}
		assertEquals(undisturbed.state(), line.state());
		while (undisturbed.got(0, 0, CHEST) + undisturbed.got(4, 0, CHEST) < 3) {
			undisturbed.tick();
			line.tick();
			assertEquals(undisturbed.state(), line.state());
		}
	}

	private static Line threeItemsTwoChosen() {
		Line line = new Line(
				"C+@+C",
				"  +  ");
		for (int n = 0; n < 3; n++) {
			line.runTo(4 * n);
			line.enter(2, 1, SOUTH, 1);
		}
		line.runTo(30);
		return line;
	}
}
