package com.goodoldtimes.client.forestry;

import com.goodoldtimes.client.ClientRegistries;
import com.goodoldtimes.forestry.ForestryBackpacks;

import net.minecraft.client.gui.screens.MenuScreens;

/** Client registration of Forestry's storage: the backpack and infuser screens. */
final class ForestryStorageClient {
	private ForestryStorageClient() {
	}

	static void register() {
		MenuScreens.register(ClientRegistries.menuScreens(), ForestryBackpacks.MENU, BackpackScreen::new);
	}
}
