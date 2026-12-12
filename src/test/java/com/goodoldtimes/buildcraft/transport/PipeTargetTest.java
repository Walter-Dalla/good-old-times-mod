package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class PipeTargetTest {
	private static final Predicate<MjSide> ALL = side -> true;
	private static final Predicate<MjSide> NONE_VALID = side -> false;

	private static Predicate<MjSide> only(MjSide... sides) {
		Set<MjSide> set = EnumSet.noneOf(MjSide.class);
		set.addAll(java.util.List.of(sides));
		return set::contains;
	}

	@Test
	void eachTargetNamesItsFace() {
		for (MjSide side : MjSide.values()) {
			assertEquals(side, PipeTarget.of(side).side());
		}
		assertNull(PipeTarget.NONE.side());
		assertEquals(PipeTarget.NONE, PipeTarget.of(null));
	}

	@Test
	void aPlacedIronPipeCountsFromNorth() {
		assertEquals(PipeTarget.NORTH, PipeTarget.ironPlaced(ALL));
		assertEquals(PipeTarget.EAST, PipeTarget.ironPlaced(only(MjSide.EAST, MjSide.DOWN)));
		assertEquals(PipeTarget.DOWN, PipeTarget.ironPlaced(only(MjSide.DOWN, MjSide.UP)));
		assertEquals(PipeTarget.UP, PipeTarget.ironPlaced(only(MjSide.UP)));
	}

	@Test
	void aPlacedIronPipeWithNoValidFacePointsUp() {
		assertEquals(PipeTarget.UP, PipeTarget.ironPlaced(NONE_VALID));
	}

	@Test
	void ironTurnsToTheNextFaceFromEveryStart() {
		PipeTarget[] next = {PipeTarget.UP, PipeTarget.NORTH, PipeTarget.SOUTH, PipeTarget.WEST, PipeTarget.EAST,
				PipeTarget.DOWN};
		for (MjSide side : MjSide.values()) {
			assertEquals(next[side.ordinal()], PipeTarget.ironNext(PipeTarget.of(side), ALL));
		}
	}

	@Test
	void ironSkipsInvalidFacesAndComesBackToItsOwnLast() {
		Predicate<MjSide> southAndWest = only(MjSide.SOUTH, MjSide.WEST);
		assertEquals(PipeTarget.SOUTH, PipeTarget.ironNext(PipeTarget.EAST, southAndWest));
		assertEquals(PipeTarget.WEST, PipeTarget.ironNext(PipeTarget.SOUTH, southAndWest));
		assertEquals(PipeTarget.SOUTH, PipeTarget.ironNext(PipeTarget.WEST, southAndWest));
		assertEquals(PipeTarget.WEST, PipeTarget.ironNext(PipeTarget.WEST, only(MjSide.WEST)));
	}

	@Test
	void ironWithNoValidFaceStays() {
		for (MjSide side : MjSide.values()) {
			assertEquals(PipeTarget.of(side), PipeTarget.ironNext(PipeTarget.of(side), NONE_VALID));
		}
	}

	@Test
	void woodTurnsToTheNextFaceFromEveryStart() {
		PipeTarget[] next = {PipeTarget.UP, PipeTarget.NORTH, PipeTarget.SOUTH, PipeTarget.WEST, PipeTarget.EAST,
				PipeTarget.DOWN, PipeTarget.UP};
		for (PipeTarget start : PipeTarget.values()) {
			assertEquals(next[start.ordinal()], PipeTarget.woodNext(start, ALL));
		}
	}

	@Test
	void woodFromNoneCountsFromUp() {
		assertEquals(PipeTarget.UP, PipeTarget.woodNext(PipeTarget.NONE, ALL));
		assertEquals(PipeTarget.DOWN, PipeTarget.woodNext(PipeTarget.NONE, only(MjSide.DOWN)));
		assertEquals(PipeTarget.WEST, PipeTarget.woodNext(PipeTarget.NONE, only(MjSide.WEST, MjSide.DOWN)));
	}

	@Test
	void woodWithNoValidFacePointsAtNone() {
		for (PipeTarget start : PipeTarget.values()) {
			assertEquals(PipeTarget.NONE, PipeTarget.woodNext(start, NONE_VALID));
			assertEquals(PipeTarget.NONE, PipeTarget.woodKeep(start, NONE_VALID));
		}
	}

	@Test
	void woodKeepsAFaceThatIsStillValid() {
		assertEquals(PipeTarget.WEST, PipeTarget.woodKeep(PipeTarget.WEST, ALL));
		assertEquals(PipeTarget.EAST, PipeTarget.woodKeep(PipeTarget.WEST, only(MjSide.EAST)));
		assertEquals(PipeTarget.UP, PipeTarget.woodKeep(PipeTarget.NONE, ALL));
	}

	@Test
	void aWrenchClickOnWoodMovesOnEvenFromAValidFace() {
		assertEquals(PipeTarget.EAST, PipeTarget.woodNext(PipeTarget.WEST, only(MjSide.WEST, MjSide.EAST)));
		assertEquals(PipeTarget.WEST, PipeTarget.woodNext(PipeTarget.WEST, only(MjSide.WEST)));
	}
}
