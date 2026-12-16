package com.goodoldtimes.client.ic2;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ic2.Ic2Personal;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of the IndustrialCraft 2 personal area; called from {@link Ic2Client#register()}: the trade-o-mat's screen. */
public final class Ic2PersonalClient {
	private Ic2PersonalClient() {
	}

	public static void register() {
		var screens = ClientRegistries.menuScreens();
		MenuScreens.register(screens, Ic2Personal.TRADE_O_MAT_MENU, TradeOMatScreen::new);
	}
}
