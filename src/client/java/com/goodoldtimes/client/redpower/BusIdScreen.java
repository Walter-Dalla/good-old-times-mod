package com.goodoldtimes.client.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.BusIdMenu;
import com.goodoldtimes.redpower.control.BusIdScreenGeometry;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The address of a device of the bus: eight switches, one bit each with the lowest at the left, and the number under them ({@code GuiBusId.java:15-75}). */
final class BusIdScreen extends AbstractContainerScreen<BusIdMenu> {
	private static final Identifier SHEET = GoodOldTimes.id("textures/gui/redpower/bus_id.png");
	private static final Component TITLE = Component.translatable("gui.good-old-times.redpower.bus_id");
	private static final String NUMBER = "gui.good-old-times.redpower.bus_id_number";
	private static final int SHEET_SIZE = 256;
	private static final int WIDTH = 123;
	private static final int HEIGHT = 81;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int DARK = 0xFF404040;

	private static final int TITLE_Y = 6;
	private static final int NUMBER_Y = 60;

	BusIdScreen(BusIdMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	/** Any button of the mouse, as in the original. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int mask = BusIdScreenGeometry.maskAt((int) Math.floor(event.x()) - leftPos, (int) Math.floor(event.y()) - topPos);
		if (mask != 0) {
			int address = menu.address() ^ mask;
			menu.showAddress(address);
			if (ClientPlayNetworking.canSend(BusIdMenu.Set.TYPE)) {
				ClientPlayNetworking.send(new BusIdMenu.Set(menu.containerId, address));
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		draw(graphics, 0, 0, 0, WIDTH, HEIGHT);
		for (int bit = 0; bit < BusIdScreenGeometry.BITS; bit++) {
			if ((menu.address() & 1 << bit) != 0) {
				draw(graphics, BusIdScreenGeometry.switchX(bit), BusIdScreenGeometry.SWITCHES_Y, WIDTH,
						BusIdScreenGeometry.SWITCH_WIDTH, BusIdScreenGeometry.SWITCH_HEIGHT);
			}
		}
	}

	private void draw(GuiGraphicsExtractor graphics, int x, int y, int u, int width, int height) {
		graphics.blit(GuiPipeline.TEXTURED, SHEET, leftPos + x, topPos + y, u, 0, width, height, SHEET_SIZE, SHEET_SIZE);
	}

	/** In the coordinates of the panel. No name of the inventory. */
	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, TITLE, (WIDTH - font.width(TITLE)) / 2, TITLE_Y, DARK, false);
		Component number = Component.translatable(NUMBER, menu.address());
		graphics.text(font, number, (WIDTH - font.width(number)) / 2, NUMBER_Y, WHITE);
	}
}
