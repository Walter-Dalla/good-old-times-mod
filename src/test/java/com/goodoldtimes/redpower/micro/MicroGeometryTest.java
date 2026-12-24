package com.goodoldtimes.redpower.micro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.redpower.micro.Micro.Shape;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
import com.goodoldtimes.redpower.micro.MicroGeometry.Corner;
import com.goodoldtimes.redpower.micro.MicroGeometry.Piece;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The notable cases of the drawing of a block, by name. Spec: {@code docs/modpack/redpower-2-microblocos.md}.
 * The whole rule is compared with the original by {@code tools/oracle/run.sh redpower-shrink}.
 */
class MicroGeometryTest {
	private static final int NO_GLASS = 0;
	private static final int ALL = 0b111111;
	private static final int DOWN = 1;
	private static final int UP = 2;
	private static final int NORTH = 4;
	private static final int WEST = 16;

	private static List<Piece> pieces(int transparent, Map<Integer, String> parts) {
		Shape[] at = new Shape[Micro.PLACES];
		parts.forEach((place, text) -> at[place] = Shape.parse(text));
		assertTrue(Micro.fits(at, 0, false), "a block that exists");
		return MicroGeometry.pieces(at, transparent);
	}

	private static List<Integer> places(List<Piece> pieces) {
		return pieces.stream().map(Piece::place).toList();
	}

	private static Piece only(List<Piece> pieces, int place) {
		List<Piece> found = pieces.stream().filter(piece -> piece.place() == place).toList();
		assertEquals(1, found.size(), "pieces of place " + place);
		return found.getFirst();
	}

	private static boolean overlap(Box a, Box b) {
		return a.x0() < b.x1() && b.x0() < a.x1() && a.y0() < b.y1() && b.y0() < a.y1() && a.z0() < b.z1() && b.z0() < a.z1();
	}

	@Test
	void theWholeBoxOfThe31Shapes() {
		for (Shape shape : Micro.SHAPES) {
			float t = shape.eighths() / 8F;
			Box low = switch (shape.family()) {
				case COVER, HOLLOW -> new Box(0, 0, 0, 1, t, 1);
				case CORNER -> new Box(0, 0, 0, t, t, t);
				case STRIP -> new Box(0, 0, 0, 1, t, t);
				case COLUMN -> new Box(0.5F - t, 0, 0.5F - t, 0.5F + t, 1, 0.5F + t);
			};
			int place = switch (shape.family()) {
				case COVER, HOLLOW -> 0;
				case CORNER -> 6;
				case STRIP -> 14;
				case COLUMN -> 26;
			};
			assertEquals(low, MicroGeometry.bounds(place, shape), shape.name());
		}
		assertEquals(new Box(0.75F, 0, 0, 1, 1, 1), MicroGeometry.bounds(5, Shape.parse("cover_2")));
		assertEquals(new Box(0, 0.75F, 0.75F, 0.25F, 1, 1), MicroGeometry.bounds(11, Shape.parse("corner_2")));
		assertEquals(new Box(0, 0.75F, 0.75F, 1, 1, 1), MicroGeometry.bounds(23, Shape.parse("strip_2")));
	}

	/** Seen from outside, the corners of every face turn to the left, or the game would not draw it. */
	@Test
	void everyFaceLooksOutward() {
		Box box = new Box(0.125F, 0.25F, 0.375F, 0.5F, 0.75F, 0.875F);
		float[][] outward = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
		for (int face = 0; face < 6; face++) {
			Corner a = MicroGeometry.corner(box, face, 0);
			Corner b = MicroGeometry.corner(box, face, 1);
			Corner c = MicroGeometry.corner(box, face, 2);
			float[] down = {b.x() - a.x(), b.y() - a.y(), b.z() - a.z()};
			float[] right = {c.x() - b.x(), c.y() - b.y(), c.z() - b.z()};
			float[] normal = {down[1] * right[2] - down[2] * right[1], down[2] * right[0] - down[0] * right[2],
					down[0] * right[1] - down[1] * right[0]};
			for (int axis = 0; axis < 3; axis++) {
				assertEquals(outward[face][axis], Math.signum(normal[axis]) + 0F, "face " + face + " axis " + axis);
			}
		}
	}

