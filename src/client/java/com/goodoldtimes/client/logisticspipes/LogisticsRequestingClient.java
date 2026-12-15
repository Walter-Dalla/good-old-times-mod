package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.logisticspipes.LogisticsRequesting;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of Logistics Pipes: the requesting pipes' client side. */
public final class LogisticsRequestingClient {
	private LogisticsRequestingClient() {
	}

	/** Called from {@code LogisticsPipesClient.register()}. */
	public static void register() {
		MenuScreens.register(LogisticsCoreClient.screens(), LogisticsRequesting.PROVIDER_MENU, StockScreen::new);
	}
}
