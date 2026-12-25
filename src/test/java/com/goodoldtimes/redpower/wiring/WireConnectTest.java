package com.goodoldtimes.redpower.wiring;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashSet;
import java.util.List;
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
		assertEquals(0x1FFFE, WireKind.CABLE.channels(-1));
	}

	@Test
	void theSavedNameOfAKindFindsItAgain() {
		assertEquals(List.of("red_alloy", "insulated", "cable", "blue_alloy", "array", "bus"),
				java.util.Arrays.stream(WireKind.values()).map(WireKind::id).toList());
		for (WireKind kind : WireKind.values()) {
			assertEquals(kind, WireKind.byId(kind.id()));
		}
		assertNull(WireKind.byId("ribbon"));
	}
}
