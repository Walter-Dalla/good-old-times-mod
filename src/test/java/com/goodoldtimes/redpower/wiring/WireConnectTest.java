package com.goodoldtimes.redpower.wiring;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.redpower.micro.Micro;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Who joins whom: the kinds, their classes and the connection places of a cell. */
class WireConnectTest {
	private static final int LAST_CLASS = 66;

	private static List<Integer> range(int first, int last) {
		return IntStream.rangeClosed(first, last).boxed().toList();
	}

	/** The partners of a class, itself aside, as the table of the original lists them. */
	private static Set<Integer> partners(int kind) {
		Set<Integer> partners = new HashSet<>();
		if (kind == 0 || kind == 1) {
			partners.addAll(List.of(1 - kind, 65));
			partners.addAll(range(2, 17));
		} else if (kind <= 17) {
			partners.addAll(List.of(0, 1, 18, 65));
			partners.addAll(range(19, 34));
		} else if (kind == 18) {
			partners.addAll(range(2, 17));
			partners.addAll(range(19, 34));
		} else if (kind <= 34) {
			partners.addAll(range(2, 18));
		} else if (kind == 64) {
			partners.add(65);
		} else if (kind == 65) {
			partners.addAll(range(0, 17));
			partners.add(64);
		}
		return partners;
	}

	@Test
	void everyPairOfClassesJoinsAsInTheTable() {
		for (int a = 0; a <= LAST_CLASS; a++) {
			for (int b = 0; b <= LAST_CLASS; b++) {
				assertEquals(a == b || partners(a).contains(b), WireClass.joins(a, b), a + " with " + b);
				assertEquals(WireClass.joins(a, b), WireClass.joins(b, a), a + " with " + b + " and back");
			}
		}
	}

	@Test
	void theClassOfEachKind() {
		assertEquals(1, WireClass.of(WireKind.RED_ALLOY, -1));
		assertEquals(2, WireClass.of(WireKind.INSULATED, 0));
		assertEquals(17, WireClass.of(WireKind.INSULATED, 15));
		assertEquals(18, WireClass.of(WireKind.CABLE, -1));
		assertEquals(19, WireClass.of(WireKind.CABLE, 0));
		assertEquals(34, WireClass.of(WireKind.CABLE, 15));
		assertEquals(64, WireClass.of(WireKind.BLUE_ALLOY, -1));
		assertEquals(WireClass.REDSTONE, WireClass.of(WireKind.ARRAY, -1));
		assertEquals(WireClass.CABLE, WireClass.of(WireKind.BUS, -1));
		assertEquals(66, WireClass.of(WireKind.RIBBON, -1));
	}

	@Test
	void theLanesOfEachKind() {
		assertArrayEquals(new int[] {1}, WireKind.RED_ALLOY.lanes(-1));
		assertArrayEquals(new int[] {1}, WireKind.ARRAY.lanes(-1));
		assertArrayEquals(new int[] {1 | 1 << 6}, WireKind.INSULATED.lanes(5));
		int[] colours = IntStream.rangeClosed(1, 16).map(channel -> 1 << channel).toArray();
		assertArrayEquals(colours, WireKind.CABLE.lanes(-1));
		assertArrayEquals(colours, WireKind.CABLE.lanes(3), "the colour of a cable does not choose its channels");
		assertArrayEquals(colours, WireKind.BUS.lanes(-1));
		assertEquals(0, WireKind.BLUE_ALLOY.channels(-1));
		assertEquals(0, WireKind.RIBBON.channels(-1));
		assertEquals(0x1FFFE, WireKind.CABLE.channels(-1));
	}

	@Test
	void theSavedNameOfAKindFindsItAgain() {
		assertEquals(List.of("red_alloy", "insulated", "cable", "blue_alloy", "array", "bus", "ribbon"),
				Arrays.stream(WireKind.values()).map(WireKind::id).toList());
		for (WireKind kind : WireKind.values()) {
			assertEquals(kind, WireKind.byId(kind.id()));
		}
		assertNull(WireKind.byId("lead"));
	}

	/** In the original 0.125 of a block to aim at, and 0.0625 high by 0.5 wide as it is drawn. */
	@Test
	void aRibbonCableIsAimedAtHigherThanItIsDrawn() {
		assertEquals(1, WireKind.RIBBON.height());
		assertEquals(8, WireKind.RIBBON.width());
		for (WireKind kind : WireKind.values()) {
			assertEquals(kind == WireKind.RIBBON ? 2 : kind.height(), kind.aimHeight(), kind.id());
		}
	}

