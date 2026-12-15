package com.goodoldtimes.client.logisticspipes;

import java.util.EnumMap;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.logisticspipes.ExtractorMenu;
import com.goodoldtimes.logisticspipes.logic.SneakySide;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The side an extractor module takes through (160 × 200): the three faces of the inventory in a
 * column, and the default one alone on the left. The button of the side chosen is marked.
 */
public class ExtractorScreen extends AbstractContainerScreen<ExtractorMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/logistics_extractor.png");
	/** This image is one pixel smaller than most of the other backgrounds. */
	private static final int TEXTURE_SIZE = 255;
	private static final int WIDTH = 160;
	private static final int HEIGHT = 200;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF404040;
	private static final int TITLE_Y = 10;
	private static final int BUTTON_SIZE = 20;
	/** From the top of a button to its label. */
	private static final int LABEL_DOWN = 7;
	private static final Component CHOSEN = Component.literal("[X]");
	private static final Component NOT_CHOSEN = Component.literal("[ ]");

	/** Where the button of a side is, and its label. */
	private enum Place {
		TOP(SneakySide.TOP, 73, 23, 100, "top"),
		SIDE(SneakySide.SIDE, 73, 43, 100, "side"),
		BOTTOM(SneakySide.BOTTOM, 73, 63, 100, "bottom"),
		DEFAULT(SneakySide.DEFAULT, 10, 43, 35, "default");

		private final SneakySide side;
		private final int x;
		private final int y;
		private final int labelX;
		private final Component label;

		Place(SneakySide side, int x, int y, int labelX, String key) {
			this.side = side;
			this.x = x;
			this.y = y;
			this.labelX = labelX;
			this.label = Component.translatable("container.good-old-times.logistics.extractor." + key);
		}
	}

	private final Map<Place, Button> buttons = new EnumMap<>(Place.class);

	public ExtractorScreen(ExtractorMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	protected void init() {
		super.init();
		for (Place place : Place.values()) {
			buttons.put(place, addRenderableWidget(Button.builder(mark(place), button -> choose(place.side))
					.bounds(leftPos + place.x, topPos + place.y, BUTTON_SIZE, BUTTON_SIZE).build()));
		}
	}

	private Component mark(Place place) {
		return menu.side() == place.side ? CHOSEN : NOT_CHOSEN;
	}

	private void choose(SneakySide side) {
		if (minecraft != null && minecraft.gameMode != null) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, side.ordinal());
		}
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		buttons.forEach((place, button) -> button.setMessage(mark(place)));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, (WIDTH - font.width(title)) / 2, TITLE_Y, LABEL_COLOUR, false);
		for (Place place : Place.values()) {
			graphics.text(font, place.label, place.labelX, place.y + LABEL_DOWN, LABEL_COLOUR, false);
		}
	}
}
