package com.goodoldtimes.client.buildcraft;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.gate.WireColor;
import org.junit.jupiter.api.Test;

/**
 * The wire and gate boxes against the 1.2.5 pipe renderer; the expected wire boxes were stepped
 * from its statements in jshell.
 */
class PipeWireGeometryTest {
	private static final float EPSILON = 1e-6F;

	private static void assertBoxes(List<float[]> actual, float[]... expected) {
		assertEquals(expected.length, actual.size(), "box count");
		for (int i = 0; i < expected.length; i++) {
			assertArrayEquals(expected[i], actual.get(i), EPSILON, "box " + i);
		}
	}

	@Test
	void eachColourRunsAlongItsOwnCornerOfTheCore() {
		assertArrayEquals(new float[] {0.25F, 0.75F, 0.25F}, PipeWireGeometry.centre(WireColor.RED));
		assertArrayEquals(new float[] {0.75F, 0.75F, 0.75F}, PipeWireGeometry.centre(WireColor.BLUE));
		assertArrayEquals(new float[] {0.75F, 0.25F, 0.25F}, PipeWireGeometry.centre(WireColor.GREEN));
		assertArrayEquals(new float[] {0.25F, 0.25F, 0.75F}, PipeWireGeometry.centre(WireColor.YELLOW));
	}

	@Test
	void anUnjoinedWireDrawsThreeEdgesAndTheCorner() {
		assertBoxes(PipeWireGeometry.wire(WireColor.RED, Set.of()),
				new float[] {0.2F, 0.75F, 0.25F, 0.25F, 0.8F, 0.75F},
				new float[] {0.25F, 0.75F, 0.2F, 0.75F, 0.8F, 0.25F},
				new float[] {0.2F, 0.25F, 0.2F, 0.25F, 0.75F, 0.25F},
				new float[] {0.2F, 0.75F, 0.2F, 0.25F, 0.8F, 0.25F});
	}

	@Test
	void aWireJoinedOnXReachesThatFace() {
		assertBoxes(PipeWireGeometry.wire(WireColor.RED, Set.of(MjSide.WEST)),
				new float[] {0.0F, 0.75F, 0.2F, 0.75F, 0.8F, 0.25F});
		assertBoxes(PipeWireGeometry.wire(WireColor.BLUE, Set.of(MjSide.EAST)),
				new float[] {0.25F, 0.75F, 0.75F, 1.0F, 0.8F, 0.8F});
	}

	@Test
	void aWireJoinedOnYReachesThatFace() {
		assertBoxes(PipeWireGeometry.wire(WireColor.RED, Set.of(MjSide.UP)),
				new float[] {0.2F, 0.25F, 0.2F, 0.25F, 1.0F, 0.25F});
	}

	@Test
	void aWireJoinedOnZReachesThatFace() {
		assertBoxes(PipeWireGeometry.wire(WireColor.RED, Set.of(MjSide.SOUTH)),
				new float[] {0.2F, 0.75F, 0.25F, 0.25F, 0.8F, 1.0F});
	}

	@Test
	void aTurnStopsAtTheCornerOnItsSideAndAddsTheCornerOtherwise() {
		assertBoxes(PipeWireGeometry.wire(WireColor.RED, EnumSet.of(MjSide.WEST, MjSide.UP)),
				new float[] {0.0F, 0.75F, 0.2F, 0.25F, 0.8F, 0.25F},
				new float[] {0.2F, 0.75F, 0.2F, 0.25F, 1.0F, 0.25F});
		assertBoxes(PipeWireGeometry.wire(WireColor.BLUE, EnumSet.of(MjSide.WEST, MjSide.UP)),
				new float[] {0.0F, 0.75F, 0.75F, 0.75F, 0.8F, 0.8F},
				new float[] {0.75F, 0.75F, 0.75F, 0.8F, 1.0F, 0.8F},
				new float[] {0.75F, 0.75F, 0.75F, 0.8F, 0.8F, 0.8F});
	}

	@Test
	void aWireJoinsOnlyWhenBothPipesAreConnectedOrOneIsAStructurePipe() {
		assertTrue(PipeWireGeometry.joins(true, false, false, true, true));
		assertFalse(PipeWireGeometry.joins(true, false, false, true, false));
		assertFalse(PipeWireGeometry.joins(true, false, false, false, true));
		assertTrue(PipeWireGeometry.joins(true, true, false, false, false));
		assertTrue(PipeWireGeometry.joins(true, false, true, false, false));
		assertFalse(PipeWireGeometry.joins(false, true, true, true, true));
	}

	@Test
	void anUnconnectedPipeShowsTheGateOnAllSixFaces() {
		assertBoxes(PipeWireGeometry.gate(Set.of()),
				new float[] {0.15F, 0.3F, 0.3F, 0.25F, 0.7F, 0.7F},
				new float[] {0.75F, 0.3F, 0.3F, 0.85F, 0.7F, 0.7F},
				new float[] {0.3F, 0.15F, 0.3F, 0.7F, 0.25F, 0.7F},
				new float[] {0.3F, 0.75F, 0.3F, 0.7F, 0.85F, 0.7F},
				new float[] {0.3F, 0.3F, 0.15F, 0.7F, 0.7F, 0.25F},
				new float[] {0.3F, 0.3F, 0.75F, 0.7F, 0.7F, 0.85F});
	}

	@Test
	void theGateLeavesOutEachConnectedFace() {
		assertBoxes(PipeWireGeometry.gate(EnumSet.of(MjSide.WEST, MjSide.DOWN, MjSide.SOUTH)),
				new float[] {0.75F, 0.3F, 0.3F, 0.85F, 0.7F, 0.7F},
				new float[] {0.3F, 0.75F, 0.3F, 0.7F, 0.85F, 0.7F},
				new float[] {0.3F, 0.3F, 0.15F, 0.7F, 0.7F, 0.25F});
	}
}
