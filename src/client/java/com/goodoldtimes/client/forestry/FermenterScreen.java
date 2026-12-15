package com.goodoldtimes.client.forestry;

import com.goodoldtimes.forestry.FermenterMenu;
import com.goodoldtimes.forestry.ForestryBrewing;
import com.goodoldtimes.forestry.factory.FermenterRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * The screen of the fermenter: the bars of the fuel and of the batch, both sinking as they are used
 * up, and the gauges of the resource and of the product.
 */
public class FermenterScreen extends FactoryScreen<FermenterMenu> {
	public FermenterScreen(FermenterMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, ForestryBrewing.FERMENTER_ID);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		blit(graphics, FactoryScreenGeometry.fermenterFuel(menu.fuelBurnTime(), menu.fuelTotalTime()));
		blit(graphics, FactoryScreenGeometry.fermenterProgress(menu.fermentationTime(), menu.fermentationTotalTime()));
		gauge(graphics, FactoryScreenGeometry.FERMENTER_RESOURCE_GAUGE, menu.tankAmount(0), FermenterRule.TANK_CAPACITY, menu.tankFluid(0));
		gauge(graphics, FactoryScreenGeometry.FERMENTER_PRODUCT_GAUGE, menu.tankAmount(1), FermenterRule.TANK_CAPACITY, menu.tankFluid(1));
	}
}
