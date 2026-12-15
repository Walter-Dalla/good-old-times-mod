package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.logisticspipes.LogisticsSupplying;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of Logistics Pipes: the supplier pipes' client side. */
public final class LogisticsSupplyingClient {
	private LogisticsSupplyingClient() {
	}

	/** Called from {@code LogisticsPipesClient.register()}. */
	public static void register() {
		MenuScreens.register(LogisticsCoreClient.screens(), LogisticsSupplying.SUPPLIER_MENU, StockScreen::new);
		MenuScreens.register(LogisticsCoreClient.screens(), LogisticsSupplying.LIQUID_SUPPLIER_MENU, StockScreen::new);
	}
}
