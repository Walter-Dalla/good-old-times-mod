package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.rule.CheckpointRule.Option;
import com.goodoldtimes.portalgun.rule.PlateRule;
import com.goodoldtimes.portalgun.rule.SpawnerRule;

/**
 * Where the texts and the buttons of the three {@link DeviceScreen}s are, as in the 1.2.5 screens, for
 * a screen {@code width} by {@code height}. Every text is centred on {@link #centre}. No game class.
 */
public final class DeviceScreenGeometry {
	/** A button's rectangle. */
	public record Rect(int x, int y, int width, int height) {
	}

	/** The titles. */
	public static final int TITLE_COLOUR = 0xFFE0E0E0;
	/** The other texts. */
	public static final int TEXT_COLOUR = 0xFFFFFFFF;

	/** From a 20 x 20 button's corner to the corner of the item drawn on it. */
	public static final int ITEM_INSET = 2;

	private static final int BUTTON_HEIGHT = 20;
	/** Side of a small button, and from one to the next. */
	private static final int SMALL = 20;
	private static final int STEP = 24;
	private static final int SPAWNER_COLUMNS = 4;

	private DeviceScreenGeometry() {
	}

	public static int centre(int width) {
		return width / 2;
	}

	/** The button that closes the plate's and the checkpoint's screens. */
	public static Rect done(int width, int height) {
		return centred(200, 130, width, height);
	}

	public static int spawnerQuestionY(int height) {
		return height / 4;
	}

	/** Yes or No, under the question. */
	public static Rect spawnerOption(int width, int height) {
		return centred(50, 15, width, height);
	}

	public static int spawnerPickY(int height) {
		return height / 4 + 60;
	}

	/**
	 * A button that picks a portal: four columns, the blue row over the orange one.
	 *
	 * @param index the button of {@link SpawnerRule#choice}
	 */
	public static Rect spawnerButton(int index, int width, int height) {
		return new Rect(width / 2 - 45 + index % SPAWNER_COLUMNS * STEP, height / 4 + 76 + index / SPAWNER_COLUMNS * STEP, SMALL, SMALL);
	}

	public static int plateTitleY(int height) {
		return height / 4 - 35;
	}

	/** The text over the row of one axis. */
	public static int plateAxisY(boolean horizontalAxis, int height) {
		return height / 4 + (horizontalAxis ? -5 : 35);
	}

	/** The button of one strength, 0 … {@link PlateRule#MAX}, in the row of its axis. */
	public static Rect plateButton(boolean horizontalAxis, int strength, int width, int height) {
		return new Rect(width / 2 - 69 + strength * STEP, height / 4 + (horizontalAxis ? 5 : 45), SMALL, SMALL);
	}

	/** What a strength's button shows; a dash for the one a plate of {@code set} is not offered. */
	public static String plateLabel(int set, boolean horizontalAxis, int strength) {
		return PlateRule.allowsStrength(set, horizontalAxis, strength) ? Integer.toString(strength) : "-";
	}

	/** Whether a strength's button can be clicked: it is offered and is not the {@code current} one. */
	public static boolean plateActive(int set, boolean horizontalAxis, int strength, int current) {
		return strength != current && PlateRule.allowsStrength(set, horizontalAxis, strength);
	}

	public static Rect plateRedstone(int width, int height) {
		return centred(150, 85, width, height);
	}

	public static int checkpointTitleY(int height) {
		return height / 4 - 45;
	}

	public static Rect checkpointButton(Option option, int width, int height) {
		return switch (option) {
			case ENABLED -> centred(160, -32, width, height);
			case RESTORE -> centred(130, -8, width, height);
			case PORTALS -> centred(130, 16, width, height);
			case DEVICES -> centred(130, 40, width, height);
			case MESSAGE -> centred(130, 64, width, height);
			case TRIGGER -> centred(160, 97, width, height);
		};
	}

	/** Whether an option can be clicked: while the checkpoint is off, only that one and the trigger. */
	public static boolean checkpointActive(Option option, boolean enabled) {
		return enabled || option == Option.ENABLED || option == Option.TRIGGER;
	}

	/** A button in the middle, {@code y} under a quarter of the height. */
	private static Rect centred(int buttonWidth, int y, int width, int height) {
		return new Rect(width / 2 - buttonWidth / 2, height / 4 + y, buttonWidth, BUTTON_HEIGHT);
	}
}
