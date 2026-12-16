package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.logisticspipes.LogisticsSupplying;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of Logistics Pipes: the supplier pipes' client side. */
public final class LogisticsSupplyingClient {
	private LogisticsSupplyingClient() {
	}

	/** Called from {@code LogisticsPipesClient.register()}. */
	public static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), LogisticsSupplying.SUPPLIER_MENU, StockScreen::new);
		MenuScreens.register(ClientRegistries.menuScreens(), LogisticsSupplying.LIQUID_SUPPLIER_MENU, StockScreen::new);
	}
}
