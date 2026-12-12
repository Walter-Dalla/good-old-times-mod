package com.goodoldtimes.ic2.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.ic2.energy.StorageTier;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The electrolyzer against the three storage blocks. */
class ElectrolyzerRuleTest {
	private static final class FakeStorage implements ElectrolyzerRule.Storage {
		final StorageTier tier;
		int energy;

		FakeStorage(StorageTier tier, int energy) {
			this.tier = tier;
			this.energy = energy;
		}

		@Override
		public int energy() {
			return energy;
		}

		@Override
		public int capacity() {
			return tier.capacity();
		}

		@Override
		public int tier() {
			return tier.ordinal() + 1;
		}

		@Override
		public void setEnergy(int energy) {
			this.energy = energy;
		}
	}

	private static final class FakeCells implements ElectrolyzerRule.Cells {
		int water;
		int electrolyzed;

		FakeCells(int water, int electrolyzed) {
			this.water = water;
			this.electrolyzed = electrolyzed;
		}

		@Override
		public boolean canElectrolyze() {
			return water > 0 && electrolyzed < 64;
		}

		@Override
		public boolean canRecover() {
			return electrolyzed > 0 && water < 64;
		}

		@Override
		public void electrolyze() {
			water--;
			electrolyzed++;
		}

		@Override
		public void recover() {
			electrolyzed--;
			water++;
		}
	}

	private static int expectedRate(StorageTier tier) {
		return switch (tier) {
			case BATBOX -> 2;
			case MFE -> 8;
			case MFSU -> 32;
		};
	}

	@ParameterizedTest
	@EnumSource(StorageTier.class)
	void drainsFromSeventyPercent(StorageTier tier) {
		int at = tier.capacity() * 7 / 10;
		ElectrolyzerRule rule = new ElectrolyzerRule();

		FakeStorage on = new FakeStorage(tier, at);
		assertTrue(rule.tick(on, new FakeCells(1, 0)));
		assertEquals(at - expectedRate(tier), on.energy);
		assertEquals(expectedRate(tier), rule.energy());

		ElectrolyzerRule other = new ElectrolyzerRule();
		FakeStorage below = new FakeStorage(tier, at - 1);
		assertFalse(other.tick(below, new FakeCells(1, 0)));
		assertEquals(at - 1, below.energy);
		assertEquals(0, other.energy());
	}

	@ParameterizedTest
	@EnumSource(StorageTier.class)
	void givesBackFromThirtyPercent(StorageTier tier) {
		int at = tier.capacity() * 3 / 10;
		int rate = expectedRate(tier);

		ElectrolyzerRule rule = new ElectrolyzerRule();
		rule.setEnergy(1000);
		FakeStorage on = new FakeStorage(tier, at);
		assertTrue(rule.tick(on, new FakeCells(0, 0)));
		assertEquals(at + rate, on.energy);
		assertEquals(1000 - rate, rule.energy());

		ElectrolyzerRule other = new ElectrolyzerRule();
		other.setEnergy(1000);
		FakeStorage above = new FakeStorage(tier, at + 1);
		assertFalse(other.tick(above, new FakeCells(0, 0)));
		assertEquals(at + 1, above.energy);
		assertEquals(1000, other.energy());
	}

	@ParameterizedTest
	@EnumSource(StorageTier.class)
	void energyTakenIsTheCellsPlusWhatIsKept(StorageTier tier) {
		ElectrolyzerRule rule = new ElectrolyzerRule();
		FakeStorage storage = new FakeStorage(tier, tier.capacity());
		FakeCells cells = new FakeCells(64, 0);
		int taken = 0;
		int ticks = 0;
		while (cells.electrolyzed < 2 && ticks < 1_000_000) {
			// The storage is kept full, as if a generator fed it.
			storage.energy = tier.capacity();
			rule.tick(storage, cells);
			taken += tier.capacity() - storage.energy;
			ticks++;
		}

		assertEquals(ticks * expectedRate(tier), taken);
		assertEquals(cells.electrolyzed * ElectrolyzerRule.CELL_ENERGY + rule.energy(), taken);
		assertEquals(62, cells.water);
	}

	@ParameterizedTest
	@EnumSource(StorageTier.class)
	void anEmptyElectrolyzerUndoesACellThenGivesTheEnergyBack(StorageTier tier) {
		int tierNumber = tier.ordinal() + 1;
		ElectrolyzerRule rule = new ElectrolyzerRule();
		FakeStorage storage = new FakeStorage(tier, 0);
		FakeCells cells = new FakeCells(0, 1);

		assertTrue(rule.tick(storage, cells));
		assertEquals(12000 + 2000 * tierNumber, rule.energy());
		assertEquals(0, cells.electrolyzed);
		assertEquals(1, cells.water);
		assertEquals(0, storage.energy);

		int given = 0;
		int ticks = 0;
		while (rule.energy() > 0 && ticks < 1_000_000) {
			// The storage is kept empty, as if a machine drew from it.
			storage.energy = 0;
			rule.tick(storage, cells);
			given += storage.energy;
			ticks++;
		}
		assertEquals(12000 + 2000 * tierNumber, given);
		assertEquals(Math.ceilDiv(12000 + 2000 * tierNumber, expectedRate(tier)), ticks);
		// Back to the water cell it made: it undoes no cell without an electrolyzed one.
		storage.energy = 0;
		assertFalse(rule.tick(storage, cells));
	}

	@ParameterizedTest
	@EnumSource(StorageTier.class)
	void idleBetweenTheThresholds(StorageTier tier) {
		ElectrolyzerRule rule = new ElectrolyzerRule();
		rule.setEnergy(500);
		FakeStorage storage = new FakeStorage(tier, tier.capacity() / 2);
		assertFalse(rule.tick(storage, new FakeCells(1, 1)));
		assertEquals(tier.capacity() / 2, storage.energy);
		assertEquals(500, rule.energy());
	}
}
