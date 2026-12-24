package com.goodoldtimes.redpower.micro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.redpower.micro.Micro.Family;
import com.goodoldtimes.redpower.micro.Micro.Result;
import com.goodoldtimes.redpower.micro.Micro.Shape;
import com.goodoldtimes.redpower.micro.Micro.Try;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The notable cases of the microblock rule, by name. Spec: {@code docs/modpack/redpower-2-microblocos.md}.
 * The whole rule is compared with the original by {@code tools/oracle/run.sh microblocks}.
 */
class MicroTest {
	private static final int NO_PART = -1;

	private static Shape shape(String text) {
		return Shape.parse(text);
	}

	private static boolean fits(int wires, boolean jacket, Map<Integer, String> parts) {
		Shape[] at = new Shape[Micro.PLACES];
		parts.forEach((place, text) -> at[place] = shape(text));
		return Micro.fits(at, wires, jacket);
	}

	private static boolean fits(Map<Integer, String> parts) {
		return fits(0, false, parts);
	}

	private static Result made(int count, String text) {
		return new Result(shape(text), count);
	}

	@Test
	void thereAre31ShapesWithATextEach() {
		assertEquals(31, Micro.SHAPES.size());
		assertEquals(31, new HashSet<>(Micro.SHAPES.stream().map(Shape::name).toList()).size());
		assertEquals("cover_1", Micro.SHAPES.getFirst().name());
		assertEquals("column_3", Micro.SHAPES.getLast().name());
		for (Shape shape : Micro.SHAPES) {
			assertEquals(shape, Shape.parse(shape.name()));
		}
		for (String unknown : List.of("", "cover", "cover_0", "cover_8", "column_4", "COVER_1", "slab_1")) {
			assertNull(Shape.parse(unknown), unknown);
		}
	}

	@Test
	void placesTouchOneFaceThreeTwoOrNone() {
		for (int place = 0; place < Micro.PLACES; place++) {
			int faces = place < 6 ? 1 : place < 14 ? 3 : place < 26 ? 2 : 0;
			assertEquals(faces, Integer.bitCount(Micro.faces(place)), "place " + place);
		}
		assertEquals(0b010101, Micro.faces(6), "y- z- x-");
		assertEquals(0b101010, Micro.faces(13), "y+ z+ x+");
		assertEquals(1 << 1 | 1 << 3, Micro.faces(23), "y+ z+");
	}

	@Test
	void theFamilyFollowsThePlace() {
		assertEquals(Family.COVER, Micro.familyAt(5, false));
		assertEquals(Family.HOLLOW, Micro.familyAt(5, true));
		assertEquals(Family.CORNER, Micro.familyAt(6, false));
		assertEquals(Family.STRIP, Micro.familyAt(25, false));
		assertEquals(Family.COLUMN, Micro.familyAt(26, false));
	}

	@Test
	void oppositeCoversFillAtMostABlock() {
		assertTrue(fits(Map.of(0, "cover_4", 1, "cover_4")));
		assertTrue(fits(Map.of(0, "cover_7", 1, "cover_1")));
		assertFalse(fits(Map.of(0, "cover_5", 1, "cover_4")));
	}

	/** One group of opposite strips names place 22 where the symmetry asks for 21: the original's slip, kept. */
	@Test
	void theStripAt21IsNotSetAgainstItsNeighbours() {
		assertTrue(fits(Map.of(18, "strip_3", 21, "strip_6")));
		assertFalse(fits(Map.of(18, "strip_3", 22, "strip_6")));
		assertFalse(fits(Map.of(14, "strip_3", 23, "strip_6")), "the same pair in another direction");
	}

	@Test
	void hollowCoversOfOneEighthDoNotSeeEachOther() {
		assertTrue(fits(Map.of(0, "hollow_1", 2, "hollow_1")));
		assertFalse(fits(Map.of(0, "hollow_2", 2, "hollow_2")));
	}

	@Test
	void aColumnTakesNoWireAndNoJacket() {
		assertTrue(fits(Map.of(26, "column_1")));
		assertFalse(fits(1, false, Map.of(26, "column_1")));
		assertFalse(fits(0, true, Map.of(26, "column_1")));
	}

	/** The fit alone lets a thin cover onto the face of a wire: who places one or the other refuses it first. */
	@Test
	void theFaceOfAWireIsRefusedByTheCallerUpToAQuarter() {
		assertTrue(fits(1, false, Map.of(0, "cover_1")));
		assertTrue(fits(1, false, Map.of(0, "cover_2")));
		assertFalse(fits(1, false, Map.of(0, "cover_3")));
		assertFalse(fits(1, false, Map.of(2, "cover_3")), "a thick cover beside the wire");
	}

	@Test
	void theMiddleHalfOfAFaceAimsAtItAndTheRimAtItsNeighbours() {
		assertEquals(List.of(new Try(false, 1), new Try(true, 0)), Micro.tries(Family.COVER, 1, 0.5, 1, 0.5, NO_PART));
		assertEquals(List.of(new Try(true, 5)), Micro.tries(Family.COVER, 1, 0.9, 1, 0.5, NO_PART));
		// On the inner side of a floor cover, the block clicked is tried first.
		assertEquals(List.of(new Try(false, 5), new Try(true, 5)), Micro.tries(Family.COVER, 1, 0.9, 0.125, 0.5, 0));
	}

