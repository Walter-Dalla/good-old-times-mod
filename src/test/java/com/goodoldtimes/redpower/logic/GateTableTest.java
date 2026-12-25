package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.FaceFrame.ALL;
import static com.goodoldtimes.redpower.logic.FaceFrame.BACK;
import static com.goodoldtimes.redpower.logic.FaceFrame.FRONT;
import static com.goodoldtimes.redpower.logic.FaceFrame.LEFT;
import static com.goodoldtimes.redpower.logic.FaceFrame.RIGHT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class GateTableTest {
	private static final int INPUTS = RIGHT | BACK | LEFT;

	@Test
	void elevenKindsAreInTheTable() {
		assertEquals(11, Arrays.stream(GateKind.values()).filter(kind -> kind.family() == GateKind.Family.TABLE).count());
		for (GateKind kind : GateKind.values()) {
			if (kind.family() != GateKind.Family.TABLE) {
				assertThrows(IllegalArgumentException.class, () -> GateTable.outputs(kind, 0, 0, 0), kind.id());
				assertThrows(IllegalArgumentException.class, () -> GateTable.joins(kind, 0), kind.id());
			}
		}
	}

	@Test
	void theFourGatesOfThreeInputs() {
		assertLit(GateKind.NOR, 0, 0);
		assertLit(GateKind.OR, 0, RIGHT, BACK, LEFT, RIGHT | BACK, RIGHT | LEFT, BACK | LEFT, INPUTS);
		assertLit(GateKind.NAND, 0, 0, RIGHT, BACK, LEFT, RIGHT | BACK, RIGHT | LEFT, BACK | LEFT);
		assertLit(GateKind.AND, 0, INPUTS);
	}

	@Test
	void anInputTurnedOffCountsForNothing() {
		int[] off = {0, RIGHT, BACK, LEFT, BACK | LEFT, RIGHT | LEFT, RIGHT | BACK};
		for (GateKind kind : List.of(GateKind.NOR, GateKind.OR, GateKind.NAND, GateKind.AND)) {
			assertEquals(off.length, kind.configs());
			for (int config = 0; config < off.length; config++) {
				assertEquals(INPUTS & ~off[config], GateTable.inputs(kind, config));
				assertEquals(ALL & ~off[config], GateTable.joins(kind, config));
				for (int inputs = 0; inputs <= ALL; inputs++) {
					assertEquals(GateTable.outputs(kind, inputs & ~off[config], config, 0), GateTable.outputs(kind, inputs, config, 0));
				}
			}
		}
		assertLit(GateKind.AND, 6, LEFT, LEFT | RIGHT, LEFT | BACK, INPUTS);
		assertLit(GateKind.NOR, 4, 0, BACK, LEFT, BACK | LEFT);
	}

	@Test
	void xnorAndXorJoinNoWireBehind() {
		assertLit(GateKind.XNOR, 0, 0, BACK, RIGHT | LEFT, INPUTS);
		assertLit(GateKind.XOR, 0, RIGHT, LEFT, RIGHT | BACK, BACK | LEFT);
		assertEquals(RIGHT | LEFT | FRONT, GateTable.joins(GateKind.XNOR, 0));
		assertEquals(RIGHT | LEFT | FRONT, GateTable.joins(GateKind.XOR, 0));
	}

	@Test
	void notAndBufferLoseTheSideTurnedOff() {
		int[] not = {RIGHT | LEFT | FRONT, LEFT | FRONT, RIGHT | LEFT, RIGHT | FRONT, RIGHT, FRONT, LEFT};
		assertEquals(not.length, GateKind.NOT.configs());
		for (int config = 0; config < not.length; config++) {
			assertEquals(not[config], GateTable.outputs(GateKind.NOT, 0, config, 0));
			assertEquals(0, GateTable.outputs(GateKind.NOT, BACK, config, not[config]));
			assertEquals(BACK | not[config], GateTable.joins(GateKind.NOT, config));
		}
		int[] buffer = {RIGHT | LEFT | FRONT, LEFT | FRONT, RIGHT | FRONT, FRONT};
		assertEquals(buffer.length, GateKind.BUFFER.configs());
		for (int config = 0; config < buffer.length; config++) {
			assertEquals(buffer[config], GateTable.outputs(GateKind.BUFFER, BACK, config, 0));
			assertEquals(0, GateTable.outputs(GateKind.BUFFER, 0, config, buffer[config]));
			assertEquals(BACK | buffer[config], GateTable.joins(GateKind.BUFFER, config));
		}
	}

	@Test
	void theBackOfTheMultiplexerChoosesTheSide() {
		assertLit(GateKind.MULTIPLEXER, 0, RIGHT, RIGHT | LEFT, BACK | LEFT, INPUTS);
		assertLit(GateKind.MULTIPLEXER, 1, LEFT, RIGHT | LEFT, BACK | RIGHT, INPUTS);
	}

	@Test
	void theTransparentLatchHoldsWhatIsLitWhileItsBackIsDark() {
		int[] lit = {FRONT | RIGHT, FRONT | LEFT};
		int[] data = {LEFT, RIGHT};
		for (int config = 0; config < 2; config++) {
			assertEquals(lit[config], GateTable.outputs(GateKind.TRANSPARENT_LATCH, BACK | data[config], config, 0));
			assertEquals(0, GateTable.outputs(GateKind.TRANSPARENT_LATCH, BACK, config, lit[config]));
			assertEquals(0, GateTable.outputs(GateKind.TRANSPARENT_LATCH, data[config], config, 0));
			assertEquals(lit[config], GateTable.outputs(GateKind.TRANSPARENT_LATCH, 0, config, lit[config]));
			assertEquals(lit[config], GateTable.outputs(GateKind.TRANSPARENT_LATCH, 0, config, lit[1 - config]), "turned while it holds");
		}
	}

	@Test
	void theLightSensorIsLitAboveItsThreshold() {
		for (int config = 0; config < GateKind.LIGHT_SENSOR.configs(); config++) {
			assertEquals(0, GateTable.outputs(GateKind.LIGHT_SENSOR, config * 4, config, FRONT));
			assertEquals(FRONT, GateTable.outputs(GateKind.LIGHT_SENSOR, config * 4 + 1, config, 0));
		}
		assertEquals(0, GateTable.inputs(GateKind.LIGHT_SENSOR, 0));
		assertEquals(ALL, GateTable.joins(GateKind.LIGHT_SENSOR, 0));
	}

	/** The gate lights its front for these states of its three other sides and for no other, whatever the front reads. */
	private static void assertLit(GateKind kind, int config, Integer... lit) {
		for (int inputs = 0; inputs <= ALL; inputs++) {
			int expected = List.of(lit).contains(inputs & INPUTS) ? FRONT : 0;
			assertEquals(expected, GateTable.outputs(kind, inputs, config, 0), kind + ", inputs " + inputs);
			assertEquals(expected, GateTable.outputs(kind, inputs, config, FRONT), kind + ", lit, inputs " + inputs);
		}
	}
}
