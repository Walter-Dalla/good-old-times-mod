package com.goodoldtimes.client.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.ee2.CollectorGeometry.Piece;
import com.goodoldtimes.ee2.RelayMenu;
import com.goodoldtimes.ee2.energy.EmcNode;
import com.goodoldtimes.ee2.energy.RelayLevel;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The screen of an antimatter relay: the flame, the arrow, three gauges, three numbers and the title. */
public class RelayScreen extends AbstractContainerScreen<RelayMenu> {
	private final RelayLevel level;
	private final Identifier picture;

	public RelayScreen(RelayMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, RelayGeometry.screenWidth(menu.relayLevel()), RelayGeometry.screenHeight(menu.relayLevel()));
		this.level = menu.relayLevel();
		this.picture = GoodOldTimes.id("textures/gui/ee2/relay" + switch (level) {
			case MK1 -> "";
			case MK2 -> "_mk2";
			case MK3 -> "_mk3";
		} + ".png");
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		draw(graphics, new Piece(0, 0, 0, 0, imageWidth, imageHeight));
		draw(graphics, RelayGeometry.flame(level, menu.burnGauge()));
		draw(graphics, RelayGeometry.arrow(level, menu.chargeArrow()));
		draw(graphics, RelayGeometry.drainGauge(level, menu.drainGauge()));
		draw(graphics, RelayGeometry.chargeGauge(level, menu.chargeGauge()));
		draw(graphics, RelayGeometry.stockGauge(level, menu.stockGauge()));
	}

	private void draw(GuiGraphicsExtractor graphics, Piece piece) {
		CollectorScreen.draw(graphics, picture, leftPos, topPos, piece);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, RelayGeometry.titleX(level), RelayGeometry.TITLE_Y, CollectorGeometry.LABEL_COLOUR, false);
		int y = RelayGeometry.pointsTextY(level);
		number(graphics, menu.drainPoints(), RelayGeometry.drainTextX(level), y);
		number(graphics, menu.chargePoints(), RelayGeometry.chargeTextX(level), y);
		number(graphics, menu.stock() / EmcNode.SCALE, RelayGeometry.stockTextX(level), RelayGeometry.STOCK_TEXT_Y);
	}

	private void number(GuiGraphicsExtractor graphics, int number, int x, int y) {
		graphics.text(font, Integer.toString(number), x, y, CollectorGeometry.LABEL_COLOUR, false);
	}
}
