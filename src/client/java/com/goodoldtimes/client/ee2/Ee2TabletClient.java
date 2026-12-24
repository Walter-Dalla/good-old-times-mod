package com.goodoldtimes.client.ee2;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ee2.Ee2Tablet;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client side of the transmutation tablet of Equivalent Exchange 2, the block and the portable one. */
public final class Ee2TabletClient {
	private Ee2TabletClient() {
	}

	static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), Ee2Tablet.TRANSMUTATION_MENU, TransmutationScreen::new);
	}
}
