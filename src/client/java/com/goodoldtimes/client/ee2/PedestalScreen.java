package com.goodoldtimes.client.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.pedestal.PedestalMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The pedestal's screen: the picture, the two labels and the slots. */
public class PedestalScreen extends AbstractContainerScreen<PedestalMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/ee2/pedestal.png");

	public PedestalScreen(PedestalMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, PedestalGeometry.SCREEN_WIDTH, PedestalGeometry.SCREEN_HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight,
				PedestalGeometry.PICTURE_SIZE, PedestalGeometry.PICTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, PedestalGeometry.TITLE_X, PedestalGeometry.TITLE_Y, PedestalGeometry.LABEL_COLOUR, false);
		graphics.text(font, playerInventoryTitle, PedestalGeometry.INVENTORY_LABEL_X, PedestalGeometry.INVENTORY_LABEL_Y,
				PedestalGeometry.LABEL_COLOUR, false);
	}
}
