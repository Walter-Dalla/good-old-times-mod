package com.goodoldtimes.redpower.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.redpower.machine.RegulatorRule.Mode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * What the regulator lets in, sends and signals. Stacks are written as an item and a count, A8, and a dash is an empty
 * slot. The expected rows are what the original answered, run on the same slots by the oracle case redpower-machine.
 */
class RegulatorRuleTest {
	private static final String IN = "A8 B4";
	private static final String READY = "A8 B4";
	private static final String OUT = "A16 B4";
	private static final String SHORT = "A10 B4";
	private static final String NONE = "";

	private record Stack(String item, int count, String data) {
		static Stack of(String text) {
			return text.equals("-") ? new Stack("", 0, "") : new Stack(text.substring(0, 1), Integer.parseInt(text.substring(1).replace("*", "")), text.endsWith("*") ? "*" : "");
		}

		@Override
		public String toString() {
			return count == 0 ? "-" : item + count + data;
		}
	}

	private static final class View implements RegulatorRule.View<Stack> {
		@Override
		public Object item(Stack stack) {
			return stack.item;
		}

		@Override
		public Object distinction(Stack stack) {
			return "";
		}

		@Override
		public int wear(Stack stack) {
			return 0;
		}

		@Override
		public int largestWear(Stack stack) {
			return 0;
		}

		@Override
		public int count(Stack stack) {
			return stack.count;
		}

		@Override
		public boolean merges(Stack one, Stack other) {
			return one.item.equals(other.item) && one.data.equals(other.data);
		}

		@Override
		public int most(Stack stack) {
			return 64;
		}

		@Override
		public Stack counting(Stack stack, int count) {
			return new Stack(stack.item, count, stack.data);
		}
	}

	private static final RegulatorRule<Stack> RULE = new RegulatorRule<>(new View());

	private static List<Stack> stacks(String text, int slots) {
		List<Stack> stacks = new ArrayList<>();
		for (String each : text.isEmpty() ? new String[0] : text.split(" ")) {
			stacks.add(Stack.of(each));
		}
		while (stacks.size() < slots) {
			stacks.add(Stack.of("-"));
		}
		return stacks;
	}

	private static List<Stack> slots(String input, String stock, String output) {
		List<Stack> slots = stacks(input, 9);
		slots.addAll(stacks(stock, 9));
		slots.addAll(stacks(output, 9));
		return slots;
	}

	private static String text(List<Stack> stacks) {
		return stacks.stream().map(Stack::toString).collect(Collectors.joining(" ")).replaceAll("( ?-)+$", "");
	}

	/** What is sent, whether it is lit, what is in stock after. */
	private static String check(Mode mode, boolean lit, String input, String stock, String output, String target) {
		RegulatorRule.Check<Stack> check = RULE.check(mode, lit, slots(input, stock, output), Optional.ofNullable(target).map(text -> stacks(text, 0)));
		return text(check.sent()) + "|" + (check.lit() ? "lit" : "dark") + "|" + text(check.stock());
	}

	@Test
	void wholeStockLeavesWhenItIsCompleteAndTheChestIsNot() {
		assertEquals("A8 B4|lit|", check(Mode.WHOLE, false, IN, READY, OUT, SHORT));
		assertEquals("A8 B4|lit|", check(Mode.WHOLE, true, IN, READY, OUT, SHORT));
		assertEquals("|dark|A5 B1", check(Mode.WHOLE, false, IN, "A5 B1", OUT, SHORT));
		assertEquals("|dark|A5 B1", check(Mode.WHOLE, true, IN, "A5 B1", OUT, SHORT));
	}

	/** Even from an incomplete stock, but then not in the check that puts the signal out. */
	@Test
	void onlyWhatTheChestLacksLeavesInTheOtherMode() {
		assertEquals("A6|lit|A2 B4", check(Mode.MISSING, false, IN, READY, OUT, SHORT));
		assertEquals("A6|lit|A2 B4", check(Mode.MISSING, true, IN, READY, OUT, SHORT));
		assertEquals("A5|lit|- B1", check(Mode.MISSING, false, IN, "A5 B1", OUT, SHORT));
		assertEquals("|dark|A5 B1", check(Mode.MISSING, true, IN, "A5 B1", OUT, SHORT));
		assertEquals("A6|lit|A2 B4", check(Mode.MISSING, false, NONE, READY, OUT, SHORT));
	}

	@Test
	void completeChestLightsItAndNothingLeaves() {
		for (Mode mode : Mode.values()) {
			for (boolean lit : new boolean[] {false, true}) {
				assertEquals("|lit|A8 B4", check(mode, lit, IN, READY, OUT, "A16 B9"));
			}
		}
	}

	/** With no inventory in front, or no pattern of what it is to hold. */
	@Test
	void withNothingToCompareTheWholeStockLeavesInBothModes() {
		for (Mode mode : Mode.values()) {
			assertEquals("A8 B4|lit|", check(mode, false, IN, READY, OUT, null));
			assertEquals("|dark|A8 B4", check(mode, true, IN, READY, OUT, null));
			assertEquals("A8 B4|lit|", check(mode, false, IN, READY, NONE, "A1"));
		}
	}

	@Test
	void itemTwiceInThePatternIsNeverComplete() {
		assertEquals("|dark|A20", check(Mode.WHOLE, false, "A2 A2", "A20", OUT, null));
	}

	/** The stock is complete and has nothing of what the chest lacks: the signal stays as it was. */
	@Test
	void nothingToSendChangesNothing() {
		assertEquals("|lit|A8 B4", check(Mode.MISSING, true, IN, READY, "C5", "C1"));
		assertEquals("A8 B4|lit|", check(Mode.WHOLE, true, IN, READY, "C5", "C1"));
	}

	/** Ours: the original made one stack of the two. */
	@Test
	void stacksWithOtherDataLeaveApart() {
		assertEquals("A5 A1*|lit|- A2*", check(Mode.MISSING, false, NONE, "A5 A3*", "A16", "A10"));
	}

	/** Whether it is taken, what is left to the tube, whether a check is asked for, and the stock after. */
	private static String enter(String input, String stock, String stack) {
		List<Stack> slots = slots(input, stock, NONE);
		RegulatorRule.Entry<Stack> entry = RULE.enter(slots, Stack.of(stack));
		return RULE.takes(slots, Stack.of(stack)) + "|" + entry.left() + "|" + entry.checkSoon() + "|" + text(entry.stock());
	}

	@Test
	void onlyWhatTheStockLacksComesIn() {
		assertEquals("true|A7|true|A8", enter(IN, "A5", "A10"));
		assertEquals("true|-|true|A8", enter(IN, "A5", "A3"));
		assertEquals("false|C3|false|", enter(IN, NONE, "C3"));
		assertEquals("false|A3|false|A8 B4", enter(IN, READY, "A3"));
		assertEquals("false|A3|false|", enter(NONE, NONE, "A3"));
	}

	/** The original left 2 of the 10 to the tube, and the 8 that the stock lacks were gone. */
	@Test
	void whatHasNoRoomIsNotLost() {
		String full = "C1 C1 C1 C1 C1 C1 C1 C1 C1";
		assertEquals("false|A10|false|" + full, enter(IN, full, "A10"));
		assertEquals("false|A3|false|" + full, enter(IN, full, "A3"));
	}

	@Test
	void stackWithDataGoesToASlotOfItsOwn() {
		assertEquals("true|-|true|A5 A3*", enter(IN, "A5", "A3*"));
	}
}
