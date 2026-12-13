package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.DiamondPipeMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the diamond pipe's filter (175 × 225): six coloured rows of nine ghost slots over
 * the player's inventory. The slots and their click rule are the menu's; the screen only draws
 * the panel and the labels.
 * <p>
 * The panel is {@code gui/container/diamond_transport_pipe.png}, drawn by
 * {@code tools/textures/buildcraft_transport.py} with the slot positions of {@link DiamondPipeMenu}:
 * change the three together.
 */
public class DiamondPipeScreen extends AbstractContainerScreen<DiamondPipeMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/container/diamond_transport_pipe.png");
	private static final int TEXTURE_SIZE = 256;
	static final int WIDTH = 175;
	static final int HEIGHT = 225;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	private static final int LABEL_X = 8;
	private static final int TITLE_Y = 6;
	/** The inventory label sits 97 pixels above the panel's bottom. */
	static final int INVENTORY_LABEL_Y = HEIGHT - 97;

	public DiamondPipeScreen(DiamondPipeMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, LABEL_X, TITLE_Y, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, LABEL_X, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
