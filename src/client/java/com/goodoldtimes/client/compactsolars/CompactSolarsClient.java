package com.goodoldtimes.client.compactsolars;

import com.goodoldtimes.compactsolars.CompactSolars;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;

/** Client registration of Compact Solars: the screen of the three arrays. */
public final class CompactSolarsClient {
	private CompactSolarsClient() {
	}

	/** Called once from {@code GoodOldTimesClient.onInitializeClient}. */
	@SuppressWarnings("unchecked")
	public static void register() {
		// The vanilla helper takes a WritableRegistry; the client registry is declared as Registry.
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens =
				(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
		MenuScreens.register(screens, CompactSolars.MENU, SolarArrayScreen::new);
	}
}
