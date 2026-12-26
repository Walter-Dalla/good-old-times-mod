package com.goodoldtimes.client.redpower;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.CpuMenu;
import com.goodoldtimes.redpower.control.CpuScreenGeometry;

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
 * light beside the first or the second button for running or halted, and three buttons ({@code GuiCPU.java:29-72}; {@link CpuScreenGeometry}).
 */
final class CpuScreen extends AbstractContainerScreen<CpuMenu> {
	private static final Identifier SHEET = GoodOldTimes.id("textures/gui/redpower/cpu.png");
	private static final String KEY = "gui.good-old-times.redpower.cpu_";
	private static final int SHEET_SIZE = 256;
	private static final int WIDTH = 227;
	private static final int HEIGHT = 145;
	private static final int WHITE = 0xFFFFFFFF;

	/** From the row of switches up to its label. */
	private static final int LABEL_RISE = 10;

	private static final int LIGHT_X = 102;
	private static final int LIGHT_SIZE = 8;
	private static final int BUTTON_LABEL_X = 50;
	/** Where a label has to end; a longer one starts further to the left. */
	private static final int BUTTON_LABEL_END = 84;

	/** The end of the lang key of each control, by its number. */
	private static final List<String> LABELS = List.of("disk", "console", "address", "start", "halt", "reset");

	CpuScreen(CpuMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
	}

	/** Any button of the mouse, as in the original. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		CpuScreenGeometry.Click click = CpuScreenGeometry.at((int) Math.floor(event.x()) - leftPos, (int) Math.floor(event.y()) - topPos);
		if (click == null) {
			return super.mouseClicked(event, doubleClick);
		}
		int address = 0;
		if (click.mask() != 0) {
			address = menu.address(click.control()) ^ click.mask();
			menu.showAddress(click.control(), address);
		}
		send(click.control(), address);
		return true;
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
		for (CpuScreenGeometry.Switches row : CpuScreenGeometry.SWITCHES) {
			for (int bit = 0; bit < CpuScreenGeometry.BITS; bit++) {
				if ((menu.address(row.control()) & 1 << bit) != 0) {
					// The four high switches are of another colour.
					draw(graphics, row.x() + bit * CpuScreenGeometry.SWITCH_WIDTH, row.y(), WIDTH + bit / 4 * CpuScreenGeometry.SWITCH_WIDTH, 0,
							CpuScreenGeometry.SWITCH_WIDTH, CpuScreenGeometry.SWITCH_HEIGHT);
				}
			}
		}
		draw(graphics, LIGHT_X, CpuScreenGeometry.lightY(menu.isRunning()), WIDTH, CpuScreenGeometry.SWITCH_HEIGHT, LIGHT_SIZE, LIGHT_SIZE);
	}

	private void draw(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
		graphics.blit(GuiPipeline.TEXTURED, SHEET, leftPos + x, topPos + y, u, v, width, height, SHEET_SIZE, SHEET_SIZE);
	}

	/** In the coordinates of the panel. No title and no name of the inventory. */
	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		for (CpuScreenGeometry.Switches row : CpuScreenGeometry.SWITCHES) {
			graphics.text(font, Component.translatable(KEY + LABELS.get(row.control()), menu.address(row.control())), row.x(), row.y() - LABEL_RISE, WHITE);
		}
		for (CpuScreenGeometry.Button button : CpuScreenGeometry.BUTTONS) {
			Component label = Component.translatable(KEY + LABELS.get(button.control()));
			graphics.text(font, label, Math.min(BUTTON_LABEL_X, BUTTON_LABEL_END - font.width(label)), button.y(), WHITE);
		}
	}
}
