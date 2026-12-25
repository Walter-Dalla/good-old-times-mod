package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.FaceFrame.ALL;
import static com.goodoldtimes.redpower.logic.FaceFrame.BACK;
import static com.goodoldtimes.redpower.logic.FaceFrame.FRONT;
import static com.goodoldtimes.redpower.logic.FaceFrame.LEFT;
import static com.goodoldtimes.redpower.logic.FaceFrame.RIGHT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The machine of a gate alone, with a switch on each side. With wires, beside the original: oracle case redpower-gates. */
class GateMachineTest {
	/** Switches, a clock, a light and numbers drawn in order. */
	private static final class Host implements GatePort {
		final GateMachine machine;
		/** Whether each side has a wire on which the gate reads back what it lights there. */
		final boolean wired;
		int switches;
		long now = 1000;
		long dayTime;
		int light;
		int told;
		int saves;
		private int wires;

		Host(GateKind kind, boolean wired) {
			this.wired = wired;
			machine = new GateMachine(kind, this);
			machine.inputChanged();
		}

		Host(GateKind kind) {
			this(kind, false);
		}

		@Override
		public int input(int locals, int channel) {
			return channel == 0 ? (switches | wires) & locals : 0;
		}

		@Override
		public void outputsChanged() {
			told++;
			if (wired) {
				wires = machine.outputs();
				machine.inputChanged();
			}
		}

		@Override
		public void stateChanged() {
			saves++;
		}

		@Override
		public long now() {
			return now;
		}

		@Override
		public long dayTime() {
			return dayTime;
		}

		@Override
		public int random(int bound) {
			return 0;
		}

		@Override
		public int light() {
			return light;
		}

		Host on(int sides) {
			switches |= sides;
			machine.inputChanged();
			return this;
		}

		Host off(int sides) {
			switches &= ~sides;
			machine.inputChanged();
			return this;
		}

		Host run(int ticks) {
			for (int i = 0; i < ticks; i++) {
				now++;
				dayTime++;
				machine.tick();
			}
			return this;
		}

		/** The sides lit after each of the next ticks. */
		List<Integer> lit(int ticks) {
			List<Integer> lit = new ArrayList<>();
			for (int i = 0; i < ticks; i++) {
				run(1);
				lit.add(machine.outputs());
			}
			return lit;
		}
	}

	@Test
	void aTableGateAnswersTwoTicksAfterAChange() {
		Host nor = new Host(GateKind.NOR);
		assertEquals(List.of(0, FRONT, FRONT), nor.lit(3));
		assertEquals(List.of(FRONT, 0, 0), nor.on(LEFT).lit(3));
		assertEquals(2, nor.told);
	}

	@Test
	void aPulseOfOneTickIsForgottenByATableGate() {
		Host or = new Host(GateKind.OR);
		or.on(BACK).run(1);
		or.off(BACK);
		assertEquals(List.of(0, 0, 0, 0), or.lit(4));
	}

	@Test
	void aTableGateReadsAgainAtTheEndOfItsTick() {
		Host not = new Host(GateKind.NOT);
		not.run(4);
		not.on(BACK).run(1);
		not.now++;
		// The tick is due: this change waits for it.
		not.off(BACK);
		assertEquals(BACK, not.machine.state().inputs() & BACK);
		not.machine.tick();
		assertEquals(0, not.machine.outputs());
		assertEquals(List.of(0, RIGHT | LEFT | FRONT), not.lit(2));
	}

	@Test
	void theHostTellsOnlyWhenTheLitSidesChange() {
		Host toggle = new Host(GateKind.TOGGLE_LATCH);
		toggle.on(RIGHT);
		assertTrue(toggle.machine.state().is(GateState.ACTIVE));
		assertEquals(0, toggle.told, "a flag alone tells nobody");
		assertEquals(1, toggle.saves, "but it is saved");
		toggle.run(2);
		assertEquals(BACK, toggle.machine.outputs());
		assertEquals(1, toggle.told);
		toggle.machine.inputChanged();
		toggle.run(10);
		assertEquals(1, toggle.told);
		int saves = toggle.saves;
		toggle.run(10);
		assertEquals(saves, toggle.saves, "nothing changed, nothing to save");
	}

