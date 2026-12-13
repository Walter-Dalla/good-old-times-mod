package com.goodoldtimes.advancedmachines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.advancedmachines.SpinRule.Event;
import com.goodoldtimes.ic2.machine.Upgrades;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The spin tick. Expected numbers stepped from the statements of TileEntityAdvancedMachine.tick in
 * jshell, never rate × ticks.
 */
class SpinRuleTest {
	/** Work always or never, a redstone signal, counted finishes. */
	private static final class FakeMachine implements SpinRule.Machine {
		boolean work;
		boolean redstone;
		int finished;
		int feeds;

		FakeMachine(boolean work, boolean redstone) {
			this.work = work;
			this.redstone = redstone;
		}

		@Override
		public boolean canOperate() {
			return work;
		}

		@Override
		public boolean redstone() {
			return redstone;
		}

		@Override
		public void feed() {
			feeds++;
		}

		@Override
		public void finish() {
			finished++;
		}
	}

	private static final int PLENTY = 1_000_000_000;

	private final SpinRule rule = new SpinRule();
	private final AdvancedBuffer buffer = new AdvancedBuffer(() -> {
	});

	private static Upgrades overclockers(int n) {
		return new Upgrades(n, 0, 0);
	}

	/** Ticks from a stopped machine with plenty of energy: {first finish tick, first tick at max speed}. */
	private int[] firstOperationAndMaxSpeed(int overclockers) {
		buffer.setEnergy(PLENTY);
		FakeMachine machine = new FakeMachine(true, false);
		Upgrades upgrades = overclockers(overclockers);
		int firstOperation = -1;
		int atMax = -1;
		for (int t = 1; t <= 20000 && (firstOperation < 0 || atMax < 0); t++) {
			rule.tick(buffer, upgrades, machine);
			if (firstOperation < 0 && machine.finished == 1) {
				firstOperation = t;
			}
			if (atMax < 0 && rule.speed() == SpinRule.maxSpeed(upgrades)) {
				atMax = t;
			}
		}
		return new int[] {firstOperation, atMax};
	}

	@Test
	void ratesFollowTheOverclockers() {
		assertEquals(3, SpinRule.acceleratingCost(overclockers(0)));
		assertEquals(1, SpinRule.acceleration(overclockers(0)));
		assertEquals(7500, SpinRule.maxSpeed(overclockers(0)));
		assertEquals(48, SpinRule.acceleratingCost(overclockers(4)));
		assertEquals(6, SpinRule.acceleration(overclockers(4)));
		assertEquals(9500, SpinRule.maxSpeed(overclockers(4)));
		assertEquals(Integer.MAX_VALUE, SpinRule.acceleratingCost(overclockers(32)));
		assertEquals(3402823, SpinRule.acceleration(overclockers(32)));
	}

	@Test
	void withoutOverclockersTheFirstOperationTakes505TicksAndMaxSpeed7500() {
		int[] ticks = firstOperationAndMaxSpeed(0);
		assertEquals(505, ticks[0]);
		assertEquals(7500, ticks[1]);
	}

	@Test
	void oneOverclockerOnlyRaisesTheTopSpeed() {
		int[] ticks = firstOperationAndMaxSpeed(1);
		assertEquals(505, ticks[0]);
		assertEquals(8000, ticks[1]);
	}

	@Test
	void twoOverclockers() {
		int[] ticks = firstOperationAndMaxSpeed(2);
		assertEquals(354, ticks[0]);
		assertEquals(4250, ticks[1]);
	}

	@Test
	void fourOverclockers() {
		int[] ticks = firstOperationAndMaxSpeed(4);
		assertEquals(203, ticks[0]);
		assertEquals(1585, ticks[1]);
	}

	@Test
	void reachingMaxSpeedCosts22500AndThenAnOperationIs16TicksAnd48Eu() {
		buffer.setEnergy(PLENTY);
		FakeMachine machine = new FakeMachine(true, false);
		for (int t = 1; t <= 7500; t++) {
			rule.tick(buffer, Upgrades.NONE, machine);
		}
		assertEquals(7500, rule.speed());
		assertEquals(PLENTY - 22500, buffer.energy());

		int lastFinish = -1;
		int energyAtLastFinish = 0;
		for (int t = 7501; t <= 9000; t++) {
			int before = machine.finished;
			rule.tick(buffer, Upgrades.NONE, machine);
			if (machine.finished > before) {
				if (lastFinish > 0) {
					assertEquals(16, t - lastFinish);
					assertEquals(48, energyAtLastFinish - buffer.energy());
				}
				lastFinish = t;
				energyAtLastFinish = buffer.energy();
			}
		}
		assertTrue(lastFinish > 0);
	}

	@Test
	void anOperationEndsAndTheSpinStartsAgainInTheSameTick() {
		buffer.setEnergy(PLENTY);
		FakeMachine machine = new FakeMachine(true, false);
		SpinRule.Tick first = rule.tick(buffer, Upgrades.NONE, machine);
		assertEquals(Set.of(Event.START), first.events());
		assertTrue(first.active());
		for (int t = 2; t < 505; t++) {
			assertEquals(Set.of(), rule.tick(buffer, Upgrades.NONE, machine).events());
		}
		SpinRule.Tick finish = rule.tick(buffer, Upgrades.NONE, machine);
		assertEquals(Set.of(Event.END, Event.START), finish.events());
		assertTrue(finish.active());
		assertEquals(1, machine.finished);
	}