	/** The texture is cut and not stretched: a corner is as far on it as on the box, and a whole face takes it whole. */
	@Test
	void theTextureIsCutWhereTheBoxIs() {
		Box box = new Box(0.125F, 0.25F, 0.375F, 0.5F, 0.75F, 0.875F);
		Box block = new Box(0, 0, 0, 1, 1, 1);
		for (int face = 0; face < 6; face++) {
			Corner a = MicroGeometry.corner(box, face, 0);
			Corner c = MicroGeometry.corner(box, face, 2);
			float across = face >> 1 == 2 ? 0.5F : 0.375F;
			assertEquals(across, c.u() - a.u(), "width of face " + face);
			assertEquals(0.5F, c.v() - a.v(), "height of face " + face);
			for (int corner = 0; corner < 4; corner++) {
				Corner whole = MicroGeometry.corner(block, face, corner);
				assertEquals(corner >= 2 ? 1 : 0, whole.u(), "u of face " + face);
				assertEquals(corner == 0 || corner == 3 ? 0 : 1, whole.v(), "v of face " + face);
			}
		}
		assertEquals(new Corner(0.125F, 0.75F, 0.875F, 0.125F, 0.25F), MicroGeometry.corner(box, 3, 0));
		assertEquals(new Corner(0.125F, 0.75F, 0.375F, 0.125F, 0.375F), MicroGeometry.corner(box, 1, 0));
	}

	/** The neighbour hides only what lies on the side of the block: the inner side of a cover never goes. */
	@Test
	void onlyTheFacesOnTheSideOfTheBlockCanBeHidden() {
		for (int face = 0; face < 6; face++) {
			Box cover = MicroGeometry.bounds(face, Shape.parse("cover_1"));
			for (int side = 0; side < 6; side++) {
				assertEquals(side != (face ^ 1), MicroGeometry.isOnTheSide(cover, side), "side " + side + " of the cover at " + face);
			}
			assertFalse(MicroGeometry.isOnTheSide(new Box(0.25F, 0.25F, 0.25F, 0.75F, 0.75F, 0.75F), face), "side " + face + " of a box inside");
		}
	}

	@Test
	void anItemIsInTheMiddle() {
		for (Shape shape : Micro.SHAPES) {
			List<Piece> pieces = MicroGeometry.itemPieces(shape);
			assertEquals(switch (shape.family()) {
				case HOLLOW -> 4;
				case COLUMN -> 3;
				default -> 1;
			}, pieces.size(), shape.name());
			float x = 0;
			float y = 0;
			float z = 0;
			for (Piece piece : pieces) {
				Box box = piece.box();
				assertFalse(box.isEmpty(), shape.name());
				x += box.x0() + box.x1() - 1;
				y += box.y0() + box.y1() - 1;
				z += box.z0() + box.z1() - 1;
			}
			assertEquals(0, Math.abs(x) + Math.abs(y) + Math.abs(z), 1E-5F, shape.name());
		}
		assertEquals(new Box(0, 0, 0.375F, 1, 1, 0.625F), MicroGeometry.itemPieces(Shape.parse("cover_2")).getFirst().box());
		assertEquals(new Box(0.25F, 0.125F, 0.25F, 0.75F, 0.875F, 0.75F), MicroGeometry.itemPieces(Shape.parse("column_2")).getFirst().box());
	}

	@Test
	void facesThenColumnsThenCornersThenStrips() {
		List<Piece> pieces = pieces(NO_GLASS, Map.of(1, "cover_3", 6, "corner_1", 17, "strip_1", 26, "column_1"));
		assertEquals(List.of(1, 26, 6, 17), places(pieces));
		assertEquals(0.625F, only(pieces, 26).box().y1(), "the column ends at the cover");
	}

	@Test
	void theGlassCoversComeLast() {
		Map<Integer, String> parts = Map.of(0, "cover_1", 2, "cover_1");
		List<Piece> pieces = pieces(1, parts);
		assertEquals(List.of(MicroGeometry.SHELL, 2, 0), places(pieces));
		assertEquals(0.125F, only(pieces, 0).box().z0(), "the glass is the one that shrinks");
		assertEquals(0, only(pieces, 2).box().y0());
	}

	@Test
	void anOpaqueCoverHidesTheFaceBehindIt() {
		List<Piece> pieces = pieces(NO_GLASS, Map.of(0, "cover_1", 2, "cover_2"));
		Piece shell = pieces.getFirst();
		assertEquals(MicroGeometry.SHELL, shell.place());
		assertEquals(new Box(0, 0, 0, 1, 1, 1), shell.box());
		assertEquals(DOWN | NORTH, shell.faces(), "the outer faces come from the cube");
		assertEquals(0, shell.part(0));
		assertEquals(2, shell.part(2));
		assertEquals(ALL & ~DOWN & ~NORTH, only(pieces, 0).faces());
		assertEquals(ALL & ~DOWN & ~NORTH, only(pieces, 2).faces());
		assertEquals(2, only(pieces, 2).part(5));

		// Glass hides nothing.
		pieces = pieces(1, Map.of(0, "cover_1", 2, "cover_2"));
		assertEquals(NORTH, pieces.getFirst().faces());
		assertEquals(ALL & ~NORTH, only(pieces, 0).faces());
	}

