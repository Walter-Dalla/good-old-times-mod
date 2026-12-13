package com.goodoldtimes.client.ic2;

import com.goodoldtimes.ic2.Ic2Crops;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.WritableRegistry;

/** Client registration of the IndustrialCraft 2 crops area; called from {@link Ic2Client#register()}: the screens of the crop-matron and the cropnalyzer. */
public final class Ic2CropsClient {
	private Ic2CropsClient() {
	}

	@SuppressWarnings("unchecked")
	public static void register() {
		// The vanilla helper takes a WritableRegistry; the client registry is declared as Registry.
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens =
				(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
		MenuScreens.register(screens, Ic2Crops.CROPMATRON_MENU, CropmatronScreen::new);
		MenuScreens.register(screens, Ic2Crops.CROPNALYZER_MENU, CropnalyzerScreen::new);
	}
}
