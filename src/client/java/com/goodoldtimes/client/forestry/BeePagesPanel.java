package com.goodoldtimes.client.forestry;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.BeePages;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** What a screen over {@link BeePages} draws, at the original's places on its sheet: the two page buttons, the page and what was bred. */
final class BeePagesPanel {
	static final int WIDTH = 196;
	static final int HEIGHT = 202;
	private static final Identifier SHEET = GoodOldTimes.id("textures/gui/container/forestry_factory/apiarist_chest.png");
	private static final String LANG = "gui.good-old-times.bee_pages.";
	private static final int PAGE_X = 120;
	private static final int PAGE_Y = 10;
	private static final int COUNTS_X = 10;
	private static final int COUNTS_Y = 12;
	private static final int COUNTS_LINE = 16;
	static final int WHITE = 0xFFFFFFFF;

	private BeePagesPanel() {
	}

	/** Adds the two buttons to a screen whose panel starts at {@code (left, top)}; {@code press} gets the menu button of a click. */
	static void addButtons(int left, int top, Consumer<Button> add, IntConsumer press) {
		add.accept(button("<", left, top, ApiaristChestGeometry.PREVIOUS, BeePages.BUTTON_PREVIOUS, press));
		add.accept(button(">", left, top, ApiaristChestGeometry.NEXT, BeePages.BUTTON_NEXT, press));
	}

	private static Button button(String sign, int left, int top, ApiaristChestGeometry.Rect place, int menuButton, IntConsumer press) {
		return Button.builder(Component.literal(sign), button -> press.accept(menuButton))
				.bounds(left + place.x(), top + place.y(), place.width(), place.height()).build();
	}

	static void drawSheet(GuiGraphicsExtractor graphics, int left, int top) {
		graphics.blit(GuiPipeline.TEXTURED, SHEET, left, top, 0.0F, 0.0F, WIDTH, HEIGHT, PeatEngineScreen.TEXTURE_SIZE, PeatEngineScreen.TEXTURE_SIZE);
	}

	/** A square of 16 pixels of the sheet, in the coordinates of the panel. */
	static void drawMark(GuiGraphicsExtractor graphics, ApiaristChestGeometry.Point mark, int x, int y) {
		graphics.blit(GuiPipeline.TEXTURED, SHEET, x, y, mark.x(), mark.y(), 16, 16, PeatEngineScreen.TEXTURE_SIZE, PeatEngineScreen.TEXTURE_SIZE);
	}

	/** The page, in the coordinates of the panel. */
	static void drawPage(GuiGraphicsExtractor graphics, Font font, BeePages pages) {
		graphics.text(font, Component.translatable(LANG + "page", pages.page() + 1, BeePages.PAGES), PAGE_X, PAGE_Y, PeatEngineScreen.LABEL_COLOUR, false);
	}

	/** The four lines of what was bred, in the coordinates of the panel. */
	static void drawCounts(GuiGraphicsExtractor graphics, Font font, BeePages pages) {
		Component[] lines = {
				Component.translatable(LANG + "species", pages.speciesSeen(), BeePages.SPECIES_TOTAL),
				Component.translatable(LANG + "queens", pages.queens()),
				Component.translatable(LANG + "princesses", pages.princesses()),
				Component.translatable(LANG + "drones", pages.drones())};
		for (int line = 0; line < lines.length; line++) {
			graphics.text(font, lines[line], COUNTS_X, COUNTS_Y + line * COUNTS_LINE, WHITE, false);
		}
	}
}
