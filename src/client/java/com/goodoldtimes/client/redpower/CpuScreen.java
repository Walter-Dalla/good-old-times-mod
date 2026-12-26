package com.goodoldtimes.client.redpower;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.CpuMenu;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the processor: three rows of eight switches, one bit of an address each with the lowest at the left, a
 * light beside the first or the second button for running or halted, and three buttons ({@code GuiCPU.java:29-158}).
 */
final class CpuScreen extends AbstractContainerScreen<CpuMenu> {
	private static final Identifier SHEET = GoodOldTimes.id("textures/gui/redpower/cpu.png");
	private static final String KEY = "gui.good-old-times.redpower.cpu_";
	private static final int SHEET_SIZE = 256;
	private static final int WIDTH = 227;
	private static final int HEIGHT = 145;
	private static final int WHITE = 0xFFFFFFFF;

	private static final int BITS = 8;
	private static final int SWITCH_WIDTH = 12;
	private static final int SWITCH_HEIGHT = 32;
	/** From the row of switches up to its label. */
	private static final int LABEL_RISE = 10;

	private static final int LIGHT_X = 102;
	private static final int LIGHT_SIZE = 8;
	private static final int BUTTON_X = 87;
	private static final int BUTTON_SIZE = 9;
	private static final int BUTTON_LABEL_X = 50;
	/** Where a label has to end; a longer one starts further to the left. */
	private static final int BUTTON_LABEL_END = 84;

	/** @param which the address, as {@link CpuMenu#address} takes it */
	private record Switches(int which, String key, int x, int y) {
	}

	/** @param y of its label and its light; the button itself starts one pixel higher */
	private record Press(int control, String key, int y) {
	}

	private static final List<Switches> SWITCHES = List.of(new Switches(CpuMenu.DISK, "disk", 14, 57),
			new Switches(CpuMenu.CONSOLE, "console", 118, 57), new Switches(CpuMenu.ADDRESS, "address", 118, 101));
	private static final Press START = new Press(CpuMenu.START, "start", 99);
	private static final Press HALT = new Press(CpuMenu.HALT, "halt", 112);
	private static final List<Press> BUTTONS = List.of(START, HALT, new Press(CpuMenu.RESET, "reset", 125));

	CpuScreen(CpuMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	/** Any button of the mouse, as in the original. The edge between two switches is of the left one. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int x = (int) Math.floor(event.x()) - leftPos;
		int y = (int) Math.floor(event.y()) - topPos;
		for (Switches row : SWITCHES) {
			if (x >= row.x() && x <= row.x() + BITS * SWITCH_WIDTH && y >= row.y() && y <= row.y() + SWITCH_HEIGHT) {
				int bit = Math.max(0, (x - row.x() - 1) / SWITCH_WIDTH);
				int address = menu.address(row.which()) ^ 1 << bit;
				menu.showAddress(row.which(), address);
				send(row.which(), address);
				return true;
			}
		}
		for (Press button : BUTTONS) {
			int top = button.y() - 1;
			if (x >= BUTTON_X && x <= BUTTON_X + BUTTON_SIZE && y >= top && y <= top + BUTTON_SIZE) {
				send(button.control(), 0);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private void send(int control, int value) {
		if (ClientPlayNetworking.canSend(CpuMenu.Set.TYPE)) {
			ClientPlayNetworking.send(new CpuMenu.Set(menu.containerId, control, value));
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		draw(graphics, 0, 0, 0, 0, WIDTH, HEIGHT);
		for (Switches row : SWITCHES) {
			for (int bit = 0; bit < BITS; bit++) {
				if ((menu.address(row.which()) & 1 << bit) != 0) {
					// The four high switches are of another colour.
					draw(graphics, row.x() + bit * SWITCH_WIDTH, row.y(), WIDTH + bit / 4 * SWITCH_WIDTH, 0, SWITCH_WIDTH, SWITCH_HEIGHT);
				}
			}
		}
		draw(graphics, LIGHT_X, (menu.isRunning() ? START : HALT).y(), WIDTH, SWITCH_HEIGHT, LIGHT_SIZE, LIGHT_SIZE);
	}

	private void draw(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
		graphics.blit(GuiPipeline.TEXTURED, SHEET, leftPos + x, topPos + y, u, v, width, height, SHEET_SIZE, SHEET_SIZE);
	}

	/** In the coordinates of the panel. No title and no name of the inventory. */
	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		for (Switches row : SWITCHES) {
			graphics.text(font, Component.translatable(KEY + row.key(), menu.address(row.which())), row.x(), row.y() - LABEL_RISE, WHITE);
		}
		for (Press button : BUTTONS) {
			Component label = Component.translatable(KEY + button.key());
			graphics.text(font, label, Math.min(BUTTON_LABEL_X, BUTTON_LABEL_END - font.width(label)), button.y(), WHITE);
		}
	}
}
