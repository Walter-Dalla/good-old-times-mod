package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.logisticspipes.LogisticsCrafting;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of Logistics Pipes: the crafting pipes' client side. */
public final class LogisticsCraftingClient {
	private LogisticsCraftingClient() {
	}

	/** Called from {@code LogisticsPipesClient.register()}. */
	public static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), LogisticsCrafting.CRAFTING_MENU, CraftingPipeScreen::new);
		MenuScreens.register(ClientRegistries.menuScreens(), LogisticsCrafting.SATELLITE_MENU, SatelliteScreen::new);
	}
}
