package com.goodoldtimes.client.forestry;

import com.goodoldtimes.forestry.BottlerMenu;
import com.goodoldtimes.forestry.ForestryBottling;
import com.goodoldtimes.forestry.factory.BottlerRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The screen of the bottler: the arrow growing while a container is filled and the gauge of the liquid. */
public class BottlerScreen extends FactoryScreen<BottlerMenu> {
	public BottlerScreen(BottlerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, ForestryBottling.BOTTLER_ID);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		blit(graphics, FactoryScreenGeometry.bottlerProgress(menu.fillingTime(), menu.fillingTotalTime()));
		gauge(graphics, FactoryScreenGeometry.BOTTLER_GAUGE, menu.liquid(), BottlerRule.TANK_CAPACITY, menu.tankFluid(0));
	}
}
