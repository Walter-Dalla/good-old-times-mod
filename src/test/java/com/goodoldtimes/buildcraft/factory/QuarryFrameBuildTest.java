package com.goodoldtimes.buildcraft.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Looking;
import com.goodoldtimes.buildcraft.factory.QuarryFrameBuild.Action;
import com.goodoldtimes.buildcraft.factory.QuarryFrameBuild.Kind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The frame phase of the quarry, stepped tick by tick against a map of blocks. */
class QuarryFrameBuildTest {
	/** A small world: every cell not in the map is air. */
	private static final class World implements QuarryFrameBuild.Cells {
		final Map<Cell, String> blocks = new HashMap<>();

		String at(int x, int y, int z) {
			return blocks.getOrDefault(new Cell(x, y, z), "air");
		}

		@Override
		public DigKind kind(int x, int y, int z) {
			return switch (at(x, y, z)) {
				case "air", "water" -> DigKind.SOFT;
				case "bedrock", "lava" -> DigKind.BLOCKING;
				default -> DigKind.SOLID;
			};
		}

		@Override
		public boolean isFrame(int x, int y, int z) {
			return at(x, y, z).equals("frame");
		}

		@Override
		public boolean isAir(int x, int y, int z) {
			return at(x, y, z).equals("air");
		}

		void apply(Action action) {
			Cell cell = new Cell(action.x(), action.y(), action.z());
			if (action.kind() == Kind.PLACE_FRAME) {
				blocks.put(cell, "frame");
			} else {
				blocks.remove(cell);
			}
		}
	}

	private record Done(int tick, Action action) {
	}

	/** Runs the phase with a store kept full; the work, then the queue, as each game tick does. */
	private static List<Done> run(QuarryFrameBuild build, World world, int maxTicks) {
		MjBuffer store = new MjBuffer(25, 25, 25, 7000, 0, 1);
		List<Done> done = new ArrayList<>();
		for (int t = 0; t < maxTicks && !build.done(); t++) {
			store.setStored(7000);
			store.tick(t, () -> build.work(store, world));
			assertTrue(build.queued().size() <= QuarryFrameBuild.MAX_QUEUED);
			Action action = build.tick(world);
			if (action != null) {
				world.apply(action);
				done.add(new Done(t, action));
			}
		}
		return done;
	}

	private static String trace(List<Done> done, QuarryArea box) {
		StringBuilder out = new StringBuilder();
		for (Done d : done) {
			char kind = switch (d.action().kind()) {
				case CLEAR -> 'C';
				case PLACE_FRAME -> 'F';
				case EMPTY -> 'E';
			};
			out.append(d.tick()).append(':').append(kind).append(d.action().x() - box.xMin())
					.append(d.action().y() - box.yMin()).append(d.action().z() - box.zMin()).append(' ');
		}
		return out.toString().trim();
	}

	@Test
	void anEmptyWorldPlaces92FramesAndClearsNothing() {
		QuarryArea box = QuarryArea.defaultBox(0, 64, 0, Looking.POSITIVE_X);
		World world = new World();
		List<Done> done = run(new QuarryFrameBuild(box), world, 100_000);
		assertEquals(92, done.size());
		assertTrue(done.stream().allMatch(d -> d.action().kind() == Kind.PLACE_FRAME));
		assertEquals(new HashSet<>(box.frameCells()),
				new HashSet<>(done.stream().map(d -> new Cell(d.action().x(), d.action().y(), d.action().z())).toList()));
	}

	@Test
	void aPieceIsMissingWhenAnyFrameCellHoldsSomethingElse() {
		QuarryArea box = QuarryArea.defaultBox(0, 64, 0, Looking.POSITIVE_X);
		World world = new World();
		run(new QuarryFrameBuild(box), world, 100_000);
		assertFalse(QuarryFrameBuild.pieceMissing(box, world));
		world.blocks.put(new Cell(box.xMin() + 1, box.yMin() + 1, box.zMin() + 1), "stone");
		assertFalse(QuarryFrameBuild.pieceMissing(box, world), "a block inside the box is not a missing piece");
		for (Cell cell : box.frameCells()) {
			world.blocks.remove(cell);
			assertTrue(QuarryFrameBuild.pieceMissing(box, world), "no piece at " + cell);
			world.blocks.put(cell, "stone");
			assertTrue(QuarryFrameBuild.pieceMissing(box, world), "stone at " + cell);
			world.blocks.put(cell, "frame");
		}
	}