	@Test
	void redstoneAloneSpinsAndSpendsWithProgressStaying0() {
		buffer.setEnergy(100);
		FakeMachine machine = new FakeMachine(false, true);
		for (int t = 1; t <= 40; t++) {
			SpinRule.Tick tick = rule.tick(buffer, Upgrades.NONE, machine);
			assertEquals(t == 1 ? Set.of(Event.START) : Set.of(), tick.events());
			assertEquals(0, rule.progress());
		}
		// 34 ticks of 3 EU from 100, then 6 ticks of spin-down by 4 from 34.
		assertEquals(-2, buffer.energy());
		assertEquals(10, rule.speed());
		assertTrue(rule.active());
		assertEquals(0, machine.finished);
	}

	@Test
	void spinDownBy4AndInterruptAt0() {
		buffer.setEnergy(30);
		FakeMachine machine = new FakeMachine(false, true);
		for (int t = 1; t <= 10; t++) {
			rule.tick(buffer, Upgrades.NONE, machine);
		}
		assertEquals(10, rule.speed());
		assertEquals(0, buffer.energy());
		assertEquals(Set.of(), rule.tick(buffer, Upgrades.NONE, machine).events());
		assertEquals(6, rule.speed());
		assertEquals(Set.of(), rule.tick(buffer, Upgrades.NONE, machine).events());
		assertEquals(2, rule.speed());
		SpinRule.Tick stop = rule.tick(buffer, Upgrades.NONE, machine);
		assertEquals(0, rule.speed());
		assertEquals(Set.of(Event.INTERRUPT), stop.events());
		assertFalse(stop.active());
		assertEquals(Set.of(), rule.tick(buffer, Upgrades.NONE, machine).events());
	}

	@Test
	void progressResetsWhenTheWorkGoesAway() {
		buffer.setEnergy(PLENTY);
		FakeMachine machine = new FakeMachine(true, false);
		for (int t = 1; t <= 200; t++) {
			rule.tick(buffer, Upgrades.NONE, machine);
		}
		assertEquals(576, rule.progress());
		assertEquals(200, rule.speed());

		machine.work = false;
		int energy = buffer.energy();
		SpinRule.Tick tick = rule.tick(buffer, Upgrades.NONE, machine);
		assertEquals(0, rule.progress());
		assertEquals(196, rule.speed());
		assertEquals(energy, buffer.energy());
		assertTrue(tick.active());
	}

	@Test
	void energyGoesBelow0OnTheLastSpentTick() {
		buffer.setEnergy(4);
		FakeMachine machine = new FakeMachine(true, false);
		rule.tick(buffer, Upgrades.NONE, machine);
		assertEquals(1, buffer.energy());
		assertEquals(1, rule.speed());
		rule.tick(buffer, Upgrades.NONE, machine);
		assertEquals(-2, buffer.energy());
		assertEquals(2, rule.speed());
		SpinRule.Tick tick = rule.tick(buffer, Upgrades.NONE, machine);
		assertEquals(-2, buffer.energy());
		assertEquals(0, rule.speed());
		assertEquals(Set.of(Event.INTERRUPT), tick.events());
	}

	@Test
	void withoutEnergyTheMachineCoastsAndKeepsOperating() {
		buffer.setEnergy(3000);
		FakeMachine machine = new FakeMachine(true, false);
		int interruptAt = -1;
		for (int t = 1; t <= 1500; t++) {
			if (rule.tick(buffer, Upgrades.NONE, machine).events().contains(Event.INTERRUPT)) {
				interruptAt = t;
			}
		}
		assertEquals(0, buffer.energy());
		assertEquals(5, machine.finished);
		assertEquals(194, rule.progress());
		assertEquals(1250, interruptAt);
	}

	@Test
	void thirtyTwoOverclockersOverflowTheSixteenBitSpeedAsIn41() {
		// Stepped in jshell: acceleration 3402823 wraps to -5049 as a short, the cost saturates at
		// Integer.MAX_VALUE, and the negative speed drops back to 0 on the next tick.
		buffer.setEnergy(2_000_000_000);
		FakeMachine machine = new FakeMachine(true, false);
		Upgrades upgrades = overclockers(32);
		SpinRule.Tick first = rule.tick(buffer, upgrades, machine);
		assertEquals(-5049, rule.speed());
		assertEquals(-147_483_647, buffer.energy());
		assertEquals(-168, rule.progress());
		assertEquals(Set.of(Event.START), first.events());

		SpinRule.Tick second = rule.tick(buffer, upgrades, machine);
		assertEquals(0, rule.speed());
		assertEquals(-147_483_647, buffer.energy());
		assertEquals(-168, rule.progress());
		assertEquals(Set.of(Event.INTERRUPT), second.events());
		assertFalse(second.active());
	}

	@Test
	void theLowerSlotIsReadOnlyAtOrUnderTheCeiling() {
		FakeMachine machine = new FakeMachine(false, false);
		buffer.setEnergy(5031);
		rule.tick(buffer, Upgrades.NONE, machine);
		assertEquals(1, machine.feeds);
		buffer.setEnergy(5032);
		rule.tick(buffer, Upgrades.NONE, machine);
		assertEquals(1, machine.feeds);
	}
}
