package com.goodoldtimes.client.ee2;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ee2.Ee2Devices;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client side of the devices of Equivalent Exchange 2. */
public final class Ee2DevicesClient {
	private Ee2DevicesClient() {
	}

	static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), Ee2Devices.MERCURIAL_EYE_MENU, MercurialScreen::new);
	}
}