	// ---- places ----
	private static final int DOWN = 0;
	private static final int UP = 1;
	private static final int NORTH = 2;
	private static final int SOUTH = 3;
	private static final int WEST = 4;
	private static final int EAST = 5;
	private static final int FLOOR = 1;

	private static int edges(int... faceAndTowards) {
		int mask = 0;
		for (int i = 0; i < faceAndTowards.length; i += 2) {
			mask |= 1 << WireMask.edge(faceAndTowards[i], faceAndTowards[i + 1]);
		}
		return mask;
	}

	private static int centre(int face) {
		return 1 << WireMask.CENTRES + face;
	}

	private static int bare(WireKind kind, int faces, int covers) {
		return WireMask.offered(kind, faces, false, covers, 0, 0);
	}

	@Test
	void everyEdgeLeavesTowardANeighbourOfItsFace() {
		for (int face = 0; face < 6; face++) {
			Set<Integer> seen = new HashSet<>();
			for (int turn = 0; turn < 4; turn++) {
				int towards = WireMask.TOWARDS[face][turn];
				assertTrue(towards / 2 != face / 2);
				assertTrue(seen.add(towards));
				assertEquals(face * 4 + turn, WireMask.edge(face, towards));
			}
		}
		int all = 0;
		for (int side = 0; side < 6; side++) {
			assertEquals(5, Integer.bitCount(WireMask.toward(side)));
			assertEquals(0, all & WireMask.toward(side));
			all |= WireMask.toward(side);
		}
		assertEquals((1 << WireMask.PLACES) - 1, all);
	}

	@Test
	void thePlaceThatMeetsAPlaceIsOnTheSameFaceAndLooksBack() {
		for (int place = 0; place < WireMask.PLACES; place++) {
			int other = WireMask.straight(place);
			assertEquals(WireMask.towards(place) ^ 1, WireMask.towards(other));
			assertEquals(place, WireMask.straight(other));
			if (place < WireMask.CENTRES) {
				assertEquals(place / 4, other / 4);
			}
		}
	}

	@Test
	void aWireOnTheFloorMeetsAroundTheCornerTheWireOnTheWallBelow() {
		// East of the floor wire and one down, on the side of the block it lies on, which is to the west of that cell.
		assertEquals(WireMask.edge(WEST, UP), WireMask.around(WireMask.edge(DOWN, EAST)));
		for (int edge = 0; edge < WireMask.CENTRES; edge++) {
			assertEquals(edge, WireMask.around(WireMask.around(edge)));
		}
	}

	@Test
	void whatEachPieceTakesOutOfAWire() {
		int floor = WireMask.edgesOn(DOWN);
		int wall = WireMask.edgesOn(NORTH);
		assertEquals(floor, bare(WireKind.INSULATED, FLOOR, 0));
		assertEquals(floor | centre(DOWN), bare(WireKind.RED_ALLOY, FLOOR, 0));
		// A cover cuts the way out of every wire of the cell through its face, hollow or not.
		int withWall = FLOOR | 1 << NORTH;
		assertEquals((floor | wall) & ~edges(DOWN, EAST, NORTH, EAST), bare(WireKind.INSULATED, withWall, 1 << EAST));
		assertEquals((floor | wall) & ~edges(DOWN, EAST, NORTH, EAST),
				WireMask.offered(WireKind.INSULATED, withWall, false, 1 << EAST, 1 << EAST, 1 << EAST));
		// A strip cuts the two edges that meet at it.
		int strip = 14 + 3;
		assertEquals(1 << DOWN | 1 << EAST, Micro.faces(strip));
		assertEquals((floor | WireMask.edgesOn(EAST)) & ~edges(DOWN, EAST, EAST, DOWN),
				bare(WireKind.CABLE, FLOOR | 1 << EAST, 1 << strip));
		assertEquals(floor, bare(WireKind.CABLE, FLOOR, 0xFF << 6 | 0b111 << 26), "corners and columns take nothing");
	}

