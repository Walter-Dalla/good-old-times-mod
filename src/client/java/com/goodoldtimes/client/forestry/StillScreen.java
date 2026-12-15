package com.goodoldtimes.client.forestry;

import com.goodoldtimes.forestry.ForestryBrewing;
import com.goodoldtimes.forestry.StillMenu;
import com.goodoldtimes.forestry.factory.StillRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the still: the flame while it distils, the bar sinking with the batch and the gauges
 * of the resource and of the product.
 */
public class StillScreen extends FactoryScreen<StillMenu> {
	public StillScreen(StillMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, ForestryBrewing.STILL_ID);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		blit(graphics, FactoryScreenGeometry.stillFlame(menu.distillationTime()));
		blit(graphics, FactoryScreenGeometry.stillProgress(menu.distillationTime(), menu.distillationTotalTime()));
		gauge(graphics, FactoryScreenGeometry.STILL_RESOURCE_GAUGE, menu.tankAmount(0), StillRule.TANK_CAPACITY, menu.tankFluid(0));
		gauge(graphics, FactoryScreenGeometry.STILL_PRODUCT_GAUGE, menu.tankAmount(1), StillRule.TANK_CAPACITY, menu.tankFluid(1));
	}
}
