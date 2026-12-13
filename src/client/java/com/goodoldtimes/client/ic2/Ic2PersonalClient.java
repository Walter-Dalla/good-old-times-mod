package com.goodoldtimes.client.ic2;

import com.goodoldtimes.ic2.Ic2Personal;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;

/** Client registration of the IndustrialCraft 2 personal area; called from {@link Ic2Client#register()}: the trade-o-mat's screen. */
public final class Ic2PersonalClient {
	private Ic2PersonalClient() {
	}

	@SuppressWarnings("unchecked")
	public static void register() {
		// The vanilla helper takes a WritableRegistry; the client registry is declared as Registry.
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens =
				(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
		MenuScreens.register(screens, Ic2Personal.TRADE_O_MAT_MENU, TradeOMatScreen::new);
	}
}
