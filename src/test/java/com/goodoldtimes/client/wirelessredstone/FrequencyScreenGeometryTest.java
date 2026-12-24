package com.goodoldtimes.client.wirelessredstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.goodoldtimes.client.wirelessredstone.FrequencyScreenGeometry.Box;
import com.goodoldtimes.client.wirelessredstone.FrequencyScreenGeometry.Layout;
import com.goodoldtimes.client.wirelessredstone.FrequencyScreenGeometry.Step;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.FrequencyRule;

/** The frequency screen: each widget's place in both modes, the steps, the list of names and the slot. */
class FrequencyScreenGeometryTest {
	/** Each widget's corner in a 427 x 240 window (centre 213, 120) and in one of 854 x 480 (centre 427, 240), then its size. */
	@ParameterizedTest
	@CsvSource({
			"simple panel, 125, 37, 339, 157, 176, 166",
			"simple x, 282, 43, 496, 163, 14, 15",
			"simple +, 226, 70, 440, 190, 20, 20",
			"simple -, 180, 70, 394, 190, 20, 20",
			"simple +10, 248, 70, 462, 190, 20, 20",
			"simple -10, 158, 70, 372, 190, 20, 20",
			"simple +100, 270, 70, 484, 190, 26, 20",
			"simple -100, 130, 70, 344, 190, 26, 20",
			"simple +1000, 252, 92, 466, 212, 32, 20",
			"simple -1000, 143, 92, 357, 212, 32, 20",
			"simple mode, 186, 105, 400, 225, 54, 16",
			"advanced panel, 95, 14, 309, 134, 237, 190",
			"advanced x, 313, 19, 527, 139, 14, 15",
			"advanced +, 230, 35, 444, 155, 20, 20",
			"advanced -, 176, 35, 390, 155, 20, 20",
			"advanced +10, 253, 35, 467, 155, 20, 20",
			"advanced -10, 153, 35, 367, 155, 20, 20",
			"advanced +100, 275, 35, 489, 155, 26, 20",
			"advanced -100, 124, 35, 338, 155, 26, 20",
			"advanced +1000, 269, 57, 483, 177, 32, 20",
			"advanced -1000, 124, 57, 338, 177, 32, 20",
			"advanced mode, 276, 182, 490, 302, 50, 16",
			"set, 238, 60, 452, 180, 26, 20",
			"frequency field, 193, 61, 407, 181, 40, 18",
			"name field, 113, 100, 327, 220, 150, 16",
			"name button, 266, 98, 480, 218, 50, 20",
			"names, 113, 119, 327, 239, 150, 71",
			"lumar, 288, 135, 502, 255, 16, 16",
			"previous lumar, 277, 137, 491, 257, 12, 12",
			"next lumar, 303, 137, 517, 257, 12, 12",
			"pay, 266, 155, 480, 275, 61, 20",
			"value label, 164, 66, 378, 186, 0, 0",
			"name label, 148, 89, 362, 209, 0, 0",
			"spectrum label, 273, 122, 487, 242, 0, 0",
	})
	void eachWidgetIsWhereTheOriginalHadIt(String name, int smallX, int smallY, int largeX, int largeY, int width, int height) {
		Box box = boxes().get(name);
		assertEquals(new Box(smallX, smallY, width, height), box.in(427, 240), name);
		assertEquals(new Box(largeX, largeY, width, height), box.in(854, 480), name);
	}

	@Test
	void everyWidgetIsInsideItsPanel() {
		boxes().forEach((name, box) -> {
			Box panel = (name.startsWith("simple") ? FrequencyScreenGeometry.SIMPLE : FrequencyScreenGeometry.ADVANCED).panel();
			assertTrue(box.x() >= panel.x() && box.right() <= panel.right() && box.y() >= panel.y() && box.bottom() <= panel.bottom(), name);
		});
	}

	@Test
	void theTextsAreAtTheOriginalHeights() {
		assertEquals(List.of(-78, -67, -44), List.of(FrequencyScreenGeometry.SIMPLE.deviceY(), FrequencyScreenGeometry.FREQUENCY_LABEL_Y,
				FrequencyScreenGeometry.SIMPLE.valueY()));
		assertEquals(List.of(-100, -79), List.of(FrequencyScreenGeometry.ADVANCED.deviceY(), FrequencyScreenGeometry.ADVANCED.valueY()));
	}

