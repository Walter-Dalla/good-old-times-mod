package com.goodoldtimes.client.ee2;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ee2.Ee2Pedestal;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Client side of the pedestal of Equivalent Exchange 2. */
public final class Ee2PedestalClient {
	private Ee2PedestalClient() {
	}

	static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), Ee2Pedestal.PEDESTAL_MENU, PedestalScreen::new);
		BlockEntityRenderers.register(
				ClientRegistries.blockEntityRenderers(), Ee2Pedestal.DARK_MATTER_PEDESTAL_BLOCK_ENTITY, PedestalRenderer::new);
	}
}
