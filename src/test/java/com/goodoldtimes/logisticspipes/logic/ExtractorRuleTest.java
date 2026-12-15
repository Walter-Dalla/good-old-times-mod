package com.goodoldtimes.logisticspipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.logisticspipes.request.ProviderRule.Slot;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ExtractorRuleTest {
	private static final List<Slot<String>> CHEST = List.of(Slot.empty(), new Slot<>("cobble", 4),
			new Slot<>("iron", 10), Slot.empty(), new Slot<>("gold", 1));

	@Test
	void defaultSideIsTheTouchingFace() {
		assertEquals(MjSide.UP, SneakySide.DEFAULT.face(MjSide.DOWN));
		assertEquals(MjSide.DOWN, SneakySide.DEFAULT.face(MjSide.UP));
		assertEquals(MjSide.SOUTH, SneakySide.DEFAULT.face(MjSide.NORTH));
		assertEquals(MjSide.WEST, SneakySide.DEFAULT.face(MjSide.EAST));
	}

	@Test
	void topSideBottomAreFixed() {
		for (MjSide pointed : MjSide.values()) {
			assertEquals(MjSide.UP, SneakySide.TOP.face(pointed));
			assertEquals(MjSide.SOUTH, SneakySide.SIDE.face(pointed));
			assertEquals(MjSide.DOWN, SneakySide.BOTTOM.face(pointed));
		}
	}

	@Test
	void sidesCycle() {
		assertEquals(SneakySide.TOP, SneakySide.DEFAULT.next());
		assertEquals(SneakySide.SIDE, SneakySide.TOP.next());
		assertEquals(SneakySide.BOTTOM, SneakySide.SIDE.next());
		assertEquals(SneakySide.DEFAULT, SneakySide.BOTTOM.next());
	}

	@Test
	void picksTheFirstItemWithADestination() {
		assertEquals(1, ExtractorRule.pick(CHEST, item -> true));
		assertEquals(2, ExtractorRule.pick(CHEST, Set.of("gold", "iron")::contains));
		assertEquals(4, ExtractorRule.pick(CHEST, "gold"::equals));
	}

	@Test
	void nothingWithADestinationPicksNothing() {
		assertEquals(-1, ExtractorRule.pick(CHEST, item -> false));
		assertEquals(-1, ExtractorRule.pick(List.of(Slot.<String>empty()), item -> true));
		assertEquals(-1, ExtractorRule.pick(List.<Slot<String>>of(), item -> true));
	}

	@Test
	void theMk2ActsFiveTimesAsOften() {
		assertEquals(100, ExtractorRule.PERIOD);
		assertEquals(20, ExtractorRule.PERIOD_MK2);
	}
}