	@Test
	void aConfigurationAndAClickAreAlwaysTold() {
		Host nand = new Host(GateKind.NAND);
		nand.machine.config(1);
		assertEquals(1, nand.told);
		assertFalse(nand.machine.click(false));
		Host repeater = new Host(GateKind.REPEATER);
		assertEquals(0, repeater.machine.configs());
		repeater.machine.config(3);
		assertEquals(0, repeater.machine.state().config(), "the screwdriver chooses nothing in it");
		assertTrue(repeater.machine.click(false));
		assertEquals(1, repeater.machine.state().config());
		assertEquals(1, repeater.told);
		for (int i = 0; i < 8; i++) {
			assertTrue(repeater.machine.click(true));
		}
		assertEquals(0, repeater.machine.state().config(), "nine delays");
		Host toggle = new Host(GateKind.TOGGLE_LATCH);
		assertTrue(toggle.machine.click(false));
		assertEquals(BACK, toggle.machine.outputs());
	}

	@Test
	void aTableGateKeepsTheShownSidesInItsInputs() {
		for (GateKind kind : List.of(GateKind.NOR, GateKind.OR, GateKind.NAND, GateKind.AND, GateKind.XNOR, GateKind.XOR, GateKind.NOT,
				GateKind.BUFFER, GateKind.MULTIPLEXER, GateKind.TRANSPARENT_LATCH)) {
			for (int config = 0; config < Math.max(1, kind.configs()); config++) {
				Host gate = new Host(kind);
				gate.machine.config(config);
				gate.on(ALL).run(3);
				assertEquals(GateTable.shown(kind, config), gate.machine.state().inputs(), kind + " " + config);
			}
		}
	}

	@Test
	void theSensorKeepsFrontAndNotTheLightInItsInputs() {
		Host sensor = new Host(GateKind.LIGHT_SENSOR);
		sensor.light = 15;
		sensor.run(9);
		assertEquals(FRONT, sensor.machine.outputs());
		assertEquals(0, sensor.machine.state().inputs());
		sensor.on(ALL);
		assertEquals(FRONT, sensor.machine.state().inputs());
		sensor.run(20);
		assertEquals(FRONT, sensor.machine.state().inputs());
	}

	@Test
	void theSensorLooksEveryEightTicksAndTwoAfterAChange() {
		Host sensor = new Host(GateKind.LIGHT_SENSOR);
		sensor.machine.config(2);
		sensor.light = 8;
		sensor.run(20);
		assertEquals(0, sensor.machine.outputs(), "more than 4 times the configuration");
		sensor.light = 9;
		int wait = 0;
		while (sensor.machine.outputs() == 0) {
			sensor.run(1);
			wait++;
		}
		assertTrue(wait <= 8);
		assertEquals(sensor.now + 2, sensor.machine.state().tickAt());
		sensor.light = 0;
		assertEquals(List.of(FRONT, 0), sensor.lit(2));
	}

	@Test
	void aLoadedConfigOutOfRangeIsClamped() {
		for (GateKind kind : List.of(GateKind.NOR, GateKind.NOT, GateKind.MULTIPLEXER, GateKind.XOR, GateKind.LIGHT_SENSOR,
				GateKind.RS_LATCH, GateKind.PULSE_FORMER)) {
			Host gate = new Host(kind);
			gate.machine.state(gate.machine.state().withConfig(200));
			assertEquals(Math.max(1, kind.configs()) - 1, gate.machine.state().config(), kind.id());
			gate.on(ALL).run(20);
			gate.machine.state(gate.machine.state().withConfig(-3));
			assertEquals(0, gate.machine.state().config(), kind.id());
			gate.off(ALL).run(20);
		}
		Host repeater = new Host(GateKind.REPEATER);
		repeater.machine.state(repeater.machine.state().withConfig(9));
		assertEquals(8, repeater.machine.state().config());
	}

	@Test
	void aPendingTickIsCappedOncePerTick() {
		Host or = new Host(GateKind.OR);
		or.now = 10_000;
		or.on(BACK);
		or.now -= 5000;
		or.machine.tick();
		assertEquals(or.now + 1200, or.machine.state().tickAt());
		or.run(1199);
		assertEquals(0, or.machine.outputs());
		or.run(1);
		assertEquals(FRONT, or.machine.outputs());
	}

