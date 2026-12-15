package com.goodoldtimes.client.forestry;

import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.MoistenerMenu;
import com.goodoldtimes.forestry.factory.MoistenerRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the moistener: the arrow growing while a product is made, the strip growing as the
 * wheat is used up, the gauge of the water and the icon of why nothing is made.
 */
public class MoistenerScreen extends FactoryScreen<MoistenerMenu> {
	public MoistenerScreen(MoistenerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, ForestryWorkshop.MOISTENER_ID);
	}

	@Override
	protected int titleX() {
		return FactoryScreenGeometry.MOISTENER_TITLE_X;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		blit(graphics, FactoryScreenGeometry.moistenerProduction(menu.productionTime(), menu.timePerItem()));
		blit(graphics, FactoryScreenGeometry.moistenerConsumption(menu.burnTime(), menu.totalTime(), menu.liquid()));
		gauge(graphics, FactoryScreenGeometry.MOISTENER_GAUGE, menu.liquid(), MoistenerRule.TANK_CAPACITY, menu.tankFluid(0));
		errorIcon(graphics, menu.error());
	}
}
