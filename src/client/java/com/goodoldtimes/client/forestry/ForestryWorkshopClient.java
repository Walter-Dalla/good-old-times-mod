package com.goodoldtimes.client.forestry;

import com.goodoldtimes.client.forestry.FactoryMachineGeometry.Tanks;
import com.goodoldtimes.forestry.ForestryWorkshop;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Client registration of the Forestry workshop area: carpenter, moistener, centrifuge and squeezer. */
final class ForestryWorkshopClient {
	private ForestryWorkshopClient() {
	}

	static void register() {
		BlockEntityRenderers.register(ForestryClient.renderers(), ForestryWorkshop.CARPENTER_ENTITY,
				context -> new FactoryMachineRenderer(ForestryWorkshop.CARPENTER_ID, Tanks.RESOURCE));
		MenuScreens.register(ForestryClient.screens(), ForestryWorkshop.CARPENTER_MENU, CarpenterScreen::new);
		BlockEntityRenderers.register(ForestryClient.renderers(), ForestryWorkshop.MOISTENER_ENTITY,
				context -> new FactoryMachineRenderer(ForestryWorkshop.MOISTENER_ID, Tanks.RESOURCE));
		MenuScreens.register(ForestryClient.screens(), ForestryWorkshop.MOISTENER_MENU, MoistenerScreen::new);
		BlockEntityRenderers.register(ForestryClient.renderers(), ForestryWorkshop.CENTRIFUGE_ENTITY,
				context -> new FactoryMachineRenderer(ForestryWorkshop.CENTRIFUGE_ID, Tanks.NONE));
		MenuScreens.register(ForestryClient.screens(), ForestryWorkshop.CENTRIFUGE_MENU, CentrifugeScreen::new);
	}
}
