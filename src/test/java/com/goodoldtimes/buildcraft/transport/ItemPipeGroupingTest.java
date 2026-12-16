package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.List;
import org.junit.jupiter.api.Test;

class ItemPipeGroupingTest {
	/** A stack: an item id and a count, full at 64. */
	record Stack(String id, int count) {
	}

	private static final ItemPipeRule.Stacks<Stack> STACKS = new ItemPipeRule.Stacks<>() {
		@Override
		public boolean same(Stack a, Stack b) {
			return a.id().equals(b.id());
		}

		@Override
		public int count(Stack stack) {
			return stack.count();
		}

		@Override
		public int maxCount(Stack stack) {
			return 64;
		}

		@Override
		public Stack withCount(Stack stack, int count) {
			return new Stack(stack.id(), count);
		}
	};

	private static boolean enter(ItemPipeRule<Stack> rule, Stack stack) {
		return rule.enter(new TravelingItem<>(stack, ItemPipeRule.NORMAL_SPEED, 0), MjSide.WEST);
	}

	@Test
	void thirtyTwoItemsAreNotGrouped() {
		ItemPipeRule<Stack> rule = new ItemPipeRule<>(STACKS);
		for (int i = 0; i < 32; i++) {
			enter(rule, new Stack("cobble", 1));
		}
		assertEquals(32, rule.items().size());
	}

	@Test
	void thirtyThreeSingleItemsOfOneKindBecomeOneStack() {
		ItemPipeRule<Stack> rule = new ItemPipeRule<>(STACKS);
		for (int i = 0; i < 33; i++) {
			enter(rule, new Stack("cobble", 1));
		}
		// Stepped in jshell from the reference grouping: one stack of 33 is left.
		assertEquals(1, rule.items().size());
		assertEquals(new Stack("cobble", 33), rule.items().get(0).stack());
	}

	@Test
	void thirtyThreeStacksOfSixteenBecomeEleven() {
		ItemPipeRule<Stack> rule = new ItemPipeRule<>(STACKS);
		for (int i = 0; i < 33; i++) {
			enter(rule, new Stack("cobble", 16));
		}
		// Stepped in jshell: each stack takes two more (48) and stops, as a fourth would make 64.
		assertEquals(11, rule.items().size());
		assertEquals(new Stack("cobble", 48), rule.items().get(0).stack());
	}

	@Test
	void thirtyThreeDifferentItemsStayThirtyThree() {
		ItemPipeRule<Stack> rule = new ItemPipeRule<>(STACKS);
		for (int i = 0; i < 33; i++) {
			enter(rule, new Stack("item" + i, 1));
		}
		assertEquals(33, rule.items().size());
	}

	@Test
	void twoStacksMakingExactlyAFullStackDoNotJoin() {
		ItemPipeRule<Stack> rule = new ItemPipeRule<>(STACKS);
		for (int i = 0; i < 31; i++) {
			enter(rule, new Stack("item" + i, 1));
		}
		enter(rule, new Stack("cobble", 40));
		enter(rule, new Stack("cobble", 24));
		assertEquals(33, rule.items().size());
	}

	@Test
	void twoStacksOneBelowAFullStackJoin() {
		ItemPipeRule<Stack> rule = new ItemPipeRule<>(STACKS);
		for (int i = 0; i < 31; i++) {
			enter(rule, new Stack("item" + i, 1));
		}
		enter(rule, new Stack("cobble", 40));
		enter(rule, new Stack("cobble", 23));
		assertEquals(32, rule.items().size());
		assertEquals(new Stack("cobble", 63), rule.items().get(31).stack());
	}

	@Test
	void oneHundredDifferentItemsDoNotOverflow() {
		ItemPipeRule<Stack> rule = new ItemPipeRule<>(STACKS);
		boolean overflow = false;
		for (int i = 0; i < 100; i++) {
			overflow |= enter(rule, new Stack("item" + i, 1));
		}
		assertFalse(overflow);
		assertEquals(100, rule.items().size());
	}

