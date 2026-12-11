package com.goodoldtimes.client.ironchests;

import com.goodoldtimes.ironchests.ChestVariant;
import com.goodoldtimes.ironchests.IronChests;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;

/** Client registration of Iron Chests, called once from {@code GoodOldTimesClient.onInitializeClient}. */
public final class IronChestsClient {
	private IronChestsClient() {
	}

	@SuppressWarnings("unchecked")
	public static void register() {
		// The vanilla helpers take a WritableRegistry; the client registries are declared as Registry.
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens =
				(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
		for (ChestVariant variant : ChestVariant.values()) {
			MenuScreens.register(screens, IronChests.menuType(variant), IronChestScreen::new);
		}
	}
}