	@Test
	void aSideTurnedOffJoinsNothing() {
		Host and = new Host(GateKind.AND);
		assertEquals(0, and.machine.sideClass(RIGHT));
		and.machine.config(1);
		assertEquals(-1, and.machine.sideClass(RIGHT));
		assertEquals(0, and.machine.sideClass(BACK));
		assertEquals(0, and.machine.sideClass(FRONT));
		assertEquals(-1, new Host(GateKind.XOR).machine.sideClass(BACK));
		assertEquals(-1, new Host(GateKind.PULSE_FORMER).machine.sideClass(LEFT));
		assertEquals(-1, new Host(GateKind.REPEATER).machine.sideClass(RIGHT));
		assertEquals(0, new Host(GateKind.SYNCHRONIZER).machine.sideClass(FRONT));
	}

	@Test
	void aConfigurationTurnsALitSideOffAtOnce() {
		Host not = new Host(GateKind.NOT);
		not.run(3);
		assertEquals(RIGHT | LEFT | FRONT, not.machine.outputs());
		not.machine.config(2);
		assertEquals(RIGHT | LEFT, not.machine.outputs());
	}

	@Test
	void thePulseIsLitAndToldAtTheRise() {
		Host pulse = new Host(GateKind.PULSE_FORMER);
		pulse.on(BACK);
		assertEquals(FRONT, pulse.machine.outputs());
		assertEquals(1, pulse.told);
		assertEquals(List.of(FRONT, 0, 0), pulse.lit(3));
	}

	@Test
	void aLatchSwapsAtOnceAndShowsOnlyTheWinningSideForTwoTicks() {
		for (boolean wired : new boolean[] {false, true}) {
			Host latch = new Host(GateKind.RS_LATCH, wired);
			latch.run(5);
			assertEquals(RIGHT | BACK, latch.machine.outputs());
			latch.on(LEFT);
			assertEquals(LEFT, latch.machine.outputs());
			assertFalse(latch.machine.state().is(GateState.DISABLED), "its own wire fell in the same call");
			latch.off(LEFT);
			assertEquals(List.of(LEFT, LEFT | FRONT, LEFT | FRONT), latch.lit(3));
		}
	}

	@Test
	void whatEachKindDoesWithAChangeWhileItsTickIsDue() {
		assertEquals(0, inputsKeptWhileDue(GateKind.TOGGLE_LATCH, RIGHT, LEFT) & LEFT);
		assertEquals(0, inputsKeptWhileDue(GateKind.RANDOMIZER, BACK, LEFT) & LEFT);
		assertEquals(LEFT, inputsKeptWhileDue(GateKind.SYNCHRONIZER, RIGHT, LEFT) & LEFT);
		assertEquals(RIGHT, inputsKeptWhileDue(GateKind.RS_LATCH, LEFT, RIGHT) & RIGHT, "modes 0 and 1 keep them");
	}

	/** Turns one side on, and another when the tick that asks is due and has not run. */
	private static int inputsKeptWhileDue(GateKind kind, int first, int second) {
		Host gate = new Host(kind);
		gate.run(3);
		gate.on(first).run(1);
		gate.now++;
		assertTrue(gate.machine.state().isDue(gate.now), kind.id());
		gate.on(second);
		return gate.machine.state().inputs();
	}

	@Test
	void aTimerJustMadeBeatsAtOnceAndThenEveryFortyTicks() {
		for (boolean wired : new boolean[] {false, true}) {
			Host timer = new Host(GateKind.TIMER, wired);
			List<Integer> lit = timer.lit(165);
			for (int tick = 0; tick < lit.size(); tick++) {
				assertEquals(tick % 40 < 2 ? RIGHT | LEFT | FRONT : 0, lit.get(tick), "tick " + tick + ", wired " + wired);
			}
		}
	}

	@Test
	void anInputHoldsTheTimer() {
		Host timer = new Host(GateKind.TIMER);
		timer.run(10).on(BACK).run(100);
		assertEquals(0, timer.machine.outputs());
		timer.off(BACK);
		List<Integer> lit = timer.lit(38);
		assertEquals(37, lit.lastIndexOf(0) + 1);
		assertEquals(RIGHT | LEFT | FRONT, lit.get(37), "the whole interval, but the 2 ticks of the pulse");
	}

