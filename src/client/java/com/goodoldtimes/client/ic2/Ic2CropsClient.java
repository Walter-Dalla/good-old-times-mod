package com.goodoldtimes.client.ic2;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.ic2.Ic2Crops;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of the IndustrialCraft 2 crops area; called from {@link Ic2Client#register()}: the screens of the crop-matron and the cropnalyzer. */
public final class Ic2CropsClient {
	private Ic2CropsClient() {
	}

	public static void register() {
		var screens = ClientRegistries.menuScreens();
		MenuScreens.register(screens, Ic2Crops.CROPMATRON_MENU, CropmatronScreen::new);
		MenuScreens.register(screens, Ic2Crops.CROPNALYZER_MENU, CropnalyzerScreen::new);
	}
}
