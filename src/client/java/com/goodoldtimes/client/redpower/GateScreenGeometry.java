package com.goodoldtimes.client.redpower;

import java.util.List;
import java.util.Locale;

import com.goodoldtimes.redpower.logic.GateSettings;

/**
 * Where the screen of a logic gate has its texts and buttons and what each button adds, free of any game class so plain
 * tests can check it. The positions are those of the 1.2.5 screens, relative to the panel
 * ({@code eloraam/logic/GuiTimer.java:12-30, 57-62}; {@code eloraam/logic/GuiCounter.java:22-51, 65-72}).
 */
final class GateScreenGeometry {
	static final int WIDTH = 228;
	/** The texts are centred on this column. */
	static final int CENTRE_X = WIDTH / 2;

	private static final int BUTTONS = 6;
	private static final int BUTTON_HEIGHT = 20;
	/** Room left of the first button, and right of the last. */
	private static final int MARGIN = 10;
	private static final int BUTTONS_WIDTH = WIDTH - 2 * MARGIN;
	private static final double TICKS_PER_SECOND = 20.0;

	/** The screen of a gate with an interval, and the counter's. */
	static final Layout INTERVAL = new Layout(82, List.of(new Row(10, 50)),
			List.of(new Step(-200, "-10s"), new Step(-20, "-1s"), new Step(-1, "-50ms"), new Step(1, "+50ms"), new Step(20, "+1s"), new Step(200, "+10s")));
	static final Layout COUNTER = new Layout(117, List.of(new Row(10, 20), new Row(45, 55), new Row(80, 90)),
			List.of(new Step(-25, "-25"), new Step(-5, "-5"), new Step(-1, "-1"), new Step(1, "+1"), new Step(5, "+5"), new Step(25, "+25")));

	/** The tops of the text and of the buttons of one value. */
	record Row(int textY, int buttonsY) {
	}

	/** What a button adds to its value, in ticks or in counts, and what is written on it. */
	record Step(int amount, String label) {
	}

	/** A place in the panel. */
	record Box(int x, int y, int width, int height) {
	}

	/** One of the two screens: a row for each value of the gate, in their order, and the steps every row has. */
	record Layout(int height, List<Row> rows, List<Step> steps) {
		/** The button of {@code step} (by its place in {@link #steps}) in {@code row}. */
		Box button(int row, int step) {
			return new Box(MARGIN + BUTTONS_WIDTH * step / BUTTONS, rows.get(row).buttonsY(), BUTTONS_WIDTH / BUTTONS, BUTTON_HEIGHT);
		}
	}

	private GateScreenGeometry() {
	}

	/** The screen of a gate with this many values, one that {@link GateSettings#hasScreen}. */
	static Layout layout(int values) {
		return values == GateSettings.COUNTER_VALUES ? COUNTER : INTERVAL;
	}

	/** Where the panel starts in a window of {@code window} pixels, along one axis. */
	static int start(int window, int panel) {
		return (window - panel) / 2;
	}

	/** An interval in seconds, with three decimals. */
	static String seconds(int ticks, Locale locale) {
		return String.format(locale, "%.3f", ticks / TICKS_PER_SECOND);
	}
}
