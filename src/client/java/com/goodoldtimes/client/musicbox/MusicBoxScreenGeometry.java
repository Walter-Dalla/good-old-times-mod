package com.goodoldtimes.client.musicbox;

/**
 * Where the music box screen draws, free of any game class so plain tests can check it. The values
 * are those of the 1.2.5 screen ({@code docs/modpack/musicbox.md} § Tela): the half of the screen
 * is taken first, with integer division, then the offset is added.
 */
final class MusicBoxScreenGeometry {
	/** Size of the {@code <} and {@code >} buttons. */
	static final int BUTTON_WIDTH = 25;
	static final int BUTTON_HEIGHT = 20;
	/** Colour of the song's name, opaque light grey. */
	static final int NAME_COLOUR = 0xFFE0E0E0;

	private MusicBoxScreenGeometry() {
	}

	/** Left edge of the {@code <} button. */
	static int previousX(int width) {
		return width / 2 - 50;
	}

	/** Left edge of the {@code >} button. */
	static int nextX(int width) {
		return width / 2 + 25;
	}

	/** Top edge of both buttons. */
	static int buttonY(int height) {
		return height / 2 - 10;
	}

	/** Centre of the song's name. */
	static int nameX(int width) {
		return width / 2;
	}

	/** Top of the song's name, above the buttons. */
	static int nameY(int height) {
		return height / 2 - 20;
	}
}
