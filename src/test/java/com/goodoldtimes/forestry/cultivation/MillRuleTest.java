package com.goodoldtimes.forestry.cultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.cultivation.MillRule.RainCharge;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The turning of a mill, with no game: how long until it fires, the charge, the rest, what is saved. */
class MillRuleTest {
	private static MillRule armed(float speed) {
		MillRule mill = new MillRule();
		mill.arm(speed);
		return mill;
	}

	private static int updatesToFire(MillRule mill) {
		int updates = 1;
		while (!mill.update()) {
			updates++;
			assertTrue(updates < 10_000, "never fires");
		}
		return updates;
	}

	@ParameterizedTest
	@CsvSource({"0.01, 606, 303", "0.02, 306, 153", "0.025, 246, 123"})
	void updatesFromArmingToFiring(float speed, int updates, int ticks) {
		int counted = updatesToFire(armed(speed));
		assertEquals(updates, counted);
		assertEquals(ticks, Math.ceilDiv(counted, 2), "game ticks, at two updates each");
	}

	@Test
	void chargeRisesOncePerHalfTurn() {
		MillRule mill = armed(0.025F);
		List<Integer> charges = new ArrayList<>(List.of(mill.charge()));
		int before = mill.charge();
		while (!mill.update()) {
			if (mill.charge() != before) {
				assertEquals(before + 1, mill.charge());
				assertTrue(mill.progress() > 0.5F, "only past half a turn");
				assertEquals(2, mill.stage());
				charges.add(mill.charge());
			}
			before = mill.charge();
		}
		assertEquals(List.of(1, 2, 3, 4, 5, 6, 7), charges);
		assertEquals(new MillRule.Saved(0, 0, 0, 0.025F), mill.save(), "at rest after firing");
	}

	@Test
	void unarmedMillFinishesItsTurnAndStops() {
		MillRule mill = new MillRule();
		mill.load(new MillRule.Saved(0, 0.25F, 1, 0.25F));
		float[] expected = {0.5F, 0.75F, 1, 0, 0, 0};
		for (float progress : expected) {
			assertFalse(mill.update());
			assertEquals(progress, mill.progress());
			assertEquals(0, mill.charge());
		}
		assertEquals(0, mill.stage());
	}

	@Test
	void millAtRestDoesNotTurn() {
		MillRule mill = new MillRule();
		for (int i = 0; i < 1000; i++) {
			assertFalse(mill.update());
		}
		assertEquals(0, mill.progress());
	}

	@Test
	void firesOnlyAtChargeSeven() {
		for (int charge = 1; charge <= 7; charge++) {
			MillRule mill = new MillRule();
			mill.load(new MillRule.Saved(charge, 0.9F, 2, 0.25F));
			assertEquals(charge == 7, mill.update(), "end of a turn at charge " + charge);
			assertEquals(charge == 7 ? 0 : charge, mill.charge());
			assertEquals(0, mill.progress());
		}
		MillRule half = new MillRule();
		half.load(new MillRule.Saved(7, 0.4F, 1, 0.25F));
		assertFalse(half.update(), "not in the middle of a turn");
		assertEquals(7, half.charge());
	}

	@Test
	void loadKeepsTheSpeed() {
		MillRule before = armed(RainCharge.DISSIPATION.speed());
		for (int i = 0; i < 100; i++) {
			before.update();
		}
		MillRule after = new MillRule();
		after.load(before.save());
		assertEquals(0.02F, after.speed());
		assertEquals(206, updatesToFire(after), "306 in all, 100 before the reload");
	}

	@Test
	void iodineAndDissipationValues() {
		assertEquals(0.01F, RainCharge.IODINE.speed());
		assertEquals(10000, RainCharge.IODINE.duration());
		assertFalse(RainCharge.IODINE.reverse());
		assertEquals(0.02F, RainCharge.DISSIPATION.speed());
		assertEquals(0, RainCharge.DISSIPATION.duration());
		assertTrue(RainCharge.DISSIPATION.reverse());
	}
}
