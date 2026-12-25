package com.goodoldtimes.client.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.device.MercurialMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The Mercurial Eye's screen: the picture, the EMC in the star and the value of the target. */
public class MercurialScreen extends AbstractContainerScreen<MercurialMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/ee2/mercurial_eye.png");
	private static final Component STAR = Component.translatable("gui.good-old-times.ee2.mercurial_eye.star");
	private static final Component TARGET = Component.translatable("gui.good-old-times.ee2.mercurial_eye.target");

	public MercurialScreen(MercurialMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, MercurialGeometry.SCREEN_WIDTH, MercurialGeometry.SCREEN_HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight,
				MercurialGeometry.PICTURE_SIZE, MercurialGeometry.PICTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		label(graphics, title, MercurialGeometry.TITLE_X, MercurialGeometry.TITLE_Y);
		label(graphics, STAR, MercurialGeometry.STAR_X, MercurialGeometry.NAME_Y);
		label(graphics, Component.literal(Long.toString(Ee2Emc.kleinPoints(menu.star()))), MercurialGeometry.STAR_X, MercurialGeometry.VALUE_Y);
		label(graphics, TARGET, MercurialGeometry.TARGET_X, MercurialGeometry.NAME_Y);
		label(graphics, Component.literal(Integer.toString(Ee2Emc.of(menu.target()))), MercurialGeometry.TARGET_X, MercurialGeometry.VALUE_Y);
		label(graphics, playerInventoryTitle, MercurialGeometry.INVENTORY_LABEL_X, MercurialGeometry.INVENTORY_LABEL_Y);
	}

	private void label(GuiGraphicsExtractor graphics, Component text, int x, int y) {
		graphics.text(font, text, x, y, MercurialGeometry.LABEL_COLOUR, false);
	}
}
