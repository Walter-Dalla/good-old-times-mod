package com.goodoldtimes.client.forestry;

import com.goodoldtimes.forestry.ForestryBrewing;
import com.goodoldtimes.forestry.SqueezerMenu;
import com.goodoldtimes.forestry.factory.SqueezerRule;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The screen of the squeezer: the arrow growing while it squeezes and the gauge of the product. */
public class SqueezerScreen extends FactoryScreen<SqueezerMenu> {
	public SqueezerScreen(SqueezerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, ForestryBrewing.SQUEEZER_ID);
	}

	@Override
	protected int titleX() {
		return FactoryScreenGeometry.SQUEEZER_TITLE_X;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		blit(graphics, FactoryScreenGeometry.squeezerProgress(menu.productionTime(), menu.timePerItem()));
		gauge(graphics, FactoryScreenGeometry.SQUEEZER_GAUGE, menu.tankAmount(0), SqueezerRule.TANK_CAPACITY, menu.tankFluid(0));
	}
}
