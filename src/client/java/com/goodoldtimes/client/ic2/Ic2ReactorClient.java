package com.goodoldtimes.client.ic2;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ic2.Ic2Reactor;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of the IndustrialCraft 2 reactor area: the reactor's screen; called from {@link Ic2Client#register()}. */
public final class Ic2ReactorClient {
	private Ic2ReactorClient() {
	}

	public static void register() {
		var screens = ClientRegistries.menuScreens();
		MenuScreens.register(screens, Ic2Reactor.REACTOR_MENU, ReactorScreen::new);
	}
}