	@Test
	void theHundredAndFirstDifferentItemOverflows() {
		ItemPipeRule<Stack> rule = new ItemPipeRule<>(STACKS);
		for (int i = 0; i < 100; i++) {
			enter(rule, new Stack("item" + i, 1));
		}
		assertTrue(enter(rule, new Stack("item100", 1)));
	}

	@Test
	void aBreakingPipeJoinsItsItemsBeforeHandingThemOut() {
		ItemPipeRule<Stack> rule = new ItemPipeRule<>(STACKS);
		for (int i = 0; i < 3; i++) {
			enter(rule, new Stack("cobble", 1));
		}
		assertEquals(1, rule.clear().size());
		assertTrue(rule.items().isEmpty());
	}

	private static TravelingItem<Stack> tagged(Stack stack, Object tag) {
		TravelingItem<Stack> item = new TravelingItem<>(stack, ItemPipeRule.NORMAL_SPEED, 0);
		item.setTag(tag);
		return item;
	}

	/** A tag that joins those of the same way. */
	private record Way(String to, String from) implements TravelingItem.JoinableTag {
		@Override
		public boolean joins(Object other) {
			return other instanceof Way way && way.to.equals(to);
		}
	}

	@Test
	void itemsWhoseTagsAgreeJoinAndTheFirstKeepsItsTag() {
		ItemPipeRule<Stack> rule = new ItemPipeRule<>(STACKS);
		for (int i = 0; i < 33; i++) {
			rule.enter(tagged(new Stack("cobble", 2), new Way("east", "sender" + i)), MjSide.WEST);
		}
		// 31 of them make 62: one more would be a full stack.
		assertEquals(List.of(new Stack("cobble", 62), new Stack("cobble", 4)), rule.items().stream().map(TravelingItem::stack).toList());
		assertEquals(new Way("east", "sender0"), rule.items().getFirst().tag());
	}

	@Test
	void itemsWhoseTagsDifferDoNotJoin() {
		ItemPipeRule<Stack> rule = new ItemPipeRule<>(STACKS);
		for (String to : List.of("east", "west", "east")) {
			rule.enter(tagged(new Stack("cobble", 1), new Way(to, "sender")), MjSide.WEST);
		}
		assertEquals(List.of(new Stack("cobble", 2), new Stack("cobble", 1)), rule.clear().stream().map(TravelingItem::stack).toList());
	}

	/** A tag that does not say whether it joins, equal to the next one or not. */
	@Test
	void itemsWithAnOpaqueTagNeverJoin() {
		ItemPipeRule<Stack> rule = new ItemPipeRule<>(STACKS);
		for (int i = 0; i < 33; i++) {
			rule.enter(tagged(new Stack("cobble", 1), "route"), MjSide.WEST);
		}
		assertEquals(33, rule.items().size());
		assertEquals(33, rule.clear().size());
	}

	/** Neither before nor after it in the pipe does a tagged item join the plain ones, which still join each other. */
	@Test
	void taggedItemDoesNotJoinAPlainOne() {
		ItemPipeRule<Stack> rule = new ItemPipeRule<>(STACKS);
		TravelingItem<Stack> first = tagged(new Stack("cobble", 1), new Way("east", "sender"));
		TravelingItem<Stack> last = tagged(new Stack("cobble", 1), new Way("west", "sender"));
		rule.enter(first, MjSide.WEST);
		enter(rule, new Stack("cobble", 2));
		enter(rule, new Stack("cobble", 3));
		rule.enter(last, MjSide.WEST);

		List<TravelingItem<Stack>> out = rule.clear();

		assertEquals(List.of(new Stack("cobble", 1), new Stack("cobble", 5), new Stack("cobble", 1)),
				out.stream().map(TravelingItem::stack).toList());
		assertSame(first, out.get(0));
		assertSame(last, out.get(2));
	}
}
