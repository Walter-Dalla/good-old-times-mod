package com.goodoldtimes.client.ee2;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ee2.Ee2Chest;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Client side of the alchemical chest of Equivalent Exchange 2; its screen is also the alchemy bags'. */
public final class Ee2ChestClient {
	private Ee2ChestClient() {
	}

	static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), Ee2Chest.ALCHEMICAL_STORAGE_MENU, AlchemicalStorageScreen::new);
		BlockEntityRenderers.register(
				ClientRegistries.blockEntityRenderers(), Ee2Chest.ALCHEMICAL_CHEST_BLOCK_ENTITY, AlchemicalChestRenderer::new);
	}
}