	private static Map<String, Box> boxes() {
		Map<String, Box> boxes = new LinkedHashMap<>();
		Map.of("simple ", FrequencyScreenGeometry.SIMPLE, "advanced ", FrequencyScreenGeometry.ADVANCED).forEach((mode, layout) -> {
			boxes.put(mode + "panel", layout.panel());
			boxes.put(mode + "x", layout.close());
			boxes.put(mode + "mode", layout.mode());
			layout.steps().forEach(step -> boxes.put(mode + step.label(), step.box()));
		});
		boxes.put("set", FrequencyScreenGeometry.SET);
		boxes.put("frequency field", FrequencyScreenGeometry.FREQUENCY_FIELD);
		boxes.put("name field", FrequencyScreenGeometry.NAME_FIELD);
		boxes.put("name button", FrequencyScreenGeometry.NAME_BUTTON);
		boxes.put("names", FrequencyScreenGeometry.NAMES);
		boxes.put("lumar", FrequencyScreenGeometry.LUMAR);
		boxes.put("previous lumar", FrequencyScreenGeometry.PREVIOUS_LUMAR);
		boxes.put("next lumar", FrequencyScreenGeometry.NEXT_LUMAR);
		boxes.put("pay", FrequencyScreenGeometry.PAY);
		boxes.put("value label", FrequencyScreenGeometry.VALUE_LABEL);
		boxes.put("name label", FrequencyScreenGeometry.NAME_LABEL);
		boxes.put("spectrum label", FrequencyScreenGeometry.SPECTRUM_LABEL);
		return boxes;
	}

	/** In both modes each label steps by its number; over the top goes to 0, under the bottom to 5000. */
	@ParameterizedTest
	@CsvSource({
			"+, 1, 0, 1", "+, 1, 5000, 0", "-, -1, 5000, 4999", "-, -1, 0, 5000",
			"+10, 10, 4990, 5000", "+10, 10, 4991, 0", "-10, -10, 10, 0", "-10, -10, 9, 5000",
			"+100, 100, 1, 101", "+100, 100, 4901, 0", "-100, -100, 100, 0", "-100, -100, 99, 5000",
			"+1000, 1000, 4000, 5000", "+1000, 1000, 4001, 0", "-1000, -1000, 1000, 0", "-1000, -1000, 999, 5000",
	})
	void theStepsWrapAtBothEnds(String label, int change, int from, int to) {
		for (Layout layout : List.of(FrequencyScreenGeometry.SIMPLE, FrequencyScreenGeometry.ADVANCED)) {
			assertEquals(8, layout.steps().size());
			Step step = layout.steps().stream().filter(candidate -> candidate.label().equals(label)).findFirst().orElseThrow();
			assertEquals(change, step.change());
			assertEquals(to, step.from(from));
		}
	}

	@ParameterizedTest
	@CsvSource({"0, 0", "5000, 5000", "0042, 42", "5001, -1", "9999, -1", "'', -1", "-5, -1", "12a, -1", "00001, -1"})
	void onlyAFrequencyCanBeTyped(String text, int frequency) {
		assertEquals(frequency, FrequencyScreenGeometry.typedFrequency(text));
	}

	@Test
	void aFrequencyWithNoColourIsWhite() {
		assertEquals(0xFFFFFFFF, FrequencyScreenGeometry.argb(Ether.NO_COLOUR));
		for (FrequencyRule.Colour colour : FrequencyRule.Colour.values()) {
			assertEquals(colour.argb(), FrequencyScreenGeometry.argb(colour.ordinal()));
		}
	}

	@Test
	void theNameButtonSetsOnlyAFreeName() {
		List<String> names = List.of("door", "lamp");
		assertTrue(FrequencyScreenGeometry.canName(1, "Door", names));
		assertFalse(FrequencyScreenGeometry.canName(1, "door", names));
		assertFalse(FrequencyScreenGeometry.canName(1, "", names));
		assertFalse(FrequencyScreenGeometry.canName(0, "gate", names));
		assertTrue(FrequencyScreenGeometry.isItsName("door", "door"));
		assertFalse(FrequencyScreenGeometry.isItsName("door", "doo"));
		assertFalse(FrequencyScreenGeometry.isItsName("", ""));
	}

