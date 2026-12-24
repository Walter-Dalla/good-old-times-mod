package com.goodoldtimes.client.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.AlchemicalStorageGeometry;
import com.goodoldtimes.ee2.AlchemicalStorageMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The screen of an alchemical storage, the chest's or a bag's: the picture and the slots, with no text, as in the original. */
public class AlchemicalStorageScreen extends AbstractContainerScreen<AlchemicalStorageMenu> {
	private static final Identifier BACKGROUND = GoodOldTimes.id("textures/gui/ee2/alchemical_chest.png");

	public AlchemicalStorageScreen(AlchemicalStorageMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, AlchemicalStorageGeometry.SCREEN_WIDTH, AlchemicalStorageGeometry.SCREEN_HEIGHT);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		draw(graphics, AlchemicalStorageGeometry.TOP);
		draw(graphics, AlchemicalStorageGeometry.BOTTOM);
	}

	private void draw(GuiGraphicsExtractor graphics, AlchemicalStorageGeometry.Part part) {
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos + part.screenY(), 0.0F, part.pictureY(), imageWidth, part.height(),
				AlchemicalStorageGeometry.PICTURE_SIZE, AlchemicalStorageGeometry.PICTURE_SIZE);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
	}
}
