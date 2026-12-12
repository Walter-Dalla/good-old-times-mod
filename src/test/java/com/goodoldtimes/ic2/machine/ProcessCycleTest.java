package com.goodoldtimes.ic2.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The common machine cycle, on the macerator's numbers. */
class ProcessCycleTest {
	/** A machine slot set: inputs, redstone in the lower slot, finished operations. */
	private static final class FakeWork implements ProcessCycle.Work {
		int inputs;
		int redstone;
		int feeds;
		int finished;

		FakeWork(int inputs, int redstone) {
			this.inputs = inputs;
			this.redstone = redstone;
		}

		@Override
		public boolean canWork() {
			return inputs > 0;
		}

		@Override
		public boolean feed() {
			if (redstone == 0) {
				return false;
			}
			redstone--;
			feeds++;
			return true;
		}

		@Override
		public void finish() {
			inputs--;
			finished++;
		}
	}

	private final MachineKind kind = MachineKind.MACERATOR;
	private final MachineBuffer buffer = kind.buffer(() -> {
	});
	private final ProcessCycle cycle = kind.cycle();
	private boolean active;

	private void tick(FakeWork work) {
		active = cycle.tick(buffer, Upgrades.NONE, active, work);
	}

	@Test
	void oneOperationOfStoredEnergyTakesTheTicksPlusTheFinishingTick() {
		buffer.setEnergy(kind.storage());
		FakeWork work = new FakeWork(1, 0);

		int ticks = 0;
		while (work.finished == 0 && ticks < 10_000) {
			tick(work);
			ticks++;
		}

		assertEquals(1, work.finished);
		// The doc: the operation ends in step 3 of the tick after the last working tick.
		assertEquals(kind.ticks() + 1, ticks);
		assertEquals(kind.storage(), kind.storage() - buffer.energy());
		assertEquals(0, buffer.energy());
		assertEquals(0, cycle.progress());
		assertFalse(active);
	}

	@Test
	void runningOutOfEnergyPausesAndKeepsTheProgress() {
		int workingTicks = 50;
		buffer.setEnergy(kind.energyPerTick() * workingTicks);
		FakeWork work = new FakeWork(1, 0);

		for (int i = 0; i < workingTicks; i++) {
			tick(work);
		}
		assertEquals(workingTicks, cycle.progress());
		assertTrue(active);

		tick(work);
		assertFalse(active);
		assertEquals(workingTicks, cycle.progress());
		tick(work);
		assertEquals(workingTicks, cycle.progress());

		buffer.inject(kind.maxInput());
		tick(work);
		assertTrue(active);
		assertEquals(workingTicks + 1, cycle.progress());
	}

	@Test
	void removingTheInputResetsTheProgress() {
		buffer.setEnergy(kind.storage());
		FakeWork work = new FakeWork(1, 0);
		for (int i = 0; i < 10; i++) {
			tick(work);
		}
		assertEquals(10, cycle.progress());

		work.inputs = 0;
		tick(work);

		assertEquals(0, cycle.progress());
		assertFalse(active);
	}

	@Test
	void redstoneIsFedOnlyWhenThereIsWork() {
		FakeWork idle = new FakeWork(0, 5);
		tick(idle);
		assertEquals(0, idle.feeds);
		assertEquals(0, buffer.energy());

		FakeWork working = new FakeWork(1, 5);
		tick(working);
		assertEquals(1, working.feeds);
		// One dust is the default storage, minus the first working tick.
		assertEquals(kind.storage() - kind.energyPerTick(), buffer.energy());
	}

	@Test
	void redstoneWaitsUntilTheEnergyIsDownToOneOperation() {
		buffer.setEnergy(kind.storage() + 1);
		FakeWork work = new FakeWork(1, 5);
		tick(work);
		assertEquals(0, work.feeds);
		tick(work);
		assertEquals(1, work.feeds);
	}

	@Test
	void overclockersMakeItFasterAndDearer() {
		// A storage upgrade too, so the ceiling holds one overclocked operation.
		Upgrades one = new Upgrades(1, 0, 1);
		buffer.upgrades(one);
		buffer.setEnergy(buffer.ceiling());
		int start = buffer.energy();
		FakeWork work = new FakeWork(1, 0);

		int ticks = 0;
		while (work.finished == 0 && ticks < 10_000) {
			active = cycle.tick(buffer, one, active, work);
			ticks++;
		}

		assertEquals(cycle.ticksNeeded(one) + 1, ticks);
		assertEquals(cycle.ticksNeeded(one) * cycle.energyPerTick(one), start - buffer.energy());
		assertTrue(cycle.ticksNeeded(one) < kind.ticks());
	}
}
