package com.goodoldtimes.client.ic2;

import com.goodoldtimes.ic2.Ic2Mining;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;

/** Client registration of the IndustrialCraft 2 mining area; called from {@link Ic2Client#register()}: the pump's and the miner's screens. */
public final class Ic2MiningClient {
	private Ic2MiningClient() {
	}

	@SuppressWarnings("unchecked")
	public static void register() {
		// The vanilla helper takes a WritableRegistry; the client registry is declared as Registry.
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens =
				(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
		MenuScreens.register(screens, Ic2Mining.PUMP_MENU, PumpScreen::new);
		MenuScreens.register(screens, Ic2Mining.MINER_MENU, MinerScreen::new);
	}
}
