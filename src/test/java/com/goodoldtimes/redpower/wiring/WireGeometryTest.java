package com.goodoldtimes.redpower.wiring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
import com.goodoldtimes.redpower.micro.MicroGeometry.Corner;
import com.goodoldtimes.redpower.wiring.WireGeometry.Look;
import com.goodoldtimes.redpower.wiring.WireGeometry.Piece;
import com.goodoldtimes.redpower.wiring.WireGeometry.Side;

import org.junit.jupiter.api.Test;

/** The shape of a wire. That it looks as the original's is what {@code tools/oracle/run.sh redpower-wire-draw} compares. */
class WireGeometryTest {
	private static final int DOWN = 0;
	private static final int NORTH = 2;
	private static final int SOUTH = 3;
	private static final int WEST = 4;
	private static final int EAST = 5;
	private static final float NEAR = 1e-5F;
	private static final List<WireKind> KINDS = List.of(WireKind.RED_ALLOY, WireKind.INSULATED, WireKind.CABLE, WireKind.BLUE_ALLOY,
			WireKind.RIBBON);

	private static List<Piece> bare(WireKind kind, int faces, int connected, int connectedOutside) {
		return WireGeometry.boxes(kind.width(), kind.height(), faces, connected, connectedOutside, false);
	}

	private static List<Piece> jacketed(int faces, int open) {
		return WireGeometry.boxes(2, 2, faces, open << WireMask.CENTRES, 0, true);
	}

	private static int edges(int face, int... towards) {
		int mask = 0;
		for (int direction : towards) {
			mask |= 1 << WireMask.edge(face, direction);
		}
		return mask;
	}

	private static Set<Integer> faces(Piece piece) {
		return piece.sides().stream().map(Side::face).collect(Collectors.toCollection(TreeSet::new));
	}

	private static void isBox(Box expected, Box box) {
		float[] a = extents(expected);
		float[] b = extents(box);
		for (int i = 0; i < 6; i++) {
			assertEquals(a[i], b[i], NEAR, () -> "expected " + expected + ", is " + box);
		}
	}

	/** By face: y- y+ z- z+ x- x+. */
	private static float[] extents(Box box) {
		return new float[] {box.y0(), box.y1(), box.z0(), box.z1(), box.x0(), box.x1()};
	}

	private static boolean overlap(Box a, Box b) {
		return Math.min(a.x1(), b.x1()) - Math.max(a.x0(), b.x0()) > NEAR && Math.min(a.y1(), b.y1()) - Math.max(a.y0(), b.y0()) > NEAR
				&& Math.min(a.z1(), b.z1()) - Math.max(a.z0(), b.z0()) > NEAR;
	}

	@Test
	void aWireJoinedOnTwoOppositeEdgesIsOneStrip() {
		List<Piece> pieces = bare(WireKind.RED_ALLOY, 1, edges(DOWN, NORTH, SOUTH), 0);
		assertEquals(1, pieces.size());
		isBox(new Box(7 / 16F, 0, 0, 9 / 16F, 2 / 16F, 1), pieces.getFirst().box());
		assertEquals(Set.of(1, NORTH, SOUTH, WEST, EAST), faces(pieces.getFirst()), "all but the side on the floor");
		for (Side side : pieces.getFirst().sides()) {
			assertEquals(side.face() == NORTH || side.face() == SOUTH ? Look.CUT : Look.SIDE, side.look());
		}
	}

	@Test
	void aCornerIsASquareAndTwoArms() {
		List<Piece> pieces = bare(WireKind.CABLE, 1, edges(DOWN, NORTH, EAST), 0);
		assertEquals(3, pieces.size());
		isBox(new Box(5 / 16F, 0, 5 / 16F, 11 / 16F, 4 / 16F, 11 / 16F), pieces.get(0).box());
		isBox(new Box(5 / 16F, 0, 0, 11 / 16F, 4 / 16F, 5 / 16F), pieces.get(1).box());
		isBox(new Box(11 / 16F, 0, 5 / 16F, 1, 4 / 16F, 11 / 16F), pieces.get(2).box());
		assertEquals(Set.of(1, SOUTH, WEST), faces(pieces.getFirst()), "nothing is drawn where an arm begins");
	}

