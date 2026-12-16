package com.goodoldtimes.client.logisticspipes;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** The drawing the Logistics Pipes screens share: the grey panel, a text at a position and a text centred on one. */
final class LogisticsScreenDraw {
	private LogisticsScreenDraw() {
	}

	private static final int BLACK = 0xFF000000;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int LIGHT_GREY = 0xFFC6C6C6;
	private static final int DARK_GREY = 0xFF555555;

	/** The raised grey panel of the mod's screens that have no image, from {@code left}, {@code top} to {@code right}, {@code bottom}. */
	static void panel(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
		graphics.fill(left + 2, top, right - 3, top + 1, BLACK);
		graphics.fill(left + 3, bottom - 1, right - 2, bottom, BLACK);
		graphics.fill(left, top + 2, left + 1, bottom - 3, BLACK);
		graphics.fill(right - 1, top + 3, right, bottom - 2, BLACK);
		graphics.fill(left + 3, top + 3, right - 1, bottom - 1, DARK_GREY);
		graphics.fill(left + 1, top + 1, right - 3, bottom - 3, WHITE);
		graphics.fill(left + 3, top + 3, right - 3, bottom - 3, LIGHT_GREY);
		// The rounded corners, pixel by pixel.
		point(graphics, left + 1, top + 1, BLACK);
		point(graphics, left + 3, top + 3, WHITE);
		point(graphics, right - 3, top + 1, BLACK);
		point(graphics, right - 2, top + 2, BLACK);
		point(graphics, right - 3, top + 2, LIGHT_GREY);
		point(graphics, left + 1, bottom - 3, BLACK);
		point(graphics, left + 2, bottom - 2, BLACK);
		point(graphics, left + 2, bottom - 3, LIGHT_GREY);
		point(graphics, right - 2, bottom - 2, BLACK);
		point(graphics, right - 4, bottom - 4, DARK_GREY);
	}

	/** One pixel at screen position {@code x}, {@code y}. */
	private static void point(GuiGraphicsExtractor graphics, int x, int y, int colour) {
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
