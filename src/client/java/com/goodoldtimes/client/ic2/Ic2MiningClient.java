package com.goodoldtimes.client.ic2;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ic2.Ic2Mining;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of the IndustrialCraft 2 mining area; called from {@link Ic2Client#register()}: the pump's and the miner's screens. */
public final class Ic2MiningClient {
	private Ic2MiningClient() {
	}

	public static void register() {
		var screens = ClientRegistries.menuScreens();
		MenuScreens.register(screens, Ic2Mining.PUMP_MENU, PumpScreen::new);
		MenuScreens.register(screens, Ic2Mining.MINER_MENU, MinerScreen::new);
	}
}
