package com.goodoldtimes.client.redpower;

import com.goodoldtimes.redpower.RedPowerAlloy;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;

/** Client registration of RedPower 2. */
public final class RedPowerClient {
	private RedPowerClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	@SuppressWarnings("unchecked")
	public static void register() {
		// The vanilla helper takes a WritableRegistry; the client registry is declared as Registry.
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens =
				(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
		MenuScreens.register(screens, RedPowerAlloy.ALLOY_FURNACE_MENU, AlloyFurnaceScreen::new);
	}
}
