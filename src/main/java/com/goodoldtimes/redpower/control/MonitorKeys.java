package com.goodoldtimes.redpower.control;

/**
 * Which byte the keys typed on the screen of the monitor send. The game tells of a press and, apart, of the character it
 * types; a press that sends a byte of its own sends no character, and a key that is held sends only once: the original
 * left the repetition of keys off here ({@code GuiDisplay.java:34-44}). No Minecraft class.
 */
public final class MonitorKeys {
	/** Nothing to send; any other answer is a byte, 0 to 255. */
	public static final int NOTHING = -1;

	private static final int BACKSPACE = 8;
	private static final int TAB = 9;
	private static final int ENTER = 13;
	private static final int DELETE = 127;
	/** What Ctrl leaves of a letter or of one of the brackets. */
	private static final int CONTROL_CODE = 0x1F;
	private static final int BYTE = 0xFF;

	/** The keys told apart by their place on the keyboard; for {@link #OTHER} what counts is the character. */
	public enum Key { ENTER, BACKSPACE, TAB, SPACE, OTHER }

	/** The press going on has nothing more to send. */
	private boolean done;

	/**
	 * A key went down.
	 *
	 * @param character the lower case character the key has in the layout, whatever is held with it
	 * @param control Ctrl is held, and not Alt: the two together type characters in some layouts
	 * @param repeat the key was down already
	 */
	public int pressed(Key key, int character, boolean control, boolean repeat) {
		int sent = repeat ? NOTHING : byteOf(key, character, control);
		done = repeat || sent != NOTHING;
		return sent;
	}

	private static int byteOf(Key key, int character, boolean control) {
		return switch (key) {
			case ENTER -> ENTER;
			case BACKSPACE -> control ? DELETE : BACKSPACE;
			case TAB -> TAB;
			case SPACE -> control ? ' ' : NOTHING;
			case OTHER -> control && (character >= 'a' && character <= 'z' || character >= '[' && character <= ']') ? character & CONTROL_CODE : NOTHING;
		};
	}

	/** A character was typed, one of two when an accent finds a letter it does not go on: its low byte, as in the original. The control characters are those of {@link #pressed}. */
	public int typed(int codepoint) {
		return done || Character.isISOControl(codepoint) ? NOTHING : codepoint & BYTE;
	}

	/** A key went up. */
	public void released() {
		done = false;
	}
}
