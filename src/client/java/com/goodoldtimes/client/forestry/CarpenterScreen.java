package com.goodoldtimes.client.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.CarpenterMenu;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.factory.CarpenterRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;

/**
 * The screen of the carpenter: the arrow growing while it crafts and the gauge of the liquid. A click
 * on the product display lets the next craft use the last items of the grid.
 */
public class CarpenterScreen extends FactoryScreen<CarpenterMenu> {
	public CarpenterScreen(CarpenterMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, ForestryWorkshop.CARPENTER_ID);
	}

	@Override
	protected int titleX() {
		return FactoryScreenGeometry.CARPENTER_TITLE_X;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		blit(graphics, FactoryScreenGeometry.carpenterProgress(menu.craftTime(), menu.totalTime()));
		gauge(graphics, FactoryScreenGeometry.CARPENTER_GAUGE, menu.liquid(), CarpenterRule.TANK_CAPACITY, menu.tankFluid(0));
	}

	/**
	 * A plain click on the display, with nothing on the cursor, presses the menu's button; with shift
	 * it does nothing, as in the original. Every other click is the container's.
	 */
	@Override
	protected void slotClicked(@Nullable SlotWidget widget, int slotIndex, int button, ContainerInput input) {
		if (widget != null && widget.slot() == menu.display() && input == ContainerInput.PICKUP && menu.getCarried().isEmpty()) {
			if (minecraft.gameMode != null) {
				minecraft.gameMode.handleInventoryButtonClick(menu.containerId, CarpenterMenu.ARM_BUTTON);
			}
			return;
		}
		super.slotClicked(widget, slotIndex, button, input);
	}
}
