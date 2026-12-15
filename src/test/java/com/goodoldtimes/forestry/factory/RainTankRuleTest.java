package com.goodoldtimes.forestry.factory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.factory.RainTankRule.Status;

import org.junit.jupiter.api.Test;

/** The rain tank, stepped with no game; numbers stepped in jshell from the reference statements. */
class RainTankRuleTest {
	private static final String WATER = "minecraft:water";
	private static final String CAN = "good-old-times:forestry_can";
	private static final String WATER_CAN = "good-old-times:forestry_can_water";
	private static final String WATER_BUCKET = "minecraft:water_bucket";

	/** Two slots under a sky; a filled bucket does not stack. */
	static final class FakeHost implements RainTankRule.Host {
		final String[] items = new String[2];
		final int[] counts = new int[2];
		boolean canRain = true;
		boolean openSky = true;
		boolean raining = true;

		void put(int slot, String id, int count) {
			items[slot] = count == 0 ? null : id;
			counts[slot] = count;
		}

		@Override
		public String itemAt(int slot) {
			return items[slot];
		}

		@Override
		public int countAt(int slot) {
			return counts[slot];
		}

		@Override
		public int limitOf(String id) {
			return id.endsWith("_bucket") ? 1 : 64;
		}

		@Override
		public void add(int slot, String id, int count) {
			assertTrue(items[slot] == null || items[slot].equals(id), "slot " + slot + " holds " + items[slot]);
			put(slot, id, counts[slot] + count);
		}

		@Override
		public void remove(int slot, int count) {
			assertTrue(counts[slot] >= count, "slot " + slot + " holds " + counts[slot]);
			put(slot, items[slot], counts[slot] - count);
		}

		@Override
		public boolean canRain() {
			return canRain;
		}

		@Override
		public boolean openSky() {
			return openSky;
		}

		@Override
		public boolean raining() {
			return raining;
		}
	}

	private final FakeHost host = new FakeHost();
	private final RainTankRule rule = new RainTankRule(host);

	private void work(int steps) {
		for (int i = 1; i <= steps; i++) {
			assertTrue(rule.work(), "step " + i);
		}
	}

	private void assertState(int tank, int empties, int products, int time, String pending) {
		assertEquals(tank, rule.tank().amount(), "tank");
		assertEquals(empties, host.counts[0], "empties");
		assertEquals(products, host.counts[1], "products");
		assertEquals(time, rule.fillingTime(), "time");
		assertEquals(pending, rule.pendingProduct(), "pending");
	}

	@Test
	void theNumbers() {
		assertEquals(5, RainTankRule.MIN_MJ);
		assertEquals(30, RainTankRule.MAX_MJ);
		assertEquals(30, RainTankRule.ACTIVATION_MJ);
		assertEquals(100, RainTankRule.CAPACITY_MJ);
		assertEquals(30000, rule.tank().capacity());
		assertArrayEquals(new Status[] {Status.OK, Status.INVALID_BIOME, Status.NO_SKY, Status.NOT_RAINING},
				Status.values());
		assertState(0, 0, 0, 0, null);
		assertEquals(0, rule.fillingTotalTime());
	}

	// MachineRaintank.update
	@Test
	void gathersTenPerTickUpToTheCapacity() {
		for (int i = 0; i < 100; i++) {
			rule.update();
		}
		assertEquals(WATER, rule.tank().fluid());
		assertEquals(1000, rule.tank().amount());
		for (int i = 100; i < 2999; i++) {
			rule.update();
		}
		assertEquals(29990, rule.tank().amount());
		rule.update();
		assertEquals(30000, rule.tank().amount());
		rule.tank().setAmount(29995);
		rule.update();
		assertEquals(30000, rule.tank().amount());
		assertEquals(Status.OK, rule.status());
	}

	@Test
	void theStatusIsTheFirstQuestionThatFails() {
		host.canRain = false;
		host.openSky = false;
		host.raining = false;
		rule.update();
		assertEquals(Status.INVALID_BIOME, rule.status());
		host.canRain = true;
		rule.update();
		assertEquals(Status.NO_SKY, rule.status());
		host.openSky = true;
		rule.update();
		assertEquals(Status.NOT_RAINING, rule.status());
		assertEquals(0, rule.tank().amount());
		host.raining = true;
		rule.update();
		assertEquals(Status.OK, rule.status());
		assertEquals(10, rule.tank().amount());
	}

