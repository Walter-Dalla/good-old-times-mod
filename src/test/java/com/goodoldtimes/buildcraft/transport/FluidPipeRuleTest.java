package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.Random;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;

class FluidPipeRuleTest {
	private static final long START = 1000;
	private static final String WATER = "water";
	private static final String LAVA = "lava";

	private static FluidPipeRule<String> pipe(PipeKind kind) {
		return new FluidPipeRule<>(kind, new Random(42));
	}

	@Test
	void anEmptyFaceTakesItsRoomInOneCallThenWhatTheFlowFrees() {
		FluidPipeRule<String> pipe = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		int[] taken = new int[21];
		for (int k = 0; k <= 20; k++) {
			taken[k] = pipe.fill(MjSide.DOWN, 1000, WATER, true, START + k);
			pipe.tick(START + k);
		}
		assertEquals(270, taken[0]);
		for (int k = 1; k <= 11; k++) {
			assertEquals(0, taken[k], "tick " + k);
		}
		for (int k = 12; k <= 20; k++) {
			assertEquals(20, taken[k], "tick " + k);
		}
	}

	@Test
	void theFirstUnitsReachTheCentreElevenTicksAfterTheFill() {
		FluidPipeRule<String> pipe = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		pipe.fill(MjSide.DOWN, 1000, WATER, true, START);
		pipe.tick(START);
		int first = -1;
		for (int k = 1; k < 60 && first < 0; k++) {
			pipe.tick(START + k);
			if (pipe.centreUnits() > 0) {
				first = k;
			}
		}
		assertEquals(11, first);
		assertEquals(20, pipe.centreUnits());
		assertEquals(250, pipe.units(MjSide.DOWN));
		assertEquals(WATER, pipe.centreFluid());
	}

	@Test
	void aSecondFluidIsRefused() {
		FluidPipeRule<String> pipe = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		pipe.fill(MjSide.DOWN, 100, WATER, true, START);
		assertEquals(0, pipe.fill(MjSide.DOWN, 100, LAVA, true, START));
		assertEquals(WATER, pipe.fluid(MjSide.DOWN));
		assertEquals(100, pipe.units(MjSide.DOWN));
	}

	@Test
	void theGoldenPipeHoldsMoreAndCrossesFaster() {
		FluidPipeRule<String> stone = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		FluidPipeRule<String> gold = pipe(PipeKind.GOLDEN_WATERPROOF_PIPE);
		assertEquals(270, stone.fill(MjSide.DOWN, 1000, WATER, true, START));
		assertEquals(330, gold.fill(MjSide.DOWN, 1000, WATER, true, START));
		gold.tick(START);
		int first = -1;
		for (int k = 1; k < 30 && first < 0; k++) {
			gold.tick(START + k);
			if (gold.centreUnits() > 0) {
				first = k;
			}
		}
		assertEquals(3, first);
		assertEquals(80, gold.centreUnits());
	}

	@Test
	void anAskingFillChangesNothingButTheInputMark() {
		FluidPipeRule<String> pipe = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		assertEquals(270, pipe.fill(MjSide.NORTH, 1000, WATER, false, START));
		assertEquals(0, pipe.units(MjSide.NORTH));
		assertEquals(true, pipe.isInput(MjSide.NORTH));
	}

	@Test
	void theLevelAveragesTheLastHundredTicks() {
		FluidPipeRule<String> pipe = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		pipe.fill(MjSide.DOWN, 1000, WATER, true, START);
		pipe.tick(START);
		assertEquals(2 / 250f, pipe.level(MjSide.DOWN));
		assertEquals(0f, pipe.centreLevel());
		for (int k = 1; k < 100; k++) {
			pipe.tick(START + k);
		}
		assertEquals(90, pipe.units(MjSide.DOWN));
		assertEquals(180, pipe.centreUnits());
		assertEquals(117 / 250f, pipe.level(MjSide.DOWN));
		assertEquals(151 / 250f, pipe.centreLevel());
	}

	/** Open faces answer with a taker each; the takers count what they took. */
	private static final class Sinks implements FluidPipeRule.Outlet<String> {
		private final IntUnaryOperator[] takers = new IntUnaryOperator[6];
		private final int[] taken = new int[6];
		private int refusals;

		Sinks open(MjSide face, IntUnaryOperator taker) {
			takers[face.ordinal()] = taker;
			return this;
		}

		@Override
		public boolean open(MjSide face) {
			return takers[face.ordinal()] != null;
		}

		@Override
		public int accept(MjSide face, int units, String fluid) {
			int took = takers[face.ordinal()].applyAsInt(units);
			taken[face.ordinal()] += took;
			if (took == 0) {
				refusals++;
			}
			return took;
		}

		int taken(MjSide face) {
			return taken[face.ordinal()];
		}

		int total() {
			int total = 0;
			for (int units : taken) {
				total += units;
			}
			return total;
		}
	}

