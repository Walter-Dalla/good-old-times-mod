package com.goodoldtimes.redpower.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.redpower.machine.AssemblerRule.Step;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Which stack an assembler uses and where it goes next. The expected values came from running the methods of the original in jshell. */
class AssemblerRuleTest {
	private static final int STOCK = 18;
	private static final Stack NOTHING = new Stack("air", "", 0, 0);

	private record Stack(String item, String distinction, int wear, int count) {
	}

	private static final class View implements ItemMatch.View<Stack> {
		@Override
		public Object item(Stack stack) {
			return stack.item;
		}

		@Override
		public Object distinction(Stack stack) {
			return stack.distinction;
		}

		@Override
		public int wear(Stack stack) {
			return stack.wear;
		}

		@Override
		public int largestWear(Stack stack) {
			return stack.item.equals("pick") ? 250 : 0;
		}

		@Override
		public int count(Stack stack) {
			return stack.count;
		}
	}

	private final AssemblerRule<Stack> rule = new AssemblerRule<>(new ItemMatch<>(new View()), stack -> stack.count == 0);

	/** {@code slot=item}, {@code slot=dye:kind} or {@code slot=pick:wear}, apart by spaces. */
	private static List<Stack> slots(int size, String text) {
		List<Stack> slots = new ArrayList<>();
		for (int slot = 0; slot < size; slot++) {
			slots.add(NOTHING);
		}
		for (String entry : text == null ? new String[0] : text.split(" ")) {
			String[] parts = entry.split("[=:]");
			boolean wears = parts[1].equals("pick");
			slots.set(Integer.parseInt(parts[0]),
					new Stack(parts[1], parts.length > 2 && !wears ? parts[2] : "", wears ? Integer.parseInt(parts[2]) : 0, 1));
		}
		return slots;
	}

	@ParameterizedTest(name = "{0}: from {3}, skipped {4}")
	@CsvSource(delimiter = '|', textBlock = """
			the first                       | 0=stone 1=dirt 5=sand | 0=sand 3=dirt 4=stone 7=dirt | 0  | FFDC | 4  | 1
			the first of two in the stock   | 0=stone 1=dirt 5=sand | 0=sand 3=dirt 4=stone 7=dirt | 1  | FFDC | 3  | 5
			the last goes round             | 0=stone 1=dirt 5=sand | 0=sand 3=dirt 4=stone 7=dirt | 5  | FFDC | 0  | 0
			the first is never skipped      | 0=stone 1=dirt 5=sand | 0=sand 3=dirt 4=stone 7=dirt | 1  | FFFF | 3  | 0
			nor when it is where it stands  | 0=stone 1=dirt 5=sand | 0=sand 3=dirt 4=stone 7=dirt | 0  | FFFF | 4  | 0
			a new machine                   |                       | 0=sand 3=dirt                | 0  | FFFE | -1 | 0
			an empty first place has a turn | 5=sand                | 0=sand 3=dirt                | 5  | FFDF | 0  | 0
			and uses nothing                | 5=sand                | 0=sand 3=dirt                | 0  | FFDF | -1 | 5
			an empty place not skipped      | 5=sand                | 0=sand 3=dirt                | 0  | 0000 | -1 | 1
			the sixteenth goes round        | 15=sand               | 0=sand 3=dirt                | 15 | 0000 | 0  | 0
			not in the stock                | 0=glass 1=dirt        | 0=sand 3=dirt                | 0  | FFFC | -1 | 1
			wear does not count             | 0=pick:0              | 2=pick:200                   | 0  | FFFE | 2  | 0
			the kind counts                 | 0=dye:4               | 1=dye:1 9=dye:4              | 0  | FFFE | 9  | 0
			the last of the stock           | 0=dirt                | 17=dirt                      | 0  | FFFE | 17 | 0
			""")
	void pulse(String name, String pattern, String stock, int current, String skipped, int used, int next) {
		assertEquals(new Step(used, next),
				rule.pulse(slots(AssemblerRule.PLACES, pattern), slots(STOCK, stock), current, Integer.parseInt(skipped, 16)));
	}

	@ParameterizedTest(name = "channels {0}")
	@CsvSource(delimiter = '|', textBlock = """
			0000 | -1 | -1
			0001 | 0  | 4
			0022 | 1  | 3
			8022 | 1  | 3
			0004 | 2  | -1
			0024 | 2  | -1
			8000 | 15 | -1
			""")
	void lowestChannelPicksThePlace(String lit, int place, int used) {
		int picked = AssemblerRule.picked(Integer.parseInt(lit, 16));
		assertEquals(place, picked);
		if (picked != AssemblerRule.NONE) {
			List<Stack> pattern = slots(AssemblerRule.PLACES, "0=stone 1=dirt 5=sand");
			assertEquals(used, rule.find(pattern.get(picked), slots(STOCK, "0=sand 3=dirt 4=stone 7=dirt")));
		}
	}

	/** An item takes the mark off its place; no mark comes back by itself. */
	@Test
	void marksGoWhereThereIsAnItem() {
		assertEquals(0xFFDC, rule.marks(slots(AssemblerRule.PLACES, "0=stone 1=dirt 5=sand"), AssemblerRule.SKIPPED_AT_FIRST));
		assertEquals(0xFFDC, rule.marks(slots(AssemblerRule.PLACES, null), 0xFFDC));
	}
}
