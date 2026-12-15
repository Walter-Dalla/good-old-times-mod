package com.goodoldtimes.logisticspipes.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.logisticspipes.logic.ChassisRule.Module;
import com.goodoldtimes.logisticspipes.logic.ChassisRule.Split;
import com.goodoldtimes.logisticspipes.routing.SinkPriority;
import com.goodoldtimes.logisticspipes.routing.SinkReply;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ChassisRuleTest {
	private static final String IRON = "iron";

	private static Module<String> answering(SinkPriority priority) {
		return item -> new SinkReply(priority, priority == SinkPriority.DEFAULT_ROUTE, 0);
	}

	private static final Module<String> SILENT = item -> null;

	@Test
	void cyclesToTheNextUsableFace() {
		Set<MjSide> all = EnumSet.allOf(MjSide.class);
		assertEquals(MjSide.UP, ChassisRule.nextOrientation(MjSide.DOWN, all::contains));
		assertEquals(MjSide.NORTH, ChassisRule.nextOrientation(MjSide.UP, all::contains));
		assertEquals(MjSide.SOUTH, ChassisRule.nextOrientation(MjSide.NORTH, all::contains));
		assertEquals(MjSide.WEST, ChassisRule.nextOrientation(MjSide.SOUTH, all::contains));
		assertEquals(MjSide.EAST, ChassisRule.nextOrientation(MjSide.WEST, all::contains));
		assertEquals(MjSide.DOWN, ChassisRule.nextOrientation(MjSide.EAST, all::contains));
		// A new chassis tries the face below last.
		assertEquals(MjSide.UP, ChassisRule.nextOrientation(null, all::contains));
		assertEquals(MjSide.DOWN, ChassisRule.nextOrientation(null, Set.of(MjSide.DOWN)::contains));
	}

	@Test
	void skipsRoutedArms() {
		Set<MjSide> usable = EnumSet.complementOf(EnumSet.of(MjSide.NORTH, MjSide.SOUTH));
		assertEquals(MjSide.WEST, ChassisRule.nextOrientation(MjSide.UP, usable::contains));
		assertTrue(ChassisRule.valid(MjSide.UP, usable::contains));
		assertFalse(ChassisRule.valid(MjSide.NORTH, usable::contains));
	}

	@Test
	void theOnlyUsableFaceIsKept() {
		assertEquals(MjSide.SOUTH, ChassisRule.nextOrientation(MjSide.SOUTH, Set.of(MjSide.SOUTH)::contains));
	}

	@Test
	void noUsableFaceIsNull() {
		assertNull(ChassisRule.nextOrientation(MjSide.NORTH, side -> false));
		assertNull(ChassisRule.nextOrientation(null, side -> false));
		assertFalse(ChassisRule.valid(null, side -> true));
	}

	@Test
	void firstModuleThatAnswersWins() {
		// The slot decides, even against a stronger module further on.
		List<Module<String>> modules = List.of(SILENT, answering(SinkPriority.DEFAULT_ROUTE),
				answering(SinkPriority.PASSIVE_SUPPLIER));
		assertEquals(new SinkReply(SinkPriority.DEFAULT_ROUTE, true, 10), ChassisRule.sink(modules, IRON, 10));
		assertNull(ChassisRule.sink(List.of(SILENT), IRON, 10));
		assertNull(ChassisRule.sink(List.<Module<String>>of(), IRON, 10));
	}

	@Test
	void fullInventorySinksNothing() {
		assertNull(ChassisRule.sink(List.of(answering(SinkPriority.ITEM_SINK)), IRON, 0));
	}

	@Test
	void largerStackIsSplitAtTheRoom() {
		assertEquals(new Split(10, 54), ChassisRule.split(64, 10));
		assertEquals(new Split(64, 0), ChassisRule.split(64, 64));
		assertEquals(new Split(5, 0), ChassisRule.split(5, 64));
		assertEquals(new Split(0, 64), ChassisRule.split(64, 0));
	}
}
