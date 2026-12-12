package com.goodoldtimes.ic2.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The induction furnace's heat, progress and energy. */
class InductionRuleTest {
	private int explosions;
	private final InductionRule furnace = new InductionRule(() -> explosions++);
	private boolean active;
	private int inputs;
	private int redstone;
	private int finished;

	private final ProcessCycle.Work work = new ProcessCycle.Work() {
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
			return true;
		}

		@Override
		public void finish() {
			inputs--;
			finished++;
		}
	};

	private void tick(boolean powered) {
		active = furnace.tick(active, powered, work);
	}

	/** Ticks until the first finish, topping the energy up from the network every tick. */
	private int ticksToFirstFinish() {
		furnace.buffer().setEnergy(InductionRule.STORAGE);
		int ticks = 0;
		while (finished == 0 && ticks < 100_000) {
			if (furnace.buffer().demands()) {
				furnace.buffer().inject(InductionRule.MAX_INPUT);
			}
			tick(false);
			ticks++;
		}
		return ticks;
	}

	@Test
	void coldStartToTheFirstFinish() {
		inputs = 64;
		int ticks = ticksToFirstFinish();

		// The doc: heat k on the k-th working tick, progress += k ÷ 30, finish on the next tick.
		int progress = 0;
		int workingTicks = 0;
		while (progress < InductionRule.PROGRESS) {
			workingTicks++;
			progress += workingTicks / InductionRule.HEAT_PER_PROGRESS;
		}
		assertEquals(workingTicks + 1, ticks);
		assertEquals(505, ticks);
		assertEquals(1, finished);
	}

	@Test
	void aHotFurnaceIsFasterThanACold() {
		inputs = 64;
		int cold = ticksToFirstFinish();

		InductionRuleTest hot = new InductionRuleTest();
		hot.inputs = 64;
		hot.furnace.setHeat(InductionRule.MAX_HEAT);
		int hotTicks = hot.ticksToFirstFinish();

		assertTrue(hotTicks < cold, hotTicks + " vs " + cold);
		int perTick = InductionRule.MAX_HEAT / InductionRule.HEAT_PER_PROGRESS;
		assertEquals(Math.ceilDiv(InductionRule.PROGRESS, perTick) + 1, hotTicks);
	}

	@Test
	void redstoneKeepsTheHeatWithoutWork() {
		furnace.setHeat(100);
		furnace.buffer().setEnergy(1000);

		tick(true);
		assertEquals(101, furnace.heat());
		assertEquals(1000 - InductionRule.HEAT_ENERGY, furnace.buffer().energy());
		assertTrue(active);

		tick(false);
		assertEquals(101 - InductionRule.COOLING, furnace.heat());
	}

	@Test
	void withoutEnergyItCoolsDownToZeroAndGoesDark() {
		furnace.setHeat(6);
		inputs = 1;
		tick(false);
		assertEquals(2, furnace.heat());
		tick(false);
		assertEquals(0, furnace.heat());
		assertFalse(active);
	}

	@Test
	void missingWorkEnergyKeepsTheProgressMissingWorkResetsIt() {
		inputs = 1;
		furnace.setHeat(InductionRule.MAX_HEAT);
		furnace.setProgress(1000);
		active = true;
		furnace.buffer().setEnergy(10);

		tick(false);
		assertFalse(active);
		assertEquals(1000, furnace.progress());

		inputs = 0;
		tick(false);
		assertEquals(0, furnace.progress());
	}

	@Test
	void aRedstoneDustAddsTenThousand() {
		redstone = 1;
		tick(false);
		assertEquals(InductionRule.STORAGE, furnace.buffer().energy());
		assertEquals(0, redstone);
	}

	@Test
	void packet129Explodes() {
		assertEquals(0, furnace.buffer().inject(128));
		assertEquals(0, explosions);
		assertEquals(0, furnace.buffer().inject(129));
		assertEquals(1, explosions);
		assertEquals(128, furnace.buffer().energy());
	}

	@Test
	void ceilingIsThePlainStorage() {
		assertEquals(10000, furnace.buffer().ceiling());
		furnace.buffer().setEnergy(10000 - 128);
		assertTrue(furnace.buffer().demands());
		furnace.buffer().setEnergy(10000 - 127);
		assertFalse(furnace.buffer().demands());
	}
}
