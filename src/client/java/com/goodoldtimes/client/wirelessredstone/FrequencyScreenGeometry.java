package com.goodoldtimes.client.wirelessredstone;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.FrequencyRule;

/**
 * Where the frequency screen draws and what its numbers and lists do, free of any game class so plain
 * tests can check it. The places are those of the 1.2.5 screen ({@code docs/modpack/wireless-redstone.md}
 * § Tela da frequência), from the centre of the window: half of the window is taken first, with
 * integer division, then the offset is added.
 */
final class FrequencyScreenGeometry {
	/** A rectangle; the constants below are from the centre of the window, {@link #in} puts one in a window. */
	record Box(int x, int y, int width, int height) {
		Box in(int windowWidth, int windowHeight) {
			return new Box(windowWidth / 2 + x, windowHeight / 2 + y, width, height);
		}

		int right() {
			return x + width;
		}

		int bottom() {
			return y + height;
		}
	}

	/** A button that adds {@code change} to the frequency. */
	record Step(int change, Box box) {
		String label() {
			// the buttons of one step carry only the sign
			return Math.abs(change) == 1 ? change > 0 ? "+" : "-" : (change > 0 ? "+" : "") + change;
		}

		int from(int frequency) {
			return FrequencyRule.step(frequency, change);
		}
	}

	/** What the two modes have in common, each at its own place; the text heights are from the centre. */
	record Layout(Box panel, Box close, Box mode, List<Step> steps, int deviceY, int valueY) {
	}

	static final Layout SIMPLE = new Layout(new Box(-88, -83, 176, 166), new Box(69, -77, 14, 15), new Box(-27, -15, 54, 16),
			steps(-50, new int[] {13, 35, 57}, new int[] {-33, -55, -83}, -28, 39, -70), -78, -44);
	static final Layout ADVANCED = new Layout(new Box(-118, -106, 237, 190), new Box(100, -101, 14, 15), new Box(63, 62, 50, 16),
			steps(-85, new int[] {17, 40, 62}, new int[] {-37, -60, -89}, -63, 56, -89), -100, -79);

	/** The word "Frequency" of the simple mode, centred. */
	static final int FREQUENCY_LABEL_Y = -67;

	static final Box SET = new Box(25, -60, 26, 20);
	static final Box FREQUENCY_FIELD = new Box(-20, -59, 40, 18);
	static final Box NAME_FIELD = new Box(-100, -20, 150, 16);
	/** "Set Name" and "Remove", one or the other. */
	static final Box NAME_BUTTON = new Box(53, -22, 50, 20);
	static final Box NAMES = new Box(-100, -1, 150, 71);
	/** The item of the slot; its frame goes one pixel around. */
	static final Box LUMAR = new Box(75, 15, 16, 16);
	static final Box PREVIOUS_LUMAR = new Box(64, 17, 12, 12);
	static final Box NEXT_LUMAR = new Box(90, 17, 12, 12);
	static final Box PAY = new Box(53, 35, 61, 20);
	/** The labels of the advanced mode: only the corner counts. */
	static final Box VALUE_LABEL = new Box(-49, -54, 0, 0);
	static final Box NAME_LABEL = new Box(-65, -31, 0, 0);
	static final Box SPECTRUM_LABEL = new Box(60, 2, 0, 0);

	/** Digits of a frequency. */
	static final int FREQUENCY_DIGITS = 4;

	/** Kinds of lumar the slot goes through: the colours by number, then the one that takes the colour away. */
	static final int LUMARS = Ether.COLOURS + 1;
	static final int REMOVER = Ether.COLOURS;

	static final int ROW_HEIGHT = 10;
	static final int BAR_WIDTH = 5;
	static final int ROWS_X = 3;
	static final int ROWS_Y = 2;
	static final int NO_ROW = -1;
	/** Height of the rows that show at a time. */
	private static final int VIEW = NAMES.height() - ROWS_Y;
	private static final int SMALLEST_BAR = NAMES.height() / 15;

	private static final int WHITE = 0xFFFFFFFF;

	private FrequencyScreenGeometry() {
	}

	/** One, ten and a hundred in the first row, a thousand in the second: 1 and 10 are 20 wide, 100 is 26 and 1000 is 32. */
	private static List<Step> steps(int y, int[] upX, int[] downX, int thousandY, int thousandUpX, int thousandDownX) {
		List<Step> steps = new ArrayList<>();
		for (int i = 0; i < upX.length; i++) {
			int width = i == 2 ? 26 : 20;
			steps.add(new Step(FrequencyRule.STEPS.get(i), new Box(upX[i], y, width, 20)));
			steps.add(new Step(-FrequencyRule.STEPS.get(i), new Box(downX[i], y, width, 20)));
		}
		steps.add(new Step(FrequencyRule.STEPS.get(3), new Box(thousandUpX, thousandY, 32, 20)));
		steps.add(new Step(-FrequencyRule.STEPS.get(3), new Box(thousandDownX, thousandY, 32, 20)));
		return List.copyOf(steps);
	}

