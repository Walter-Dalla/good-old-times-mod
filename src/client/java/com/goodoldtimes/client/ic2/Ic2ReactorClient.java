package com.goodoldtimes.client.ic2;

import com.goodoldtimes.ic2.Ic2Reactor;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;

/** Client registration of the IndustrialCraft 2 reactor area: the reactor's screen; called from {@link Ic2Client#register()}. */
public final class Ic2ReactorClient {
	private Ic2ReactorClient() {
	}

	@SuppressWarnings("unchecked")
	public static void register() {
		// The vanilla helper takes a WritableRegistry; the client registry is declared as Registry.
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens =
				(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
		MenuScreens.register(screens, Ic2Reactor.REACTOR_MENU, ReactorScreen::new);
	}
}
