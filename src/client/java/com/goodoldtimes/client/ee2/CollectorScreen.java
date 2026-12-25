package com.goodoldtimes.client.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.ee2.CollectorGeometry.Piece;
import com.goodoldtimes.ee2.CollectorMenu;
import com.goodoldtimes.ee2.energy.CollectorLevel;
import com.goodoldtimes.ee2.energy.EmcNode;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The screen of an energy collector: the sun, the progress, two gauges and two numbers. It has no title. */
public class CollectorScreen extends AbstractContainerScreen<CollectorMenu> {
	private final CollectorLevel level;
	private final Identifier picture;

	public CollectorScreen(CollectorMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, CollectorGeometry.screenWidth(menu.collectorLevel()), CollectorGeometry.screenHeight(menu.collectorLevel()));
		this.level = menu.collectorLevel();
		this.picture = GoodOldTimes.id("textures/gui/ee2/collector" + switch (level) {
			case MK1 -> "";
			case MK2 -> "_mk2";
			case MK3 -> "_mk3";
		} + ".png");
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		draw(graphics, picture, leftPos, topPos, new Piece(0, 0, 0, 0, imageWidth, imageHeight));
		draw(graphics, picture, leftPos, topPos, CollectorGeometry.sun(level, menu.sun()));
		draw(graphics, picture, leftPos, topPos, CollectorGeometry.progress(level, menu.progress()));
		draw(graphics, picture, leftPos, topPos, CollectorGeometry.storeGauge(level, menu.storeGauge()));
		draw(graphics, picture, leftPos, topPos, CollectorGeometry.kleinGauge(level, menu.kleinGauge()));
	}

	/** Draws a piece of a machine's picture on the screen whose corner is at {@code left}, {@code top}. */
	static void draw(GuiGraphicsExtractor graphics, Identifier picture, int left, int top, Piece piece) {
		if (!piece.isEmpty()) {
			graphics.blit(GuiPipeline.TEXTURED, picture, left + piece.x(), top + piece.y(), piece.u(), piece.v(), piece.width(), piece.height(),
					CollectorGeometry.PICTURE_SIZE, CollectorGeometry.PICTURE_SIZE);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		int x = CollectorGeometry.textX(level);
		if (menu.showsKleinPoints()) {
			graphics.text(font, Integer.toString(menu.kleinPoints()), x, CollectorGeometry.KLEIN_TEXT_Y, CollectorGeometry.LABEL_COLOUR, false);
		}
		graphics.text(font, Integer.toString(menu.store() / EmcNode.SCALE), x, CollectorGeometry.STORE_TEXT_Y, CollectorGeometry.LABEL_COLOUR, false);
	}
}
