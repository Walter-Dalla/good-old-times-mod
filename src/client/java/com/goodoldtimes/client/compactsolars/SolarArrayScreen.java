package com.goodoldtimes.client.compactsolars;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.compactsolars.SolarArrayMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of a solar array (176 × 166) on the IC2 solar panel's background: the slot, and the
 * sun mark at (80, 45) while the sun was seen at the last look. The lit mark is the panel's own,
 * the 14 × 14 sprite at (176, 0) of the same sheet, as {@code GeneratorScreen} draws it.
 */
public class SolarArrayScreen extends AbstractContainerScreen<SolarArrayMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/ic2_solar_panel.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	private static final int TITLE_X = 8;
	private static final int TITLE_Y = 6;
	private static final int INVENTORY_LABEL_X = 8;
	private static final int INVENTORY_LABEL_Y = HEIGHT - 96 + 2;
	private static final int SUN_X = 80;
	private static final int SUN_Y = 45;
	private static final int SUN_SIZE = 14;
	private static final int SUN_U = 176;
	private static final int SUN_V = 0;

	public SolarArrayScreen(SolarArrayMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		if (menu.sun()) {
			graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + SUN_X, topPos + SUN_Y, SUN_U, SUN_V, SUN_SIZE, SUN_SIZE,
					TEXTURE_SIZE, TEXTURE_SIZE);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, TITLE_X, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, INVENTORY_LABEL_X, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