	@Test
	void theNamesThatStartWithWhatWasTypedComeFirst() {
		List<String> names = List.of("lamp", "Dock", "attic", "door");
		assertEquals(List.of("attic", "Dock", "door", "lamp"), FrequencyScreenGeometry.listed(names, "", ""));
		assertEquals(List.of("Dock", "door", "attic", "lamp"), FrequencyScreenGeometry.listed(names, "lamp", "DO"));
		assertEquals(List.of("attic", "Dock", "door"), FrequencyScreenGeometry.listed(names, "lamp", "lamp"), "its own name is left out");
	}

	@Test
	void theSlotGoesRoundTheLumarsHeld() {
		int[] slots = new int[FrequencyScreenGeometry.LUMARS];
		Arrays.fill(slots, -1);
		assertEquals(FrequencyScreenGeometry.REMOVER, FrequencyScreenGeometry.cycle(slots, FrequencyScreenGeometry.REMOVER, 1), "none held");
		slots[2] = 0;
		assertEquals(2, FrequencyScreenGeometry.cycle(slots, FrequencyScreenGeometry.REMOVER, 1));
		assertEquals(2, FrequencyScreenGeometry.cycle(slots, 2, 1), "the only one");
		slots[9] = 35;
		assertEquals(9, FrequencyScreenGeometry.cycle(slots, 2, 1));
		assertEquals(9, FrequencyScreenGeometry.cycle(slots, 2, -1));
		assertEquals(2, FrequencyScreenGeometry.cycle(slots, 9, 1));
	}

	@Test
	void theBarFillsTheListUntilARowIsHidden() {
		assertEquals(71, FrequencyScreenGeometry.barHeight(0));
		assertEquals(71, FrequencyScreenGeometry.barHeight(6));
		assertEquals(0, FrequencyScreenGeometry.maxScroll(6));
		assertEquals(1, FrequencyScreenGeometry.maxScroll(7));
		assertEquals(69, FrequencyScreenGeometry.barHeight(7));
		assertEquals(4, FrequencyScreenGeometry.barHeight(5000), "never shorter than a fifteenth");
	}

	@ParameterizedTest
	@CsvSource({"7", "20", "300", "5000"})
	void theBarGoesFromEndToEnd(int rows) {
		int max = FrequencyScreenGeometry.maxScroll(rows);
		int lowest = 71 - FrequencyScreenGeometry.barHeight(rows);
		assertEquals(0, FrequencyScreenGeometry.barTop(rows, 0));
		assertEquals(lowest, FrequencyScreenGeometry.barTop(rows, max));
		assertEquals(0, FrequencyScreenGeometry.scrollOfBar(rows, -5));
		assertEquals(max, FrequencyScreenGeometry.scrollOfBar(rows, lowest));
		assertEquals(max, FrequencyScreenGeometry.scrollOfBar(rows, 200));
	}

	@Test
	void aClickFindsTheRowUnderIt() {
		assertEquals(FrequencyScreenGeometry.NO_ROW, FrequencyScreenGeometry.rowAt(20, 0, 1.9));
		assertEquals(0, FrequencyScreenGeometry.rowAt(20, 0, 2));
		assertEquals(0, FrequencyScreenGeometry.rowAt(20, 0, 11.9));
		assertEquals(1, FrequencyScreenGeometry.rowAt(20, 0, 12));
		assertEquals(3, FrequencyScreenGeometry.rowAt(20, 25, 7));
		assertEquals(FrequencyScreenGeometry.NO_ROW, FrequencyScreenGeometry.rowAt(2, 0, 22));
	}

	@Test
	void theRowSelectedIsScrolledIntoView() {
		assertEquals(0, FrequencyScreenGeometry.scrollTo(20, 0, 5), "already whole");
		assertEquals(1, FrequencyScreenGeometry.scrollTo(20, 0, 6));
		assertEquals(131, FrequencyScreenGeometry.scrollTo(20, 0, 19));
		assertEquals(30, FrequencyScreenGeometry.scrollTo(20, 100, 3));
	}
}
