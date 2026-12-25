package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.FaceFrame.ALL;
import static com.goodoldtimes.redpower.logic.FaceFrame.BACK;
import static com.goodoldtimes.redpower.logic.FaceFrame.FRONT;
import static com.goodoldtimes.redpower.logic.FaceFrame.LEFT;
import static com.goodoldtimes.redpower.logic.FaceFrame.RIGHT;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.goodoldtimes.redpower.wiring.WireMask;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FaceFrameTest {
	private static final int DOWN = 0;
	private static final int UP = 1;
	private static final int NORTH = 2;
	private static final int SOUTH = 3;
	private static final int WEST = 4;
	private static final int EAST = 5;
	private static final int[] LOCALS = {RIGHT, BACK, LEFT, FRONT};
	/** The way each face points: x east, y up, z south. */
	private static final List<List<Integer>> VECTORS = List.of(
			List.of(0, -1, 0), List.of(0, 1, 0), List.of(0, 0, -1), List.of(0, 0, 1), List.of(-1, 0, 0), List.of(1, 0, 0));

	@Test
	void aPartOnTheFloorLooksEast() {
		assertEquals(EAST, FaceFrame.worldFace(DOWN, 0, FRONT));
		assertEquals(SOUTH, FaceFrame.worldFace(DOWN, 0, RIGHT));
		assertEquals(WEST, FaceFrame.worldFace(DOWN, 0, BACK));
		assertEquals(NORTH, FaceFrame.worldFace(DOWN, 0, LEFT));
		assertEquals(SOUTH, FaceFrame.worldFace(DOWN, 1, FRONT), "a quarter turn clockwise, seen from above");
	}

	@Test
	void everyPlacementIsTheFloorCaseTurnedWithTheCube() {
		// Where the front of rotation 0 points on each face.
		int[] fronts = {EAST, EAST, UP, UP, UP, UP};
		Set<String> seen = new HashSet<>();
		for (int face = 0; face < 6; face++) {
			int front = fronts[face];
			for (int rotation = 0; rotation < 4; rotation++) {
				int[] turned = turn(face, front);
				int[] expected = {turned[SOUTH], turned[WEST], turned[NORTH], turned[EAST]};
				int[] found = new int[4];
				for (int i = 0; i < 4; i++) {
					found[i] = FaceFrame.worldFace(face, rotation, LOCALS[i]);
				}
				assertArrayEquals(expected, found, "face " + face + ", rotation " + rotation);
				seen.add(face + Arrays.toString(found));
				front = turned[SOUTH];
			}
		}
		assertEquals(24, seen.size());
	}

	@Test
	void aPlaceIsAnEdgeOfTheFaceThePartLiesOn() {
		for (int face = 0; face < 6; face++) {
			for (int rotation = 0; rotation < 4; rotation++) {
				for (int locals = 0; locals <= ALL; locals++) {
					int expected = 0;
					for (int local : LOCALS) {
						if ((locals & local) != 0) {
							expected |= 1 << face * 4 + turnOf(face, FaceFrame.worldFace(face, rotation, local));
						}
					}
					assertEquals(expected, FaceFrame.places(face, rotation, locals));
				}
				assertEquals(15 << face * 4, FaceFrame.places(face, rotation, ALL));
			}
		}
		assertEquals(1 << 3, FaceFrame.places(DOWN, 0, FRONT));
		assertEquals(1 << 1 | 1 << 2, FaceFrame.places(DOWN, 0, RIGHT | BACK));
	}

	@Test
	void placesAgreeWithWireMaskOnEveryFaceAndRotation() {
		for (int face = 0; face < 6; face++) {
			for (int rotation = 0; rotation < 4; rotation++) {
				for (int local : LOCALS) {
					int place = Integer.numberOfTrailingZeros(FaceFrame.places(face, rotation, local));
					assertEquals(face, place / 4);
					assertEquals(FaceFrame.worldFace(face, rotation, local), WireMask.TOWARDS[face][place % 4]);
				}
				assertEquals(WireMask.edgesOn(face), FaceFrame.places(face, rotation, ALL));
			}
		}
	}

	@Test
	void theKindsAreSavedByTheirIds() {
		assertEquals(List.of("redpower_timer", "sequencer", "state_cell", "rs_latch", "nor_gate", "redpower_or_gate", "nand_gate",
				"redpower_and_gate", "xnor_gate", "xor_gate", "pulse_former", "toggle_latch", "not_gate", "buffer_gate", "multiplexer",
				"redpower_repeater", "synchronizer", "randomizer", "transparent_latch", "light_sensor", "null_cell", "invert_cell",
				"non_invert_cell", "redpower_counter", "bus_transceiver"), Arrays.stream(GateKind.values()).map(GateKind::id).toList());
		for (GateKind kind : GateKind.values()) {
			assertEquals(kind, GateKind.byId(kind.id()));
		}
		assertNull(GateKind.byId("NOR"));
		assertNull(GateKind.byId(""));
	}

	@Test
	void everyKindHasItsFamily() {
		assertEquals(List.of("CLOCK", "CLOCK", "CLOCK", "EDGE", "TABLE", "TABLE", "TABLE", "TABLE", "TABLE", "TABLE", "EDGE", "EDGE",
				"TABLE", "TABLE", "TABLE", "EDGE", "EDGE", "EDGE", "TABLE", "TABLE", "ARRAY", "ARRAY", "ARRAY", "COUNTER", "BUS"),
				Arrays.stream(GateKind.values()).map(kind -> kind.family().name()).toList());
	}

	/** Where each world face goes in the turn of the cube that takes down to {@code face} and east to {@code front}. */
	private static int[] turn(int face, int front) {
		int[] turned = new int[6];
		turned[DOWN] = face;
		turned[UP] = opposite(face);
		turned[EAST] = front;
		turned[WEST] = opposite(front);
		// In the world, east x up = south; a turn keeps it.
		turned[SOUTH] = cross(front, opposite(face));
		turned[NORTH] = opposite(turned[SOUTH]);
		return turned;
	}

	private static int opposite(int face) {
		return VECTORS.indexOf(VECTORS.get(face).stream().map(part -> -part).toList());
	}

	private static int cross(int first, int second) {
		List<Integer> a = VECTORS.get(first);
		List<Integer> b = VECTORS.get(second);
		return VECTORS.indexOf(List.of(a.get(1) * b.get(2) - a.get(2) * b.get(1), a.get(2) * b.get(0) - a.get(0) * b.get(2),
				a.get(0) * b.get(1) - a.get(1) * b.get(0)));
	}

	/** The position of a face among the four around another, by number. */
	private static int turnOf(int face, int towards) {
		int turn = 0;
		for (int other = 0; other < towards; other++) {
			if (other != face && other != opposite(face)) {
				turn++;
			}
		}
		return turn;
	}
}
