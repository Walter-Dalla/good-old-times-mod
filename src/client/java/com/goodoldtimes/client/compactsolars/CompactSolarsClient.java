package com.goodoldtimes.client.compactsolars;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.compactsolars.CompactSolars;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of Compact Solars: the screen of the three arrays. */
public final class CompactSolarsClient {
	private CompactSolarsClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	public static void register() {
		var screens = ClientRegistries.menuScreens();
		MenuScreens.register(screens, CompactSolars.MENU, SolarArrayScreen::new);
	}
}
