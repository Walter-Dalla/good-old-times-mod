package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.logisticspipes.LogisticsChassis;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of Logistics Pipes: the chassis and module client side. */
public final class LogisticsChassisClient {
	private LogisticsChassisClient() {
	}

	/** Called from {@code LogisticsPipesClient.register()}. */
	public static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), LogisticsChassis.CHASSIS_MENU, ChassisScreen::new);
		MenuScreens.register(ClientRegistries.menuScreens(), LogisticsChassis.EXTRACTOR_MENU, ExtractorScreen::new);
	}
}
