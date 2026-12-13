package com.goodoldtimes.buildcraft.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Looking;
import org.junit.jupiter.api.Test;

/**
 * The quarry's arm. The expected numbers come from a jshell stepping of the original's
 * setTarget, doMove, the quarry tick's energy lines and the store's use, from the head's start
 * over the default box of a quarry at (0, 64, 0) looking +X: (1.75, 66.25, -4.25).
 */
class QuarryArmTest {
	private static final QuarryArea BOX = QuarryArea.defaultBox(0, 64, 0, Looking.POSITIVE_X);

	private static MjBuffer store(float stored) {
		MjBuffer store = new MjBuffer(QuarryArm.DIG_MIN_RECEIVED, QuarryArm.DIG_MAX_RECEIVED, QuarryArm.DIG_ACTIVATION,
				QuarryArm.CAPACITY, 0, 1);
		store.setStored(stored);
		return store;
	}

	/** An arm sent to dig {@code cell}, through the scan, as the quarry does. */
	private static QuarryArm armTowards(Cell cell) {
		QuarryArm arm = new QuarryArm(BOX, 64);
		arm.start();
		QuarryScan scan = new QuarryScan(BOX, 64, cell.y());
		assertTrue(arm.work(scan, (x, y, z) -> x == cell.x() && y == cell.y() && z == cell.z() ? DigKind.SOLID : DigKind.SOFT));
		return arm;
	}

	private record Run(int ticks, int moves, Cell reached) {
	}

	private static Run run(QuarryArm arm, MjBuffer store, int maxTicks) {
		int moves = 0;
		for (int t = 0; t < maxTicks; t++) {
			Cell reached = arm.tick(store);
			if (arm.speed() > 0) {
				moves++;
			}
			if (reached != null) {
				return new Run(t + 1, moves, reached);
			}
		}
		return new Run(maxTicks, moves, null);
	}

	@Test
	void theHeadStartsOverTheFirstInnerCornerAndTheArmIsIdle() {
		QuarryArm arm = new QuarryArm(BOX, 64);
		assertEquals(1.75, arm.headX());
		assertEquals(66.25, arm.headY());
		assertEquals(-4.25, arm.headZ());
		assertFalse(arm.digging());
		assertFalse(arm.inProcess());
		assertEquals(QuarryArm.INITIAL_SPEED, arm.speed());
		assertNull(arm.tick(store(7000)));
		assertEquals(7000, store(7000).stored());
	}

	@Test
	void aFullStoreCrossesTheBoxIn181Ticks() {
		Cell cell = new Cell(9, 67, 3);
		QuarryArm arm = armTowards(cell);
		assertEquals(9, arm.targetX());
		assertEquals(68, arm.targetY());
		assertEquals(3, arm.targetZ());
		MjBuffer store = store(7000);
		Run run = run(arm, store, 100_000);
		assertEquals(new Run(181, 181, cell), run);
		assertEquals(5509.2373f, store.stored());
		assertEquals(9.0, arm.headX());
		assertEquals(68.0, arm.headY());
		assertEquals(3.0, arm.headZ());
		assertFalse(arm.inProcess());
	}

	@Test
	void goingDownRunsAtHalfSpeed() {
		QuarryArm arm = new QuarryArm(BOX, 64);
		arm.start();
		arm.setTarget(1.75, 40, -4.25);
		MjBuffer store = store(7000);
		int ticks = 0;
		boolean reached = false;
		while (!reached) {
			float toUse = 2.0F + store.stored() / 1000.0F;
			float used = store.use(toUse, toUse, true);
			double before = arm.headY();
			reached = arm.move(0.015 + used / 200.0F);
			if (!reached) {
				assertEquals((0.015 + used / 200.0F) / 2, before - arm.headY(), 1e-12);
			}
			ticks++;
		}
		assertEquals(1307, ticks);
		assertEquals(434.08286f, store.stored());
		assertEquals(40.0, arm.headY());
	}