	@Test
	void aStripNeedsTheRimAndAColumnTheMiddle() {
		assertEquals(List.of(), Micro.tries(Family.STRIP, 1, 0.5, 1, 0.5, NO_PART));
		assertEquals(List.of(new Try(true, 17)), Micro.tries(Family.STRIP, 1, 0.9, 1, 0.5, NO_PART));
		assertEquals(List.of(new Try(true, 26)), Micro.tries(Family.COLUMN, 1, 0.5, 1, 0.5, NO_PART));
		assertEquals(List.of(), Micro.tries(Family.COLUMN, 1, 0.9, 1, 0.5, NO_PART));
	}

	@Test
	void aSawAboveOrBelowCutsTheThickness() {
		assertEquals(made(2, "cover_4"), Micro.cut(null, false));
		assertEquals(made(2, "cover_1"), Micro.cut(shape("cover_2"), false));
		assertEquals(made(2, "hollow_3"), Micro.cut(shape("hollow_6"), false));
		for (String whole : List.of("cover_1", "cover_3", "cover_5", "hollow_7", "strip_3", "strip_4", "corner_2", "column_2")) {
			assertNull(Micro.cut(shape(whole), false), whole);
		}
	}

	@Test
	void aSawBesideCutsTheLength() {
		assertEquals(made(2, "strip_3"), Micro.cut(shape("cover_3"), true));
		assertEquals(made(2, "corner_3"), Micro.cut(shape("strip_3"), true));
		assertNull(Micro.cut(null, true), "the whole block");
		for (String whole : List.of("hollow_2", "corner_2", "column_2")) {
			assertNull(Micro.cut(shape(whole), true), whole);
		}
	}

	/** RedPowerCore-2.0pr5b2, eloraam/core/CoverRecipe.java:234-255 and 327. */
	@Test
	void aRingOfEightGivesHollowCoversOnlyAtOneEighth() {
		assertEquals(made(8, "hollow_1"), Micro.join(Family.COVER, 8, 8, 1, true));
		assertEquals(new Result(null, 1), Micro.join(Family.COVER, 8, 8, 1, false), "with one in the middle: the block again");
		for (int eighths = 2; eighths <= 7; eighths++) {
			assertNull(Micro.join(Family.COVER, 8, 8 * eighths, eighths, true), "eighths " + eighths);
		}
		assertEquals(new Result(null, 1), Micro.join(Family.HOLLOW, 8, 8, 1, true));
	}

	@Test
	void coversJoinInEveryThickness() {
		for (Family family : List.of(Family.COVER, Family.HOLLOW)) {
			for (int sum = 2; sum <= 7; sum++) {
				assertEquals(new Result(new Shape(family, sum), 1), Micro.join(family, 2, sum, 1, false));
			}
			assertEquals(new Result(null, 1), Micro.join(family, 2, 8, 4, false));
			assertNull(Micro.join(family, 2, 9, 4, false));
		}
	}

	/** RedPowerCore-2.0pr5b2, eloraam/core/CoverRecipe.java:194-228. */
	@Test
	void stripsAndCornersJoinOnlyAtOneTwoFourAndEightEighths() {
		for (int eighths = 1; eighths <= 8; eighths++) {
			boolean joins = Stream.of(1, 2, 4, 8).anyMatch(Integer.valueOf(eighths)::equals);
			Result cover = joins ? new Result(eighths == 8 ? null : new Shape(Family.COVER, eighths), 1) : null;
			assertEquals(cover, Micro.join(Family.STRIP, 2, 2 * eighths, eighths, false), "strips, eighths " + eighths);
			assertEquals(cover, Micro.join(Family.CORNER, 4, 4 * eighths, eighths, false), "corners, eighths " + eighths);
		}
		assertEquals(made(1, "strip_1"), Micro.join(Family.CORNER, 2, 2, 1, false));
		assertEquals(made(1, "strip_2"), Micro.join(Family.CORNER, 2, 4, 2, false));
		assertEquals(made(1, "strip_4"), Micro.join(Family.CORNER, 2, 8, 4, false));
		assertNull(Micro.join(Family.CORNER, 2, 6, 3, false));
		assertNull(Micro.join(Family.COLUMN, 2, 2, 1, false));
	}

	@Test
	void aStripOfAnEvenThicknessTurnsIntoAColumnAndBack() {
		for (int half = 1; half <= 3; half++) {
			assertEquals(made(1, "column_" + half), Micro.turn(shape("strip_" + 2 * half)));
			assertEquals(made(1, "strip_" + 2 * half), Micro.turn(shape("column_" + half)));
		}
		for (String still : List.of("strip_1", "strip_3", "strip_5", "strip_7", "cover_2", "hollow_2", "corner_2")) {
			assertNull(Micro.turn(shape(still)), still);
		}
	}
}