	/** The frequency typed, or {@link Ether#NOT_FOUND} when the text is not one a device can be set to. */
	static int typedFrequency(String text) {
		if (text.isEmpty() || text.length() > FREQUENCY_DIGITS || !text.chars().allMatch(c -> c >= '0' && c <= '9')) {
			return Ether.NOT_FOUND;
		}
		int frequency = Integer.parseInt(text);
		return FrequencyRule.isSettable(frequency) ? frequency : Ether.NOT_FOUND;
	}

	/** The colour the frequency is written in: white when it has none. */
	static int argb(int colour) {
		return colour == Ether.NO_COLOUR ? WHITE : FrequencyRule.Colour.values()[colour].argb();
	}

	/** Whether the name typed is the one the frequency has: the button then removes it, instead of setting it. */
	static boolean isItsName(String name, String typed) {
		return !name.isEmpty() && name.equals(typed);
	}

	/** Whether the name typed can be given to the frequency. */
	static boolean canName(int frequency, String typed, Collection<String> names) {
		return Ether.isFrequency(frequency) && !typed.isEmpty() && !names.contains(typed);
	}

	/** Whether the name starts with what was typed, whatever the case. */
	static boolean startsWith(String name, String typed) {
		return name.regionMatches(true, 0, typed, 0, typed.length());
	}

	/**
	 * The names in the order listed: those that start with what was typed, then the others, each group in
	 * alphabetical order. While the frequency's own name is in the field, that name is left out and the
	 * others are only sorted.
	 */
	static List<String> listed(Collection<String> names, String name, String typed) {
		boolean own = isItsName(name, typed);
		return names.stream().filter(other -> !own || !other.equals(name))
				.sorted(Comparator.comparing((String other) -> !own && !startsWith(other, typed)).thenComparing(String.CASE_INSENSITIVE_ORDER)
						.thenComparing(Comparator.naturalOrder()))
				.toList();
	}

	/**
	 * The next kind of lumar the player has, going round.
	 *
	 * @param slots     per kind, the slot that holds it, or a negative number
	 * @param direction 1 or -1
	 * @return {@code from} when there is no other
	 */
	static int cycle(int[] slots, int from, int direction) {
		for (int i = 1; i < slots.length; i++) {
			int kind = Math.floorMod(from + i * direction, slots.length);
			if (slots[kind] >= 0) {
				return kind;
			}
		}
		return from;
	}

	/** How far the list goes down, in pixels. */
	static int maxScroll(int rows) {
		return Math.max(0, rows * ROW_HEIGHT - VIEW);
	}

	static int clampScroll(int rows, int scroll) {
		return Math.clamp(scroll, 0, maxScroll(rows));
	}

	/** Height of the bar; the whole list when every row shows. */
	static int barHeight(int rows) {
		return maxScroll(rows) == 0 ? NAMES.height() : Math.max(SMALLEST_BAR, NAMES.height() * VIEW / (rows * ROW_HEIGHT));
	}

	/** Top of the bar, from the top of the list. */
	static int barTop(int rows, int scroll) {
		int max = maxScroll(rows);
		return max == 0 ? 0 : Math.round((float) (NAMES.height() - barHeight(rows)) * scroll / max);
	}

	/** The scroll that puts the top of the bar at {@code top}, or as near as it goes. */
	static int scrollOfBar(int rows, int top) {
		int max = maxScroll(rows);
		return max == 0 ? 0 : clampScroll(rows, Math.round((float) top * max / (NAMES.height() - barHeight(rows))));
	}

	/** The row at {@code y}, from the top of the list, or {@link #NO_ROW}. */
	static int rowAt(int rows, int scroll, double y) {
		int row = (int) Math.floor((y - ROWS_Y + scroll) / ROW_HEIGHT);
		return y >= ROWS_Y && row < rows ? row : NO_ROW;
	}

	/** The scroll that shows the whole row, moving as little as it can. */
	static int scrollTo(int rows, int scroll, int row) {
		int top = row * ROW_HEIGHT;
		return clampScroll(rows, Math.clamp(scroll, top + ROW_HEIGHT - VIEW, top));
	}
}