	@Test
	void theTimerAndTheStateCellHandleAChangeAtOnce() {
		Host timer = new Host(GateKind.TIMER);
		timer.run(2);
		timer.now++;
		assertTrue(timer.machine.state().isDue(timer.now));
		timer.on(BACK);
		assertEquals(BACK, timer.machine.state().inputs());
		Host cell = new Host(GateKind.STATE_CELL);
		cell.on(BACK).run(1);
		cell.now++;
		assertTrue(cell.machine.state().isDue(cell.now));
		cell.off(BACK);
		assertEquals(0, cell.machine.state().inputs());
		assertFalse(cell.machine.state().is(GateState.DISABLED));
	}

	@Test
	void aJumpOfTheClockMakesEveryPendingTickDue() {
		Host repeater = new Host(GateKind.REPEATER);
		repeater.machine.state(repeater.machine.state().withConfig(8));
		repeater.on(BACK).run(5);
		repeater.now += 10_000;
		assertEquals(List.of(FRONT), repeater.lit(1));
		Host timer = new Host(GateKind.TIMER);
		timer.machine.state(ClockRules.TIMER.withShown(timer.machine.state(), 24_000));
		timer.now = 40_000;
		timer.run(5);
		assertEquals(0, timer.machine.outputs());
		timer.now += 24_000;
		assertEquals(List.of(RIGHT | LEFT | FRONT), timer.lit(1));
	}

	@Test
	void aClockSetBackHoldsNoTickMoreThanTwelveHundred() {
		for (GateKind kind : List.of(GateKind.STATE_CELL, GateKind.COUNTER, GateKind.TOGGLE_LATCH, GateKind.PULSE_FORMER)) {
			Host gate = new Host(kind);
			gate.now = 50_000;
			gate.on(BACK | RIGHT);
			gate.off(BACK | RIGHT).on(RIGHT);
			assertTrue(gate.machine.state().tickAt() >= 0, kind.id());
			gate.now = 100;
			int waited = 0;
			while (gate.machine.state().tickAt() >= 0) {
				gate.run(1);
				waited++;
				assertTrue(waited <= 1201, kind.id());
			}
		}
	}

	@Test
	void theSequencerFollowsTheDayClock() {
		Host sequencer = new Host(GateKind.SEQUENCER);
		sequencer.machine.state(sequencer.machine.state().withInterval(6000));
		List<Integer> sides = new ArrayList<>();
		for (int quarter = 0; quarter < 4; quarter++) {
			sequencer.dayTime = quarter * 6000L;
			sequencer.machine.tick();
			sides.add(sequencer.machine.outputs());
		}
		assertEquals(List.of(RIGHT, BACK, LEFT, FRONT), sides);
		assertEquals(3, sequencer.told, "the first quarter is the side a new one lights");
		sequencer.now += 6000;
		sequencer.machine.tick();
		assertEquals(3, sequencer.told, "the gate clock is nothing to it");
	}

	@Test
	void aCounterTellsWhenItsNumberChanges() {
		Host counter = new Host(GateKind.COUNTER);
		CounterRule rule = new CounterRule();
		counter.machine.state(rule.withSettings(counter.machine.state(), 3, 3, 1));
		counter.on(RIGHT).run(2);
		assertEquals(3, counter.machine.state().count());
		assertEquals(FRONT, counter.machine.outputs());
		assertEquals(1, counter.told);
		counter.off(RIGHT).on(RIGHT).run(2);
		assertEquals(1, counter.told, "a rise at the maximum moves nothing");
		// The screen turns the front dark, and nobody is told until the number moves.
		counter.machine.state(rule.withSettings(counter.machine.state(), 5, 1, 1));
		assertEquals(0, counter.machine.outputs());
		assertEquals(1, counter.told);
		counter.off(RIGHT).on(RIGHT).run(2);
		assertEquals(4, counter.machine.state().count());
		assertEquals(2, counter.told, "no side changed with the number, and yet the front is told now");
	}

	@Test
	void aSavedGateGoesOnWhereItStopped() {
		Host repeater = new Host(GateKind.REPEATER);
		repeater.machine.state(repeater.machine.state().withConfig(8));
		repeater.on(BACK).run(100);
		Host loaded = new Host(GateKind.REPEATER);
		loaded.now = repeater.now;
		loaded.switches = BACK;
		loaded.machine.state(repeater.machine.state());
		loaded.machine.inputChanged();
		loaded.run(155);
		assertEquals(0, loaded.machine.outputs());
		loaded.run(1);
		assertEquals(FRONT, loaded.machine.outputs());
	}
}
