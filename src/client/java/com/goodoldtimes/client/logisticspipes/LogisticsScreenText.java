package com.goodoldtimes.client.logisticspipes;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** The drawing the two Logistics Pipes screens share: a single pixel, a text at a position and a text centred on one. */
final class LogisticsScreenText {
	private LogisticsScreenText() {
	}

	/** One pixel at screen position {@code x}, {@code y}. */
	static void point(GuiGraphicsExtractor graphics, int x, int y, int colour) {
		graphics.fill(x, y, x + 1, y + 1, colour);
	}

	/** The text with its left edge at {@code x} and its top at {@code y} (screen position), no shadow. */
	static void label(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int colour) {
		graphics.text(font, text, x, y, colour, false);
	}

	/** The text centred on {@code x}, its top at {@code y} (screen position), no shadow. */
	static void centred(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int colour) {
		label(graphics, font, text, x - font.width(text) / 2, y, colour);
	}
}