	@Test
	void whatEachCoverTakesOutOfAJacketedWire() {
		int covers = 1 << EAST;
		assertEquals(WireMask.ALL_CENTRES, WireMask.offered(WireKind.CABLE, 0, true, 0, 0, 0));
		assertEquals(WireMask.ALL_CENTRES & ~centre(EAST), WireMask.offered(WireKind.CABLE, 0, true, covers, 0, 0));
		assertEquals(WireMask.ALL_CENTRES, WireMask.offered(WireKind.CABLE, 0, true, covers, covers, 0));
		assertEquals(centre(WEST) | centre(EAST), WireMask.offered(WireKind.CABLE, FLOOR, true, covers, covers, covers));
		// Red alloy keeps the block it lies on.
		assertEquals(centre(WEST) | centre(EAST) | centre(DOWN),
				WireMask.offered(WireKind.RED_ALLOY, FLOOR, true, covers, covers, covers));
		assertEquals(WireMask.edgesOn(DOWN), WireMask.offered(WireKind.INSULATED, FLOOR, true, 0, 0, 0), "never in a jacket");
		assertEquals(WireMask.edgesOn(DOWN), WireMask.offered(WireKind.RIBBON, FLOOR, true, 0, 0, 0), "never in a jacket");
	}

	@Test
	void whatClosesACorner() {
		assertFalse(WireMask.closesCorner(0, DOWN, EAST));
		assertTrue(WireMask.closesCorner(1 << WEST, DOWN, EAST), "the cover it would come in through");
		assertTrue(WireMask.closesCorner(1 << DOWN, DOWN, EAST), "the cover it would go out through");
		for (int other : new int[] {UP, NORTH, SOUTH, EAST}) {
			assertFalse(WireMask.closesCorner(1 << other, DOWN, EAST));
		}
		// The strip between down and west is place 16: from the wall it closes the turn, from the floor it does not.
		assertFalse(WireMask.closesCorner(1 << 16, DOWN, EAST));
		assertTrue(WireMask.closesCorner(1 << 16, WEST, UP));
	}

	@Test
	void anUnjoinedWirePowersTheBlocksBesideIt() {
		for (WireKind kind : new WireKind[] {WireKind.RED_ALLOY, WireKind.INSULATED}) {
			int offered = bare(kind, FLOOR, 0);
			for (int side : new int[] {NORTH, SOUTH, WEST, EAST}) {
				assertTrue(WireMask.weakTo(kind, FLOOR, offered, side));
				assertFalse(WireMask.strongTo(kind, FLOOR, offered, side));
			}
			assertFalse(WireMask.weakTo(kind, FLOOR, offered, UP));
			assertFalse(WireMask.weakTo(kind, FLOOR, bare(kind, FLOOR, 1 << EAST), EAST), "a cover stops it");
		}
	}

	@Test
	void redAlloyPowersTheBlockItLiesOn() {
		int offered = bare(WireKind.RED_ALLOY, FLOOR, 0);
		assertTrue(WireMask.weakTo(WireKind.RED_ALLOY, FLOOR, offered, DOWN));
		assertTrue(WireMask.strongTo(WireKind.RED_ALLOY, FLOOR, offered, DOWN));
		int insulated = bare(WireKind.INSULATED, FLOOR, 0);
		assertFalse(WireMask.weakTo(WireKind.INSULATED, FLOOR, insulated, DOWN));
		assertFalse(WireMask.strongTo(WireKind.INSULATED, FLOOR, insulated, DOWN));
		// With its four ways out covered it only gives the weak power.
		int closed = bare(WireKind.RED_ALLOY, FLOOR, 0b111100);
		assertTrue(WireMask.weakTo(WireKind.RED_ALLOY, FLOOR, closed, DOWN));
		assertFalse(WireMask.strongTo(WireKind.RED_ALLOY, FLOOR, closed, DOWN));
	}

	@Test
	void aCablePowersNothing() {
		for (WireKind kind : new WireKind[] {WireKind.CABLE, WireKind.BLUE_ALLOY, WireKind.BUS, WireKind.RIBBON}) {
			for (int side = 0; side < 6; side++) {
				int offered = WireMask.offered(kind, 0b111111, true, 0, 0, 0);
				assertFalse(WireMask.weakTo(kind, 0b111111, offered, side));
				assertFalse(WireMask.strongTo(kind, 0b111111, offered, side));
			}
		}
	}

	// ---- turning the whole cell ----
	/** The 24 rotations of the cube, each as the direction every direction becomes. */
	private static List<int[]> rotations() {
		List<int[]> rotations = new ArrayList<>();
		for (int up = 0; up < 6; up++) {
			for (int east = 0; east < 6; east++) {
				if (east / 2 != up / 2) {
					int south = cross(east, up);
					rotations.add(new int[] {up ^ 1, up, south ^ 1, south, east ^ 1, east});
				}
			}
		}
		return rotations;
	}