	@Test
	void oneInputSharesEvenlyBetweenTwoOutputs() {
		FluidPipeRule<String> pipe = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		Sinks sinks = new Sinks().open(MjSide.NORTH, n -> n).open(MjSide.SOUTH, n -> n);
		int first = -1;
		for (int k = 0; k < 60; k++) {
			pipe.fill(MjSide.DOWN, 1000, WATER, true, START + k);
			pipe.tick(START + k, sinks);
			assertEquals(sinks.taken(MjSide.NORTH), sinks.taken(MjSide.SOUTH), "tick " + k);
			if (first < 0 && sinks.taken(MjSide.NORTH) > 0) {
				first = k;
			}
		}
		assertEquals(33, first);
		assertEquals(270, sinks.taken(MjSide.NORTH));
		assertEquals(270, sinks.taken(MjSide.SOUTH));
	}

	@Test
	void onlyTheOpenFaceGetsFluid() {
		// The iron pipe opens one face only.
		FluidPipeRule<String> pipe = pipe(PipeKind.IRON_WATERPROOF_PIPE);
		Sinks sinks = new Sinks().open(MjSide.NORTH, n -> n);
		for (int k = 0; k < 60; k++) {
			pipe.fill(MjSide.DOWN, 1000, WATER, true, START + k);
			pipe.tick(START + k, sinks);
		}
		assertEquals(540, sinks.taken(MjSide.NORTH));
		assertEquals(540, sinks.total());
		assertEquals(690, pipe.totalUnits());
	}

	@Test
	void anInputIsNeverAnOutputAndTurnsIntoOneAfterTwentyEmptyTicks() {
		FluidPipeRule<String> pipe = new FluidPipeRule<>(PipeKind.STONE_WATERPROOF_PIPE, new Random(7));
		Sinks sinks = new Sinks().open(MjSide.DOWN, n -> n).open(MjSide.NORTH, n -> n);
		pipe.fill(MjSide.DOWN, 100, WATER, true, START);
		int lastHeld = -1;
		int output = -1;
		for (int k = 0; k < 80; k++) {
			pipe.tick(START + k, sinks);
			assertFalse(pipe.isInput(MjSide.DOWN) && pipe.isOutput(MjSide.DOWN), "tick " + k);
			if (pipe.units(MjSide.DOWN) != 0) {
				lastHeld = k;
			}
			if (output < 0 && pipe.isOutput(MjSide.DOWN)) {
				output = k;
			}
			if (k == 34) {
				assertTrue(pipe.isInput(MjSide.DOWN));
			}
			if (k == 35) {
				assertFalse(pipe.isInput(MjSide.DOWN));
			}
		}
		assertEquals(14, lastHeld);
		assertEquals(36, output);
		assertEquals(100, sinks.taken(MjSide.NORTH));
		assertEquals(0, sinks.taken(MjSide.DOWN));
	}

	@Test
	void anOutputThatRefusesTwentyTimesBouncesBackIntoAnInput() {
		FluidPipeRule<String> pipe = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		Sinks sinks = new Sinks().open(MjSide.NORTH, n -> 0);
		int bounced = -1;
		int refusalsThen = -1;
		for (int k = 0; k < 80 && bounced < 0; k++) {
			pipe.fill(MjSide.DOWN, 1000, WATER, true, START + k);
			pipe.tick(START + k, sinks);
			if (pipe.isInput(MjSide.NORTH)) {
				bounced = k;
				refusalsThen = sinks.refusals;
			}
		}
		assertEquals(53, bounced);
		assertEquals(21, refusalsThen);
		// What was refused went back to the centre: the centre and the face are full, nothing left.
		assertEquals(270, pipe.centreUnits());
		assertEquals(270, pipe.units(MjSide.NORTH));
		pipe.fill(MjSide.DOWN, 1000, WATER, true, START + 54);
		pipe.tick(START + 54, sinks);
		assertFalse(pipe.isOutput(MjSide.NORTH));
	}

	@Test
	void anOutputServedAfterAPartialOneCountsAsFull() {
		// South takes 1 unit a call, so its section stays nearly full. When south is served first in
		// a tick, north takes its whole share yet the running total marks it full, and the second
		// round gives it nothing: north gets 10 that tick instead of 19.
		FluidPipeRule<String> pipe = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		Sinks sinks = new Sinks().open(MjSide.NORTH, n -> n).open(MjSide.SOUTH, n -> Math.min(n, 1));
		int in = 0;
		for (int k = 0; k < 200; k++) {
			int before = sinks.taken(MjSide.NORTH);
			in += pipe.fill(MjSide.DOWN, 1000, WATER, true, START + k);
			pipe.tick(START + k, sinks);
			int north = sinks.taken(MjSide.NORTH) - before;
			if (k >= 150 && k < 170) {
				assertTrue(north == 19 || north == 10, "tick " + k + ": " + north);
			}
		}
		assertEquals(3423, in);
		assertEquals(2303, sinks.taken(MjSide.NORTH));
		assertEquals(167, sinks.taken(MjSide.SOUTH));
		assertEquals(953, pipe.totalUnits());
		assertEquals(270, pipe.centreUnits());
	}

