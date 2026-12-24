package com.goodoldtimes.redpower.micro;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.goodoldtimes.redpower.micro.Micro.Shape;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
import com.goodoldtimes.redpower.micro.MicroGeometry.Piece;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Nothing drawn of a block may flicker: no two pieces take the same room and no two drawn faces lie on each
 * other, but for the pairs that overlap in the original too. Spec: {@code docs/modpack/redpower-2-microblocos.md}.
 */
class MicroOverlapTest {
	private static final int RANDOM_BLOCKS = 200_000;
	private static final int MOST_PARTS = 10;
	private static final long SEED = 20261224;

	private record Overlap(Piece a, Piece b) {
	}

	/** The pairs of pieces of which two faces would flicker, or that take the same room. */
	private static List<Overlap> overlaps(List<Piece> pieces) {
		List<Overlap> found = new ArrayList<>();
		for (int i = 0; i < pieces.size(); i++) {
			for (int j = i + 1; j < pieces.size(); j++) {
				Piece a = pieces.get(i);
				Piece b = pieces.get(j);
				if (!a.box().isEmpty() && !b.box().isEmpty() && (shareRoom(a, b) || shareFace(a, b))) {
					found.add(new Overlap(a, b));
				}
			}
		}
		return found;
	}

	/** The cube of the block is only its faces: every piece is inside it. */
	private static boolean shareRoom(Piece a, Piece b) {
		return a.place() != MicroGeometry.SHELL && b.place() != MicroGeometry.SHELL
				&& common(a.box(), b.box(), 0) && common(a.box(), b.box(), 1) && common(a.box(), b.box(), 2);
	}

	private static boolean shareFace(Piece a, Piece b) {
		for (int face = 0; face < 6; face++) {
			int axis = face / 2;
			if ((a.faces() & b.faces() & 1 << face) != 0 && side(a.box(), axis, face % 2) == side(b.box(), axis, face % 2)
					&& common(a.box(), b.box(), (axis + 1) % 3) && common(a.box(), b.box(), (axis + 2) % 3)) {
				return true;
			}
		}
		return false;
	}

	private static boolean common(Box a, Box b, int axis) {
		return side(a, axis, 0) < side(b, axis, 1) && side(b, axis, 0) < side(a, axis, 1);
	}

	/** Axes as the faces are numbered: y, z, x. */
	private static float side(Box box, int axis, int end) {
		return switch (axis) {
			case 0 -> end == 0 ? box.y0() : box.y1();
			case 1 -> end == 0 ? box.z0() : box.z1();
			default -> end == 0 ? box.x0() : box.x1();
		};
	}

	/** Fails on an overlap that is not of the original; answers how many are. */
	private static int check(Shape[] parts, int transparent) {
		List<Overlap> found = overlaps(MicroGeometry.pieces(parts, transparent));
		for (Overlap overlap : found) {
			int a = overlap.a().place();
			int b = overlap.b().place();
			if (a == MicroGeometry.SHELL || b == MicroGeometry.SHELL || a == b
					|| !MicroGeometry.overlapsAsInTheOriginal(a, parts[a], b, parts[b], parts)) {
				fail(name(parts, a) + " and " + name(parts, b) + " overlap: " + overlap + " in " + List.of(names(parts)) + ", glass at " + transparent);
			}
		}
		return found.size();
	}

	private static String name(Shape[] parts, int place) {
		return place == MicroGeometry.SHELL ? "the cube of the block" : place + ":" + parts[place].name();
	}

	private static String[] names(Shape[] parts) {
		List<String> names = new ArrayList<>();
		for (int place = 0; place < Micro.PLACES; place++) {
			if (parts[place] != null) {
				names.add(name(parts, place));
			}
		}
		return names.toArray(String[]::new);
	}

	private static List<Shape> shapesAt(int place) {
		return Micro.SHAPES.stream().filter(shape -> shape.family() == Micro.familyAt(place, shape.family() == Micro.Family.HOLLOW)).toList();
	}

