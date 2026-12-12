package com.goodoldtimes.ic2.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.generator.TankFakes.FakeTankSlot;
import com.goodoldtimes.ic2.generator.TankFakes.Taker;

/** The water mill's rule, with a fake slot, a fixed water count and no game. */
class WaterMillRuleTest {
	private final FakeTankSlot slot = new FakeTankSlot();
	private final GeneratorBuffer buffer = new GeneratorBuffer(GeneratorKind.WATER_MILL);

	private Taker run(WaterMillRule rule, int ticks) {
		Taker taker = new Taker();
		for (int i = 0; i < ticks; i++) {
			taker.tick(buffer, rule);
		}
		return taker;
	}

	@Test
	void oneBucketGivesItsPortionOfTicksAtTwoEuAndLeavesTheBucket() {
		slot.fill = TankSlot.Fill.BUCKET;
		WaterMillRule rule = new WaterMillRule(0, slot, () -> 0);

		Taker taker = run(rule, 2000);

		assertEquals(WaterMillRule.PORTION, taker.producing);
		assertEquals(taker.producing * WaterMillRule.BUCKET_PACKET, taker.eu);
		assertEquals(1, slot.emptyBuckets);
	}

	/**
	 * A second, independent count of the spec rule with every packet taken: the decision to
	 * convert comes before the gain, and the water is gathered only on a tick that starts with no
	 * fuel.
	 */
	private static int specCount(int waterBlocks, int ticks) {
		int fuel = 0;
		int store = 0;
		int packet = 0;
		int eu = 0;
		for (int t = 0; t < ticks; t++) {
			boolean converting = fuel > 0;
			if (fuel <= 0) {
				store += waterBlocks;
				packet = store / 100;
				store %= 100;
				if (packet > 0) {
					fuel++;
				}
			}
			if (converting) {
				eu += packet;
				fuel--;
			}
		}
		return eu;
	}

	@Test
	void twentySixWaterBlocksProduceWhatTheSpecRuleCounts() {
		WaterMillRule rule = new WaterMillRule(0, slot, () -> 26);

		Taker taker = run(rule, 10000);

		assertEquals(specCount(26, 10000), taker.eu);
		assertTrue(taker.eu < 26 * 10000 / 100, "below the plain 26 / 100 per tick: " + taker.eu);
	}

	@Test
	void noWaterProducesNothing() {
		WaterMillRule rule = new WaterMillRule(0, slot, () -> 0);

		Taker taker = run(rule, 10000);

		assertEquals(0, taker.eu);
		assertEquals(0, taker.producing);
	}

	@Test
	void theWaterIsCountedOnTheFirstTickAndThenEvery128Ticks() {
		int[] looks = {0};
		WaterMillRule rule = new WaterMillRule(5, slot, () -> {
			looks[0]++;
			return 0;
		});

		run(rule, 1 + 123 + 128);

		// first tick, then ticker 128 (123 ticks later) and 256 (128 more)
		assertEquals(3, looks[0]);
	}

	@Test
	void aCellAfterADryTickBurnsItsPortionForNothing() {
		WaterMillRule rule = new WaterMillRule(0, slot, () -> 0);
		run(rule, 1);
		assertEquals(0, rule.packet());

		slot.fill = TankSlot.Fill.CELL;
		Taker taker = run(rule, 1000);

		assertEquals(1, slot.cellsUsed);
		assertEquals(WaterMillRule.PORTION, taker.producing);
		assertEquals(0, taker.eu);
		assertEquals(0, rule.fuel());
	}

	@Test
	void aCellAfterABucketKeepsTheBucketsTwoEu() {
		WaterMillRule rule = new WaterMillRule(0, slot, () -> 0);
		slot.fill = TankSlot.Fill.BUCKET;
		Taker taker = run(rule, 1);
		slot.fill = TankSlot.Fill.CELL;

		for (int i = 0; i < 3000; i++) {
			taker.tick(buffer, rule);
		}

		assertEquals(2 * WaterMillRule.PORTION, taker.producing);
		assertEquals(taker.producing * WaterMillRule.BUCKET_PACKET, taker.eu);
	}

	@Test
	void aPortionIsTakenOnlyWhileAWholeOneFits() {
		WaterMillRule rule = new WaterMillRule(0, slot, () -> 0);
		rule.setFuel(WaterMillRule.TANK - WaterMillRule.PORTION + 1);
		slot.fill = TankSlot.Fill.BUCKET;

		rule.gain();

		assertEquals(TankSlot.Fill.BUCKET, slot.fill);
		assertEquals(WaterMillRule.TANK - WaterMillRule.PORTION + 1, rule.fuel());
	}
}
