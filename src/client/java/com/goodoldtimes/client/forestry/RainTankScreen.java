package com.goodoldtimes.client.forestry;

import com.goodoldtimes.forestry.ForestryBottling;
import com.goodoldtimes.forestry.RainTankMenu;
import com.goodoldtimes.forestry.factory.RainTankRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the rain tank: the arrow growing while a container is filled, the gauge of the
 * water and the icon of why no rain is gathered.
 */
public class RainTankScreen extends FactoryScreen<RainTankMenu> {
	public RainTankScreen(RainTankMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, ForestryBottling.RAIN_TANK_ID);
	}

	@Override
	protected int titleX() {
		return FactoryScreenGeometry.RAIN_TANK_TITLE_X;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		blit(graphics, FactoryScreenGeometry.rainTankProgress(menu.fillingTime(), menu.fillingTotalTime()));
		gauge(graphics, FactoryScreenGeometry.RAIN_TANK_GAUGE, menu.water(), RainTankRule.TANK_CAPACITY, menu.tankFluid(0));
		errorIcon(graphics, menu.error());
	}
}
