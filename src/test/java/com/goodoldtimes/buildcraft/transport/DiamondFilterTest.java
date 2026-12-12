package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;
import org.junit.jupiter.api.Test;

class DiamondFilterTest {
	private static final BiPredicate<String, String> SAME = String::equals;
	private static final List<MjSide> ALL_BUT_WEST = List.of(MjSide.DOWN, MjSide.UP, MjSide.NORTH, MjSide.SOUTH,
			MjSide.EAST);

	@Test
	void theRowsHoldingTheItemWin() {
		DiamondFilter<String> filter = new DiamondFilter<>();
		filter.set(MjSide.NORTH, 4, "cobble");
		filter.set(MjSide.SOUTH, 0, "dirt");

		assertEquals(List.of(MjSide.NORTH), filter.narrow(ALL_BUT_WEST, "cobble", SAME));
	}

	@Test
	void anItemNoRowHoldsGoesToTheEmptyRows() {
		DiamondFilter<String> filter = new DiamondFilter<>();
		filter.set(MjSide.NORTH, 4, "cobble");
		filter.set(MjSide.SOUTH, 0, "dirt");

		assertEquals(List.of(MjSide.DOWN, MjSide.UP, MjSide.EAST), filter.narrow(ALL_BUT_WEST, "sand", SAME));
	}

	@Test
	void aRowWithOtherItemsOnlyIsClosed() {
		DiamondFilter<String> filter = new DiamondFilter<>();
		for (MjSide face : ALL_BUT_WEST) {
			filter.set(face, 0, "dirt");
		}

		assertEquals(List.of(), filter.narrow(ALL_BUT_WEST, "cobble", SAME));
	}

	@Test
	void twoMatchingRowsBothStay() {
		DiamondFilter<String> filter = new DiamondFilter<>();
		filter.set(MjSide.UP, 8, "cobble");
		filter.set(MjSide.EAST, 2, "cobble");

		assertEquals(List.of(MjSide.UP, MjSide.EAST), filter.narrow(ALL_BUT_WEST, "cobble", SAME));
	}

	@Test
	void aRowHoldingTheItemTwiceEntersTwice() {
		DiamondFilter<String> filter = new DiamondFilter<>();
		filter.set(MjSide.UP, 0, "cobble");
		filter.set(MjSide.UP, 5, "cobble");
		filter.set(MjSide.EAST, 2, "cobble");

		assertEquals(List.of(MjSide.UP, MjSide.UP, MjSide.EAST), filter.narrow(ALL_BUT_WEST, "cobble", SAME));
	}

	@Test
	void aClosedExitStaysOutEvenWhenItsRowMatches() {
		DiamondFilter<String> filter = new DiamondFilter<>();
		filter.set(MjSide.NORTH, 0, "cobble");
		filter.set(MjSide.WEST, 0, "cobble");
		// West is the face the item came by; down is not open.
		List<MjSide> open = List.of(MjSide.UP, MjSide.NORTH, MjSide.SOUTH, MjSide.EAST);

		assertEquals(List.of(MjSide.NORTH), filter.narrow(open, "cobble", SAME));
	}

	@Test
	void theRowsFollowTheFaceOrder() {
		assertEquals(0, DiamondFilter.index(MjSide.DOWN, 0));
		assertEquals(26, DiamondFilter.index(MjSide.NORTH, 8));
		assertEquals(53, DiamondFilter.index(MjSide.EAST, 8));
		assertEquals(54, DiamondFilter.SIZE);
	}

	@Test
	void thePipeRulePicksAmongTheNarrowedExits() {
		DiamondFilter<String> filter = new DiamondFilter<>();
		filter.set(MjSide.UP, 0, "cobble");
		filter.set(MjSide.UP, 5, "cobble");
		filter.set(MjSide.EAST, 2, "cobble");
		Set<MjSide> open = EnumSet.allOf(MjSide.class);
		ItemPipeRule.Exits<String> exits = new ItemPipeRule.Exits<>() {
			@Override
			public boolean open(MjSide face) {
				return open.contains(face);
			}

			@Override
			public boolean accepts(MjSide face, String stack) {
				return true;
			}

			@Override
			public List<MjSide> narrow(List<MjSide> faces, String stack) {
				return filter.narrow(faces, stack, SAME);
			}
		};
		ItemPipeRule.Stacks<String> stacks = new ItemPipeRule.Stacks<>() {
			@Override
			public boolean same(String a, String b) {
				return a.equals(b);
			}

			@Override
			public int count(String stack) {
				return 1;
			}

			@Override
			public int maxCount(String stack) {
				return 64;
			}

			@Override
			public String withCount(String stack, int count) {
				return stack;
			}
		};
		List<MjSide> chosen = new ArrayList<>();
		for (int pick = 0; pick < 3; pick++) {
			int index = pick;
			ItemPipeRule<String> rule = new ItemPipeRule<>(PipeMaterial.DIAMOND, stacks);
			TravelingItem<String> item = new TravelingItem<>("cobble", 0.01F, 0);
			rule.enter(item, MjSide.WEST);
			for (int t = 0; t < 1000 && item.toCentre(); t++) {
				rule.tick(exits, bound -> {
					assertEquals(3, bound);
					return index;
				});
			}
			chosen.add(item.exit());
		}
		assertEquals(List.of(MjSide.UP, MjSide.UP, MjSide.EAST), chosen);
	}
}
