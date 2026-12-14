package com.goodoldtimes.client.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.PeatEngineMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the peat-fired engine (176 x 166): the sheet {@code gui/container/peat_fired_engine},
 * and while the engine burns, the flame over the fuel slot, as tall as the burn time left of the
 * item burning (12 rows at most, the last two always drawn).
 */
public class PeatEngineScreen extends AbstractContainerScreen<PeatEngineMenu> {
	/** Side of the sheet. */
	static final int TEXTURE_SIZE = 256;
	static final int WIDTH = 176;
	static final int HEIGHT = 166;
	/** Dark grey of the labels, opaque. */
	static final int LABEL_COLOUR = 0xFF404040;
	static final int LABEL_X = 8;
	static final int TITLE_Y = 6;
	/** The inventory label, 94 pixels above the bottom of the panel. */
	static final int INVENTORY_LABEL_Y = HEIGHT - 94;
	/** Rows of the flame that follow the burn time; two more are always drawn under them. */
	static final int FLAME_ROWS = 12;
	static final int FLAME_WIDTH = 14;
	/** The flame on the sheet: its column, and the row where its burn-time part starts. */
	static final int FLAME_U = 176;
	private static final int TITLE_X = 48;
	private static final int FLAME_X = 45;
	private static final int FLAME_Y = 27;
	private static final int FLAME_V = 0;
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/peat_fired_engine.png");

	public PeatEngineScreen(PeatEngineMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	/** {@code size} x value / full, rounded down; 0 with no full mark. */
	static int scaled(int value, int full, int size) {
		if (full == 0) {
			return 0;
		}
		return (int) ((long) value * size / full);
	}

	/**
	 * The flame of a screen drawn on {@code background}: with burn time left, the rows of the burn
	 * time scaled to 12 plus two, the bottom of the sprite at {@code (u, v + 14)} placed at
	 * {@code (x, y + 14)} of the panel.
	 */
	static void flame(GuiGraphicsExtractor graphics, Identifier background, int x, int y, int v, int burnTime, int totalBurnTime) {
		if (burnTime <= 0) {
			return;
		}
		int rows = scaled(burnTime, totalBurnTime, FLAME_ROWS);
		graphics.blit(GuiPipeline.TEXTURED, background, x, y + FLAME_ROWS - rows, FLAME_U, v + FLAME_ROWS - rows, FLAME_WIDTH, rows + 2,
				TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
		flame(graphics, BACKGROUND, leftPos + FLAME_X, topPos + FLAME_Y, FLAME_V, menu.burnTime(), menu.totalBurnTime());
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, TITLE_X, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, LABEL_X, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
