package com.goodoldtimes.redpower.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.redpower.machine.TubeShape.Piece;
import com.goodoldtimes.redpower.machine.TubeShape.Place;
import com.goodoldtimes.redpower.machine.TubeShape.Side;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
import com.goodoldtimes.redpower.micro.MicroGeometry.Corner;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The boxes of a tube. Which tile each face shows, and how, the oracle case redpower-tube-draw compares with the original. */
class TubeShapeTest {
	private static final Box CENTRE = new Box(0.25F, 0.25F, 0.25F, 0.75F, 0.75F, 0.75F);
	private static final int EAST = 5;

	private static List<Box> boxes(int joined, int paint) {
		return TubeShape.pieces(TubeKind.PNEUMATIC, joined, paint, 0).stream().map(Piece::box).toList();
	}

	private static Set<Integer> tiles(List<Piece> pieces) {
		return pieces.stream().flatMap(piece -> piece.sides().stream()).map(Side::tile).collect(Collectors.toCollection(TreeSet::new));
	}

	@Test
	void joinedToNothingItIsTheCentreAlone() {
		assertEquals(List.of(CENTRE), boxes(0, 0));
		assertEquals(List.of(CENTRE), boxes(0, 5), "with no paint to be seen");
	}

	@Test
	void sixSidesHaveSixArms() {
		List<Box> boxes = boxes(0b111111, 0);
		assertEquals(7, Set.copyOf(boxes).size());
		assertEquals(CENTRE, boxes.getFirst());
		assertTrue(TubeShape.pieces(TubeKind.PNEUMATIC, 0b111111, 0, 0).getFirst().sides().isEmpty(), "the centre is open to every arm");
	}

	@Test
	void everyFaceIsInsideTheBlock() {
		for (int joined = 0; joined < 64; joined++) {
			for (Piece piece : TubeShape.pieces(TubeKind.REDSTONE, joined, 3, 2)) {
				for (Side side : piece.sides()) {
					for (Corner at : side.corners()) {
						for (float place : new float[] {at.x(), at.y(), at.z(), at.u(), at.v()}) {
							assertTrue(place >= 0 && place <= 1, "joined " + joined + ": " + at);
						}
					}
				}
			}
		}
	}

	@Test
	void twoOppositeArmsMeetWithNoGap() {
		assertEquals(List.of(new Box(0.25F, 0, 0.25F, 0.75F, 1, 0.75F)), boxes(0b000011, 0), "alone, they are one piece");
		assertEquals(List.of(new Box(0.25F, 0.25F, 0, 0.75F, 0.75F, 1)), boxes(0b001100, 0));
		assertEquals(List.of(new Box(0, 0.25F, 0.25F, 1, 0.75F, 0.75F)), boxes(0b110000, 0));
		List<Box> boxes = boxes(0b110100, 0);
		assertEquals(List.of(CENTRE, new Box(0.25F, 0.25F, 0, 0.75F, 0.75F, 0.25F), new Box(0, 0.25F, 0.25F, 0.25F, 0.75F, 0.75F),
				new Box(0.75F, 0.25F, 0.25F, 1, 0.75F, 0.75F)), boxes);
	}

	@Test
	void paintIsASecondCoatOverTheSameBoxes() {
		for (int joined = 1; joined < 64; joined++) {
			List<Box> plain = boxes(joined, 0);
			List<Box> painted = boxes(joined, 16);
			assertEquals(plain, painted.subList(0, plain.size()));
			assertEquals(plain, painted.subList(plain.size(), painted.size()));
		}
	}

	@Test
	void eachKindHasItsTiles() {
		assertEquals(Set.of(64, 65), tiles(TubeShape.pieces(TubeKind.PNEUMATIC, 1, 0, 0)));
		assertEquals(Set.of(64, 65, 66, 67), tiles(TubeShape.pieces(TubeKind.PNEUMATIC, 1, 1, 0)));
		assertEquals(Set.of(68, 72), tiles(TubeShape.pieces(TubeKind.REDSTONE, 1, 0, 0)));
		assertEquals(Set.of(71, 75), tiles(TubeShape.pieces(TubeKind.REDSTONE, 1, 0, 3)));
		assertEquals(Set.of(76, 77, 78, 79), tiles(TubeShape.pieces(TubeKind.RESTRICTION, 1, 1, 0)));
	}

	@Test
	void itemGoesFromItsFaceToTheCentreAndOut() {
		TubeItem<String> item = new TubeItem<>("");
		item.side = EAST;
		assertEquals(new Place(1, 0.5F, 0.5F), TubeShape.place(item, 0));
		item.progress = TubeItem.HALF;
		assertEquals(new Place(0.5F, 0.5F, 0.5F), TubeShape.place(item, 0));
		item.scheduled = true;
		assertEquals(new Place(1, 0.5F, 0.5F), TubeShape.place(item, 0));
		item.progress = 0;
		assertEquals(new Place(0.5F, 0.5F, 0.5F), TubeShape.place(item, 0));
	}

	/** At the end of a tick it is drawn where the rule puts it in the next one, and it waits at the end of its half. */
	@Test
	void betweenTicksItMovesAsTheRuleDoes() {
		for (int power : new int[] {0, 1, 20, 255}) {
			TubeItem<String> item = new TubeItem<>("");
			item.side = EAST;
			item.power = power;
			boolean ended = false;
			while (!ended) {
				Place before = TubeShape.place(item, 0);
				Place middle = TubeShape.place(item, 0.5F);
				Place after = TubeShape.place(item, 1);
				ended = item.advance();
				item.progress = Math.min(item.progress, TubeItem.HALF);
				assertEquals(TubeShape.place(item, 0), after, "power " + power);
				assertTrue(before.x() > middle.x() && middle.x() >= after.x(), "power " + power);
			}
			assertEquals(0.5F, TubeShape.place(item, 1).x(), "it waits for the server");
		}
	}
}
