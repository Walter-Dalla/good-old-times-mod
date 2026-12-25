package com.goodoldtimes.client.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.CondenserMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The energy condenser's screen: the picture, the bar, the EMC stored and the slots; no other text, as in the original. */
public class CondenserScreen extends AbstractContainerScreen<CondenserMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/ee2/condenser.png");

	public CondenserScreen(CondenserMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, CondenserGeometry.SCREEN_WIDTH, CondenserGeometry.SCREEN_HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight,
				CondenserGeometry.PICTURE_SIZE, CondenserGeometry.PICTURE_SIZE);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos + CondenserGeometry.BAR_X, topPos + CondenserGeometry.BAR_Y,
				0.0F, CondenserGeometry.BAR_PICTURE_Y, menu.progress(), CondenserGeometry.BAR_HEIGHT,
				CondenserGeometry.PICTURE_SIZE, CondenserGeometry.PICTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, Integer.toString(menu.emc()), CondenserGeometry.EMC_X, CondenserGeometry.EMC_Y, CondenserGeometry.LABEL_COLOUR, false);
	}
}
