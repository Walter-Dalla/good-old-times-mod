package com.goodoldtimes.client.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.ReactorMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The reactor's screen (176 × 222): the grid of the size it opened with, centred, over the player
 * inventory; the reactor's name on top and the inventory label, nothing else, as in 1.2.5. The
 * sheet of each size is {@code gui/container/nuclear_reactor_<size>.png}, the original's own
 * ({@code tools/tables/sprites/guia.json}); its grid sits where {@link ReactorMenu} puts the slots.
 */
public class ReactorScreen extends AbstractContainerScreen<ReactorMenu> {
	private static final int TEXTURE_SIZE = 256;
	private static final int WIDTH = 176;
	private static final int HEIGHT = 222;
	/** Dark grey of the labels, opaque. */
	private static final int LABEL_COLOUR = 0xFF000000 | 4210752;
	private static final int INVENTORY_LABEL_Y = HEIGHT - 96 + 2;

	private final Identifier background;

	public ReactorScreen(ReactorMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.background = GoodOldTimes.id("textures/gui/container/nuclear_reactor_" + menu.layoutSize() + ".png");
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, TEXTURE_SIZE, TEXTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, (imageWidth - font.width(title)) / 2, 6, LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, 8, INVENTORY_LABEL_Y, LABEL_COLOUR, false);
	}
}