	// MachineRaintank.doWork and tryStart: 2500 units and 3 empty cans
	@Test
	void aFillTakesOneStepToStartAndTenToCount() {
		rule.fill(WATER, 2500, true);
		host.put(0, CAN, 3);
		work(1);
		assertState(1500, 2, 0, 10, null);
		assertEquals(10, rule.fillingTotalTime());
		assertEquals(CAN, rule.usedEmpty());
		work(9);
		assertState(1500, 2, 0, 1, null);
		work(1);
		assertEquals(WATER_CAN, host.items[1]);
		assertState(1500, 2, 1, 0, null);
		work(1);
		assertState(500, 1, 1, 10, null);
		work(10);
		assertState(500, 1, 2, 0, null);
		assertFalse(rule.work());
		assertState(500, 1, 2, 0, null);
		assertNull(rule.usedEmpty());
	}

	// MachineRaintank.doWork: the product slot fills during the fill and is freed after step 13
	@Test
	void waitsWhenTheProductSlotFilledMeanwhile() {
		rule.fill(WATER, 1000, true);
		host.put(0, CAN, 1);
		work(4);
		host.put(1, WATER_CAN, 64);
		work(7);
		assertState(0, 0, 64, 0, WATER_CAN);
		assertFalse(rule.work());
		assertFalse(rule.work());
		host.put(1, null, 0);
		work(1);
		assertState(0, 0, 1, 0, null);
		assertFalse(rule.work());
	}

	@Test
	void doesNotStartWithoutRoomForTheProduct() {
		rule.fill(WATER, 5000, true);
		host.put(0, "minecraft:bucket", 2);
		work(11);
		assertEquals(WATER_BUCKET, host.items[1]);
		assertFalse(rule.work());
		assertState(4000, 1, 1, 0, null);
		host.put(0, CAN, 1);
		assertFalse(rule.work());
		assertState(4000, 1, 1, 0, null);
	}

	@Test
	void needsAWholeContainerOfWater() {
		rule.fill(WATER, 999, true);
		host.put(0, CAN, 1);
		assertFalse(rule.work());
		rule.fill(WATER, 1, true);
		work(1);
		assertState(0, 0, 0, 10, null);
	}

	@Test
	void fillsInAnyWeather() {
		rule.fill(WATER, 1000, true);
		host.put(0, CAN, 1);
		host.canRain = false;
		rule.update();
		work(11);
		assertState(0, 0, 1, 0, null);
	}

	@Test
	void anotherItemDoesNotStart() {
		rule.fill(WATER, 1000, true);
		host.put(0, "minecraft:dirt", 1);
		assertFalse(rule.work());
		assertState(1000, 1, 0, 0, null);
	}

	// MachineRaintank.fill and addItem
	@Test
	void takesOnlyWaterAndItsContainers() {
		assertEquals(0, rule.fill("minecraft:lava", 100, true));
		assertEquals(100, rule.fill(WATER, 100, false));
		assertEquals(0, rule.tank().amount());
		assertEquals(30000, rule.fill(WATER, 40000, true));
		assertTrue(RainTankRule.acceptsEmpty(CAN));
		assertTrue(RainTankRule.acceptsEmpty("good-old-times:wax_capsule"));
		assertTrue(RainTankRule.acceptsEmpty("minecraft:glass_bottle"));
		assertFalse(RainTankRule.acceptsEmpty(WATER_CAN));
		assertFalse(RainTankRule.acceptsEmpty("minecraft:dirt"));
	}

	@Test
	void loadingKeepsTheFillUnderWayAndTheWaitingProduct() {
		rule.restore(1234, 1, 10, CAN, null);
		assertEquals(10, rule.fillingTotalTime());
		assertEquals(CAN, rule.usedEmpty());
		work(1);
		assertState(1234, 0, 1, 0, null);

		rule.restore(0, 0, 10, CAN, WATER_CAN);
		assertEquals(WATER_CAN, rule.pendingProduct());
		work(1);
		assertState(0, 0, 2, 0, null);
	}
}
