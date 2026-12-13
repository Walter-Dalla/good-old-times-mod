package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.RefineryMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the refinery's setup (176 × 208), as the 1.2.5 one: the two filters and, between
 * them, what they make, arrows pointing from each filter to the result, over the player's
 * inventory. The three ghost slots are the menu's: a click on a filter goes to the server as an
 * ordinary slot click, and the screen draws whatever the server put in the slots.
 * <p>
 * The panel is {@code gui/container/refinery.png}, drawn by
 * {@code tools/textures/buildcraft_factory.py} around the slot positions of
 * {@link RefineryMenu}: change them together.
 */
public class RefineryScreen extends AbstractContainerScreen<RefineryMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/refinery.png");
	private static final int TEXTURE_SIZE = 256;
	static final int WIDTH = 176;
	static final int HEIGHT = 208;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	static final int TITLE_X = 28;
	static final int TITLE_Y = 6;
	/** The arrows sit on the row of the ghost slots, from the first filter and from the second. */
	private static final String ARROW_RIGHT = "->";
	private static final String ARROW_LEFT = "<-";
	static final int ARROW_RIGHT_X = 63;
	static final int ARROW_LEFT_X = 106;
	static final int ARROW_Y = RefineryMenu.GHOST_Y + 5;
	static final int INVENTORY_LABEL_X = 8;
	static final int INVENTORY_LABEL_Y = HEIGHT - 96 + 2;

	public RefineryScreen(RefineryMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, TITLE_X, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, ARROW_RIGHT, ARROW_RIGHT_X, ARROW_Y, LABEL_COLOUR, false);
		graphics.text(font, ARROW_LEFT, ARROW_LEFT_X, ARROW_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, INVENTORY_LABEL_X, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