	/** The direction of the cross product: east x up = south. */
	private static int cross(int a, int b) {
		int[] va = vector(a);
		int[] vb = vector(b);
		int[] c = {va[1] * vb[2] - va[2] * vb[1], va[2] * vb[0] - va[0] * vb[2], va[0] * vb[1] - va[1] * vb[0]};
		for (int direction = 0; direction < 6; direction++) {
			if (Arrays.equals(vector(direction), c)) {
				return direction;
			}
		}
		throw new IllegalArgumentException(a + " " + b);
	}

	private static int[] vector(int direction) {
		int[] v = new int[3];
		v[direction < 2 ? 1 : direction < 4 ? 2 : 0] = direction % 2 == 0 ? -1 : 1;
		return v;
	}

	private static int rotatedPlace(int place, int[] rotation) {
		int towards = rotation[WireMask.towards(place)];
		return place < WireMask.CENTRES ? WireMask.edge(rotation[place / 4], towards) : WireMask.CENTRES + towards;
	}

	private static int rotatedPlaces(int places, int[] rotation) {
		int rotated = 0;
		for (int place = 0; place < WireMask.PLACES; place++) {
			if ((places >> place & 1) != 0) {
				rotated |= 1 << rotatedPlace(place, rotation);
			}
		}
		return rotated;
	}

	private static int rotatedFaces(int faces, int[] rotation) {
		int rotated = 0;
		for (int face = 0; face < 6; face++) {
			if ((faces >> face & 1) != 0) {
				rotated |= 1 << rotation[face];
			}
		}
		return rotated;
	}

	/** Covers and strips; corners and columns take nothing from a wire. */
	private static int rotatedCovers(int covers, int[] rotation) {
		int rotated = rotatedFaces(covers, rotation);
		for (int strip = 14; strip < 26; strip++) {
			if ((covers >> strip & 1) != 0) {
				int faces = rotatedFaces(Micro.faces(strip), rotation);
				rotated |= IntStream.range(14, 26).filter(place -> Micro.faces(place) == faces).map(place -> 1 << place).sum();
			}
		}
		return rotated;
	}

	@Test
	void rotatingTheCellRotatesTheResultAndNothingElse() {
		List<int[]> rotations = rotations();
		assertEquals(24, rotations.stream().map(Arrays::toString).distinct().count());
		Random random = new Random(20261225);
		for (int[] rotation : rotations) {
			for (int place = 0; place < WireMask.PLACES; place++) {
				int rotated = rotatedPlace(place, rotation);
				assertEquals(rotatedPlace(WireMask.straight(place), rotation), WireMask.straight(rotated));
				if (place < WireMask.CENTRES) {
					assertEquals(rotatedPlace(WireMask.around(place), rotation), WireMask.around(rotated));
					for (int covers = 0; covers < 64; covers++) {
						assertEquals(WireMask.closesCorner(covers, place / 4, WireMask.towards(place)),
								WireMask.closesCorner(rotatedFaces(covers, rotation), rotated / 4, WireMask.towards(rotated)));
					}
				}
			}
			for (int i = 0; i < 2_000; i++) {
				WireKind kind = WireKind.values()[random.nextInt(WireKind.values().length)];
				int faces = random.nextInt(64);
				boolean jacketed = random.nextBoolean();
				int covers = random.nextInt(64) & random.nextInt(64) | (random.nextInt(1 << 12) & random.nextInt(1 << 12)) << 14;
				int hollow = random.nextInt(64);
				int half = hollow & random.nextInt(64);
				int offered = WireMask.offered(kind, faces, jacketed, covers, hollow, half);
				int rotated = WireMask.offered(kind, rotatedFaces(faces, rotation), jacketed, rotatedCovers(covers, rotation),
						rotatedFaces(hollow, rotation), rotatedFaces(half, rotation));
				assertEquals(rotatedPlaces(offered, rotation), rotated);
				for (int side = 0; side < 6; side++) {
					assertEquals(WireMask.weakTo(kind, faces, offered, side),
							WireMask.weakTo(kind, rotatedFaces(faces, rotation), rotated, rotation[side]));
					assertEquals(WireMask.strongTo(kind, faces, offered, side),
							WireMask.strongTo(kind, rotatedFaces(faces, rotation), rotated, rotation[side]));
				}
			}
		}
	}
}
