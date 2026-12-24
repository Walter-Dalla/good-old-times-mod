package com.goodoldtimes.client.forestry;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.forestry.ForestryBackpacks;
import com.goodoldtimes.forestry.ForestryGear;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of Forestry's storage: the backpack and infuser screens. */
final class ForestryStorageClient {
	private ForestryStorageClient() {
	}

	static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), ForestryBackpacks.MENU, BackpackScreen::new);
		MenuScreens.register(ClientRegistries.menuScreens(), ForestryGear.INFUSER_MENU, InfuserScreen::new);
	}
}
