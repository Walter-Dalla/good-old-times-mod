package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.logisticspipes.SatelliteMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The number of a satellite pipe (116 × 70) between the buttons that change it. */
public class SatelliteScreen extends AbstractContainerScreen<SatelliteMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/logistics_satellite.png");
	/** This image is one pixel smaller than the other backgrounds. */
	private static final int TEXTURE_SIZE = 255;
	private static final int WIDTH = 116;
	private static final int HEIGHT = 70;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF404040;
	private static final int TITLE_Y = 10;
	private static final int ID_Y = 31;
	private static final int BUTTON_Y = 25;
	private static final int BUTTON_WIDTH = 30;
	private static final int BUTTON_HEIGHT = 20;
	private static final int PREVIOUS_X = 8;
	private static final int NEXT_X = 78;

	public SatelliteScreen(SatelliteMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	protected void init() {
		super.init();
		addStep("-", PREVIOUS_X, SatelliteMenu.BUTTON_PREVIOUS);
		addStep("+", NEXT_X, SatelliteMenu.BUTTON_NEXT);
	}

	private void addStep(String sign, int x, int menuButton) {
		addRenderableWidget(Button.builder(Component.literal(sign), button -> press(menuButton))
				.bounds(leftPos + x, topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
	}

	private void press(int menuButton) {
		if (minecraft != null && minecraft.gameMode != null) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, menuButton);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		centred(graphics, title, TITLE_Y);
		centred(graphics, Component.literal(Integer.toString(menu.satelliteId())), ID_Y);
	}

	private void centred(GuiGraphicsExtractor graphics, Component text, int y) {
		graphics.text(font, text, (WIDTH - font.width(text)) / 2, y, LABEL_COLOUR, false);
	}
}
