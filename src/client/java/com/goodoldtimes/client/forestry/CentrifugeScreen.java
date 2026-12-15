package com.goodoldtimes.client.forestry;

import com.goodoldtimes.forestry.CentrifugeMenu;
import com.goodoldtimes.forestry.ForestryWorkshop;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The screen of the centrifuge: the bar growing upwards while an item is split. */
public class CentrifugeScreen extends FactoryScreen<CentrifugeMenu> {
	public CentrifugeScreen(CentrifugeMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, ForestryWorkshop.CENTRIFUGE_ID);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		blit(graphics, FactoryScreenGeometry.centrifugeProgress(menu.productionTime(), menu.timePerItem()));
	}
}
