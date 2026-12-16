package com.goodoldtimes.client.forestry;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.client.forestry.FactoryMachineGeometry.Tanks;
import com.goodoldtimes.forestry.ForestryWorkshop;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Client registration of the Forestry workshop area: carpenter, moistener and centrifuge. */
final class ForestryWorkshopClient {
	private ForestryWorkshopClient() {
	}

	static void register() {
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), ForestryWorkshop.CARPENTER_ENTITY,
				context -> new FactoryMachineRenderer(ForestryWorkshop.CARPENTER_ID, Tanks.RESOURCE));
		MenuScreens.register(ClientRegistries.menuScreens(), ForestryWorkshop.CARPENTER_MENU, CarpenterScreen::new);
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), ForestryWorkshop.MOISTENER_ENTITY,
				context -> new FactoryMachineRenderer(ForestryWorkshop.MOISTENER_ID, Tanks.RESOURCE));
		MenuScreens.register(ClientRegistries.menuScreens(), ForestryWorkshop.MOISTENER_MENU, MoistenerScreen::new);
		BlockEntityRenderers.register(ClientRegistries.blockEntityRenderers(), ForestryWorkshop.CENTRIFUGE_ENTITY,
				context -> new FactoryMachineRenderer(ForestryWorkshop.CENTRIFUGE_ID, Tanks.NONE));
		MenuScreens.register(ClientRegistries.menuScreens(), ForestryWorkshop.CENTRIFUGE_MENU, CentrifugeScreen::new);
	}
}