	/** On each face: the boxes lie on it, are as high as the wire, and reach exactly the sides where it is joined. */
	@Test
	void turningTheCellTurnsTheBoxes() {
		for (WireKind kind : KINDS) {
			for (int face = 0; face < 6; face++) {
				for (int turns = 1; turns < 16; turns++) {
					int reached = 0;
					for (Piece piece : bare(kind, 1 << face, turns << face * 4, 0)) {
						float[] extents = extents(piece.box());
						boolean positive = face % 2 == 1;
						assertEquals(positive ? 1 : 0, extents[face], NEAR);
						assertEquals(positive ? 1 - kind.height() / 16F : kind.height() / 16F, extents[face ^ 1], NEAR);
						for (int towards : WireMask.TOWARDS[face]) {
							if (Math.abs(extents[towards] - towards % 2) < NEAR) {
								reached |= 1 << WireMask.edge(face, towards);
							}
						}
					}
					assertEquals(turns << face * 4, reached, "the edges of " + kind + " on face " + face);
				}
			}
		}
	}

	@Test
	void noTwoBoxesOverlap() {
		for (WireKind kind : KINDS) {
			for (int faces = 1; faces < 64; faces++) {
				for (int turns = 0; turns < 16; turns++) {
					int joined = turns * 0x111111;
					List<Piece> pieces = bare(kind, faces, joined, joined);
					for (int i = 0; i < pieces.size(); i++) {
						assertTrue(!pieces.get(i).box().isEmpty());
						for (int j = 0; j < i; j++) {
							Box a = pieces.get(i).box();
							Box b = pieces.get(j).box();
							assertTrue(!overlap(a, b), () -> kind + ": " + a + " and " + b);
						}
					}
				}
			}
		}
	}

	/** The wires of the two sides of a block's edge: the one of the wall draws the corner, in the cell that is empty. */
	@Test
	void anOuterCornerIsDrawnOnceInTheCellBetween() {
		int drawn = 0;
		for (int face = 0; face < 6; face++) {
			for (int towards : WireMask.TOWARDS[face]) {
				int edge = WireMask.edge(face, towards);
				int other = WireMask.around(edge);
				List<Piece> tips = tips(edge);
				assertEquals(1, tips.size() + tips(other).size(), "edges " + edge + " and " + other);
				for (Piece tip : tips) {
					float[] extents = extents(tip.box());
					assertEquals(towards % 2, extents[towards ^ 1], NEAR, "it begins where the cell ends");
					drawn++;
				}
			}
		}
		assertEquals(12, drawn);
	}

	/** The boxes past the end of the cell. */
	private static List<Piece> tips(int edge) {
		return bare(WireKind.RED_ALLOY, 1 << edge / 4, 1 << edge, 1 << edge).stream().filter(piece -> {
			for (float at : extents(piece.box())) {
				if (at < -NEAR || at > 1 + NEAR) {
					return true;
				}
			}
			return false;
		}).toList();
	}

	@Test
	void aJacketHasAStubOnEachOpenCentre() {
		assertEquals(1, jacketed(0, 0).size());
		isBox(new Box(0.25F, 0.25F, 0.25F, 0.75F, 0.75F, 0.75F), jacketed(0, 0).getFirst().box());
		assertEquals(1, jacketed(0, 0b110000).size(), "straight, it is one bar");
		for (int open = 1; open < 64; open++) {
			int reached = 0;
			for (Piece piece : jacketed(0, open)) {
				float[] extents = extents(piece.box());
				for (Side side : piece.sides()) {
					if (Math.abs(extents[side.face()] - side.face() % 2) < NEAR) {
						assertEquals(Look.JACKET_END, side.look(), "the wire shows at the end");
						reached |= 1 << side.face();
					}
				}
			}
			assertEquals(open, reached);
		}
	}