	@Test
	void aNearlyEmptyStoreStopsHalfway() {
		QuarryArm arm = armTowards(new Cell(9, 67, 3));
		MjBuffer store = store(300);
		Run run = run(arm, store, 5000);
		assertNull(run.reached());
		assertEquals(139, run.moves());
		assertEquals(1.3853004f, store.stored());
		assertEquals(4.2800801459007305, arm.headX());
		assertEquals(68.0, arm.headY());
		assertEquals(-1.7199198540992675, arm.headZ());
		assertTrue(arm.inProcess());
	}

	@Test
	void anAlmostEmptyStoreMovesTwentyNineTimes() {
		QuarryArm arm = armTowards(new Cell(9, 67, 3));
		MjBuffer store = store(60);
		Run run = run(arm, store, 5000);
		assertNull(run.reached());
		assertEquals(29, run.moves());
		assertEquals(1.088871f, store.stored());
		assertEquals(2.2658737052866322, arm.headX());
		assertEquals(66.61477779524381, arm.headY());
		assertEquals(-3.734126294713368, arm.headZ());
		assertEquals(0, arm.speed());
	}

	@Test
	void eachAxisSnapsBelowTwiceTheSpeed() {
		QuarryArm arm = new QuarryArm(BOX, 64);
		// XZ 0.0599 away snaps on the first step; Y 0.08 away goes 0.015 a step until under 0.06
		arm.setTarget(1.75 + 0.0599, 66.25 + 0.08, -4.25);
		assertFalse(arm.move(0.03));
		assertEquals(1.75 + 0.0599, arm.headX());
		assertEquals(66.265, arm.headY(), 1e-12);
		assertFalse(arm.move(0.03));
		assertEquals(66.28, arm.headY(), 1e-12);
		assertTrue(arm.move(0.03));
		assertEquals(66.25 + 0.08, arm.headY());

		// XZ 0.07 away takes a full step first; Y already there snaps at once
		QuarryArm far = new QuarryArm(BOX, 64);
		far.setTarget(1.75 + 0.07, 66.25, -4.25);
		assertFalse(far.move(0.03));
		assertEquals(1.78, far.headX(), 1e-12);
		assertEquals(66.25, far.headY());
		assertTrue(far.move(0.03));
		assertEquals(1.75 + 0.07, far.headX());
	}

	@Test
	void noTargetSendsTheHeadHomeAndStopsDigging() {
		QuarryArm arm = new QuarryArm(BOX, 64);
		arm.start();
		assertTrue(arm.work(new QuarryScan(BOX, 64, 60), (x, y, z) -> DigKind.SOFT));
		assertFalse(arm.digging());
		assertTrue(arm.inProcess());
		assertEquals(BOX.xMin() + 4.75, arm.targetX());
		assertEquals(66, arm.targetY());
		assertEquals(BOX.zMin() + 4.75, arm.targetZ());
		assertNull(arm.target());
		MjBuffer store = store(7000);
		Run run = run(arm, store, 10_000);
		assertNull(run.reached());
		assertFalse(arm.inProcess());
		assertEquals(BOX.xMin() + 4.75, arm.headX());
		assertFalse(arm.work(new QuarryScan(BOX, 64, 60), (x, y, z) -> DigKind.SOLID));
	}

	@Test
	void noWorkBeforeStartOrWhileMoving() {
		QuarryArm arm = new QuarryArm(BOX, 64);
		QuarryScan scan = new QuarryScan(BOX, 64, 0);
		assertFalse(arm.work(scan, (x, y, z) -> DigKind.SOLID));
		arm.start();
		assertTrue(arm.work(scan, (x, y, z) -> DigKind.SOLID));
		assertFalse(arm.work(scan, (x, y, z) -> DigKind.SOLID));
	}

	@Test
	void aLoadedArmGoesOnTheSame() {
		QuarryArm arm = armTowards(new Cell(9, 67, 3));
		MjBuffer store = store(7000);
		run(arm, store, 50);
		QuarryArm loaded = new QuarryArm(BOX, 64, arm.saved());
		MjBuffer copy = store(store.stored());
		assertEquals(run(arm, store, 1000), run(loaded, copy, 1000));
		assertEquals(arm.saved(), loaded.saved());
	}
}