	private static Shape[] block(Map<Integer, String> parts) {
		Shape[] at = new Shape[Micro.PLACES];
		parts.forEach((place, text) -> at[place] = Shape.parse(text));
		assertTrue(Micro.fits(at, 0, false), "a block that exists");
		return at;
	}

	@Test
	void noTwoDrawnFacesOverlap() {
		int pairs = 0;
		int asInTheOriginal = 0;
		for (int a = 0; a < Micro.PLACES; a++) {
			for (Shape shapeA : shapesAt(a)) {
				Shape[] parts = new Shape[Micro.PLACES];
				parts[a] = shapeA;
				check(parts, 0);
				check(parts, 1 << a);
				for (int b = a + 1; b < Micro.PLACES; b++) {
					for (Shape shapeB : shapesAt(b)) {
						parts[b] = shapeB;
						if (Micro.fits(parts, 0, false)) {
							pairs++;
							for (int glass = 0; glass < 4; glass++) {
								asInTheOriginal += check(parts, (glass & 1) << a | (glass >> 1) << b);
							}
						}
					}
					parts[b] = null;
				}
			}
		}
		Random random = new Random(SEED);
		int most = 0;
		for (int i = 0; i < RANDOM_BLOCKS; i++) {
			Shape[] parts = new Shape[Micro.PLACES];
			int wanted = 1 + random.nextInt(MOST_PARTS);
			int count = 0;
			for (int attempt = 0; attempt < 4 * MOST_PARTS && count < wanted; attempt++) {
				int place = random.nextInt(Micro.PLACES);
				if (parts[place] != null) {
					continue;
				}
				List<Shape> shapes = shapesAt(place);
				parts[place] = shapes.get(random.nextInt(shapes.size()));
				if (Micro.fits(parts, 0, false)) {
					count++;
				} else {
					parts[place] = null;
				}
			}
			most = Math.max(most, count);
			asInTheOriginal += check(parts, random.nextInt(1 << Micro.PLACES));
		}
		assertTrue(pairs > 5_000 && most == MOST_PARTS && asInTheOriginal > 0,
				"too little was drawn: " + pairs + " pairs, at most " + most + " parts, " + asInTheOriginal + " listed overlaps");
	}

	/** One of each case: the exclusion is not wider than the fact. */
	@Test
	void theListedOverlapsReallyOverlap() {
		assertTrue(check(block(Map.of(6, "corner_5", 13, "corner_4")), 0) > 0, "two corners through the centre");
		assertTrue(check(block(Map.of(14, "strip_5", 19, "strip_4")), 0) > 0, "two strips that do not touch");
		assertTrue(check(block(Map.of(18, "strip_4", 21, "strip_5")), 0) > 0, "the strip of place 21 and the one of 18");
		assertTrue(check(block(Map.of(26, "column_3", 28, "column_1", 0, "cover_3")), 0) > 0, "the cube of the columns and a cover");
	}

	/** The planted fault: the whole boxes, with all their faces, overlap, and the check says so. */
	@Test
	void withoutTheShrinkTheCheckIsRed() {
		Map<String, Shape[]> blocks = Map.of(
				"a cover with its four strips", block(Map.of(0, "cover_1", 14, "strip_2", 15, "strip_2", 16, "strip_2", 17, "strip_2")),
				"two crossed columns", block(Map.of(26, "column_2", 28, "column_1")),
				"a glass cover over a panel", block(Map.of(0, "cover_2", 3, "cover_1")));
		blocks.forEach((name, parts) -> {
			List<Piece> whole = new ArrayList<>();
			for (int place = 0; place < Micro.PLACES; place++) {
				if (parts[place] != null) {
					whole.add(new Piece(place, MicroGeometry.bounds(place, parts[place]), MicroGeometry.ALL_FACES));
				}
			}
			assertFalse(overlaps(whole).isEmpty(), name);
			assertTrue(overlaps(MicroGeometry.pieces(parts, 1 << 3)).isEmpty(), name + ", shrunk");
		});
	}
}
