package com.goodoldtimes.ic2.crop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.crop.CropmatronRule.Row;

/** The crop-matron's rule on a fake world; the numbers were stepped in jshell from the 1.95b statements. */
class CropmatronRuleTest {
	/** One crop stick at {@link #CROP}, nine slots of item names, and a crop that takes each care while hungry for it. */
	private static final class Site implements CropmatronRule.Site {
		static final int[] CROP = {1, 0, 2};
		final String[] slots = new String[CropmatronRule.SLOTS];
		final List<String> applied = new ArrayList<>();
		boolean hungry = true;
		boolean thirsty = true;
		boolean weedy = true;

		@Override
		public boolean cropAt(int dx, int dy, int dz) {
			return dx == CROP[0] && dy == CROP[1] && dz == CROP[2];
		}

		@Override
		public boolean slotEmpty(int slot) {
			return slots[slot] == null;
		}

		@Override
		public void moveSlot(int from, int to) {
			slots[to] = slots[from];
			slots[from] = null;
		}

		@Override
		public boolean holds(Row row) {
			return row.name().equals(slots[row.first()]);
		}

		@Override
		public boolean apply(Row row, int dx, int dy, int dz) {
			boolean takes = switch (row) {
				case FERTILIZER -> hungry;
				case HYDRATION -> thirsty;
				case WEED_EX -> weedy;
			};
			if (!takes) {
				return false;
			}
			switch (row) {
				case FERTILIZER -> hungry = false;
				case HYDRATION -> thirsty = false;
				case WEED_EX -> weedy = false;
			}
			applied.add(row.name());
			return true;
		}
	}

	private static int[] position(CropmatronRule rule) {
		return new int[] {rule.scanX(), rule.scanY(), rule.scanZ()};
	}

	private static CropmatronRule stepped(int steps) {
		CropmatronRule rule = new CropmatronRule();
		Site site = new Site();
		site.hungry = site.thirsty = site.weedy = false;
		for (int i = 0; i < steps; i++) {
			rule.setEnergy(CropmatronRule.CAPACITY);
			rule.tick(site);
		}
		return rule;
	}

	@Test
	void theScanStartsAtTheLowCornerAndWalksXThenZThenY() {
		assertEquals("[-4, -1, -4]", Arrays.toString(position(new CropmatronRule())));
		assertEquals("[-3, -1, -4]", Arrays.toString(position(stepped(1))));
		assertEquals("[-4, -1, -3]", Arrays.toString(position(stepped(9))));
		assertEquals("[-4, 0, -4]", Arrays.toString(position(stepped(81))));
		assertEquals("[-4, -1, -4]", Arrays.toString(position(stepped(243))));
		assertEquals(243, CropmatronRule.ROUND);
	}

	@Test
	void aRoundOverOneHungryCropCostsOnePerStepAndTenPerCare() {
		CropmatronRule rule = new CropmatronRule();
		rule.setEnergy(CropmatronRule.CAPACITY);
		Site site = new Site();
		site.slots[0] = "FERTILIZER";
		site.slots[3] = "HYDRATION";
		site.slots[6] = "WEED_EX";
		for (int i = 0; i < CropmatronRule.ROUND; i++) {
			assertTrue(rule.tick(site));
		}
		assertEquals(727, rule.energy());
		assertEquals(List.of("FERTILIZER", "HYDRATION", "WEED_EX"), site.applied);
	}

	@Test
	void belowThirtyOneTheScanStops() {
		CropmatronRule rule = new CropmatronRule();
		rule.setEnergy(40);
		Site site = new Site();
		int scans = 0;
		while (rule.tick(site)) {
			scans++;
		}
		assertEquals(10, scans);
		assertEquals(30, rule.energy());
		assertFalse(rule.tick(site));
	}

	@Test
	void aCareTheCropRefusesCostsNothing() {
		CropmatronRule rule = new CropmatronRule();
		Site site = new Site();
		site.hungry = false;
		site.slots[0] = "FERTILIZER";
		site.slots[6] = "WEED_EX";
		rule.setEnergy(CropmatronRule.CAPACITY);
		for (int i = 0; i < CropmatronRule.ROUND; i++) {
			rule.tick(site);
		}
		assertEquals(CropmatronRule.CAPACITY - CropmatronRule.ROUND - CropmatronRule.CARE_COST, rule.energy());
		assertEquals(List.of("WEED_EX"), site.applied);
	}

	@Test
	void eachCropVisitShiftsEveryRowOneSlotTowardItsFirst() {
		CropmatronRule rule = new CropmatronRule();
		Site site = new Site();
		site.hungry = site.thirsty = site.weedy = false;
		site.slots[2] = "FERTILIZER";
		site.slots[4] = "HYDRATION";
		site.slots[5] = "HYDRATION";
		site.slots[7] = "WEED_EX";
		rule.setEnergy(CropmatronRule.CAPACITY);
		for (int i = 0; i < CropmatronRule.ROUND; i++) {
			rule.tick(site);
		}
		assertEquals("[null, FERTILIZER, null, HYDRATION, HYDRATION, null, WEED_EX, null, null]", Arrays.toString(site.slots));
	}

	@Test
	void noScanNoShift() {
		CropmatronRule rule = new CropmatronRule();
		Site site = new Site();
		site.slots[1] = "FERTILIZER";
		rule.setEnergy(CropmatronRule.SCAN_FROM - 1);
		rule.tick(site);
		assertEquals("FERTILIZER", site.slots[1]);
	}

	@Test
	void theNetSendsWhileAWholePacketFits() {
		CropmatronRule rule = new CropmatronRule();
		rule.setEnergy(968);
		assertTrue(rule.demandsEnergy());
		rule.setEnergy(969);
		assertFalse(rule.demandsEnergy());
		assertEquals(1, rule.inject(32));
		assertEquals(CropmatronRule.CAPACITY, rule.energy());
	}

	@Test
	void theGaugeRoundsDown() {
		assertEquals(0, CropmatronRule.gauge(0, 14));
		assertEquals(0, CropmatronRule.gauge(71, 14));
		assertEquals(1, CropmatronRule.gauge(72, 14));
		assertEquals(14, CropmatronRule.gauge(1000, 14));
	}
}