	@Test
	void theOrderAndTheWaitFollowTheOriginal() {
		// expected from a jshell stepping of the blueprint lists, the robot's queue and its wait,
		// box 3 x 5 x 3, stone at (1, 2, 1), water at (1, 1, 1)
		QuarryArea box = new QuarryArea(10, -3, -20, 12, 1, -18);
		World world = new World();
		world.blocks.put(new Cell(11, -1, -19), "stone");
		world.blocks.put(new Cell(11, -2, -19), "water");
		QuarryFrameBuild build = new QuarryFrameBuild(box);
		List<Done> done = run(build, world, 2000);
		assertEquals("21:C121 24:F000 27:F001 30:F002 33:F100 36:F102 39:F200 42:F201 45:F202 48:F010 "
				+ "51:F012 54:E111 58:F210 63:F212 69:F020 76:F022 84:E121 93:F220 103:F222 114:F030 "
				+ "126:F032 139:F230 153:F232 168:F040 184:F041 201:F042 219:F140 238:F142 258:F240 "
				+ "279:F241 301:F242", trace(done, box));
		assertTrue(build.done());
		assertEquals("air", world.at(11, -2, -19));
	}

	@Test
	void aSolidCellIsClearedBeforeAnyFrame() {
		QuarryArea box = QuarryArea.defaultBox(0, 64, 0, Looking.POSITIVE_X);
		World world = new World();
		world.blocks.put(new Cell(5, 66, 0), "stone");
		world.blocks.put(new Cell(6, 64, 1), "bedrock");
		List<Done> done = run(new QuarryFrameBuild(box), world, 100_000);
		assertEquals(Kind.CLEAR, done.get(0).action().kind());
		assertEquals(Kind.CLEAR, done.get(1).action().kind());
		assertEquals(new Cell(5, 66, 0), new Cell(done.get(0).action().x(), done.get(0).action().y(), done.get(0).action().z()));
		assertEquals(Kind.PLACE_FRAME, done.get(2).action().kind());
		assertEquals("air", world.at(6, 64, 1));
	}

	@Test
	void softCellsAreSkippedByTheClearListAndEmptiedByTheBuildList() {
		QuarryArea box = new QuarryArea(0, 0, 0, 2, 4, 2);
		World world = new World();
		world.blocks.put(new Cell(1, 3, 1), "water");
		world.blocks.put(new Cell(0, 2, 0), "water");
		List<Done> done = run(new QuarryFrameBuild(box), world, 2000);
		assertTrue(done.stream().noneMatch(d -> d.action().kind() == Kind.CLEAR));
		List<Action> actions = done.stream().map(Done::action).toList();
		int emptied = actions.indexOf(new Action(Kind.EMPTY, 1, 3, 1));
		assertTrue(emptied > 0);
		assertEquals(new Action(Kind.PLACE_FRAME, 0, 3, 2), actions.get(emptied - 1));
		assertEquals(new Action(Kind.PLACE_FRAME, 2, 3, 0), actions.get(emptied + 1));
		assertTrue(actions.contains(new Action(Kind.PLACE_FRAME, 0, 2, 0)));
		assertEquals("air", world.at(1, 3, 1));
	}

	@Test
	void theQueueNeverPassesTwentyAndTheEnergyIsTakenEvenWhenFull() {
		QuarryArea box = QuarryArea.defaultBox(0, 64, 0, Looking.POSITIVE_X);
		World world = new World();
		QuarryFrameBuild build = new QuarryFrameBuild(box);
		MjBuffer store = new MjBuffer(25, 25, 25, 7000, 0, 1);
		for (int t = 0; t < 60; t++) {
			store.setStored(100);
			assertTrue(build.work(store, world));
			assertEquals(75, store.stored());
			assertTrue(build.queued().size() <= QuarryFrameBuild.MAX_QUEUED);
		}
		assertEquals(QuarryFrameBuild.MAX_QUEUED, build.queued().size());
	}

