package com.goodoldtimes.client.forestry;

import com.goodoldtimes.forestry.ApiaryMenu;
import com.goodoldtimes.forestry.ForestryApiary;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The screen of the apiary: the life of the queen, or how far the mating is, and the icon of why no bee works. */
public class ApiaryScreen extends FactoryScreen<ApiaryMenu> {
	public ApiaryScreen(ApiaryMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, ForestryApiary.APIARY_ID);
	}

	@Override
	protected int titleX() {
		return ApiaryScreenGeometry.TITLE_X;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		blit(graphics, ApiaryScreenGeometry.life(menu.life(), menu.maxLife()));
		errorIcon(graphics, menu.error());
	}
}