	@Test
	void nothingIsCreatedOrLost() {
		FluidPipeRule<String> pipe = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		Sinks sinks = new Sinks()
				.open(MjSide.NORTH, n -> n)
				.open(MjSide.SOUTH, n -> Math.min(n, 7))
				.open(MjSide.EAST, n -> 0);
		int in = 0;
		for (int k = 0; k < 200; k++) {
			in += pipe.fill(MjSide.DOWN, 1000, WATER, true, START + k);
			if (k % 3 == 0) {
				in += pipe.fill(MjSide.UP, 50, WATER, true, START + k);
			}
			pipe.tick(START + k, sinks);
			assertEquals(in, sinks.total() + pipe.totalUnits(), "tick " + k);
		}
		assertEquals(3932, in);
		assertEquals(2717, sinks.total());
		assertEquals(1215, pipe.totalUnits());
	}

	@Test
	void aRoomQueryChangesNothingNotEvenTheInputMark() {
		FluidPipeRule<String> pipe = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		assertEquals(270, pipe.room(MjSide.NORTH, WATER));
		assertFalse(pipe.isInput(MjSide.NORTH));
		pipe.fill(MjSide.NORTH, 100, WATER, true, START);
		assertEquals(170, pipe.room(MjSide.NORTH, WATER));
		assertEquals(0, pipe.room(MjSide.NORTH, LAVA));
		assertEquals(0, pipe.room(MjSide.SOUTH, null));
		assertEquals(100, pipe.units(MjSide.NORTH));
		assertFalse(pipe.isInput(MjSide.SOUTH));
	}

	@Test
	void aResetFaceLosesWhatItHeldAndTakesAnyFluid() {
		FluidPipeRule<String> pipe = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		pipe.fill(MjSide.NORTH, 100, WATER, true, START);
		pipe.reset(MjSide.NORTH);
		assertEquals(0, pipe.units(MjSide.NORTH));
		assertEquals(null, pipe.fluid(MjSide.NORTH));
		assertEquals(270, pipe.fill(MjSide.NORTH, 1000, LAVA, true, START));
		pipe.tick(START);
		for (int k = 1; k < 60; k++) {
			pipe.tick(START + k);
		}
		// Nothing of the lost water comes out anywhere: only the lava is left.
		assertEquals(270, pipe.totalUnits());
	}

	@Test
	void aRuleRebuiltFromItsSavedStateGoesOnTheSame() {
		int savedAt = 37;
		Random random = new Random(42);
		FluidPipeRule<String> original = new FluidPipeRule<>(PipeKind.STONE_WATERPROOF_PIPE, random);
		Sinks sinks = new Sinks().open(MjSide.NORTH, n -> n).open(MjSide.SOUTH, n -> Math.min(n, 7));
		for (int k = 0; k < savedAt; k++) {
			original.fill(MjSide.DOWN, 1000, WATER, true, START + k);
			original.tick(START + k, sinks);
		}
		// The copy draws from the same random source, at the same point of it.
		Random copyRandom = new Random(42);
		for (int n = 0; n < savedAt * 40; n++) {
			copyRandom.nextInt(6);
		}
		FluidPipeRule<String> copy = new FluidPipeRule<>(PipeKind.STONE_WATERPROOF_PIPE, copyRandom);
		for (MjSide face : MjSide.values()) {
			copy.loadSection(face, original.section(face));
			copy.setInput(face, original.isInput(face));
		}
		copy.loadCentre(original.centreSection());
		assertEquals(original.totalUnits(), copy.totalUnits());
		Sinks copySinks = new Sinks().open(MjSide.NORTH, n -> n).open(MjSide.SOUTH, n -> Math.min(n, 7));
		int originalBefore = sinks.total();
		for (int k = savedAt; k < savedAt + 80; k++) {
			assertEquals(original.fill(MjSide.DOWN, 1000, WATER, true, START + k), copy.fill(MjSide.DOWN, 1000, WATER, true, START + k));
			original.tick(START + k, sinks);
			copy.tick(START + k, copySinks);
			for (MjSide face : MjSide.values()) {
				assertEquals(original.units(face), copy.units(face), face + " at tick " + k);
				assertEquals(original.isInput(face), copy.isInput(face), face + " input at tick " + k);
			}
			assertEquals(original.centreUnits(), copy.centreUnits(), "centre at tick " + k);
		}
		assertEquals(sinks.total() - originalBefore, copySinks.total());
		assertTrue(copySinks.total() > 0);
	}

	@Test
	void savedSlotsOfAnotherDelayCountAsEmpty() {
		FluidPipeRule<String> pipe = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		pipe.loadSection(MjSide.NORTH, new FluidPipeRule.SectionState<>(50, 10, new int[2], new int[2], WATER, 0));
		assertEquals(50, pipe.units(MjSide.NORTH));
		assertEquals(WATER, pipe.fluid(MjSide.NORTH));
		assertEquals(6, pipe.section(MjSide.NORTH).arriving().length);
	}

	@Test
	void onlyFluidPipesHaveTheRule() {
		assertThrows(IllegalArgumentException.class, () -> pipe(PipeKind.STONE_CONDUCTIVE_PIPE));
	}
}
