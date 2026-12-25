package com.goodoldtimes.client.ee2;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ee2.Ee2Energy;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client side of the energy collectors and relays of Equivalent Exchange 2. */
public final class Ee2EnergyClient {
	private Ee2EnergyClient() {
	}

	static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), Ee2Energy.COLLECTOR_MENU, CollectorScreen::new);
		MenuScreens.register(ClientRegistries.menuScreens(), Ee2Energy.RELAY_MENU, RelayScreen::new);
	}
}
