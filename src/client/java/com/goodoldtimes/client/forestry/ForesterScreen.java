package com.goodoldtimes.client.forestry;

import com.goodoldtimes.forestry.ForesterMenu;
import com.goodoldtimes.forestry.ForestryMills;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The screen of the forester: the catalyst slot, the title and the inventory label. */
public class ForesterScreen extends FactoryScreen<ForesterMenu> {
	public ForesterScreen(ForesterMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, ForestryMills.FORESTER_ID);
	}

	@Override
	protected int titleX() {
		return FactoryScreenGeometry.FORESTER_TITLE_X;
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		graphics.text(font, playerInventoryTitle, FactoryScreenGeometry.FARM_INVENTORY_LABEL_X,
				FactoryScreenGeometry.FARM_INVENTORY_LABEL_Y, PeatEngineScreen.LABEL_COLOUR, false);
	}
}