	@Test
	void aHollowCoverIsFourBarsWithTheirInnerSides() {
		List<Piece> pieces = pieces(NO_GLASS, Map.of(0, "hollow_1", 5, "cover_1"));
		List<Piece> bars = pieces.stream().filter(piece -> piece.place() == 0).toList();
		assertEquals(List.of(
				new Box(0, 0, 0, 0.25F, 0.125F, 1),
				new Box(0.75F, 0, 0, 1, 0.125F, 1),
				new Box(0.25F, 0, 0, 0.75F, 0.125F, 0.25F),
				new Box(0.25F, 0, 0.75F, 0.75F, 0.125F, 1)), bars.stream().map(Piece::box).toList());
		assertEquals(ALL, bars.getFirst().faces(), "the side on the hole, though an opaque cover closes that face of the block");
		assertEquals(ALL & ~32, bars.get(1).faces());
	}

	@Test
	void crossedColumnsMeetInACubeOfTheThickest() {
		List<Piece> pieces = pieces(NO_GLASS, Map.of(26, "column_1", 28, "column_2"));
		assertEquals(List.of(28, 26, 26, 28, 28), places(pieces));
		assertEquals(new Box(0.25F, 0.25F, 0.25F, 0.75F, 0.75F, 0.75F), pieces.getFirst().box());
		assertEquals(new Box(0.375F, 0, 0.375F, 0.625F, 0.25F, 0.625F), pieces.get(1).box());
		assertEquals(new Box(0.375F, 0.75F, 0.375F, 0.625F, 1, 0.625F), pieces.get(2).box());
	}

	/** RedPowerCore-2.0pr5b2, eloraam/core/CoverRenderer.java:510 drops the sides z- and y+ of this column instead. */
	@Test
	void aLoneColumnLosesItsOwnEndsAndNotTheSideNextToACover() {
		assertEquals(ALL, only(pieces(NO_GLASS, Map.of(2, "cover_1", 26, "column_1")), 26).faces(), "a cover on z- closes no end");
		assertEquals(ALL & ~DOWN & ~UP, only(pieces(NO_GLASS, Map.of(0, "cover_1", 1, "cover_1", 26, "column_1")), 26).faces());
		assertEquals(ALL & ~WEST, only(pieces(NO_GLASS, Map.of(4, "cover_1", 3, "cover_1", 28, "column_1")), 28).faces());
	}

	@Test
	void stripsAreOrderedByTypeNumber() {
		List<Piece> pieces = pieces(NO_GLASS, Map.of(14, "strip_4", 18, "strip_3"));
		assertEquals(List.of(18, 14), places(pieces));
		assertEquals(0.375F, only(pieces, 14).box().x0(), "the thicker one is the one that is cut");
		assertEquals(0, only(pieces, 18).box().y0());
	}

	/** RedPowerCore-2.0pr5b2, eloraam/core/CoverRenderer.java:305-306 leaves the strips 24 and 25 whole, over the one at 23. */
	@Test
	void stripAtPlace23ShortensItsNeighbours() {
		List<Piece> pieces = pieces(NO_GLASS, Map.of(23, "strip_2", 24, "strip_2", 25, "strip_2"));
		assertEquals(List.of(23, 24, 25), places(pieces));
		for (int i = 0; i < 3; i++) {
			for (int j = i + 1; j < 3; j++) {
				assertFalse(overlap(pieces.get(i).box(), pieces.get(j).box()), i + " and " + j);
			}
		}
		assertEquals(0.75F, only(pieces, 24).box().z1());
		// Its mirror, place 15, does the same in the original too.
		assertEquals(0.75F, only(pieces(NO_GLASS, Map.of(15, "strip_2", 16, "strip_2")), 16).box().z1());
	}

	@Test
	void aStripBetweenTwoCornersStopsAtBoth() {
		List<Piece> pieces = pieces(NO_GLASS, Map.of(6, "corner_2", 8, "corner_3", 14, "strip_1"));
		assertEquals(new Box(0.25F, 0, 0, 0.625F, 0.125F, 0.125F), only(pieces, 14).box());
	}
}
