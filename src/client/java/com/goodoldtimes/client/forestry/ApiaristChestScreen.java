package com.goodoldtimes.client.forestry;

import com.goodoldtimes.forestry.ApiaristChestMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The screen of the apiarist's chest, the same as the one of the apiarist's bag: no title, the pages and {@link BeeInventoryPanel}. */
public final class ApiaristChestScreen extends AbstractContainerScreen<ApiaristChestMenu> {
	private final BeeInventoryPanel panel = new BeeInventoryPanel();

	public ApiaristChestScreen(ApiaristChestMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, BeePagesPanel.WIDTH, BeePagesPanel.HEIGHT);
	}

	@Override
	protected void init() {
		super.init();
		BeePagesPanel.addButtons(leftPos, topPos, this::addRenderableWidget, this::press);
	}

	private void press(int button) {
		if (minecraft.gameMode != null) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
		}
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		boolean handled = super.mouseReleased(event);
		panel.released(getHoveredSlot());
		return handled;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		BeePagesPanel.drawSheet(graphics, leftPos, topPos);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		BeePagesPanel.drawPage(graphics, font, menu.pages());
		panel.draw(graphics, font, menu.pages());
	}
}