	@Test
	void aJacketAlsoReachesTheWiresOnTheFaces() {
		Set<Box> stubs = jacketed(1, 0b100000).stream().map(Piece::box).filter(box -> box.y0() == 0 && box.y1() == 0.25F).collect(Collectors.toSet());
		assertEquals(1, stubs.size());
	}

	@Test
	void theTileNeverLeavesItsPlace() {
		for (WireKind kind : KINDS) {
			for (int faces = 0; faces < 64; faces++) {
				for (Piece piece : WireGeometry.boxes(kind.width(), kind.height(), faces, 0x3FFFFFFF, WireMask.ALL_EDGES, true)) {
					for (Side side : piece.sides()) {
						for (Corner corner : side.corners()) {
							assertTrue(corner.u() > -NEAR && corner.u() < 1 + NEAR && corner.v() > -NEAR && corner.v() < 1 + NEAR, corner::toString);
						}
					}
				}
			}
		}
	}

	@Test
	void eachKindHasItsTiles() {
		assertEquals(WireGeometry.tile(WireKind.RED_ALLOY, -1, true, Look.CUT), WireGeometry.tile(WireKind.RED_ALLOY, -1, false, Look.CUT),
				"red alloy shows its signal by its colour");
		Set<Integer> cuts = new TreeSet<>();
		for (int colour = 0; colour < 16; colour++) {
			cuts.add(WireGeometry.tile(WireKind.INSULATED, colour, false, Look.CUT));
			cuts.add(WireGeometry.tile(WireKind.INSULATED, colour, true, Look.CUT));
			for (Look look : new Look[] {Look.SIDE, Look.CUT, Look.JUNCTION}) {
				assertEquals(WireGeometry.tile(WireKind.CABLE, colour, false, look), WireGeometry.tile(WireKind.CABLE, colour, true, look));
			}
		}
		assertEquals(32, cuts.size(), "insulated wire has two looks of each colour");
		assertThrows(IllegalArgumentException.class, () -> WireGeometry.tile(WireKind.INSULATED, 0, false, Look.JACKET_END));
		assertThrows(IllegalArgumentException.class, () -> WireGeometry.tile(WireKind.RED_ALLOY, -1, false, Look.JACKET));
		assertEquals(0.3F, WireGeometry.red(0), NEAR);
		assertEquals(1, WireGeometry.red(255), NEAR);
	}

	@Test
	void onlyBareRedAlloyIsTinted() {
		assertEquals(0xFFFF0000, WireGeometry.colour(WireKind.RED_ALLOY, Look.SIDE, 1, 255));
		assertEquals(0xFF4D0000, WireGeometry.colour(WireKind.RED_ALLOY, Look.CUT, 1, 0), "three tenths of red when dark");
		assertEquals(0xFFFFFFFF, WireGeometry.colour(WireKind.RED_ALLOY, Look.JACKET_END, 1, 255));
		assertEquals(0xFF808080, WireGeometry.colour(WireKind.INSULATED, Look.SIDE, 0.5F, 255));
		assertEquals(255, WireGeometry.itemStrength(WireKind.RED_ALLOY, false));
		assertEquals(0, WireGeometry.itemStrength(WireKind.RED_ALLOY, true));
		assertEquals(0, WireGeometry.itemStrength(WireKind.INSULATED, false));
	}

	@Test
	void anItemIsACrossWithItsUnderside() {
		List<Piece> pieces = WireGeometry.itemBoxes(2, 2, false);
		assertEquals(5, pieces.size());
		assertTrue(pieces.stream().allMatch(piece -> faces(piece).contains(DOWN)));
		assertEquals(7, WireGeometry.itemBoxes(2, 2, true).size(), "a cube and six stubs");
	}
}
