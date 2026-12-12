package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.Random;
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
		assertEquals(WATER, pipe.centreLiquid());
	}

	@Test
	void aSecondLiquidIsRefused() {
		FluidPipeRule<String> pipe = pipe(PipeKind.STONE_WATERPROOF_PIPE);
		pipe.fill(MjSide.DOWN, 100, WATER, true, START);
		assertEquals(0, pipe.fill(MjSide.DOWN, 100, LAVA, true, START));
		assertEquals(WATER, pipe.liquid(MjSide.DOWN));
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

	@Test
	void onlyLiquidPipesHaveTheRule() {
		assertThrows(IllegalArgumentException.class, () -> pipe(PipeKind.STONE_CONDUCTIVE_PIPE));
	}
}