	@Test
	void withoutTwentyFiveMjNothingHappens() {
		QuarryFrameBuild build = new QuarryFrameBuild(new QuarryArea(0, 0, 0, 2, 4, 2));
		MjBuffer store = new MjBuffer(25, 25, 25, 7000, 0, 1);
		store.setStored(24.5f);
		assertFalse(build.work(store, new World()));
		assertEquals(24.5f, store.stored());
		assertEquals(0, build.clearIndex());
		assertNull(build.tick(new World()));
	}

	@Test
	void theWaitStartsAtTwentyOneForOneQueuedThenCounts() {
		QuarryArea box = new QuarryArea(0, 0, 0, 2, 4, 2);
		World world = new World();
		world.blocks.put(new Cell(1, 4, 1), "stone");
		QuarryFrameBuild build = new QuarryFrameBuild(box);
		MjBuffer store = new MjBuffer(25, 25, 25, 7000, 0, 1);
		store.setStored(25);
		build.work(store, world);
		assertEquals(1, build.queued().size());
		assertNull(build.tick(world));
		assertEquals(21, build.waitTicks());
		for (int i = 20; i >= 1; i--) {
			assertNull(build.tick(world));
			assertEquals(i, build.waitTicks());
		}
		assertEquals(new Action(Kind.CLEAR, 1, 4, 1), build.tick(world));
		assertEquals(0, build.waitTicks());
	}

	@Test
	void aClearingWhoseBlockWentAwayIsDropped() {
		QuarryArea box = new QuarryArea(0, 0, 0, 2, 4, 2);
		World world = new World();
		world.blocks.put(new Cell(1, 4, 1), "stone");
		QuarryFrameBuild build = new QuarryFrameBuild(box);
		MjBuffer store = new MjBuffer(25, 25, 25, 7000, 0, 1);
		store.setStored(25);
		build.work(store, world);
		world.blocks.clear();
		for (int i = 0; i < 22; i++) {
			assertNull(build.tick(world));
		}
		assertTrue(build.queued().isEmpty());
	}

	@Test
	void doneOnlyAfterTheLastActionAndThenItTakesNoEnergy() {
		QuarryArea box = new QuarryArea(0, 0, 0, 2, 4, 2);
		World world = new World();
		QuarryFrameBuild build = new QuarryFrameBuild(box);
		MjBuffer store = new MjBuffer(25, 25, 25, 7000, 0, 1);
		int t = 0;
		while (build.queued().size() != 1 || build.clearIndex() < 45 || build.buildIndex() < 45) {
			store.setStored(7000);
			store.tick(t++, () -> build.work(store, world));
			Action action = build.tick(world);
			if (action != null) {
				world.apply(action);
			}
			assertFalse(build.done());
		}
		Action last = null;
		while (last == null) {
			assertFalse(build.done());
			last = build.tick(world);
		}
		assertEquals(new Action(Kind.PLACE_FRAME, 2, 4, 2), last);
		assertTrue(build.done());
		store.setStored(100);
		assertFalse(build.work(store, world));
		assertEquals(100, store.stored());
	}

	@Test
	void aLoadedBuildGoesOnFromItsSavedState() {
		QuarryArea box = new QuarryArea(0, 0, 0, 2, 4, 2);
		World world = new World();
		QuarryFrameBuild first = new QuarryFrameBuild(box);
		World copy = new World();
		List<Done> all = run(new QuarryFrameBuild(box), copy, 2000);
		MjBuffer store = new MjBuffer(25, 25, 25, 7000, 0, 1);
		int t = 0;
		List<Done> done = new ArrayList<>();
		for (; t < 50; t++) {
			store.setStored(7000);
			store.tick(t, () -> first.work(store, world));
			Action action = first.tick(world);
			if (action != null) {
				world.apply(action);
				done.add(new Done(t, action));
			}
		}
		QuarryFrameBuild loaded = new QuarryFrameBuild(box, first.clearIndex(), first.buildIndex(), first.queued(),
				first.waitTicks());
		for (; t < 2000 && !loaded.done(); t++) {
			store.setStored(7000);
			store.tick(t, () -> loaded.work(store, world));
			Action action = loaded.tick(world);
			if (action != null) {
				world.apply(action);
				done.add(new Done(t, action));
			}
		}
		assertEquals(all, done);
	}
}
