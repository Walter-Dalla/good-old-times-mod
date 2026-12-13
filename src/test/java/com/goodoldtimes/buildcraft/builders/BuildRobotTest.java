package com.goodoldtimes.buildcraft.builders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.builders.Blueprint.Kind;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild.Mode;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild.Slot;
import com.goodoldtimes.buildcraft.builders.BlueprintBuild.ItemCount;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The robot's queue and pace; the expected ticks were stepped from the reference statements. */
class BuildRobotTest {
	/** Records what the robot did, with the tick; cells named in {@code valid} count as done. */
	private static final class Log implements BuildRobot.Hands<String> {
		final List<String> done = new ArrayList<>();
		final Set<String> valid = new HashSet<>();
		int tick;

		@Override
		public boolean valid(Slot<String> slot) {
			return valid.contains(slot.cell());
		}

		@Override
		public void clear(Slot<String> slot) {
			done.add("clear " + slot.cell() + "@" + tick);
		}

		@Override
		public void useItem(Slot<String> slot) {
			done.add("use " + slot.cell() + "@" + tick);
		}

		@Override
		public void build(Slot<String> slot) {
			done.add("build " + slot.cell() + "@" + tick);
		}

		@Override
		public void postProcess(BlueprintBuild<String> build) {
			done.add("end@" + tick);
		}
	}

	private static Slot<String> build(String name) {
		return new Slot<>(name, 0, 0, 0, Mode.BUILD, null);
	}

	private static void run(BuildRobot<String> robot, Log log, int ticks) {
		for (int t = 0; t < ticks; t++) {
			log.tick++;
			robot.tick(log);
		}
	}

	private static BlueprintBuild<String> anyBuild() {
		return BlueprintBuild.blueprint(new Blueprint<String>(Kind.BLUEPRINT, 1, 1, 1), 0, 0, 0,
				new BlueprintBuild.Cells<>() {
					@Override
					public boolean air(String cell) {
						return false;
					}

					@Override
					public boolean solid(String cell) {
						return true;
					}

					@Override
					public boolean ignored(String cell) {
						return false;
					}

					@Override
					public List<ItemCount> requirements(String cell) {
						return List.of();
					}
				});
	}

	@Test
	void aLoneActionIsDoneTwentyOneTicksAfterItsFirstTick() {
		BuildRobot<String> robot = new BuildRobot<>();
		Log log = new Log();
		robot.schedule(build("a"));
		run(robot, log, 1);
		assertEquals(21, robot.waitTicks());
		run(robot, log, 29);
		assertEquals(List.of("build a@22"), log.done);
		assertTrue(robot.done());
	}

	@Test
	void theWaitIsLoadedFromTheQueueSize() {
		BuildRobot<String> robot = new BuildRobot<>();
		Log log = new Log();
		robot.schedule(build("a"));
		robot.schedule(build("b"));
		robot.schedule(build("c"));
		run(robot, log, 80);
		assertEquals(List.of("build a@20", "build b@41", "build c@63"), log.done);
	}

	@Test
	void aFullQueueGoesFast() {
		BuildRobot<String> robot = new BuildRobot<>();
		Log log = new Log();
		for (int i = 0; i < BuildRobot.MAX_QUEUED; i++) {
			robot.schedule(build("x" + i));
		}
		assertFalse(robot.readyToBuild());
		run(robot, log, 12);
		assertEquals(List.of("build x0@3", "build x1@7", "build x2@12"), log.done);
		assertTrue(robot.readyToBuild());
		assertEquals(17, robot.queued());
	}

	@Test
	void theEndOfABlueprintRunsAtOnceAndLeavesTheWait() {
		BuildRobot<String> robot = new BuildRobot<>();
		Log log = new Log();
		BlueprintBuild<String> finished = anyBuild();
		robot.schedule(build("a"));
		robot.markEndOfBlueprint(finished);
		assertNull(new BuildRobot<String>().target());
		assertEquals("a", robot.target().cell());
		run(robot, log, 30);
		assertEquals(List.of("build a@21", "end@22"), log.done);
		assertEquals(21, robot.waitTicks());
		assertTrue(robot.done());
	}

	@Test
	void eachKindOfSlotDoesItsOwnThing() {
		BuildRobot<String> robot = new BuildRobot<>();
		Log log = new Log();
		log.valid.add("right");
		robot.schedule(new Slot<>("wrong", 0, 0, 0, Mode.CLEAR_IF_INVALID, null));
		robot.schedule(new Slot<>("right", 0, 0, 0, Mode.CLEAR_IF_INVALID, null));
		robot.schedule(new Slot<>("mark", 0, 0, 0, Mode.BUILD, new ItemCount(1, 1)));
		robot.schedule(build("stone"));
		robot.schedule(null);
		assertEquals(4, robot.queued());
		run(robot, log, 200);
		assertEquals(3, log.done.size(), "a clearing of a cell already right does nothing");
		assertTrue(log.done.get(0).startsWith("clear wrong@"));
		assertTrue(log.done.get(1).startsWith("use mark@"));
		assertTrue(log.done.get(2).startsWith("build stone@"));
	}

	@Test
	void readyWhileUnderTwentyAndDoneWhenEmpty() {
		BuildRobot<String> robot = new BuildRobot<>();
		assertTrue(robot.done());
		for (int i = 0; i < BuildRobot.MAX_QUEUED - 1; i++) {
			robot.schedule(build("x"));
		}
		assertTrue(robot.readyToBuild());
		assertFalse(robot.done());
		robot.schedule(build("x"));
		assertFalse(robot.readyToBuild());
		BlueprintBuild<String> finished = anyBuild();
		robot.markEndOfBlueprint(finished);
		assertEquals(21, robot.queued());
		Log log = new Log();
		run(robot, log, 1000);
		assertTrue(robot.done());
		assertEquals(21, log.done.size());
		assertTrue(log.done.get(20).startsWith("end@"));
		assertNull(robot.target());
	}
}
