package com.goodoldtimes.client.forestry;

import com.goodoldtimes.forestry.PlanterMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The screen of the seven planters, each over its own sheet: nothing but the title and the inventory label. */
public class PlanterScreen extends FactoryScreen<PlanterMenu> {
	public PlanterScreen(PlanterMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, menu.kind().id());
	}

	@Override
	protected int titleX() {
		return switch (menu.kind().layout()) {
			case ALL -> FactoryScreenGeometry.FARM_WIDE_TITLE_X;
			case SOIL_GERMLINGS, SOIL_WASTE -> FactoryScreenGeometry.FARM_NARROW_TITLE_X;
		};
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		graphics.text(font, playerInventoryTitle, FactoryScreenGeometry.FARM_INVENTORY_LABEL_X,
				FactoryScreenGeometry.FARM_INVENTORY_LABEL_Y, PeatEngineScreen.LABEL_COLOUR, false);
	}
}
